#!/usr/bin/env python3
"""
Draw 16x16 "(coin)xN" overlays from the original game's graphics, to compose coin brick tile stamps in the editor.

  - The coin is the popping coin sprite (sprite patterns $48 over $49, chr004, its level colours), squashed from
    14 rows to 8 by dropping repeated middle rows.
  - The digits are the world map's level panel digits (map background patterns, the lower-right quarter of
    panels 1-9). The panels have no 0, so the 0 is the panel 8 without its middle bar.
  - The times sign is the map font's (background pattern $FB, chr023).

The coin fills the top half; the text sits in the bottom half, white with a black outline, and everything else is
transparent. A preview of each overlay on the plain brick frame is written next to it.

Examples:
  python image/generate_coin_count_overlays.py                  # x1 and x10
  python image/generate_coin_count_overlays.py --counts 1 5 10  # any counts that fit

Outputs (default captures/output/coin_overlays/): coin_x<N>.png, coin_x<N>_on_brick.png
"""
import argparse
import sys
import tempfile
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "level"))
from export_level import DEFAULT_DASM, NES_PALETTE, Rom, build_rom  # noqa: E402

sys.path.insert(0, str(Path(__file__).resolve().parent))
from nes_colours import rgba  # noqa: E402

PROJECT_ROOT = Path(__file__).resolve().parents[2]
DEFAULT_OUTPUT = PROJECT_ROOT / "captures" / "output" / "coin_overlays"
BRICK_FRAME = PROJECT_ROOT / "src" / "main" / "resources" / "sprites" / "object" / "brick" / "plain" / "frame_0.png"

SPRITE_BANK = 4
COIN_PATTERNS = (0x08, 0x09)
# NES colours of the coin's palette indices 1, 2 and 3: black shade, highlight, gold.
COIN_COLOURS = (0x0F, 0x36, 0x27)
COIN_ROWS = (1, 2, 4, 6, 9, 11, 13, 14)

MAP_BANK_80 = 22
MAP_BANK_C0 = 23
PANEL_DIGIT_PATTERNS = {1: 0x8F, 2: 0xA4, 3: 0xA5, 4: 0xA6, 5: 0xA7, 6: 0xC8, 7: 0xC9, 8: 0xCA, 9: 0xCB}
PANEL_DIGIT_INDEX = 2
TIMES_PATTERN = 0xFB
TIMES_INDEX = 1

WHITE = rgba(0x30)
BLACK = (0, 0, 0, 255)
TILE = 16
TEXT_TOP = 9


def map_pattern(rom: Rom, pattern: int) -> list[list[int]]:
    bank = MAP_BANK_80 if pattern < 0xC0 else MAP_BANK_C0
    return rom.pattern(bank, pattern & 0x3F)


def trimmed_mask(pattern: list[list[int]], index: int) -> list[list[bool]]:
    """The pixels of one colour index, cut to their bounding box."""
    mask = [[value == index for value in row] for row in pattern]
    rows = [y for y, row in enumerate(mask) if any(row)]
    columns = [x for x in range(len(mask[0])) if any(row[x] for row in mask)]
    return [row[columns[0]:columns[-1] + 1] for row in mask[rows[0]:rows[-1] + 1]]


def glyphs(rom: Rom) -> dict[str, list[list[bool]]]:
    # The pattern is the panel's lower-right quarter: its last column and last two rows are the panel's border
    found = {str(digit): trimmed_mask([row[:7] for row in map_pattern(rom, pattern)[:6]], PANEL_DIGIT_INDEX)
             for digit, pattern in PANEL_DIGIT_PATTERNS.items()}
    eight = found["8"]
    middle = next(y for y in range(1, len(eight) - 1) if all(eight[y]))
    found["0"] = [row if y != middle else [row[0]] + [False] * (len(row) - 2) + [row[-1]]
                  for y, row in enumerate(eight)]
    found["x"] = trimmed_mask(map_pattern(rom, TIMES_PATTERN), TIMES_INDEX)
    return found


def rgba(colour: int) -> tuple[int, int, int, int]:
    value = NES_PALETTE[colour & 0x3F]
    return (value >> 16) & 0xFF, (value >> 8) & 0xFF, value & 0xFF, 255


def mini_coin(rom: Rom) -> Image.Image:
    rows = rom.pattern(SPRITE_BANK, COIN_PATTERNS[0]) + rom.pattern(SPRITE_BANK, COIN_PATTERNS[1])
    colours = [None] + [rgba(colour) for colour in COIN_COLOURS]
    image = Image.new("RGBA", (8, len(COIN_ROWS)), (0, 0, 0, 0))
    for y, source in enumerate(COIN_ROWS):
        for x, value in enumerate(rows[source]):
            if value:
                image.putpixel((x, y), colours[value])
    return image


def text_mask(text: str, font: dict[str, list[list[bool]]]) -> list[list[bool]]:
    """The text's pixels, one blank column between glyphs, glyphs aligned on their bottom row."""
    height = max(len(font[character]) for character in text)
    mask = [[] for _ in range(height)]
    for number, character in enumerate(text):
        glyph = font[character]
        top = height - len(glyph)
        for y in range(height):
            if number:
                mask[y].append(False)
            mask[y].extend(glyph[y - top] if y >= top else [False] * len(glyph[0]))
    return mask


def overlay(count: int, coin: Image.Image, font: dict[str, list[list[bool]]]) -> Image.Image:
    image = Image.new("RGBA", (TILE, TILE), (0, 0, 0, 0))
    image.alpha_composite(coin, ((TILE - coin.width) // 2, 0))
    mask = text_mask(f"x{count}", font)
    width, height = len(mask[0]), len(mask)
    if width + 2 > TILE or TEXT_TOP + height + 1 > TILE:
        sys.exit(f"x{count} is {width} px wide: it does not fit a {TILE} px tile with its outline.")
    left = (TILE - width) // 2
    for y in range(-1, height + 1):
        for x in range(-1, width + 1):
            inside = 0 <= y < height and 0 <= x < width and mask[y][x]
            near = any(0 <= y + dy < height and 0 <= x + dx < width and mask[y + dy][x + dx]
                       for dy in (-1, 0, 1) for dx in (-1, 0, 1))
            if inside:
                image.putpixel((left + x, TEXT_TOP + y), WHITE)
            elif near:
                image.putpixel((left + x, TEXT_TOP + y), BLACK)
    return image


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--counts", type=int, nargs="+", default=[1, 10], help="the counts to draw (default 1 10)")
    parser.add_argument("--dasm", type=Path, default=DEFAULT_DASM)
    parser.add_argument("--output", type=Path, default=DEFAULT_OUTPUT)
    args = parser.parse_args()

    build_dir = Path(tempfile.gettempdir()) / "smb3-level-export"
    print(f"Assembling the ROM in {build_dir} ...")
    rom_bytes, _ = build_rom(args.dasm.expanduser(), build_dir)
    rom = Rom(rom_bytes)
    coin = mini_coin(rom)
    font = glyphs(rom)
    brick = Image.open(BRICK_FRAME).convert("RGBA")

    args.output.mkdir(parents=True, exist_ok=True)
    for count in args.counts:
        image = overlay(count, coin, font)
        image.save(args.output / f"coin_x{count}.png")
        preview = brick.copy()
        preview.alpha_composite(image)
        preview.save(args.output / f"coin_x{count}_on_brick.png")
    print(f"Wrote {len(args.counts)} overlay(s) to {args.output}")


if __name__ == "__main__":
    main()
