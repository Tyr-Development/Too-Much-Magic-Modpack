import json
from pathlib import Path
import sys
from tempfile import TemporaryDirectory
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'scripts'))
from export_replication_capture import extract


def observed(value):
    return dict(status="observed", value=value)


class ExportTest(unittest.TestCase):
    def setUp(self):
        temp = TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.path = Path(temp.name) / 'capture.json'
        self.rows = [
            dict(registry="item", id="minecraft:stone_stairs", value=dict(tags=["c:stones"],
                 tags_observation=observed(True))),
            dict(registry="recipe", id="minecraft:stairs", value=dict(type=observed("minecraft:stonecutting"),
                 result_summary=observed(dict(id="minecraft:stone_stairs", count=1)))),
            dict(registry="recipe", id="replication:matter_values/c/tags/stones", value=dict(
                 type=observed("replication:matter_value"),
                 result_summary=observed(dict(id="minecraft:air", count=0)),
                 matter_payload=dict(status="observed", raw_json=json.dumps(dict(input=dict(tag="c:stones"),
                     matter=[dict(type="replication:earth", amount=2.0)])))))]
        self.build = 'a' * 40
        self.path.write_text(json.dumps(dict(schema="tmm-registry-capture/2", build_sha=self.build,
            running=False, command_completed=True, total_entries=3, errors=[],
            coverage={"minecraft:item": dict(status="enumerated", entries=1),
                      "effective:recipe": dict(status="enumerated", entries=2)},
            shards=[dict(file="rows.json", entries=3)])))

    def result(self, sha=None):
        self.path.with_name("rows.json").write_text(json.dumps(self.rows))
        return extract(self.path, sha or self.build)

    def test_observed_payload_and_tags(self):
        data = self.result()
        self.assertEqual(data["recipes"][1]["payload"]["input"], {"tag": "c:stones"})
        self.assertEqual(data["items"][0]["tags"], ["c:stones"])
        self.assertEqual(data["recipes"][0]["output"]["count"], 1)

    def test_reject_mixed_and_missing_evidence(self):
        with self.assertRaisesRegex(ValueError, "integration commit"):
            self.result('b' * 40)
        self.rows[-1]["value"]["matter_payload"] = dict(status="unknown")
        with self.assertRaisesRegex(ValueError, "Missing observation"):
            self.result()
        self.rows.pop()
        with self.assertRaisesRegex(ValueError, "Truncated"):
            self.result()
