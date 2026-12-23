"""Offline regression for selected Safe Spawn authority and release evidence."""
import copy
import shutil
import json
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch
import zipfile

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
from verify_safe_spawn_release import ROOT, selection, verify_receipt, verify_contents, terrain_provider
from first_party_runtime import release_pins


class SafeSpawnReleaseTest(unittest.TestCase):
    def test_selection_fails_closed(self):
        root = Path("/fixture")
        jar = root / "module.jar"
        with patch("verify_safe_spawn_release.selected", return_value=[(root / "compat/worldgen", "tmm_safe_spawn", jar)]), patch("verify_safe_spawn_release.release_pins", return_value={}):
            self.assertEqual(selection(root)[0], "legacy")
        with patch("verify_safe_spawn_release.selected", return_value=[(root / "compat/tyr-utilities", "tmm_safe_spawn", jar)]), patch("verify_safe_spawn_release.release_pins", return_value={}):
            with self.assertRaises(ValueError):
                selection(root)
        with patch("verify_safe_spawn_release.selected", return_value=[(root / "compat/tyr-utilities", "tmm_safe_spawn", jar)]), patch("verify_safe_spawn_release.release_pins", return_value={"tmm_safe_spawn": {"repository": "Tyr-Development/Tyr-Utilities"}}):
            self.assertEqual(selection(root)[0], "release")

    def test_utilities_release_owner_is_exact(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            path = "manifest/first-party-runtime.json"
            data = json.loads((ROOT / path).read_text())
            (root / "manifest").mkdir()
            pin = next(m["release"] for m in data["modules"] if m["mod_id"] == "tmm_safe_spawn")
            for wrong in ("Tyr-Development/Tyr-Library", "heatwaveqc/Tyr-Utilities"):
                pin["repository"] = wrong
                (root / path).write_text(json.dumps(data))
                with self.assertRaises(ValueError):
                    release_pins(root)

    def test_receipt_and_provider_drift(self):
        pin = release_pins().get("tmm_safe_spawn")
        if pin is None:
            self.skipTest("Legacy baseline has no Utilities release receipt")
        report_path = Path("docs/qa/provider-refresh-20261204.json")
        report = json.loads((ROOT / report_path).read_text())
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            (root / report_path).parent.mkdir(parents=True)
            (root / "mods").mkdir()
            terrain = json.loads((ROOT / "manifest/infinity-compat.json").read_text()).get("terrain", "tectonic")
            for name in (terrain + ".pw.toml", "lithostitched.pw.toml"):
                (root / "mods" / name).write_bytes((ROOT / "mods" / name).read_bytes())
            contract = ROOT / "manifest/infinity-compat.json"
            if contract.exists():
                (root / "manifest").mkdir()
                data = json.loads(contract.read_text())
                data["enabled"] = False
                (root / "manifest/infinity-compat.json").write_text(json.dumps(data))
            (root / report_path).write_text(json.dumps(report))
            self.assertGreater(verify_receipt(root, pin), 0)
            wrong = copy.deepcopy(report)
            wrong["first_party_release_receipts"]["tmm_safe_spawn"]["worldgen_registry_audit"]["source_commit"] = "0" * 40
            (root / report_path).write_text(json.dumps(wrong))
            with self.assertRaises(ValueError):
                verify_receipt(root, pin)
            (root / report_path).write_text(json.dumps(report))
            if terrain == "lithosphere":
                missing = copy.deepcopy(report)
                del missing["first_party_release_receipts"]["tmm_safe_spawn"]["worldgen_registry_audit"]["local_generation"]["native_registry_job"]
                (root / report_path).write_text(json.dumps(missing))
                with self.assertRaisesRegex(ValueError, "native Lithosphere trial"):
                    verify_receipt(root, pin)
                (root / report_path).write_text(json.dumps(report))
            path = root / "mods" / (terrain + ".pw.toml")
            path.write_text(path.read_text().replace('filename = "', 'filename = "wrong-', 1))
            with self.assertRaises(ValueError):
                verify_receipt(root, pin)

    def test_active_local_generation_and_drift(self):
        pin = release_pins().get("tmm_safe_spawn")
        if not pin or not (ROOT / "manifest/infinity-compat.json").exists():
            self.skipTest("No local generation release")
        contract = json.loads((ROOT / "manifest/infinity-compat.json").read_text())
        if not contract["enabled"]:
            self.skipTest("Activation preview not installed")
        self.assertGreater(verify_receipt(ROOT, pin), 0)
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            for path in ["docs/qa/provider-refresh-20261204.json", "manifest/infinity-compat.json",
                         "config/tyr-infinity-compat.json", "index.toml",
                         *["mods/"+row["slug"]+".pw.toml" for row in contract["providers"]]]:
                target = root / path
                target.parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(ROOT / path, target)
            self.assertGreater(verify_receipt(root, pin), 0)
            conflict = root / "mods/tectonic.pw.toml"
            conflict.write_text('filename = "tectonic.jar"')
            with self.assertRaisesRegex(ValueError, "Conflicting terrain pins"):
                verify_receipt(root, pin)
            conflict.unlink()
            (root / "config/tyr-infinity-compat.json").unlink()
            with self.assertRaises(ValueError):
                verify_receipt(root, pin)
            shutil.copyfile(ROOT / "config/tyr-infinity-compat.json", root / "config/tyr-infinity-compat.json")
            path = root / "mods/alexs-caves-continued.pw.toml"
            path.write_text(path.read_text().replace("side = \"both\"", "side = \"client\""))
            with self.assertRaises(ValueError):
                verify_receipt(root, pin)

    def test_lithosphere_needs_its_own_five_provider_evidence(self):
        trial = json.loads((ROOT / "docs/qa/trials/lithosphere/infinity-compat.json").read_text())
        pin = next(row for row in trial["providers"] if row["slug"] == "lithosphere")
        audit = {"providers": {"mods/lithosphere.pw.toml": {"hash": pin["sha512"]}, "mods/lithostitched.pw.toml": {}},
                 "local_generation": {"terrain": "lithosphere", "semantic_sha256": trial["expected_semantic_sha256"],
                                      "dimension": {"min_y": -128, "height": 640, "logical_height": 640}}}
        self.assertEqual(terrain_provider(trial, audit), "lithosphere")
        with self.assertRaises(ValueError):
            terrain_provider({}, audit)
        audit["local_generation"]["dimension"]["height"] = 448
        with self.assertRaises(ValueError):
            terrain_provider(trial, audit)

    def test_archive_content(self):
        with tempfile.TemporaryDirectory() as temp:
            jar = Path(temp) / "fixture.jar"
            for case in ("valid", "missing_mixin", "nested"):
                with zipfile.ZipFile(jar, "w") as z:
                    z.writestr("io/github/heatwaveqc/tmm/worldgen/SafeSpawnMod.class", b"fixture")
                    if case != "missing_mixin":
                        z.writestr("io/github/heatwaveqc/tmm/worldgen/mixin/RestoreInfinityFluidPickerMixin.class", b"fixture")
                    z.writestr("tmm_worldgen.mixins.json", json.dumps({"required": True, "mixins": ["RestoreInfinityFluidPickerMixin"]}))
                    z.writestr("META-INF/neoforge.mods.toml", '[[mixins]]\nconfig="tmm_worldgen.mixins.json"\n')
                    if case == "nested":
                        z.writestr("nested.jar", b"fixture")
                if case == "valid":
                    verify_contents(jar)
                    for feature in ("inventoryBookFix", "disableBackportPearlTickets"):
                        with self.assertRaises(ValueError):
                            verify_contents(jar, flags={feature: True})
                    with self.assertRaises(ValueError):
                        verify_contents(jar, lithosphere=True)
                else:
                    with self.assertRaises(ValueError):
                        verify_contents(jar)


if __name__ == "__main__":
    unittest.main()
