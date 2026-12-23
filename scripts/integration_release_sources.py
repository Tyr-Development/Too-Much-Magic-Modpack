"""Shared integration preflight/assembler release source-selection policy.

Frozen donor selectors remain provenance. Only a reviewed runtime release
selection changes effective selectors; no source deletion or restore here.
"""
from copy import deepcopy
from pathlib import Path
from first_party_runtime import release_pins
from verify_extracted_products import mode, verify_receipts
from verify_safe_spawn_release import verify_receipt

RULES = {
    "worldgen-safe-spawn": {
        "mod_id": "tmm_safe_spawn",
        "legacy_selector": "compat/worldgen/",
        "release_paths": [
            "compat/tyr-utilities/"
        ]
    },
    "standalone-monk-hunter-progression": {
        "mod_id": "tyr_progression",
        "legacy_selector": "compat/progression/",
        "release_paths": []
    },
    "jawr-native-transformation-bridge": {
        "mod_id": "tyr_progression",
        "legacy_selector": "compat/transformations/",
        "release_paths": []
    },
    "economy-native-module": {
        "mod_id": "tmm_economy",
        "legacy_selector": "compat/economy/",
        "release_paths": []
    }
}
REPOS = {"tmm_safe_spawn":"Tyr-Development/Tyr-Utilities",
         "tyr_progression":"heatwaveqc/Tyr-Progression",
         "tmm_economy":"heatwaveqc/Tyr-Economy"}

def retired_path(path, retired):
    return any(path == prefix.rstrip("/") or path.startswith(prefix) for prefix in retired)

def effective_sources(cfg, root):
    result = deepcopy(cfg)
    # Older synthetic manifests and unrelated branches have no transition
    # declarations. They keep original semantics unless a relevant release
    # is selected, in which case the migration rules are mandatory.
    runtime = root / "manifest/first-party-runtime.json"
    pins = release_pins(root) if runtime.is_file() else {}
    relevant = set(REPOS) & pins.keys()
    if relevant & {"tmm_economy","tyr_progression"}:
        mode(root)
        verify_receipts(root)
    if "tmm_safe_spawn" in relevant:
        pin = pins["tmm_safe_spawn"]
        if pin["repository"] != REPOS["tmm_safe_spawn"]:
            raise ValueError("Unexpected Safe Spawn release owner")
        verify_receipt(root,pin)
    streams = {s["name"]:s for s in result["streams"]}
    retired = []
    for name,rule in RULES.items():
        row = streams.get(name)
        active = rule["mod_id"] in relevant
        if row is None:
            if active:
                raise ValueError("Missing historical source transition: "+name)
            continue
        declaration = row.get("release_transition")
        if declaration is None and not active:
            continue
        if declaration != rule or not row.get("integrated_into_baseline") or row.get("branch")!="test/full-integration":
            raise ValueError("Unreviewed integration release transition: "+name)
        old = rule["legacy_selector"]
        if row.get("paths",[]).count(old)!=1 or old in row.get("optional_paths",[]):
            raise ValueError("Missing or duplicate legacy selector: "+name)
        if active:
            pin = pins[rule["mod_id"]]
            if pin["repository"]!=REPOS[rule["mod_id"]]:
                raise ValueError("Unexpected extracted product owner: "+name)
            row["paths"] = [p for p in row["paths"] if p!=old] + rule["release_paths"]
            row["mode"] = "pinned-upstream-release-provenance"
            row["effective_release"] = dict(mod_id=rule["mod_id"], **pin)
            retired.append(old)
    for row in result["streams"]:
        for path in row.get("paths",[])+row.get("optional_paths",[])+row.get("merge_json_paths",[]):
            if retired_path(path,retired):
                raise ValueError("Stream attempts to select retired donor path: "+row["name"]+" "+path)
    return result,tuple(retired)

def verify_selected_path(path, retired):
    if retired_path(path,retired):
        raise ValueError("Stream resolves to retired donor path: "+path)
