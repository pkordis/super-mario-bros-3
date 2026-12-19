#!/usr/bin/env python3
"""Exports the pictures of the original game's spade-panel bonus game from the game's own data.

The bonus room (tileset 15, BonusLayout_Typical) is loaded with the game's loader for each player picture
(World_Map_Power, Player_Current), and its palette is made by the game's Setup_PalData. The roulette's name tables
are built by running Reset_PPU_Clear_Nametables2 and Roulette_DrawShapes against a small PPU model, plus the
Video_RoulBordAttr update. Toad, the roulette's border sprites and the "n UP" come from HostToad_DrawSprites,
Roulette_DrawBorderSprites and Roulette_DrawXUpReward, run in the same 6502 emulator. The ROM is assembled as
level/export_level.py does. Colours: Mesen's palette with white FFFFFF (image/nes_colours.py).

    python level/export_spade_game.py --resources ../src/main/resources
    python level/export_spade_game.py --resources ../captures/output/spade/export --verify ../captures/output/spade

--verify takes the folder emulator/capture_spade_game.lua wrote into (one sub-folder per player picture: small, big,
raccoon, small_luigi, ...). Each capture is rebuilt from the exported pictures and compared pixel by pixel.

Writes, under <resources>:
  sprites/bonus/spade/room/room_<suit>.png and room_<suit>_luigi.png (256 x 192), toad.png, instruction_box.png
  sprites/bonus/spade/roulette/strip.png (512 wide, screen lines 34-191) and frame.png (256 x 192)
  font/dialog/<glyph>.png for the instruction's letters the font does not have yet
  sprites/object/card/lives_bonus/digit_N.png / up.png only if the roulette's "n UP" differs from them
See kb/sprites_extraction/20-the-spade-game.md.
"""
import argparse
import sys
import tempfile
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "image"))

import export_level  # noqa: E402
import nes_colours  # noqa: E402
from export_toad_house_message import glyph_name  # noqa: E402

ROOM_TILESET = 15
ROULETTE_TILESET = 16
BONUS_BANK = 22
PALETTE_BANK = 27
SCREEN_WIDTH = 256
PLAY_HEIGHT = 192
TRANSPARENT = (0, 0, 0, 0)
INK = (0, 0, 0, 255)
BLANK = 0xFE
# Vert_Scroll in the room ($EF, read in Mesen): screen line 0 shows the scene's pixel row 239, the last line of the
# upper name table; the lower name table, which holds scene rows 15-26, starts on screen line 1.
ROOM_FIRST_SCENE_LINE = 239
LOWER_NAMETABLE = 0x2800
LOWER_NAMETABLE_FIRST_SCENE_ROW = 15
# World_Map_Power values LoadLevel_BonusPlayer tells apart; every other power-up shows the big picture
SUITS = {"small": 0, "big": 1, "raccoon": 3}
PLAYERS = {"": 0, "_luigi": 1}
# PRG030_8CDE: PatTable_BankSel+4 for the host; the room's other sprite banks are not used by Toad
HOST_SPRITE_BANK = 0x2B
# PRG030_8D95 (prg030): the roulette's palette selection and the sprite banks of PRG030_89D1
ROULETTE_TILE_COLOURS = 1
ROULETTE_OBJECT_COLOURS = 9
ROULETTE_SPRITE_BANKS = (0x20, 0x21, 0x22, 0x23)
# Roulette_GiveReward: PatTable_BankSel+4 / +5 for the "x Up"
REWARD_SPRITE_BANKS = (0x20, 0x21, 0x32, 0x55)
REWARD_LIVES = (2, 3, 5)
# UpdSel_Roulette fires the first IRQ at line $20; each band starts one line after the next IRQ count
# (Roulette_RasterDiv $34 = 52, so 53 lines a band). Lines 34, 87 and 140 are confirmed in Mesen captures.
FIRST_BAND_LINE = 34
BAND_LINES = 53
BANDS = 3
VU_VERT = 0x80
VU_REPEAT = 0x40
SLOT_PIXELS = 128
SPADE_TEXT = [
    "Line up the pictures and",
    "get a prize!",
    "You only get one try.",
]
TEXT_LINE_PITCH = 8
TEXT_COLUMN_PITCH = 8


