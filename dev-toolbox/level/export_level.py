#!/usr/bin/env python3
"""
Export one scene of an original level to PNG: the environment alone, the environment with the
starting position of every object in the scene's object list, and the environment with every
block that gives a reward when bumped (hidden ones included).

How it works:
  1. Assembles the disassembly with its bundled nesasm into a temp dir (ROM + symbol file).
  2. Runs the game's own level loader (LevelLoad_ByTileset) in a small 6502 emulator, so the
     tile memory ends up exactly as the game builds it.
  3. Draws every 16x16 tile from the tileset's tile layout, the level's BG CHR banks and its
     BG palette, then overlays the object list.
  4. Classifies every tile with the game's own bump tables (Level_ActionTiles, LATP_PowerUps)
     to find the reward blocks.

Examples:
  python level/export_level.py --level 1-3
  python level/export_level.py --level 1-3 --scene alt          # the coin heaven of 1-3
  python level/export_level.py --layout W103L --objects W103O --tileset 1
  python level/export_level.py --list                           # every level file name
  python level/export_level.py --level 1-3 --random-frames 1234 # other random cloud positions

Outputs (default captures/output/levels/<name>/):
  <name>_environment.png, <name>_objects.png, <name>_reward_blocks.png, <name>_objects.json
"""
import argparse
import json
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

PROJECT_ROOT = Path(__file__).resolve().parents[2]
DEFAULT_DASM = Path.home() / "Projects" / "smb3dasm"
DEFAULT_OUTPUT = PROJECT_ROOT / "captures" / "output" / "levels"

PRG_BANK_SIZE = 8192
CHR_BANK_SIZE = 1024
PRG_BANKS = 32
HEADER_SIZE = 16
FIXED_BANK_8000 = 30
FIXED_BANK_E000 = 31
PALETTE_BANK = 27
OBJECTS_BANK = 6

HORIZONTAL_SCREEN_BYTES = 0x1B0
HORIZONTAL_ROWS = 27
VERTICAL_SCREEN_BYTES = 0xF0
VERTICAL_ROWS_PER_SCREEN = 15
COLUMNS_PER_SCREEN = 16

# Random_Pool is seeded with this on the title screen and shuffled by Randomize once per frame from then on.
# Some generators (e.g. the 60 random power-up clouds of Plains levels) draw from it, so their placement depends
# on how many frames have passed; a zero pool stays zero and puts them all on the top-left cell.
TITLE_RANDOM_SEED = 0x88
RANDOM_POOL_SIZE = 10
DEFAULT_RANDOM_FRAMES = 13

# Groups of Level_ActionTiles (prg008): 0-3 react to any hit, 4-6 only to a hit from below, and 5-6 are the
# invisible blocks (coin/1-up/coin-heaven note, and the plain note block).
ACTION_TILE_GROUPS = 7
UPWARD_ACTION_TILE_GROUPS = (4, 5, 6)
HIDDEN_ACTION_TILE_GROUPS = (5, 6)
# LATP_PowerUps codes; 0 (nothing) and 6 (plain brick) give no reward.
BLOCK_REWARDS = {
    1: "mushroom_or_flower",
    2: "mushroom_or_leaf",
    3: "star",
    4: "coin",
    5: "coin_or_star",
    7: "vine",
    8: "ten_coins",
    9: "one_up",
    10: "p_switch",
}
# LATR_BlockResult value that turns the bumped tile into a coin-heaven launcher note block.
COIN_HEAVEN_NOTE_RESULT = 0x10

# Mesen's default 2C02 palette, so exports match Mesen screenshots.
NES_PALETTE = [
    0x666666, 0x002A88, 0x1412A7, 0x3B00A4, 0x5C007E, 0x6E0040, 0x6C0600, 0x561D00,
    0x333500, 0x0B4800, 0x005200, 0x004F08, 0x00404D, 0x000000, 0x000000, 0x000000,
    0xADADAD, 0x155FD9, 0x4240FF, 0x7527FE, 0xA01ACC, 0xB71E7B, 0xB53120, 0x994E00,
    0x6B6D00, 0x388700, 0x0C9300, 0x008F32, 0x007C8D, 0x000000, 0x000000, 0x000000,
    0xFFFEFF, 0x64B0FF, 0x9290FF, 0xC676FF, 0xF36AFF, 0xFE6ECC, 0xFE8170, 0xEA9E22,
    0xBCBE00, 0x88D800, 0x5CE430, 0x45E082, 0x48CDDE, 0x4F4F4F, 0x000000, 0x000000,
    0xFFFEFF, 0xC0DFFF, 0xD3D2FF, 0xE8C8FF, 0xFBC2FF, 0xFEC4EA, 0xFECCC5, 0xF7D8A5,
    0xE4E594, 0xCFEF96, 0xBDF4AB, 0xB3F3CC, 0xB5EBF2, 0xB8B8B8, 0x000000, 0x000000,
]


# ---------------------------------------------------------------------------
# Build and symbols
# ---------------------------------------------------------------------------

def build_rom(dasm: Path, build_dir: Path) -> tuple[bytes, dict[str, int]]:
    if build_dir.exists():
        shutil.rmtree(build_dir)
    build_dir.mkdir(parents=True)
    shutil.copy2(dasm / "smb3.asm", build_dir)
    shutil.copy2(dasm / "nesasm.exe", build_dir)
    shutil.copytree(dasm / "PRG", build_dir / "PRG")
    (build_dir / "CHR").mkdir()
    for pcx in (dasm / "CHR").glob("*.pcx"):
        shutil.copy2(pcx, build_dir / "CHR")
    result = subprocess.run(
        [str(build_dir / "nesasm.exe"), "-l", "0", "smb3.asm"],
        cwd=build_dir, capture_output=True, text=True,
    )
    rom_path = build_dir / "smb3.nes"
    if not rom_path.exists():
        sys.exit(f"nesasm failed:\n{result.stdout}\n{result.stderr}")
    symbols = {}
    for line in (build_dir / "smb3.fns").read_text().splitlines():
        match = re.match(r"^(\w+)\s*=\s*\$([0-9A-Fa-f]+)", line)
        if match:
            symbols[match.group(1)] = int(match.group(2), 16)
    return rom_path.read_bytes(), symbols


