"""Offline regression for version-independent, non-gating JAWR research."""
import hashlib
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "scripts"))
from audit_jawr_food_jar import AUDIT_PINS, resolve_installed_jars, resolve_pins


class JawrAuditTests(unittest.TestCase):
    def fixture(self, root, release):
        (root / "mods").mkdir(exist_ok=True)
        installed = root / "installed"
        installed.mkdir(exist_ok=True)
        rows = []
        expected = []
        for i, (path, project) in enumerate(AUDIT_PINS.items()):
            name = f"provider-{i}-{release}+mc.jar"
            data = name.encode()
            digest = hashlib.sha256(data).hexdigest()
            (root / path).write_text(
                f'filename = "{name}"\nside = "both"\n'
                f'[download]\nurl = "https://cdn.modrinth.com/{name}"\n'
                f'hash-format = "sha256"\nhash = "{digest}"\n'
                f'[update.modrinth]\nmod-id = "{project}"\n', encoding="utf-8")
            rows.append(f'[[files]]\nfile = "{path}"\nmetafile = true\n')
            jar = installed / name
            jar.write_bytes(data)
            expected.append(jar)
        (root / "index.toml").write_text("\n".join(rows), encoding="utf-8")
        return installed, expected

    def test_live_index(self):
        pins = resolve_pins(ROOT)
        self.assertEqual(len(pins), len(AUDIT_PINS))

    def test_changed_release_resolves_exact_new_files(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            for release in ("old", "new"):
                installed, expected = self.fixture(root, release)
                self.assertEqual(resolve_installed_jars(root, installed), expected)

    def test_missing_and_tampered_jar(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            installed, expected = self.fixture(root, "new")
            expected[0].write_bytes(b"wrong")
            with self.assertRaisesRegex(ValueError, "hash mismatch"):
                resolve_installed_jars(root, installed)
            expected[0].unlink()
            with self.assertRaises(FileNotFoundError):
                resolve_installed_jars(root, installed)

    def test_unindexed_and_wrong_identity(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            self.fixture(root, "new")
            path, project = next(iter(AUDIT_PINS.items()))
            pin = root / path
            pin.write_text(pin.read_text().replace(project, "wrong"))
            with self.assertRaisesRegex(ValueError, "identity"):
                resolve_pins(root)
            (root / "index.toml").write_text("files = []\n")
            with self.assertRaisesRegex(ValueError, "indexed"):
                resolve_pins(root)

    def test_workflow_research_is_optional_and_after_acceptance(self):
        flow = (ROOT / ".github/workflows/full-integration.yml").read_text()
        steps = flow.split("      - name: ")
        research = next(s for s in steps if s.startswith("Collect read-only JAWR"))
        self.assertIn("continue-on-error: true", research)
        self.assertIn("--mods-dir", research)
        self.assertNotIn(".jar", research)
        self.assertIn("inputs.full_smoke == true", research)
        self.assertIn("timeout --kill-after=10s 180s", research)
        self.assertIn("steps.jawr_food_research.outcome == 'failure'", flow)
        for name in ("Full dedicated-server smoke", "Validate retired runtime",
                     "Fail if standalone module", "Freeze immutable",
                     "Produce commit-locked", "Upload the one comprehensive"):
            step = next(s for s in steps if s.startswith(name))
            self.assertLess(steps.index(step), steps.index(research))
            self.assertNotIn("continue-on-error", step)
        self.assertIn("test_jawr_food_audit.py", flow)


if __name__ == "__main__":
    unittest.main()
