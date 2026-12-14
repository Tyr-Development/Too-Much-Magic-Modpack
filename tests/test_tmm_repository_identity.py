"""Offline two-namespace identity, live comment and destination regressions."""
import datetime as dt
import json
import os
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
import tmm_repository_identity as identity
import qa_dispatch_bridge as qa
import qa_update_smoke_guard as update
import worldgen_audit_dispatch as worldgen
from worldgen_dispatch_diagnostics import DiagnosticAPI, DISPATCH
import test_qa_dispatch_bridge as qa_fixtures
import test_qa_update_smoke_guard as update_fixtures
import test_worldgen_audit_dispatch as worldgen_fixtures


def repository(repo):
    login, owner_id, kind = identity.owner_tuple(repo)
    return dict(id=identity.REPOSITORY_ID, full_name=repo,
                owner=dict(login=login, id=owner_id, type=kind))


def environment(repo):
    login, owner_id, _ = identity.owner_tuple(repo)
    return dict(GITHUB_REPOSITORY=repo,
                GITHUB_REPOSITORY_ID=str(identity.REPOSITORY_ID),
                GITHUB_REPOSITORY_OWNER=login,
                GITHUB_REPOSITORY_OWNER_ID=str(owner_id),
                GITHUB_EVENT_NAME="issue_comment", GITHUB_REF="refs/heads/main",
                GITHUB_RUN_ATTEMPT="1", GH_TOKEN="fake-token")


def in_repository(event, repo):
    event["repository"] = repository(repo)
    event["comment"]["author_association"] = (
        "OWNER" if repo == identity.PERSONAL_REPO else "MEMBER")
    event["comment"]["issue_url"] = (
        f"{identity.api_root(repo)}/issues/{event['issue']['number']}")
    return event


