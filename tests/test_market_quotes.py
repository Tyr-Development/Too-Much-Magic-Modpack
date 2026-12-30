import hashlib
import json
from pathlib import Path
import sys
from tempfile import TemporaryDirectory
import unittest

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "scripts"))
from preview_market_quotes import COIN, DRAFT, EXCLUDED, POLICY, preview, review, validate_market

SHA = "a" * 40
SEED = "example:seed"
EMERALD = "minecraft:emerald"


def fact(**kwargs):
    return dict(dict(max_stack=64, food=False, spawn_egg=False, block_item=False,
                     relic_template=False, tags=[]), **kwargs)


def listing(item=SEED, **kwargs):
    return dict({"id": "example:market/" + item.split(":")[1], "enabled": True,
                 "preset": "example:seeds", "category": "farmingforblockheads:seeds",
                 "output": {"id": item, "count": 1, "default_stack": True},
                 "payment": {"items": [EMERALD], "count": 1, "special": False}}, **kwargs)


class MarketQuotesTest(unittest.TestCase):
    def setUp(self):
        self.policy = json.loads(POLICY.read_text())
        self.values = {COIN: 16, "tmm:penny": 1, SEED: 5, EMERALD: 16384}
        self.facts = {item: fact() for item in self.values}
        self.capture = {"schema": 1, "build_sha": SHA, "projecte_map_generation": 2,
                        "items": sorted(self.facts), "recipes": [listing()]}

    def check(self, *listings):
        return review(list(listings) or [listing()], self.facts, self.values, self.policy)

    def test_matched_snapshot_measures_currency_once_and_binds_all_receipts(self):
        with TemporaryDirectory() as tmp:
            root = Path(tmp)
            values = {k: v * 100 for k, v in self.values.items()}
            status = dict(schema_version=1, registry_items=4, mapped_positive=4, mapped_zero=0,
                          unmapped=0, unmapped_ids=[], mapped_zero_ids=[])
            shop = dict(schema_version=2, source_sha_label=SHA, projecte_map_generation=2, items=self.facts)
            meta = dict(status, source_sha_label=SHA, projecte_map_generation=2,
                        shop_items_sha256=hashlib.sha256(json.dumps(shop).encode()).hexdigest())
            for name, obj in [("items", sorted(self.facts)), ("emc", values), ("status", status),
                              ("metadata", meta), ("shop-items", shop), ("market", self.capture)]:
                (root / f"{name}.json").write_text(json.dumps(obj))
            market = root / "market.json"
            result = preview(root, market, SHA, 100)
            self.assertEqual(result["coin_emc"], 1600)
            self.assertEqual(result["listings"][0]["id"], "example:market/seed")
            self.assertEqual(result["listings"][0]["proposed_lot"], {
                "item": SEED, "count": 64, "unit_emc": 500, "payment_item": COIN,
                "payment_count": 25, "efficiency": "4/5"})
            with self.assertRaises(ValueError):
                preview(root, market, SHA, 1)
            (root / "shop-items.json").write_text("{}")
            with self.assertRaisesRegex(ValueError, "digest"):
                preview(root, market, SHA, 100)

    def test_mixed_or_incomplete_observations_fail(self):
        for mismatch in [
            {"build_sha": "b"*40}, {"projecte_map_generation": 3}, {"items": []}, {"errors": ["read"]},
            {"recipes": [listing(), listing()]}, {"recipes": [listing(enabled=1)]},
            {"recipes": [listing("other:not_registered")]}, {"recipes": [listing(output={"id": SEED})]},
        ]:
            with self.subTest(mismatch=mismatch), self.assertRaises(ValueError):
                validate_market(self.capture | mismatch, SHA, 2, self.facts)
        self.assertIn("incomplete_enabled_stock", review([], self.facts, self.values, self.policy)["holds"])

    def test_cap_lot_search_before_ranking_and_never_use_pennies(self):
        self.facts[COIN]["max_stack"] = 16
        lot = self.check()["listings"][0]["proposed_lot"]
        self.assertEqual((lot["count"], lot["payment_count"], lot["efficiency"]), (8, 3, "5/6"))
        self.facts[COIN]["max_stack"] = 99
        self.values[SEED] = 1024
        self.assertEqual(self.check()["quoted"], 0)
        self.values[SEED] = 1
        self.facts[SEED]["max_stack"] = 1
        self.assertIn("no_single_stack_coin_lot", self.check()["listings"][0]["holds"])

    def test_never_substitute_an_item_map_for_a_held_effective_quote(self):
        self.facts[SEED] = fact(food=True, food_stack_count=1, food_status="UNSUPPORTED_COMPONENTS")
        self.assertEqual(self.check()["quoted"], 0)
        self.facts[SEED].update(food_status="VALUED", food_unit_emc=64)
        self.assertEqual(self.check()["listings"][0]["proposed_lot"]["unit_emc"], 64)
        self.facts[SEED] = fact()
        for missing in (0, None):
            self.values[SEED] = missing
            self.assertEqual(self.check()["quoted"], 0)

    def test_hold_nondefault_disabled_duplicate_or_unresolved_listings(self):
        for row in [listing(payment=None), listing(enabled=False), listing(preset=None),
                    listing(payment={"items": [EMERALD], "count": 1, "special": True}),
                    listing(payment={"items": [EMERALD], "count": 65, "special": False}),
                    listing(output={"id": SEED, "count": 1, "default_stack": False}),
                    listing(output={"id": SEED, "count": 65, "default_stack": True})]:
            with self.subTest(row=row):
                self.assertEqual(self.check(row)["quoted"], 0)
        result = self.check(listing(), listing(id="another:market/duplicate"))
        self.assertEqual(result["quoted"], 0)
        self.assertIn("incomplete_enabled_stock", result["holds"])

    def test_protected_plants_and_unlisted_starters_never_become_quotes(self):
        self.assertEqual(len(EXCLUDED), 13)
        self.assertEqual(len(DRAFT), 18)
        self.facts.update({item: fact(tags=["c:seeds"]) for item in EXCLUDED})
        self.values.update({item: 64 for item in EXCLUDED})
        self.facts["example:unlisted"] = fact(tags=["minecraft:saplings"])
        result = self.check(*(listing(item) for item in EXCLUDED))
        self.assertIn("protected_listing_present", result["holds"])
        self.assertTrue(all(result["protected_listing_ids"].values()))
        self.assertEqual(result["quoted"], 0)
        gaps = {row["item"] for row in result["coverage_gaps"]}
        self.assertFalse(gaps & EXCLUDED)
        self.assertTrue({"example:unlisted", "forbidden_arcanus:aurum_sapling"} <= gaps)
