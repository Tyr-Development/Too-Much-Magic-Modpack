import hashlib
import json
from pathlib import Path
import sys
import tempfile
import unittest
from zipfile import ZipFile

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
from audit_structure_intake import inspect


class IntakeTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.path = Path(tmp.name) / "candidate.jar"
        with ZipFile(self.path, "w") as jar:
            jar.writestr("META-INF/neoforge.mods.toml", '[[mods]]\nmodId="candidate"\nversion="1"')
            jar.writestr("data/example/worldgen/structure_set/nested/towns.json", json.dumps({
                "structures": [{"structure": "example:town", "weight": 1}],
                "placement": {"spacing": 50, "frequency": 0.5},
            }))
            jar.writestr("data/example/worldgen/structure/village_test.json",
                         '{"step":"surface_structures","biomes":"#example:forest"}')
            jar.writestr("data/example/tags/worldgen/biome/forest.json",
                         '{"values":["minecraft:birch_forest","#example:other"]}')
            jar.writestr("data/minecraft/tags/worldgen/structure/village.json", '{"values":["example:town"]}')
            jar.writestr("data/example/loot_table/town.json", '["minecraft:elytra","minecraft:elytra"]')
            jar.writestr("data/example/tags/enchantment/test.json", '{"values":[]}')
            jar.writestr("data/example/enchantment/test.json", '{}')

    def test_digest_drift_stops_before_inspection(self):
        with self.assertRaisesRegex(ValueError, "Digest mismatch"):
            inspect(self.path, "sha512", "0" * 128)

    def test_counts_separate_tags_from_registry_entries(self):
        report = inspect(self.path, "sha512", hashlib.sha512(self.path.read_bytes()).hexdigest())
        self.assertEqual(report["sets"]["example:nested/towns"]["members"], ["example:town"])
        self.assertEqual(report["generation_steps"], {"surface_structures": 1})
        self.assertEqual(report["direct_vanilla_village_biomes"], ["minecraft:birch_forest"])
        self.assertEqual(report["loot_table_references"], {"elytra": 1})
        self.assertEqual(report["enchantments"], ["data/example/enchantment/test.json"])
        self.assertEqual(len(report["minecraft_tags"]), 1)
