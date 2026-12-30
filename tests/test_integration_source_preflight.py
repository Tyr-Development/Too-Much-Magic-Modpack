#!/usr/bin/env python3
"""Regression tests for read-only integration source-policy preflight."""
import json
import sys
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
import validate_integration_sources as check  # noqa: E402

PIN = "a" * 40
HEAD = "b" * 40


class AssemblyIndexTests(unittest.TestCase):
    def test_current_pack_index_supported_by_assembler(self):
        import assemble_integration as assembly
        root = Path(__file__).resolve().parents[1]
        self.assertIn("TrashSlotSaveState.default.json",
                      assembly.approved_indexed_root_files(root))

    def test_refresh_preserves_only_explicitly_indexed_root_default(self):
        import assemble_integration as assembly
        import hashlib
        import tomllib
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            name = "TrashSlotSaveState.default.json"
            (root / name).write_text('{"cachedSettings":{}}')
            (root / "options.txt").write_text("personal settings")
            (root / "TrashSlotSaveState.json").write_text("personal state")
            (root / "config").mkdir()
            (root / "config/example.toml").write_text("enabled = true")
            index = root / "index.toml"
            index.write_text('hash-format = "sha256"\n[[files]]\nfile = "' + name + '"\n')
            pack = root / "pack.toml"
            pack.write_text('version = "old"\n[index]\nhash = "' + '0' * 64 + '"\n')
            with patch.object(assembly, "ROOT", root):
                assembly.refresh_packwiz_index()
            entries = {row["file"]: row for row in tomllib.loads(index.read_text())["files"]}
            self.assertEqual(set(entries), {name, "config/example.toml"})
            self.assertEqual(entries[name]["hash"], hashlib.sha256((root / name).read_bytes()).hexdigest())
            self.assertNotIn("metafile", entries[name])
            self.assertEqual(tomllib.loads(pack.read_text())["index"]["hash"],
                             hashlib.sha256(index.read_bytes()).hexdigest())
            index.write_text(index.read_text() + '\n[[files]]\nfile = "options.txt"\n')
            with self.assertRaisesRegex(RuntimeError, "unexpected path: options.txt"):
                assembly.approved_indexed_root_files(root)

    def test_missing_or_metafile_root_default_rejected(self):
        import assemble_integration as assembly
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            name = "TrashSlotSaveState.default.json"
            index = root / "index.toml"
            index.write_text('hash-format = "sha256"\n[[files]]\nfile = "' + name + '"\n')
            with self.assertRaisesRegex(RuntimeError, "Invalid approved root"):
                assembly.approved_indexed_root_files(root)
            (root / name).write_text("{}")
            index.write_text(index.read_text() + 'metafile = true\n')
            with self.assertRaisesRegex(RuntimeError, "Invalid approved root"):
                assembly.approved_indexed_root_files(root)


class IntegrationPreflightTests(unittest.TestCase):
    def test_merged_source_uses_current_baseline_not_deleted_branch(self):
        stream = {"name": "monk", "branch": "test/full-integration",
                  "merged_from": "feature/deleted-after-merge",
                  "merged_commit": "f" * 40, "integrated_into_baseline": True}
        self.assertEqual(check.source_for(stream, HEAD), HEAD)

    def test_unfrozen_external_branch_is_rejected(self):
        with self.assertRaisesRegex(check.PreflightFailure, "immutable"):
            check.source_for({"name": "bad", "branch": "feature/moving"}, HEAD)

    def test_missing_pinned_object_is_rejected(self):
        stream = {"name": "missing", "branch": "feature/deleted",
                  "source_commit": PIN}
        with patch.object(check, "git", return_value=None):
            with self.assertRaisesRegex(check.PreflightFailure, "unavailable"):
                check.source_for(stream, HEAD)

    def test_override_requires_reason(self):
        stream = {"name": "s", "approved_overrides": {"compat/demo/old.java": "yes"}}
        with self.assertRaisesRegex(check.PreflightFailure, "meaningful"):
            check.approved_override(stream, "compat/demo/old.java")
        stream["approved_overrides"]["compat/demo/old.java"] = "Approved after source-level diff review"
        stream["expected_baseline_blobs"] = {"compat/demo/old.java": PIN}
        with patch.object(check, "git", return_value=PIN):
            self.assertTrue(check.approved_override(stream, "compat/demo/old.java"))
        with patch.object(check, "git", return_value=HEAD):
            with self.assertRaisesRegex(check.PreflightFailure, "baseline has changed"):
                check.approved_override(stream, "compat/demo/old.java")

    def test_drafts_reported_and_existing_overwrite_blocks_strict_assembly(self):
        cfg = {"schema": 1, "channel": "integration", "baseline": "test/full-integration",
               "streams": [{"name": "demo", "branch": "feature/demo",
                            "source_commit": PIN, "paths": ["compat/demo/"]}],
               "covered_by_baseline": {}, "superseded_or_non_runtime": {},
               "deferred_pending_runtime": {}}
        calls = []

        def fake_git(*args, allow_missing=False):
            calls.append(args)
            if args[:2] == ("rev-parse", "--verify") and args[2] == "HEAD":
                return HEAD
            if args == ("status", "--porcelain"):
                return ""
            if args[:2] == ("cat-file", "-e"):
                return ""
            if args[:3] == ("ls-tree", "-r", "--name-only"):
                return "compat/demo/example.java"
            if args[:2] == ("rev-parse", "--verify"):
                return "old-blob" if args[2].startswith("HEAD:") else "new-blob"
            if args[:2] == ("for-each-ref", "--format=%(refname:short)"):
                return "origin/feature/demo\norigin/feature/another-draft"
            raise AssertionError(f"Unexpected Git call {args}")

        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            (root / "manifest").mkdir()
            (root / "manifest/integration-sources.json").write_text(
                json.dumps(cfg), encoding="utf-8"
            )
            with patch.object(check, "ROOT", root), patch.object(check, "git", side_effect=fake_git):
                result = check.validate()
                self.assertEqual(result["unclassified_draft_branches"], ["feature/another-draft"])
                self.assertEqual(len(result["baseline_replacements_needing_review"]), 1)
                with self.assertRaisesRegex(check.PreflightFailure, "Unapproved baseline"):
                    check.validate(strict_overrides=True)
                with self.assertRaisesRegex(check.PreflightFailure, "Unreconciled active branches"):
                    check.validate(strict_readiness=True)
        for call in calls:
            self.assertNotIn(call[0], ("merge", "restore", "add", "commit", "reset"))
        self.assertNotIn(("git", "push"), calls)


