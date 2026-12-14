#!/usr/bin/env python3
"""TMM frozen-donor helpers and separately authorized exact-ref retirement."""
import argparse
import base64
import collections
import datetime as dt
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import urllib.error
import urllib.parse
import urllib.request

import tmm_repository_identity as identity

OWNER_ID = str(identity.HUMAN_ID)
RETIRE_CONSOLE = 359
DIGEST = re.compile(r"[0-9a-f]{64}")
NONCE = re.compile(r"[0-9a-f]{32}")
PERMANENT = {"main", "test/full-integration", "dev/progression", "dev/art"}
SHA = re.compile(r"[0-9a-f]{40}")
BATCH = re.compile(r"maintenance/branch-retirement/[A-Za-z0-9][A-Za-z0-9_-]*\.json")
NAME = re.compile(r"(audit|build|design|dev|docs|feature|fix|integration|policy|research|stage|test|maintenance|change)/[A-Za-z0-9][A-Za-z0-9._/-]*")
NOW = dt.datetime.now(dt.timezone.utc)


def api(path, *, method="GET", data=None):
    req = urllib.request.Request(
        identity.api_root(identity.environment_repository(os.environ)) + path,
        method=method, data=json.dumps(data).encode("utf-8") if data is not None else None,
        headers={"Accept": "application/vnd.github+json",
                 "Authorization": "Bearer " + os.environ["GITHUB_TOKEN"],
                 "X-GitHub-Api-Version": "2022-11-28",
                 "User-Agent": "TMM-branch-lifecycle", "Content-Type": "application/json"})
    with urllib.request.urlopen(req, timeout=40) as response:
        return json.load(response)


def pages(path):
    rows = []
    for i in range(1, 101):
        part = api(path + ("&" if "?" in path else "?") + f"per_page=100&page={i}")
        if not isinstance(part, list):
            raise ValueError("expected array: " + path)
        rows.extend(part)
        if len(part) < 100:
            return rows
    raise ValueError("pagination limit reached: " + path)


def source_manifest():
    raw = api("/contents/manifest/integration-sources.json?ref=test%2Ffull-integration")
    if raw["encoding"] != "base64":
        raise ValueError("unsupported manifest encoding")
    doc = json.loads(base64.b64decode(raw["content"]))
    rows = doc["streams"]
    if not isinstance(rows, list):
        raise ValueError("invalid streams")
    for row in rows:
        if not isinstance(row.get("branch"), str) or not row["branch"]:
            raise ValueError("missing stream ref")
    return rows


def local_pr_refs(prs):
    # Even an external PR targeting our branch is a reason to keep that base.
    refs = set()
    for p in prs:
        for side in ("head", "base"):
            ref = p[side]
            repo = ref.get("repo")
            if repo is not None and (repo.get("full_name") in identity.OWNERS or repo.get("id") == identity.REPOSITORY_ID) and not identity.repository_matches(repo):
                raise ValueError("ambiguous TMM PR repository identity")
            if repo is None or identity.repository_matches(repo):
                refs.add(ref["ref"])
    return refs


def hours(stamp):
    return (NOW - dt.datetime.fromisoformat(stamp.replace("Z", "+00:00"))).total_seconds() / 3600


def report(lines):
    body = "\n".join(str(line) for line in lines) + "\n"
    print(body, end="")
    if os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as out:
            out.write(body)


def validate_manifest(path, raw):
    if not BATCH.fullmatch(path):
        raise ValueError("invalid batch path")
    data = json.loads(raw)
    if data.get("schema") != 1 or data.get("batch") != Path(path).stem:
        raise ValueError("schema or batch ID mismatch")
    entries = data["branches"]
    if not isinstance(entries, list) or not entries:
        raise ValueError("empty/nonlist batch")
    names = set()
    for row in entries:
        name, sha = row["name"], row["sha"]
        if (not NAME.fullmatch(name) or name in PERMANENT or name in names or
            ".." in name or "//" in name or name.endswith(("/", ".")) or
            any(part.startswith(".") or part.endswith(".lock") for part in name.split("/")) or
            not SHA.fullmatch(sha) or
            type(row.get("archive_history", False)) is not bool or
            not isinstance(row.get("reason"), str) or not row["reason"].strip() or
            not isinstance(row.get("evidence"), list) or not row["evidence"] or
            any(not isinstance(link, str) or not any(link.startswith("https://github.com/" + repo + "/") for repo in identity.OWNERS) for link in row["evidence"])):
            raise ValueError("invalid or duplicate candidate: " + str(name))
        names.add(name)
    return entries