# ---------------------------------------------------------------------------
# The game's code, run in export_level's 6502 emulator
# ---------------------------------------------------------------------------

class PpuCpu(export_level.Cpu):
    """The 6502 emulator with the PPU's address and data ports, and a 4 KB name-table space ($2000-$2FFF).

    The name tables are mirrored as the roulette sets them up (MMC3 mirroring 0): $2800 is $2000 and $2C00 is $2400.
    """

    def __init__(self, rom: export_level.Rom, a000_bank: int, c000_bank: int):
        super().__init__(rom, a000_bank, c000_bank)
        self.vram = bytearray(0x800)
        self.vram_address = 0
        self.second_write = False
        self.control = 0
        self.writes = []

    def read(self, address: int) -> int:
        address &= 0xFFFF
        if 0x2000 <= address < 0x4000 and address & 7 == 2:
            self.second_write = False
        return super().read(address)

    def write(self, address: int, value: int):
        address &= 0xFFFF
        value &= 0xFF
        if not 0x2000 <= address < 0x4000:
            super().write(address, value)
            return
        register = address & 7
        if register == 0:
            self.control = value
        elif register == 6:
            if self.second_write:
                self.vram_address = (self.vram_address & 0xFF00) | value
            else:
                self.vram_address = (value & 0x3F) << 8 | (self.vram_address & 0xFF)
            self.second_write = not self.second_write
        elif register == 7:
            if 0x2000 <= self.vram_address < 0x3000:
                self.vram[nametable_offset(self.vram_address)] = value
                self.writes.append(self.vram_address)
            self.vram_address = (self.vram_address + (32 if self.control & 4 else 1)) & 0x3FFF


def nametable_offset(address: int) -> int:
    """Where a name-table address lands with the roulette's mirroring ($2000 = $2800, $2400 = $2C00)."""
    return (address & 0x3FF) | (address & 0x400)


def apply_video_updates(vram: bytearray, data: bytes):
    """Writes one Video_Do_Update table (vaddr, count byte with VU_VERT / VU_REPEAT, data; $00 ends it)."""
    offset = 0
    while data[offset] != 0:
        address = data[offset] << 8 | data[offset + 1]
        count_byte = data[offset + 2]
        offset += 3
        count = count_byte & 0x3F
        step = 32 if count_byte & VU_VERT else 1
        for index in range(count):
            value = data[offset] if count_byte & VU_REPEAT else data[offset + index]
            vram[nametable_offset(address + index * step)] = value
        offset += 1 if count_byte & VU_REPEAT else count
    return offset + 1


def video_update_writes(data: bytes) -> dict[int, int]:
    """The name-table address -> tile writes of one Video_Do_Update table, without mirroring."""
    writes = {}
    offset = 0
    while data[offset] != 0:
        address = data[offset] << 8 | data[offset + 1]
        count_byte = data[offset + 2]
        offset += 3
        count = count_byte & 0x3F
        step = 32 if count_byte & VU_VERT else 1
        for index in range(count):
            writes[address + index * step] = data[offset] if count_byte & VU_REPEAT else data[offset + index]
        offset += 1 if count_byte & VU_REPEAT else count
    return writes


def setup_palette(cpu: export_level.Cpu, symbols: dict[str, int]) -> list[int]:
    """Runs Setup_PalData (prg027) and returns Pal_Data: 16 BG then 16 sprite colour indexes."""
    cpu.registers[7] = PALETTE_BANK
    cpu.update_banks()
    cpu.call(symbols["Setup_PalData"])
    return [cpu.read(symbols["Pal_Data"] + index) for index in range(32)]


def sprite_cpu(rom: export_level.Rom, symbols: dict[str, int]) -> export_level.Cpu:
    """An emulator with bank 22 at $C000 and Sprite_RAM hidden (Y $F8), as Sprite_RAM_Clear leaves it."""
    cpu = export_level.Cpu(rom, 0, BONUS_BANK)
    for offset in range(0, 256, 4):
        cpu.write(symbols["Sprite_RAM"] + offset, 0xF8)
    return cpu


