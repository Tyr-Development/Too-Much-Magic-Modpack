#!/usr/bin/env python3
"""Owner-only, one-shot worldgen pilot dispatcher; no server boot in this process."""
import datetime as dt
import json
import os
import re
import sys

import qa_dispatch_bridge as qa
import tmm_repository_identity as identity
from worldgen_dispatch_diagnostics import DiagnosticAPI, registration

ISSUE = 746
TOOLS = "990c97ce355aac191419354809ab013efddb10f0"
LAUNCHER = ".github/workflows/worldgen-audit-pilot.yml"
REQUIRED = {"Worldgen audit fixtures (offline)", "Worldgen size audit (offline)", "Verify bootstrap",
            "Python regression suite (NO GAME BOOT)", "Branch lifecycle report"}
# Reuse the canonical live-comment check with the exact worldgen console.
def live_comment(api, event, now):
    qa.live_comment(api, event, now, issue_number=ISSUE)

def report(api, message):
    api(f"issues/{ISSUE}/comments", "POST", {"body": message})

def validate(event):
    issue, comment, repo = event.get("issue", {}), event.get("comment", {}), event.get("repository", {})
    if (event.get("action") != "created" or not identity.repository_matches(repo)
        or issue.get("number") != ISSUE or issue.get("state") != "open"
        or issue.get("pull_request") is not None
        or not identity.authorized_comment(repo["full_name"], comment)
        or not identity.human(event.get("sender"))
        or not isinstance(comment.get("id"), int)):
        raise qa.Refused("Untrusted worldgen command")
    match = re.fullmatch(r"/tmm worldgen (?:(?:vanilla|density|cave|cave-tectonic|cave-alex|cave-aquifer|cave-c3-pair|cave-router-pair|cave-router-c3) )?([0-9a-f]{40}) ([0-9a-f]{32})", comment.get("body", "").strip())
    if not match or match[1] != TOOLS:
        raise qa.Refused("Expected exact reviewed worldgen tooling SHA and a fresh nonce")
    return match[2]

def main_head(api):
    return api("git/ref/heads/main")["object"]["sha"]

def check_ci(api):
    result = api(qa.query("actions/runs", head_sha=TOOLS, event="pull_request", per_page=100))
    runs = result["workflow_runs"]
    if result.get("total_count", len(runs)) > len(runs):
        raise qa.Refused("Truncated CI inventory")
    for name in REQUIRED:
        matches = [r for r in runs if r.get("name") == name and r.get("head_sha") == TOOLS]
        if not matches:
            raise qa.Refused("Missing exact tooling CI: " + name)
        run = max(matches, key=lambda x: (x["run_number"], x.get("run_attempt", 1), x["id"]))
        if run.get("status") != "completed" or run.get("conclusion") != "success":
            raise qa.Refused("Tooling check not green: " + name)

def verify_density_ci(api):
    sha="5beae36105a61e5671d5a9e12989bfa0a8ae2904"
    result=api(qa.query("actions/runs",head_sha=sha,event="pull_request",per_page=100))
    runs=result["workflow_runs"]
    if result.get("total_count",len(runs))>len(runs):
        raise qa.Refused("Truncated density CI inventory")
    for name in ("Verify surface density overlay","Verify bootstrap","Python regression suite (NO GAME BOOT)","Branch lifecycle report","Economy Module CI (exact pins, no game boot)"):
        matches=[r for r in runs if r.get("head_sha")==sha and r.get("name")==name]
        if not matches or max(matches,key=lambda x:(x["run_number"],x.get("run_attempt",1),x["id"])).get("conclusion")!="success":
            raise qa.Refused("Missing green exact density check: "+name)
    pr=api("pulls/776")
    if not pr.get("merged") or pr.get("head",{}).get("sha")!=sha:
        raise qa.Refused("Exact density source not merged")

def check_active(api):
    for status in qa.ACTIVE:
        result = api(qa.query("actions/runs", event="workflow_dispatch", status=status, per_page=100))
        runs = result["workflow_runs"]
        if result.get("total_count", len(runs)) > len(runs):
            raise qa.Refused("Truncated active-run inventory")
        for run in runs:
            if qa.workflow_path(run) in (qa.LAUNCHER, qa.INTEGRATION, LAUNCHER):
                raise qa.Refused("Conflicting full run: " + str(run["id"]))

