import hashlib
import json
from pathlib import Path
import sys
import tempfile
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
import survey_third_party_versions as survey


def version(vid, date, *, channel="release", deps=(), mc="1.21.1", loader="neoforge"):
    return {"project_id": "p", "id": vid, "version_number": vid, "version_type": channel,
            "date_published": date + "T00:00:00Z", "dependencies": list(deps),
            "game_versions": [mc], "loaders": [loader],
            "files": [{"filename": vid + ".jar", "primary": True, "size": 10,
                       "hashes": {"sha1": "a" * 40}}]}


def pin(slug="mod", project="p", vid="old"):
    return {"slug": slug, "name": slug, "side": "both", "filename": vid + ".jar",
            "hash_algorithm": "sha1", "hash": "a" * 40,
            "identities": {"modrinth": {"project": project, "version": vid}},
            "origin": "fixture"}


class SurveyTests(unittest.TestCase):
    def test_stable_target_filter_and_current_hash(self):
        old = version("old", "2026-01-01")
        new = version("new", "2026-02-01")
        choices = [old, new, version("beta", "2026-03-01", channel="beta"),
                   version("forge", "2026-04-01", loader="forge"),
                   version("wrongmc", "2026-04-01", mc="1.21.2")]
        def fake(url, key=None):
            if "/version/old" in url:
                return old
            if "/project/p/version?" in url:
                return choices
            return {"id": "p", "client_side": "optional", "server_side": "required"}
        row = survey.discover(pin(), {"minecraft": "1.21.1"}, None, fake)
        self.assertEqual(row["status"], "candidate_metadata_only")
        self.assertEqual(row["candidate"]["version"], "new")
        altered = pin()
        altered["hash"] = "b" * 40
        self.assertEqual(survey.discover(altered, {"minecraft": "1.21.1"}, None, fake)["status"],
                         "lookup_failed")

    def test_missing_credential_and_custom(self):
        p = pin()
        p["identities"] = {"curseforge": {"project": "1", "version": "2"}}
        def must_not_call(*args):
            self.fail("No credential must not trigger provider request")
        row = survey.discover(p, {"minecraft": "1.21.1"}, None, must_not_call)
        self.assertEqual(row["status"], "lookup_failed")
        p["identities"] = {}
        self.assertEqual(survey.discover(p, {"minecraft": "1.21.1"}, None, must_not_call)["status"],
                         "held_no_provider_identity")

    def test_prerelease_baseline_not_promoted(self):
        old = survey.mr_version(version("old", "2026-01-01", channel="beta"), "1.21.1")
        new = survey.mr_version(version("new", "2026-02-01"), "1.21.1")
        self.assertEqual(survey.select_candidate(old, [new]), (None, "held_prerelease_baseline"))

    def test_dependency_missing_and_transitive_hold(self):
        a = dict(pin("a", "p", "old"), current=None,
                 candidate=survey.mr_version(version("new", "2026-02-01",
                     deps=[{"project_id": "q", "dependency_type": "required"}]), "1.21.1"),
                 status="candidate_metadata_only", dependency_holds=[])
        b = dict(pin("b", "q", "b-old"), current=None,
                 candidate=dict(survey.mr_version(version("b-new", "2026-02-01",
                     deps=[{"project_id": "missing", "dependency_type": "required"}]), "1.21.1"),
                     project="q"), status="candidate_metadata_only", dependency_holds=[])
        closure = survey.dependency_closure([a, b])
        self.assertEqual(closure["transitive_blocked_slugs"], ["a", "b"])
        self.assertEqual(a["status"], "candidate_dependency_hold")
        self.assertEqual(b["status"], "candidate_dependency_hold")

    def test_exact_dependency_version_and_side(self):
        a = dict(pin("a", "p"), current=None,
                 candidate=survey.mr_version(version("new", "2026-02-01",
                   deps=[{"project_id": "q", "version_id": "required",
                          "dependency_type": "required"}]), "1.21.1"),
                 status="candidate_metadata_only", dependency_holds=[])
        b = dict(pin("b", "q", "b-old"), current=dict(
                 survey.mr_version(version("b-old", "2026-01-01"), "1.21.1"), project="q"),
                 candidate=None, status="no_newer_stable_metadata", dependency_holds=[])
        closure = survey.dependency_closure([a, b])
        self.assertEqual(closure["direct_holds"][0]["outcome"], "required_exact_version_mismatch")

    def test_indexed_roster_hash_chain(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "mods").mkdir()
            raw = ('name = "Test"\nfilename = "x.jar"\nside = "both"\n[download]\n'
                   'hash-format = "sha1"\nhash = "' + "a" * 40 + '"\n').encode()
            (root / "mods/x.pw.toml").write_bytes(raw)
            index = ('hash-format = "sha256"\n[[files]]\nfile = "mods/x.pw.toml"\n'
                     'metafile = true\nhash = "' + hashlib.sha256(raw).hexdigest() + '"\n').encode()
            (root / "index.toml").write_bytes(index)
            (root / "pack.toml").write_text(
                '[index]\nfile = "index.toml"\nhash-format = "sha256"\nhash = "'
                + hashlib.sha256(index).hexdigest() +
                '"\n[versions]\nminecraft = "1.21.1"\nneoforge = "21.1.265"\n')
            (root / "mods/unindexed.pw.toml").write_text("not installed")
            _, rows = survey.inventory(root)
            self.assertEqual([p["slug"] for p in rows], ["x"])
            (root / "mods/x.pw.toml").write_bytes(raw + b"\n")
            with self.assertRaises(ValueError):
                survey.inventory(root)


if __name__ == "__main__":
    unittest.main()
