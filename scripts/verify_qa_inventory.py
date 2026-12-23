#!/usr/bin/env python3
"""Independently approved QA target, indexed metadata and actual installed bytes.
No network, assembly, launch or package creation.
"""
import argparse
import hashlib
import json
import re
import tomllib
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ALGORITHMS = {"sha1": 40, "sha256": 64, "sha512": 128}


def read_json(path):
    return json.loads(path.read_text(encoding="utf-8"))


def digest(path, algorithm):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, algorithm).hexdigest()


def inventory(root=ROOT):
    pack = tomllib.loads((root / "pack.toml").read_text(encoding="utf-8"))
    index_path = root / "index.toml"
    if pack["index"]["file"] != "index.toml" or pack["index"]["hash-format"] != "sha256" or digest(index_path, "sha256") != pack["index"]["hash"]:
        raise ValueError("Packwiz index hash mismatch")
    index = tomllib.loads(index_path.read_text(encoding="utf-8"))
    if index["hash-format"] != "sha256":
        raise ValueError("Unexpected index hash algorithm")
    rows = read_json(root / "manifest/mods.json")["mods"]
    enabled = {m.get("packwiz_slug", m["id"]): m["id"] for m in rows if m["enabled_in_pack"]}
    if len(enabled) != sum(m["enabled_in_pack"] for m in rows):
        raise ValueError("Duplicate enabled slug")
    seen, names, result = set(), set(), []
    for item in index["files"]:
        path = item["file"]
        if path.startswith("resourcepacks/"):
            # Client-only ZIP metafiles are downloaded by Packwiz but are not
            # NeoForge JARs or members of the manifest/mods.json roster.
            if not item.get("metafile") or not path.endswith(".pw.toml"):
                raise ValueError("Unexpected resource pack metadata: " + path)
            continue
        if not path.startswith("mods/") and not item.get("metafile"):
            continue
        match = re.fullmatch(r"mods/([a-zA-Z0-9_.-]+)\.pw\.toml", path)
        if not match or not item.get("metafile"):
            raise ValueError("Unexpected mod metadata path: " + path)
        slug = match[1]
        if slug in seen or slug not in enabled:
            raise ValueError("Duplicate or undeclared mod pin: " + slug)
        seen.add(slug)
        pin_path = root / path
        if not pin_path.is_file() or digest(pin_path, "sha256") != item["hash"]:
            raise ValueError("Missing or stale metadata: " + path)
        pin = tomllib.loads(pin_path.read_text(encoding="utf-8"))
        filename, side = pin["filename"], pin.get("side", "both")
        if not re.fullmatch(r"[^/\\:\r\n]+\.jar", filename, re.I) or filename.casefold() in names:
            raise ValueError("Unsafe or duplicate JAR filename: " + filename)
        names.add(filename.casefold())
        algorithm, hash_value = pin["download"]["hash-format"], pin["download"]["hash"].lower()
        if side not in {"both", "client", "server"} or algorithm not in ALGORITHMS or not re.fullmatch(r"[0-9a-f]{%d}" % ALGORITHMS[algorithm], hash_value):
            raise ValueError("Invalid side or hash: " + slug)
        result.append({"mod_id": enabled[slug], "filename": filename, "side": side,
                       "algorithm": algorithm, "hash": hash_value})
    if seen != set(enabled):
        raise ValueError("Enabled manifest mod missing indexed pin: " + ", ".join(sorted(set(enabled) - seen)))
    return sorted(result, key=lambda row: row["filename"].casefold())


