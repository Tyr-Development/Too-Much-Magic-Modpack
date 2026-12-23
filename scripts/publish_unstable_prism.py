#!/usr/bin/env python3
"""Publish only a verified, owner-authorized, already-built Prism QA artifact.
No game boot, code execution from ZIP, downloads of third-party mods, or stable promotion.
"""
from __future__ import annotations
import argparse
import base64
import hashlib
import json
import os
from pathlib import Path, PurePosixPath
import re
import subprocess
import tempfile
import time
import zipfile

import tmm_repository_identity as repository_identity

REPOSITORY_ID = repository_identity.REPOSITORY_ID
LAUNCHER_WORKFLOW_ID = 418560460
PUBLISHER_WORKFLOW_ID = 421492760
READ_ONLY_TEST_WORKFLOW_ID = 421491915
ACTIONS_BOT_ID = 41898282
RAW_GITHUB_CONTENTS = "https://raw.githubusercontent.com/"
HISTORICAL_PERSONAL_SOURCE = (48126858751, 1, "db6fddb76207e89029bcde861042e2853af6cb4f")
ROOT = Path(__file__).resolve().parents[1]
ARTIFACT = "Too-Much-Magic-Full-Integration-Prism-UNSTABLE"
FIXED = "Too-Much-Magic-Unstable.zip"
LEGACY_FIXED = "Tyr-Unstable.zip"
TITLE = "Too Much Magic — latest unstable QA (test worlds only)"
RELEASE = "unstable"
SHA = r"[0-9a-f]{40}"
LABEL = r"QA run ([0-9]+) attempt ([0-9]+) snapshot (" + SHA + r")"

def require(ok, message):
    if not ok:
        raise RuntimeError(message)

def gh(*args):
    result = subprocess.run(["gh", *args], check=True, stdout=subprocess.PIPE)
    return result.stdout

def current_repo():
    try:
        return repository_identity.environment_repository(os.environ)
    except ValueError as exc:
        raise RuntimeError(str(exc)) from exc

def api(path, *args):
    return json.loads(gh("api", f"repos/{current_repo()}/{path}", *args))

def canonical_launcher_run(run, run_id):
    return (run.get("id") == int(run_id)
            and run.get("workflow_id") == LAUNCHER_WORKFLOW_ID
            and repository_identity.repository_matches(run.get("repository"))
            and repository_identity.repository_matches(run.get("head_repository"))
            and run.get("event") == "workflow_dispatch"
            and run.get("head_branch") == "main"
            and run.get("path", "").split("@")[0] == ".github/workflows/full-integration-launcher.yml"
            and run.get("status") in ("in_progress", "completed")
            and run.get("run_attempt", 0) >= 1
            and run.get("actor", {}).get("id") in (repository_identity.HUMAN_ID, ACTIONS_BOT_ID)
            and run.get("triggering_actor", {}).get("id") in (repository_identity.HUMAN_ID, ACTIONS_BOT_ID)
            and re.fullmatch(r"QA Prism [0-9a-f]{40} [0-9a-f]{32}", run.get("display_title", "")) is not None)

def expected_pack_url(snap, run_id, attempt):
    repo = current_repo()
    if (int(run_id), int(attempt), snap) == HISTORICAL_PERSONAL_SOURCE:
        repo = repository_identity.PERSONAL_REPO
    return RAW_GITHUB_CONTENTS + repo + "/" + snap + "/pack.toml"

def verify_workflow_run(read_only_check=False):
    repo = current_repo()
    run_id = os.environ.get("GITHUB_RUN_ID", "")
    require(re.fullmatch(r"[0-9]+", run_id), "Invalid workflow run identity")
    run = api(f"actions/runs/{run_id}")
    expected_id = READ_ONLY_TEST_WORKFLOW_ID if read_only_check else PUBLISHER_WORKFLOW_ID
    expected_path = (".github/workflows/test-unstable-publication.yml" if read_only_check
                     else ".github/workflows/publish-unstable-prism.yml")
    require(run.get("id") == int(run_id)
            and run.get("workflow_id") == expected_id
            and run.get("path", "").split("@")[0] == expected_path
            and (run.get("event") == "pull_request" if read_only_check
                 else run.get("event") in ("workflow_run", "schedule", "push", "workflow_dispatch"))
            and (run.get("head_branch") != "main" if read_only_check else run.get("head_branch") == "main")
            and run.get("repository", {}).get("full_name") == repo
            and repository_identity.repository_matches(run.get("repository"))
            and run.get("run_attempt") == int(os.environ.get("GITHUB_RUN_ATTEMPT", "0"))
            and run.get("actor", {}).get("id") in (repository_identity.HUMAN_ID, ACTIONS_BOT_ID),
            "Workflow run identity mismatch")

