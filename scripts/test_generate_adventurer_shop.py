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
            self.assertEqual(json.loads(path.read_text()), {"replace": False, "values": [*prices, "traders_vengeance:pardon_scroll"]})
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

    def test_pardon_has_one_fixed_physical_offer_and_positive_emc(self):
        item = "traders_vengeance:pardon_scroll"
        anchor = json.loads((ROOT / "config/ProjectE/custom_emc.json").read_text())
        base = 1_000_000 * P["coin_emc"] * P["target_efficiency_pct"] // 100
        self.assertEqual([e["emc"] for e in anchor["entries"] if e["id"] == item], [base])
        facts = {item: row("buy/iron_gear", "sell/gems", "eligible/overworld")}
        def offers(shop):
            return [e for t in shop["tabs"] for e in t["entries"] if e["item"]["item"] == item]
        installed = offers(json.loads((ROOT / "config/qshop/shops/tmm.json").read_text()))
        self.assertEqual([(e["type"], e["item"]["count"], e["currency"], e["price"]) for e in installed],
                         [("BUY", 1, "coins", 1_000_000)])
        for scale in (1, 100):
            runtime = runtime_currency_policy(P, {"tmm:coin": 16*scale, "tmm:penny": scale}, scale)
            stock, _ = generate(facts, {item: base*scale}, runtime, T)
            self.assertEqual(offers(stock), installed)
        for bad in (0, base // 2):
            held, audit = generate(facts, {item: bad}, P, T)
            self.assertFalse(offers(held))
            self.assertIn("pardon_appraisal_mismatch", {a["status"] for a in audit})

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
        values["minecraft:nether_quartz_ore"] = 14 * values["minecraft:quartz"]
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
        for name, target in (("diamond", 8960), ("emerald", 17920)):
            ore = offers["BUY", "minecraft:deepslate_" + name + "_ore"]
            gem = offers["SELL", "minecraft:" + name]
            cost = Fraction(ore["price"], ore["item"]["count"])
            payout = Fraction(gem["price"], gem["item"]["count"])
            self.assertEqual(cost, target)
            # Average of native ore_drops, including the extra one-drop outcome.
            for fortune in range(44):
                expected = Fraction(fortune + 1, 2) + Fraction(1, fortune + 2)
                self.assertEqual(expected * payout > cost, fortune == 43)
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

    def test_direct_ore_policy_at_each_denomination(self):
        for family, drop_emc, appraisal in (("diamond", 8192, 114688), ("emerald", 16384, 229376),
                                            ("quartz", 256, 3584), ("coal", 128, 384),
                                            ("lapis", 864, 16848), ("redstone", 64, 864)):
            ore = "minecraft:" + ("nether_" if family == "quartz" else "deepslate_") + family + "_ore"
            facts = {ore: row("buy/ores", "eligible/overworld")}
            for scale in (1, 100):
                policy = dict(P, coin_emc=16 * scale, penny_emc=scale)
                current = P["direct_ores"][family]
                def appraisal_row(amount):
                    _, audit = generate(facts, {ore: amount * scale, current["drop"]: drop_emc * scale}, policy, T)
                    return next(r for r in audit if r["item"] == ore)
                self.assertEqual(appraisal_row(appraisal)["status"], "quoted", family)
                self.assertEqual(appraisal_row(appraisal - 1)["status"], "ore_appraisal_mismatch")
                if family == "diamond":
                    self.assertEqual(appraisal_row(24576)["status"], "ore_appraisal_mismatch")
                    policy["direct_ores"] = dict(P["direct_ores"], diamond=dict(current, multiplier=3))
                    self.assertEqual(appraisal_row(24576)["price"], 1920)
                    self.assertEqual(appraisal_row(114688)["status"], "ore_appraisal_mismatch")

    def test_sell_excludes_ore_ids_and_leaf_tags(self):
        facts = {"minecraft:diamond_ore": row("sell/gems"),
                 "example:rock": row("sell/ingots", extra=("c:ores/iron",)),
                 "example:lump": row("sell/ingots", extra=("c:raw_materials/silver",))}
        _, audit = generate(facts, dict.fromkeys(facts, 8192), P, T)
        self.assertEqual({r["item"] for r in audit if r["status"] == "excluded"}, set(facts))

    def test_provisional_gear_requires_a_matching_recipe(self):
        from preview_historical_adventurer_shop import provisional_candidate
        item = "minecraft:iron_axe"
        facts = {item: row("buy/iron_gear", "eligible/overworld", stack=1)}
        for old, wanted in ((62, [60]), (60, [])):
            shop, _ = provisional_candidate(facts, {"tmm:coin": 64, "minecraft:iron_ingot": 18,
                                                    "minecraft:stick": 4, item: old}, P, T)
            self.assertEqual([e["price"] for t in shop["tabs"] for e in t["entries"]
                              if e["item"]["item"] == item], wanted)

    def test_protected_plants_stay_off_market_and_shop(self):
        from preview_market_quotes import EXCLUDED
        # #1093 protects native first acquisition, including non-seed IDs.
        protected = {
            "pastel:glistering_melon_seeds", "pastel:doombloom_seed",
            "primalmagick:hydromelon_seeds", "witchery:wormwood_seeds",
            "witchery_forbidden_magic:lifeblood", "totemic:cedar_sapling",
            "pastel:nightdew_sprout", "pastel:weeping_gala_sprig",
            "pastel:germinated_jade_vine_bulb", "pastel:nephrite_blossom_bulb",
            "pastel:jadeite_lotus_bulb", "pastel:sawblade_holly_berry",
            "primalmagick:treefolk_seed",
        }
        stock = {item for cat in CATALOG["categories"] for item, _, _ in cat["entries"]}
        market = set()
        for path in (ROOT / "kubejs/data").glob("*/recipe/**/*.json"):
            offer = json.loads(path.read_text())
            if offer.get("type") == "farmingforblockheads:market":
                market.add(offer["result"]["item"])
        self.assertIn("farm_and_charm:barley_seeds", market)
        self.assertIn("herbalbrews:tea_blossom", market)
        self.assertEqual(EXCLUDED, protected)
        self.assertFalse((stock | market) & protected)

    def test_ore_lots_and_refined_settlement(self):
        shop = json.loads((ROOT / "config/qshop/shops/tmm.json").read_text())
        quotes = {(e["type"], e["item"]["item"]): (e["item"]["count"], e["price"])
                  for t in shop["tabs"] for e in t["entries"]}
        self.assertEqual(quotes["BUY", "primalmagick:quartz_ore"], (1, 280))
        self.assertNotIn(("BUY", "minecraft:nether_quartz_ore"), quotes)
        nether = next(e for tab in shop["tabs"] for e in tab["entries"]
                      if e["item"]["item"] == "minecraft:nether_gold_ore")
        self.assertEqual(nether["requiredStages"], ["tmm_shop_nether"])
        self.assertEqual(nether["requiredStageDescriptions"], ["Visit the Nether"])
        self.assertEqual(quotes["BUY", "minecraft:nether_gold_ore"], (1, 2970))
        for ore in ("embers:deepslate_lead_ore", "occultism:silver_ore_deepslate"):
            self.assertEqual(quotes["BUY", ore], (1, 742))
        for metal, buy, sell, raw in (("iron", 371, 806, Fraction(22, 7)),
                                      ("copper", 650, 403, 11),
                                      ("gold", 2970, 6450, Fraction(22, 7))):
            self.assertEqual(quotes["BUY", "minecraft:deepslate_" + metal + "_ore"], (1, buy))
            self.assertEqual(quotes["SELL", "minecraft:" + metal + "_ingot"], (64, sell))
            self.assertGreater(buy, raw * 6 * Fraction(sell, 64))
        for item in set(P["ore_family_overrides"]) | set(P["raw_metal_ids"]):
            self.assertNotIn(("SELL", item), quotes)
        for cat in CATALOG["categories"] + CATALOG["sale_categories"]:
            entries = next(t["entries"] for t in shop["tabs"] if t["uuid"] == "tmm-" + cat["id"])
            self.assertEqual(cat["entries"], [[e["item"]["item"], e["item"]["count"], e["price"]]
                                               for e in entries])


class ResourceEconomyTest(unittest.TestCase):
    @staticmethod
    def roots(name, namespace="tmm"):
        path = ROOT / "kubejs/data" / namespace / "pe_custom_conversions" / (name + ".json")
        return {v.get("tag", v.get("id")): v["emc_value"]
                for v in json.loads(path.read_text())["values"]["before"]}

    def test_ordinary_roots_and_conversions(self):
        metals = self.roots("metals", "projecte")
        drops = self.roots("defaults", "projecte")
        # Fortune V ore_drops rolls 0..6 and clamps zero to one.
        fortune = Fraction(sum(max(1, roll) for roll in range(7)), 7)
        for name, unit in (("copper", 126), ("iron", 252), ("tin", 252), ("silver", 504),
                           ("lead", 504), ("nickel", 1008), ("gold", 2016), ("uranium", 4032)):
            base = Fraction(sum(range(2, 6)), 4) if name == "copper" else 1
            for form, expected in (("ingots/", unit), ("dusts/", unit), ("nuggets/", unit // 9),
                                   ("raw_materials/", 6 * unit), ("ores/", base * fortune * 6 * unit),
                                   ("storage_blocks/", 9 * unit), ("storage_blocks/raw_", 54 * unit)):
                self.assertEqual(metals["c:" + form + name], expected)
            self.assertEqual(unit % 9, 0)
        for gem, emc in (("diamond", 114688), ("emerald", 229376), ("coal", 384),
                         ("lapis", 16848), ("redstone", 864)):
            for prefix in ("minecraft:", "minecraft:deepslate_"):
                self.assertEqual(drops[prefix + gem + "_ore"], emc)
        for quartz in ("minecraft:nether_quartz_ore", "primalmagick:quartz_ore"):
            self.assertEqual(drops[quartz], 3584)
        self.assertLess(metals["c:ores/gold"], drops["minecraft:diamond_ore"])
        self.assertEqual(8 * metals["c:ingots/iron"], metals["c:ingots/gold"])
        self.assertEqual(8192 - 4 * metals["c:ingots/gold"], 128)
        for recipe in ("gold_ingot_to_diamond", "iron_ingot_to_ender_pearl"):
            path = ROOT / "kubejs/data/projecte/recipe/conversions" / (recipe + ".json")
            self.assertIn({"type": "neoforge:false"}, json.loads(path.read_text())["neoforge:conditions"])

    def test_relative_parity_and_long_arithmetic(self):
        netherite = 4 * (self.roots("defaults", "projecte")["minecraft:netherite_scrap"]
                         + self.roots("metals", "projecte")["c:ingots/gold"])
        self.assertEqual(netherite, 4202368)
        draconium = 9 * netherite
        forms = self.roots("draconium")
        for key, expected in (("ingots", draconium), ("nuggets", netherite), ("dusts", draconium),
                              ("storage_blocks", 9 * draconium), ("ores", 3 * draconium)):
            self.assertEqual(forms["c:" + key + "/draconium"], expected)
        chaos = self.roots("chaos_shards")
        for i, form in enumerate(("small_chaos_frag", "medium_chaos_frag", "large_chaos_frag", "chaos_shard")):
            unit = chaos["draconicevolution:" + form]
            self.assertEqual(unit, netherite * 9 ** i)
            self.assertLess(unit * 100 * 64, 2**63)
        exotic = self.roots("exotic_metals")
        scrap = draconium // 4
        for name, unit in (("mithril_ingot", draconium), ("mithril_scrap", scrap), ("raw_mithril", 6 * scrap),
                           ("mithril_ore", 18 * scrap), ("deepslate_mithril_ore", 18 * scrap)):
            self.assertEqual(exotic["irons_spellbooks:" + name], unit)
        self.assertEqual(self.roots("apotheosis_materials")["apotheosis:godforged_pearl"], draconium)
        self.assertEqual(exotic["c:ingots/iesnium"], 576)
        self.assertEqual(exotic["c:ingots/replica"], 8190)
        self.assertEqual(exotic["enigmaticlegacyplus:etherium_ingot"], 4194882)

    def test_seed_charge_preserves_net_productivity(self):
        metals = self.roots("metals", "projecte")
        sulfur = self.roots("sulfur")["c:dusts/sulfur"]
        self.assertEqual(sulfur, metals["c:ingots/copper"])
        seeds = {"neovitae:sulfur": sulfur, "minecraft:gold_nugget": metals["c:nuggets/gold"]}
        for ns, metal in (("minecraft", "copper"), ("minecraft", "iron"), ("minecraft", "gold"),
                          ("occultism", "silver"), ("embers", "lead")):
            seeds[ns + ":raw_" + metal] = metals["c:raw_materials/" + metal]
        for item, unit in seeds.items():
            path = ROOT / "kubejs/data/tmm/recipe/alkahestry" / (item.replace(":", "__") + ".json")
            recipe = json.loads(path.read_text())
            self.assertEqual(recipe["ingredient"]["items"], [item])
            self.assertTrue(recipe["ingredient"]["strict"])
            self.assertEqual(recipe["result_count"], 11 if item == "neovitae:sulfur" else 6)
            self.assertEqual((recipe["result_count"] - 1) * unit, 10 * recipe["charge"])
            self.assertLessEqual(recipe["charge"], 9999)

    def test_exchange_contracts(self):
        def manifest(name):
            return json.loads((ROOT / "manifest" / (name + ".json")).read_text())
        authored, resolved = [{q["title"]: q for q in manifest(name)["quests"]}
                              for name in ("quest_content", "quest_content_resolved")]
        chapter = (ROOT / "config/ftbquests/quests/chapters/endgame_roadmap.snbt").read_text()
        lang = (ROOT / "config/ftbquests/quests/lang/en_us.snbt").read_text()
        policy = manifest("resource-sale-pricing")
        self.assertEqual(policy["coin_emc"], P["coin_emc"])
        self.assertEqual(policy["target_multipliers"], [10, 7.5, 5, 1.25])
        for metal, unit in (("copper", 126), ("iron", 252)):
            rows = [s for s in policy["sales"] if s["item"].startswith("minecraft:" + metal + "_")]
            self.assertEqual(len(rows), 4)
            for i, sale in enumerate(rows):
                title, coins = sale["title"], sale["coins"]
                amount = unit * (1 if i < 2 else 9)
                self.assertEqual((sale["unit_emc"], sale["count"]), (amount, (8, 32, 16, 256)[i]))
                self.assertEqual(sale["input_emc"], amount * sale["count"])
                self.assertEqual(sale["ratio"], policy["target_multipliers"][i])
                self.assertEqual(sale["payout_emc"], sale["input_emc"] * Fraction(sale["ratio"]))
                self.assertEqual(sale["payout_emc"], coins * P["coin_emc"])
                self.assertEqual(sale["repeatable"], i == 3)
                for row_data in (authored[title], resolved[title]):
                    self.assertTrue(row_data["consume_items"])
                    self.assertEqual(row_data["reward"]["coin"], coins)
                    self.assertEqual(row_data["criterion"]["id"], sale["item"])
                    self.assertEqual(row_data["criterion"]["count"], sale["count"])
                description = authored[title]["description"]
                self.assertIn(f"for {coins:,} coins", description)
                self.assertIn('quest.' + resolved[title]["quest_id"] + '.quest_desc: ["' + description + '"]', lang)
                command = 'id: "' + resolved[title]["item_reward_id"] + '", type: "command", command: "'
                self.assertIn(command + 'qshop currency give {p} coins ' + str(coins) + '"', chapter)


if __name__ == "__main__":
    unittest.main()