def sprites(cpu: export_level.Cpu, symbols: dict[str, int], first: int = 0, last: int = 256) -> list[tuple]:
    """The visible entries of Sprite_RAM ($0200) between two byte offsets: (y, pattern, attributes, x)."""
    found = []
    for offset in range(first, last, 4):
        entry = tuple(cpu.read(symbols["Sprite_RAM"] + offset + index) for index in range(4))
        if entry[0] < 0xEF:
            found.append(entry)
    return found


class PresetCpu(export_level.Cpu):
    """export_level's emulator with some RAM preset, remembered so the room's palette can be set up after loading."""
    preset: dict[int, int] = {}
    last = None

    def __init__(self, *args):
        super().__init__(*args)
        for address, value in PresetCpu.preset.items():
            self.write(address, value)
        PresetCpu.last = self


def load_room(rom, symbols, layout_bank: int, power: int, player: int):
    """The room's tiles and palette as the game loads them for one player picture."""
    scene = export_level.Scene(rom, symbols, ROOM_TILESET, symbols["BonusLayout_Typical"])
    PresetCpu.preset = {symbols["World_Map_Power"] + player: power, symbols["Player_Current"]: player}
    original = export_level.Cpu
    export_level.Cpu = PresetCpu
    try:
        tiles = scene.load_tiles(export_level.shuffled_random_pool(rom, symbols, 600))
    finally:
        export_level.Cpu = original
    # Scene.render reads the tile layout from the $A000 page; the bonus tilesets keep theirs in prg022, at $C000
    # (Tile_Layout_TS15_TS16_TS17; TileLayoutPage_ByTileset says 23 for them, wrongly, as the disassembly notes)
    scene.a000_bank = layout_bank
    return scene, tiles, setup_palette(PresetCpu.last, symbols)


# ---------------------------------------------------------------------------
# Drawing
# ---------------------------------------------------------------------------

def colour(index: int) -> tuple[int, int, int, int]:
    return nes_colours.rgba(index)


def group_colours(palette: list[int], group: int) -> list[tuple[int, int, int, int]]:
    return [colour(palette[0])] + [colour(palette[group * 4 + index]) for index in (1, 2, 3)]


class Patterns:
    def __init__(self, rom: export_level.Rom, banks: tuple[int, int, int, int, int, int]):
        self.rom = rom
        self.banks = banks

    def background(self, number: int) -> list[list[int]]:
        """BG pattern: PatTable_BankSel+0 / +1 are 2 KB banks for patterns $00-$7F / $80-$FF."""
        page = self.banks[0] if number < 0x80 else self.banks[1]
        return self.rom.pattern(page + ((number & 0x7F) >> 6), number & 0x3F)

    def sprite(self, number: int) -> list[list[int]]:
        """8x16 sprite pattern (odd numbers: the $1000 table, PatTable_BankSel+2 to +5, 1 KB each)."""
        if not number & 1:
            raise ValueError(f"Sprite pattern ${number:02X} is not in the sprite table")
        tile = number & 0xFE
        rows = []
        for half in (tile, tile + 1):
            rows += self.rom.pattern(self.banks[2 + (half >> 6)], half & 0x3F)
        return rows


def draw_pattern(image: Image.Image, bits: list[list[int]], colours, x: int, y: int, transparent_zero: bool,
                 flip_h: bool = False, flip_v: bool = False):
    pixels = image.load()
    height = len(bits)
    for dy in range(height):
        line = bits[height - 1 - dy if flip_v else dy]
        for dx in range(8):
            index = line[7 - dx if flip_h else dx]
            px, py = x + dx, y + dy
            if index == 0 and transparent_zero:
                continue
            if 0 <= px < image.width and 0 <= py < image.height:
                pixels[px, py] = colours[index]


