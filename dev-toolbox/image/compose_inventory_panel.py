"""Composes the open inventory panel (240 x 48, the size of hud/hud_base.png) from the status bar's CHR banks.

The panel's tiles are the ones the game writes when the inventory flips open: the frame, "WORLD", the player's
lives' cross, with the item spaces left empty. Colour index 1 is black, 2 white and 3 the panel's
salmon; index 0, the blank tile, is black. The world, the lives, the initial and the items are drawn over it at
run time.

    python image/compose_inventory_panel.py --output ../src/main/resources/hud/inventory_base.png

See kb/inventory.md, "Assets".
"""
import argparse
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "level"))

from extract_chr_sprite import read_tile  # noqa: E402
from export_level import NES_PALETTE  # noqa: E402

DEFAULT_DASM = Path.home() / "Projects" / "smb3dasm"
FIRST_BANK = 92
BLANK = 0xFC
EMPTY = 0xFE
PANEL_COLOURS = [0x0F, 0x30, 0x36]

# Nametable rows 23 to 28, columns 1 to 30 (the HUD's 30 columns)
TOP_BAR = [0xA0] + [0xA1] * 28 + [0xA2]
MIDDLE_TOP = [0xA6, 0x70, 0x71, 0x72, 0x73, EMPTY, EMPTY, EMPTY] + [EMPTY] * 21 + [0xA7]
MIDDLE_BOTTOM = [0xA6, EMPTY, EMPTY, 0xFB, EMPTY, EMPTY, EMPTY, EMPTY] + [EMPTY] * 21 + [0xA7]
BOTTOM_BAR = [0xA8] + [0xA4] * 28 + [0xA5]
ROWS = [[BLANK] * 30, TOP_BAR, MIDDLE_TOP, MIDDLE_BOTTOM, BOTTOM_BAR, [BLANK] * 30]


def colour(index: int) -> tuple[int, int, int, int]:
    rgb = NES_PALETTE[0x0F if index == 0 else PANEL_COLOURS[index - 1]]
    return (rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, 255


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--dasm", type=Path, default=DEFAULT_DASM)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()

    banks = [Image.open(args.dasm / "CHR" / f"chr{FIRST_BANK + offset:03d}.pcx") for offset in range(4)]
    panel = Image.new("RGBA", (240, 48))
    for row, patterns in enumerate(ROWS):
        for column, pattern in enumerate(patterns):
            tile = read_tile(banks[pattern >> 6], pattern & 0x3F)
            for y in range(8):
                for x in range(8):
                    panel.putpixel((column * 8 + x, row * 8 + y), colour(tile[y][x]))
    args.output.parent.mkdir(parents=True, exist_ok=True)
    panel.save(args.output)
    print(f"Wrote {args.output}")


if __name__ == "__main__":
    main()
