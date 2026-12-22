#!/usr/bin/env python3
"""Preserve historical specialized ABI check scope across product extraction.

Old source selection executes the original script. Released selection requires
specific audited evidence for each scope, the exact selected provider pins,
and a successful upstream job/step at the release source commit, or a replay
of the immutable release's exact scoped audit against verified pinned bytes.
Changed historical inputs also require exact upstream upgrade evidence. A generic
green module run, historical baseline audit or presence of a script is not
sufficient. Never compile or restore a retired donor.
"""
import argparse
import json
import math
import os
import time
import re
import subprocess
import sys
import tomllib
from urllib.error import HTTPError
from urllib.request import Request, urlopen
from first_party_runtime import ROOT
from verify_extracted_products import mode, verify_receipts
from verify_first_party_dependency_closure import pinned_paths

PRODUCT = "tyr_progression"
REPO = "Tyr-Development/Tyr-Progression"
AUDITS = {
    "progression-e4-payment-abi": [
        "e4_payment_abi_ci",
        {
            "": [
                "mahou-tsukai",
                "just-another-witchery-remake"
            ]
        }
    ],
    "progression-e5b-lich-abi": [
        "e5b_lich_abi",
        {
            "": [
                "goety",
                "jawr-forbidden-magic"
            ]
        }
    ],
    "progression-e5c-form-abi": [
        "e5c_form_abi",
        {
            "": [
                "dragon-survival",
                "just-another-witchery-remake"
            ]
        }
    ],
    "progression-e6a-ritual-abi": [
        "e6a_ritual_abi",
        {
            "": [
                "occultism",
                "forbidden-arcanus",
                "roots-classic"
            ]
        }
    ],
    "progression-e6b-ritual-abi": [
        "e6b_ritual_abi",
        {
            "enchanted": [
                "enchanted-witchcraft"
            ],
            "witchery": [
                "just-another-witchery-remake"
            ],
            "eidolon": [
                "eidolon-repraised"
            ],
            "totemic": [
                "fenns_totemic"
            ]
        }
    ],
    "progression-e6c-astral-malum-ritual-abi": [
        "e6c_astral_malum_ritual_abi",
        {
            "astral": [
                "astral-sorcery"
            ],
            "malum": [
                "malum"
            ],
            "gaze": [
                "gaze-a-malum-addon"
            ]
        }
    ],
    "progression-e6c-goety-ritual-abi": [
        "e6c_goety_ritual_abi",
        {
            "": [
                "goety",
                "goety-cataclysm"
            ]
        }
    ],
    "progression-e6c-primal-ritual-abi": [
        "e6c_primal_ritual_abi",
        {
            "": [
                "primal-magick"
            ]
        }
    ],
    "progression-neo-well-damage-abi": [
        "neo_well_damage_abi",
        {
            "": [
                "neovitae"
            ]
        }
    ],
    "progression-owned-damage-abi": [
        "owned_damage_abi",
        {
            "": [
                "mahou-tsukai",
                "astral-sorcery"
            ]
        }
    ],
    "progression-special-boss-abi": [
        "boss_encounter_abi",
        {
            "": [
                "neovitae",
                "voidscape",
                "twilight-forest",
                "the-bumblezone",
                "draconic-evolution"
            ]
        }
    ]
}

# Use only the existing ephemeral job credential; do not inherit it in
# replayed audit subprocesses. Public reads remain supported.
_API_TOKEN = os.environ.pop("TMM_ABI_API_TOKEN", "")
_API_ATTEMPTS = 3
_API_WAIT_BUDGET = 20


