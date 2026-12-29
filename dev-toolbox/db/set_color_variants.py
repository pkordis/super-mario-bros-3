"""Give every enemy stamp, object stamp and typed level object its color variant in the Mongo collections.

A level scene stamp's color variant is mandatory, 0 to 15, and unique per key (SMB3-135): the editor refuses a
duplicate and the game fails on a stamp that has none. The keys, and where the variant is stored, are:

- enemies: the enemyType, for the level scene stamps (world map NPCs have no variants); in data.colorVariant;
- objectStamps: the objectType; in data.colorVariant;
- levelObjects: the type and the data, for the records that have a type; in colorVariant, on the record itself.
  Records of one type whose data differs (a ? block with a coin, another with a leaf) are separate keys. The data is
  compared in its text form, keys and values trimmed, as the editor does.

This script numbers the stored records per key, in no particular order: the first record of a key gets 0, the others
1, 2, ... A record that already has a variant where it belongs keeps it, and the others take the lowest numbers still
free. A level object's data.colorVariant, where an earlier run of this script put it, is removed and not kept: it was
numbered per type only.

It lists the keys that end up with more than one variant, and refuses to run when a key has more than 16 records.
Every variant other than 0 needs its sprites in the `n/` subfolders: see kb/color-variants.md, "Variant sprites".

The connection comes from the project's Spring properties, as in delete_virtual_tile_records.py.

By default the script only lists what it would change. Pass --apply to change it.

Needs pymongo:
    pip install pymongo

Usage:
    python db/set_color_variants.py
    python db/set_color_variants.py --apply
"""
import argparse
from collections import defaultdict

from delete_virtual_tile_records import connection_settings

ATTRIBUTE = "colorVariant"
COUNT = 16


def as_text(value):
    """The text the editor's custom data tables hold for a value."""
    if value is None:
        return ""
    if isinstance(value, bool):
        return "true" if value else "false"
    return str(value).strip()


def data_of(record):
    data = record.get("data")
    return data if isinstance(data, dict) else {}


def data_key(record):
    """A level object's data as a key: every entry but the color variant, in text form, in key order."""
    return tuple(sorted(
        (str(name).strip(), as_text(value)) for name, value in data_of(record).items() if name != ATTRIBUTE
    ))


class InData:
    """A stamp whose variant is data.colorVariant."""

    def __init__(self, type_field, query):
        self.type_field = type_field
        self.query = query

    def key(self, record):
        return record.get(self.type_field)

    def variant(self, record):
        value = data_of(record).get(ATTRIBUTE)
        return value if isinstance(value, int) else None

    def change(self, record, variant):
        # A record stored without data, or with data null, gets a data map holding the variant
        if isinstance(record.get("data"), dict):
            return {"$set": {f"data.{ATTRIBUTE}": variant}}
        return {"$set": {"data": {ATTRIBUTE: variant}}}

    def cleanup(self, record):
        return None


class OnRecord:
    """A level object, whose variant is colorVariant on the record and whose key holds its data."""

    type_field = "type"
    query = {"type": {"$ne": None}}

    def key(self, record):
        return record.get("type"), data_key(record)

    def variant(self, record):
        value = record.get(ATTRIBUTE)
        return value if isinstance(value, int) else None

    def change(self, record, variant):
        change = {"$set": {ATTRIBUTE: variant}}
        if ATTRIBUTE in data_of(record):
            change["$unset"] = {f"data.{ATTRIBUTE}": ""}
        return change

    def cleanup(self, record):
        return {"$unset": {f"data.{ATTRIBUTE}": ""}} if ATTRIBUTE in data_of(record) else None


COLLECTIONS = {
    "enemies": InData("enemyType", {"context": {"$ne": "WORLD_MAP"}}),
    "objectStamps": InData("objectType", {}),
    "levelObjects": OnRecord(),
}


def number(records, storage):
    """Returns {record id: (variant, change)} for the records of one key that need a change, keeping set variants."""
    taken = {storage.variant(record) for record in records if storage.variant(record) is not None}
    free = (variant for variant in range(COUNT) if variant not in taken)
    changes = {}
    for record in records:
        variant = storage.variant(record)
        if variant is None:
            variant = next(free)
            changes[record["_id"]] = (variant, storage.change(record, variant))
        elif storage.cleanup(record):
            changes[record["_id"]] = (variant, storage.cleanup(record))
    return changes


def describe(key):
    if isinstance(key, tuple):
        type_name, data = key
        return f"{type_name} {dict(data)}" if data else f"{type_name} (no data)"
    return str(key)


def plan(database):
    """Returns the changes per collection and the keys with more than one variant; exits when a key is too full."""
    changes = {}
    shared = []
    for collection, storage in COLLECTIONS.items():
        by_key = defaultdict(list)
        projection = {"_id": 1, storage.type_field: 1, "data": 1, ATTRIBUTE: 1}
        for record in database[collection].find(storage.query, projection):
            by_key[storage.key(record)].append(record)
        too_many = {describe(key): len(records) for key, records in by_key.items() if len(records) > COUNT}
        if too_many:
            raise SystemExit(f"{collection}: more than {COUNT} records for {too_many}. Nothing changed.")
        changes[collection] = {}
        for key, records in sorted(by_key.items(), key=lambda item: describe(item[0])):
            changes[collection].update(number(records, storage))
            if len(records) > 1:
                shared.append(f"{collection}.{describe(key)}: {len(records)} records, variants 0 to {len(records) - 1}")
    return changes, shared


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--apply", action="store_true", help="write the variants instead of only listing them")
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
        changes, shared = plan(database)
        for collection, records in changes.items():
            print(f"{collection}: {len(records)} record(s) to change")
            for record_id, (variant, change) in records.items():
                print(f"  _id={record_id} -> {ATTRIBUTE}={variant} {change}")
        if shared:
            print("Keys with more than one variant (each variant above 0 needs its n/ sprites):")
            for line in shared:
                print(f"  {line}")
        if not args.apply:
            print("Nothing written. Run again with --apply to write the variants.")
            return
        for collection, records in changes.items():
            for record_id, (_, change) in records.items():
                database[collection].update_one({"_id": record_id}, change)
        print(f"Changed {sum(len(records) for records in changes.values())} record(s).")
    finally:
        client.close()


if __name__ == "__main__":
    main()
