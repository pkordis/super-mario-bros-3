#!/usr/bin/env python3
"""
Extract Boom Boom's frames, the ? ball and the explosion star from the original game's CHR banks, in the plain and
the fortress sprite palettes, into the project's sprite folders. The squashed frame is also made in each of the four sprite
palettes, for the flashing before the explosion.

Boom Boom is 32x32: a 16x32 body two 8x16 sprites wide, its right column the left one mirrored, drawn 8 pixels in,
and an arm on each side (the right one mirrored), each 8x16 with its own drop per frame. Patterns $40-$7F come from
bank 4, $80-$BF from bank 77 and $C0-$FF from bank 51 while Boom Boom shows; the ball's $80-$BF from bank 19.
See kb/boom-boom.md, "The sprites".

  python image/extract_boom_boom.py
"""
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from extract_chr_sprite import flip, read_sprite, to_image  # noqa: E402

DASM = Path.home() / "Projects" / "smb3dasm"
SPRITES = Path(__file__).resolve().parents[2] / "src" / "main" / "resources" / "sprites"

BODY = [
    0xC1, 0xC1, 0xCF, 0xCD, 0xC1, 0xC1, 0xC5, 0xC7, 0xC1, 0xC1, 0xCF, 0xCD, 0xC1, 0xC1, 0xC5, 0xC7,
    0xC1, 0xC1, 0xCF, 0xCD, 0xC1, 0xC1, 0xC5, 0xC7, 0xD3, 0xD3, 0xED, 0xED, 0xD9, 0xD9, 0xDD, 0xDD,
    0x71, 0x71, 0xE7, 0xE9, 0x71, 0x71, 0xE9, 0xE7, 0xC1, 0xC1, 0xC7, 0xC7, 0xC1, 0xC1, 0xC5, 0xC5,
    0x81, 0x81, 0x85, 0x87, 0x81, 0x81, 0x8D, 0x8F, 0x89, 0x89, 0x91, 0x93, 0x81, 0x81, 0x87, 0x85,
    0x81, 0x81, 0x8F, 0x8D, 0x89, 0x89, 0x93, 0x91, 0x71, 0x71, 0xAD, 0x99, 0x71, 0x71, 0x9D, 0x9F,
    0xA1, 0xA1, 0xA5, 0xA5, 0xA7, 0xA7, 0xAB, 0xAB,
]
ARM_LEFT = [
    0xC9, 0xD1, 0xC3, 0xC3, 0xCB, 0xC9, 0xD5, 0xDB, 0xDF, 0xEB, 0xC3, 0xC3, 0x83, 0x8B, 0x71, 0x83,
    0x8B, 0x71, 0x95, 0x9B, 0xA3, 0xA9,
]
ARM_RIGHT = [
    0xC3, 0xCB, 0xC9, 0xC9, 0xD1, 0xC3, 0xD5, 0xDB, 0xEB, 0xDF, 0xC3, 0xC3, 0x83, 0x8B, 0x71, 0x83,
    0x8B, 0x71, 0x95, 0x9B, 0xA3, 0xA9,
]
ARM_DROP_LEFT = [8, 16, 16, 16, 16, 8, 16, 16, 16, 16, 16, 16, 8, 16, 16, 8, 16, 16, 16, 16, 16, 16]
ARM_DROP_RIGHT = [16, 16, 8, 8, 16, 16, 16, 16, 16, 16, 16, 16, 8, 16, 16, 8, 16, 16, 16, 16, 16, 16]
FRAMES = len(ARM_LEFT)
SQUASHED_FRAME = 8

# Sprite palettes 0-3, plain levels and fortresses
PALETTES = {
    "": [(0x16, 0x36, 0x0F), (0x0F, 0x30, 0x16), (0x0F, 0x30, 0x2A), (0x0F, 0x36, 0x27)],
    "fortress": [(0x16, 0x27, 0x0C), (0x06, 0x30, 0x16), (0x0F, 0x30, 0x2C), (0x07, 0x36, 0x27)],
}


def bank_of(pattern: int, banks: dict[int, Image.Image]) -> tuple[Image.Image, int]:
    if pattern < 0x80:
        return banks[4], 0x40
    if pattern < 0xC0:
        return banks[77], 0x80
    return banks[51], 0xC0


def sprite(pattern: int, banks: dict[int, Image.Image], mirrored: bool) -> list[list[int]]:
    bank, first = bank_of(pattern, banks)
    return flip(read_sprite(bank, pattern, first, True), mirrored, False)


def paste(canvas: list[list[int]], pixels: list[list[int]], x: int, y: int) -> None:
    for row, line in enumerate(pixels):
        for column, index in enumerate(line):
            if index and 0 <= y + row < len(canvas) and 0 <= x + column < len(canvas[0]):
                canvas[y + row][x + column] = index


def boom_boom_frame(frame: int, banks: dict[int, Image.Image]) -> list[list[int]]:
    canvas = [[0] * 32 for _ in range(32)]
    patterns = BODY[frame * 4:frame * 4 + 4]
    paste(canvas, sprite(patterns[0], banks, False), 8, 0)
    paste(canvas, sprite(patterns[1], banks, True), 16, 0)
    paste(canvas, sprite(patterns[2], banks, False), 8, 16)
    paste(canvas, sprite(patterns[3], banks, True), 16, 16)
    paste(canvas, sprite(ARM_LEFT[frame], banks, False), 0, ARM_DROP_LEFT[frame])
    paste(canvas, sprite(ARM_RIGHT[frame], banks, True), 24, ARM_DROP_RIGHT[frame])
    return canvas


def save(pixels: list[list[int]], colours: tuple[int, int, int], path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    to_image(pixels, list(colours)).save(path)
    print(path.relative_to(SPRITES))


def main() -> None:
    banks = {number: Image.open(DASM / "CHR" / f"chr{number:03d}.pcx") for number in (4, 19, 51, 77)}
    for folder, palettes in PALETTES.items():
        root = SPRITES / folder if folder else SPRITES
        for frame in range(FRAMES):
            save(boom_boom_frame(frame, banks), palettes[3], root / "enemy" / "boomboom" / "normal" / f"boomboom_{frame}.png")
        for palette, colours in enumerate(palettes):
            save(boom_boom_frame(SQUASHED_FRAME, banks), colours, root / "enemy" / "boomboom" / "normal"
                 / f"boomboom_flash_{palette}.png")
        ball = [left + right for left, right in zip(
            read_sprite(banks[19], 0xBD, 0x80, True), read_sprite(banks[19], 0xBF, 0x80, True))]
        save(ball, palettes[1], root / "enemy" / "boomboom" / "normal" / "ball.png")
        star = read_sprite(banks[4], 0x73, 0x40, True)
        for palette, colours in enumerate(palettes):
            save(star, colours, root / "enemy" / "boomboom" / "normal" / f"star_{palette}.png")


if __name__ == "__main__":
    main()