def verify_utilities_defaults(root, modules):
    """Source configuration parity for selected standalone Utilities.

    Ordinary CI reports a held cutover. Strict QA refuses active duplicate
    legacy Economy ownership before authorized assembly.
    """
    # Repository identity is checked by release_pins. Never skip config checks after a transfer.
    util = next((m for m in modules if m.get("mod_id") == "tmm_safe_spawn"
                 and m.get("release")), None)
    if not util:
        return []
    expected_flags = ["charmRecipe","charmRepair","evilcraftCapture","reliquaryCapture","goetySoulAbsorber","storageSafety","flaskProtection","qshopRegistryCodec"]
    if util["release"]["tag"] not in {"v0.1.1-dev", "v0.1.2-dev", "v0.1.3-dev"}:
        expected_flags.append("inventoryBookFix")
    # The independently approved QA target owns the temporary feature toggle.
    # Absent override retains the normal enabled policy; reject invalid values.
    spawn_enabled = read_json(root / "manifest/next-qa-target.json").get("safe_spawn_enabled", True)
    if type(spawn_enabled) is not bool:
        raise ValueError("Invalid approved Safe Spawn toggle")
    expected_spawn = {
        "enabled": spawn_enabled, "exclusions": ["minecraft:frozen_ocean=1500", "minecraft:deep_frozen_ocean=1500"],
        "searchRadius": 10000, "candidateStep": 256, "maxTileProbes": 8000000,
        "maxNoiseSamples": 60000000, "maxCachedColumns": 700000, "maxTerrainCandidates": 32,
        "optimizedFrozenOceans": True, "strict": False,
    }
    # The new released Safe Spawn contract adds explicit bounded surface search.
    # Preserve the historical pre-deadline config for old release fixtures only.
    if util["release"]["tag"] not in {"v0.1.1-dev", "v0.1.2-dev"}:
        expected_spawn.update(maxSearchMillis=60000, searchUnderground=False)
    common = "config/tyr-utilities-compatibility.toml"
    server = "defaultconfigs/tmm-safe-spawn-server.toml"
    tags = ["kubejs/data/apothic_spawners/tags/entity_type/blacklisted_from_spawners.json","kubejs/data/ars_elemental/tags/item/blacklist_bag_item.json","kubejs/data/tmm/tags/entity_type/capture_blacklist.json","kubejs/data/tmm/tags/entity_type/replication_blacklist.json","kubejs/data/tmm/tags/item/non_nestable_embedded_containers.json","kubejs/data/tmm/tags/item/reference_backed_storage.json"]
    global_server = "config/tmm-safe-spawn-server.toml"
    files = [common, server, global_server, *tags]
    index = tomllib.loads((root / "index.toml").read_text(encoding="utf-8"))
    for name in files:
        rows = [row for row in index["files"] if row["file"] == name]
        path = root / name
        if len(rows) != 1 or rows[0].get("metafile") or not path.is_file() or digest(path, "sha256") != rows[0]["hash"]:
            raise ValueError("Missing/stale Utilities pack resource: " + name)
    flags = tomllib.loads((root / common).read_text(encoding="utf-8"))
    if "vanilla-backport" in read_json(root / "manifest/next-qa-target.json").get("required_mod_ids", []):
        expected_flags.append("disableBackportPearlTickets")
    if set(flags) != set(expected_flags) or any(flags[k] is not True for k in expected_flags):
        raise ValueError("Utilities compatibility defaults do not preserve approved features")
    spawn = tomllib.loads((root / server).read_text(encoding="utf-8"))
    if spawn != expected_spawn or tomllib.loads((root / global_server).read_text(encoding="utf-8")) != expected_spawn:
        raise ValueError("Safe Spawn defaults differ from approved policy")
    for name in tags:
        data = read_json(root / name)
        if data.get("replace") is not False or not isinstance(data.get("values"), list) or not data["values"]:
            raise ValueError("Invalid additive Utilities tag: " + name)
    if any(m.get("mod_id") == "tmm_economy" and not m.get("release") for m in modules):
        return ["Utilities compatibility enabled while embedded Economy remains selected; retire overlapping hooks first"]
    return []