def draw_sprites(image: Image.Image, patterns: Patterns, palette: list[int], entries, origin_x=0, origin_y=0):
    """Sprites in front of the background, drawn one line below their Y byte, first entry on top."""
    for y, number, attributes, x in reversed(entries):
        colours = [TRANSPARENT] + [colour(palette[16 + (attributes & 3) * 4 + index]) for index in (1, 2, 3)]
        draw_pattern(image, patterns.sprite(number), colours, x - origin_x, y + 1 - origin_y, True,
                     bool(attributes & 0x40), bool(attributes & 0x80))


def nametable_image(vram: bytearray, patterns: Patterns, palette: list[int], first_line: int, last_line: int):
    """Both name tables side by side ($2000 then $2400) at scroll 0, screen lines first_line to last_line."""
    image = Image.new("RGBA", (512, last_line - first_line + 1))
    for table in (0, 1):
        for row in range(first_line // 8, last_line // 8 + 1):
            for column in range(32):
                base = table * 0x400
                tile = vram[base + row * 32 + column]
                attribute = vram[base + 0x3C0 + (row // 4) * 8 + column // 4]
                group = (attribute >> (((row & 2) << 1) | (column & 2))) & 3
                draw_pattern(image, patterns.background(tile), group_colours(palette, group),
                             table * 256 + column * 8, row * 8 - first_line, False)
    return image


# ---------------------------------------------------------------------------
# The room
# ---------------------------------------------------------------------------

def export_room(rom, symbols, layout_bank: int, room_dir: Path) -> dict:
    found = {}
    for suit, power in SUITS.items():
        for suffix, player in PLAYERS.items():
            scene, tiles, palette = load_room(rom, symbols, layout_bank, power, player)
            scene.bg_palettes = lambda palette=palette: [[colour(palette[0])[:3]]
                                                        + [colour(palette[g * 4 + i])[:3] for i in (1, 2, 3)]
                                                        for g in range(4)]
            picture = scene.render(tiles).crop((0, ROOM_FIRST_SCENE_LINE, SCREEN_WIDTH,
                                                ROOM_FIRST_SCENE_LINE + PLAY_HEIGHT))
            name = f"room_{suit}{suffix}.png"
            picture.save(room_dir / name)
            found[(suit, player)] = (scene, tiles, palette, picture)
            print(f"Wrote {name}: palette {' '.join(f'{c:02X}' for c in palette)}")
    return found


def room_patterns(rom, symbols, scene) -> Patterns:
    index = scene.header["bg_page_index"]
    first = rom.prg_byte(export_level.FIXED_BANK_8000, symbols["Level_BG_Pages1"] + index)
    second = rom.prg_byte(export_level.FIXED_BANK_8000, symbols["Level_BG_Pages2"] + index)
    return Patterns(rom, (first, second, 0, 0, HOST_SPRITE_BANK, 0))


def room_cell_group(tiles, row: int, column: int) -> int:
    """The palette of the lower name table's 8x8 cell, from the scene tile under it."""
    return tiles[LOWER_NAMETABLE_FIRST_SCENE_ROW + row // 2][column // 2] >> 6


def screen_line_of_row(row: int) -> int:
    return (LOWER_NAMETABLE_FIRST_SCENE_ROW * 16 + row * 8) - ROOM_FIRST_SCENE_LINE


def export_box_and_text(rom, symbols, room, room_dir: Path, font_dir: Path) -> dict:
    scene, tiles, palette, _ = room
    patterns = room_patterns(rom, symbols, scene)
    box_data = rom.prg(BONUS_BANK, symbols["Bonus_InstBoxTop"], 256)
    writes = {}
    offset = 0
    for _ in range(5):  # Top, Line1, Line2, Line3, Bot
        part = box_data[offset:]
        writes.update(video_update_writes(part))
        offset += apply_video_updates(bytearray(0x800), part)
    rows = sorted({(address - LOWER_NAMETABLE) // 32 for address in writes})
    columns = sorted({(address - LOWER_NAMETABLE) % 32 for address in writes})
    box = Image.new("RGBA", (len(columns) * 8, len(rows) * 8))
    for address, tile in writes.items():
        row, column = (address - LOWER_NAMETABLE) // 32, (address - LOWER_NAMETABLE) % 32
        draw_pattern(box, patterns.background(tile), group_colours(palette, room_cell_group(tiles, row, column)),
                     (column - columns[0]) * 8, (row - rows[0]) * 8, False)
    box.save(room_dir / "instruction_box.png")
    box_x, box_y = columns[0] * 8, screen_line_of_row(rows[0])
    print(f"Wrote instruction_box.png ({box.width} x {box.height}), screen top-left ({box_x}, {box_y})")

    # The text: BonusText_VH/VL start at $28C5 (PRG030_8CDE); $00 goes back to column 5 of the next row
    text_address = 0x28C5
    text = rom.prg(BONUS_BANK, symbols["BonusGame_Spade_Text"], 128)
    lines, line = [], []
    for value in text:
        if value == 0xFF:
            lines.append(line)
            break
        if value == 0:
            lines.append(line)
            line = []
        else:
            line.append(value)
    if [len(entry) for entry in lines] != [len(entry) for entry in SPADE_TEXT]:
        sys.exit(f"BonusGame_Spade_Text has lines of {[len(e) for e in lines]} characters, not {SPADE_TEXT}")
    glyphs = {}
    for row, (numbers, characters) in enumerate(zip(lines, SPADE_TEXT)):
        for number, character in zip(numbers, characters):
            if (character == " ") != (number == BLANK):
                sys.exit(f"'{character}' does not match pattern ${number:02X}")
            if glyphs.setdefault(character, number) != number:
                sys.exit(f"'{character}' is drawn with two patterns")
    paper = {index for line_bits in patterns.background(BLANK) for index in line_bits}
    report = {"written": [], "same": [], "different": []}
    for character, number in sorted(glyphs.items()):
        glyph = Image.new("RGBA", (8, 8))
        bits = patterns.background(number)
        for y in range(8):
            for x in range(8):
                glyph.putpixel((x, y), TRANSPARENT if bits[y][x] in paper else INK)
        path = font_dir / f"{glyph_name(character)}.png"
        if path.exists():
            existing = Image.open(path).convert("RGBA")
            same = all((existing.getpixel((x, y))[3] == 0) == (glyph.getpixel((x, y))[3] == 0)
                       for y in range(8) for x in range(8))
            report["same" if same else "different"].append(f"{path.name} ${number:02X}")
        else:
            glyph.save(path)
            report["written"].append(f"{path.name} ${number:02X}")
    text_row, text_column = (text_address - LOWER_NAMETABLE) // 32, (text_address - LOWER_NAMETABLE) % 32
    report["text_top_left"] = (text_column * 8, screen_line_of_row(text_row))
    report["box_top_left"] = (box_x, box_y)
    report["lines"] = lines
    report["text_cells"] = (text_row, text_column)
    print(f"Glyphs written: {report['written']}; same as the font: {report['same']}; "
          f"different: {report['different']}")
    print(f"First character's screen top-left {report['text_top_left']}, line pitch {TEXT_LINE_PITCH}, "
          f"column pitch {TEXT_COLUMN_PITCH}")
    report["box"] = box
    report["patterns"] = patterns
    return report


def export_toad(rom, symbols, room, room_dir: Path):
    scene, _, palette, _ = room
    cpu = sprite_cpu(rom, symbols)
    cpu.call(symbols["HostToad_DrawSprites"])
    entries = sprites(cpu, symbols)
    left = min(entry[3] for entry in entries)
    top = min(entry[0] for entry in entries) + 1
    right = max(entry[3] for entry in entries) + 8
    bottom = max(entry[0] for entry in entries) + 1 + 16
    toad = Image.new("RGBA", (right - left, bottom - top))
    draw_sprites(toad, room_patterns(rom, symbols, scene), palette, entries, left, top)
    toad.save(room_dir / "toad.png")
    print(f"Wrote toad.png ({toad.width} x {toad.height}), screen top-left ({left}, {top})")
    return entries, (left, top)


# ---------------------------------------------------------------------------
# The roulette
# ---------------------------------------------------------------------------

def roulette_palette(rom, symbols) -> list[int]:
    cpu = export_level.Cpu(rom, PALETTE_BANK, BONUS_BANK)
    cpu.write(symbols["Level_Tileset"], ROULETTE_TILESET)
    cpu.write(symbols["PalSel_Tile_Colors"], ROULETTE_TILE_COLOURS)
    cpu.write(symbols["PalSel_Obj_Colors"], ROULETTE_OBJECT_COLOURS)
    cpu.write(symbols["Player_Current"], 0)
    return setup_palette(cpu, symbols)


def roulette_name_tables(rom, symbols) -> tuple[bytearray, list[int]]:
    cpu = PpuCpu(rom, 0, BONUS_BANK)
    cpu.call(symbols["Reset_PPU_Clear_Nametables2"])
    cpu.writes = []
    cpu.call(symbols["Roulette_DrawShapes"])
    shape_writes = cpu.writes
    apply_video_updates(cpu.vram, rom.prg(BONUS_BANK, symbols["Video_RoulBordAttr"], 256))
    return cpu.vram, shape_writes


def picture_centres(shape_writes: list[int]) -> list[int]:
    """Strip x of the centre of each picture, from the columns Roulette_DrawShapes writes a shape tile into."""
    # The routine runs twice (Y = $20, then $24): pink rows of one name table, then all the shapes
    start = [i for i, address in enumerate(shape_writes) if address == 0x20C0][1]
    end = shape_writes.index(0x2480, start)
    columns = sorted({(address & 0x1F) + (32 if address & 0x400 else 0) for address in shape_writes[start:end]})
    runs, current = [], [columns[0]]
    for column in columns[1:]:
        if column == current[-1] + 1:
            current.append(column)
        else:
            runs.append(current)
            current = [column]
    runs.append(current)
    if runs[0][0] == 0 and runs[-1][-1] == 63:
        runs[0] = runs[-1] + [column + 64 for column in runs[0]]
        runs.pop()
    return sorted(((run[0] + run[-1] + 1) * 4) % 512 for run in runs)


def export_roulette(rom, symbols, roulette_dir: Path) -> dict:
    palette = roulette_palette(rom, symbols)
    vram, shape_writes = roulette_name_tables(rom, symbols)
    index = ROULETTE_TILESET  # Level_BG_Page1_2 = the tileset (PRG030_8D95)
    first = rom.prg_byte(export_level.FIXED_BANK_8000, symbols["Level_BG_Pages1"] + index)
    second = rom.prg_byte(export_level.FIXED_BANK_8000, symbols["Level_BG_Pages2"] + index)
    patterns = Patterns(rom, (first, second) + ROULETTE_SPRITE_BANKS)
    last_line = PLAY_HEIGHT - 1
    strip = nametable_image(vram, patterns, palette, FIRST_BAND_LINE, last_line)
    strip.save(roulette_dir / "strip.png")
    print(f"Wrote strip.png ({strip.width} x {strip.height}): screen lines {FIRST_BAND_LINE}-{last_line}; "
          f"BG pages ${first:02X} ${second:02X}, palette {' '.join(f'{c:02X}' for c in palette)}")

    cpu = sprite_cpu(rom, symbols)
    cpu.call(symbols["Roulette_DrawBorderSprites"])
    border = sprites(cpu, symbols)
    top = nametable_image(vram, patterns, palette, 0, last_line).crop((0, 0, SCREEN_WIDTH, PLAY_HEIGHT))
    frame = Image.new("RGBA", (SCREEN_WIDTH, PLAY_HEIGHT))
    frame.paste(top.crop((0, 0, SCREEN_WIDTH, FIRST_BAND_LINE)), (0, 0))
    draw_sprites(frame, patterns, palette, border)
    # PPU_CTL2 $18 (Roulette_ConfigPPUCTL2) hides the left 8 pixels: the backdrop colour shows there
    backdrop = colour(palette[0])
    for y in range(PLAY_HEIGHT):
        for x in range(8):
            frame.putpixel((x, y), backdrop)
    frame.save(roulette_dir / "frame.png")
    print(f"Wrote frame.png; {len(border)} border sprites")
    bands = [(FIRST_BAND_LINE + band * BAND_LINES,
              min(FIRST_BAND_LINE + (band + 1) * BAND_LINES - 1, last_line)) for band in range(BANDS)]
    centres = picture_centres(shape_writes)
    return {"palette": palette, "patterns": patterns, "strip": strip, "frame": frame, "bands": bands,
            "centres": centres, "border": border}


def screen_for(roulette: dict, scrolls: tuple[int, int, int]) -> Image.Image:
    """The roulette's play area with each band at scroll s: strip, then the frame over it."""
    screen = Image.new("RGBA", (SCREEN_WIDTH, PLAY_HEIGHT))
    strip = roulette["strip"]
    for (first, last), scroll in zip(roulette["bands"], scrolls):
        for y in range(first, last + 1):
            row = y - FIRST_BAND_LINE
            for x in range(SCREEN_WIDTH):
                screen.putpixel((x, y), strip.getpixel(((x + scroll) % 512, row)))
    screen.alpha_composite(roulette["frame"])
    return screen


def export_reward(rom, symbols, roulette: dict, resources: Path, roulette_dir: Path) -> dict:
    """Compares the "n UP" with the card game's pictures; writes it next to the strip only where it differs."""
    patterns = Patterns(rom, roulette["patterns"].banks[:2] + REWARD_SPRITE_BANKS)
    palette = roulette["palette"]
    found = {}
    folder = resources / "sprites" / "object" / "card" / "lives_bonus"
    for lives in REWARD_LIVES:
        cpu = sprite_cpu(rom, symbols)
        cpu.write(symbols["Roulette_Lives"], lives)
        cpu.write(symbols["Roulette_xUpY"], 0)
        cpu.call(symbols["Roulette_DrawXUpReward"])
        entries = sprites(cpu, symbols, 0xF0, 0x100)
        found[lives] = entries
        digit, u, p = sorted(entries, key=lambda entry: entry[3])
        pictures = {f"digit_{lives}.png": [digit], "up.png": [u, p]}
        for name, parts in pictures.items():
            left = parts[0][3]
            image = Image.new("RGBA", (parts[-1][3] + 8 - left, 16))
            draw_sprites(image, patterns, palette, parts, left, 1)
            path = folder / name
            if path.exists() and Image.open(path).convert("RGBA").tobytes() == image.tobytes():
                print(f"{name}: same as {path.parent.name}/{name}")
            else:
                image.save(roulette_dir / name)
                print(f"{name}: differs from {path.parent.name}/{name} (or it is missing); written to roulette/")
    xs = sorted(entry[3] for entry in found[REWARD_LIVES[0]])
    print(f"n UP sprite Xs {xs}; screen top = Roulette_xUpY + 1")
    return {"entries": found, "patterns": patterns}


# ---------------------------------------------------------------------------
# Checks against Mesen captures
# ---------------------------------------------------------------------------

def capture(path: Path) -> Image.Image:
    image = Image.open(path).convert("RGBA").crop((0, 0, SCREEN_WIDTH, PLAY_HEIGHT))
    pixels = image.load()
    white = tuple(((nes_colours.MESEN_WHITE >> s) & 0xFF) for s in (16, 8, 0)) + (255,)
    for y in range(image.height):
        for x in range(image.width):
            if pixels[x, y] == white:
                pixels[x, y] = (255, 255, 255, 255)
    return image


def differences(expected: Image.Image, actual: Image.Image) -> tuple[int, tuple | None]:
    count, first = 0, None
    a, b = expected.load(), actual.load()
    for y in range(expected.height):
        for x in range(expected.width):
            if a[x, y] != b[x, y]:
                count += 1
                first = first or (x, y)
    return count, first


def verify(captures: Path, rooms: dict, text: dict, toad, roulette: dict, reward: dict, rom, symbols):
    print("Checks against the Mesen captures (pixels that differ, first one):")
    for (suit, player), (scene, tiles, palette, picture) in rooms.items():
        folder = captures / f"{suit}{'_luigi' if player else ''}"
        if not (folder / "room.png").exists():
            print(f"  {folder.name}: no capture")
            continue
        screen = picture.convert("RGBA")
        screen.alpha_composite(text["box"], text["box_top_left"])
        patterns = room_patterns(rom, symbols, scene)
        row, column = text["text_cells"]
        for line_number, numbers in enumerate(text["lines"]):
            for index, number in enumerate(numbers):
                cell_row, cell_column = row + line_number, column + index
                draw_pattern(screen, patterns.background(number),
                             group_colours(palette, room_cell_group(tiles, cell_row, cell_column)),
                             cell_column * 8, screen_line_of_row(cell_row), False)
        draw_sprites(screen, patterns, palette, toad[0])
        print(f"  {folder.name}/room.png: {differences(screen, capture(folder / 'room.png'))}")
    holds = {"s000": (0, 0, 0), "s128": (128,) * 3, "s256": (256,) * 3, "s384": (384,) * 3, "s001": (1,) * 3,
             "s100": (100,) * 3, "s300": (300,) * 3, "s511": (511,) * 3, "bands": (0, 170, 340),
             "bands2": (256, 64, 448)}
    folder = captures / "small"
    for name, scrolls in holds.items():
        path = folder / f"roulette_{name}.png"
        if path.exists():
            print(f"  small/{path.name}: {differences(screen_for(roulette, scrolls), capture(path))}")
    for lives, entries in reward["entries"].items():
        path = folder / f"reward_{lives}.png"
        if not path.exists():
            continue
        screen = screen_for(roulette, (0, 0, 0))
        moved = [(92, number, attributes, x) for _, number, attributes, x in entries]
        draw_sprites(screen, reward["patterns"], roulette["palette"], moved)
        print(f"  small/{path.name} (Roulette_xUpY 92): {differences(screen, capture(path))}")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--dasm", type=Path, default=export_level.DEFAULT_DASM)
    parser.add_argument("--resources", type=Path, required=True)
    parser.add_argument("--verify", type=Path, help="folder of emulator/capture_spade_game.lua captures")
    args = parser.parse_args()

    build_dir = Path(tempfile.gettempdir()) / "smb3-level-export"
    rom_bytes, symbols = export_level.build_rom(args.dasm, build_dir)
    rom = export_level.Rom(rom_bytes)
    room_dir = args.resources / "sprites" / "bonus" / "spade" / "room"
    roulette_dir = args.resources / "sprites" / "bonus" / "spade" / "roulette"
    font_dir = args.resources / "font" / "dialog"
    for folder in (room_dir, roulette_dir, font_dir):
        folder.mkdir(parents=True, exist_ok=True)

    layout_bank = export_level.label_banks(args.dasm)["Tile_Layout_TS15_TS16_TS17"]
    rooms = export_room(rom, symbols, layout_bank, room_dir)
    text = export_box_and_text(rom, symbols, rooms[("small", 0)], room_dir, font_dir)
    toad = export_toad(rom, symbols, rooms[("small", 0)], room_dir)
    roulette = export_roulette(rom, symbols, roulette_dir)
    for band, (first, last) in enumerate(roulette["bands"], 1):
        print(f"Band {band}: screen lines {first}-{last}, strip rows {first - FIRST_BAND_LINE}-{last - FIRST_BAND_LINE}")
    centres = roulette["centres"]
    print(f"Picture centres in the strip: {centres}")
    for slot in range(4):
        scroll = slot * SLOT_PIXELS
        centre = (slot + 1) * SLOT_PIXELS % 512
        if centre not in centres:
            sys.exit(f"No picture is centred at strip x {centre}")
        print(f"Slot {slot} (s = {scroll}): its picture, centred at strip x {centre}, shows centred at screen x "
              f"{(centre - scroll) % 512}")
    reward = export_reward(rom, symbols, roulette, args.resources, roulette_dir)
    if args.verify:
        verify(args.verify, rooms, text, toad, roulette, reward, rom, symbols)


if __name__ == "__main__":
    main()