def read_api(path):
    """Read exact public upstream metadata; never accept missing evidence."""
    if not re.fullmatch(r"actions/(?:runs|jobs|artifacts)/[1-9][0-9]*", path):
        raise ValueError("Unexpected upstream ABI metadata route")
    url = "https://api.github.com/repos/" + REPO + "/" + path
    authenticated = bool(_API_TOKEN)
    remaining_wait = _API_WAIT_BUDGET
    for attempt in range(_API_ATTEMPTS):
        req = Request(url, headers={"Accept": "application/vnd.github+json",
                                    "User-Agent": "TMM-specialized-abi"})
        if authenticated:
            # urllib does not forward unredirected headers on redirects.
            req.add_unredirected_header("Authorization", "Bearer " + _API_TOKEN)
        try:
            with urlopen(req, timeout=15) as response:
                if response.geturl() != url:
                    raise ValueError("Unexpected upstream ABI metadata redirect")
                data = json.load(response)
                if not isinstance(data, dict):
                    raise ValueError("Unexpected upstream ABI metadata response")
                print("Upstream ABI metadata:", path,
                      "authenticated" if authenticated else "public", flush=True)
                return data
        except HTTPError as error:
            headers = error.headers or {}
            limited = (error.code == 429 or (error.code == 403 and
                       (headers.get("X-RateLimit-Remaining") == "0"
                        or headers.get("Retry-After") is not None
                        or "rate limit" in str(error.reason).lower())))
            error.close()
            if attempt == _API_ATTEMPTS - 1:
                raise
            # A repository-scoped token may lack cross-repository visibility.
            # Anonymous fallback still has to satisfy the same evidence checks.
            if authenticated and error.code in (401, 403, 404) and not limited:
                authenticated = False
                print("Upstream ABI metadata: token access denied; trying public read", flush=True)
                continue
            if not limited and error.code not in (502, 503, 504):
                raise
            delay = 2 ** (attempt + 1)
            if limited:
                try:
                    retry = headers.get("Retry-After")
                    if retry is not None:
                        delay = max(delay, int(retry))
                    if headers.get("X-RateLimit-Remaining") == "0":
                        reset = headers.get("X-RateLimit-Reset")
                        if reset is not None:
                            delay = max(delay, math.ceil(int(reset) - time.time()))
                except (TypeError, ValueError, OverflowError):
                    raise ValueError("Invalid upstream ABI rate-limit metadata") from None
            if delay > remaining_wait:
                raise ValueError("Upstream ABI metadata rate limit exceeds bounded wait; no evidence accepted") from None
            print("Upstream ABI metadata transient HTTP", error.code,
                  "retry in", delay, "seconds", flush=True)
            remaining_wait -= delay
            time.sleep(delay)
    raise RuntimeError("Upstream ABI metadata retries exhausted")


def scope(audit, provider):
    script, groups = AUDITS[audit]
    if provider not in groups:
        raise ValueError("Unexpected provider audit variant")
    return script, groups[provider], audit+(":"+provider if provider else "")

def verify_record(root, audit, provider="", api=read_api):
    _, slugs, key = scope(audit,provider)
    pins = verify_receipts(root)
    pin = pins[PRODUCT]
    receipt = json.loads((root/"docs/qa/provider-refresh-20261204.json").read_text())["first_party_release_receipts"][PRODUCT]
    record = receipt.get("specialized_abi",{}).get(key)
    if not isinstance(record,dict) or record.get("source_commit")!=pin["source_commit"]:
        raise ValueError("Missing exact released-source specialized ABI evidence: "+key)
    for field in ("run","job"):
        if type(record.get(field)) is not int or record[field]<=0:
            raise ValueError("Missing upstream audit identity: "+key)
    if not isinstance(record.get("step"),str) or not record["step"].strip():
        raise ValueError("Missing specific upstream ABI step: "+key)
    evidence = record.get("review_evidence","")
    if not isinstance(evidence,str) or not evidence.startswith("https://github.com/"+REPO+"/"):
        raise ValueError("Missing independent scoped evidence review: "+key)
    selected = pinned_paths(root)
    providers = record.get("providers",{})
    if set(providers)!=set(slugs):
        raise ValueError("Specialized ABI provider scope differs: "+key)
    for slug in slugs:
        data = tomllib.loads(selected[slug].read_text())
        expected = {"filename":data["filename"],"hash-format":data["download"]["hash-format"],"hash":data["download"]["hash"]}
        if providers[slug]!=expected:
            raise ValueError("Pack provider changed since specialized ABI audit: "+slug)
    run=api("actions/runs/"+str(record["run"]))
    if (run.get("id")!=record["run"] or run.get("head_sha")!=pin["source_commit"]
            or run.get("status")!="completed" or run.get("conclusion")!="success"):
        raise ValueError("Upstream ABI run not successful at exact release source: "+key)
    job=api("actions/jobs/"+str(record["job"]))
    if (job.get("id")!=record["job"] or job.get("run_id")!=record["run"]
            or job.get("status")!="completed" or job.get("conclusion")!="success"
            or len([s for s in job.get("steps",[]) if s.get("name")==record["step"] and s.get("conclusion")=="success"])!=1):
        raise ValueError("Missing successful upstream ABI job/step: "+key)
    print("PASS: reviewed specialized ABI evidence",key,record["run"],record["job"])

