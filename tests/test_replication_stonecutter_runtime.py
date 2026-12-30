import copy
import hashlib
import json
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "scripts"))
import build_replication_stonecutter_runtime as MODULE
CATALOG = ROOT / "docs/research/replication-stonecutter-catalog-2026-11-23"


class ReplicationStonecutterRuntimeTest(unittest.TestCase):
    def test_frozen_catalog_produces_all_five_resources(self):
        with tempfile.TemporaryDirectory() as directory:
            out = Path(directory)
            paths = MODULE.write_runtime(CATALOG, out)
            files = {p.relative_to(out).as_posix(): json.loads(p.read_text()) for p in paths}
            # Exact historical #565 output and anchor bytes. The three native tags
            # intentionally differ because the current pack owns other exclusions.
            canonical = "tmm/tags/item/replication/stonecutter_outputs.json"
            self.assertEqual(hashlib.sha256((out / canonical).read_bytes()).hexdigest(),
                             "aaa55852ec5d855b4e32ff69768ca020c3a9f075fef20c08160775ddb56747b2")
            self.assertEqual(hashlib.sha256((out / MODULE.STONE_PATH).read_bytes()).hexdigest(),
                             "4859c96c5b278df4458ff5cfcad7c43525a8504c90606bf8eee5f760f97f6f42")
        items = files[canonical]["values"]
        self.assertEqual(len(items), 1720)
        self.assertIn("minecraft:cut_copper", items)
        self.assertIn("minecraft:stone_stairs", items)
        self.assertEqual(len(files), 5)
        for tag in MODULE.NATIVE_TAGS:
            namespace, name = tag.split(":", 1)
            path = f"{namespace}/tags/item/{name}.json"
            current = json.loads((MODULE.DATA / path).read_text())["values"]
            self.assertIn("traders_vengeance:pardon_scroll", current)
            self.assertEqual(sum(item.startswith("tyr_progression:curious_scroll_") for item in current), 21)
            self.assertEqual(files[path], {"replace": False, "values": current + ["#" + MODULE.CANONICAL]})
        anchor = files["replication/recipe/matter_values/c/tags/stones.json"]
        self.assertEqual(anchor["input"], {
            "type": "neoforge:difference",
            "base": {"tag": "c:stones"},
            "subtracted": {"tag": "tmm:replication/stonecutter_outputs"},
        })
        self.assertEqual(anchor["matter"], [{"type": "replication:earth", "amount": 2.0}])

    def test_staging_is_idempotent_and_preserves_optional_members(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "tag.json"
            optional = {"id": "example:optional", "required": False}
            ref = "#" + MODULE.CANONICAL
            values = [ref, "example:item", optional, ref, "example:item", optional]
            path.write_text(json.dumps({"replace": False, "values": values}))
            for _ in range(2):
                result = MODULE.merge_tag(path)
                self.assertEqual(result, {"replace": False, "values": ["example:item", optional, ref]})
                path.write_text(json.dumps(result))
            path.write_text('{"replace":true,"values":["example:bad"]}')
            with self.assertRaises(ValueError):
                MODULE.merge_tag(path)
            with self.assertRaises(FileNotFoundError):
                MODULE.runtime_files(["example:item"], Path(directory))

    def test_refuses_live_destination_wrong_jar_and_wrong_capture(self):
        with self.assertRaisesRegex(ValueError, "staging"):
            MODULE.write_runtime(CATALOG, MODULE.DATA / "future")
        with self.assertRaisesRegex(ValueError, "Packwiz pin"):
            MODULE.native_anchors(CATALOG / "summary.json")
        with tempfile.TemporaryDirectory() as directory:
            out = Path(directory) / "new"
            with self.assertRaisesRegex(ValueError, "digest"):
                MODULE.write_runtime(CATALOG, out, CATALOG / "summary.json")
            self.assertFalse(out.exists())

    def test_nonhistorical_inputs_require_resolved_items_and_live_anchor_payloads(self):
        empty = {"id": "minecraft:air", "count": 0}
        good = {
            "schema": 1, "errors": [],
            "items": [{"id": "example:tile", "tags": ["c:stones"]}],
            "recipes": [
                {"type": "minecraft:stonecutting", "id": "example:cut",
                 "output": {"id": "example:tile", "count": 1}},
                {"type": "replication:matter_value", "id": MODULE.STONES, "output": empty,
                 "payload": {"type": "replication:matter_value", "input": {"tag": "c:stones"},
                             "matter": [{"type": "replication:earth", "amount": 2.0}]}},
            ],
        }
        self.assertEqual(MODULE.validate_capture(good), {MODULE.STONES})
        for mutation in (
            lambda d: d["errors"].append("read failed"),
            lambda d: d["items"].clear(),
            lambda d: d["items"][0].pop("tags"),
            lambda d: d["recipes"].append(d["recipes"][0]),
            lambda d: d["recipes"][0].update(output=empty),
            lambda d: d["recipes"][0]["output"].update(count=True),
            lambda d: d["recipes"][0].pop("type"),
            lambda d: d["recipes"].pop(),
            lambda d: d["recipes"][1].update(id="unreviewed:anchor"),
            lambda d: d["recipes"][1].pop("payload"),
            lambda d: d["recipes"][1]["payload"].update(input={"tag": "example:other"}),
            lambda d: d["recipes"][1]["payload"]["matter"][0].update(amount=3.0),
        ):
            data = copy.deepcopy(good)
            mutation(data)
            with self.subTest(data=data), self.assertRaises(ValueError):
                MODULE.validate_capture(data)

    def test_new_explicit_anchor_fails_closed(self):
        with tempfile.TemporaryDirectory() as directory:
            source = Path(directory) / "catalog"
            source.mkdir()
            for name in ("summary.json", "proposed-native-tag-values.json", "stonecutter-outputs.csv"):
                (source / name).write_bytes((CATALOG / name).read_bytes())
            csv_file = source / "stonecutter-outputs.csv"
            contents = csv_file.read_text()
            self.assertIn("c:stones", contents)
            csv_file.write_text(contents.replace("c:stones", "c:unexpected_anchor", 1))
            output = Path(directory) / "out"
            with self.assertRaisesRegex(ValueError, "Uncovered explicit matter anchor"):
                MODULE.write_runtime(source, output)
            self.assertFalse(output.exists())

    def test_missing_anchor_cell_cannot_be_treated_as_false(self):
        with tempfile.TemporaryDirectory() as directory:
            source = Path(directory) / "catalog"
            source.mkdir()
            for name in ("summary.json", "proposed-native-tag-values.json", "stonecutter-outputs.csv"):
                (source / name).write_bytes((CATALOG / name).read_bytes())
            path = source / "stonecutter-outputs.csv"
            path.write_text(path.read_text().replace(",False,c:stones", ",,c:stones", 1))
            with self.assertRaisesRegex(ValueError, "Uncovered explicit matter anchor"):
                MODULE.load_catalog(source)

    def test_unsorted_catalog_fails_closed(self):
        with tempfile.TemporaryDirectory() as directory:
            source = Path(directory)
            for name in ("summary.json", "proposed-native-tag-values.json", "stonecutter-outputs.csv"):
                (source / name).write_bytes((CATALOG / name).read_bytes())
            file = source / "proposed-native-tag-values.json"
            data = json.loads(file.read_text())
            data["tags"][MODULE.NATIVE_TAGS[0]].reverse()
            file.write_text(json.dumps(data))
            with self.assertRaisesRegex(ValueError, "sorted"):
                MODULE.load_catalog(source)


if __name__ == "__main__":
    unittest.main()
