#!/usr/bin/env python3
"""Fixture tests for #47 runtime snapshot consistency (not a game export)."""
from __future__ import annotations

import json
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from audit_emc_snapshot import validate

SHA = "a" * 40


class EmcSnapshotTests(unittest.TestCase):
    def setUp(self):
        self.temp = TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.folder = Path(self.temp.name) / ("source-" + SHA[:12] + "-1")
        self.folder.mkdir()
        self.registry = [
            "bountiful:bounty", "minecraft:glass_pane", "minecraft:stick",
            "modx:missing", "modx:zero"
        ]
        self.mapped = {"minecraft:stick": {"emc": 4}, "modx:zero": {"emc": 0}}
        self.status = {
            "schema_version": 1, "registry_items": 5,
            "mapped_positive": 1, "mapped_zero": 1, "unmapped": 3,
            "unmapped_ids": ["bountiful:bounty", "minecraft:glass_pane", "modx:missing"],
            "mapped_zero_ids": ["modx:zero"]
        }
        self.meta = {
            "schema_version": 1, "source_sha_label": SHA,
            "source_sha_verified": False, "projecte_map_generation": 7,
            "captured_utc": "2026-11-23T00:00:00Z",
            "registry_items": 5, "mapped_positive": 1,
            "mapped_zero": 1, "unmapped": 3
        }
        self.write()

    def write(self):
        for name, obj in (
            ("items", {"items": self.registry}),
            ("emc", {"entries": self.mapped}),
            ("status", self.status), ("metadata", self.meta)
        ):
            (self.folder / f"{name}.json").write_text(
                json.dumps(obj, indent=2) + "\n", encoding="utf-8")

    def test_reports_missing_and_zero_separately_and_respects_approved_exceptions(self):
        report = validate(self.folder, SHA)
        self.assertEqual(["modx:missing", "modx:zero"], report["missing_ids"])
        self.assertEqual(["bountiful:bounty", "minecraft:glass_pane", "modx:missing"],
                         sorted(set(self.registry) - set(self.mapped)))
        self.assertEqual(3, report["unmapped_count"])  # includes two approved exceptions
        self.assertEqual(2, report["missing_count"])
        self.assertEqual(1, report["mapped_zero_count"])
        self.assertEqual(report["approved_exceptions_in_registry"], 2)
        self.assertFalse(report["complete"])
        self.assertEqual(len(report["snapshot_file_sha256"]), 4)

    def test_bound_food_prices_tools_batch_and_tag_alternatives(self):
        import hashlib
        self.registry += ["tmm:coin", "tmm:penny"]
        self.mapped.update({"tmm:coin": {"emc": 1600}, "tmm:penny": {"emc": 100}})
        for obj in (self.status, self.meta):
            obj.update(registry_items=7, mapped_positive=3)
        facts = {k: dict(food=False, block_item=False, relic_template=False, max_stack=64,
                         spawn_egg=False, tags=[]) for k in self.registry}
        facts["modx:zero"].update(food=True, food_unit_emc=410500, food_status="VALUED",
                                    food_effects=1, tags=["tmm:shop/buy/food"], food_stack_count=1)
        facts["modx:missing"].update(food=True, food_status="UNSUPPORTED_COMPONENTS",
                                       tags=["tmm:shop/buy/food"])
        raw = json.dumps({"schema_version": 2, "source_sha_label": SHA, "items": facts,
                          "projecte_map_generation": 7, "food_crafting": {"recipes": {
                              "modx:meal": {"output": "modx:zero", "count": 2, "slots": [
                                  {"modx:missing": "modx:missing"},
                                  {"tmm:coin": "tmm:penny", "minecraft:stick": ""}]},
                              "modx:another": {"output": "modx:zero", "count": 1,
                                               "slots": [{"modx:missing": ""}]}}}})
        self.meta["shop_items_sha256"] = hashlib.sha256(raw.encode()).hexdigest()
        (self.folder / "shop-items.json").write_text(raw)
        self.write()
        report = validate(self.folder, SHA, expected_multiplier=100)
        food = report["food"]
        self.assertEqual(food["top_menu"][0]["menu_coins"], 2566)
        self.assertEqual(food["held"][0]["id"], "modx:missing")
        self.assertEqual(food["menu_candidates"], 1)
        alternate, meal = food["crafting_by_output"]["modx:zero"]
        self.assertIsNone(alternate["least_net_batch_emc"])
        self.assertEqual(meal["least_net_batch_emc"], 4)
        self.assertEqual(meal["output_count"], 2)
        self.assertIn("reusable_tool", meal["flags"])
        self.assertIn("container_return", meal["flags"])
        self.assertIn("alternative_inputs", meal["flags"])
        self.assertEqual(meal["slots"][1]["net_runtime_emc"]["tmm:coin"], 1500)
        with self.assertRaisesRegex(ValueError, "denomination"):
            validate(self.folder, expected_multiplier=1)
        (self.folder / "shop-items.json").write_text(raw + " ")
        with self.assertRaisesRegex(ValueError, "digest"):
            validate(self.folder)

    def test_diff_normalizes_units_and_keeps_zero_distinct_from_absent(self):
        from audit_emc_snapshot import compare
        old = self.folder.parent / "old"
        old.mkdir()
        (old / "items.json").write_text(json.dumps(self.registry))
        (old / "emc.json").write_text(json.dumps({"minecraft:stick": 400, "modx:missing": 0}))
        self.assertEqual(compare(self.folder, old, 1, 100), [
            {"id": "modx:missing", "previous_base_emc": "0", "current_base_emc": "unmapped"},
            {"id": "modx:zero", "previous_base_emc": "unmapped", "current_base_emc": "0"}])

    def test_every_exception_retains_reason_and_missing_state(self):
        self.mapped["minecraft:glass_pane"] = {"emc": 0}
        for obj in (self.status, self.meta):
            obj.update(mapped_zero=2, unmapped=2)
        self.status.update(unmapped_ids=["bountiful:bounty", "modx:missing"],
                           mapped_zero_ids=["minecraft:glass_pane", "modx:zero"])
        self.write()
        report = validate(self.folder)
        rows = {row["id"]: row for row in report["review_flags"]}
        self.assertEqual(len(rows), 4)
        self.assertEqual(rows["minecraft:glass_pane"]["reason"], "approved_tiny")
        self.assertEqual(rows["bountiful:bounty"]["policy_key"], "non_transmutable_document_exceptions")
        self.assertEqual(rows["modx:missing"]["reason"], "unresolved")
        self.assertEqual(rows["modx:zero"]["state"], "mapped_zero")
        self.assertNotIn("minecraft:stick", rows)
        self.mapped["modx:zero"] = {"emc": -1}
        self.write()
        with self.assertRaisesRegex(ValueError, "non-negative"):
            validate(self.folder)

    def test_positive_protected_item_is_not_accepted(self):
        self.mapped["bountiful:bounty"]={"emc":16}
        self.status.update(mapped_positive=2,unmapped=2,unmapped_ids=["minecraft:glass_pane","modx:missing"])
        self.meta.update(mapped_positive=2,unmapped=2)
        self.write()
        report=validate(self.folder,SHA)
        self.assertEqual(report["positive_non_transmutable_exception_ids"],["bountiful:bounty"])
        self.assertFalse(report["complete"])

    def test_source_sha_mismatch_is_rejected(self):
        with self.assertRaisesRegex(ValueError, "differs"):
            validate(self.folder, "b" * 40)

    def test_detects_missing_or_tampered_metadata(self):
        self.meta["unmapped"] = 0
        self.write()
        with self.assertRaisesRegex(ValueError, "unmapped"):
            validate(self.folder)

    def test_detects_missing_emc_id_in_status(self):
        self.status["mapped_zero_ids"] = []
        self.write()
        with self.assertRaisesRegex(ValueError, "status IDs"):
            validate(self.folder)

    def test_rejects_partial_exports(self):
        (self.folder / "emc.json").unlink()
        with self.assertRaisesRegex(ValueError, "Incomplete"):
            validate(self.folder)

    def test_rejects_incomplete_staging_directory(self):
        incomplete = self.folder.parent / "incomplete-abc"
        self.folder.rename(incomplete)
        with self.assertRaisesRegex(ValueError, "completed"):
            validate(incomplete)


if __name__ == "__main__":
    unittest.main()