def hold_reason(entry, branches, pr_refs, donor_refs):
    name = entry["name"]
    b = branches.get(name)
    if b is None:
        return "already absent"
    if b.get("protected") or name in PERMANENT:
        return "protected/permanent"
    if name in pr_refs:
        return "open PR head/base"
    if name in donor_refs:
        return "integration source dependency"
    if b["commit"]["sha"] != entry["sha"]:
        return "SHA changed"
    return None


def snapshot():
    return ({b["name"]: b for b in pages("/branches")},
            local_pr_refs(pages("/pulls?state=open")),
            {r["branch"] for r in source_manifest()})


def parse_console(body):
    # Exactly one standalone command, no shell parsing or multiline input.
    if not isinstance(body, str):
        raise ValueError("missing console command")
    args = body.split(" ")
    if (len(args) not in (4, 5) or args[0] != "/tmm" or
            args[1] not in ("retire-check", "retire") or
            len(args) != (5 if args[1] == "retire" else 4) or
            not BATCH.fullmatch(args[2]) or not DIGEST.fullmatch(args[3]) or
            (len(args) == 5 and not NONCE.fullmatch(args[4]))):
        raise ValueError("invalid retirement console command")
    return args[2], args[3], args[4] if len(args) == 5 else None


def console_request():
    expected = {"GITHUB_REF": "refs/heads/main",
                "GITHUB_EVENT_NAME": "issue_comment", "GITHUB_ACTOR_ID": OWNER_ID, "GITHUB_ACTOR": identity.HUMAN_LOGIN,
                "GITHUB_RUN_ATTEMPT": "1"}
    if any(os.environ.get(k) != v for k, v in expected.items()):
        raise ValueError("retirement console requires fresh owner issue comment on main")
    event = json.loads(Path(os.environ["GITHUB_EVENT_PATH"]).read_bytes())
    repo = identity.command_repository(event, os.environ)
    issue, comment = event["issue"], event["comment"]
    if (event.get("action") != "created" or
            event["repository"]["default_branch"] != "main" or
            issue["number"] != RETIRE_CONSOLE or issue.get("pull_request") or
            issue["state"] != "open" or not identity.human(event.get("sender")) or
            not identity.authorized_comment(repo, comment) or
            type(comment.get("id")) is not int or comment["id"] <= 0):
        raise ValueError("wrong issue, author or event")
    path, digest, nonce = parse_console(comment["body"])
    # Re-fetch by numeric ID; reject edited/deleted/old commands and closed consoles.
    live_issue = api(f"/issues/{RETIRE_CONSOLE}")
    live = api(f"/issues/comments/{comment['id']}")
    if (live_issue["state"] != "open" or live_issue.get("pull_request") or
            live_issue["number"] != RETIRE_CONSOLE or live["id"] != comment["id"] or
            not identity.corroborated_comment(repo, live) or
            live["issue_url"] != identity.api_root(repo) + f"/issues/{RETIRE_CONSOLE}" or
            live["body"] != comment["body"] or
            comment["created_at"] != comment["updated_at"] or
            live["created_at"] != live["updated_at"] or
            live["created_at"] != comment["created_at"]):
        raise ValueError("comment or console changed since event")
    age = (dt.datetime.now(dt.timezone.utc) -
           dt.datetime.fromisoformat(live["created_at"].replace("Z", "+00:00"))).total_seconds()
    if not 0 <= age <= 1800:
        raise ValueError("comment is not fresh (30 minute limit)")
    head = subprocess.check_output(["git", "rev-parse", "HEAD"], text=True).strip()
    if (not SHA.fullmatch(head) or head != os.environ.get("GITHUB_SHA") or
            api("/git/ref/heads/main")["object"]["sha"] != head):
        raise ValueError("main advanced or untrusted checkout; request fresh authorization")
    return path, digest, nonce, head


def claim_console_nonce(nonce, head):
    # Create-only REST operation is atomic even across concurrent runs. HTTP failure,
    # including an existing receipt, stops execution; never retry uncertain writes.
    if not NONCE.fullmatch(nonce) or not SHA.fullmatch(head):
        raise ValueError("invalid receipt identity")
    ref = "refs/tags/retirement-request/" + nonce
    receipt = api("/git/refs", method="POST", data={"ref": ref, "sha": head})
    if receipt.get("ref") != ref or receipt.get("object", {}).get("sha") != head:
        raise ValueError("unexpected receipt result; do not replay")
    report(["Retirement authorization receipt: " + ref + " @ " + head,
            "Receipt is not a deletion result. Never remove or reuse the nonce."])


def console():
    path, digest, nonce, _ = console_request()
    retire(path, digest, nonce is not None)


