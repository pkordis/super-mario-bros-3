"""Checks set_color_variants.py's numbering without a database.

    cd db && python -m unittest test_set_color_variants.py
"""
import unittest

import set_color_variants as script

IN_DATA = script.COLLECTIONS["enemies"]
ON_RECORD = script.COLLECTIONS["levelObjects"]


class FakeCollection:
    def __init__(self, records):
        self.records = records

    def find(self, query, projection):
        return [record for record in self.records if matches(record, query)]


def matches(record, query):
    for field, condition in query.items():
        if "$ne" in condition and record.get(field) == condition["$ne"]:
            return False
    return True


def database(enemies=(), object_stamps=(), level_objects=()):
    return {
        "enemies": FakeCollection(list(enemies)),
        "objectStamps": FakeCollection(list(object_stamps)),
        "levelObjects": FakeCollection(list(level_objects)),
    }


class StampNumberingTest(unittest.TestCase):
    def test_the_records_of_a_key_are_numbered_from_0_in_their_data(self):
        records = [{"_id": 1}, {"_id": 2, "data": {"speed": "fast"}}, {"_id": 3, "data": None}]

        variants = script.number(records, IN_DATA)

        self.assertEqual({
            1: (0, {"$set": {"data": {"colorVariant": 0}}}),
            2: (1, {"$set": {"data.colorVariant": 1}}),
            3: (2, {"$set": {"data": {"colorVariant": 2}}}),
        }, variants)

    def test_a_variant_already_set_is_kept_and_skipped(self):
        records = [{"_id": 1, "data": {"colorVariant": 0}}, {"_id": 2, "data": {}}]

        self.assertEqual({2: (1, {"$set": {"data.colorVariant": 1}})}, script.number(records, IN_DATA))

    def test_types_are_numbered_apart_and_map_npcs_are_left_out(self):
        changes, shared = script.plan(database(enemies=[
            {"_id": "a", "enemyType": "GOOMBA_NORMAL", "context": "LEVEL_SCENE"},
            {"_id": "b", "enemyType": "GOOMBA_NORMAL", "context": "LEVEL_SCENE"},
            {"_id": "c", "enemyType": "GOOMBA_RED", "context": "LEVEL_SCENE"},
            {"_id": "d", "enemyType": "HAMMER_BRO", "context": "WORLD_MAP"},
        ]))

        self.assertEqual({"a": 0, "b": 1, "c": 0}, {key: variant for key, (variant, _) in changes["enemies"].items()})
        self.assertEqual(1, len(shared))

    def test_a_key_with_more_than_16_records_stops_the_run(self):
        with self.assertRaises(SystemExit):
            script.plan(database(enemies=[{"_id": n, "enemyType": "GOOMBA_NORMAL"} for n in range(17)]))


class LevelObjectNumberingTest(unittest.TestCase):
    def test_level_objects_of_one_type_with_other_data_each_get_0(self):
        changes, shared = script.plan(database(level_objects=[
            {"_id": 1, "type": None},
            {"_id": 2, "type": "QUESTION_BLOCK", "data": {"reward": "COIN"}},
            {"_id": 3, "type": "QUESTION_BLOCK", "data": {"reward": "SUPER_LEAF"}},
            {"_id": 4, "type": "QUESTION_BLOCK"},
        ]))

        self.assertEqual({2: (0, {"$set": {"colorVariant": 0}}), 3: (0, {"$set": {"colorVariant": 0}}),
                          4: (0, {"$set": {"colorVariant": 0}})}, changes["levelObjects"])
        self.assertEqual([], shared)

    def test_level_objects_with_the_same_data_in_another_form_share_a_key(self):
        changes, shared = script.plan(database(level_objects=[
            {"_id": 1, "type": "BRICK_BLOCK_WITH_REWARD", "data": {"numberOfCoins": 10, "invisible": True}},
            {"_id": 2, "type": "BRICK_BLOCK_WITH_REWARD", "data": {"invisible": "true", " numberOfCoins": "10 "}},
        ]))

        self.assertEqual([0, 1], sorted(variant for variant, _ in changes["levelObjects"].values()))
        self.assertEqual(1, len(shared))

    def test_the_variant_in_the_data_is_moved_onto_the_record_and_renumbered(self):
        records = [
            {"_id": 1, "type": "QUESTION_BLOCK", "data": {"reward": "COIN", "colorVariant": 3}},
        ]

        changes = script.number(records, ON_RECORD)

        self.assertEqual({1: (0, {"$set": {"colorVariant": 0}, "$unset": {"data.colorVariant": ""}})}, changes)

    def test_a_variant_on_the_record_is_kept_and_a_leftover_in_the_data_removed(self):
        records = [
            {"_id": 1, "type": "QUESTION_BLOCK", "colorVariant": 0},
            {"_id": 2, "type": "QUESTION_BLOCK", "colorVariant": 1, "data": {"colorVariant": 4}},
            {"_id": 3, "type": "QUESTION_BLOCK", "data": {}},
        ]

        changes = script.number(records, ON_RECORD)

        self.assertEqual({
            2: (1, {"$unset": {"data.colorVariant": ""}}),
            3: (2, {"$set": {"colorVariant": 2}}),
        }, changes)


if __name__ == "__main__":
    unittest.main()