def execute(api, event, now, launcher_sha):
    nonce = validate(event)
    vanilla = event["comment"]["body"].strip().startswith("/tmm worldgen vanilla ")
    density = event["comment"]["body"].strip().startswith("/tmm worldgen density ")
    cave = event["comment"]["body"].strip().startswith("/tmm worldgen cave ")
    cave_tectonic = event["comment"]["body"].strip().startswith("/tmm worldgen cave-tectonic ")
    cave_alex = event["comment"]["body"].strip().startswith("/tmm worldgen cave-alex ")
    cave_aquifer = event["comment"]["body"].strip().startswith("/tmm worldgen cave-aquifer ")
    cave_c3_pair = event["comment"]["body"].strip().startswith("/tmm worldgen cave-c3-pair ")
    cave_router_pair = event["comment"]["body"].strip().startswith("/tmm worldgen cave-router-pair ")
    cave_router_c3 = event["comment"]["body"].strip().startswith("/tmm worldgen cave-router-c3 ")
    prefix = "worldgen-cave-router-c3-request/" if cave_router_c3 else "worldgen-cave-router-pair-request/" if cave_router_pair else "worldgen-cave-c3-pair-request/" if cave_c3_pair else "worldgen-cave-aquifer-request/" if cave_aquifer else "worldgen-cave-alex-request/" if cave_alex else "worldgen-cave-tectonic-request/" if cave_tectonic else "worldgen-cave-request/" if cave else "worldgen-density-request/" if density else "worldgen-vanilla-request/" if vanilla else "worldgen-request/"
    if not re.fullmatch(r"[0-9a-f]{40}", launcher_sha):
        raise qa.Refused("Invalid launcher SHA")
    live_comment(api, event, now)
    if main_head(api) != launcher_sha:
        raise qa.Refused("Main advanced since authorization event")
    check_ci(api)
    if density:
        verify_density_ci(api)
    check_active(api)
    if main_head(api) != launcher_sha:
        raise qa.Refused("Main advanced during checks")
    # Atomic create; no tag deletion or reuse, even on an ambiguous dispatch.
    api("git/refs", "POST", {"ref": "refs/tags/" + prefix + nonce, "sha": launcher_sha})
    if main_head(api) != launcher_sha:
        raise qa.Refused("Main advanced after reservation; nonce consumed")
    check_active(api)
    api("actions/workflows/worldgen-audit-pilot.yml/dispatches", "POST",
        {"ref": "main", "inputs": {"authorized_build": "true",
         "expected_launcher_sha": launcher_sha, "request_nonce": nonce}})
    return nonce

def main():
    if os.environ.get("GITHUB_RUN_ATTEMPT") != "1":
        return 1
    event = json.load(open(os.environ["GITHUB_EVENT_PATH"], encoding="utf-8"))
    repo = identity.command_repository(event, os.environ)
    api = DiagnosticAPI(os.environ["GH_TOKEN"], repo)
    url = f"https://github.com/{repo}/actions/runs/{os.environ['GITHUB_RUN_ID']}"
    try:
        print('WORKFLOW_REGISTRATION '+json.dumps(registration(api),sort_keys=True),flush=True)
        nonce = execute(api, event, dt.datetime.now(dt.timezone.utc), os.environ["GITHUB_SHA"])
        report(api, f"Worldgen pilot DISPATCH-ACCEPTED: exact tools {TOOLS}, nonce {nonce}. "
                   f"Not a successful generation result. [Bridge evidence]({url}).")
        return 0
    except (qa.Refused, OSError, KeyError, ValueError) as e:
        print("REFUSED:", str(e), file=sys.stderr)
        try:
            validate(event)
            report(api, f"Worldgen pilot refused or dispatch uncertain. No automatic retry. [Evidence]({url}).")
        except Exception:
            pass
        return 1

if __name__ == "__main__":
    raise SystemExit(main())
