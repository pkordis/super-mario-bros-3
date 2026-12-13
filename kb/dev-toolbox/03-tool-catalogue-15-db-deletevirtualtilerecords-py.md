<!-- Dev-Toolbox — Knowledge Base / Tool catalogue -->
### db/delete_virtual_tile_records.py

Deletes the stored Rendering Starter and Spawn Point tile records (type `RENDERING_STARTER` or `SPAWN_POINT`,
ids 1 and 2) from the Mongo `tiles` collection. SMB3-75 turned both into virtual objects and removed the tile
types, and a stored tile whose type no longer exists cannot be read back, so the editor does not start until
they are gone. Run it once per database, before starting the editor on the SMB3-75 code.

```
pip install pymongo
python db/delete_virtual_tile_records.py            # lists what it would delete
python db/delete_virtual_tile_records.py --delete   # deletes it
```

- The connection comes from `src/main/resources/application.properties`, overridden by the git-ignored
  `application-local.properties` (host, port, database, username, password, `collection.tiles`). The user is
  authenticated against the database itself, as `MongoDBConfig` does.
- It matches by type, not by id, and prints every record it finds first.
- Nitrite is not covered: there is no local `smb3.db` in use. A Nitrite store would need the same two records
  removed by hand.
