"""Offline checks for #1101. No download or game required."""
from hashlib import sha256
from pathlib import Path
import sys
import tempfile
import unittest
from zipfile import ZipFile

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
from audit_chest_luck import expected_bonus, historical, positive_bonus, scan_jar, weighted_entries


class ChestLuckTest(unittest.TestCase):
    def test_floor_precedes_expectation(self):
        self.assertFalse(positive_bonus({"bonus_rolls": -1}))
        self.assertFalse(positive_bonus({"bonus_rolls": {"type": "minecraft:constant", "value": 0}}))
        self.assertEqual(expected_bonus(1, 150.65), 150)
        self.assertEqual(expected_bonus({"min": 0, "max": 1}, 37), 18)
        self.assertEqual(expected_bonus({"min": 1, "max": 4}, 37), 92)
        self.assertEqual(expected_bonus({"min": 2, "max": 3}, 0), 0)
        self.assertAlmostEqual(expected_bonus({"min": 0, "max": 0.05}, 37), 0.85 / 1.85)
        with self.assertRaises(ValueError):
            expected_bonus({"type": "unknown:provider"}, 37)

    def test_historical_injections_are_counted_separately(self):
        evidence = historical()
        self.assertEqual(evidence["bonus_tables"], 72)
        self.assertEqual(evidence["bonus_pools"], 120)
        tables = evidence["tables"]
        self.assertEqual(tables["minecraft:chests/simple_dungeon"]["extra"][2], 36)
        self.assertEqual(tables["graveyard:chests/large_graveyard_loot"]["extra"], [0, 20, 148, 400, 600])
        self.assertIn("the_bumblezone:structures/bee_dungeon", tables)
        self.assertNotIn("goety:archaeology/buried_ritual", tables)

    def test_entry_weight_differs_from_spell_function_quality(self):
        entries = [
            {"type": "minecraft:alternatives", "children": [
                {"type": "minecraft:item", "name": "test:rare", "quality": 2},
                {"type": "minecraft:empty", "quality": 0},
            ]},
            {"type": "minecraft:item", "functions": [
                {"function": "irons_spellbooks:randomize_spell", "quality": {"min": 0, "max": 1}},
            ]},
        ]
        self.assertEqual(list(weighted_entries(entries)), [{"name": "test:rare", "quality": 2}])

    def test_current_input_requires_matching_bytes(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "provider.jar"
            with ZipFile(path, "w") as jar:
                jar.writestr("data/demo/loot_table/other.json",
                             '{"type":"minecraft:chest","pools":[{"bonus_rolls":1}]}')
                jar.writestr("data/demo/loot_table/entities/minion.json", '{"pools":[{"bonus_rolls":2}]}')
                jar.writestr("data/demo/loot_table/loot_modifiers/another.json",
                             '{"pools":[{"bonus_rolls":{"min":0,"max":0}}]}')
                jar.writestr("demo/Provider.class", b"getLuck setBonusRolls")
                jar.writestr("data/demo/loot_modifiers/custom.json", '{"type":"demo:luck"}')
            pin = {"download": {"hash-format": "sha256", "hash": sha256(path.read_bytes()).hexdigest()}}
            data = scan_jar(path, pin)
            self.assertEqual(data["tables"]["demo:other"][0]["bonus_rolls"], 1)
            self.assertEqual(len(data["modifier_signals"]), 1)
            self.assertEqual(data["modifiers"], 1)
            self.assertEqual(data["other_bonuses"], {"demo:entities/minion": [2]})
            self.assertEqual(data["setBonusRolls_candidates"], ["demo/Provider.class"])
            self.assertEqual(data["getLuck_candidates"], ["demo/Provider.class"])
            path.write_bytes(b"different")
            with self.assertRaisesRegex(ValueError, "Pin mismatch"):
                scan_jar(path, pin)


if __name__ == "__main__":
    unittest.main()
