#!/usr/bin/env python3
"""Offline publication trigger tests; no GitHub writes or Minecraft."""
import unittest
import hashlib
import io
import json
import zipfile
import tempfile
import os
from pathlib import Path
from unittest.mock import patch
import publish_unstable_prism as pub
import tmm_repository_identity as identity

class WaitForSourceTest(unittest.TestCase):
    def run_data(self, status="completed", conclusion="success", **changes):
        repo = {"id": identity.REPOSITORY_ID, "full_name": identity.PERSONAL_REPO,
                "owner": {"id": identity.HUMAN_ID, "login": identity.HUMAN_LOGIN, "type": "User"}}
        data = dict(id=123, workflow_id=pub.LAUNCHER_WORKFLOW_ID, run_attempt=1,
                    repository=repo, head_repository=repo,
                    actor={"id": pub.ACTIONS_BOT_ID}, triggering_actor={"id": pub.ACTIONS_BOT_ID},
                    status=status, conclusion=conclusion, event="workflow_dispatch",
                    head_branch="main", path=".github/workflows/full-integration-launcher.yml",
                    display_title="QA Prism "+"a"*40+" "+"b"*32)
        data.update(changes)
        return data

    @patch.object(pub.time, "sleep")
    @patch.object(pub, "api")
    def test_waits_for_terminal_success(self, api, sleep):
        api.side_effect = [self.run_data("in_progress", None), self.run_data()]
        pub.wait_for_source("123", attempts=2, delay=1)
        self.assertEqual(api.call_count, 2)
        sleep.assert_called_once_with(1)

    @patch.object(pub, "api")
    def test_terminal_failure_refused(self, api):
        api.return_value = self.run_data(conclusion="failure")
        with self.assertRaisesRegex(RuntimeError, "did not succeed"):
            pub.wait_for_source("123")

    @patch.object(pub, "api")
    def test_smoke_and_wrong_branch_refused(self, api):
        for change in (dict(display_title="QA Smoke abc"), dict(head_branch="other"),
                       dict(event="push"), dict(id=124), dict(workflow_id=999),
                       dict(repository={"id": identity.REPOSITORY_ID, "full_name": identity.PERSONAL_REPO,
                                        "owner": {"id": 99, "login": "heatwaveqc", "type": "User"}})):
            api.return_value = self.run_data(**change)
            with self.assertRaisesRegex(RuntimeError, "canonical Prism launcher"):
                pub.wait_for_source("123")

    @patch.object(pub, "api")
    def test_timeout_refused(self, api):
        api.return_value = self.run_data("in_progress", None)
        with self.assertRaisesRegex(RuntimeError, "deadline"):
            pub.wait_for_source("123", attempts=1)

    @patch.object(pub, "api")
    def test_invalid_run_refused_without_api(self, api):
        with self.assertRaisesRegex(RuntimeError, "Invalid source"):
            pub.wait_for_source("123;bad")
        api.assert_not_called()