def wait_for_source(run_id, attempts=30, delay=10):
    """The dispatch job is part of the source run: wait for terminal status, never publish early."""
    require(re.fullmatch(r"[0-9]+", str(run_id)), "Invalid source run ID")
    for index in range(attempts):
        run = api(f"actions/runs/{run_id}")
        require(canonical_launcher_run(run, run_id),
                "Source is not the canonical Prism launcher")
        if run["status"] == "completed":
            require(run["conclusion"] == "success", "Source launcher did not succeed")
            return
        if index + 1 < attempts:
            time.sleep(delay)
    raise RuntimeError("Source launcher did not reach completion before publication deadline")

def read_run(run_id):
    require(re.fullmatch(r"[0-9]+", str(run_id)), "Invalid source run ID")
    run = api(f"actions/runs/{run_id}")
    require(canonical_launcher_run(run, run_id) and run["status"] == "completed"
            and run["conclusion"] == "success",
            "Source is not a successful authorized main launcher")
    attempt = run["run_attempt"]
    jobs = api(f"actions/runs/{run_id}/attempts/{attempt}/jobs?per_page=100")["jobs"]
    matches = [j for j in jobs if j["name"].endswith("integration-preflight-and-test") and j["conclusion"] == "success"]
    require(len(matches) == 1, "No unique passing integration job")
    steps = {s["name"]:s["conclusion"] for s in matches[0]["steps"]}
    for name in ("Verify authorized integration SHA and one-shot request",
                 "Integration Assembly — explicitly authorized, never on automatic push",
                 "Full dedicated-server smoke with selected first-party runtime modules",
                 "Fail if standalone module is absent or retired modules leak",
                 "Freeze immutable, server-tested integration snapshot without moving rolling branch",
                 "Produce commit-locked all-workstreams Prism client ZIP",
                 "Upload the one comprehensive unstable test build"):
        require(steps.get(name) == "success", "Missing successful evidence: "+name)
    tag = f"integration-qa/{run_id}-{attempt}"
    obj = api("git/ref/tags/"+tag)["object"]
    require(obj["type"] == "tag", "Expected annotated immutable QA tag")
    target = api("git/tags/"+obj["sha"])["object"]
    snap = target["sha"]
    require(target["type"] == "commit" and re.fullmatch(SHA, snap), "Invalid frozen commit")
    matches = [a for a in api(f"actions/runs/{run_id}/artifacts?per_page=100")["artifacts"]
               if a["name"] == ARTIFACT and not a["expired"]]
    require(len(matches) == 1, "No unique unexpired Prism artifact")
    artifact = matches[0]
    require(artifact["workflow_run"]["id"] == int(run_id)
            and artifact["workflow_run"].get("repository_id") == REPOSITORY_ID
            and artifact["workflow_run"].get("head_repository_id") == REPOSITORY_ID
            and artifact["workflow_run"].get("run_attempt", attempt) == attempt
            and re.fullmatch(r"sha256:[a-f0-9]{64}", artifact.get("digest","") or ""),
            "Missing verified source artifact digest")
    return run, attempt, snap, artifact

def download(artifact, destination):
    # curl strips auth on cross-host redirects; never use --location-trusted.
    subprocess.run(["curl","--fail","--silent","--show-error","--location",
                    "--retry","2","--header","Authorization: Bearer "+os.environ["GH_TOKEN"],
                    "--header","Accept: application/vnd.github+json",
                    "--output",str(destination),
                    f"https://api.github.com/repos/{current_repo()}/actions/artifacts/{int(artifact['id'])}/zip"], check=True)
    digest = hashlib.sha256(destination.read_bytes()).hexdigest()
    require("sha256:"+digest == artifact["digest"], "Artifact digest does not match GitHub")
    return digest

