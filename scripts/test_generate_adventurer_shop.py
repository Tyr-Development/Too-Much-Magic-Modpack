import json
import base64
import gzip
import unittest
from fractions import Fraction
from generate_adventurer_shop import ROOT, POLICY, quote, generate, validate_gem_variants
from emc_quote_units import runtime_currency_policy
from price_adventurer_shop import quote as legacy_quote

P = json.loads(POLICY.read_text())
CATALOG = json.loads((ROOT / "manifest/quest_shop_catalog.json").read_text())
RECEIPT = CATALOG.get("provisional_receipt")
T = json.loads((ROOT / (RECEIPT["legacy_template"] if RECEIPT else "config/qshop/shops/tmm.json")).read_text())

def row(*tags, stack=64, food=False, spawn=False, relic=False, block=None, extra=()):
    return {"tags": ["tmm:shop/" + t for t in tags] + list(extra),
            "max_stack": stack, "food": food, "spawn_egg": spawn,
            "block_item": "buy/ores" in tags if block is None else block,
            "relic_template": relic}

class ShopTest(unittest.TestCase):
    def test_runtime_currency_unit_boundary(self):
        self.assertEqual(P["coin_emc"], 16)
        self.assertEqual(P["penny_emc"], 1)
        base = {"tmm:coin": 16, "tmm:penny": 1}
        scaled = {"tmm:coin": 1600, "tmm:penny": 100}
        runtime = runtime_currency_policy(P, scaled, 100)
        self.assertEqual((runtime["coin_emc"], runtime["penny_emc"]), (1600, 100))
        self.assertEqual(runtime_currency_policy(P, base, 1), P)
        for amount in (1, 18, 1024, 8192, 100000000):
            for side in ("BUY", "SELL"):
                for cap in (1, 16, 64):
                    self.assertEqual(quote(amount, cap, side, P), quote(amount * 100, cap, side, runtime))
            self.assertEqual(legacy_quote(16, amount, 16), legacy_quote(16, amount * 100, 1600))
        self.assertEqual(quote(102400, 1, "BUY", runtime)[:2], (1, 80))
        # Fractional base value survives as a positive mapped runtime integer.
        self.assertEqual(quote(40, 32, "BUY", runtime), (32, 1, Fraction(4, 5)))
        # Positive EMC alone does not guarantee a valid whole-coin lot.
        self.assertIsNone(quote(25, 64, "BUY", runtime))
        self.assertEqual(P["coin_emc"], 16)
        for values, multiplier in ((base, 100), (scaled, 1), ({"tmm:coin":1600,"tmm:penny":1},100),
                                   ({"tmm:coin":1600},100), (scaled, True), (scaled, 0),
                                   ({"tmm:coin":160000,"tmm:penny":10000},100)):
            with self.subTest(values=values, multiplier=multiplier), self.assertRaises(ValueError):
                runtime_currency_policy(P, values, multiplier)


    def test_curious_scroll_fixed_shop_only_prices_and_registry_gate(self):
        prices = P["fixed_entitlement_prices"]
        self.assertEqual(len(prices), 21)
        self.assertEqual(prices["tyr_progression:curious_scroll_bundle"], 16)
        self.assertEqual(prices["tyr_progression:curious_scroll_curio"], 1024)
        coverage = json.loads((ROOT / "manifest/emc-coverage-policy.json").read_text())
        self.assertEqual(set(prices), set(coverage["non_transmutable_entitlement_exceptions"]))
        anchor = json.loads((ROOT / "config/ProjectE/custom_emc.json").read_text())
        self.assertEqual(set(prices), {e["id"] for e in anchor["entries"]
                         if e["id"] in prices and e["emc"] == 0})
        for tag in ("cant_be_scanned", "cant_be_disintegrated", "skip_calculation"):
            path = ROOT / "kubejs/data/replication/tags/item" / (tag + ".json")
            self.assertEqual(json.loads(path.read_text()), {"replace": False, "values": list(prices)})
        facts = {item: row("sell/gems", "buy/raw_materials", "eligible/overworld") for item in prices}
        shop, audit = generate(facts, {}, P, T)
        fixed = [t for t in shop["tabs"] if t["uuid"] == "tmm-curious-scrolls"]
        self.assertEqual(len(fixed), 1)
        self.assertEqual(fixed[0], next(t for t in T["tabs"] if t["uuid"] == "tmm-curious-scrolls"))
        self.assertEqual(len([r for r in audit if r["status"] == "fixed_entitlement"]), 21)
        all_offers = [e for t in shop["tabs"] for e in t["entries"] if e["item"]["item"] in prices]
        self.assertEqual(all_offers, fixed[0]["entries"])
        for bad_facts, bad_values in (({k: v for k, v in facts.items() if k != "tyr_progression:curious_scroll_bundle"}, {}),
                                      (facts, {"tyr_progression:curious_scroll_bundle": 1})):
            held, records = generate(bad_facts, bad_values, P, T)
            self.assertFalse(any(t["uuid"] == "tmm-curious-scrolls" for t in held["tabs"]))
            self.assertEqual(len([r for r in records if r["status"] == "entitlement_registry_or_emc_hold"]), 21)
        invalid = json.loads(json.dumps(T))
        next(t for t in invalid["tabs"] if t["uuid"] == "tmm-curious-scrolls")["entries"][0]["price"] += 1
        with self.assertRaises(ValueError):
            generate(facts, {}, P, invalid)

    def test_exact_bounds(self):
        for value in (1, 2, 9, 18, 64, 144, 8192, 16384, 1000000000000):
            for maximum in (1, 16, 64):
                for side in ("BUY", "SELL"):
                    q = quote(value, maximum, side, P)
                    if q:
                        n, price, efficiency = q
                        self.assertLessEqual(n, maximum)
                        self.assertGreaterEqual(price, 1)
                        self.assertLessEqual(price, P["max_price"])
                        self.assertTrue(Fraction(75,100) <= efficiency <= Fraction(85,100))
        self.assertEqual(quote(6400, 1, "BUY", P)[:2], (1,500))
        self.assertEqual(quote(6400, 1, "SELL", P)[:2], (1,320))
        self.assertIsNone(quote(1, 1, "SELL", P))
        self.assertIsNone(quote(0, 64, "BUY", P))

    def test_new_denomination_and_measured_iron_prices(self):
        anchor = json.loads((ROOT / "config/ProjectE/custom_emc.json").read_text())
        coin = next(e["emc"] for e in anchor["entries"] if e["id"] == "tmm:coin")
        self.assertEqual(coin, 16)
        self.assertEqual(P["coin_emc"], coin)
        penny = next(e["emc"] for e in anchor["entries"] if e["id"] == "tmm:penny")
        self.assertEqual(penny, 1)
        self.assertEqual(P["penny_emc"], penny)
        self.assertEqual(coin // penny, 16)
        for emc, price in [(40,3),(62,5),(90,7),(144,11),(126,10),(72,6)]:
            self.assertEqual(quote(emc,1,"BUY",P)[:2],(1,price))
        self.assertEqual(quote(1024,1,"BUY",P)[:2],(1,80))

    def test_catalogue(self):
        facts = {
            "minecraft:iron_ore": row("buy/ores","eligible/overworld"),
            "minecraft:iron_ingot": row("sell/ingots","sell/gems"),
            "minecraft:nether_quartz_ore": row("buy/ores","eligible/nether"),
            "example:unreviewed_ore": row("buy/ores"),
            "replication:deepslate_replica_ore": row("buy/ores","eligible/overworld"),
            "example:tagged_gate": row("buy/ores","eligible/overworld","buy/progression_excluded"),
            "deeperdarker:gloomslate_iron_ore": row("buy/ores","eligible/otherside"),
            "minecraft:quartz": row("buy/raw_materials","eligible/nether","eligible/overworld"),
            "example:blocked_ore": row("buy/ores","eligible/overworld","excluded"),
            "example:egg": row("buy/ores","eligible/overworld",spawn=True),
            "example:seed": row("buy/ores","eligible/overworld"),
            "minecraft:bread": row("buy/food","eligible/overworld",food=True),
            "example:other_food": row(food=True),
            "apotheosis:gem": row("sell/gems",stack=1),
            "artifacts:thing": row("eligible/overworld",stack=1),
            "minecraft:diamond": row("sell/gems"),
        }
        values = {key: 6400 for key in facts if key != "minecraft:diamond"}
        values["minecraft:nether_quartz_ore"] = 3 * values["minecraft:quartz"]
        shop, audit = generate(facts, values, P, T)
        self.assertEqual((shop,audit), generate(dict(reversed(list(facts.items()))), values, P,T))
        by = {r["item"]: r for r in audit}
        self.assertEqual(by["example:unreviewed_ore"]["status"],"acquisition_review")
        self.assertEqual(by["replication:deepslate_replica_ore"]["status"],"progression_excluded")
        self.assertEqual(by["example:tagged_gate"]["status"],"progression_excluded")
        self.assertEqual(by["deeperdarker:gloomslate_iron_ore"]["status"],"duplicate_ore_variant")
        self.assertNotIn("minecraft:quartz", by)
        self.assertEqual(by["example:blocked_ore"]["status"],"excluded")
        self.assertEqual(by["example:egg"]["status"],"excluded")
        self.assertEqual(by["example:seed"]["status"],"market_only")
        self.assertNotIn("example:other_food", by)
        self.assertNotIn("minecraft:bread", by)
        self.assertEqual(by["apotheosis:gem"]["status"],"component_review")
        self.assertNotIn("artifacts:thing", by)
        self.assertEqual(by["minecraft:diamond"]["status"],"missing_emc")
        self.assertEqual(by["minecraft:iron_ingot"]["category"],"ingots")
        self.assertEqual(by["minecraft:nether_quartz_ore"]["status"],"gated_quote")
        entries = [e for t in shop["tabs"] for e in t["entries"]]
        self.assertEqual(len({e["uuid"] for e in entries}),len(entries))
        gated = next(e for e in entries if e["item"]["item"] == "minecraft:nether_quartz_ore")
        self.assertEqual(gated["requiredStages"],["tmm_shop_nether"])
        self.assertEqual(gated["requiredStageDescriptions"],["Visit the Nether"])
        self.assertFalse(any(e["item"]["item"] == "deeperdarker:gloomslate_iron_ore" for e in entries))
        self.assertEqual(len([e for e in entries if e["item"]["item"] == "tmm:coin"]),2)
        exchange = [e for e in entries if e["item"]["item"] == "tmm:penny"]
        self.assertEqual({(e["type"],e["price"],e["item"]["count"]) for e in exchange},
                         {("BUY",1,16),("SELL",1,16)})

    def test_ore_selection_and_no_direct_relics(self):
        facts = {
            "minecraft:iron_ore": row("buy/ores","eligible/overworld"),
            "minecraft:deepslate_iron_ore": row("buy/ores","eligible/overworld"),
            "deeperdarker:sculk_stone_iron_ore": row("buy/ores","eligible/otherside"),
            "minecraft:raw_iron": row("buy/ores","eligible/overworld"),
            "example:raw_tin": row("buy/ores","eligible/overworld",extra=("c:raw_materials/tin",)),
            "example:ore_dust": row("buy/ores","eligible/overworld",block=False),
            "primalmagick:uranium_ore": row("buy/ores","eligible/overworld"),
            "artifacts:eternal_steak": row("buy/food","buy/artifacts","eligible/overworld",food=True,relic=True,stack=1),
            "relics:ghostly_mantle": row("buy/relics","eligible/overworld","eligible/nether",relic=True,stack=1),
            "artifacts:chorus_totem": row("buy/artifacts","eligible/end",relic=True,stack=1),
            "artifacts:warp_drive": row("buy/artifacts","eligible/overworld",relic=True,stack=1),
            "relics:ring_of_the_seven_deadly_sins": row("buy/relics","eligible/overworld","buy/progression_excluded",relic=True,stack=1),
        }
        values = {key: 1024 for key in facts}
        shop, audit = generate(facts, values, P,T)
        by = {r["item"]:r for r in audit}
        self.assertEqual(by["minecraft:iron_ore"]["preferred_ore"],"minecraft:deepslate_iron_ore")
        self.assertEqual(by["deeperdarker:sculk_stone_iron_ore"]["status"],"duplicate_ore_variant")
        self.assertEqual(by["minecraft:raw_iron"]["status"],"raw_metal_excluded")
        self.assertEqual(by["example:raw_tin"]["status"],"raw_metal_excluded")
        self.assertEqual(by["example:ore_dust"]["status"],"not_ore_block")
        self.assertEqual(by["primalmagick:uranium_ore"]["status"],"quoted")
        self.assertFalse(any(i.startswith(("artifacts:", "relics:")) for i in by))
        values.pop("minecraft:deepslate_iron_ore")
        _, audit = generate(facts,values,P,T)
        by = {r["item"]:r for r in audit}
        self.assertEqual(by["minecraft:deepslate_iron_ore"]["status"],"missing_emc")
        self.assertEqual(by["minecraft:iron_ore"]["status"],"duplicate_ore_variant")

    def test_gem_variants(self):
        def variant(identity, purity, emc, status="roundtrip_ok", maximum=4):
            counts = (1, 2, 4) if maximum == 4 else (1,)
            # Opaque synthetic gzip payloads test plumbing, not Minecraft codec.
            lots = {str(n): base64.b64encode(gzip.compress(
                f"{identity}:{purity}:{n}".encode(), mtime=0)).decode() for n in counts}
            return {"item":"apotheosis:gem", "gem_id":identity, "purity":purity,
                    "unit_emc":emc, "status":status, "max_stack":maximum,
                    "lots":lots if status == "roundtrip_ok" else {}}
        rows = [
            variant("apotheosis:one","cracked",128),
            variant("apotheosis:one","perfect",6400),
            variant("apotheosis:two","perfect",12800),
            variant("apotheosis:three","flawed",0,"missing_emc"),
            variant("apotheosis:four","normal",6400,"codec_mismatch"),
            variant("apotheosis:five","cracked",128,maximum=1),
        ]
        validate_gem_variants(rows, True)
        shop, audit = generate({}, {}, P,T,rows)
        tab = next(t for t in shop["tabs"] if t["name"] == "Apotheosis Gems")
        self.assertEqual(len(tab["entries"]),4)
        self.assertTrue(all(e["type"] == "SELL" and isinstance(e["item"],str) for e in tab["entries"]))
        by = {(r["gem_id"],r["purity"]):r for r in audit if "gem_id" in r}
        cheap = by["apotheosis:one","cracked"]
        self.assertEqual((cheap["count"],cheap["price"]),(2,13))
        self.assertEqual(by["apotheosis:one","perfect"]["price"],320)
        self.assertEqual(by["apotheosis:two","perfect"]["price"],640)
        self.assertEqual(by["apotheosis:three","flawed"]["status"],"missing_emc")
        self.assertEqual(by["apotheosis:four","normal"]["status"],"codec_mismatch")
        self.assertEqual(by["apotheosis:five","cracked"]["status"],"quoted")
        self.assertEqual(len({e["uuid"] for e in tab["entries"]}),4)
        self.assertEqual((shop,audit),generate({}, {}, P,T,list(reversed(rows))))
        with self.assertRaises(ValueError):
            validate_gem_variants(rows + [rows[0]], True)
        with self.assertRaises(ValueError):
            validate_gem_variants(rows, False)
        with self.assertRaises(ValueError):
            validate_gem_variants([{**rows[0], "lots": {"1":"bad"}}], True)
        with self.assertRaises(ValueError):
            validate_gem_variants([{**rows[0], "status":"codec_mismatch"}], True)
        self.assertEqual(validate_gem_variants([],False),[])

    def test_diamond_managed_tab(self):
        shop, audit = generate({}, {}, P, T)
        tab = next(t for t in shop["tabs"] if t["uuid"] == P["diamond_stock"]["tab_uuid"])
        self.assertEqual(tab["entries"], [])
        self.assertTrue(tab["hideWhenEmpty"])
        self.assertEqual(len([r for r in audit if r["status"] == "runtime_rotation_pending"]), 7)

class ProvisionalShopTest(unittest.TestCase):
    def test_active_provisional_receipt_and_fixed_tabs(self):
        if not RECEIPT:
            self.skipTest("No activated provisional receipt")
        import hashlib
        raw = (ROOT / "config/qshop/shops/tmm.json").read_bytes()
        self.assertEqual(hashlib.sha256(raw).hexdigest(), RECEIPT["shop_sha256"])
        current = json.loads(raw)
        self.assertEqual(sum(len(t["entries"]) for t in current["tabs"]), RECEIPT["offer_count"])
        for key in ("tmm-curious-scrolls","tmm-currency"):
            self.assertEqual(next(t for t in current["tabs"] if t["uuid"] == key),
                             next(t for t in T["tabs"] if t["uuid"] == key))
    def test_partial_rollout_preserves_fixed_stock_and_gates(self):
        from preview_historical_adventurer_shop import provisional_candidate
        facts = {
            "minecraft:deepslate_diamond_ore": row("buy/ores", "eligible/overworld"),
            "minecraft:diamond_ore": row("buy/ores", "eligible/overworld"),
            "minecraft:iron_ingot": row("sell/ingots"),
            "relics:chorus_staff": row("buy/relics", "eligible/end", stack=1, relic=True),
            "minecraft:diamond": row("sell/gems"),
            "occultism:iesnium_ore": row("buy/ores", "eligible/overworld"),
        }
        values = {"tmm:coin": 64, "minecraft:diamond_ore": 512,
                  "minecraft:deepslate_diamond_ore": 512,
                  "minecraft:iron_ingot": 256, "occultism:iesnium_ore": 256, "minecraft:diamond": 8192}
        shop, report = provisional_candidate(facts, values, P, T)
        offers = {(e["type"],e["item"]["item"]):e for t in shop["tabs"] for e in t["entries"]}
        self.assertTrue(report["historical_unit_anchor_verified"])
        self.assertIn(("BUY","minecraft:deepslate_diamond_ore"),offers)
        self.assertNotIn(("BUY","minecraft:diamond_ore"),offers)
        self.assertNotIn(("BUY","occultism:iesnium_ore"),offers)
        self.assertEqual(offers[("SELL","minecraft:diamond")]["item"]["count"],64)
        self.assertIn(("SELL","minecraft:iron_ingot"),offers)
        self.assertNotIn(("BUY","relics:chorus_staff"),offers)
        self.assertNotIn(("BUY","bountiful:bountyboard"),offers)
        for key in ("tmm-curious-scrolls","tmm-currency"):
            self.assertEqual(next(t for t in shop["tabs"] if t["uuid"]==key),
                             next(t for t in T["tabs"] if t["uuid"]==key))
        self.assertEqual(len(offers),report["offer_count"])
        self.assertEqual(next(t for t in shop["tabs"] if t["uuid"]==P["diamond_stock"]["tab_uuid"])["entries"],[])

    def test_no_legacy_fallback_without_measured_output(self):
        from preview_historical_adventurer_shop import provisional_candidate
        facts = {"minecraft:diamond_ore": row("buy/ores","eligible/overworld"),
                 "minecraft:deepslate_diamond_ore": row("buy/ores","eligible/overworld")}
        shop, report = provisional_candidate(facts, {"tmm:coin":64}, P, T)
        offers = {(e["type"],e["item"]["item"]):e for t in shop["tabs"] for e in t["entries"]}
        self.assertNotIn(("BUY","minecraft:diamond_ore"),offers)
        self.assertNotIn(("BUY","minecraft:deepslate_diamond_ore"),offers)

    def test_packaged_shop_ore_economics(self):
        current = json.loads((ROOT / "config/qshop/shops/tmm.json").read_text())
        offers = {(e["type"], e["item"]["item"]): e for t in current["tabs"] for e in t["entries"]}
        self.assertEqual(len(offers), RECEIPT["offer_count"])
        self.assertEqual(len({t["uuid"] for t in current["tabs"]}), 12)
        for name, target in (("diamond", 1920), ("emerald", 3840)):
            ore = offers["BUY", "minecraft:deepslate_" + name + "_ore"]
            gem = offers["SELL", "minecraft:" + name]
            cost = Fraction(ore["price"], ore["item"]["count"])
            payout = Fraction(gem["price"], gem["item"]["count"])
            self.assertEqual(cost, target)
            # Average of native ore_drops, including the extra one-drop outcome.
            for fortune in range(10):
                expected = Fraction(fortune + 1, 2) + Fraction(1, fortune + 2)
                self.assertEqual(expected * payout > cost, fortune == 9)
        lapis = offers["BUY", "minecraft:deepslate_lapis_ore"]
        self.assertGreater(Fraction(lapis["price"], lapis["item"]["count"]),
                           9 * Fraction(offers["SELL", "minecraft:lapis_lazuli"]["price"], 64))
        self.assertEqual(offers["BUY", "betterend:thallasium_ore"]["requiredStages"], ["tmm_shop_end"])
        for side, item in offers:
            self.assertFalse(item.startswith(("artifacts:", "relics:", "minecraft:cooked_")))
            if side == "SELL" and not item.startswith("tmm:"):
                cap = 16 if item in {"minecraft:egg","minecraft:honey_bottle","minecraft:ender_pearl"} else 64
                self.assertEqual(offers[side, item]["item"]["count"], cap, item)
        for item in ("farmersdelight:cabbage","aquaculture:atlantic_cod","minecraft:oak_log","minecraft:bone"):
            self.assertIn(("SELL", item), offers)
        self.assertNotIn(("BUY", "minecraft:torch"), offers)
        self.assertEqual(offers["BUY", "minecraft:arrow"]["price"], 560)

    def test_repricing_rejects_stale_direct_ore_and_unquotable_stacks(self):
        facts = {"minecraft:deepslate_diamond_ore": row("buy/ores","eligible/overworld"),
                 "example:crop": row("sell/plant_products", stack=3),
                 "example:meat": row("sell/animal_products", stack=16),
                 "example:steak": row("sell/animal_products", extra=("c:foods/cooked_meat",))}
        for scale in (1, 100):
            values = {item: amount * scale for item, amount in
                      [("minecraft:deepslate_diamond_ore", 512), ("minecraft:diamond",8192),
                       ("example:meat",64), ("example:crop",1), ("example:steak",64)]}
            policy = dict(P, coin_emc=16*scale, penny_emc=scale)
            _, audit = generate(facts, values, policy, T)
            by = {r["item"]: r for r in audit}
            self.assertEqual(by["minecraft:deepslate_diamond_ore"]["status"], "ore_appraisal_mismatch")
            self.assertEqual(by["example:crop"]["status"], "no_valid_lot")
            self.assertEqual(by["example:meat"]["count"], 16)
            self.assertEqual(by["example:steak"]["status"], "excluded")

    def test_managed_stock_policy(self):
        pool = json.loads((ROOT / "kubejs/data/tmm/tags/item/shop/buy/food.json").read_text())
        self.assertTrue(pool["replace"])
        ids = {v["id"] for v in pool["values"]}
        self.assertEqual(len(ids), 132)
        self.assertFalse(any(i.startswith(("minecraft:", "#")) for i in ids))
        config = json.loads((ROOT / "config/tyr-economy-shop.json").read_text())
        self.assertEqual(config["daily_food_count"], 25)
        self.assertEqual(config["food_emc_multiplier"], 10)
        self.assertEqual(config["gateway_recipe_multiplier"], 10)
        blaze = next(g for g in config["gateways"] if g["gateway"] == "gateways:basic/blaze")
        self.assertEqual(set(blaze["stages"]), {"tmm_shop_nether", "tmm_shop_blaze_rod"})

    def test_unverified_historical_units_hold_commodity_but_not_fixed(self):
        from preview_historical_adventurer_shop import provisional_candidate
        facts = {"minecraft:iron_ingot": row("sell/ingots"),
                 "relics:chorus_staff": row("buy/relics","eligible/end",stack=1,relic=True)}
        shop, report = provisional_candidate(facts, {"tmm:coin":6400,"minecraft:iron_ingot":25600}, P, T)
        self.assertFalse(report["historical_unit_anchor_verified"])
        offers = {(e["type"],e["item"]["item"]) for t in shop["tabs"] for e in t["entries"]}
        self.assertNotIn(("SELL","minecraft:iron_ingot"),offers)
        self.assertNotIn(("BUY","relics:chorus_staff"),offers)
        self.assertIn(("BUY","tyr_progression:curious_scroll_bundle"),offers)

if __name__ == "__main__":
    unittest.main()
