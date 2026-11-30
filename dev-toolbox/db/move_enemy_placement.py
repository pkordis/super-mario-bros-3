"""Move one enemy placement of a stored level scene to another pixel, after backing the scene up.

An enemy placement is stored in the NPC layer's enemyPlacements list as a stamp id and the level pixel (x, y) of the
top-left of its rendering starter part. This finds the placement at --from X Y in the scene titled --title and moves
it to --to X Y. Nothing else in the scene changes.

The connection comes from the project's Spring properties, as for the other db/ tools (see clear_npc_enemy_tiles.py).

By default the script only shows what it would move. Pass --apply to move it: the whole scene document is first
written to a JSON backup (extended JSON, every field kept), and nothing is written if the backup fails.
Pass --restore FILE to put the scene in a backup back as it was.

Needs pymongo:
    pip install pymongo

Usage:
    python db/move_enemy_placement.py --title W01-L02-S01 --from 914 337 --to 912 336           # shows the move
    python db/move_enemy_placement.py --title W01-L02-S01 --from 914 337 --to 912 336 --apply   # backs up, moves
    python db/move_enemy_placement.py --restore ~/smb3-db-backups/levelScenes-20261129-200000.json
"""
import argparse
import pathlib

from clear_npc_enemy_tiles import DEFAULT_BACKUP_DIR, NPC_LAYER, backup, connection_settings, restore

PLACEMENTS = f"layers.{NPC_LAYER}.enemyPlacements"


def describe(database, placement):
    stamp = database["enemies"].find_one({"_id": placement.get("stampId")}) or {}
    return f"{stamp.get('enemyType', '?')} at ({placement['x']}, {placement['y']}), stamp {placement.get('stampId')}"


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--title", help="the scene's title, e.g. W01-L02-S01")
    parser.add_argument("--from", dest="source", nargs=2, type=int, metavar=("X", "Y"), help="the placement's pixel")
    parser.add_argument("--to", dest="target", nargs=2, type=int, metavar=("X", "Y"), help="the pixel to move it to")
    parser.add_argument("--apply", action="store_true", help="back the scene up, then move the placement")
    parser.add_argument("--backup-dir", type=pathlib.Path, default=DEFAULT_BACKUP_DIR,
                        help=f"where --apply writes the backup (default {DEFAULT_BACKUP_DIR})")
    parser.add_argument("--restore", metavar="FILE", help="put the scene in this backup back, and do nothing else")
    args = parser.parse_args()
    if not args.restore and not (args.title and args.source and args.target):
        parser.error("--title, --from and --to are required unless --restore is given")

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
        print(f"{settings['database']}.{settings['scenes']} on {settings['host']}:{settings['port']}")
        if args.restore:
            restore(scenes, args.restore)
            return

        scene = scenes.find_one({"title": args.title})
        if scene is None:
            raise SystemExit(f"No scene titled {args.title!r}.")
        placements = ((scene.get("layers") or {}).get(NPC_LAYER) or {}).get("enemyPlacements") or []
        source_x, source_y = args.source
        target_x, target_y = args.target
        matches = [index for index, p in enumerate(placements) if p.get("x") == source_x and p.get("y") == source_y]
        if len(matches) != 1:
            raise SystemExit(f"Expected one placement at ({source_x}, {source_y}) in {args.title!r}, "
                             f"found {len(matches)}.")
        index = matches[0]
        print(f"  {args.title!r} (_id={scene['_id']}), placement {index}: {describe(database, placements[index])}")
        print(f"  would move to ({target_x}, {target_y})")
        if not args.apply:
            print("Run again with --apply to back the scene up and move it.")
            return

        path = backup([scene], args.backup_dir.expanduser())
        print(f"Backed up the scene to {path}")
        result = scenes.update_one(
            {"_id": scene["_id"], f"{PLACEMENTS}.{index}.x": source_x, f"{PLACEMENTS}.{index}.y": source_y},
            {"$set": {f"{PLACEMENTS}.{index}.x": target_x, f"{PLACEMENTS}.{index}.y": target_y}},
        )
        if result.modified_count != 1:
            raise SystemExit("The placement changed since it was read; nothing was moved.")
        moved = scenes.find_one({"_id": scene["_id"]})[f"layers"][NPC_LAYER]["enemyPlacements"][index]
        print(f"  moved: {describe(database, moved)}")
        print(f"Done. Restore with: python db/move_enemy_placement.py --restore \"{path}\"")
    finally:
        client.close()


if __name__ == "__main__":
    main()
