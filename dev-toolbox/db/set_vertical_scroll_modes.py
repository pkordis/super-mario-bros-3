"""Back up the stored level scenes, then give each its vertical scroll mode and drop the retired viewport top.

A level scene's verticalScrollMode is one of BOTTOM_LOCKED, FREE and LOCKED (the project enum VerticalScrollMode). A
scene stored without one opens FREE. Scenes ported from the original level should use the mode of that level's
header, which this script sets from the table below: one entry per scene title, the mode its original level part
uses. A scene missing from the table is listed and left alone. The viewport top (viewportTop) is no longer read, so
every scene loses it; the World 1 fortress, the one scene that had one, is LOCKED instead.

The connection comes from the project's Spring properties, as for the other db/ tools (see clear_npc_enemy_tiles.py).

By default the script only lists what it would change. Pass --apply to change it: the documents it changes are first
written to a JSON backup (extended JSON, every field kept), and nothing is written if the backup fails. Pass
--restore FILE to put the documents in a backup back as they were.

Needs pymongo:
    pip install pymongo

Usage:
    python db/set_vertical_scroll_modes.py                  # lists what it would change
    python db/set_vertical_scroll_modes.py --apply          # backs up, then changes
    python db/set_vertical_scroll_modes.py --restore ~/smb3-db-backups/levelScenes-vscroll-20261228-120000.json
"""
import argparse
import datetime
import pathlib

from clear_npc_enemy_tiles import DEFAULT_BACKUP_DIR, connection_settings

# Scene title -> the vertical scroll mode of the original level part it is ported from (its header's VSCROLL bits)
MODES = {
    "Toad's House": "LOCKED",        # Toad/ToadTyp
    "W01-F01-S01": "LOCKED",         # Fortress/1-F
    "W01-F01-S02": "BOTTOM_LOCKED",  # Fortress/1-FA, the spike room
    "W01-L01-S01": "BOTTOM_LOCKED",  # Plains/1-1
    "W01-L01-S02": "LOCKED",         # Plains/1-1Bonus
    "W01-L02-S01": "BOTTOM_LOCKED",  # Hills/1-2
    "W01-L02-S02": "FREE",           # Plains/1-2Bonus
    "W01-L03-S01": "BOTTOM_LOCKED",  # Plains/1-3
    "W01-L03-S02": "FREE",           # Sky/W103Coin, the coin heaven
    "W01-L04-S01": "BOTTOM_LOCKED",  # HighUp/1-4
    "W01-L04-S02": "FREE",           # Plains/1-4End
    "W01-L05-S01": "FREE",           # Under/1-5
}
BACKUP_TAG = "vscroll"


def plan(scenes):
    """The scenes to change: (document, the update to apply, a line describing it)."""
    planned = []
    unknown = []
    for document in scenes.find({}).sort("title"):
        title = document.get("title")
        mode = MODES.get(title)
        update = {}
        changes = []
        if mode is None:
            unknown.append(title)
        elif document.get("verticalScrollMode") != mode:
            update["$set"] = {"verticalScrollMode": mode}
            changes.append(f"verticalScrollMode {document.get('verticalScrollMode')} -> {mode}")
        for retired in ("viewportTop", "freeVerticalScroll"):
            if retired in document:
                update.setdefault("$unset", {})[retired] = ""
                changes.append(f"drop {retired} {document[retired]}")
        if update:
            planned.append((document, update, ", ".join(changes)))
    return planned, unknown


def backup(documents, backup_dir, name):
    from bson import json_util

    backup_dir.mkdir(parents=True, exist_ok=True)
    stamp = datetime.datetime.now().strftime("%Y%m%d-%H%M%S")
    path = backup_dir / f"{name}-{BACKUP_TAG}-{stamp}.json"
    path.write_text(
        json_util.dumps(documents, json_options=json_util.CANONICAL_JSON_OPTIONS, indent=2),
        encoding="utf-8",
    )
    return path


def restore(scenes, path):
    from bson import json_util

    documents = json_util.loads(pathlib.Path(path).expanduser().read_text(encoding="utf-8"))
    for document in documents:
        scenes.replace_one({"_id": document["_id"]}, document, upsert=True)
        print(f"  restored {document.get('title')!r} (_id={document['_id']})")
    print(f"Restored {len(documents)} scene(s) from {path}.")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--apply", action="store_true", help="back up, then change the scenes")
    parser.add_argument("--backup-dir", type=pathlib.Path, default=DEFAULT_BACKUP_DIR,
                        help=f"where --apply writes the backup (default {DEFAULT_BACKUP_DIR})")
    parser.add_argument("--restore", metavar="FILE", help="put the scenes in this backup back, and do nothing else")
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
        scenes = client[settings["database"]][settings["scenes"]]
        print(f"{settings['database']}.{settings['scenes']} on {settings['host']}:{settings['port']}")
        if args.restore:
            restore(scenes, args.restore)
            return

        planned, unknown = plan(scenes)
        for title in unknown:
            print(f"  {title!r}: not in the table, its mode is left alone (FREE when unset)")
        if not planned:
            print("Every scene in the table has its mode, and none has a retired field. Nothing to do.")
            return
        for document, _, line in planned:
            print(f"  {document.get('title')!r} (_id={document['_id']}): {line}")
        if not args.apply:
            print("Run again with --apply to back the scenes up and change them.")
            return

        path = backup([document for document, _, _ in planned], args.backup_dir.expanduser(), settings["scenes"])
        print(f"Backed up {len(planned)} scene(s) to {path}")
        for document, update, _ in planned:
            scenes.update_one({"_id": document["_id"]}, update)
            print(f"  changed {document.get('title')!r}")
        print(f"Restore with: python db/set_vertical_scroll_modes.py --restore \"{path}\"")
    finally:
        client.close()


if __name__ == "__main__":
    main()
