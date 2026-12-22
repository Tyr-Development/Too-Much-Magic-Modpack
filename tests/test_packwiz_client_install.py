import hashlib
from pathlib import Path
import sys
import tempfile
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
from verify_packwiz_client_install import selection, verify_installed, manual_download


class ClientGateTest(unittest.TestCase):
    def test_manual_classifier(self):
        self.assertTrue(manual_download('This mod is excluded from the CurseForge API and must be downloaded manually.'))
        self.assertFalse(manual_download('HTTP response code: 403 for URL: https://api.github.com/repos/comp500/packwiz-installer/releases/latest'))

    def test_live_selection(self):
        root = Path(__file__).resolve().parents[1]
        rows = selection(root)
        self.assertGreater(len(rows), 200)
        self.assertEqual(len(selection(root, ["mods/inkbound.pw.toml"])), 1)

    def test_missing_hash_side_and_extra(self):
        with tempfile.TemporaryDirectory() as tmp:
            home = Path(tmp)
            (home/"mods").mkdir()
            (home/"resourcepacks").mkdir()
            data = b"test"
            h = hashlib.sha256(data).hexdigest()
            rows = [dict(metadata="mods/a.pw.toml", target="mods/a.jar", side="both", algorithm="sha256", hash=h),
                    dict(metadata="mods/b.pw.toml", target="mods/b.jar", side="server", algorithm="sha256", hash=h),
                    dict(metadata="resourcepacks/c.pw.toml", target="resourcepacks/c.zip", side="client", algorithm="sha256", hash=h)]
            self.assertEqual(len(verify_installed(home, rows)), 2)
            (home/"mods/a.jar").write_bytes(data)
            (home/"resourcepacks/c.zip").write_bytes(data)
            self.assertEqual(verify_installed(home, rows), [])
            (home/"mods/a.jar").write_bytes(b"wrong")
            (home/"mods/b.jar").write_bytes(data)
            (home/"mods/extra.jar").write_bytes(data)
            reasons = {f["reason"] for f in verify_installed(home, rows)}
            self.assertEqual(reasons, {"incorrect downloaded hash", "server-only installed", "unexpected download"})


if __name__ == "__main__":
    unittest.main()