def frozen_text(snap, path):
    # Read data only at the verified immutable QA tag, never execute donor code.
    require(re.fullmatch(SHA, snap), "Invalid frozen source")
    payload = api("contents/" + path + "?ref=" + snap)
    require(payload.get("encoding") == "base64", "Unexpected frozen file encoding")
    return base64.b64decode(payload["content"]).decode("utf-8")

# Trust transferred pins only for the same module/repository pairs as the
# integration assembler. Never execute code from the frozen snapshot here.
TYR_RELEASE_REPOS = {
    "tyr_library": "Tyr-Development/Tyr-Library",
    "tyr_progression": "Tyr-Development/Tyr-Progression",
    "tmm_economy": "Tyr-Development/Tyr-Economy",
    "traders_vengeance": "Tyr-Development/Traders-Vengeance",
    "tmm_safe_spawn": "Tyr-Development/Tyr-Utilities",
    "tyr_prefab": "Tyr-Development/Tyr-Prefab",
}


def expected_runtime(snap):
    selection = json.loads(frozen_text(snap, "manifest/first-party-runtime.json"))
    require(selection.get("schema") == 1 and isinstance(selection.get("modules"), list)
            and bool(selection["modules"]), "Missing frozen runtime selection")
    expected, pins, ids, dirs = {}, {}, set(), set()
    for row in selection["modules"]:
        mod, directory = row["mod_id"], row["directory"]
        require(re.fullmatch(r"[a-z][a-z0-9_]+", mod)
                and re.fullmatch(r"compat/[a-z0-9-]+", directory)
                and mod not in ids and directory not in dirs,
                "Unsafe or duplicate frozen runtime module")
        ids.add(mod)
        dirs.add(directory)
        props = dict(line.split("=", 1) for line in
                     frozen_text(snap, directory + "/gradle.properties").splitlines()
                     if "=" in line and not line.startswith("#"))
        version = props.get("mod_version", "")
        require(props.get("mod_id") == mod and re.fullmatch(r"[a-zA-Z0-9._-]+", version),
                "Frozen runtime metadata mismatch: " + mod)
        name = mod + "-" + version + ".jar"
        require(name.casefold() not in {n.casefold() for n in expected},
                "Duplicate frozen JAR name")
        pin = row.get("release")
        if pin is not None:
            require(isinstance(pin, dict)
                    and set(pin) == {"repository", "tag", "source_commit", "filename", "sha256", "size"}
                    and isinstance(pin["repository"], str)
                    and (pin["repository"] == TYR_RELEASE_REPOS.get(mod)
                         or re.fullmatch(r"heatwaveqc/[A-Za-z0-9][A-Za-z0-9._-]*", pin["repository"]))
                    and pin["tag"] == "v" + version and pin["filename"] == name
                    and re.fullmatch(SHA, pin["source_commit"])
                    and re.fullmatch(r"[0-9a-f]{64}", pin["sha256"])
                    and type(pin["size"]) is int and 0 < pin["size"] <= 128 * 1024 * 1024,
                    "Invalid frozen release pin: " + mod)
            pins[mod] = pin
        expected[name] = pin
    return expected, pins

def validate_runtime(meta, archive, snap):
    expected, pins = expected_runtime(snap)
    jars = meta["custom_jar_sha256"]
    require(isinstance(jars, dict) and set(jars) == set(expected),
            "First-party JAR selection differs from frozen runtime manifest")
    require(meta.get("first_party_releases", {}) == pins,
            "Packaged release pins differ from frozen runtime manifest")
    for name, digest in jars.items():
        require(isinstance(digest, str) and re.fullmatch(r"[0-9a-f]{64}", digest),
                "Invalid first-party JAR digest: " + name)
        pin = expected[name]
        if pin is not None:
            require(digest == pin["sha256"] and archive.getinfo("minecraft/mods/" + name).file_size == pin["size"],
                    "Packaged upstream release identity differs from frozen pin: " + name)
    return jars

