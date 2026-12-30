import json
from pathlib import Path
import sys
from tempfile import TemporaryDirectory
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
from export_market_capture import extract


def seen(value):
    return dict(status="observed", value=value)


class MarketCapture(unittest.TestCase):
    def setUp(self):
        temp = TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.path = Path(temp.name) / "manifest.json"
        self.rows = [
            dict(registry="item", id="minecraft:apple", value={}),
            dict(registry="item", id="minecraft:air", value={}),
            dict(registry="recipe", id="sample:market", value={
                "type": seen("farmingforblockheads:market"),
                "result_summary": seen(dict(id="minecraft:apple", count=2)),
                "market": seen(dict(enabled=False, preset="test:fruit", category=None, payment=None,
                                    output=dict(id="minecraft:apple", count=2, default_stack=True)))}),
            dict(registry="recipe", id="sample:other", value=dict(type=seen("minecraft:crafting_shaped")))]
        self.build = "c" * 40
        self.manifest = dict(schema="tmm-registry-capture/2", build_sha=self.build,
            running=False, command_completed=True, total_entries=4, errors=[],
            projecte_start=seen(3), projecte_end=seen(3),
            coverage={"minecraft:item": dict(status="enumerated", entries=2),
                      "effective:recipe": dict(status="enumerated", entries=2)},
            shards=[dict(file="part.json", entries=4)])

    def export(self):
        self.path.write_text(json.dumps(self.manifest))
        self.path.with_name("part.json").write_text(json.dumps(self.rows))
        return extract(self.path, self.build)

    def test_preserve_disabled_and_unknown_payment(self):
        data = self.export()
        self.assertEqual(data["items"], ["minecraft:air", "minecraft:apple"])
        self.assertEqual(data["projecte_map_generation"], 3)
        self.assertEqual(len(data["recipes"]), 1)
        self.assertFalse(data["recipes"][0]["enabled"])
        self.assertIsNone(data["recipes"][0]["payment"])

    def test_map_reload_or_unknown_observation(self):
        self.manifest["projecte_end"] = seen(4)
        with self.assertRaisesRegex(ValueError, "changed"):
            self.export()
        self.manifest["projecte_end"] = seen(3)
        self.rows[2]["value"]["market"] = dict(status="unknown")
        with self.assertRaisesRegex(ValueError, "Missing observation"):
            self.export()

    def test_contradictions_and_duplicate_ids(self):
        self.rows[2]["value"]["result_summary"]["value"]["count"] = 3
        with self.assertRaisesRegex(ValueError, "Market output mismatch"):
            self.export()
        self.rows[1]["id"] = "minecraft:apple"
        with self.assertRaisesRegex(ValueError, "Duplicate item"):
            self.export()
