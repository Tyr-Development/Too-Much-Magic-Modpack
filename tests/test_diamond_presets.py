"""TMM #523 content guarantees independent of the optional Economy provider."""
import hashlib
import json
import tomllib
from pathlib import Path
import sys
import unittest

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "scripts"))
from audit_diamond_presets import catalog, matches


class DiamondPresets(unittest.TestCase):
    def test_roster(self):
        data = catalog()
        policy = json.loads((ROOT / "manifest/adventurer-shop-policy.json").read_text())["diamond_stock"]
        path = policy["catalog"]
        self.assertEqual(path, "config/tyr_economy/diamond_stock.json")
        files = tomllib.loads((ROOT / "index.toml").read_text())["files"]
        self.assertEqual([row["hash"] for row in files if row["file"] == path],
                         [hashlib.sha256((ROOT / path).read_bytes()).hexdigest()])
        self.assertEqual(data["schema"], 1)
        self.assertEqual({"minecraft:diamond_" + slot for slot in data["slots"]}, set(policy["items"]))
        self.assertEqual(len(data["slots"]), 7)
        names = set()
        for slot, offers in data["slots"].items():
            with self.subTest(slot=slot):
                self.assertEqual(len(offers), 8)
                builds = [frozenset(item["enchantments"]) for item in offers]
                self.assertEqual(len(set(builds)), 8, "Level changes alone cannot define a preset")
                self.assertEqual(sum(all(key.startswith("minecraft:") for key in ids) for ids in builds), 1)
                for item in offers:
                    self.assertTrue(item["name"].strip())
                    self.assertNotIn(item["name"].casefold(), names)
                    names.add(item["name"].casefold())
                    self.assertIn(item["multiplier"], policy["multipliers"])
        self.assertEqual(len(names), 56)

    def test_enchantments(self):
        path = ROOT / "docs/registry/2026-11-29-2fb5d1cf/indexes/capability/enchantment/0000.json"
        seen = {key for _, key, evidence in json.loads(path.read_text())["rows"] if evidence == "runtime"}
        mending = 0
        for offers in catalog()["slots"].values():
            for offer in offers:
                ench = offer["enchantments"]
                with self.subTest(name=offer["name"]):
                    self.assertIn(len(ench), (3, 4))
                    self.assertFalse(set(ench) - seen)
                    self.assertNotIn("ars_nouveau:reactive", ench)
                    self.assertFalse(any(k.startswith("pastel:") for k in ench))
                    self.assertTrue(all(type(n) is int and n >= 1 for n in ench.values()))
                    mending += int("minecraft:mending" in ench)
        self.assertLessEqual(mending, 2)

    def test_supported_alternatives(self):
        tags = {"chest": ["plate"], "leg": ["leggings"], "armor": ["#chest", "#leg"]}
        holders = {"type": "neoforge:or", "values": ["#leg", "#chest"]}
        self.assertTrue(matches("plate", holders, tags))
        self.assertTrue(matches("leggings", "#armor", tags))
        self.assertFalse(matches("helmet", holders, tags))


if __name__ == "__main__":
    unittest.main()
