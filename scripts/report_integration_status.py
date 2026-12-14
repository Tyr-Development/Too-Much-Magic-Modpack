#!/usr/bin/env python3
"""Publish bounded CI observations to one administrative issue, never mutate refs."""
import argparse
import io
import json
import os
import re
import subprocess
import zipfile
from datetime import datetime, timezone

import tmm_repository_identity as identity
ISSUE=975
MARKER="<!-- tmm-integration-status:v1 -->"
TARGETS=("dev/progression","test/full-integration","main","dev/art")
QUEUE="integration-queue.yml"
CANDIDATE="integration-candidate.yml"
SHA=re.compile(r"[0-9a-f]{40}")
STAMP=re.compile(r"\d{4}-\d\d-\d\dT\d\d:\d\d:\d\dZ")
STATES={"completed","queued","in_progress","requested","waiting","pending","success","failure","cancelled","skipped","neutral","timed_out","action_required","stale","startup_failure"}
REASONS={"draft","not ready-labelled","missing/stale handoff","dependency not merged","base snapshot stale","mergeability false or pending","no head checks returned","head checks pending/failed","no verified current prospective merge","shared paths require semantic review","PR changed during inventory","changed path inventory truncated","independent review and exact-candidate required checks","stacked or outside configured target"}
MAX_ZIP=4*1024*1024
MAX_JSON=12*1024*1024

def integer(v):
    if type(v) is not int or v<=0: raise ValueError("invalid numeric identifier")
    return v

def sha(v):
    if not isinstance(v,str) or not SHA.fullmatch(v): raise ValueError("invalid SHA")
    return v

def state(v):
    return v if isinstance(v,str) and v in STATES else "unknown"

def timestamp(v):
    return v if isinstance(v,str) and STAMP.fullmatch(v) else "unknown"

def api(path, body=None, binary=False):
    repo=identity.environment_repository(os.environ)
    args=["gh","api","repos/"+repo+path]
    data=None
    if body is not None:
        args += ["--method","PATCH","--input","-"]
        data=json.dumps(body).encode()
    p=subprocess.run(args,input=data,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=90)
    if p.returncode:
        raise RuntimeError("GitHub API request failed: "+path.split("?")[0])
    return p.stdout if binary else json.loads(p.stdout)

def runs(workflow):
    data=api("/actions/workflows/"+workflow+"/runs?branch=main&per_page=20")
    return sorted((r for r in data["workflow_runs"]
                   if r.get("head_branch")=="main" and r.get("path","").split("@")[0]==".github/workflows/"+workflow
                   and identity.repository_matches(r.get("head_repository"))),
                  key=lambda r:integer(r["id"]),reverse=True)

def artifacts(run):
    return api("/actions/runs/"+str(integer(run["id"]))+"/artifacts?per_page=100")["artifacts"]

def read_zip(raw,filename):
    if len(raw)>MAX_ZIP: raise ValueError("artifact too large")
    with zipfile.ZipFile(io.BytesIO(raw)) as z:
        entries=z.infolist()
        if len(entries)!=1 or entries[0].filename!=filename or entries[0].is_dir() or entries[0].file_size>MAX_JSON:
            raise ValueError("unexpected artifact layout")
        with z.open(entries[0]) as f:
            data=f.read(MAX_JSON+1)
        if len(data)>MAX_JSON: raise ValueError("artifact JSON too large")
        result=json.loads(data)
        if not isinstance(result,dict): raise ValueError("invalid artifact JSON")
        return result

def artifact_json(artifact,filename):
    if artifact.get("expired") or not 0<artifact.get("size_in_bytes",0)<=MAX_ZIP:
        raise ValueError("artifact expired or too large")
    raw=api("/actions/artifacts/"+str(integer(artifact["id"]))+"/zip",binary=True)
    return read_zip(raw,filename)

def live_bases():
    return {t:sha(api("/git/ref/heads/"+t)["object"]["sha"]) for t in TARGETS}

def run_line(run):
    if not run: return "No matching run found in recent history."
    n=integer(run["id"]); attempt=integer(run["run_attempt"])
    repo=identity.repository_name(run.get("head_repository"))
    return f"[Run {n}](https://github.com/{repo}/actions/runs/{n}/attempts/{attempt}) · attempt {attempt} · **{state(run.get('status'))}/{state(run.get('conclusion'))}** · updated {timestamp(run.get('updated_at'))}"

