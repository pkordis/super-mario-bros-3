#!/usr/bin/env python3
"""
generate_fire_suit_sprites.py - write the Fire Mario, player fireball poof and Fire Flower sprites.

Fire Mario wears Super Mario's patterns in the fire palette ($27 $36 $16 instead of $16 $36 $0F), so every
frame the Super suit already has (level, map and the world intro icon) is recoloured: red becomes orange and
black becomes red, the peach stays. The throw frames, which the Super suit does not have, are rendered from
the CHR banks the way extract_player_frame.py renders a frame (24x32, facing left).

The poof is two 8x16 sprites, the second flipped both ways, in sprite palette 1 ($0F $30 $16). The Fire
Flower is one 8x16 sprite and its mirror, in sprite palette 2 ($0F $30 $2A). Both are recoloured to the
colours the piranha fireball art already uses, so the fireball and its poof match.

Usage (from dev-toolbox):
    python image/generate_fire_suit_sprites.py

Dependencies: Pillow  (pip install pillow)
"""

import os
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from extract_player_frame import render  # noqa: E402
from nes_colours import rgba  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
SPRITES = ROOT / 'src' / 'main' / 'resources' / 'sprites'
MARIO = SPRITES / 'player' / 'mario'
CHR_DIRECTORY = os.path.expanduser('~/Projects/smb3dasm/CHR')

RED = rgba(0x16)[:3]
PEACH = rgba(0x36)[:3]
BLACK = rgba(0x0F)[:3]
ORANGE = rgba(0x27)[:3]
WHITE = rgba(0x30)[:3]
GREEN = rgba(0x2A)[:3]
FIRE_RECOLOUR = {RED: ORANGE, BLACK: RED, PEACH: PEACH}

# Player frame -> (CHR bank, six patterns). Root bank 84 for the big suits, plus the frame's page offset.
THROW_FRAMES = {
    'throw_ground_1.png': (84, [0x09, 0x2F, 0xF1, 0x1D, 0x1F, 0xF1]),
    'throw_ground_2.png': (84, [0x2D, 0x2F, 0xF1, 0x39, 0x3B, 0xF1]),
    'throw_ground_3.png': (84, [0x2D, 0x2F, 0xF1, 0x19, 0x1B, 0xF1]),
    'throw_air_1.png': (87, [0x29, 0x2B, 0xF1, 0x01, 0x03, 0x3F]),
    'throw_air_2.png': (87, [0x29, 0x2B, 0xF1, 0x09, 0x0B, 0x25]),
    'throw_air_3.png': (87, [0x29, 0x2B, 0xF1, 0x0D, 0x0F, 0x27]),
}
POOF_PATTERNS = [0x45, 0x41, 0x43, 0x47]
FLOWER_PATTERN = 0x53
SPRITE_BANK = 4
SPRITE_BANK_FIRST_PATTERN = 0x40


def recolour(image, mapping):
    result = image.convert('RGBA').copy()
    for y in range(result.height):
        for x in range(result.width):
            pixel = result.getpixel((x, y))
            if pixel[3] == 0:
                continue
            colour = mapping.get(pixel[:3])
            if colour is None:
                raise ValueError('unexpected colour %s' % (pixel[:3],))
            result.putpixel((x, y), colour + (255,))
    return result


def recolour_folder(source, target, names):
    target.mkdir(parents=True, exist_ok=True)
    for name in names:
        recolour(Image.open(source / name), FIRE_RECOLOUR).save(target / name)


def sprite_indices(bank, pattern):
    """The 8x16 sprite of a pattern as rows of palette indices: the even tile over the odd one."""
    tiles = Image.open(os.path.join(CHR_DIRECTORY, 'chr%03d.pcx' % bank))
    rows = []
    for half in range(2):
        tile = ((pattern & 0xFE) + half - SPRITE_BANK_FIRST_PATTERN) % 64
        source_x = (tile % 16) * 8
        source_y = (tile // 16) * 8
        for y in range(8):
            rows.append([tiles.getpixel((source_x + x, source_y + y)) for x in range(8)])
    return rows


def pair(left, right_flip_h, right_flip_v, colours):
    """Two 8x16 sprites side by side, the right one being the left one flipped as given."""
    canvas = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(8):
            index = left[y][x]
            if index:
                canvas.putpixel((x, y), colours[index] + (255,))
            source_x = 7 - x if right_flip_h else x
            source_y = 15 - y if right_flip_v else y
            index = left[source_y][source_x]
            if index:
                canvas.putpixel((8 + x, y), colours[index] + (255,))
    return canvas


def main():
    normal = MARIO / 'level' / 'normal'
    fire = MARIO / 'level' / 'fire'
    frames = sorted(
        path.name for path in normal.glob('*.png') if path.name not in ('all_marios_normal.png', 'growing.png')
    )
    recolour_folder(normal, fire, frames)
    for name, (bank, patterns) in THROW_FRAMES.items():
        recolour(render(bank, patterns), FIRE_RECOLOUR).save(fire / name)

    recolour_folder(MARIO / 'map' / 'normal', MARIO / 'map' / 'fire', ['frame_0.png', 'frame_1.png'])
    icon = MARIO / 'map' / 'icon'
    recolour(Image.open(icon / 'normal.png'), FIRE_RECOLOUR).save(icon / 'fire.png')

    poof = SPRITES / 'projectile' / 'player_fireball' / 'poof'
    poof.mkdir(parents=True, exist_ok=True)
    poof_colours = [None, BLACK, WHITE, RED]
    for frame, pattern in enumerate(POOF_PATTERNS):
        pair(sprite_indices(SPRITE_BANK, pattern), True, True, poof_colours).save(poof / ('poof_%d.png' % (frame + 1)))

    flower = SPRITES / 'reward' / 'flower'
    flower.mkdir(parents=True, exist_ok=True)
    pair(sprite_indices(SPRITE_BANK, FLOWER_PATTERN), True, False, [None, BLACK, WHITE, GREEN]).save(
        flower / 'fire_flower.png'
    )


if __name__ == '__main__':
    main()
