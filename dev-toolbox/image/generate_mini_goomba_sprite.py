"""
generate_mini_goomba_sprite.py - write the mini-goomba sprite from its CHR tile.

Usage (from dev-toolbox):
    python image/generate_mini_goomba_sprite.py

Writes src/main/resources/sprites/enemy/minigoomba/0/minigoomba.png (color variant 0), an 8x16 sprite in the Goomba's colours.
See kb/mini-goomba.md, "Sprite".

Dependencies: Pillow  (pip install pillow)
"""

import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from nes_colours import rgba  # noqa: E402

CHR_DIRECTORY = os.path.expanduser('~/Projects/smb3dasm/CHR')
OUTPUT = os.path.join(
    os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'sprites', 'enemy', 'minigoomba', '0'
)
BANK = 79
TILES = (0x3E, 0x3F)
COLOURS = [(0, 0, 0, 0), rgba(0x0F), rgba(0x36), rgba(0x27)]


def render():
    tiles = Image.open(os.path.join(CHR_DIRECTORY, 'chr%03d.pcx' % BANK))
    sprite = Image.new('RGBA', (8, 16), COLOURS[0])
    for half, tile in enumerate(TILES):
        source_x = (tile % 16) * 8
        source_y = (tile // 16) * 8
        for y in range(8):
            for x in range(8):
                sprite.putpixel((x, half * 8 + y), COLOURS[tiles.getpixel((source_x + x, source_y + y))])
    return sprite


if __name__ == '__main__':
    os.makedirs(OUTPUT, exist_ok=True)
    render().save(os.path.join(OUTPUT, 'minigoomba.png'))