# The historical audits are bytecode/data inspection scripts, not a mod build.
# Replay them from the exact released source with their original independent
# embedded hash/semantic checks intact. Bind their network reads to verified
# selected bytes; the three changed providers have separately reviewed exact
# upstream old/new parity evidence and a hash-verified historical reference.
def replay_source(directory, record, source, path):
    from first_party_runtime import git_blob_sha
    digest = record["source_blobs"].get(path)
    if not isinstance(digest, str) or not re.fullmatch(r"[0-9a-f]{40}", digest):
        raise ValueError("Missing reviewed release audit blob: " + path)
    url = "https://raw.githubusercontent.com/" + REPO + "/" + source + "/" + path
    with urlopen(Request(url, headers={"User-Agent": "TMM-specialized-abi"}), timeout=30) as response:
        data = response.read(2_000_001)
    if len(data) > 2_000_000 or git_blob_sha(data) != digest:
        raise ValueError("Released audit source differs from reviewed Git blob: " + path)
    target = directory / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_bytes(data)
    return target


def verify_upgrade_evidence(record, source, api):
    run_id, job_id = record["upstream_run"], record["upstream_job"]
    run = api("actions/runs/" + str(run_id))
    job = api("actions/jobs/" + str(job_id))
    artifact = api("actions/artifacts/" + str(record["diagnostic_artifact"]))
    if (run.get("id") != run_id or run.get("head_sha") != source
            or run.get("status") != "completed" or run.get("conclusion") != "success"
            or job.get("id") != job_id or job.get("run_id") != run_id
            or job.get("status") != "completed" or job.get("conclusion") != "success"
            or len([s for s in job.get("steps", []) if s.get("name") == record["upstream_step"]
                    and s.get("conclusion") == "success"]) != 1
            or artifact.get("id") != record["diagnostic_artifact"]
            or artifact.get("digest") != "sha256:" + record["diagnostic_archive_sha256"]
            or artifact.get("workflow_run", {}).get("id") != run_id):
        raise ValueError("Exact reviewed upgrade diagnostic identity no longer matches")


def replay_provider_bytes(selected, slugs, record, source, api=read_api):
    import hashlib
    from download_mods import fetch_verified
    changed = set(slugs) & set(record.get("upgrades", {}))
    if changed:
        verify_upgrade_evidence(record, source, api)
    result = {}
    for slug in slugs:
        pin = tomllib.loads(selected[slug].read_text())
        current = fetch_verified(pin)
        if len(current) > 250_000_000:
            raise ValueError("Oversize scoped provider: " + slug)
        name = pin["filename"]
        if slug in changed:
            review = record["upgrades"][slug]
            if (name != review["filename"] or hashlib.sha256(current).hexdigest() != review["sha256"]
                    or review["report"] not in {"historical-abi", "additional-abi", "jawr-abi"}
                    or not re.fullmatch(r"[0-9a-f]{64}", review["log_sha256"]) or not review["review"]):
                raise ValueError("Selected upgrade differs from reviewed report: " + slug)
            print("CURRENT UPGRADE VERIFIED", slug, name, review["sha256"], review["report"], flush=True)
            name = review["legacy_filename"]
            current = fetch_verified({"filename": name, "download": {"url": review["legacy_url"],
                                      "hash-format": "sha256", "hash": review["legacy_sha256"]}})
            if hashlib.sha256(current).hexdigest() != review["legacy_sha256"]:
                raise ValueError("Wrong historical reference: " + slug)
        if name in result:
            raise ValueError("Duplicate scoped audit filename: " + name)
        result[name] = current
    return result


