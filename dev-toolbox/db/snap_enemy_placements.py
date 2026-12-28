"""Back up the stored level scenes and world maps, then move every enemy placement off the grid onto its cell.

Since enemies are placed on the grid again, an enemy placement's x and y are the top-left pixel of the cell its
rendering starter part is on, so both are multiples of 16. A placement saved while the editor still placed enemies to
the pixel can sit inside a cell. This moves each such placement to the top-left of the cell holding it (x and y
rounded down to a multiple of 16), in every layer's enemyPlacements list of every level scene and world map. Nothing
else changes. The game already spawns such a placement on that cell, so this only brings the stored data and the
editor in line with the game.

A placement that was moved by hand to where an enemy had walked to in a capture of the original is better put back
on the cell the original places it on first, with move_enemy_placement.py; this script then leaves it alone.

The connection comes from the project's Spring properties, as for the other db/ tools (see clear_npc_enemy_tiles.py).

By default the script only lists what it would move. Pass --apply to move it: the documents it changes are first
written to a JSON backup per collection (extended JSON, every field kept), and nothing is written if a backup fails.
Pass --restore FILE to put the documents in a backup back as they were.

Needs pymongo:
    pip install pymongo

Usage:
    python db/snap_enemy_placements.py                     # lists what it would move
    python db/snap_enemy_placements.py --apply             # backs up, then moves
    python db/snap_enemy_placements.py --restore ~/smb3-db-backups/levelScenes-snap-20261215-200000.json
"""
import argparse
import datetime
import pathlib

from clear_npc_enemy_tiles import DEFAULT_BACKUP_DIR, RESOURCES, connection_settings, read_properties

CELL = 16


def collections(settings):
    """The collections holding enemy placements: level scenes, and world maps."""
    properties = read_properties(RESOURCES / "application.properties")
    properties.update({k: v for k, v in read_properties(RESOURCES / "application-local.properties").items() if v})
    world_maps = properties.get("spring.data.mongodb.collection.world-maps", "worldMaps") or "worldMaps"
    return [settings["scenes"], world_maps]


def snapped(value):
    return value // CELL * CELL


def plan(collection, stamps):
    """The documents with a placement off the grid: (document, the $set to apply, a line per moved placement)."""
    planned = []
    for document in collection.find({"layers": {"$exists": True}}):
        changes = {}
        lines = []
        for layer_name, layer in (document.get("layers") or {}).items():
            placements = (layer or {}).get("enemyPlacements") or []
            for index, placement in enumerate(placements):
                x, y = placement.get("x", 0), placement.get("y", 0)
                if x % CELL == 0 and y % CELL == 0:
                    continue
                path = f"layers.{layer_name}.enemyPlacements.{index}"
                changes[f"{path}.x"] = snapped(x)
                changes[f"{path}.y"] = snapped(y)
                kind = stamps.get(placement.get("stampId"), placement.get("stampId"))
                lines.append(f"{layer_name} #{index} {kind}: ({x}, {y}) -> ({snapped(x)}, {snapped(y)}), "
                             f"cell ({x // CELL}, {y // CELL})")
        if changes:
            planned.append((document, changes, lines))
    return planned


def backup(documents, backup_dir, name):
    from bson import json_util

    backup_dir.mkdir(parents=True, exist_ok=True)
    stamp = datetime.datetime.now().strftime("%Y%m%d-%H%M%S")
    path = backup_dir / f"{name}-snap-{stamp}.json"
    path.write_text(
        json_util.dumps(documents, json_options=json_util.CANONICAL_JSON_OPTIONS, indent=2),
        encoding="utf-8",
    )
    return path


def restore(database, names, path):
    from bson import json_util

    collection_name = pathlib.Path(path).name.split("-snap-")[0]
    if collection_name not in names:
        raise SystemExit(f"{path} is not a backup of {' or '.join(names)}.")
    documents = json_util.loads(pathlib.Path(path).expanduser().read_text(encoding="utf-8"))
    for document in documents:
        database[collection_name].replace_one({"_id": document["_id"]}, document, upsert=True)
        print(f"  restored {document.get('title') or document.get('name')!r} (_id={document['_id']})")
    print(f"Restored {len(documents)} document(s) of {collection_name} from {path}.")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--apply", action="store_true", help="back up, then move the placements onto their cells")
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
        names = collections(settings)
        print(f"{settings['database']} on {settings['host']}:{settings['port']}")
        if args.restore:
            restore(database, names, args.restore)
            return

        stamps = {stamp["_id"]: stamp.get("enemyType") for stamp in database["enemies"].find({}, {"enemyType": 1})}
        planned = {name: plan(database[name], stamps) for name in names}
        if not any(planned.values()):
            print("Every enemy placement is on its cell. Nothing to do.")
            return
        for name, documents in planned.items():
            for document, _, lines in documents:
                print(f"  {name} {document.get('title') or document.get('name')!r} (_id={document['_id']}):")
                for line in lines:
                    print(f"    {line}")
        if not args.apply:
            print("Run again with --apply to back the documents up and move the placements.")
            return

        paths = {name: backup([document for document, _, _ in documents], args.backup_dir.expanduser(), name)
                 for name, documents in planned.items() if documents}
        for name, path in paths.items():
            print(f"Backed up {len(planned[name])} document(s) of {name} to {path}")
        for name, documents in planned.items():
            for document, changes, lines in documents:
                database[name].update_one({"_id": document["_id"]}, {"$set": changes})
                print(f"  moved {len(lines)} placement(s) in {document.get('title') or document.get('name')!r}")
        for path in paths.values():
            print(f"Restore with: python db/snap_enemy_placements.py --restore \"{path}\"")
    finally:
        client.close()


if __name__ == "__main__":
    main()
