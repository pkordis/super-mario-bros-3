"""Rewrite the stored level object rewards COIN_SINGLE and COIN_MULTIPLE to COIN in the Mongo levelObjects collection.

The two coin item types were merged into one, ItemType.COIN (SMB3-119). A stored reward the game no longer knows
falls back to a block's default reward, a coin, so the records still load; this script makes them say COIN, so the
editor shows the reward the block really has. Run it once per database.

The connection comes from the project's Spring properties, as in delete_virtual_tile_records.py.

By default the script only lists what it would change. Pass --apply to change it.

Needs pymongo:
    pip install pymongo

Usage:
    python db/rename_coin_rewards.py
    python db/rename_coin_rewards.py --apply
"""
import argparse

from delete_virtual_tile_records import connection_settings

COLLECTION = "levelObjects"
RETIRED_REWARDS = ["COIN_SINGLE", "COIN_MULTIPLE"]
REWARD = "COIN"


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--apply", action="store_true", help="rewrite the records instead of only listing them")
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
        records = client[settings["database"]][COLLECTION]
        query = {"data.reward": {"$in": RETIRED_REWARDS}}
        found = list(records.find(query, {"_id": 1, "data.reward": 1, "data.blockType": 1}))
        print(f"{settings['database']}.{COLLECTION} on {settings['host']}:{settings['port']}")
        if not found:
            print("No retired coin rewards found. Nothing to do.")
            return
        for record in found:
            data = record.get("data", {})
            print(f"  _id={record['_id']} blockType={data.get('blockType')} reward={data.get('reward')}")
        if not args.apply:
            print(f"{len(found)} record(s) would be rewritten to {REWARD}. Run again with --apply to rewrite them.")
            return
        result = records.update_many(query, {"$set": {"data.reward": REWARD}})
        print(f"Rewrote {result.modified_count} record(s) to {REWARD}.")
    finally:
        client.close()


if __name__ == "__main__":
    main()
