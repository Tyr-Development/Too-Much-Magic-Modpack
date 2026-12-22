"""Verify the staged pack-owned Progression configuration and Economy tag receipts."""
import hashlib
import json
import tomllib
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
REPORT = json.loads((ROOT / "docs/qa/provider-refresh-20261204.json").read_text())
P = REPORT["progression_pack_configuration"]
E = REPORT["economy_pack_configuration"]

class ConsumerConfigurationTest(unittest.TestCase):
    def test_pack_owned_files_indexed_and_exact(self):
        index = tomllib.loads((ROOT / "index.toml").read_text())
        entries = {row["file"]:row["hash"] for row in index["files"]}
        for row in P["files"] + E["native_capture_bridges"] + E["shop_tag_receipts"]:
            name = row["path"]
            expected = row.get("sha256",row.get("hash"))
            self.assertEqual(expected, hashlib.sha256((ROOT / name).read_bytes()).hexdigest(), name)
            self.assertEqual(expected, entries[name], name)
    def test_progression_defaults(self):
        common = tomllib.loads((ROOT / "config/tyr_progression-common.toml").read_text())["source_baselines"]
        self.assertEqual(P["dyed_emc"], common.pop("pastel_dye_emc"))
        self.assertEqual(P["common"], common)
        self.assertEqual(P["server"], tomllib.loads((ROOT / "config/tyr_progression-server.toml").read_text()))
        self.assertEqual(P["newbie_allowed_dimensions"], tomllib.loads((ROOT / "config/tyr_progression-newbie-server.toml").read_text())["allowed_dimensions"])
        self.assertIs(P["archlich_priority"], tomllib.loads((ROOT / "config/tyr_progression-archlich-server.toml").read_text())["experimentalArchlichPhylacteryFirst"])
        for name in ("tyr_progression-server.toml","tyr_progression-newbie-server.toml","tyr_progression-archlich-server.toml"):
            self.assertEqual((ROOT / "config" / name).read_bytes(),(ROOT / "defaultconfigs" / name).read_bytes())
    def test_capture_tag_parity(self):
        for row in E["native_capture_bridges"]:
            actual = json.loads((ROOT / row["path"]).read_text())
            self.assertIs(actual["replace"], False)
            self.assertEqual(row["values"], actual["values"])
    def test_shop_tags(self):
        root = ROOT / "kubejs/data/tmm/tags/item/shop"
        paths = [r["path"] for r in E["shop_tag_receipts"]]
        self.assertCountEqual(paths, [p.relative_to(ROOT).as_posix() for p in root.rglob("*.json")])
        replacements = {"buy/food.json", "sell/animal_products.json"}
        for row in E["shop_tag_receipts"]:
            data = json.loads((ROOT / row["path"]).read_text())
            relative = (ROOT / row["path"]).relative_to(root).as_posix()
            self.assertIs(data["replace"], relative in replacements)
            self.assertIs(data["replace"], row.get("replace", False))
            self.assertEqual(row["entries"],len(data["values"]))
