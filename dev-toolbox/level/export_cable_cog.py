"""Export the four animation frames of the cable cog (16 x 16 each) from the game's own data.

The cog is tile $D0 of tileset 4 (the "platform puller" at the end of a platform's path, as in 1-6). Like every
animated background tile it changes with the CHR bank of the background's second half, which the game cycles
through four banks, one every 8 ticks (kb/sprites_extraction/08-animated-background-tiles-the-shimmer-cycle.md).
This renders the tile with the level's tile layout and background palette once per bank, with palette index 0
transparent, through level/export_level.py's renderer.

Usage (from dev-toolbox):
    python level/export_cable_cog.py
    python level/export_cable_cog.py --output ../src/main/resources/sprites/object/cable/cog/0

Outputs frame_0.png .. frame_3.png in --output (default captures/output/cable_cog).
"""
import argparse
import sys
import tempfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from export_level import (  # noqa: E402
    DEFAULT_DASM,
    Rom,
    Scene,
    build_rom,
    level_files,
    label_banks,
    resolve_level_name,
    scene_index,
)

COG_TILE = 0xD0
LEVEL = "1-6"
ANIMATION_BANKS = (0x60, 0x62, 0x64, 0x66)
DEFAULT_OUTPUT = Path(__file__).resolve().parents[2] / "captures" / "output" / "cable_cog"


class BankOverride:
    """A ROM whose background second-half page, for the level's page index, reads as one animation bank."""

    def __init__(self, rom: Rom, address: int, bank: int):
        self.rom = rom
        self.address = address
        self.bank = bank

    def prg_byte(self, bank: int, address: int) -> int:
        if address == self.address:
            return self.bank
        return self.rom.prg_byte(bank, address)

    def __getattr__(self, name):
        return getattr(self.rom, name)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--dasm", type=Path, default=DEFAULT_DASM)
    parser.add_argument("--output", type=Path, default=DEFAULT_OUTPUT)
    args = parser.parse_args()

    dasm = args.dasm.expanduser()
    rom_bytes, symbols = build_rom(dasm, Path(tempfile.gettempdir()) / "smb3-level-export")
    rom = Rom(rom_bytes)
    files = level_files(dasm)
    index = scene_index(dasm, rom, symbols, label_banks(dasm), files)
    layout_label = resolve_level_name(dasm, LEVEL)
    tileset = index[layout_label]["tileset"]
    scene = Scene(rom, symbols, tileset, symbols[layout_label])
    pages_address = symbols["Level_BG_Pages2"] + scene.header["bg_page_index"]

    args.output.mkdir(parents=True, exist_ok=True)
    for frame, bank in enumerate(ANIMATION_BANKS):
        scene.rom = BankOverride(rom, pages_address, bank)
        image = scene.render([[COG_TILE]], transparent_backdrop=True)
        path = args.output / f"frame_{frame}.png"
        image.save(path)
        print(f"{path} (bank ${bank:02X})")


if __name__ == "__main__":
    main()