def validate_zip(path, snap, run_id, attempt):
    with zipfile.ZipFile(path) as z:
        names = z.namelist()
        require(len(names) == len(set(names)), "Duplicate members")
        require(all(not PurePosixPath(n).is_absolute() and ".." not in PurePosixPath(n).parts and "\\" not in n for n in names),
                "Unsafe archive member")
        required = {"instance.cfg","mmc-pack.json","BUILD-MANIFEST.json","INSTALL-AND-TEST.txt",
                    "minecraft/packwiz-installer-bootstrap.jar","minecraft/options.txt",
                    "minecraft/tmm-qa-preferences.ps1","minecraft/IMPORT-OLD-TMM-PREFERENCES.cmd"}
        require(required.issubset(names), "Not a single-level personal QA Prism instance")
        meta = json.loads(z.read("BUILD-MANIFEST.json"))
        require(meta["channel"] == "INTEGRATION-NOT-STABLE" and meta["integration_commit"] == snap
                and meta["stable_promoted"] is False and meta["client_tested"] is False
                and meta["personal_settings"]["public_release"] is False, "Wrong build identity/channel")
        require(re.fullmatch(SHA, meta["baseline_sha"]), "Missing approved baseline")
        require(expected_pack_url(snap, run_id, attempt).encode() in z.read("instance.cfg"), "Installer floats or uses wrong snapshot")
        require(not any(line.startswith("key_") for line in z.read("minecraft/options.txt").decode().splitlines()), "Personal keybinds in QA seed")
        jars = validate_runtime(meta, z, snap)
        allowed = required | {"minecraft/mods/"+n for n in jars}
        # Newer canonical QA packages also contain a read-only client inventory
        # and approved, paired Prefab previews. Validate them without allowing
        # arbitrary additional paths or third-party binaries.
        inventory_path = "minecraft/tmm-qa-expected-mods.json"
        if inventory_path in names:
            inventory = json.loads(z.read(inventory_path))
            require(inventory["schema"] == 1 and inventory["source_commit"] == snap,
                    "Wrong client inventory identity")
            rows = inventory["mods"]
            require(len(rows) == meta["expected_client_mod_count"] and
                    len({r["filename"].casefold() for r in rows}) == len(rows),
                    "Wrong or duplicate client inventory")
            first_party = {r["filename"]: r["hash"] for r in rows
                           if r["mod_id"] == "first-party" and r["algorithm"] == "sha256"}
            require(first_party == jars, "Client inventory first-party hash mismatch")
            allowed.add(inventory_path)
        elif "expected_client_mod_count" in meta:
            raise RuntimeError("Missing declared client inventory")
        if "qa_only_prefab_houses" in meta:
            homes = meta["qa_only_prefab_houses"]
            require(meta["housing_grants_changed"] is False, "Unexpected housing grant changes")
            catalog = json.loads(base64.b64decode(api(
                "contents/research/prefab-donors/houses-qa-v1.json?ref="+snap)["content"]))
            filenames = {h["filename"] for h in catalog["custom_houses"]}
            require(len(filenames) == 18 and all(re.fullmatch(r"[a-z0-9_]+\.nbt", n) for n in filenames),
                    "Unexpected approved housing catalog")
            expected = {"minecraft/prefab-extension/"+prefix+n
                        for n in filenames for prefix in ("", "server-cache/")}
            require(set(homes) == expected, "Missing or extraneous declared housing previews")
            for n in filenames:
                client = "minecraft/prefab-extension/"+n
                server = "minecraft/prefab-extension/server-cache/"+n
                payload = z.read(client)
                require(payload.startswith(b"\x1f\x8b") and payload == z.read(server),
                        "Invalid or mismatched paired housing preview: "+n)
                require(hashlib.sha256(payload).hexdigest() == homes[client] == homes[server],
                        "Housing preview digest mismatch: "+n)
            allowed.update(expected)
        require(set(n for n in names if not n.endswith("/")) == allowed, "Unexpected files in QA package")
        for name, digest in jars.items():
            require(hashlib.sha256(z.read("minecraft/mods/"+name)).hexdigest() == digest, "First-party JAR digest mismatch: "+name)
        require(z.testzip() is None, "Bad archive CRC")
    return meta

def release_or_none():
    result = subprocess.run(["gh","api",f"repos/{current_repo()}/releases/tags/{RELEASE}"],capture_output=True)
    if result.returncode:
        require(b"HTTP 404" in result.stderr, "Cannot read rolling release")
        return None
    rel = json.loads(result.stdout)
    require(rel["tag_name"] == RELEASE and rel["prerelease"] and not rel["draft"] and not rel.get("immutable",False),
            "Refusing to edit a stable, draft, immutable or unexpected release")
    return rel

