"""Static Utilities config/Packwiz cutover guard tests, no game boot."""
import hashlib
import json
from pathlib import Path
import shutil
import tempfile
import tomllib
import unittest

from scripts.verify_qa_inventory import verify_utilities_defaults

ROOT = Path(__file__).resolve().parents[1]
DATA = json.loads((ROOT / "docs/qa/provider-refresh-20261204.json").read_text())["utilities_pack_configuration"]
FILES = [DATA["common"]["path"], DATA["safe_spawn"]["path"], DATA["safe_spawn"]["global_path"], *[r["path"] for r in DATA["data_tags"]]]
MOD = next(m for m in json.loads((ROOT / "manifest/first-party-runtime.json").read_text())["modules"]
           if m["mod_id"] == "tmm_safe_spawn")
LEGACY = {"mod_id": "tmm_economy"}

class UtilitiesDefaultsTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        for name in FILES:
            path = self.root / name
            path.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(ROOT / name, path)
        (self.root / 'manifest').mkdir()
        shutil.copyfile(ROOT / 'manifest/next-qa-target.json', self.root / 'manifest/next-qa-target.json')
        self.index()
    def index(self):
        (self.root / "index.toml").write_text("hash-format = \"sha256\"\n" + "".join(
            "\n[[files]]\nfile = " + json.dumps(name) + "\nhash = " +
            json.dumps(hashlib.sha256((self.root / name).read_bytes()).hexdigest()) + "\n"
            for name in FILES))
    def test_legacy_hold(self):
        self.assertTrue(verify_utilities_defaults(self.root, [MOD, LEGACY]))
        self.assertEqual([], verify_utilities_defaults(self.root, [MOD, dict(LEGACY, release={"tag": "test-fixture"})]))
    def test_config_checks_follow_module_across_repository_transfer(self):
        previous = dict(MOD, release=dict(MOD["release"], repository="heatwaveqc/Tyr-Utilities"))
        self.assertTrue(verify_utilities_defaults(self.root, [previous, LEGACY]))
        self.assertEqual(MOD["release"]["tag"], DATA["source_release"])
        self.assertEqual(tomllib.loads((self.root / FILES[0]).read_text()), DATA["common"]["values"])
    def test_wrong_bytes(self):
        p = self.root / FILES[0]
        p.write_text(p.read_text() + "\n# unexpected change\n")
        with self.assertRaisesRegex(ValueError, "Missing/stale"):
            verify_utilities_defaults(self.root, [MOD])
    def test_disabled_flag_rejected_even_reindexed(self):
        p = self.root / FILES[0]
        p.write_text(p.read_text().replace("charmRecipe = true", "charmRecipe = false"))
        self.index()
        with self.assertRaisesRegex(ValueError, "compatibility defaults"):
            verify_utilities_defaults(self.root, [MOD])
    def test_safe_spawn_policy_preserved(self):
        p = self.root / FILES[1]
        p.write_text(p.read_text().replace("strict = false", "strict = true"))
        self.index()
        with self.assertRaisesRegex(ValueError, "Safe Spawn defaults"):
            verify_utilities_defaults(self.root, [MOD])
    def test_global_server_config_must_match_template(self):
        p = self.root / DATA["safe_spawn"]["global_path"]
        old = tomllib.loads(p.read_text())["enabled"]
        p.write_text(p.read_text().replace("enabled = " + str(old).lower(),
                                          "enabled = " + str(not old).lower()))
        self.index()
        with self.assertRaisesRegex(ValueError, "Safe Spawn defaults"):
            verify_utilities_defaults(self.root, [MOD])
    def test_exact_donor_tag_receipts(self):
        for row in DATA["data_tags"]:
            self.assertEqual(row["hash"], hashlib.sha256((ROOT / row["path"]).read_bytes()).hexdigest())