def scheduled_report(target, rows, modules, previous=None):
    """Keep owner selections independent of the currently installable roster."""
    schedule = target.get("scheduled_mods")
    if not isinstance(schedule, dict):
        raise ValueError("Missing scheduled_mods in next QA target")
    if previous is not None:
        for mid, old in previous.get("scheduled_mods", {}).items():
            if mid not in schedule and old["status"] in {"pending", "blocked"}:
                raise ValueError(f"Unresolved selection removed: {mid}. Record its disposition first.")

    pins = {row["mod_id"]: row for row in rows}
    for module in modules:
        if release := module.get("release"):
            pins[module["mod_id"]] = dict(filename=release["filename"], side="both",
                                          hash=release["sha256"])
    required = set(target["required_mod_ids"]) | set(target["required_first_party_mod_ids"])
    result = {"included": [], "owner-deferred": [], "holds": []}
    for mid, item in schedule.items():
        if (not re.fullmatch(r"[a-z0-9][a-z0-9_.-]*", mid) or not isinstance(item, dict)
                or type(item.get("issue")) is not int or item["issue"] <= 0
                or any(not isinstance(item.get(k), str) or not item[k].strip()
                       for k in ("owner", "reason"))
                or item.get("side") not in {"both", "server", "client"}):
            raise ValueError(f"Invalid scheduled mod or missing owner, issue, reason or side: {mid}")
        dependencies = item.get("requires", [])
        if not isinstance(dependencies, list) or any(
                not isinstance(dep, str) or not dep or dep == mid for dep in dependencies):
            raise ValueError(f"Invalid scheduled dependencies: {mid}")
        state = item.get("status")
        label = f"{mid} (#{item['issue']}, {item['owner']})"
        if state in {"pending", "blocked"}:
            result["holds"].append(f"{label} {state}: {item['reason']}")
            continue
        if state not in {"included", "owner-deferred"}:
            raise ValueError(f"Unknown scheduled disposition: {mid}")
        # Reviewers verify the decision or technical sign-off at this permalink.
        if not re.fullmatch(r"https://github\.com/Tyr-Development/Too-Much-Magic-Modpack/"
                            r"issues/[1-9][0-9]*#issuecomment-[1-9][0-9]*", str(item.get("evidence", ""))):
            raise ValueError(f"Missing {state} evidence for {mid}")
        pin = pins.get(mid)
        if state == "owner-deferred":
            if pin and pin["filename"] != item.get("supersedes"):
                raise ValueError(f"Owner-deferred mod is active: {mid}")
        else:
            if (mid not in required or not pin or pin["filename"] == item.get("supersedes")
                    or any(pin[k] != item.get(k) for k in ("filename", "side", "hash"))):
                raise ValueError(f"Scheduled pin missing or mismatched: {mid}")
            for dependency in dependencies:
                if (dependency not in required or dependency not in pins
                        or pins[dependency]["side"] not in {"both", pin["side"]}):
                    raise ValueError(f"{mid} requires {dependency}")
            replaced = item.get("replaces")
            if replaced in pins or replaced in required:
                raise ValueError(f"{mid} must replace {replaced}")
        result[state].append(f"{label} {item['reason']} {item['evidence']}")
    return result


def target_report(root=ROOT, strict=False, previous=None, *, strict_pins=False):
    rows = inventory(root)
    target = read_json(root / "manifest/next-qa-target.json")
    required = target["required_mod_ids"]
    if target["schema"] != 1 or not required or len(required) != len(set(required)):
        raise ValueError("Invalid independently approved QA target")
    declared = {m["id"]: m for m in read_json(root / "manifest/mods.json")["mods"]}
    if any(mid not in declared or not declared[mid].get("desired") for mid in required):
        raise ValueError("Target includes undeclared/unapproved mod")
    active = {x["mod_id"] for x in rows}
    required_modules = set(target["required_first_party_mod_ids"])
    modules = read_json(root / "manifest/first-party-runtime.json")["modules"]
    actual_modules = {m["mod_id"] for m in modules}
    utilities_holds = verify_utilities_defaults(root, modules)
    report = {"target": len(required), "pinned": len(active), "missing": sorted(set(required) - active),
              "unreviewed_additions": sorted(active - set(required)),
              "missing_first_party": sorted(required_modules - actual_modules),
              "unreviewed_first_party": sorted(actual_modules - required_modules)}
    scheduled = scheduled_report(target, rows, modules, previous)
    report["scheduled_mods"] = scheduled
    if utilities_holds:
        report["utilities_cutover_holds"] = utilities_holds
    pins_ready = not (utilities_holds or any(
        report[k] for k in ("missing", "unreviewed_additions", "missing_first_party", "unreviewed_first_party")))
    report["ready"] = pins_ready and not scheduled["holds"]
    print(json.dumps(report, indent=2))
    if strict and scheduled["holds"]:
        raise ValueError("Scheduled mods unresolved: " + " | ".join(scheduled["holds"]))
    if (strict or strict_pins) and utilities_holds:
        raise ValueError("Utilities cutover blocked: " + "; ".join(utilities_holds))
    if (strict or strict_pins) and not pins_ready:
        raise ValueError("QA inclusion target incomplete; reconcile pins/dependencies or record explicit owner scope change")
    return report


def for_side(rows, side, extras=()):
    result = [dict(row) for row in rows if row["side"] in ("both", side)]
    for path in extras:
        path = Path(path)
        result.append({"mod_id": "first-party", "filename": path.name, "side": "both",
                       "algorithm": "sha256", "hash": digest(path, "sha256")})
    if len({x["filename"].casefold() for x in result}) != len(result):
        raise ValueError("Duplicate selected JAR filename")
    return sorted(result, key=lambda x: x["filename"].casefold())