def current_asset(rel):
    if rel is None: return None
    matches = [a for a in rel["assets"] if a["name"] in (FIXED, LEGACY_FIXED)]
    require(len(matches) <= 1, "Ambiguous rolling asset")
    return matches[0] if matches else None

def label_identity(asset):
    match = re.fullmatch(LABEL, asset.get("label") or "")
    require(match is not None, "Existing rolling asset lacks provenance label")
    return int(match[1]), int(match[2]), match[3]

def patch_asset(asset, name, label):
    result = api(f"releases/assets/{asset['id']}","-X","PATCH","-f","name="+name,"-f","label="+label)
    require(result["name"] == name and result["label"] == label,"Asset rename not confirmed")
    return result

def verify_fixed(run_id, attempt, snap, digest, size):
    """Verify actual public bytes, not just the result of the rename API."""
    fixed = current_asset(release_or_none())
    require(fixed is not None and fixed["name"] == FIXED
            and label_identity(fixed) == (int(run_id), int(attempt), snap)
            and fixed["state"] == "uploaded" and fixed["digest"] == "sha256:" + digest
            and fixed["size"] == size, "Fixed asset metadata mismatch")
    url = "https://github.com/" + current_repo() + "/releases/download/unstable/" + FIXED
    with tempfile.TemporaryDirectory(prefix="tmm-fixed-verify-") as tmp:
        path = Path(tmp) / FIXED
        subprocess.run(["curl", "--fail", "--silent", "--show-error", "--location",
                        "--retry", "2", "--max-time", "120", "--output", str(path), url], check=True)
        require(path.stat().st_size == size and hashlib.sha256(path.read_bytes()).hexdigest() == digest,
                "Public fixed URL bytes differ from verified artifact")
        with zipfile.ZipFile(path) as z:
            meta = json.loads(z.read("BUILD-MANIFEST.json"))
            require(meta["integration_commit"] == snap, "Public fixed URL snapshot mismatch")
    print("VERIFIED FIXED URL " + url + " sha256 " + digest)

def publish(run_id, attempt, snap, artifact, path, digest, meta):
    label = f"QA run {run_id} attempt {attempt} snapshot {snap}"
    identity = (int(run_id), int(attempt))
    rel = release_or_none()
    existing = current_asset(rel)
    if existing:
        old_identity = label_identity(existing)
        if old_identity[:2] > identity:
            print("Fixed URL points to a newer run; refusing downgrade.")
            return
        if old_identity[:2] == identity:
            verify_fixed(run_id, attempt, snap, digest, path.stat().st_size)
            return
    notes = (f"**TEST WORLDS ONLY — UNSTABLE, NOT STABLE OR CLIENT-ACCEPTED.**\n\n"
             f"Personal Windows QA preference hooks are intentionally included, but no actual saved settings or worlds.\n\n"
             f"Latest published source: [run {run_id}](https://github.com/{current_repo()}/actions/runs/{run_id}), "
             f"frozen snapshot [{snap}](https://github.com/{current_repo()}/commit/{snap}).\n\n"
             f"Prism ZIP SHA-256: \`{digest}\`.\n"
             f"Download {FIXED}; older named assets are retained. The release tag is a channel anchor, "
             "not the current pack commit; every ZIP pins its actual immutable packwiz source.\n"
             "This does not publish a stable release or certify gameplay. Scope omissions are recorded in the source QA ledger.\n")
    if rel is None:
        gh("release","create",RELEASE,"--repo",current_repo(),"--target",snap,"--prerelease","--latest=false",
           "--title",TITLE,"--notes",notes)
        rel = release_or_none()
    staged_name = f"Too-Much-Magic-Unstable-{run_id}-{attempt}.zip"
    staged_file = path.with_name(staged_name)
    path.rename(staged_file)
    matches = [a for a in rel["assets"] if a["name"] == staged_name]
    require(len(matches) <= 1, "Ambiguous staged asset")
    if not matches:
        gh("release","upload",RELEASE,str(staged_file)+"#"+label,"--repo",current_repo())
        rel = release_or_none()
        matches = [a for a in rel["assets"] if a["name"] == staged_name]
    require(len(matches) == 1, "No unique staged asset")
    staged = matches[0]
    require(staged["state"] == "uploaded" and staged["label"] == label
            and staged["digest"] == "sha256:"+digest and staged["size"] == staged_file.stat().st_size,
            "Staged asset failed integrity check; retain for review")
    existing = current_asset(rel)
    archived = None
    if existing:
        old_run, old_attempt, old_snap = label_identity(existing)
        require((old_run,old_attempt) < identity,"Newer asset appeared")
        archive_name = f"Too-Much-Magic-Unstable-{old_run}-{old_attempt}.zip"
        require(not any(a["name"] == archive_name for a in rel["assets"]), "Prior archive already exists; do not overwrite")
        archived = patch_asset(existing, archive_name, existing["label"])
    try:
        final = patch_asset(staged,FIXED,label)
        require(final["digest"] == "sha256:"+digest,"Fixed asset digest changed")
    except Exception:
        # If the server applied the rename despite a lost response, keep the new
        # verified fixed asset; otherwise restore the prior working asset name.
        cur = current_asset(release_or_none())
        if archived and cur is None:
            patch_asset(archived,existing["name"],archived["label"])
        raise
    gh("release","edit",RELEASE,"--repo",current_repo(),"--prerelease","--latest=false","--title",TITLE,"--notes",notes)
    verify_fixed(run_id, attempt, snap, digest, staged_file.stat().st_size)
    print("PUBLISHED https://github.com/"+current_repo()+"/releases/download/unstable/"+FIXED)
    print("SHA-256 "+digest)