class ReleaseSourceTransitionTests(unittest.TestCase):
    def test_legacy_retains_selectors_and_release_filters_only_owned_donors(self):
        import integration_release_sources as transition
        import copy
        from unittest.mock import patch
        rows = []
        for name,rule in transition.RULES.items():
            paths=[rule["legacy_selector"]]
            if name=="economy-native-module":
                paths.append("kubejs/assets/projecte_energy/lang/en_us.json")
            rows.append({"name":name,"branch":"test/full-integration","integrated_into_baseline":True,
                         "paths":paths,"mode":"historical","release_transition":copy.deepcopy(rule)})
        cfg={"streams":rows}
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp)
            (root/"manifest").mkdir()
            (root/"manifest/first-party-runtime.json").touch()
            with patch.object(transition,"release_pins",return_value={}):
                actual,retired=transition.effective_sources(cfg,root)
                self.assertEqual(actual,cfg)
                self.assertEqual(retired,())
            pins={mod:{"repository":repo,"tag":"v0.1","source_commit":PIN,"sha256":"c"*64}
                  for mod,repo in transition.REPOS.items()}
            with patch.object(transition,"release_pins",return_value=pins), patch.object(transition,"mode"), patch.object(transition,"verify_receipts"), patch.object(transition,"verify_receipt"):
                actual,retired=transition.effective_sources(cfg,root)
                self.assertEqual(len(retired),4)
                self.assertEqual(actual["streams"][0]["paths"],["compat/tyr-utilities/"])
                self.assertEqual(actual["streams"][1]["paths"],[])
                self.assertEqual(actual["streams"][2]["paths"],[])
                self.assertEqual(actual["streams"][3]["paths"],["kubejs/assets/projecte_energy/lang/en_us.json"])
                self.assertEqual(cfg["streams"][1]["paths"],["compat/progression/"])
                with self.assertRaisesRegex(ValueError,"retired donor"):
                    transition.verify_selected_path("compat/progression/src/Old.java",retired)
                altered=copy.deepcopy(cfg)
                altered["streams"].append({"name":"stale-donor","paths":["compat/economy/src/"]})
                with self.assertRaisesRegex(ValueError,"retired donor"):
                    transition.effective_sources(altered,root)
                altered=copy.deepcopy(cfg)
                del altered["streams"][1]["release_transition"]
                with self.assertRaisesRegex(ValueError,"Unreviewed"):
                    transition.effective_sources(altered,root)

class RetirementQuestTests(unittest.TestCase):
    def test_retirement_preserves_canonical_quest_contract(self):
        import retire_teamlapen as retirement

        repo = Path(__file__).resolve().parents[1]
        validator_bytes = (repo / "scripts/validate_quests.py").read_bytes()
        canonical = json.loads((repo / "manifest/quest_chapters.json").read_text(encoding="utf-8"))
        for restore_retired in (False, True):
            with self.subTest(restore_retired=restore_retired), tempfile.TemporaryDirectory() as temp:
                root = Path(temp)
                validator = root / "scripts/validate_quests.py"
                validator.parent.mkdir()
                validator.write_bytes(validator_bytes)
                chapters = root / "manifest/quest_chapters.json"
                chapters.parent.mkdir()
                staged = json.loads(json.dumps(canonical))
                manifest = {"mods": [{"id": "jawr"}], "excluded": []}
                if restore_retired:
                    # Use the saved exploration group identity across display-name changes.
                    group = next(g for g in staged["groups"] if g["id"] == "544D104000000000")
                    for filename, mod in (("vampirism.snbt", "vampirism"),
                                          ("werewolves.snbt", "werewolves")):
                        staged["chapters"].append({"filename": filename, "category": group["name"]})
                        group["count"] += 1
                        path = root / "config/ftbquests/quests/chapters" / filename
                        path.parent.mkdir(parents=True, exist_ok=True)
                        path.write_text("retired placeholder", encoding="utf-8")
                        manifest["mods"].append({"id": mod})
                chapters.write_text(json.dumps(staged), encoding="utf-8")
                for _ in range(2):
                    retirement.retire(root, manifest)
                    self.assertEqual(validator.read_bytes(), validator_bytes)
                    self.assertEqual(json.loads(chapters.read_text(encoding="utf-8")), canonical)
                    self.assertEqual([m["id"] for m in manifest["mods"]], ["jawr"])
                    self.assertEqual({m["id"] for m in manifest["excluded"]}, retirement.REMOVED)
                    self.assertFalse(any((root / p).exists() for p in retirement.FILES))


if __name__ == "__main__":
    unittest.main()