def label_banks(dasm: Path) -> dict[str, int]:
    """Maps every code/data label to the PRG bank its source file is assembled into."""
    banks = {}
    for bank in range(PRG_BANKS):
        root = dasm / "PRG" / f"prg{bank:03d}.asm"
        pending = [root]
        while pending:
            path = pending.pop()
            if not path.exists():
                path = path.with_suffix(".asm")
            if not path.exists():
                continue
            for line in path.read_text(errors="replace").splitlines():
                code = line.split(";", 1)[0]
                label = re.match(r"^\s*([A-Za-z_]\w*):", code)
                if label:
                    banks.setdefault(label.group(1), bank)
                include = re.search(r'\.include\s+"([^"]+)"', code)
                if include:
                    pending.append(dasm / include.group(1))
    return banks


def object_names(dasm: Path) -> dict[int, str]:
    names = {}
    for line in (dasm / "smb3.asm").read_text(errors="replace").splitlines():
        match = re.match(r"^(OBJ_\w+)\s*=\s*\$([0-9A-Fa-f]+)", line)
        if match:
            names.setdefault(int(match.group(2), 16), match.group(1))
    return names


# ---------------------------------------------------------------------------
# Level lookup
# ---------------------------------------------------------------------------

def level_files(dasm: Path) -> dict[str, str]:
    """Maps a level file name (e.g. 'Plains/1-3') to the label it is included under."""
    found = {}
    for path in (dasm / "PRG").rglob("*.asm"):
        for line in path.read_text(errors="replace").splitlines():
            match = re.match(r'^\s*(\w+):\s*\.include\s+"PRG/levels/([^"]+?)(?:\.asm)?"', line)
            if match:
                found[match.group(2)] = match.group(1)
    return found


def resolve_level_name(dasm: Path, name: str) -> str:
    files = level_files(dasm)
    matches = [key for key in files if key == name or key.split("/")[-1] == name]
    if not matches:
        sys.exit(f"No level file called {name!r}. Use --list to see them.")
    if len(matches) > 1:
        sys.exit(f"{name!r} is ambiguous: {', '.join(sorted(matches))}. Use the Theme/name form.")
    return files[matches[0]]


def map_entry_for(dasm: Path, layout_label: str) -> tuple[str, int] | None:
    """Finds a layout on a world map's level tables: returns (objects label, tileset)."""
    for path in sorted((dasm / "PRG" / "maps").glob("World*S.asm")):
        text = path.read_text(errors="replace")
        tables = {}
        for kind in ("ByRowType", "ObjSets", "LevelLayout"):
            # A table is split into one line per map screen: W3_LevelLayout, W3_LevelLayout_S2, ...
            for match in re.finditer(rf"^W\d_{kind}(?:_S\d)?:\s*\.(?:byte|word)\s+(.+)$", text, re.MULTILINE):
                items = [item.strip() for item in match.group(1).split(";")[0].split(",")]
                tables.setdefault(kind, []).extend(items)
        layouts = tables.get("LevelLayout", [])
        if layout_label in layouts:
            index = layouts.index(layout_label)
            tileset = int(tables["ByRowType"][index].lstrip("$"), 16) & 0x0F
            return tables["ObjSets"][index], tileset
    return None


def object_address(label: str, symbols: dict[str, int]) -> int | None:
    """An object list's address from its label, or from a literal `$hex` address as some map tables give."""
    if label.startswith("$"):
        return int(label[1:], 16)
    return symbols.get(label)


def alternate_of(rom: "Rom", symbols: dict[str, int], banks: dict[str, int], files: dict[str, str],
                 layout_label: str, tileset: int) -> tuple[str, int, int] | None:
    """The scene a layout's header links to, as (layout label, objects address, tileset), when the link is a
    real level file in the banks its tileset maps; None for a header that links nowhere."""
    try:
        header = Scene(rom, symbols, tileset, symbols[layout_label]).header
        alt_tileset = header["alt_tileset"]
        alt_banks = (rom.prg_byte(FIXED_BANK_8000, symbols["PAGE_A000_ByTileset"] + alt_tileset),
                     rom.prg_byte(FIXED_BANK_8000, symbols["PAGE_C000_ByTileset"] + alt_tileset))
    except (IndexError, KeyError):
        return None
    for candidate in files.values():
        if (candidate != layout_label and symbols.get(candidate) == header["alt_layout"]
                and banks.get(candidate) in alt_banks):
            return candidate, header["alt_objects"], alt_tileset
    return None


def scene_index(dasm: Path, rom: "Rom", symbols: dict[str, int], banks: dict[str, int],
                files: dict[str, str]) -> dict[str, dict]:
    """Every layout a world map reaches, directly (scene 1) or through the alternate links of the layouts it
    reaches (scene 2, 3, ...), with the objects address and tileset it is loaded with."""
    index = {}
    pending = []
    for label in sorted(files.values()):
        entry = map_entry_for(dasm, label)
        objects = object_address(entry[0], symbols) if entry else None
        if objects is not None and label in symbols:
            index[label] = {"objects": objects, "tileset": entry[1], "parent": None, "scene": 1}
            pending.append(label)
    while pending:
        label = pending.pop(0)
        alternate = alternate_of(rom, symbols, banks, files, label, index[label]["tileset"])
        if alternate and alternate[0] not in index:
            index[alternate[0]] = {"objects": alternate[1], "tileset": alternate[2], "parent": label,
                                   "scene": index[label]["scene"] + 1}
            pending.append(alternate[0])
    return index