def run_released_audit(root, audit, provider="", api=read_api):
    import contextlib
    import hashlib
    import io
    import runpy
    import tempfile
    from unittest.mock import patch
    from urllib.parse import urlsplit, unquote
    script, slugs, key = scope(audit, provider)
    pin = verify_receipts(root)[PRODUCT]
    receipt = json.loads((root/"docs/qa/provider-refresh-20261204.json").read_text())["first_party_release_receipts"][PRODUCT]
    record = receipt.get("specialized_abi_replay", {})
    source = pin["source_commit"]
    if record.get("source_commit") != source or not re.fullmatch(r"[0-9a-f]{40}", source):
        raise ValueError("Missing exact released-source replay evidence: " + key)
    data = replay_provider_bytes(pinned_paths(root), slugs, record, source, api)
    used = set()
    def scoped_open(request, *args, **kwargs):
        url = request if isinstance(request, str) else request.full_url
        name = unquote(urlsplit(url).path.rsplit("/", 1)[-1])
        if name not in data:
            raise ValueError("Historical audit attempted out-of-scope artifact: " + name)
        used.add(name)
        return io.BytesIO(data[name])

    with tempfile.TemporaryDirectory(prefix="tmm-release-abi-") as tmp:
        directory = __import__("pathlib").Path(tmp)
        path = replay_source(directory, record, source, "tools/" + script + ".py")
        if script == "e6c_primal_ritual_abi":
            replay_source(directory, record, source, "tools/e6b_ritual_abi.py")
        catalog = {"e6c_primal_ritual_abi": "PrimalRitualCatalog",
                   "e6c_goety_ritual_abi": "GoetyRitualCatalog",
                   "e6c_astral_malum_ritual_abi": "MalumRitualCatalog"}.get(script)
        if catalog:
            replay_source(directory, record, source,
                          "src/main/java/io/github/heatwaveqc/tyr/progression/mxp/core/" + catalog + ".java")
        # Original scripts emit potentially large bytecode listings. Preserve the
        # original bounded static assertions, report a digest and bounded tail.
        log_path = directory / "audit.log"
        try:
            with log_path.open("w", encoding="utf-8") as log, contextlib.redirect_stdout(log), contextlib.redirect_stderr(log):
                with patch("urllib.request.urlopen", scoped_open), patch.object(sys, "argv", [str(path)] + ([provider] if provider else [])), patch.object(sys, "path", [str(path.parent), *sys.path]):
                    runpy.run_path(str(path), run_name="__main__")
            if used != set(data):
                raise ValueError("Audit did not inspect every verified input: " + key)
        except BaseException:
            if log_path.exists():
                with log_path.open("rb") as log:
                    log.seek(max(0, log_path.stat().st_size - 6144))
                    print(log.read(6144).decode("utf-8", errors="replace"))
            raise
        raw = log_path.read_bytes()
        print("PASS exact released audit replay", key, "source", source,
              "bytes", len(raw), "sha256", hashlib.sha256(raw).hexdigest(), flush=True)


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("audit",choices=sorted(AUDITS))
    p.add_argument("provider",nargs="?",default="")
    args=p.parse_args()
    script,_,_=scope(args.audit,args.provider)
    if mode()=="legacy":
        subprocess.run([sys.executable,str(ROOT/"compat/progression/tools"/(script+".py"))]+([args.provider] if args.provider else []),cwd=ROOT,check=True)
    else:
        receipt = json.loads((ROOT/"docs/qa/provider-refresh-20261204.json").read_text())["first_party_release_receipts"][PRODUCT]
        _, _, key = scope(args.audit,args.provider)
        if key in receipt.get("specialized_abi", {}):
            verify_record(ROOT,args.audit,args.provider)
        else:
            run_released_audit(ROOT,args.audit,args.provider)

if __name__=="__main__":
    main()
