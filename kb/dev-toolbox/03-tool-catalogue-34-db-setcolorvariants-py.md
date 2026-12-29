<!-- Dev-Toolbox / Tool catalogue -->
### db/set_color_variants.py

Gives every level scene enemy stamp (`enemies`, all but `WORLD_MAP`), object stamp (`objectStamps`) and typed level
object (`levelObjects`) its color variant (SMB3-135): per key, 0 for the first record, then 1, 2, ... in no particular
order. A record that has one where it belongs keeps it. Lists the changes, and the keys that end up with more than one
variant, unless `--apply` is given. Refuses to run when a key has more than 16 records.

| Collection | Key | Variant stored in |
|---|---|---|
| `enemies` | `enemyType` | `data.colorVariant` |
| `objectStamps` | `objectType` | `data.colorVariant` |
| `levelObjects` | `type` and `data` (text form, keys and values trimmed) | `colorVariant` on the record |

```
pip install pymongo
python db/set_color_variants.py           # lists the records
python db/set_color_variants.py --apply   # writes the variants
cd db && python -m unittest test_set_color_variants.py
```

- The connection is read as by `db/delete_virtual_tile_records.py`. A stamp with no data map gets one holding the
  variant. No backup is written.
- A level object's `data.colorVariant`, left by the first version of the script (numbered per type only), is removed
  and not kept: the level object is renumbered on the record. On the shared database the dry run gives all 21 typed
  level objects variant 0, as no two of one type have the same data.
- Every variant above 0 needs its sprites in the `n/` folders (`kb/color-variants.md`, "Variant sprites").
- Nitrite is not covered, as for the other `db/` tools.