def describe_scene(entry: dict | None, names_by_label: dict[str, str]) -> str:
    if entry is None:
        return "not reached from a map: pass --objects and --tileset"
    where = f"objects ${entry['objects']:04X}, tileset {entry['tileset']}"
    if entry["parent"] is None:
        return f"scene 1 (on a map), {where}"
    return f"scene {entry['scene']}, alternate of {names_by_label.get(entry['parent'], entry['parent'])}, {where}"


# ---------------------------------------------------------------------------
# ROM access
# ---------------------------------------------------------------------------

class Rom:
    def __init__(self, data: bytes):
        self.data = data
        self.chr_base = HEADER_SIZE + PRG_BANKS * PRG_BANK_SIZE

    def prg(self, bank: int, address: int, length: int = 1) -> bytes:
        offset = HEADER_SIZE + bank * PRG_BANK_SIZE + (address & 0x1FFF)
        return self.data[offset:offset + length]

    def prg_byte(self, bank: int, address: int) -> int:
        return self.prg(bank, address)[0]

    def prg_word(self, bank: int, address: int) -> int:
        low, high = self.prg(bank, address, 2)
        return low | high << 8

    def pattern(self, kilobyte_bank: int, index: int) -> list[list[int]]:
        offset = self.chr_base + kilobyte_bank * CHR_BANK_SIZE + index * 16
        planes = self.data[offset:offset + 16]
        return [
            [((planes[y] >> (7 - x)) & 1) | (((planes[y + 8] >> (7 - x)) & 1) << 1) for x in range(8)]
            for y in range(8)
        ]


# ---------------------------------------------------------------------------
# 6502 emulator (official opcodes, MMC3 PRG banking, PPU/APU reads return 0)
# ---------------------------------------------------------------------------

