<!-- Dev-Toolbox / Tool catalogue -->
### db/rename_coin_rewards.py

Rewrites the stored level object rewards `COIN_SINGLE` and `COIN_MULTIPLE` to `COIN` in the Mongo `levelObjects`
collection, after the two were merged into `ItemType.COIN` (SMB3-119). Lists the records it would change unless
`--apply` is given.

```
pip install pymongo
python db/rename_coin_rewards.py           # lists the records
python db/rename_coin_rewards.py --apply   # rewrites them
```

- The connection is read as by `db/delete_virtual_tile_records.py`. No backup is written: the change only renames
  the value, and the listing shows each record's id.
- Nitrite is not covered, as for the other `db/` tools.
