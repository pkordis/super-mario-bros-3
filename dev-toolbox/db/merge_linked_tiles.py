"""Merge every tile linked to another tile's object into that tile, in the stored level scenes and world maps.

Since SMB3-108, linking a tile to the object of another tile (a level object, or a world map object) merges it into
that tile: every cell holding the linked tile gets the object's tile instead, and the linked tile leaves the Tiles
palette (its link is kept, so a later import of the same pixels gets the object's tile). The editor does this when a
link is made. This script does it once for the links made before: for each tile whose levelObjectId names another
tile of the same context, every cell holding it, in every layer of every levelScenes and worldMaps document, gets
that tile's id. A link through several tiles goes to the last one. The tiles themselves are not changed.

The connection comes from the project's Spring properties, as for the other db/ tools (see clear_npc_enemy_tiles.py).

By default the script only lists what it would change. Pass --apply to change it: the scene and map documents it
changes are first written to JSON backups (extended JSON, every field kept), and nothing is written if a backup
fails. Pass --restore FILE to put the documents of a backup back as they were (the file name says the collection).

Needs pymongo:
    pip install pymongo

Usage:
    python db/merge_linked_tiles.py                 # lists what it would change
    python db/merge_linked_tiles.py --apply         # backs up, then merges
    python db/merge_linked_tiles.py --restore ~/smb3-db-backups/worldMaps-merge-20261206-180000.json
"""
import argparse
import datetime
import pathlib

from clear_npc_enemy_tiles import DEFAULT_BACKUP_DIR, connection_settings

COLLECTIONS = ("levelScenes", "worldMaps")


def tile_id(tile):
    return int(tile.get("id", tile["_id"]))


def merge_targets(tiles):
    """Each merged tile id with the id of the tile it goes to, following a link through several tiles."""
    by_id = {tile_id(tile): tile for tile in tiles.find({}, {"argbData": 0, "originalArgbData": 0})}

    def linked(tile):
        target_id = tile.get("levelObjectId")
        if target_id is None or int(target_id) == tile_id(tile):
            return None
        target = by_id.get(int(target_id))
        if target is None or target.get("context") != tile.get("context"):
            return None
        return target

    targets = {}
    for tile in by_id.values():
        target, seen = linked(tile), {tile_id(tile)}
        while target is not None and tile_id(target) not in seen:
            seen.add(tile_id(target))
            following = linked(target)
            if following is None:
                break
            target = following
        if target is not None:
            targets[tile_id(tile)] = tile_id(target)
            if target.get("type") != tile.get("type"):
                print(f"  note: tile {tile_id(tile)} ({tile.get('type')}) goes to tile {tile_id(target)} "
                      f"({target.get('type')}), of another type")
    return targets


def plan(collection, targets):
    """The documents holding a merged tile, with their new layers and the number of cells changed."""
    planned = []
    for document in collection.find():
        layers = document.get("layers") or {}
        changed = 0
        for layer in layers.values():
            ids = list(layer.get("tileIds") or [])
            for index, value in enumerate(ids):
                if value in targets:
                    ids[index] = targets[value]
                    changed += 1
            layer["tileIds"] = ids
        if changed:
            planned.append((document, changed))
    return planned


def backup(name, documents, backup_dir):
    from bson import json_util

    backup_dir.mkdir(parents=True, exist_ok=True)
    stamp = datetime.datetime.now().strftime("%Y%m%d-%H%M%S")
    path = backup_dir / f"{name}-merge-{stamp}.json"
    path.write_text(
        json_util.dumps(documents, json_options=json_util.CANONICAL_JSON_OPTIONS, indent=2),
        encoding="utf-8",
    )
    return path


def restore(database, path):
    from bson import json_util

    path = pathlib.Path(path).expanduser()
    name = next((name for name in COLLECTIONS if path.name.startswith(name + "-")), None)
    if name is None:
        raise SystemExit(f"{path.name} does not name one of {', '.join(COLLECTIONS)}")
    documents = json_util.loads(path.read_text(encoding="utf-8"))
    for document in documents:
        database[name].replace_one({"_id": document["_id"]}, document, upsert=True)
        print(f"  restored {document.get('title')!r} (_id={document['_id']})")
    print(f"Restored {len(documents)} document(s) of {name} from {path}.")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--apply", action="store_true", help="back up, then merge")
    parser.add_argument("--backup-dir", type=pathlib.Path, default=DEFAULT_BACKUP_DIR,
                        help=f"where --apply writes the backups (default {DEFAULT_BACKUP_DIR})")
    parser.add_argument("--restore", metavar="FILE", help="put the documents in this backup back, and do nothing else")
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
        print(f"{settings['database']} on {settings['host']}:{settings['port']}")
        if args.restore:
            restore(database, args.restore)
            return

        targets = merge_targets(database[settings["tiles"]])
        for merged, target in sorted(targets.items()):
            print(f"  tile {merged} merges into tile {target}")
        if not targets:
            print("No tile is linked to another tile's object. Nothing to do.")
            return
        plans = {name: plan(database[name], targets) for name in COLLECTIONS}
        for name, planned in plans.items():
            for document, changed in planned:
                print(f"  {name} {document.get('title')!r} (_id={document['_id']}): {changed} cell(s)")
        if not any(plans.values()):
            print("No scene or map holds a merged tile. Nothing to write.")
            return
        if not args.apply:
            print("Dry run: pass --apply to back up and merge.")
            return

        for name, planned in plans.items():
            if planned:
                originals = [database[name].find_one({"_id": document["_id"]}) for document, _ in planned]
                print(f"Backed up {len(originals)} {name} document(s) to {backup(name, originals, args.backup_dir)}")
        for name, planned in plans.items():
            for document, _ in planned:
                database[name].update_one({"_id": document["_id"]}, {"$set": {"layers": document["layers"]}})
        print("Merged.")
    finally:
        client.close()


if __name__ == "__main__":
    main()
