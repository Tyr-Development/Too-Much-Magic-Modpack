#!/usr/bin/env python3
"""Assemble the disposable full-integration pack from explicitly owned source paths.

Does not blindly merge old feature branch manifests or overwrite newer quest fixes.
Run in a clean test/full-integration checkout with origin feature refs fetched.
"""
from __future__ import annotations
import hashlib
import json
import re
import subprocess
import sys
import tomllib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CONFIG = ROOT / "manifest/integration-sources.json"
RECORD = ROOT / "manifest/integration-lock.json"
# Research branches are documentation workstreams, not runtime feature heads.
# Explicit feature/fix/design/audit branches still require classification.
TRACKED_PREFIXES = ("feature/", "fix/", "design/", "audit/")
PACK_DIRS = ("config", "defaultconfigs", "kubejs", "mods", "resourcepacks")
# Native TrashSlot loads this approved client default from the instance root (#988).
# Never discover arbitrary root files, including personal options or saves.
PACK_ROOT_FILES = frozenset({"TrashSlotSaveState.default.json"})

def git(*args: str, check: bool = True) -> str:
    cp = subprocess.run(["git", *args], cwd=ROOT, capture_output=True, text=True)
    if check and cp.returncode:
        raise RuntimeError("git " + " ".join(args) + "\n" + cp.stdout + cp.stderr)
    return cp.stdout.strip()

def blob(ref: str, path: str) -> str:
    return git("show", ref + ":" + path)