class Cpu:
    C, Z, I, D, B, U, V, N = 1, 2, 4, 8, 16, 32, 64, 128

    def __init__(self, rom: Rom, a000_bank: int, c000_bank: int):
        self.rom = rom
        self.ram = bytearray(0x800)
        self.wram = bytearray(0x2000)
        self.registers = [0] * 8
        self.bank_select = 0x40
        self.registers[6] = c000_bank
        self.registers[7] = a000_bank
        self.slots = [0, 0, 0, 0]
        self.update_banks()
        self.a = self.x = self.y = 0
        self.sp = 0xFD
        self.p = self.I | self.U
        self.pc = 0
        self.opcodes = self.build_opcodes()

    def update_banks(self):
        r6, r7 = self.registers[6] % PRG_BANKS, self.registers[7] % PRG_BANKS
        if self.bank_select & 0x40:
            self.slots = [FIXED_BANK_8000, r7, r6, FIXED_BANK_E000]
        else:
            self.slots = [r6, r7, FIXED_BANK_8000, FIXED_BANK_E000]

    def read(self, address: int) -> int:
        address &= 0xFFFF
        if address < 0x2000:
            return self.ram[address & 0x7FF]
        if address < 0x6000:
            return 0
        if address < 0x8000:
            return self.wram[address - 0x6000]
        bank = self.slots[(address - 0x8000) >> 13]
        return self.rom.data[HEADER_SIZE + bank * PRG_BANK_SIZE + (address & 0x1FFF)]

    def write(self, address: int, value: int):
        address &= 0xFFFF
        value &= 0xFF
        if address < 0x2000:
            self.ram[address & 0x7FF] = value
        elif 0x6000 <= address < 0x8000:
            self.wram[address - 0x6000] = value
        elif 0x8000 <= address < 0xA000:
            if address & 1:
                self.registers[self.bank_select & 7] = value
            else:
                self.bank_select = value
            self.update_banks()

    def read_word(self, address: int) -> int:
        return self.read(address) | self.read(address + 1) << 8

    def read_word_zero_page(self, address: int) -> int:
        return self.read(address & 0xFF) | self.read((address + 1) & 0xFF) << 8

    def push(self, value: int):
        self.write(0x100 + self.sp, value)
        self.sp = (self.sp - 1) & 0xFF

    def pull(self) -> int:
        self.sp = (self.sp + 1) & 0xFF
        return self.read(0x100 + self.sp)

    def set_nz(self, value: int) -> int:
        value &= 0xFF
        self.p = (self.p & ~(self.N | self.Z)) | (value & self.N) | (self.Z if value == 0 else 0)
        return value

    def flag(self, mask: int, on: bool):
        self.p = (self.p | mask) if on else (self.p & ~mask)

    # Addressing modes return an effective address (or None for implied/accumulator).
    def fetch(self) -> int:
        value = self.read(self.pc)
        self.pc = (self.pc + 1) & 0xFFFF
        return value

    def fetch_word(self) -> int:
        low = self.fetch()
        return low | self.fetch() << 8

    def mode_address(self, mode: str):
        if mode == "imm":
            address = self.pc
            self.pc = (self.pc + 1) & 0xFFFF
            return address
        if mode == "zp":
            return self.fetch()
        if mode == "zpx":
            return (self.fetch() + self.x) & 0xFF
        if mode == "zpy":
            return (self.fetch() + self.y) & 0xFF
        if mode == "abs":
            return self.fetch_word()
        if mode == "abx":
            return (self.fetch_word() + self.x) & 0xFFFF
        if mode == "aby":
            return (self.fetch_word() + self.y) & 0xFFFF
        if mode == "izx":
            return self.read_word_zero_page(self.fetch() + self.x)
        if mode == "izy":
            return (self.read_word_zero_page(self.fetch()) + self.y) & 0xFFFF
        if mode == "ind":
            pointer = self.fetch_word()
            high = (pointer & 0xFF00) | ((pointer + 1) & 0xFF)
            return self.read(pointer) | self.read(high) << 8
        if mode == "rel":
            offset = self.fetch()
            return (self.pc + (offset - 256 if offset & 0x80 else offset)) & 0xFFFF
        return None

    def build_opcodes(self) -> dict[int, tuple[str, str]]:
        table = {}

        def add(name: str, pairs: dict[str, int]):
            for mode, code in pairs.items():
                table[code] = (name, mode)

        add("ADC", {"imm": 0x69, "zp": 0x65, "zpx": 0x75, "abs": 0x6D, "abx": 0x7D, "aby": 0x79, "izx": 0x61, "izy": 0x71})
        add("AND", {"imm": 0x29, "zp": 0x25, "zpx": 0x35, "abs": 0x2D, "abx": 0x3D, "aby": 0x39, "izx": 0x21, "izy": 0x31})
        add("ASL", {"acc": 0x0A, "zp": 0x06, "zpx": 0x16, "abs": 0x0E, "abx": 0x1E})
        add("BIT", {"zp": 0x24, "abs": 0x2C})
        add("CMP", {"imm": 0xC9, "zp": 0xC5, "zpx": 0xD5, "abs": 0xCD, "abx": 0xDD, "aby": 0xD9, "izx": 0xC1, "izy": 0xD1})
        add("CPX", {"imm": 0xE0, "zp": 0xE4, "abs": 0xEC})
        add("CPY", {"imm": 0xC0, "zp": 0xC4, "abs": 0xCC})
        add("DEC", {"zp": 0xC6, "zpx": 0xD6, "abs": 0xCE, "abx": 0xDE})
        add("EOR", {"imm": 0x49, "zp": 0x45, "zpx": 0x55, "abs": 0x4D, "abx": 0x5D, "aby": 0x59, "izx": 0x41, "izy": 0x51})
        add("INC", {"zp": 0xE6, "zpx": 0xF6, "abs": 0xEE, "abx": 0xFE})
        add("JMP", {"abs": 0x4C, "ind": 0x6C})
        add("JSR", {"abs": 0x20})
        add("LDA", {"imm": 0xA9, "zp": 0xA5, "zpx": 0xB5, "abs": 0xAD, "abx": 0xBD, "aby": 0xB9, "izx": 0xA1, "izy": 0xB1})
        add("LDX", {"imm": 0xA2, "zp": 0xA6, "zpy": 0xB6, "abs": 0xAE, "aby": 0xBE})
        add("LDY", {"imm": 0xA0, "zp": 0xA4, "zpx": 0xB4, "abs": 0xAC, "abx": 0xBC})
        add("LSR", {"acc": 0x4A, "zp": 0x46, "zpx": 0x56, "abs": 0x4E, "abx": 0x5E})
        add("ORA", {"imm": 0x09, "zp": 0x05, "zpx": 0x15, "abs": 0x0D, "abx": 0x1D, "aby": 0x19, "izx": 0x01, "izy": 0x11})
        add("ROL", {"acc": 0x2A, "zp": 0x26, "zpx": 0x36, "abs": 0x2E, "abx": 0x3E})
        add("ROR", {"acc": 0x6A, "zp": 0x66, "zpx": 0x76, "abs": 0x6E, "abx": 0x7E})
        add("SBC", {"imm": 0xE9, "zp": 0xE5, "zpx": 0xF5, "abs": 0xED, "abx": 0xFD, "aby": 0xF9, "izx": 0xE1, "izy": 0xF1})
        add("STA", {"zp": 0x85, "zpx": 0x95, "abs": 0x8D, "abx": 0x9D, "aby": 0x99, "izx": 0x81, "izy": 0x91})
        add("STX", {"zp": 0x86, "zpy": 0x96, "abs": 0x8E})
        add("STY", {"zp": 0x84, "zpx": 0x94, "abs": 0x8C})
        for name, code in {"BPL": 0x10, "BMI": 0x30, "BVC": 0x50, "BVS": 0x70,
                           "BCC": 0x90, "BCS": 0xB0, "BNE": 0xD0, "BEQ": 0xF0}.items():
            table[code] = (name, "rel")
        for name, code in {"BRK": 0x00, "RTI": 0x40, "RTS": 0x60, "PHP": 0x08, "PLP": 0x28, "PHA": 0x48,
                           "PLA": 0x68, "DEY": 0x88, "TAY": 0xA8, "INY": 0xC8, "INX": 0xE8, "CLC": 0x18,
                           "SEC": 0x38, "CLI": 0x58, "SEI": 0x78, "TYA": 0x98, "CLV": 0xB8, "CLD": 0xD8,
                           "SED": 0xF8, "TXA": 0x8A, "TXS": 0x9A, "TAX": 0xAA, "TSX": 0xBA, "DEX": 0xCA,
                           "NOP": 0xEA}.items():
            table[code] = (name, "imp")
        return table

    def compare(self, register: int, value: int):
        result = register - value
        self.flag(self.C, result >= 0)
        self.set_nz(result)

    def add(self, value: int):
        total = self.a + value + (self.p & self.C)
        self.flag(self.V, (~(self.a ^ value) & (self.a ^ total) & 0x80) != 0)
        self.flag(self.C, total > 0xFF)
        self.a = self.set_nz(total)

    def shift(self, name: str, mode: str, address):
        value = self.a if mode == "acc" else self.read(address)
        carry_in = self.p & self.C
        if name == "ASL":
            self.flag(self.C, value & 0x80)
            value = value << 1
        elif name == "LSR":
            self.flag(self.C, value & 1)
            value = value >> 1
        elif name == "ROL":
            self.flag(self.C, value & 0x80)
            value = (value << 1) | carry_in
        else:
            self.flag(self.C, value & 1)
            value = (value >> 1) | (carry_in << 7)
        value = self.set_nz(value)
        if mode == "acc":
            self.a = value
        else:
            self.write(address, value)

    def step(self):
        opcode = self.fetch()
        if opcode not in self.opcodes:
            raise RuntimeError(f"Unsupported opcode ${opcode:02X} at ${(self.pc - 1) & 0xFFFF:04X}")
        name, mode = self.opcodes[opcode]
        address = self.mode_address(mode)
        if name == "LDA":
            self.a = self.set_nz(self.read(address))
        elif name == "LDX":
            self.x = self.set_nz(self.read(address))
        elif name == "LDY":
            self.y = self.set_nz(self.read(address))
        elif name == "STA":
            self.write(address, self.a)
        elif name == "STX":
            self.write(address, self.x)
        elif name == "STY":
            self.write(address, self.y)
        elif name == "ADC":
            self.add(self.read(address))
        elif name == "SBC":
            self.add(self.read(address) ^ 0xFF)
        elif name == "AND":
            self.a = self.set_nz(self.a & self.read(address))
        elif name == "ORA":
            self.a = self.set_nz(self.a | self.read(address))
        elif name == "EOR":
            self.a = self.set_nz(self.a ^ self.read(address))
        elif name == "CMP":
            self.compare(self.a, self.read(address))
        elif name == "CPX":
            self.compare(self.x, self.read(address))
        elif name == "CPY":
            self.compare(self.y, self.read(address))
        elif name == "BIT":
            value = self.read(address)
            self.flag(self.Z, (self.a & value) == 0)
            self.flag(self.N, value & 0x80)
            self.flag(self.V, value & 0x40)
        elif name in ("ASL", "LSR", "ROL", "ROR"):
            self.shift(name, mode, address)
        elif name == "INC":
            self.write(address, self.set_nz(self.read(address) + 1))
        elif name == "DEC":
            self.write(address, self.set_nz(self.read(address) - 1))
        elif name == "INX":
            self.x = self.set_nz(self.x + 1)
        elif name == "INY":
            self.y = self.set_nz(self.y + 1)
        elif name == "DEX":
            self.x = self.set_nz(self.x - 1)
        elif name == "DEY":
            self.y = self.set_nz(self.y - 1)
        elif name == "TAX":
            self.x = self.set_nz(self.a)
        elif name == "TAY":
            self.y = self.set_nz(self.a)
        elif name == "TXA":
            self.a = self.set_nz(self.x)
        elif name == "TYA":
            self.a = self.set_nz(self.y)
        elif name == "TSX":
            self.x = self.set_nz(self.sp)
        elif name == "TXS":
            self.sp = self.x
        elif name == "PHA":
            self.push(self.a)
        elif name == "PLA":
            self.a = self.set_nz(self.pull())
        elif name == "PHP":
            self.push(self.p | self.B | self.U)
        elif name == "PLP":
            self.p = (self.pull() & ~self.B) | self.U
        elif name == "JMP":
            self.pc = address
        elif name == "JSR":
            return_address = (self.pc - 1) & 0xFFFF
            self.push(return_address >> 8)
            self.push(return_address & 0xFF)
            self.pc = address
        elif name == "RTS":
            low = self.pull()
            self.pc = ((self.pull() << 8 | low) + 1) & 0xFFFF
        elif name == "RTI":
            self.p = (self.pull() & ~self.B) | self.U
            low = self.pull()
            self.pc = self.pull() << 8 | low
        elif name == "BRK":
            raise RuntimeError(f"BRK at ${(self.pc - 1) & 0xFFFF:04X}")
        elif name in ("CLC", "SEC"):
            self.flag(self.C, name == "SEC")
        elif name in ("CLI", "SEI"):
            self.flag(self.I, name == "SEI")
        elif name in ("CLD", "SED"):
            self.flag(self.D, name == "SED")
        elif name == "CLV":
            self.flag(self.V, False)
        elif mode == "rel":
            taken = {
                "BPL": not self.p & self.N, "BMI": self.p & self.N,
                "BVC": not self.p & self.V, "BVS": self.p & self.V,
                "BCC": not self.p & self.C, "BCS": self.p & self.C,
                "BNE": not self.p & self.Z, "BEQ": self.p & self.Z,
            }[name]
            if taken:
                self.pc = address

    def call(self, address: int, limit: int = 50_000_000):
        sentinel = 0x5000
        self.push((sentinel - 1) >> 8)
        self.push((sentinel - 1) & 0xFF)
        self.pc = address
        steps = 0
        while self.pc != sentinel:
            self.step()
            steps += 1
            if steps > limit:
                raise RuntimeError(f"Level loader did not return after {limit} instructions")


