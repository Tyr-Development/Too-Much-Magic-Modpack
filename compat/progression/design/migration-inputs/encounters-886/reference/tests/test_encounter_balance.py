"""Type A pack default and exact native spawn override contract."""
import hashlib
import json
import tomllib
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[1]
class EncounterBalance(unittest.TestCase):
    def test_exact_overrides(self):
        changes = json.loads((ROOT/"docs/qa/encounter-balance-2026-11-29.json").read_text())["changes"]
        self.assertGreaterEqual(len(changes), 20)
        self.assertEqual(len({r["path"] for r in changes}), len(changes))
        for r in changes:
            native = r["native"]
            current = json.loads((ROOT/r["path"]).read_text())
            self.assertEqual(native["spawners"]["type"], r["entity"])
            self.assertEqual(native["spawners"]["weight"], r["before"])
            self.assertEqual(r["after"], max(1, (r["before"]+2)//4))
            self.assertGreaterEqual(r["after"], 1)
            native["spawners"]["weight"] = r["after"]
            self.assertEqual(native, current)
    def test_naga_and_default(self):
        data = tomllib.loads((ROOT/"config/mowziesmobs-common.toml").read_text())
        self.assertEqual(data, {"mobs":{"naga":{"spawn_config":{"spawn_rate":5,"min_group_size":1,"max_group_size":1}}}})
        frontier=json.loads((ROOT/"kubejs/data/apotheosis/advancement/progression/frontier.json").read_text())
        self.assertEqual(frontier["criteria"]["tmm_graduated"], {"trigger":"minecraft:impossible"})
        self.assertEqual({tuple(x) for x in frontier["requirements"]}, {("common_helm",),("common_chest",),("common_legs",),("common_feet",),("common_hand",),("tmm_graduated",)})
        self.assertFalse((ROOT/"kubejs/data/tmm/function/encounters/apply_defaults.mcfunction").exists())
    def test_index(self):
        raw=(ROOT/"index.toml").read_bytes()
        pack=tomllib.loads((ROOT/"pack.toml").read_text())
        self.assertEqual(pack["index"]["hash"],hashlib.sha256(raw).hexdigest())
        indexed={r["file"]:r["hash"] for r in tomllib.loads(raw.decode())["files"]}
        changes=json.loads((ROOT/"docs/qa/encounter-balance-2026-11-29.json").read_text())["changes"]
        for path in [r["path"] for r in changes]+["config/mowziesmobs-common.toml","kubejs/data/apotheosis/advancement/progression/frontier.json"]:
            self.assertEqual(indexed[path],hashlib.sha256((ROOT/path).read_bytes()).hexdigest())