def verify_unique_native_ids(paths):
    """Reject duplicate top-level native mod providers, not shared embedded libraries.

    Jar-in-jar containers may legitimately have no top-level mod declaration.
    Report these and nested archive owners for explicit loader/closure review.
    NeoForge 1.21.1's JarModsDotTomlModFileReader reads neoforge.mods.toml,
    not a leftover Forge mods.toml. Keep the legacy-only conservative audit
    distinct from the selected NeoForge metadata; loader closure is separate.
    """
    owners, containers, nested = {}, [], []
    dual_metadata, legacy_only = [], []
    for path in sorted(paths, key=lambda p: p.name.casefold()):
        if not zipfile.is_zipfile(path):
            raise ValueError("Installed artifact is not a JAR: " + path.name)
        with zipfile.ZipFile(path) as jar:
            names = jar.namelist()
            locations = [n for n in ("META-INF/neoforge.mods.toml", "META-INF/mods.toml") if n in names]
            if any(n.startswith("META-INF/jarjar/") and n.endswith(".jar") for n in names):
                nested.append(path.name)
            if not locations:
                containers.append(path.name)
                continue
            # Duplicate ZIP members at either descriptor path remain unsafe.
            if any(names.count(location) != 1 for location in locations):
                raise ValueError("Ambiguous native metadata: " + path.name)
            # locations is ordered by NeoForge precedence, like audit_nested_jars.
            # Do not parse/merge the legacy descriptor when NeoForge is present;
            # a valid legacy descriptor must never mask a broken active one.
            selected = locations[0]
            if len(locations) == 2:
                dual_metadata.append(path.name)
            elif selected == "META-INF/mods.toml":
                legacy_only.append(path.name)
            if jar.getinfo(selected).file_size > 2 * 1024 * 1024:
                raise ValueError("Oversized native metadata: " + path.name)
            info = tomllib.loads(jar.read(selected).decode("utf-8"))
            mods = info.get("mods")
            if not isinstance(mods, list) or not mods:
                raise ValueError("No native mod identities in declared metadata: " + path.name)
            for row in mods:
                mod_id = row.get("modId")
                if not isinstance(mod_id, str) or not re.fullmatch(r"[a-z][a-z0-9_]*", mod_id):
                    raise ValueError("Invalid native mod identity: " + path.name)
                if mod_id in owners:
                    raise ValueError(f"Duplicate native mod provider {mod_id}: {owners[mod_id]} and {path.name}")
                owners[mod_id] = path.name
    print("PASS: unique top-level native mod IDs (%d)" % len(owners))
    result = {"native_ids": owners, "no_top_level_metadata": containers,
              "nested_archive_owners": nested, "dual_metadata_neoforge_selected": dual_metadata,
              "legacy_only_metadata_audit": legacy_only}
    print("NATIVE_INVENTORY " + json.dumps(result, sort_keys=True))
    return result


def verify_directory(directory, rows):
    expected = {x["filename"]: x for x in rows}
    if len(expected) != len(rows) or not expected:
        raise ValueError("Empty or duplicate expected inventory")
    actual = {p.name: p for p in directory.iterdir() if p.is_file() and p.suffix.lower() == ".jar"}
    if set(actual) != set(expected):
        raise ValueError("Installed JAR inventory mismatch: missing=%s unexpected=%s" %
                         (sorted(set(expected) - set(actual)), sorted(set(actual) - set(expected))))
    for name, row in expected.items():
        if digest(actual[name], row["algorithm"]) != row["hash"]:
            raise ValueError("Installed JAR bytes differ: " + name)
    verify_unique_native_ids(actual.values())
    print("PASS: exact installed JAR inventory and hashes (%d)" % len(expected))


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--root", type=Path, default=ROOT)
    checks = p.add_mutually_exclusive_group()
    checks.add_argument("--strict-target", action="store_true", help="Require pins and full build clearance")
    checks.add_argument("--strict-pins", action="store_true", help="Source CI only. Enforce active pins and report pending intake")
    p.add_argument("--previous-target", type=Path, help="PR base target for outstanding selection checks")
    p.add_argument("--readiness-output", type=Path, help="Append a boolean ready step output")
    p.add_argument("--mods-dir", type=Path)
    p.add_argument("--side", choices=("server", "client"), default="server")
    p.add_argument("--extra", type=Path, action="append", default=[])
    args = p.parse_args()
    report = target_report(args.root, args.strict_target,
                           read_json(args.previous_target) if args.previous_target else None,
                           strict_pins=args.strict_pins)
    if args.readiness_output:
        with args.readiness_output.open("a", encoding="utf-8") as output:
            print("ready=" + str(report["ready"]).lower(), file=output)
    if args.mods_dir is not None:
        verify_directory(args.mods_dir, for_side(inventory(args.root), args.side, args.extra))


if __name__ == "__main__":
    main()