class IdentityTests(unittest.TestCase):
    def test_exact_repository_and_context(self):
        for repo in identity.OWNERS:
            with self.subTest(repo=repo):
                payload = repository(repo)
                env = environment(repo)
                self.assertEqual(identity.command_repository({"repository": payload}, env), repo)
                for bad in (
                    dict(payload, id=1457296890),
                    dict(payload, id="1457296889"),
                    dict(payload, full_name=repo + "-fork"),
                    dict(payload, owner=repository(
                        identity.ORG_REPO if repo == identity.PERSONAL_REPO
                        else identity.PERSONAL_REPO)["owner"]),
                    dict(payload, owner=dict(payload["owner"], type="Bot")),
                    dict(payload, owner=dict(payload["owner"], login="spoof")),
                ):
                    self.assertFalse(identity.repository_matches(bad))
                    with self.assertRaises(ValueError):
                        identity.command_repository({"repository": bad}, env)
                for key, value in (
                    ("GITHUB_REPOSITORY_ID", "1"),
                    ("GITHUB_REPOSITORY_OWNER_ID", "1"),
                    ("GITHUB_REPOSITORY_OWNER", "spoof"),
                    ("GITHUB_REPOSITORY", repo + "-fork"),
                    ("GITHUB_EVENT_NAME", "pull_request"),
                    ("GITHUB_REF", "refs/heads/dev/art"),
                ):
                    with self.assertRaises(ValueError):
                        identity.command_repository({"repository": payload}, dict(env, **{key: value}))

    def test_exact_human_event_and_rest_associations(self):
        for repo in identity.OWNERS:
            event = in_repository(qa_fixtures.event("check"), repo)
            for association in ("OWNER", "MEMBER", "COLLABORATOR", "CONTRIBUTOR", "NONE"):
                comment = dict(event["comment"], author_association=association)
                self.assertEqual(identity.authorized_comment(repo, comment),
                    association == "OWNER" or (repo == identity.ORG_REPO and association == "MEMBER"))
                self.assertEqual(identity.corroborated_comment(repo, comment),
                    association == "OWNER" or (repo == identity.ORG_REPO and association in ("MEMBER", "COLLABORATOR")))
                for user in (dict(comment["user"], id=1), dict(comment["user"], login="spoof"),
                             dict(comment["user"], type="Bot"), repository(repo)["owner"] if repo == identity.ORG_REPO else {}):
                    self.assertFalse(identity.authorized_comment(repo, dict(comment, user=user)))
                    self.assertFalse(identity.corroborated_comment(repo, dict(comment, user=user)))

    def test_all_bridges_reject_spoofed_repository_sender_and_event_association(self):
        for repo in identity.OWNERS:
            for make, validate, refused in (
                (qa_fixtures.event, qa.validate_event, qa.Refused),
                (worldgen_fixtures.event, worldgen.validate, qa.Refused),
                (update_fixtures.event, lambda e: update.validate(e, "fake-token", update_fixtures.NOW), update.Refused),
            ):
                for corrupt in (
                    lambda e: e["repository"].update(id=1),
                    lambda e: e["repository"]["owner"].update(id=1),
                    lambda e: e["repository"]["owner"].update(type="Bot"),
                    lambda e: e["sender"].update(id=1),
                    lambda e: e["sender"].update(login="spoof"),
                    lambda e: e["sender"].update(type="Bot"),
                    lambda e: e["comment"]["user"].update(id=identity.ORG_ID),
                    lambda e: e["comment"].update(author_association="COLLABORATOR"),
                    lambda e: e.update(action="edited"),
                ):
                    event = in_repository(make(), repo)
                    corrupt(event)
                    with patch.object(update, "get", side_effect=AssertionError("Untrusted event reached API")):
                        with self.assertRaises(refused):
                            validate(event)

    def test_two_namespaces_qa_live_readback_and_nonce(self):
        for repo in identity.OWNERS:
            event = in_repository(qa_fixtures.event("smoke"), repo)
            fake = qa_fixtures.Fake(event)
            def api(path, method="GET", body=None):
                result = fake(path, method, body)
                if path == "issues/comments/100" and repo == identity.ORG_REPO:
                    result = dict(result, author_association="COLLABORATOR")
                return result
            self.assertTrue(qa.execute(api, event, qa_fixtures.NOW)["dispatched"])
            self.assertEqual(fake.writes[0][1]["ref"], "refs/tags/qa-request/" + qa_fixtures.NONCE)
            with self.assertRaises(qa.Refused):
                qa.execute(api, event, qa_fixtures.NOW)
            self.assertEqual(sum(path.endswith("/dispatches") for path, _ in fake.writes), 1)
            for wrong in (dict(author_association="CONTRIBUTOR"),
                          dict(issue_url=f"{identity.api_root(identity.ORG_REPO if repo == identity.PERSONAL_REPO else identity.PERSONAL_REPO)}/issues/291")):
                clean = qa_fixtures.Fake(event)
                def bad_api(path, method="GET", body=None):
                    result = clean(path, method, body)
                    return dict(result, **wrong) if path == "issues/comments/100" else result
                with self.assertRaises(qa.Refused):
                    qa.execute(bad_api, event, qa_fixtures.NOW)
                self.assertEqual(clean.writes, [])

    def test_update_exact_candidate_and_current_namespace_query(self):
        for repo in identity.OWNERS:
            event = in_repository(update_fixtures.event(), repo)
            fake = update_fixtures.Fake(event)
            def api(actual_repo, path, token, method="GET", data=None):
                self.assertEqual(actual_repo, repo)
                result = fake(actual_repo, path, token, method, data)
                if path.startswith("pulls?"):
                    self.assertIn("head=" + repo.split("/", 1)[0] + "%3A", path)
                if path == "issues/comments/123" and repo == identity.ORG_REPO:
                    result = dict(result, author_association="COLLABORATOR")
                return result
            with patch.object(update, "get", side_effect=api):
                self.assertEqual(update.validate(event, "fake-token", update_fixtures.NOW),
                                 ("smoke", update_fixtures.BRANCH, update_fixtures.SHA, update_fixtures.NONCE))
            self.assertEqual(fake.writes, [])
            def fork_api(actual_repo, path, token, method="GET", data=None):
                result = api(actual_repo, path, token, method, data)
                if path.startswith("pulls?"):
                    result[0]["head"]["repo"] = dict(result[0]["head"]["repo"], id=1)
                return result
            with patch.object(update, "get", side_effect=fork_api), self.assertRaises(update.Refused):
                update.validate(event, "fake-token", update_fixtures.NOW)
            self.assertEqual(fake.writes, [])

    def test_worldgen_live_console_and_exact_nonce(self):
        for repo in identity.OWNERS:
            event = in_repository(worldgen_fixtures.event(), repo)
            event["comment"].update(created_at="2026-11-17T03:59:00Z", updated_at="2026-11-17T03:59:00Z")
            writes = []
            def api(path, method="GET", body=None):
                if method == "POST":
                    writes.append((path, body))
                    return {}
                if path == "issues/comments/123":
                    comment = dict(event["comment"])
                    if repo == identity.ORG_REPO:
                        comment["author_association"] = "COLLABORATOR"
                    return comment
                if path == "issues/746":
                    return event["issue"]
                raise AssertionError(path)
            with patch.object(worldgen, "main_head", return_value=worldgen_fixtures.SHA), \
                 patch.object(worldgen, "check_ci"), patch.object(worldgen, "check_active"):
                self.assertEqual(worldgen.execute(api, event, qa_fixtures.NOW, worldgen_fixtures.SHA),
                                 worldgen_fixtures.NONCE)
            self.assertEqual(writes[0][1]["ref"], "refs/tags/worldgen-request/" + worldgen_fixtures.NONCE)
            self.assertEqual(writes[1][0], DISPATCH)
            self.assertEqual(qa.ISSUE, 291)

    def test_real_api_destinations_without_network(self):
        for repo in identity.OWNERS:
            with patch("urllib.request.urlopen") as request:
                request.return_value.__enter__.return_value.read.return_value = b"{}"
                qa.API("fake-token", repo)("issues/291")
                self.assertEqual(request.call_args.args[0].full_url, f"{identity.api_root(repo)}/issues/291")
                DiagnosticAPI("fake-token", repo)(DISPATCH, "POST", {"ref": "main"})
                self.assertEqual(request.call_args.args[0].full_url, f"{identity.api_root(repo)}/{DISPATCH}")
                update.get(repo, "issues/291", "fake-token")
                self.assertEqual(request.call_args.args[0].full_url, f"{identity.api_root(repo)}/issues/291")
        with patch("urllib.request.urlopen") as request:
            with self.assertRaises(ValueError):
                qa.API("fake-token", "other/Too-Much-Magic-Modpack")
            request.assert_not_called()

    def test_update_first_attempt_and_create_only_receipt(self):
        for repo in identity.OWNERS:
            event = in_repository(update_fixtures.event(), repo)
            with tempfile.TemporaryDirectory() as tmp:
                path = Path(tmp) / "event.json"
                path.write_text(json.dumps(event), encoding="utf-8")
                output = Path(tmp) / "outputs"
                env = dict(environment(repo), GITHUB_EVENT_PATH=str(path), GITHUB_OUTPUT=str(output))
                with patch.dict(os.environ, dict(env, GITHUB_RUN_ATTEMPT="2"), clear=True), \
                     patch.object(update, "get") as get, self.assertRaises(update.Refused):
                    update.main()
                get.assert_not_called()
                claims = []
                def api(actual_repo, path, token, method="GET", data=None):
                    self.assertEqual(actual_repo, repo)
                    if method == "POST":
                        self.assertEqual(path, "git/refs")
                        if claims:
                            raise update.Refused("duplicate nonce")
                        claims.append(data)
                        return {}
                    self.assertEqual(path, "git/ref/heads/" + update_fixtures.BRANCH)
                    return {"object": {"sha": update_fixtures.SHA}}
                req = ("smoke", update_fixtures.BRANCH, update_fixtures.SHA, update_fixtures.NONCE)
                with patch.dict(os.environ, env, clear=True), patch.object(update, "validate", return_value=req), \
                     patch.object(update, "get", side_effect=api):
                    self.assertEqual(update.main(), 0)
                    original = output.read_text()
                    with self.assertRaises(update.Refused):
                        update.main()
                    self.assertEqual(output.read_text(), original)
                self.assertEqual(claims, [{"ref": "refs/tags/qa-update-request/" + update_fixtures.NONCE,
                                          "sha": update_fixtures.SHA}])

    def test_workflow_identity_predicates_preserve_command_and_attempt_gates(self):
        root = Path(__file__).resolve().parents[1] / ".github/workflows"
        for file, issue, command in (
            ("qa-dispatch-bridge.yml", 291, "/tmm "),
            ("qa-update-smoke.yml", 291, "/tmm-update smoke "),
            ("worldgen-audit-dispatch.yml", 746, "/tmm worldgen "),
        ):
            workflow = (root / file).read_text()
            guard = next(line for line in workflow.splitlines() if "github.event.issue.number ==" in line)
            for literal in (
                "github.repository_id == '1457296889'", "github.event.repository.id == 1457296889",
                "github.event.repository.full_name == github.repository",
                "github.repository_owner_id == '22598785'", "github.repository_owner_id == '365746652'",
                "github.event.repository.owner.type == 'User'", "github.event.repository.owner.type == 'Organization'",
                "github.event.comment.user.id == 22598785", "github.event.comment.user.type == 'User'",
                "github.event.sender.id == 22598785", "github.event.sender.type == 'User'",
                "github.event.comment.author_association == 'OWNER'", "github.event.comment.author_association == 'MEMBER'",
                f"github.event.issue.number == {issue}", "!github.event.issue.pull_request",
                f"startsWith(github.event.comment.body, '{command}')", "github.run_attempt == 1",
            ):
                self.assertIn(literal, guard)
            self.assertNotIn("COLLABORATOR", guard)


if __name__ == "__main__":
    unittest.main()