def queue_next_action(reasons):
    """Use fixed, validated reason codes; never render handoff prose."""
    reasons=set(reasons)
    if reasons & {"inventory base stale","base snapshot stale","PR changed during inventory"}:
        return "REFRESH — reconcile current target/head, then refresh inventory"
    if reasons & {"changed path inventory truncated","unrecognized evidence; review"}:
        return "HOLD — resolve incomplete inventory evidence"
    if reasons & {"dependency not merged"}:
        return "WAIT — resolve recorded dependencies"
    if reasons & {"mergeability false or pending","no verified current prospective merge"}:
        return "HOLD — obtain current prospective parents; writer resolves confirmed conflicts"
    if reasons & {"no head checks returned","head checks pending/failed"}:
        return "WAIT — inspect applicable checks; writer resolves failure or missing evidence"
    if reasons & {"draft","not ready-labelled","missing/stale handoff","stacked or outside configured target"}:
        return "RETURN TO WRITER — reconcile readiness or target"
    return "REVIEW — obtain exact candidate receipt or approved ordinary coverage; semantic review and live merge gates remain"


class ReceiptUnavailable(ValueError):
    pass


def receipt_absence(run):
    """Classify missing artifact using the exact run attempt's job metadata.
    A successful selection alone never proves a quick-check PASS.
    """
    rid=integer(run["id"]); attempt=integer(run["run_attempt"])
    jobs=api(f"/actions/runs/{rid}/attempts/{attempt}/jobs?per_page=100")["jobs"]
    if not jobs or len(jobs)>=100:
        return "UNKNOWN — incomplete job inventory; no PASS"
    by_name={}
    for job in jobs:
        name=job.get("name")
        if name in by_name:
            return "UNKNOWN — ambiguous job inventory; no PASS"
        by_name[name]=job
    select=by_name.get("select",{})
    quick=by_name.get("quick",{})
    sc=select.get("conclusion"); qc=quick.get("conclusion")
    if sc=="skipped" and qc=="skipped":
        return "NOT SELECTED — workflow selection guard skipped; no receipt expected"
    if sc=="success" and qc=="skipped" and run.get("conclusion")=="success":
        steps={s.get("name"):s.get("conclusion") for s in select.get("steps",[])}
        selected=steps.get("Select one current exact snapshot")
        if selected=="success":
            return "NO CANDIDATE SELECTED — selection completed; no quick job or receipt expected (already attempted, covered, or ineligible)"
        if selected=="skipped":
            return "NO INVENTORY — selection step skipped; check upstream inventory artifact; no quick receipt expected"
        return "UNKNOWN — successful selection job lacks step proof; no PASS"
    if sc in {"failure","timed_out","cancelled","action_required"} and qc in {None,"skipped","cancelled"}:
        return "SELECTION NOT COMPLETED — inspect select job; no successful quick receipt"
    if qc=="success":
        return "EVIDENCE DEFECT — quick job succeeded but current attempt receipt missing/expired/ambiguous; inspect artifact and upload"
    if qc in {"failure","cancelled","timed_out","action_required","startup_failure"}:
        steps={s.get("name"):s.get("conclusion") for s in quick.get("steps",[])}
        upload=steps.get("Run actions/upload-artifact@v4")
        if upload=="success":
            return "ATTEMPT NOT PASS — quick job "+state(qc)+"; receipt unavailable despite successful upload; inspect artifact"
        return "ATTEMPT NOT PASS — quick job "+state(qc)+"; receipt unavailable; inspect failed stage/upload"
    return "UNKNOWN — no verified quick receipt or decisive job evidence; inspect exact attempt"


