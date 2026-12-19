#!/usr/bin/env python3
"""
Compose a sprite from the original game's CHR banks and colour it with Mesen's default palette, white kept as
FFFFFF (`nes_colours.py`).

A layout is rows of sprites separated by "/". Each sprite is a pattern number in hex (8x16 mode: the even tile
over the odd one), optionally followed by "h", "v" or "hv" to flip it, or "-" for a blank sprite. The composite is
pasted on a canvas (by default its own size) and saved as an RGBA PNG with colour index 0 transparent.

Examples:
  python image/extract_chr_sprite.py --bank 78 --first-pattern 80 --layout "B1 B3 / B5 B7" \
      --colours 0F 30 2A --canvas 16x32 --at 0,8 --output out.png
  python image/extract_chr_sprite.py --bank 78 --first-pattern 80 --layout "89 8B" --colours 0F 30 16 \
      --output boomerang.png
"""
import argparse
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from nes_colours import project_rgb  # noqa: E402

DEFAULT_DASM = Path.home() / "Projects" / "smb3dasm"
TILES_PER_ROW = 16
TILE_SIZE = 8
TILES_PER_BANK = 64


def read_tile(bank: Image.Image, local_index: int) -> list[list[int]]:
    column = local_index % TILES_PER_ROW
    row = local_index // TILES_PER_ROW
    return [
        [bank.getpixel((column * TILE_SIZE + x, row * TILE_SIZE + y)) for x in range(TILE_SIZE)]
        for y in range(TILE_SIZE)
    ]


def read_sprite(bank: Image.Image, pattern: int, first_pattern: int, tall: bool) -> list[list[int]]:
    if not tall:
        return read_tile(bank, (pattern - first_pattern) % TILES_PER_BANK)
    top = read_tile(bank, ((pattern & 0xFE) - first_pattern) % TILES_PER_BANK)
    bottom = read_tile(bank, ((pattern | 1) - first_pattern) % TILES_PER_BANK)
    return top + bottom


def flip(pixels: list[list[int]], horizontal: bool, vertical: bool) -> list[list[int]]:
    rows = [list(reversed(row)) if horizontal else list(row) for row in pixels]
    return list(reversed(rows)) if vertical else rows


def compose(bank: Image.Image, layout: str, first_pattern: int, tall: bool) -> list[list[int]]:
    height = 2 * TILE_SIZE if tall else TILE_SIZE
    composite = []
    for row_spec in layout.split("/"):
        tokens = row_spec.split()
        row_pixels = [[] for _ in range(height)]
        for token in tokens:
            if token == "-":
                sprite = [[0] * TILE_SIZE for _ in range(height)]
            else:
                digits = token.rstrip("hv")
                flags = token[len(digits):]
                sprite = flip(read_sprite(bank, int(digits, 16), first_pattern, tall), "h" in flags, "v" in flags)
            for y in range(height):
                row_pixels[y].extend(sprite[y])
        composite.extend(row_pixels)
    return composite


def to_image(pixels: list[list[int]], colours: list[int]) -> Image.Image:
    height = len(pixels)
    width = len(pixels[0])
    image = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    for y in range(height):
        for x in range(width):
            index = pixels[y][x]
            if index == 0:
                continue
            rgb = project_rgb(colours[index - 1])
            image.putpixel((x, y), ((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, 255))
    return image


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--bank", type=int, required=True, help="CHR bank number, e.g. 78 for chr078.pcx")
    parser.add_argument("--first-pattern", default="0", help="pattern number of the bank's first tile, in hex")
    parser.add_argument("--layout", required=True, help='rows of hex patterns, e.g. "B1 B3 / B5 B7"')
    parser.add_argument("--colours", nargs=3, required=True, help="NES colours of indices 1, 2 and 3, in hex")
    parser.add_argument("--short", action="store_true", help="8x8 sprites instead of 8x16")
    parser.add_argument("--canvas", help="output size WxH; defaults to the composite's size")
    parser.add_argument("--at", default="0,0", help="where the composite's top-left goes on the canvas")
    parser.add_argument("--dasm", type=Path, default=DEFAULT_DASM)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()

    bank = Image.open(args.dasm / "CHR" / f"chr{args.bank:03d}.pcx")
    pixels = compose(bank, args.layout, int(args.first_pattern, 16), not args.short)
    sprite = to_image(pixels, [int(colour, 16) for colour in args.colours])

    if args.canvas:
        width, height = (int(value) for value in args.canvas.lower().split("x"))
        x, y = (int(value) for value in args.at.split(","))
        canvas = Image.new("RGBA", (width, height), (0, 0, 0, 0))
        canvas.paste(sprite, (x, y))
        sprite = canvas

    args.output.parent.mkdir(parents=True, exist_ok=True)
    sprite.save(args.output)
    print(f"{args.output} {sprite.size[0]}x{sprite.size[1]}")


if __name__ == "__main__":
    main()
