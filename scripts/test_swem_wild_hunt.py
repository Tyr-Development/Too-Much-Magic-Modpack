import importlib.util
import json
import tempfile
import unittest
from pathlib import Path
from zipfile import ZipFile

SPEC = importlib.util.spec_from_file_location("wild_hunt", Path(__file__).with_name("generate_swem_wild_hunt.py"))
wh = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(wh)

class WildHuntTests(unittest.TestCase):
    def test_native_overlay(self):
        with tempfile.TemporaryDirectory() as d:
            p = Path(d) / "fixture.jar"
            ids = ["swem:" + name for name in sorted(wh.CHEST_MODIFIERS)]
            source = "swem:injected/fixture"
            condition = lambda rid: {"condition":"neoforge:loot_table_id", "loot_table_id":rid}
            with ZipFile(p, "w") as z:
                def put(path, obj): z.writestr(path, json.dumps(obj))
                put("data/neoforge/loot_modifiers/global_loot_modifiers.json", {"replace":False, "entries":ids + ["swem:grass_drops", "other:keep"]})
                for n, rid in enumerate(ids):
                    put(wh.path_for(rid,"loot_modifiers"), {"type":"neoforge:add_table", "table":source,
                        "conditions":[condition("minecraft:chests/simple_dungeon" if rid == "swem:dungeon" else "minecraft:chests/fixture_" + str(n))]})
                put(wh.path_for(source,"loot_table"), {"pools":[{"rolls":3,"entries":[
                    {"type":"minecraft:item","name":"swem:fixture_common","weight":4},
                    {"type":"minecraft:item","name":"swem:fixture_rare","weight":1},
                    {"type":"minecraft:empty","weight":5}]}]})
            with ZipFile(p) as z:
                files, report = wh.overlay(z)
            self.assertEqual(len(files),20)
            self.assertEqual(len(report["targets"]),10)
            pool = files[wh.path_for(wh.POOL,"loot_table")]["pools"][0]
            self.assertEqual(pool["rolls"],1)
            self.assertEqual({e["name"]:e["weight"] for e in pool["entries"]},
                             {"swem:fixture_common":4,"swem:fixture_rare":1})
            active = files[wh.path_for("swem:dungeon","loot_modifiers")]
            self.assertEqual(active["table"],wh.POOL)
            self.assertEqual(active["conditions"][-1]["chance"],.075)
            for rid in ids:
                self.assertEqual(files[wh.path_for(rid,"loot_modifiers")]["conditions"][-1]["chance"],.075)
            self.assertNotIn(wh.path_for("swem:grass_drops","loot_modifiers"),files)
            self.assertFalse(any("global_loot_modifiers" in p or "lonely_cottage" in p for p in files))

    def test_independent_native_pool_probabilities_and_bulk_count(self):
        def pool(name, probability, count=None):
            p = {"rolls":1.0,"bonus_rolls":0.0,"entries":[{"type":"minecraft:item","name":name,
                "conditions":[{"condition":"minecraft:random_chance","chance":probability}]}]}
            if count is not None:
                p["functions"]=[{"function":"minecraft:set_count","count":{"type":"minecraft:uniform","min":1.0,"max":count},"add":False}]
            return p
        loot=wh.single_draw({"type":"minecraft:chest","pools":[pool("swem:plate_iron",.35,3.0),
                             pool("swem:dehydrated_rainbow",.01),pool("swem:horse_armor_copper",.2,2.0)]})
        entries={e["name"]:e for e in loot["pools"][0]["entries"]}
        self.assertEqual([entries[n]["weight"] for n in ("swem:plate_iron","swem:dehydrated_rainbow","swem:horse_armor_copper")],[35,1,20])
        self.assertIn("functions",entries["swem:plate_iron"])
        self.assertNotIn("functions",entries["swem:horse_armor_copper"])

    def test_reject_broad_target_and_non_swem_loot(self):
        with self.assertRaises(ValueError):
            wh.ids_from_conditions([{"condition":"minecraft:random_chance","chance":1}])
        with self.assertRaises(ValueError):
            list(wh.weighted_native_entries({"pools":[{"rolls":1,"entries":[
                {"type":"minecraft:item","name":"minecraft:diamond"}]}]}))

    def test_rewards_and_recipes(self):
        files = wh.gateways()
        normal = files["data/tmm/gateways/wild_hunt.json"]
        boss = files["data/tmm/gateways/wild_hunt_pumpkinhead.json"]
        self.assertEqual([len(normal["waves"]),len(boss["waves"])],[5,6])
        self.assertEqual(boss["waves"][-1]["entities"][0]["entity"],wh.SIR)
        self.assertEqual([normal["rewards"][0]["rolls"],boss["rewards"][0]["rolls"]],[10,20])
        for gate in (normal,boss):
            self.assertEqual(gate["rewards"][0]["loot_table"],wh.POOL)
            self.assertTrue(all(not wave.get("rewards") for wave in gate["waves"]))
        self.assertEqual(files["data/tmm/recipe/gateways/wild_hunt_pumpkinhead.json"]["key"]["M"]["item"],wh.PUMPKIN)

if __name__ == "__main__":
    unittest.main()
