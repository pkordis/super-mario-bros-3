"""Exports one 16 x 16 level tile, as the original game draws it in a plains level and in a fortress.

Renders the tile with the game's own tile layout, BG CHR pages and BG palette of a reference level of each kind
(1-1 for plains, 1-F for the fortress), in Mesen's palette, and saves it as color variant 0 (the `0/` subfolder of the sprite's folder) and
color variant 1 (the `1/` subfolder). Used for the level object pictures that have no other source, such
as the empty (used) block.

    python level/export_block_tile.py --tile 0x5F --sprite object/block/empty/frame_0.png

`--check` compares the export with the PNGs already there instead of writing, to vouch for the renderer (e.g.
`--tile 0x60 --sprite object/block/question/frame_0.png --check`). Palette index 0, the backdrop, is written as PNG
transparency. See kb/color-variants.md, "Variant sprites".
"""
import argparse
import sys
import tempfile
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))

import export_level  # noqa: E402

SPRITES = Path(__file__).resolve().parents[2] / "src" / "main" / "resources" / "sprites"
LEVELS = {"0": "1-1", "1": "1-F"}
TILE = 16


def render_tile(dasm: Path, rom, symbols, level: str, tile: int) -> Image.Image:
    layout_label = export_level.resolve_level_name(dasm, level)
    entry = export_level.map_entry_for(dasm, layout_label)
    if entry is None:
        sys.exit(f"{layout_label} is not on any world map")
    scene = export_level.Scene(rom, symbols, entry[1], symbols[layout_label])
    return scene.render([[tile]], transparent_backdrop=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--tile", type=lambda value: int(value, 0), required=True, help="tile number, e.g. 0x5F")
    parser.add_argument("--sprite", required=True, help="path below sprites/, e.g. object/block/empty/frame_0.png")
    parser.add_argument("--dasm", type=Path, default=Path.home() / "Projects" / "smb3dasm")
    parser.add_argument("--check", action="store_true", help="compare with the existing PNGs instead of writing")
    args = parser.parse_args()

    dasm = args.dasm.expanduser()
    build_dir = Path(tempfile.gettempdir()) / "smb3-level-export"
    rom_bytes, symbols = export_level.build_rom(dasm, build_dir)
    rom = export_level.Rom(rom_bytes)
    for variant, level in LEVELS.items():
        sprite = Path(args.sprite)
        target = SPRITES / sprite.parent / variant / sprite.name
        image = render_tile(dasm, rom, symbols, level, args.tile)
        if args.check:
            existing = Image.open(target).convert("RGBA")
            same = existing.tobytes() == image.tobytes()
            print(f"variant {variant}: {'same as' if same else 'DIFFERS from'} {target}")
            continue
        target.parent.mkdir(parents=True, exist_ok=True)
        image.save(target)
        print(f"Wrote {target}")


if __name__ == "__main__":
    main()