def latest_prism_run():
    # Only canonical successful authorized launcher runs are eligible; read_run
    # independently checks success, exact smoke/package steps, tag and artifact.
    runs = api("actions/workflows/full-integration-launcher.yml/runs?branch=main&event=workflow_dispatch&status=success&per_page=100")["workflow_runs"]
    candidates = [r for r in runs if r.get("display_title","").startswith("QA Prism ")
                  and r["event"] == "workflow_dispatch" and r["head_branch"] == "main"
                  and r["status"] == "completed" and r["conclusion"] == "success"]
    require(bool(candidates), "No successful Prism launcher in reconciliation window")
    return str(max(candidates, key=lambda r: (r["id"], r["run_attempt"]))["id"])

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--check",action="store_true")
    args = parser.parse_args()
    verify_workflow_run(read_only_check=args.check)
    seed = json.loads((ROOT/"manifest/unstable-publication-seed.json").read_text())
    source_run = os.environ.get("SOURCE_RUN")
    reconcile = os.environ.get("RECONCILE_LATEST") == "1"
    require(not (source_run and reconcile), "Ambiguous publication source")
    run_id = source_run or (latest_prism_run() if reconcile else str(seed["run_id"]))
    if os.environ.get("WAIT_FOR_SOURCE") == "1":
        require(bool(source_run) and not reconcile, "Explicit publication requires a source run")
        wait_for_source(run_id)
    run, attempt, snap, artifact = read_run(run_id)
    if not source_run and not reconcile:
        require((attempt,snap,artifact["id"],artifact["digest"]) ==
                (seed["attempt"],seed["snapshot"],seed["artifact_id"],seed["digest"]), "Seed identity changed")
    if not args.check:
        existing = current_asset(release_or_none())
        if existing and label_identity(existing)[:2] > (int(run_id),attempt):
            print("Publication already newer; refusing downgrade")
            return
    with tempfile.TemporaryDirectory(prefix="tmm-unstable-") as tmp:
        path = Path(tmp)/FIXED
        digest = download(artifact,path)
        meta = validate_zip(path,snap,run_id,attempt)
        title = re.fullmatch(r"QA Prism ([0-9a-f]{40}) ([0-9a-f]{32})", run["display_title"])
        require(title is not None and title[1] == meta["baseline_sha"],
                "Artifact baseline differs from authorized launcher")
        print(f"VERIFIED run {run_id}, snapshot {snap}, artifact {artifact['id']}, {meta['pinned_mod_count']} pins, {len(meta['custom_jar_sha256'])} first-party JARs, sha256 {digest}")
        if not args.check:
            publish(run_id,attempt,snap,artifact,path,digest,meta)
        else:
            print("CHECK ONLY — no release or tag writes")
if __name__ == "__main__":
    main()