def queue_report(run, bases):
    matches=[a for a in artifacts(run) if a.get("name")=="integration-queue" and not a.get("expired")]
    if len(matches)!=1: raise ValueError("missing or ambiguous queue artifact")
    data=artifact_json(matches[0],"integration-queue.json")
    if data.get("schema")!=1 or data.get("read_only") is not True or not isinstance(data.get("rows"),list):
        raise ValueError("invalid queue schema")
    snap={t:sha(data["bases"][t]) for t in TARGETS}
    rows=data["rows"]
    if len(rows)>5000: raise ValueError("queue unexpectedly large")
    lines=[f"Inventory artifact {integer(matches[0]['id'])}; {len(rows)} open PRs in snapshot.",
           "Current base comparison: "+", ".join(t+" "+("matches" if snap[t]==bases[t] else "STALE") for t in TARGETS)+".",
           "", "| Target | Open | Draft | Ready-labelled with handoff | Missing/stale handoff |",
           "|---|---:|---:|---:|---:|"]
    actionable=[]
    for t in TARGETS:
        group=[r for r in rows if r.get("target")==t]
        ready=[r for r in group if not r.get("draft") and isinstance(r.get("handoff"),dict) and "status: ready-for-integration" in r.get("labels",[])]
        lines.append(f"| {t} | {len(group)} | {sum(r.get('draft') is True for r in group)} | {len(ready)} | {sum(not r.get('handoff') for r in group)} |")
        for r in ready:
            n=integer(r["pr"]); h=sha(r["head"])
            reasons=[x for x in r.get("reasons",[]) if isinstance(x,str) and x in REASONS]
            if len(reasons)!=len(r.get("reasons",[])): reasons.append("unrecognized evidence; review")
            if snap[t]!=bases[t]: reasons.append("inventory base stale")
            checks=r.get("head_checks",[])
            ok=sum(c.get("status")=="completed" and c.get("conclusion")=="success" for c in checks)
            actionable.append(f"- #{n} ({t}, {h}): {ok}/{len(checks)} successful head checks; "+("; ".join(reasons) or "review required")+"\n  - Next: "+queue_next_action(reasons))
    lines+=["",f"Other or stacked targets: {sum(r.get('target') not in TARGETS for r in rows)}.", "", "### Handoff-ready entries (snapshot, not merge authorization)"]
    lines+=actionable[:80] or ["None in this snapshot."]
    if len(actionable)>80: lines.append(f"{len(actionable)-80} additional entries in the queue artifact.")
    return lines

def current_receipt(data,bases):
    target=data["target"]
    if target not in TARGETS[:2]: raise ValueError("invalid candidate target")
    b,h,c,t=(sha(data[k]) for k in ("base","head","candidate","tree"))
    raw=data["pr"]
    if not isinstance(raw,str) or not re.fullmatch(r"0|[1-9][0-9]{0,9}",raw): raise ValueError("invalid PR")
    n=int(raw)
    if b!=bases[target]: return False
    if n==0: return b==h==c
    pr=api("/pulls/"+str(n))
    return (pr.get("state")=="open" and pr.get("draft") is False
            and pr["base"]["ref"]==target and pr["head"]["sha"]==h
            and pr.get("merge_commit_sha")==c and pr.get("mergeable") is True)

def receipt(run,bases):
    matches=[a for a in artifacts(run) if isinstance(a.get("name"),str) and re.fullmatch(r"candidate-(dev-progression|test-full-integration)-[0-9a-f]{40}-[0-9a-f]{40}",a["name"]) and not a.get("expired")]
    if len(matches)!=1: raise ReceiptUnavailable("missing/expired/ambiguous candidate receipt")
    data=artifact_json(matches[0],"candidate.json")
    if data.get("schema")!=1 or data.get("run_id")!=str(integer(run["id"])) or data.get("run_attempt")!=str(integer(run["run_attempt"])):
        raise ValueError("receipt run/attempt mismatch")
    target=data["target"]
    if target not in TARGETS[:2]: raise ValueError("invalid candidate target")
    for k in ("base","head","candidate","tree"): sha(data[k])
    expected="candidate-"+target.replace("/","-")+"-"+data["base"]+"-"+data["head"]
    if matches[0]["name"]!=expected: raise ValueError("receipt name mismatch")
    fresh=current_receipt(data,bases)
    commit=api("/git/commits/"+data["candidate"])
    if commit["tree"]["sha"]!=data["tree"]: raise ValueError("candidate tree mismatch")
    if data["pr"]!="0" and [p["sha"] for p in commit["parents"]]!=[data["base"],data["head"]]:
        raise ValueError("candidate parent mismatch")
    if data["pr"]=="0" and not data["base"]==data["head"]==data["candidate"]:
        raise ValueError("baseline identity mismatch")
    jobs=api("/actions/runs/"+str(integer(run["id"]))+"/attempts/"+str(integer(run["run_attempt"]))+"/jobs?per_page=100")["jobs"]
    quick=[j for j in jobs if j.get("name")=="quick"]
    required_steps={"Verify the exact checkout and prospective parents","Repository metadata and quest checks","Reject stale candidate evidence"}
    if target=="dev/progression": required_steps.add("Combined Progression source/module checks")
    else: required_steps.update(("Integration preflight (pack baseline only; no assembly)","Combined pack first-party modules (no assembly or boot)"))
    step_pass=(len(quick)==1 and quick[0].get("conclusion")=="success" and required_steps<={s["name"] for s in quick[0].get("steps",[]) if s.get("conclusion")=="success"})
    needed=["identity","metadata","freshness"]+(["progression"] if target=="dev/progression" else ["preflight","modules"])
    green=(step_pass and run.get("conclusion")=="success" and data.get("result")=="success" and all(data.get(k)=="success" for k in needed))
    status=("PASS" if green else "NOT PASS")+(" / current" if fresh else " / STALE")
    steps=", ".join(k+"="+state(data.get(k)) for k in ("identity","metadata","preflight","progression","modules","freshness"))
    label="baseline" if data["pr"]=="0" else "#"+data["pr"]
    return [f"- {label} · {target} · **{status}** · artifact {integer(matches[0]['id'])}",
            f"  - base {data['base']}, head {data['head']}",
            f"  - candidate {data['candidate']}, tree {data['tree']}",
            f"  - {steps}",
            "  - Next: "+("review applicable required checks, semantic scope and live leases" if green and fresh and data["pr"]!="0" else "baseline evidence only; select a PR" if green and fresh else "refresh exact candidate" if not fresh else "inspect failed/missing quick-check evidence; do not merge")]

