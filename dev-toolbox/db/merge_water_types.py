"""Merge the stored water tile types WATER_SURFACE and WATER_BODY into WATER, and move water cells to Land Decorations.

The two water tile types were merged into one, TileType.WATER, owned by the Land Decorations layer instead of the
Static Environment layer (SMB3-133). The game cannot load a tile typed with a retired type, so this script:

- retypes every tile in the tiles collection typed WATER_SURFACE or WATER_BODY to WATER, and
- moves every cell of those tiles in a stored level scene from the STATIC_ENVIRONMENT layer to the same cell of the
  DECORATIONS_LAND layer. It stops, writing nothing, if such a Land Decorations cell already holds a tile.

Run it once per database. The connection comes from the project's Spring properties, as for the other db/ tools
(see clear_npc_enemy_tiles.py).

By default the script only lists what it would change. Pass --apply to change it: the scenes and tiles it touches are
first written to JSON backups (extended JSON, every field kept), and nothing is written if a backup fails.
Pass --restore SCENES_FILE TILES_FILE to put both backups back as they were.

Needs pymongo:
    pip install pymongo

Usage:
    python db/merge_water_types.py
    python db/merge_water_types.py --apply
    python db/merge_water_types.py --restore ~/smb3-db-backups/levelScenes-20261229-120000.json \
        ~/smb3-db-backups/tiles-20261229-120000.json
"""
import argparse
import datetime
import pathlib

from clear_npc_enemy_tiles import DEFAULT_BACKUP_DIR, EMPTY_CELL, connection_settings

RETIRED_TYPES = ["WATER_SURFACE", "WATER_BODY"]
WATER = "WATER"
FROM_LAYER = "STATIC_ENVIRONMENT"
TO_LAYER = "DECORATIONS_LAND"


def write_backup(documents, backup_dir, name, stamp):
    from bson import json_util

    backup_dir.mkdir(parents=True, exist_ok=True)
    path = backup_dir / f"{name}-{stamp}.json"
    path.write_text(json_util.dumps(documents, json_options=json_util.CANONICAL_JSON_OPTIONS, indent=2),
                    encoding="utf-8")
    return path


def restore(collection, path):
    from bson import json_util

    documents = json_util.loads(pathlib.Path(path).expanduser().read_text(encoding="utf-8"))
    for document in documents:
        collection.replace_one({"_id": document["_id"]}, document, upsert=True)
    print(f"Restored {len(documents)} document(s) of {collection.name} from {path}.")


def planned_moves(scene, water_ids):
    """The cell indexes of water tiles on the Static Environment layer, or None when one would land on a tile."""
    layers = scene.get("layers") or {}
    source = (layers.get(FROM_LAYER) or {}).get("tileIds") or []
    target = (layers.get(TO_LAYER) or {}).get("tileIds") or []
    cells = [index for index, tile_id in enumerate(source) if tile_id in water_ids]
    if cells and len(target) != len(source):
        raise SystemExit(f"{scene.get('title')!r}: the {TO_LAYER} layer does not have the size of {FROM_LAYER}.")
    taken = [index for index in cells if target[index] != EMPTY_CELL]
    if taken:
        raise SystemExit(f"{scene.get('title')!r}: {TO_LAYER} already holds a tile at cell(s) {taken}. Nothing written.")
    return cells


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--apply", action="store_true", help="back up, then retype the tiles and move the cells")
    parser.add_argument("--backup-dir", type=pathlib.Path, default=DEFAULT_BACKUP_DIR,
                        help=f"where --apply writes the backups (default {DEFAULT_BACKUP_DIR})")
    parser.add_argument("--restore", nargs=2, metavar=("SCENES_FILE", "TILES_FILE"),
                        help="put the scenes and tiles in these backups back, and do nothing else")
    args = parser.parse_args()

    try:
        from pymongo import MongoClient
    except ImportError:
        raise SystemExit("pymongo is not installed: pip install pymongo")

    settings = connection_settings()
    client = MongoClient(
        host=settings["host"],
        port=settings["port"],
        username=settings["username"],
        password=settings["password"],
        authSource=settings["database"],
    )
    try:
        database = client[settings["database"]]
        scenes = database[settings["scenes"]]
        tiles = database[settings["tiles"]]
        print(f"{settings['database']} on {settings['host']}:{settings['port']}")
        if args.restore:
            restore(scenes, args.restore[0])
            restore(tiles, args.restore[1])
            return

        water_tiles = list(tiles.find({"type": {"$in": RETIRED_TYPES}}))
        if not water_tiles:
            print("No tiles with a retired water type found. Nothing to do.")
            return
        water_ids = {int(tile["_id"]) for tile in water_tiles}
        for tile in water_tiles:
            print(f"  tile {tile['_id']}: {tile['type']} -> {WATER}")

        moves = []
        for scene in scenes.find({f"layers.{FROM_LAYER}.tileIds": {"$in": list(water_ids)}}):
            cells = planned_moves(scene, water_ids)
            moves.append((scene, cells))
            print(f"  {scene.get('title')!r} (_id={scene['_id']}): {len(cells)} cell(s) {FROM_LAYER} -> {TO_LAYER}")

        if not args.apply:
            print("Run again with --apply to write these changes.")
            return

        stamp = datetime.datetime.now().strftime("%Y%m%d-%H%M%S")
        scenes_backup = write_backup([scene for scene, _ in moves], args.backup_dir, "levelScenes", stamp)
        tiles_backup = write_backup(water_tiles, args.backup_dir, "tiles", stamp)
        print(f"Backed up to {scenes_backup} and {tiles_backup}.")

        for scene, cells in moves:
            source = scene["layers"][FROM_LAYER]["tileIds"]
            target = scene["layers"][TO_LAYER]["tileIds"]
            for index in cells:
                target[index] = source[index]
                source[index] = EMPTY_CELL
            scenes.update_one({"_id": scene["_id"]}, {"$set": {
                f"layers.{FROM_LAYER}.tileIds": source,
                f"layers.{TO_LAYER}.tileIds": target,
            }})
        result = tiles.update_many({"_id": {"$in": list(water_ids)}}, {"$set": {"type": WATER}})
        print(f"Retyped {result.modified_count} tile(s) and moved the cells of {len(moves)} scene(s).")
    finally:
        client.close()


if __name__ == "__main__":
    main()
