"""Exports the Toad House chest's opened top (32 x 16) from the original game's own tile loader.

Loads the standard Toad House layout (TOADL, tileset 7), replaces the closed upper tiles of its first chest with the
opened ones the game swaps in when the chest is opened, renders the scene and crops the chest's top row.

    python level/export_toad_house_chest.py --output ../src/main/resources/sprites/object/chest/opened_top.png

Palette index 0, the backdrop, is written as PNG transparency (kb/sprites_extraction.md, "Extraction rules and
pitfalls"). See kb/toad-house.md, "The chests".
"""
import argparse
import sys
import tempfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import export_level  # noqa: E402

CHEST_ROW = 24
CHEST_COLUMN = 4
OPEN_UPPER_LEFT = 0x86
OPEN_UPPER_RIGHT = 0x87
TILE = 16


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--dasm", type=Path, default=Path.home() / "Projects" / "smb3dasm")
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--closed-output", type=Path, help="Also save the closed chest, 32 x 32")
    args = parser.parse_args()

    build_dir = Path(tempfile.gettempdir()) / "smb3-level-export"
    rom_bytes, symbols = export_level.build_rom(args.dasm, build_dir)
    rom = export_level.Rom(rom_bytes)
    scene = export_level.Scene(rom, symbols, 7, symbols["TOADL"])
    pool = export_level.shuffled_random_pool(rom, symbols, 600)
    tiles = scene.load_tiles(pool)

    if args.closed_output:
        closed = scene.render(tiles, transparent_backdrop=True)
        left, top = CHEST_COLUMN * TILE, CHEST_ROW * TILE
        closed.crop((left, top, left + 2 * TILE, top + 2 * TILE)).save(args.closed_output)

    tiles[CHEST_ROW][CHEST_COLUMN] = OPEN_UPPER_LEFT
    tiles[CHEST_ROW][CHEST_COLUMN + 1] = OPEN_UPPER_RIGHT
    opened = scene.render(tiles, transparent_backdrop=True)
    left, top = CHEST_COLUMN * TILE, CHEST_ROW * TILE
    args.output.parent.mkdir(parents=True, exist_ok=True)
    opened.crop((left, top, left + 2 * TILE, top + TILE)).save(args.output)
    print(f"Wrote {args.output}")


if __name__ == "__main__":
    main()
