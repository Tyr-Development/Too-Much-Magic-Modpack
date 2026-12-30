"""Offline fixtures for the next class A quest inventory survey."""
import json
from pathlib import Path
import sqlite3
import tempfile
import unittest

from scripts.quest_survey import REGISTRIES, survey

SHA = "a" * 40


class SurveyTests(unittest.TestCase):
    def setUp(self):
        self.tags = Path(self.enterContext(tempfile.TemporaryDirectory()))
        for stem, values in {"zombies": ["#tmm:hunts/husk"], "husk": ["mod:husk", "mod:husk_alt"],
                             "skeletons": [], "creepers": [], "spiders": []}.items():
            (self.tags / (stem + ".json")).write_text(json.dumps({"values": values}), encoding="utf-8")
        db = self.db = sqlite3.connect(":memory:")
        self.addCleanup(db.close)
        db.executescript("CREATE TABLE entries(registry,registry_id,payload_json,evidence);"
                         "CREATE TABLE metadata(key,value);")
        rows = [
            ("item", "mod:fish", {"food": {"nutrition": 0}, "tags": ["c:foods/raw_fish"]}),
            ("item", "mod:plate", {"tags": ["c:foods/edible_when_placed"]}),
            ("item", "mod:ring", {"default_components": {"value": {"relics:data": {}}}}),
            ("entity_type", "mod:husk", {"tags": ["tmm:hunts/husk", "tmm:hunts/zombies"]}),
            ("entity_type", "mod:king", {"tags": ["minecraft:zombies", "c:bosses"], "category": {"value": "monster"}}),
            ("entity_type", "mod:spider_web", {"category": {"value": "misc"}}),
            ("dimension", "mod:age", {}), ("worldgen/biome", "mod:garden", {}),
            ("loot_table", "mod:gameplay/fishing/fish", {"native_value": {"value": {"pools": [{"entries": [
                {"type": "minecraft:item", "name": "mod:fish"}, {"type": "minecraft:tag", "name": "mod:hook"}
            ]}]}}}),
            ("loot_table", "mod:unknown", {"native_value": {"status": "unknown"}})
        ]
        for reg, name, data in rows:
            db.execute("INSERT INTO entries VALUES(?,?,?,'runtime')", (reg, name, json.dumps(data)))
        db.execute("INSERT INTO entries VALUES('item','mod:ghost','{}','static')")
        coverage = {"minecraft:" + r: {"status": "enumerated", "entries": sum(a == r for a, _, _ in rows)}
                    for r in REGISTRIES}
        capture = dict(command_completed=True, build_sha=SHA, captured_utc="example", coverage=coverage)
        db.executemany("INSERT INTO metadata VALUES(?,?)", [("schema_version", "1"), ("build_sha", json.dumps(SHA)),
                                                          ("runtime_capture/example", json.dumps(capture))])

    def test_candidates_keep_evidence_and_unknowns(self):
        report = survey(self.db, SHA, self.tags)
        c = report["chapters"]
        self.assertEqual(len(c["Too Much Magic"]["review_after"]), 6)
        self.assertEqual(c["Too Much Magic"]["completion"], "unverified")
        self.assertIn("table/mod:gameplay/fishing/fish", c["Master Angler"]["leads"]["item/mod:fish"])
        self.assertIn("tag/mod:hook", c["Master Angler"]["tables"]["mod:gameplay/fishing/fish"])
        self.assertIn("minecraft:food", c["The Grand Feast"]["mod:fish"])
        self.assertIn("mod:plate", c["The Grand Feast"])
        self.assertEqual(c["Boss Hunter"]["mod:king"], ["c:bosses"])
        self.assertEqual(c["The Menagerie"]["mod:spider_web"], "misc")
        self.assertEqual(c["World Traveller"]["worldgen/biome"], ["mod:garden"])
        self.assertEqual(c["Treasure Hunter"], {"mod:ring": ["relics:data"]})
        self.assertEqual(report["unknown"]["loot_codec"], ["mod:unknown"])
        self.assertEqual(report["counts"]["item"], 3)
        self.assertNotIn("mod:ghost", json.dumps(report))
        self.assertEqual(report, survey(self.db, SHA, self.tags))

    def test_aliases_and_family_gaps(self):
        hunts = survey(self.db, SHA, self.tags)["hunts"]
        self.assertEqual(hunts["tmm:hunts/husk"]["unregistered"], ["mod:husk_alt"])
        self.assertEqual(hunts["tmm:hunts/zombies"]["missing_tag_members"], ["mod:husk_alt"])
        self.assertEqual(hunts["tmm:hunts/zombies"]["review_unlisted"], {"mod:king": ["minecraft:zombies"]})
        (self.tags / "husk.json").write_text('{"values":["#tmm:hunts/zombies"]}', encoding="utf-8")
        with self.assertRaisesRegex(ValueError, "Cyclic"):
            survey(self.db, SHA, self.tags)

    def test_wrong_build_and_incomplete_warehouse(self):
        with self.assertRaisesRegex(ValueError, "SHA"):
            survey(self.db, "b" * 40, self.tags)
        self.db.execute("DELETE FROM entries WHERE registry='dimension'")
        with self.assertRaisesRegex(ValueError, "dimension"):
            survey(self.db, SHA, self.tags)
        self.db.execute("DELETE FROM metadata WHERE key LIKE 'runtime_capture/%'")
        with self.assertRaisesRegex(ValueError, "single runtime capture"):
            survey(self.db, SHA, self.tags)
