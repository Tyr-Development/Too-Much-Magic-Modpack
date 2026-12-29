"""Offline tests of the #1121 disposable-profile boundary and evidence comparison."""
import contextlib
import hashlib
import io
import json
from pathlib import Path
import sys
import tempfile
import tomllib
import unittest
from unittest.mock import patch
import zipfile

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts/qa-surveys"))
import emi_trial as trial


def archive(*mods):
    data = io.BytesIO()
    with zipfile.ZipFile(data, "w") as z:
        z.writestr("META-INF/neoforge.mods.toml", "".join(f'[[mods]]\nmodId="{m}"\n' for m in mods))
    return data.getvalue()


class Trial(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name)
        self.mc = self.root / "minecraft"
        (self.mc / "mods").mkdir(parents=True)
        self.jar = self.root / "test.jar"
        self.jar.write_bytes(archive("jei"))

    def test_pinned_only(self):
        with self.assertRaisesRegex(ValueError, "Stock"):
            trial.provider("stock", self.jar)
        for profile in ("jemi", "guarded", "tmrv"):
            with self.assertRaisesRegex(ValueError, "sha512 mismatch"):
                trial.provider(profile, self.jar)

    def test_pack_and_trial_agree(self):
        pin = trial.JEI
        self.assertEqual(pin["side"], "both")
        self.assertEqual(pin["filename"], "jei-1.21.1-neoforge-19.64.0.455.jar")
        self.assertEqual(pin["download"]["hash-format"], "sha512")
        target = json.loads((trial.ROOT / "manifest/next-qa-target.json").read_bytes())
        self.assertIn("jei", target["required_mod_ids"])
        index = tomllib.loads((trial.ROOT / "index.toml").read_text("utf-8"))
        paths = {r["file"] for r in index["files"]}
        self.assertTrue({"mods/emi.pw.toml", "mods/jei.pw.toml"} <= paths)
        self.assertFalse(any("tmrv" in p or "toomanyrecipeviewers" in p for p in paths))

    def test_keep_or_swap_installed_jei(self):
        installed = self.mc / "mods" / trial.JEI["filename"]
        installed.write_bytes(self.jar.read_bytes())
        digest = hashlib.sha512(installed.read_bytes()).hexdigest()
        cfg = self.root / "instance.cfg"
        with patch.object(trial, "baseline", return_value={"source": "a" * 40}), \
                patch.dict(trial.BRIDGES, {"jemi": ("", installed.name, digest, {"jei"})}):
            with self.assertRaisesRegex(ValueError, "--swap"):
                trial.stage(self.mc, "tmrv")
            cfg.write_text("PreLaunchCommand=java -jar packwiz-installer-bootstrap.jar")
            with self.assertRaisesRegex(ValueError, "prelaunch"):
                trial.stage(self.mc, "stock", swap=True)
            trial.stage(self.mc, "jemi")
            self.assertEqual(installed.read_bytes(), self.jar.read_bytes())

    def test_swap_and_rollback(self):
        installed = self.mc / "mods" / trial.JEI["filename"]
        installed.write_bytes(self.jar.read_bytes())
        parked = installed.with_suffix(".jar.disabled")
        tmrv = self.mc / "mods" / "trial.jar"
        data = archive("jei", "toomanyrecipeviewers")
        with patch.object(trial, "baseline", return_value={"source": "a" * 40}), \
                patch.object(trial, "provider", return_value=(tmrv.name, data)):
            tmrv.write_bytes(b"collision")
            with self.assertRaises(FileExistsError):
                trial.stage(self.mc, "tmrv", swap=True)
            self.assertEqual(installed.read_bytes(), self.jar.read_bytes())
            self.assertFalse(parked.exists())
            tmrv.unlink()
            trial.stage(self.mc, "tmrv", swap=True)
            self.assertFalse(installed.exists())
            self.assertEqual(parked.read_bytes(), self.jar.read_bytes())
            self.assertEqual(tmrv.read_bytes(), data)

    def test_real_and_stub_identities(self):
        for profile, ids in (("jemi", ("jei",)), ("tmrv", ("toomanyrecipeviewers", "jei"))):
            self.jar.write_bytes(archive(*ids))
            url, name, _, expected = trial.BRIDGES[profile]
            digest = hashlib.sha512(self.jar.read_bytes()).hexdigest()
            with patch.dict(trial.BRIDGES, {profile: (url, name, digest, expected)}):
                self.assertEqual(trial.provider(profile, self.jar)[0], name)

    def test_no_overwrite_or_partial_stage(self):
        script = self.mc / "kubejs" / trial.SCRIPT
        with patch.object(trial, "baseline", return_value={"source": "f" * 40}):
            with patch.object(trial, "provider", return_value=("existing.jar", b"test")):
                existing = self.mc / "mods/existing.jar"
                existing.write_bytes(b"original")
                with self.assertRaises(FileExistsError):
                    trial.stage(self.mc, "jemi")
                self.assertEqual(existing.read_bytes(), b"original")
                self.assertFalse(script.exists())
                self.assertFalse((self.mc / "kubejs" / trial.CONFIG).exists())
            script.write_bytes(b"mine")
            with self.assertRaisesRegex(ValueError, "Existing trial"):
                trial.stage(self.mc, "stock")
            self.assertEqual(script.read_bytes(), b"mine")

    def record(self, profile, sample, **fields):
        cfg = dict(source="s", manifest="m", lock="l", script="v", profile=profile, schema=1,
                   sha512=trial.BRIDGES[profile][2] if profile != "stock" else None)
        record = dict(trial=cfg, session="a", sample=sample, **fields)
        (self.root / f"{profile}-{sample}.json").write_text(json.dumps(record))

    def index(self, profile, sample, unlocked, **extra):
        self.record(profile, sample, categories={"control": 1}, problems=[],
                    checks={key: {"unlocked": unlocked} for key in trial.EXAMPLES}, **extra)

    def compare(self):
        with contextlib.redirect_stdout(io.StringIO()):
            return trial.compare([self.root])

    def complete_evidence(self):
        self.index("stock", 1, False)
        self.assertEqual(self.compare(), 2)
        for profile in ("jemi", "tmrv"):
            self.index(profile, 1, False)
            self.index(profile, 2, True)
            self.record(profile, 3, result={k: "cannot fill" for k in trial.EXAMPLES}, empty=True)
            for i, key in enumerate(trial.EXAMPLES):
                self.record(profile, i + 4, initial={key: "can fill"}, matches=[key], wandUnchanged=True)

    def test_paired_evidence(self):
        self.complete_evidence()
        self.assertEqual(self.compare(), 0)
        self.record("tmrv", 7, initial={}, matches=[], wandUnchanged=False)
        self.assertEqual(self.compare(), 1)

    def test_category_coverage_across_research_states(self):
        self.complete_evidence()
        self.record("stock", 2, categories={"control": 1, "extra": 2}, problems=[], checks={})
        self.assertEqual(self.compare(), 1)
        for profile in ("jemi", "tmrv"):
            self.record(profile, 6, categories={"control": 1, "extra": 1}, problems=[], checks={})
        self.assertEqual(self.compare(), 0)
        (self.root / "stock-2.json").rename(self.root / "stock-0.json")
        self.assertEqual(self.compare(), 0)
        self.record("tmrv", 6, categories={"control": 0, "extra": 1}, problems=[], checks={})
        self.assertEqual(self.compare(), 1)

    def test_different_build_or_client_error(self):
        self.index("stock", 1, False)
        self.index("jemi", 1, True)
        path = self.root / "jemi-1.json"
        report = json.loads(path.read_bytes())
        report["trial"]["source"] = "other"
        path.write_text(json.dumps(report))
        with self.assertRaisesRegex(ValueError, "same build"):
            self.compare()
        self.record("jemi", 1, error="unsupported")
        with self.assertRaisesRegex(ValueError, "unsupported"):
            self.compare()


if __name__ == "__main__":
    unittest.main()