def sha256(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest()

def approved_indexed_root_files(root: Path) -> list[str]:
    """Check existing index membership without writes or downloads."""
    old = tomllib.loads((root / "index.toml").read_text(encoding="utf-8"))
    if old["hash-format"] != "sha256":
        raise RuntimeError("Unexpected index hash format")
    root_files = []
    for entry in old["files"]:
        name = entry["file"]
        if name.startswith(tuple(d + "/" for d in PACK_DIRS)):
            continue
        if name not in PACK_ROOT_FILES:
            raise RuntimeError("Index contains unexpected path: " + name)
        path = root / name
        if entry.get("metafile") or not path.is_file() or path.is_symlink():
            raise RuntimeError("Invalid approved root configuration: " + name)
        root_files.append(name)
    return root_files

def refresh_packwiz_index() -> None:
    # A source-only first-party module must NEVER accidentally be shipped by packwiz.
    # Include only reviewed indexed root defaults, config, KubeJS and pinned metadata.
    paths = approved_indexed_root_files(ROOT)
    for dirname in PACK_DIRS:
        for path in (ROOT / dirname).rglob("*"):
            if not path.is_file() or path.name.startswith("."):
                continue
            if path.suffix.lower() in (".jar", ".zip", ".mrpack"):
                raise RuntimeError("Refusing to index binary distribution: " + str(path))
            paths.append(path.relative_to(ROOT).as_posix())
    entries = sorted(set(paths))
    parts = ['hash-format = "sha256"', ""]
    for name in entries:
        parts.extend(["[[files]]", 'file = "' + name + '"',
                      'hash = "' + sha256(ROOT / name) + '"'])
        if name.startswith(("mods/", "resourcepacks/")):
            if not name.endswith(".pw.toml"):
                raise RuntimeError("Invalid downloaded metadata file: " + name)
            parts.append("metafile = true")
        parts.append("")
    (ROOT / "index.toml").write_text("\n".join(parts), encoding="utf-8")
    pack = ROOT / "pack.toml"
    content = pack.read_text(encoding="utf-8")
    content, count = re.subn(r'(?m)^version = "[^"]+"$', 'version = "0.9.0-dev-integration"', content)
    if count != 1:
        raise RuntimeError("Could not find exactly one pack version")
    content, count = re.subn(r'(?m)^hash = "[0-9a-f]{64}"$', 'hash = "' + sha256(ROOT / "index.toml") + '"', content)
    if count != 1:
        raise RuntimeError("Could not replace exactly one index hash")
    pack.write_text(content, encoding="utf-8")

def file_names(ref: str, selector: str) -> list[str]:
    return git("ls-tree", "-r", "--name-only", ref, "--", selector).splitlines()

def merge_json_locales(cfg: dict) -> None:
    """Merge donor localization keys, never replace existing shared translations."""
    for stream in cfg["streams"]:
        paths = stream.get("merge_json_paths", [])
        ref = "HEAD" if stream.get("integrated_into_baseline") else stream["source_commit"]
        for name in paths:
            if not name.startswith("kubejs/assets/") or "/lang/" not in name or not name.endswith(".json"):
                raise RuntimeError("Unsafe shared localization source: " + name)
            incoming = json.loads(blob(ref, name))
            if not isinstance(incoming, dict) or any(not isinstance(k, str) or not isinstance(v, str)
                                                     for k, v in incoming.items()):
                raise RuntimeError("Invalid localization map: " + ref + ":" + name)
            destination = ROOT / name
            previous = json.loads(destination.read_text(encoding="utf-8")) if destination.exists() else {}
            if not isinstance(previous, dict):
                raise RuntimeError("Existing localization not an object: " + name)
            clashes = sorted(k for k, v in incoming.items() if k in previous and previous[k] != v)
            if clashes:
                raise RuntimeError("Conflicting localization keys in " + name + ": " + ", ".join(clashes))
            if any(k not in previous for k in incoming):
                previous.update(incoming)
                destination.parent.mkdir(parents=True, exist_ok=True)
                destination.write_text(json.dumps(previous, indent=2, ensure_ascii=False,
                                                  sort_keys=True) + "\n", encoding="utf-8")

def main() -> None:
    cfg = json.loads(CONFIG.read_text(encoding="utf-8"))
    if cfg.get("schema") != 1 or cfg.get("channel") != "integration":
        raise RuntimeError("Unknown source manifest schema/channel")
    if git("branch", "--show-current") != "test/full-integration":
        raise RuntimeError("Run only on test/full-integration")
    dirty = git("status", "--porcelain")
    if dirty:
        raise RuntimeError("Integration checkout is not clean:\n" + dirty)
    base_ref = "refs/remotes/origin/" + cfg["baseline"]
    git("rev-parse", "--verify", base_ref)
    if git("rev-parse", base_ref) != git("rev-parse", "HEAD"):
        raise RuntimeError("Integration branch advanced during run. Restart from current HEAD; never self-merge moving source.")
    # Preflight is read-only and MUST finish before the first restore/import.
    # Explicit exception reasons are required for replacing already-merged content.
    from validate_integration_sources import validate as integration_preflight
    preflight = integration_preflight(strict_overrides=True)
    if preflight["unclassified_draft_branches"]:
        print("DRAFT BRANCHES (informational; review readiness before comprehensive QA): "
              + ", ".join(preflight["unclassified_draft_branches"]))
    from integration_release_sources import effective_sources, verify_selected_path
    cfg, retired = effective_sources(cfg, ROOT)
    imported: dict[str, str] = {}
    report = []
    manifest = json.loads((ROOT / "manifest/mods.json").read_text(encoding="utf-8"))
    items = {m["id"]: m for m in manifest["mods"]}
    for stream in cfg["streams"]:
        branch = stream["branch"]
        # Never import from moving branch heads or rely on a merged/deleted PR ref.
        # Baseline-owned content is already present; no restore is necessary.
        baseline_owned = bool(stream.get("integrated_into_baseline"))
        ref = "HEAD" if baseline_owned else stream["source_commit"]
        source_sha = git("rev-parse", "--verify", ref)
        selected = []
        for selector in stream["paths"] + stream.get("optional_paths", []):
            found = file_names(ref, selector)
            if not found and selector not in stream.get("optional_paths", []):
                raise RuntimeError("Source selection missing: " + branch + " " + selector)
            for path in found:
                verify_selected_path(path, retired)
                if path in imported and imported[path] != branch:
                    raise RuntimeError("Workstream path overlap: " + path)
                if not path.startswith(("compat/", "integration/", "kubejs/", "config/", "defaultconfigs/", "mods/", "manifest/", "scripts/")):
                    raise RuntimeError("Unsafe imported source location: " + path)
                imported[path] = branch
                selected.append(path)
        selected = sorted(set(selected))
        # Never restore whole directories: removed baseline files must not be lost.
        if not baseline_owned:
            for path in selected:
                git("restore", "--source=" + ref, "--staged", "--worktree", "--", path)
        for mod_id in stream.get("manifest_mod_ids", []) + stream.get("manifest_mod_ids_if_available", []):
            donor = json.loads(blob(ref, "manifest/mods.json"))
            found = [m for m in donor["mods"] if m["id"] == mod_id]
            optional = mod_id in stream.get("manifest_mod_ids_if_available", [])
            if not found and optional and not any(p.startswith("mods/") for p in selected):
                continue  # Feature source exists, but provider pin has not been resolved upstream.
            if len(found) != 1:
                raise RuntimeError("Missing/duplicate approved manifest entry " + mod_id)
            if optional and not any(p.startswith("mods/") for p in selected):
                raise RuntimeError("Approved runtime mod exists without explicitly imported pinned metadata: " + mod_id)
            item = found[0]
            if not item["enabled_in_pack"] and not item.get("desired", False):
                raise RuntimeError("Refusing an inactive, unapproved manifest entry: " + mod_id)
            if mod_id in items and items[mod_id] != item:
                raise RuntimeError("Conflicting version/metadata for " + mod_id)
            if mod_id not in items:
                manifest["mods"].append(item)
                items[mod_id] = item
        report.append({"name": stream["name"], "branch": branch, "sha": source_sha,
                       "mode": stream["mode"], "file_count": len(selected), "files": selected,
                       "note": stream["note"],
                       **({"effective_release": stream["effective_release"]} if stream.get("effective_release") else {})})
    # Shared KubeJS lang maps are composed key-by-key, never imported as
    # a whole file from one historical feature branch.
    merge_json_locales(cfg)
    # Unified Progression is the only XP authority. Never resurrect the old backend.
    from verify_unified_progression import verify_selection
    verify_selection(ROOT, manifest)
    # The next full QA build must pin the exact Dragon Survival release alongside
    # the already-approved Comforts and Colorful Hearts; fail on missing hashes.
    # Dragon diets only work if the actual dragon JAR is installed.
    from pin_next_test_mods import activate as pin_next_test_mods
    pin_next_test_mods(ROOT, manifest)
    # Late-stage policy supersedes older donor branch resources.
    # Run after imports and exact pinning, otherwise the assembler can revive them.
    from retire_teamlapen import retire
    retire(ROOT, manifest)
    # Render original Theurgy panels before indexing resources and freezing a
    # server-tested snapshot; no binary assets are checked into source PRs.
    from build_theurgy_quest_art import main as install_theurgy_quest_art
    install_theurgy_quest_art()
    git("add", "-A", "--", "mods", "config", "defaultconfigs", "kubejs",
        "manifest/quest_chapters.json", "manifest/feature-checklist.json",
        "manifest/stone_generation_policy.json", "manifest/material-ore-audit.json",
        "scripts/validate_quests.py")
    (ROOT / "manifest/mods.json").write_text(json.dumps(manifest, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    refresh_packwiz_index()
    # Every packwiz reference must be in the GIT INDEX, not merely the CI
    # worktree. A prior Vampire's Delight build downloaded correctly in CI
    # but published a broken Prism snapshot: the generated .pw.toml was
    # referenced by index.toml and omitted from git add.
    tracked = set(git("ls-files", "--cached").splitlines())
    indexed = tomllib.loads((ROOT / "index.toml").read_text(encoding="utf-8"))
    missing = [entry["file"] for entry in indexed["files"]
               if entry["file"] not in tracked]
    if missing:
        raise RuntimeError("Packwiz references files missing from immutable Git snapshot: "
                           + ", ".join(missing))
    # Explicitly reject the old every-entity-tick KubeJS Catalyst Exchange
    # implementation. Mahou native powder remains supported; Neo Vitae dust
    # compatibility is suspended until a circle-scoped Java hook is validated.
    old_tick_bridge = ROOT / "kubejs/server_scripts/mahou_neo_vitae_catalyst_exchange.js"
    if old_tick_bridge.exists():
        raise RuntimeError("Legacy global ItemEntity tick Catalyst Exchange shim must not ship")
    if "scripts/audit_mahou_catalyst_bytecode.py" not in imported:
        raise RuntimeError("Missing targeted Mahou bytecode audit source for native fix")
    print("PASS: no KubeJS global ItemEntity Catalyst Exchange hook in client/server pack")
    mod_count = sum(m["enabled_in_pack"] for m in manifest["mods"])
    lock = {
        "schema": 1, "channel": "INTEGRATION-NOT-STABLE",
        "baseline": cfg["baseline"], "baseline_sha": git("rev-parse", base_ref),
        "workstreams": report, "covered_by_baseline": cfg["covered_by_baseline"],
        "superseded_or_non_runtime": cfg["superseded_or_non_runtime"],
        "deferred_pending_runtime": cfg.get("deferred_pending_runtime", {}),
        "pending_runtime_work": cfg["pending_runtime_work"],
        "pinned_mod_count": mod_count,
        "pack_sha256": sha256(ROOT / "pack.toml"),
        "client_tested": False, "stable_promoted": False
    }
    RECORD.write_text(json.dumps(lock, indent=2) + "\n", encoding="utf-8")
    print(json.dumps({"status": "ASSEMBLED; NOT GAMEPLAY-TESTED",
                      "workstreams": {s["name"]: s["sha"] for s in report},
                      "mods": mod_count, "lock": str(RECORD.relative_to(ROOT))}, indent=2))
if __name__ == "__main__":
    try:
        main()
    except (RuntimeError, ValueError, KeyError, OSError, subprocess.CalledProcessError) as exc:
        print("FULL INTEGRATION BLOCKED:", exc, file=sys.stderr)
        sys.exit(1)
