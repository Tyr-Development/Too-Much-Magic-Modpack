#!/usr/bin/env python3
"""Offline unit tests for owner-only frozen control packaging; no game or network."""
from __future__ import annotations
import datetime as dt
import importlib.util
import sys
import tempfile
import json
import os
import unittest
from unittest.mock import patch
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
import tmm_repository_identity as identity

SPEC = importlib.util.spec_from_file_location("package_frozen_control", Path(__file__).resolve().parents[1] / "scripts/package_frozen_control.py")
pkg = importlib.util.module_from_spec(SPEC)
sys.modules[SPEC.name] = pkg
SPEC.loader.exec_module(pkg)

NONCE = "0123456789abcdef0123456789abcdef"
COMMAND = "/tmm-frozen-prism 44980284571 " + pkg.SNAPSHOT + " " + NONCE
USER = {"id": identity.HUMAN_ID, "login": "heatwaveqc", "type": "User"}
NOW = dt.datetime(2026, 11, 22, 6, 0, tzinfo=dt.timezone.utc)


def repository(repo):
    login, owner_id, kind = identity.owner_tuple(repo)
    return {"id": identity.REPOSITORY_ID, "full_name": repo,
            "owner": {"id": owner_id, "login": login, "type": kind}}


def sample_event(repo=identity.PERSONAL_REPO, now=NOW):
    created = (now - dt.timedelta(minutes=1)).isoformat().replace("+00:00", "Z")
    association = "OWNER" if repo == identity.PERSONAL_REPO else "MEMBER"
    event = {
        "action": "created",
        "repository": repository(repo),
        "issue": {"number": 291, "state": "open"},
        "sender": dict(USER),
        "comment": {"id": 1234, "body": COMMAND, "author_association": association, "user": dict(USER), "created_at": created},
    }
    live = {"id": 1234, "body": COMMAND, "author_association": association,
            "user": dict(USER), "created_at": created, "updated_at": created,
            "issue_url": identity.api_root(repo) + "/issues/291"}
    return event, live


def sample_smoke():
    run = {"repository": repository(identity.PERSONAL_REPO), "id": pkg.SMOKE_RUN, "status": "completed", "conclusion": "success",
           "event": "workflow_dispatch", "head_branch": "main", "run_attempt": 1,
           "path": ".github/workflows/full-integration-launcher.yml@main"}
    needed = (
        "Integration Assembly — explicitly authorized, never on automatic push",
        "Compile and unit test all explicitly selected first-party modules",
        "Full dedicated-server smoke with selected first-party runtime modules",
        "Fail if standalone module is absent or retired modules leak",
        "Freeze immutable, server-tested integration snapshot without moving rolling branch",
    )
    jobs = [{"name": "run-current-workstreams / integration-preflight-and-test",
             "conclusion": "success", "steps": [{"name": x, "conclusion": "success"} for x in needed] +
             [{"name": "Produce commit-locked all-workstreams Prism client ZIP", "conclusion": "skipped"}]}]
    ref = {"ref": "refs/tags/" + pkg.TAG, "object": {"type": "tag", "sha": "a"*40}}
    tag = {"object": {"type": "commit", "sha": pkg.SNAPSHOT}}
    return run, jobs, ref, tag