def preserve_history(entry):
    """Preserve an exact reviewed tip as a lightweight tag; never update it."""
    sha = entry["sha"]
    ref = "refs/tags/archive/retired/" + sha
    endpoint = "/git/ref/tags/archive/retired/" + sha
    try:
        existing = api(endpoint)
    except urllib.error.HTTPError as exc:
        if exc.code != 404:
            raise
        # Atomic create-only API. Failed/uncertain create stops the batch.
        existing = api("/git/refs", method="POST", data={"ref": ref, "sha": sha})
    if (existing.get("ref") != ref or existing.get("object", {}).get("sha") != sha or
            existing.get("object", {}).get("type") != "commit"):
        raise ValueError("archive tag does not point to exact approved commit: " + ref)
    # Verify the remote ref (not only the response of a create operation).
    verified = api(endpoint)
    if (verified.get("ref") != ref or verified.get("object", {}).get("sha") != sha or
            verified.get("object", {}).get("type") != "commit"):
        raise ValueError("archive tag verification failed: " + ref)
    report(["Preserved original commit: " + ref + " @ " + sha])


def retire(path, digest, execute):
    raw = Path(path).read_bytes() if BATCH.fullmatch(path) else b""
    actual_digest = hashlib.sha256(raw).hexdigest()
    if digest != actual_digest:
        raise ValueError("manifest SHA-256 mismatch")
    entries = validate_manifest(path, raw)
    if execute:
        if os.environ.get("GITHUB_EVENT_NAME") == "issue_comment":
            approved_path, approved_digest, nonce, head = console_request()
            if nonce is None or (approved_path, approved_digest) != (path, digest):
                raise ValueError("owner console authorization does not match exact batch")
        else:
            expected = {"GITHUB_REF": "refs/heads/main",
                        "GITHUB_EVENT_NAME": "workflow_dispatch", "GITHUB_ACTOR_ID": OWNER_ID, "GITHUB_ACTOR": identity.HUMAN_LOGIN,
                        "GITHUB_RUN_ATTEMPT": "1", "RETIRE_AUTHORIZED": "true"}
            if any(os.environ.get(k) != v for k, v in expected.items()):
                raise ValueError("retirement requires a fresh owner-authorized main dispatch")
            identity.environment_repository(os.environ)
            nonce = None
        # Ensure the exact reviewed bytes are tracked at the authorized main commit.
        committed = subprocess.check_output(["git", "show", "HEAD:" + path])
        if committed != raw:
            raise ValueError("manifest differs from checked-out main commit")
        if nonce is not None:
            claim_console_nonce(nonce, head)
    state = snapshot()
    lines = [f"## Retirement batch {Path(path).stem} — {'EXECUTE' if execute else 'DRY RUN'}",
             f"SHA-256: {actual_digest}", "", "| Branch | Result | Detail |", "|---|---|---|"]
    errors = 0
    for entry in entries:
        name, sha = entry["name"], entry["sha"]
        # Refresh the entire live dependency snapshot immediately before each delete.
        if execute:
            state = snapshot()
        reason = hold_reason(entry, *state)
        if reason:
            status = "SKIP"
        elif not execute:
            status, reason = "READY", "dry run only" + ("; archive exact commit before deletion" if entry.get("archive_history") else "")
        else:
            if entry.get("archive_history"):
                preserve_history(entry)
                # Tag and branch deletion are separate API/Git transactions.
                # Re-evaluate live dependencies and the exact tip after preservation.
                reason = hold_reason(entry, *snapshot())
                if reason:
                    lines.append(f"| {name} | SKIP | {reason}; original commit archived |")
                    continue
            ref = "refs/heads/" + name
            result = subprocess.run(["git", "push", "--force-with-lease=" + ref + ":" + sha,
                                     "origin", ":" + ref], capture_output=True, text=True)
            if result.returncode != 0:
                status, reason = "ERROR", "lease or remote rejection; inspect action log"
                print(result.stderr)
                errors += 1
            else:
                status, reason = "DELETED", sha
        lines.append(f"| {name} | {status} | {reason} |")
    report(lines)
    if errors:
        raise SystemExit(1)


def main():
    p = argparse.ArgumentParser()
    sub = p.add_subparsers(dest="command", required=True)
    sub.add_parser("console")
    r = sub.add_parser("retire")
    r.add_argument("--manifest", required=True)
    r.add_argument("--digest", required=True)
    r.add_argument("--execute", action="store_true")
    args = p.parse_args()
    if args.command == "console":
        console()
    else:
        retire(args.manifest, args.digest, args.execute)


if __name__ == "__main__":
    main()
