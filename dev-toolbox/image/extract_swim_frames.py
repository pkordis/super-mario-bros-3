#!/usr/bin/env python3
"""
extract_swim_frames.py - write the swimming frames of every level suit (small, Super, Fire, Raccoon).

A swimming frame is a player frame like any other: six 8x16 sprites from the suit's 1 KB CHR bank, drawn by
extract_player_frame.py on a 24x32 canvas facing left. The swim frames sit on page 3 of each suit's root bank
(Player_PUpRootPage + Player_FramePageOff, prg029): small 83, Super and Fire 87, Raccoon 3. Fire is Super
recoloured with the fire palette, as generate_fire_suit_sprites.py does. Small Mario's frames are only the lower
row, so they are cut to 16x16 from the bottom-left of the canvas, like the other small frames.

  Super, Fire, Raccoon: swimming_1..3 = frames $34, $35, $36 (the stroke), swimming_idle_1..2 = $3C, $3D
  Small:                swimming_1..3 = frames $46, $47, $48 (the stroke), swimming_idle = $49

Usage (from dev-toolbox):
    python image/extract_swim_frames.py

Dependencies: Pillow  (pip install pillow)
"""

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from extract_player_frame import render  # noqa: E402
from generate_fire_suit_sprites import FIRE_RECOLOUR, recolour  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
LEVEL = ROOT / 'src' / 'main' / 'resources' / 'sprites' / 'player' / 'mario' / 'level'
EMPTY = 0xF1

LARGE_FRAMES = {
    'swimming_1.png': [0x29, 0x2B, EMPTY, 0x0D, 0x0F, 0x27],
    'swimming_2.png': [0x29, 0x2B, EMPTY, 0x09, 0x0B, 0x25],
    'swimming_3.png': [0x29, 0x2B, EMPTY, 0x01, 0x03, 0x3F],
    'swimming_idle_1.png': [0x29, 0x2B, EMPTY, 0x0D, 0x1F, 0x25],
    'swimming_idle_2.png': [0x29, 0x2B, EMPTY, 0x0D, 0x2D, 0x2F],
}
SMALL_FRAMES = {
    'swimming_1.png': [EMPTY, EMPTY, EMPTY, 0x25, 0x27, EMPTY],
    'swimming_2.png': [EMPTY, EMPTY, EMPTY, 0x29, 0x2B, EMPTY],
    'swimming_3.png': [EMPTY, EMPTY, EMPTY, 0x29, 0x2F, EMPTY],
    'swimming_idle.png': [EMPTY, EMPTY, EMPTY, 0x25, 0x2D, EMPTY],
}
SMALL_BANK = 83
SUPER_BANK = 87
RACCOON_BANK = 3


def main():
    for name, patterns in LARGE_FRAMES.items():
        frame = render(SUPER_BANK, patterns)
        frame.save(LEVEL / 'normal' / name)
        recolour(frame, FIRE_RECOLOUR).save(LEVEL / 'fire' / name)
        render(RACCOON_BANK, patterns).save(LEVEL / 'raccoon' / name)
    for name, patterns in SMALL_FRAMES.items():
        render(SMALL_BANK, patterns).crop((0, 16, 16, 32)).save(LEVEL / 'shrunk' / name)


if __name__ == '__main__':
    main()
