"""Exports Toad's message board and its letters from the original game's own data.

Loads the standard Toad House layout (TOADL, tileset 7) with the game's tile loader, then draws the dialog box Toad
writes over the background (TDiagBox_R1-R3, 17 x 8 patterns at nametable $28C8) with the palettes of the tiles it
covers, and every letter of his standard message (ToadMsg_Standard, 6 rows of 15) with the palette of the box's
inside. The box is written into the lower nametable, which holds the scene's rows 15-26.

On the board, palette index 0, the backdrop ("no colour"), is written as PNG transparency, never as the backdrop's
colour (kb/sprites_extraction.md, "Extraction rules and pitfalls"). The game shows its own backdrop through it. The
letters are a font for use anywhere: their ink is opaque black, and the paper (the blank pattern's colour) is
transparent, so the game draws them over any background in black or in a colour of its choosing.

    python level/export_toad_house_message.py --resources ../src/main/resources --preview message.png

Writes <resources>/sprites/npc/toad/message_board.png (136 x 64) and one 8 x 8 PNG per character under
<resources>/font/dialog/ (lower_a.png, upper_p.png, period.png, space.png, ...). See kb/toad-house.md, "Toad's message".
"""
import argparse
import sys
import tempfile
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))

import export_level  # noqa: E402

OBJECT_BANK = 2
BOX_COLUMNS = 17
BOX_ROWS = 8
BOX_COLUMN = 8
BOX_ROW = 6
TEXT_COLUMN = 9
TEXT_ROW = 7
TEXT_COLUMNS = 15
TEXT_ROWS = 6
LOWER_NAMETABLE_FIRST_SCENE_ROW = 15
BLANK = 0xFE
TRANSPARENT = (0, 0, 0, 0)
INK = (0, 0, 0, 255)
# The English the message spells, row by row, as the disassembly annotates it
STANDARD_TEXT = [
    " Pick a box.   ",
    " Its contents  ",
    " will help you ",
    " on your way.  ",
    "               ",
    "               ",
]
NAMES = {".": "period", " ": "space", "!": "exclamation"}


def glyph_name(character: str) -> str:
    if character in NAMES:
        return NAMES[character]
    return ("upper_" if character.isupper() else "lower_") + character.lower()


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--dasm", type=Path, default=Path.home() / "Projects" / "smb3dasm")
    parser.add_argument("--resources", type=Path, required=True)
    parser.add_argument("--preview", type=Path, help="Also save the board with the whole message on it")
    args = parser.parse_args()

    build_dir = Path(tempfile.gettempdir()) / "smb3-level-export"
    rom_bytes, symbols = export_level.build_rom(args.dasm, build_dir)
    rom = export_level.Rom(rom_bytes)
    scene = export_level.Scene(rom, symbols, 7, symbols["TOADL"])
    tiles = scene.load_tiles(export_level.shuffled_random_pool(rom, symbols, 600))
    palettes = scene.bg_palettes()
    index = scene.header["bg_page_index"]
    first_page = rom.prg_byte(export_level.FIXED_BANK_8000, symbols["Level_BG_Pages1"] + index)
    second_page = rom.prg_byte(export_level.FIXED_BANK_8000, symbols["Level_BG_Pages2"] + index)

    def pattern(number: int):
        page = first_page if number < 0x80 else second_page
        return rom.pattern(page + ((number & 0x7F) >> 6), number & 0x3F)

    def palette_at(column: int, row: int):
        tile = tiles[LOWER_NAMETABLE_FIRST_SCENE_ROW + row // 2][column // 2]
        return palettes[tile >> 6]

    def draw(image: Image.Image, number: int, palette, x: int, y: int):
        pixels = image.load()
        bits = pattern(number)
        for dy in range(8):
            for dx in range(8):
                index = bits[dy][dx]
                pixels[x + dx, y + dy] = TRANSPARENT if index == 0 else tuple(palette[index]) + (255,)

    box_rows = rom.prg(OBJECT_BANK, symbols["TDiagBox_R1"], BOX_COLUMNS * 3)
    layout = [box_rows[0:17]] + [box_rows[17:34]] * (BOX_ROWS - 2) + [box_rows[34:51]]
    board = Image.new("RGBA", (BOX_COLUMNS * 8, BOX_ROWS * 8))
    for row in range(BOX_ROWS):
        for column in range(BOX_COLUMNS):
            draw(board, layout[row][column], palette_at(BOX_COLUMN + column, BOX_ROW + row), column * 8, row * 8)

    message = rom.prg(OBJECT_BANK, symbols["ToadMsg_Standard"], TEXT_COLUMNS * TEXT_ROWS)
    inside = {tuple(palette_at(TEXT_COLUMN + c, TEXT_ROW + r)) for r in range(TEXT_ROWS) for c in range(TEXT_COLUMNS)}
    if len(inside) != 1:
        sys.exit(f"The box's inside has {len(inside)} palettes; the letters need one")
    text_palette = list(next(iter(inside)))
    glyphs = {}
    for row in range(TEXT_ROWS):
        for column in range(TEXT_COLUMNS):
            character = STANDARD_TEXT[row][column]
            number = message[row * TEXT_COLUMNS + column]
            if (character == " ") != (number == BLANK):
                sys.exit(f"Row {row} column {column}: '{character}' does not match pattern ${number:02X}")
            if glyphs.setdefault(character, number) != number:
                sys.exit(f"'{character}' is drawn with two patterns")

    paper = {index for row in pattern(BLANK) for index in row}
    if len(paper) != 1:
        sys.exit(f"The blank pattern has {len(paper)} colours; the paper needs one")
    font = args.resources / "font" / "dialog"
    font.mkdir(parents=True, exist_ok=True)
    for character, number in sorted(glyphs.items()):
        glyph = Image.new("RGBA", (8, 8))
        bits = pattern(number)
        for y in range(8):
            for x in range(8):
                glyph.putpixel((x, y), TRANSPARENT if bits[y][x] in paper else INK)
        glyph.save(font / f"{glyph_name(character)}.png")
        print(f"'{character}' ${number:02X} -> {glyph_name(character)}.png")
    board_path = args.resources / "sprites" / "npc" / "toad" / "message_board.png"
    board_path.parent.mkdir(parents=True, exist_ok=True)
    board.save(board_path)
    print(f"Wrote {board_path}; the box's palette rows: {sorted(inside)}")

    if args.preview:
        # Over the backdrop colour, as the game shows it
        preview = Image.new("RGBA", board.size, tuple(text_palette[0]) + (255,))
        preview.alpha_composite(board)
        for row in range(TEXT_ROWS):
            for column in range(TEXT_COLUMNS):
                x = (TEXT_COLUMN - BOX_COLUMN + column) * 8
                y = (TEXT_ROW - BOX_ROW + row) * 8
                name = glyph_name(STANDARD_TEXT[row][column])
                preview.alpha_composite(Image.open(font / f"{name}.png").convert("RGBA"), (x, y))
        preview.resize((preview.width * 4, preview.height * 4), Image.NEAREST).save(args.preview)
        print(f"Wrote {args.preview}")


if __name__ == "__main__":
    main()