class FrozenRuntimeTest(unittest.TestCase):
    snap = "a" * 40

    def fixture(self, modules):
        files = {}
        rows = []
        hashes = {}
        buffer = io.BytesIO()
        with zipfile.ZipFile(buffer, "w") as archive:
            for mod, version, external in modules:
                directory = "compat/" + mod.replace("_", "-")
                name = mod + "-" + version + ".jar"
                data = name.encode()
                digest = hashlib.sha256(data).hexdigest()
                row = {"mod_id": mod, "directory": directory}
                if external:
                    row["release"] = dict(repository="heatwaveqc/Example", tag="v"+version,
                                          source_commit="b"*40, filename=name, sha256=digest, size=len(data))
                rows.append(row)
                files[directory + "/gradle.properties"] = f"mod_id={mod}\nmod_version={version}\n"
                hashes[name] = digest
                archive.writestr("minecraft/mods/"+name, data)
        files["manifest/first-party-runtime.json"] = json.dumps({"schema": 1, "modules": rows})
        meta = {"custom_jar_sha256": hashes, "first_party_releases": {
            row["mod_id"]: row["release"] for row in rows if "release" in row}}
        return files, meta, zipfile.ZipFile(buffer)

    def test_selected_modules_not_name_allowlist(self):
        files, meta, archive = self.fixture([
            ("tyr_library", "0.2.0", True), ("tyr_prefab", "0.1.0-dev", True),
            ("tmm_economy", "0.1.0-dev", False), ("future_module", "1.0", True)])
        with archive, patch.object(pub, "frozen_text", side_effect=lambda snap, path: files[path]):
            self.assertEqual(pub.validate_runtime(meta, archive, self.snap), meta["custom_jar_sha256"])
            for bad in ("tyr_extra-1.0.jar", "tmm_fake-1.0.jar", "../bad.jar"):
                meta["custom_jar_sha256"][bad] = "a"*64
                with self.assertRaisesRegex(RuntimeError, "selection differs"):
                    pub.validate_runtime(meta, archive, self.snap)
                del meta["custom_jar_sha256"][bad]
            del meta["custom_jar_sha256"]["tyr_library-0.2.0.jar"]
            with self.assertRaisesRegex(RuntimeError, "selection differs"):
                pub.validate_runtime(meta, archive, self.snap)

    def test_pinned_release_hash_and_metadata(self):
        files, meta, archive = self.fixture([("tyr_library", "0.2.0", True)])
        with archive, patch.object(pub, "frozen_text", side_effect=lambda snap, path: files[path]):
            meta["custom_jar_sha256"]["tyr_library-0.2.0.jar"] = "c"*64
            with self.assertRaisesRegex(RuntimeError, "upstream release identity"):
                pub.validate_runtime(meta, archive, self.snap)
            meta["first_party_releases"] = {}
            with self.assertRaisesRegex(RuntimeError, "release pins differ"):
                pub.validate_runtime(meta, archive, self.snap)

    def test_transferred_pin_requires_exact_module_and_repository(self):
        files, meta, archive = self.fixture([("tyr_library", "0.3.0", True)])
        key = "manifest/first-party-runtime.json"
        manifest = json.loads(files[key])
        pin = manifest["modules"][0]["release"]
        pin["repository"] = "Tyr-Development/Tyr-Library"
        files[key] = json.dumps(manifest)
        with archive, patch.object(pub, "frozen_text", side_effect=lambda snap, path: files[path]):
            with self.assertRaisesRegex(RuntimeError, "release pins differ"):
                pub.validate_runtime(meta, archive, self.snap)
            meta["first_party_releases"]["tyr_library"] = pin
            self.assertEqual(pub.validate_runtime(meta, archive, self.snap), meta["custom_jar_sha256"])
            for bad in ("Tyr-Development/Tyr-Utilities", "Tyr-Development/Other",
                        "Other/Tyr-Library", "Tyr-Development/Tyr-Library/extra", None):
                with self.subTest(repository=bad):
                    pin["repository"] = bad
                    files[key] = json.dumps(manifest)
                    with self.assertRaisesRegex(RuntimeError, "Invalid frozen release pin"):
                        pub.validate_runtime(meta, archive, self.snap)

    def test_legacy_local_manifest(self):
        files, meta, archive = self.fixture([("tyr_progression", "0.1.0", False)])
        del meta["first_party_releases"]
        with archive, patch.object(pub, "frozen_text", side_effect=lambda snap, path: files[path]):
            self.assertEqual(pub.validate_runtime(meta, archive, self.snap), meta["custom_jar_sha256"])

    def test_bad_frozen_metadata(self):
        files, meta, archive = self.fixture([("tyr_library", "0.2.0", True)])
        with archive, patch.object(pub, "frozen_text", side_effect=lambda snap, path: files[path]):
            files["compat/tyr-library/gradle.properties"] = "mod_id=other\nmod_version=0.2.0\n"
            with self.assertRaisesRegex(RuntimeError, "metadata mismatch"):
                pub.validate_runtime(meta, archive, self.snap)


class RepositoryIdentityTest(unittest.TestCase):
    def env(self, repo=identity.PERSONAL_REPO):
        owner, owner_id, _ = identity.OWNERS[repo]
        return {"GITHUB_REPOSITORY": repo, "GITHUB_REPOSITORY_ID": str(identity.REPOSITORY_ID),
                "GITHUB_REPOSITORY_OWNER": owner, "GITHUB_REPOSITORY_OWNER_ID": str(owner_id)}

    def test_personal_and_org_context_are_exact(self):
        for repo in (identity.PERSONAL_REPO, identity.ORG_REPO):
            with patch.dict(os.environ, self.env(repo), clear=False):
                self.assertEqual(pub.current_repo(), repo)
        for bad in (dict(GITHUB_REPOSITORY_ID="7"), dict(GITHUB_REPOSITORY_OWNER_ID="7"),
                    dict(GITHUB_REPOSITORY="attacker/Too-Much-Magic-Modpack")):
            with patch.dict(os.environ, self.env(), clear=False):
                os.environ.update(bad)
                with self.assertRaises(RuntimeError):
                    pub.current_repo()

    def test_historical_snapshot_keeps_personal_origin_but_new_snapshot_uses_context(self):
        snap = "db6fddb76207e89029bcde861042e2853af6cb4f"
        with patch.dict(os.environ, self.env(identity.ORG_REPO), clear=False):
            self.assertEqual(pub.expected_pack_url(snap, 48126858751, 1),
                "https://raw.githubusercontent.com/heatwaveqc/Too-Much-Magic-Modpack/"+snap+"/pack.toml")
            self.assertEqual(pub.expected_pack_url(snap, 48126858751, 2),
                "https://raw.githubusercontent.com/Tyr-Development/Too-Much-Magic-Modpack/"+snap+"/pack.toml")
            self.assertEqual(pub.expected_pack_url("a"*40, 50000000000, 1),
                "https://raw.githubusercontent.com/Tyr-Development/Too-Much-Magic-Modpack/"+"a"*40+"/pack.toml")

    def test_no_arbitrary_host_and_redirects_stay_safe(self):
        source = Path(pub.__file__).read_text()
        self.assertIn('"--location"', source)
        self.assertNotIn('"--location-trusted"', source)
        self.assertIn('RAW_GITHUB_CONTENTS = "https://raw.githubusercontent.com/"', source)
        self.assertNotIn("--repo", source[source.index("def main():"):])