def collect():
    bases=live_bases(); q=runs(QUEUE); c=runs(CANDIDATE)
    lines=[MARKER,"# Integration queue status","",
           "Administrative snapshot; generated "+datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")+". This is not a merge authorization, gameplay result, or build request. Canonical work ledger: #431.","",
           "## Current branch tips"]+[f"- {t}: {h}" for t,h in bases.items()]
    lines+=["","## Queue executions","Latest: "+run_line(q[0] if q else None)]
    last=next((r for r in q if r.get("status")=="completed"),None)
    if last: lines.append("Latest completed: "+run_line(last))
    good=next((r for r in q if r.get("status")=="completed" and r.get("conclusion")=="success"),None)
    if good:
        lines+=["","Inventory source: "+run_line(good)]
        if good["id"]!=q[0]["id"]: lines.append("**Older successful inventory; latest run may be pending or failed.**")
        try: lines+=queue_report(good,bases)
        except (ValueError,KeyError,TypeError,RuntimeError,OSError,zipfile.BadZipFile,subprocess.TimeoutExpired) as e:
            lines.append("Inventory artifact unavailable or invalid; no queue evidence claimed ("+type(e).__name__+").")
    else: lines.append("No successful queue inventory in the recent run window.")
    lines+=["","## Candidate executions","Latest: "+run_line(c[0] if c else None),""]
    for r in c[:12]:
        lines.append(run_line(r))
        if r.get("status")=="completed":
            try: lines+=receipt(r,bases)
            except ReceiptUnavailable:
                try: lines.append("- "+receipt_absence(r))
                except (ValueError,KeyError,TypeError,RuntimeError,OSError,subprocess.TimeoutExpired):
                    lines.append("- UNKNOWN — receipt unavailable and job evidence inaccessible; no PASS")
            except (ValueError,KeyError,TypeError,RuntimeError,OSError,zipfile.BadZipFile,subprocess.TimeoutExpired):
                lines.append("- INVALID OR INACCESSIBLE RECEIPT — inspect run/attempt, artifact, tree/parents and job evidence; no PASS")
        lines.append("")
    if not c: lines.append("No candidate run found in the recent window.")
    # Import lazily to keep the existing read-only API helper reusable.
    from ordinary_pr_evidence import summary as ordinary_summary
    try: lines+=ordinary_summary(bases,api)
    except (ValueError,KeyError,TypeError,RuntimeError,OSError,subprocess.TimeoutExpired):
        lines+=["","Ordinary PR checkout evidence unavailable; do not infer PASS."]
    lines+=["## Evidence limits","The queue artifact is a historical snapshot. Candidate receipts are supplemental quick-check evidence; consult linked Actions jobs and all applicable required checks. Recheck head/base/tree before any merge. No assembly, server boot, package, publication, branch change or auto-merge is performed by this reporter. If this dashboard stops updating, inspect the status reporter workflow itself."]
    if bases!=live_bases(): lines.append("**Branch tips changed during collection; recheck freshness before using this snapshot.**")
    body="\n".join(lines)+"\n"
    if len(body.encode())>60000: raise ValueError("dashboard exceeds safe issue size")
    return body

def main():
    p=argparse.ArgumentParser()
    p.add_argument("--publish",action="store_true")
    args=p.parse_args()
    body=collect()
    if args.publish:
        issue=api("/issues/"+str(ISSUE))
        if issue.get("number")!=ISSUE or issue.get("state")!="open" or issue.get("pull_request") or not (issue.get("body") or "").startswith(MARKER):
            raise ValueError("dashboard destination guard failed")
        result=api("/issues/"+str(ISSUE),body={"body":body})
        if result.get("body")!=body: raise RuntimeError("dashboard write readback mismatch")
    print(body)
    if os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"],"a",encoding="utf-8") as f:f.write(body)

if __name__=="__main__": main()