# ---------------------------------------------------------------------------
# Scene
# ---------------------------------------------------------------------------

class Scene:
    def __init__(self, rom: Rom, symbols: dict[str, int], tileset: int, layout: int):
        self.rom = rom
        self.symbols = symbols
        self.tileset = tileset
        self.layout = layout
        self.a000_bank = rom.prg_byte(FIXED_BANK_8000, symbols["PAGE_A000_ByTileset"] + tileset)
        self.c000_bank = rom.prg_byte(FIXED_BANK_8000, symbols["PAGE_C000_ByTileset"] + tileset)
        self.header = self.read_header()

    def layout_byte(self, offset: int) -> int:
        bank = self.a000_bank if self.layout < 0xC000 else self.c000_bank
        return self.rom.prg_byte(bank, self.layout + offset)

    def layout_word(self, offset: int) -> int:
        return self.layout_byte(offset) | self.layout_byte(offset + 1) << 8

    def read_header(self) -> dict:
        byte4, byte5, byte6, byte7 = (self.layout_byte(offset) for offset in range(4, 8))
        return {
            "alt_layout": self.layout_word(0),
            "alt_objects": self.layout_word(2),
            "screens": (byte4 & 0x0F) + 1,
            "bg_palette": byte5 & 0x07,
            "vertical": bool(byte6 & 0x10),
            "alt_tileset": byte6 & 0x0F,
            "bg_page_index": byte7 & 0x1F,
        }

    def load_tiles(self, random_pool: bytes) -> list[list[int]]:
        cpu = Cpu(self.rom, self.a000_bank, self.c000_bank)
        for offset, value in enumerate(random_pool):
            cpu.write(self.symbols["Random_Pool"] + offset, value)
        cpu.write(self.symbols["Level_Tileset"], self.tileset)
        cpu.write(self.symbols["Level_LayPtr_AddrL"], self.layout & 0xFF)
        cpu.write(self.symbols["Level_LayPtr_AddrH"], self.layout >> 8)
        cpu.write(self.symbols["Level_JctCtl"], 0)
        cpu.call(self.symbols["LevelLoad_ByTileset"])
        memory = cpu.wram
        screens = self.header["screens"]
        if self.header["vertical"]:
            rows = screens * VERTICAL_ROWS_PER_SCREEN
            return [
                [memory[(row // VERTICAL_ROWS_PER_SCREEN) * VERTICAL_SCREEN_BYTES
                        + (row % VERTICAL_ROWS_PER_SCREEN) * COLUMNS_PER_SCREEN + column]
                 for column in range(COLUMNS_PER_SCREEN)]
                for row in range(rows)
            ]
        columns = screens * COLUMNS_PER_SCREEN
        return [
            [memory[(column // COLUMNS_PER_SCREEN) * HORIZONTAL_SCREEN_BYTES
                    + row * COLUMNS_PER_SCREEN + column % COLUMNS_PER_SCREEN]
             for column in range(columns)]
            for row in range(HORIZONTAL_ROWS)
        ]

    def bg_palettes(self) -> list[list[tuple[int, int, int]]]:
        pointer = self.rom.prg_word(PALETTE_BANK, self.symbols["Palette_By_Tileset"] + self.tileset * 2)
        colors = self.rom.prg(PALETTE_BANK, pointer + self.header["bg_palette"] * 16, 16)
        rgb = [((NES_PALETTE[c & 0x3F] >> 16) & 0xFF, (NES_PALETTE[c & 0x3F] >> 8) & 0xFF,
                NES_PALETTE[c & 0x3F] & 0xFF) for c in colors]
        return [[rgb[0]] + rgb[group * 4 + 1:group * 4 + 4] for group in range(4)]

    def render(self, tiles: list[list[int]], transparent_backdrop: bool = False) -> Image.Image:
        """Draws the tiles; with `transparent_backdrop`, palette index 0 is PNG transparency, not its colour."""
        layout_pointer = self.rom.prg_word(
            FIXED_BANK_8000, self.symbols["TileLayout_ByTileset"] + self.tileset * 2)
        layout = self.rom.prg(self.a000_bank, layout_pointer, 1024)
        index = self.header["bg_page_index"]
        first_page = self.rom.prg_byte(FIXED_BANK_8000, self.symbols["Level_BG_Pages1"] + index)
        second_page = self.rom.prg_byte(FIXED_BANK_8000, self.symbols["Level_BG_Pages2"] + index)
        palettes = self.bg_palettes()
        cache = {}

        def pattern(number: int):
            page = first_page if number < 0x80 else second_page
            key = (page, number)
            if key not in cache:
                cache[key] = self.rom.pattern(page + ((number & 0x7F) >> 6), number & 0x3F)
            return cache[key]

        height, width = len(tiles), len(tiles[0])
        image = Image.new("RGBA" if transparent_backdrop else "RGB", (width * 16, height * 16))
        pixels = image.load()
        for row in range(height):
            for column in range(width):
                tile = tiles[row][column]
                palette = palettes[tile >> 6]
                quarters = ((0, 0, layout[tile]), (0, 8, layout[256 + tile]),
                            (8, 0, layout[512 + tile]), (8, 8, layout[768 + tile]))
                for dx, dy, number in quarters:
                    bits = pattern(number)
                    for y in range(8):
                        line = bits[y]
                        for x in range(8):
                            index = line[x]
                            if transparent_backdrop:
                                colour = (0, 0, 0, 0) if index == 0 else tuple(palette[index]) + (255,)
                            else:
                                colour = palette[index]
                            pixels[column * 16 + dx + x, row * 16 + dy + y] = colour
        return image


def shuffled_random_pool(rom: Rom, symbols: dict[str, int], frames: int) -> bytes:
    """The random pool as the game leaves it `frames` frames after the title screen seeds it."""
    cpu = Cpu(rom, 0, 0)
    pool = symbols["Random_Pool"]
    cpu.write(pool, TITLE_RANDOM_SEED)
    for _ in range(frames):
        cpu.call(symbols["Randomize"])
    return bytes(cpu.read(pool + offset) for offset in range(RANDOM_POOL_SIZE))


def parse_random_pool(text: str) -> bytes:
    pool = bytes.fromhex(text.replace(" ", "").replace("$", ""))
    if len(pool) not in (RANDOM_POOL_SIZE - 1, RANDOM_POOL_SIZE):
        sys.exit(f"--random-pool takes {RANDOM_POOL_SIZE - 1} or {RANDOM_POOL_SIZE} bytes, got {len(pool)}.")
    if not any(pool[:RANDOM_POOL_SIZE - 1]):
        sys.exit("--random-pool must not be all zeros: the game's shuffle never leaves zero.")
    return pool


def read_objects(rom: Rom, address: int, names: dict[int, str], vertical: bool) -> list[dict]:
    objects = []
    offset = 1  # the first byte is not an object
    while True:
        object_id = rom.prg_byte(OBJECTS_BANK, address + offset)
        if object_id == 0xFF:
            return objects
        column = rom.prg_byte(OBJECTS_BANK, address + offset + 1)
        row = rom.prg_byte(OBJECTS_BANK, address + offset + 2)
        if vertical:
            x, y = column * 16, (row >> 4) * VERTICAL_ROWS_PER_SCREEN * 16 + (row & 0x0F) * 16
        else:
            x, y = column * 16, row * 16
        objects.append({
            "id": object_id,
            "name": names.get(object_id, f"OBJ_{object_id:02X}"),
            "column": column,
            "row": row,
            "x": x,
            "y": y,
        })
        offset += 3


def tile_names(dasm: Path) -> dict[int, str]:
    """Names of the tiles every level tileset shares (TILEA_*)."""
    names = {}
    for line in (dasm / "smb3.asm").read_text(errors="replace").splitlines():
        match = re.match(r"^(TILEA_\w+)\s*=\s*\$([0-9A-Fa-f]+)", line)
        if match:
            names.setdefault(int(match.group(2), 16), match.group(1))
    return names


def read_reward_blocks(rom: Rom, symbols: dict[str, int], banks: dict[str, int], tiles: list[list[int]],
                       names: dict[int, str]) -> list[dict]:
    """Every block in the tile grid that gives something when bumped, as the game's bump logic classifies it.

    Level_ActionTiles holds one base tile per group, Level_ActionTiles_Range the group's size, and
    Level_ActionTiles_OffFix where the group starts in LATP_PowerUps (reward code) and LATR_BlockResult (tile
    left behind). The desert-only last group is left out: it never gives anything.
    """
    bank = banks["Level_ActionTiles"]
    bases = rom.prg(bank, symbols["Level_ActionTiles"], ACTION_TILE_GROUPS)
    ranges = rom.prg(bank, symbols["Level_ActionTiles_Range"], ACTION_TILE_GROUPS)
    fixes = rom.prg(bank, symbols["Level_ActionTiles_OffFix"], ACTION_TILE_GROUPS)

    def classify(tile: int) -> tuple[int, int, int] | None:
        for group in range(ACTION_TILE_GROUPS - 1, -1, -1):
            relative = (tile - bases[group]) & 0xFF
            if relative < ranges[group]:
                index = relative + fixes[group]
                return (group, rom.prg_byte(bank, symbols["LATP_PowerUps"] + index),
                        rom.prg_byte(bank, symbols["LATR_BlockResult"] + index))
        return None

    blocks = []
    for row, line in enumerate(tiles):
        for column, tile in enumerate(line):
            found = classify(tile)
            if found is None:
                continue
            group, code, result = found
            hidden = group in HIDDEN_ACTION_TILE_GROUPS
            reward = BLOCK_REWARDS.get(code)
            if reward is None and hidden and result == COIN_HEAVEN_NOTE_RESULT:
                reward = "coin_heaven_note"
            if reward is None:
                continue
            blocks.append({
                "tile": f"${tile:02X}",
                "name": names.get(tile, f"TILE_{tile:02X}"),
                "reward": reward,
                "hidden": hidden,
                "upward_hit_only": group in UPWARD_ACTION_TILE_GROUPS,
                "column": column,
                "row": row,
                "x": column * 16,
                "y": row * 16,
            })
    return blocks


def draw_reward_blocks(environment: Image.Image, blocks: list[dict], scale: int) -> Image.Image:
    image = environment.copy()
    draw = ImageDraw.Draw(image, "RGBA")
    font = ImageFont.load_default(size=max(8, 5 * scale))
    for number, block in enumerate(blocks):
        x, y = block["x"] * scale, block["y"] * scale
        size = 16 * scale
        color = (255, 0, 255) if block["hidden"] else (255, 200, 0)
        draw.rectangle([x, y, x + size - 1, y + size - 1], fill=color + (90,), outline=color + (255,),
                       width=max(1, scale // 2))
        label = block["reward"] + (" (hidden)" if block["hidden"] else "")
        text_y = y - (number % 2 + 1) * (5 * scale + 2)
        box = draw.textbbox((x, text_y), label, font=font)
        draw.rectangle([box[0] - 1, box[1] - 1, box[2] + 1, box[3] + 1], fill=(0, 0, 0, 170))
        draw.text((x, text_y), label, fill=(255, 255, 255, 255), font=font)
    return image


def draw_objects(environment: Image.Image, objects: list[dict], scale: int) -> Image.Image:
    image = environment.copy()
    draw = ImageDraw.Draw(image, "RGBA")
    font = ImageFont.load_default(size=max(8, 5 * scale))
    for number, entry in enumerate(objects):
        x, y = entry["x"] * scale, entry["y"] * scale
        size = 16 * scale
        draw.rectangle([x, y, x + size - 1, y + size - 1], fill=(255, 0, 0, 90), outline=(255, 0, 0, 255),
                       width=max(1, scale // 2))
        label = entry["name"].removeprefix("OBJ_")
        text_y = y - (number % 2 + 1) * (5 * scale + 2)
        box = draw.textbbox((x, text_y), label, font=font)
        draw.rectangle([box[0] - 1, box[1] - 1, box[2] + 1, box[3] + 1], fill=(0, 0, 0, 170))
        draw.text((x, text_y), label, fill=(255, 255, 255, 255), font=font)
    return image


# ---------------------------------------------------------------------------
# Main
# ---------------------------------------------------------------------------

def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    target = parser.add_mutually_exclusive_group(required=True)
    target.add_argument("--level", help="level file name, e.g. 1-3 or Plains/1-3")
    target.add_argument("--layout", help="layout label, e.g. W103L")
    target.add_argument("--list", action="store_true", help="list every level file name and its label")
    parser.add_argument("--objects", help="object list label (default: from the world map tables)")
    parser.add_argument("--tileset", type=int, help="tileset number (default: from the world map tables)")
    parser.add_argument("--scene", choices=("main", "alt"), default="main",
                        help="main scene, or the alternate scene the layout header links to")
    parser.add_argument("--dasm", type=Path, default=DEFAULT_DASM)
    parser.add_argument("--output", type=Path, help=f"output dir (default {DEFAULT_OUTPUT}/<name>)")
    parser.add_argument("--name", help="output file prefix (default: level name and scene)")
    parser.add_argument("--scale", type=int, default=1, help="integer upscale of both PNGs")
    parser.add_argument("--palette", type=Path, help="a 192-byte .pal file (e.g. exported from Mesen) to use "
                        "instead of the built-in Mesen default palette")
    randomness = parser.add_mutually_exclusive_group()
    randomness.add_argument("--random-frames", type=int, default=DEFAULT_RANDOM_FRAMES,
                            help="frames of random-pool shuffling since the title screen, which decides where "
                            f"random decorations such as Plains power-up clouds land (default {DEFAULT_RANDOM_FRAMES})")
    randomness.add_argument("--random-pool", type=parse_random_pool,
                            help="exact Random_Pool bytes in hex (RAM $0781-$078A, e.g. read in Mesen at a breakpoint "
                            "on LevelLoad_ByTileset) to reproduce one particular load")
    args = parser.parse_args()

    dasm = args.dasm.expanduser()
    if args.palette:
        data = args.palette.read_bytes()[:192]
        NES_PALETTE[:] = [data[i] << 16 | data[i + 1] << 8 | data[i + 2] for i in range(0, 192, 3)]

    build_dir = Path(tempfile.gettempdir()) / "smb3-level-export"
    print(f"Assembling the ROM in {build_dir} ...", file=sys.stderr)
    rom_bytes, symbols = build_rom(dasm, build_dir)
    rom = Rom(rom_bytes)
    banks = label_banks(dasm)
    files = level_files(dasm)
    index = scene_index(dasm, rom, symbols, banks, files)

    if args.list:
        names_by_label = {label: name for name, label in files.items()}
        for name, label in sorted(files.items()):
            print(f"{name:28} {label:18} {describe_scene(index.get(label), names_by_label)}")
        return

    layout_label = resolve_level_name(dasm, args.level) if args.level else args.layout
    if layout_label not in symbols:
        sys.exit(f"No layout called {layout_label!r}.")
    if args.scene == "alt":
        entry = index.get(layout_label)
        alternate = alternate_of(rom, symbols, banks, files, layout_label, entry["tileset"]) if entry else None
        if alternate is None:
            sys.exit(f"{layout_label} has no alternate scene. Use --list to see every scene and how it is reached.")
        layout_label = alternate[0]
    entry = index.get(layout_label)
    objects_address = object_address(args.objects, symbols) if args.objects else (entry and entry["objects"])
    tileset = args.tileset if args.tileset is not None else (entry and entry["tileset"])
    if objects_address is None or tileset is None:
        sys.exit(f"{layout_label} is not reached from any world map, not even as another level's alternate "
                 "scene: pass --objects and --tileset.")

    names = object_names(dasm)
    scene = Scene(rom, symbols, tileset, symbols[layout_label])
    random_pool = args.random_pool or shuffled_random_pool(rom, symbols, args.random_frames)
    if banks.get(layout_label) not in (scene.a000_bank, scene.c000_bank):
        print(f"Warning: {layout_label} is in bank {banks.get(layout_label)}, "
              f"not in the banks tileset {tileset} maps ({scene.a000_bank}, {scene.c000_bank}).")

    level_name = args.name or f"{(args.level or layout_label).replace('/', '_')}_{args.scene}"
    output = args.output or DEFAULT_OUTPUT / level_name
    output.mkdir(parents=True, exist_ok=True)

    try:
        tiles = scene.load_tiles(random_pool)
    except RuntimeError as error:
        sys.exit(f"The game's loader failed on {layout_label} with tileset {tileset} ({error}): the tileset is "
                 "probably not the one this layout is drawn with.")
    environment = scene.render(tiles)
    if args.scale > 1:
        environment = environment.resize((environment.width * args.scale, environment.height * args.scale),
                                         Image.NEAREST)
    objects = read_objects(rom, objects_address, names, scene.header["vertical"])
    with_objects = draw_objects(environment, objects, args.scale)
    reward_blocks = read_reward_blocks(rom, symbols, banks, tiles, tile_names(dasm))
    with_reward_blocks = draw_reward_blocks(environment, reward_blocks, args.scale)

    environment.save(output / f"{level_name}_environment.png")
    with_objects.save(output / f"{level_name}_objects.png")
    with_reward_blocks.save(output / f"{level_name}_reward_blocks.png")
    (output / f"{level_name}_objects.json").write_text(json.dumps({
        "layout": f"${scene.layout:04X}",
        "tileset": scene.tileset,
        "header": scene.header,
        "random_pool": random_pool.hex(" ").upper(),
        "tiles": [" ".join(f"{tile:02X}" for tile in row) for row in tiles],
        "objects": objects,
        "reward_blocks": reward_blocks,
    }, indent=2))
    hidden = sum(block["hidden"] for block in reward_blocks)
    print(f"Tileset {scene.tileset}, {scene.header['screens']} screens"
          f"{' (vertical)' if scene.header['vertical'] else ''}, {len(objects)} objects, "
          f"{len(reward_blocks)} reward blocks ({hidden} hidden)")
    print(f"Wrote {output}")


if __name__ == "__main__":
    main()