class FixedDeliveryTest(unittest.TestCase):
    snap = "a"*40

    def setUp(self):
        self.env_patch = patch.dict(os.environ, RepositoryIdentityTest().env(), clear=False)
        self.env_patch.start()
        self.addCleanup(self.env_patch.stop)

    def artifact(self, data, name=None):
        return dict(id=1, name=name or pub.FIXED, state="uploaded",
                    label="QA run 123 attempt 1 snapshot "+self.snap,
                    digest="sha256:"+hashlib.sha256(data).hexdigest(), size=len(data))

    def zip_bytes(self):
        buffer = io.BytesIO()
        with zipfile.ZipFile(buffer, "w") as archive:
            archive.writestr("BUILD-MANIFEST.json", json.dumps({"integration_commit": self.snap}))
        return buffer.getvalue()

    def test_fixed_url_checks_actual_bytes_and_snapshot(self):
        data = self.zip_bytes()
        asset = self.artifact(data)
        with patch.object(pub, "release_or_none", return_value={"assets": [asset]}), \
             patch.object(pub.subprocess, "run") as curl:
            curl.side_effect = lambda args, **kw: Path(args[args.index("--output")+1]).write_bytes(data)
            pub.verify_fixed("123", 1, self.snap, asset["digest"][7:], len(data))
            self.assertEqual(curl.call_args.args[0][-1],
                             "https://github.com/"+pub.current_repo()+"/releases/download/unstable/"+pub.FIXED)
            curl.side_effect = lambda args, **kw: Path(args[args.index("--output")+1]).write_bytes(b"stale")
            with self.assertRaisesRegex(RuntimeError, "Public fixed URL bytes differ"):
                pub.verify_fixed("123", 1, self.snap, asset["digest"][7:], len(data))

    def test_old_source_replay_cannot_replace_newer_fixed_asset(self):
        old_data = self.zip_bytes()
        current = dict(id=851695424, name=pub.FIXED, state="uploaded",
                       label="QA run 48130000000 attempt 1 snapshot "+"b"*40,
                       digest="sha256:"+"c"*64, size=999)
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp)/pub.FIXED
            path.write_bytes(old_data)
            with patch.object(pub, "release_or_none", return_value={"assets": [current]}), \
                 patch.object(pub, "gh") as gh, patch.object(pub, "patch_asset") as rename, \
                 patch.object(pub, "verify_fixed") as verify:
                pub.publish("48126858751", 1, self.snap, {}, path,
                            hashlib.sha256(old_data).hexdigest(), {})
                gh.assert_not_called()
                rename.assert_not_called()
                verify.assert_not_called()

    def test_exact_existing_asset_is_reverified(self):
        data = self.zip_bytes()
        asset = self.artifact(data)
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp)/pub.FIXED
            path.write_bytes(data)
            with patch.object(pub, "release_or_none", return_value={"assets": [asset]}), \
                 patch.object(pub, "verify_fixed") as verify, patch.object(pub, "gh") as gh:
                pub.publish("123", 1, self.snap, {}, path, asset["digest"][7:], {})
                verify.assert_called_once_with("123", 1, self.snap, asset["digest"][7:], len(data))
                gh.assert_not_called()

    def test_verified_interrupted_stage_reused(self):
        data = self.zip_bytes()
        stage = self.artifact(data, "Too-Much-Magic-Unstable-123-1.zip")
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp)/pub.FIXED
            path.write_bytes(data)
            with patch.object(pub, "release_or_none", return_value={"assets": [stage]}), \
                 patch.object(pub, "verify_fixed") as verify, patch.object(pub, "gh") as gh, \
                 patch.object(pub, "patch_asset", return_value=stage) as rename:
                pub.publish("123", 1, self.snap, {}, path, stage["digest"][7:], {})
                rename.assert_called_once_with(stage, pub.FIXED, stage["label"])
                verify.assert_called_once()
                self.assertFalse(any(call.args[:2] == ("release", "upload") for call in gh.call_args_list))

    def test_mismatched_interrupted_stage_refused_without_write(self):
        data = self.zip_bytes()
        stage = self.artifact(b"other", "Too-Much-Magic-Unstable-123-1.zip")
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp)/pub.FIXED
            path.write_bytes(data)
            with patch.object(pub, "release_or_none", return_value={"assets": [stage]}), \
                 patch.object(pub, "gh") as gh, patch.object(pub, "patch_asset") as rename:
                with self.assertRaisesRegex(RuntimeError, "Staged asset failed integrity"):
                    pub.publish("123", 1, self.snap, {}, path, hashlib.sha256(data).hexdigest(), {})
                rename.assert_not_called()
                gh.assert_not_called()

if __name__ == "__main__":
    unittest.main()