class FrozenPackageGuardTests(unittest.TestCase):
    def test_only_exact_snapshot_and_lowercase_nonce(self):
        self.assertEqual(pkg.parse(COMMAND).nonce, NONCE)
        for bad in (COMMAND.upper(), COMMAND.replace(pkg.SNAPSHOT, "b"*40),
                    COMMAND + "\nignored", "/tmm prism " + pkg.SNAPSHOT + " " + NONCE):
            with self.subTest(bad=bad[:60]):
                with self.assertRaises(pkg.Refused):
                    pkg.parse(bad)

    def test_owner_and_fresh_comment(self):
        event, live = sample_event()
        self.assertEqual(pkg.verify_event(event, NOW, live).nonce, NONCE)
        for change in ("bot", "edited", "expired", "wrongissue", "wrongbody"):
            e, c = sample_event()
            if change == "bot":
                e["sender"] = {"login": "github-actions[bot]", "id": 1, "type": "Bot"}
            elif change == "edited":
                c["updated_at"] = NOW.isoformat().replace("+00:00", "Z")
            elif change == "expired":
                date = (NOW - dt.timedelta(minutes=31)).isoformat().replace("+00:00", "Z")
                c["created_at"] = c["updated_at"] = e["comment"]["created_at"] = date
            elif change == "wrongissue":
                e["issue"]["number"] = 476
            else:
                c["body"] = "/tmm-frozen-prism changed"
            with self.subTest(change=change), self.assertRaises(pkg.Refused):
                pkg.verify_event(e, NOW, c)

    def test_exact_org_human_and_live_comment(self):
        e, c = sample_event(identity.ORG_REPO)
        c["author_association"] = "COLLABORATOR"
        self.assertEqual(pkg.verify_event(e, NOW, c).nonce, NONCE)
        for mutate in (
            lambda e, c: e["repository"].update(id=1),
            lambda e, c: e["repository"]["owner"].update(id=identity.HUMAN_ID),
            lambda e, c: e["repository"]["owner"].update(type="User"),
            lambda e, c: e["repository"].update(full_name="Tyr-Development/Other"),
            lambda e, c: e["comment"].update(author_association="COLLABORATOR"),
            lambda e, c: e["comment"]["user"].update(id=1),
            lambda e, c: e["sender"].update(id=1),
            lambda e, c: c["user"].update(id=1),
            lambda e, c: c.update(issue_url=identity.api_root(identity.PERSONAL_REPO)+"/issues/291"),
            lambda e, c: e["comment"].update(created_at=NOW.isoformat()),
        ):
            e, c = sample_event(identity.ORG_REPO)
            c["author_association"] = "COLLABORATOR"
            mutate(e, c)
            with self.assertRaises(pkg.Refused):
                pkg.verify_event(e, NOW, c)
        e, c = sample_event()
        c["author_association"] = "COLLABORATOR"
        with self.assertRaises(pkg.Refused):
            pkg.verify_event(e, NOW, c)

    def test_historical_smoke_identity_separate_from_current_destination(self):
        run, jobs, ref, tag = sample_smoke()
        pkg.verify_prior_smoke(run, jobs, ref, tag)
        run["repository"] = repository(identity.ORG_REPO)
        pkg.verify_prior_smoke(run, jobs, ref, tag)
        run["repository"]["id"] = 1
        with self.assertRaises(pkg.Refused):
            pkg.verify_prior_smoke(run, jobs, ref, tag)

    def test_current_destination_and_atomic_receipt(self):
        for repo in (identity.PERSONAL_REPO, identity.ORG_REPO):
            with self.subTest(repo=repo), tempfile.TemporaryDirectory() as directory:
                root = Path(directory)
                e, live = sample_event(repo, dt.datetime.now(dt.timezone.utc))
                (root/"event.json").write_text(json.dumps(e))
                login, owner_id, _ = identity.owner_tuple(repo)
                env = {"GITHUB_REPOSITORY":repo,"GITHUB_REPOSITORY_ID":str(identity.REPOSITORY_ID),
                       "GITHUB_REPOSITORY_OWNER":login,"GITHUB_REPOSITORY_OWNER_ID":str(owner_id),
                       "GITHUB_EVENT_NAME":"issue_comment","GITHUB_REF":"refs/heads/main",
                       "GITHUB_RUN_ATTEMPT":"1","GITHUB_EVENT_PATH":str(root/"event.json"),
                       "GITHUB_OUTPUT":str(root/"output"),"GH_TOKEN":"fixture"}
                run, jobs, ref, tag = sample_smoke()
                run["referenced_workflows"] = [{"sha":pkg.SMOKE_SOURCE}]
                responses = [live, run, {"jobs":jobs,"total_count":len(jobs)}, ref, tag]
                with patch.dict(os.environ, env, clear=True), patch.object(pkg,"api",side_effect=responses+[{}]) as api:
                    pkg.authorize()
                    self.assertTrue(all(call.args[:2]==("fixture",repo) for call in api.call_args_list))
                    self.assertEqual(api.call_args_list[-1].kwargs, {"method":"POST","data":{"ref":"refs/tags/qa-frozen-prism/"+NONCE,"sha":pkg.SNAPSHOT}})
                self.assertIn("snapshot="+pkg.SNAPSHOT,(root/"output").read_text())
                (root/"output").unlink()
                with patch.dict(os.environ,env,clear=True), patch.object(pkg,"api",side_effect=responses+[pkg.Refused("duplicate receipt")]) as api:
                    with self.assertRaises(pkg.Refused):
                        pkg.authorize()
                    self.assertEqual(api.call_count,6)
                self.assertFalse((root/"output").exists())
                for override in ({"GITHUB_RUN_ATTEMPT":"2"},{"GITHUB_REPOSITORY_ID":"1"},{"GITHUB_REPOSITORY_OWNER_ID":"1"}):
                    with patch.dict(os.environ,{**env,**override},clear=True), patch.object(pkg,"api") as api:
                        with self.assertRaises(ValueError):
                            pkg.authorize()
                        api.assert_not_called()

    def test_prior_successful_smoke_required(self):
        run, jobs, ref, tag = sample_smoke()
        pkg.verify_prior_smoke(run, jobs, ref, tag)
        run["conclusion"] = "failure"
        with self.assertRaises(pkg.Refused):
            pkg.verify_prior_smoke(run, jobs, ref, tag)

    def test_missing_real_server_stage_blocks(self):
        run, jobs, ref, tag = sample_smoke()
        for step in jobs[0]["steps"]:
            if step["name"].startswith("Full dedicated-server smoke"):
                step["conclusion"] = "skipped"
        with self.assertRaises(pkg.Refused):
            pkg.verify_prior_smoke(run, jobs, ref, tag)

    def test_wrong_tag_blocks_even_if_smoke_passed(self):
        run, jobs, ref, tag = sample_smoke()
        tag["object"]["sha"] = pkg.SMOKE_SOURCE
        with self.assertRaises(pkg.Refused):
            pkg.verify_prior_smoke(run, jobs, ref, tag)

    def test_no_game_execution_or_workflow_dispatch_in_guard(self):
        source = Path(pkg.__file__).read_text()
        self.assertNotIn("subprocess.run(", source)
        self.assertNotIn("runServer", source)
        self.assertNotIn("actions/workflows/", source)
        self.assertNotIn("assemble_integration.py", source)


if __name__ == "__main__":
    unittest.main()
