#!/usr/bin/env python3
"""Inventory embedded NeoForge Jar-in-Jar providers; never extract or install them.

This is diagnostic, not NeoForge JarSelector emulation. Incomplete scopes,
different versions, conflicting bytes and malformed metadata require review.
"""
from __future__ import annotations

import argparse
import hashlib
import io
import json
from pathlib import Path, PurePosixPath
import tomllib
import zipfile
from collections import defaultdict

from verify_first_party_dependency_closure import pinned_paths, manifest_main, ROOT
from download_mods import fetch_verified

MAX_DEPTH = 8
MAX_MEMBER = 128 * 1024 * 1024
MAX_TOTAL = 512 * 1024 * 1024
META = "META-INF/jarjar/metadata.json"
SIDES = {"both": ("client", "server"), "client": ("client",), "server": ("server",)}


def sha(data):
    return hashlib.sha256(data).hexdigest()


def scan(archives):
    """archives: iterable of (label, side, bytes); no filesystem extraction."""
    nodes, edges, issues = [], [], []
    def issue(owner, kind, detail):
        issues.append(dict(owner=owner, kind=kind, detail=detail))
    def visit(data, owner, side, depth, budget, parent=None):
        if depth > MAX_DEPTH or budget[0] + len(data) > MAX_TOTAL:
            issue(owner, "scan_limit", "nested depth/byte budget exceeded")
            return
        budget[0] += len(data)
        node = dict(owner=owner, parent=parent, side=side, sha256=sha(data), bytes=len(data), mods=[])
        nodes.append(node)
        try:
            with zipfile.ZipFile(io.BytesIO(data)) as z:
                names = z.namelist()
                nameset = set(names)
                locations = nameset.intersection(("META-INF/neoforge.mods.toml", "META-INF/mods.toml"))
                def read(name, cap=MAX_MEMBER):
                    if names.count(name) != 1 or z.getinfo(name).file_size > cap:
                        raise ValueError("duplicate or oversized member: " + name)
                    return z.read(name)
                # Record both metadata formats. NeoForge candidates come from
                # the NeoForge-specific declaration when present; this is an
                # inventory convention, not proof of actual loader admission.
                candidates = {}
                for location in sorted(locations):
                    try:
                        metadata = tomllib.loads(read(location, 2 * 1024 * 1024).decode())
                        mods = []
                        for mod in metadata["mods"]:
                            version = mod.get("version")
                            if version == "$" + "{file.jarVersion}":
                                version = manifest_main(read("META-INF/MANIFEST.MF", 1024 * 1024)).get("Implementation-Version")
                            mods.append(dict(id=mod["modId"], version=version))
                            if not isinstance(version, str) or "$" in version:
                                issue(owner, "unresolved_native_version", mod["modId"])
                        candidates[location] = mods
                    except (KeyError, TypeError, ValueError, UnicodeError) as exc:
                        issue(owner, "invalid_mod_metadata", dict(location=location,error=str(exc)))
                if locations:
                    node["metadata_candidates"] = candidates
                    primary = "META-INF/neoforge.mods.toml" if "META-INF/neoforge.mods.toml" in locations else "META-INF/mods.toml"
                    node["mods"] = candidates.get(primary, [])
                if len(locations) > 1 and (len(candidates) != 2 or len({json.dumps(v,sort_keys=True) for v in candidates.values()}) != 1):
                    issue(owner, "dual_metadata_requires_review", candidates)
                jar_members = {n for n in nameset if n.startswith("META-INF/jarjar/") and n.lower().endswith(".jar")}
                declared = set()
                if META in nameset:
                    try:
                        entries = json.loads(read(META, 2 * 1024 * 1024))["jars"]
                        if not isinstance(entries, list):
                            raise ValueError("jars must be a list")
                        for entry in entries:
                            try:
                                path = entry["path"]
                                if (not isinstance(path, str) or PurePosixPath(path).is_absolute() or ".." in PurePosixPath(path).parts
                                        or "\\" in path or not path.lower().endswith(".jar")
                                        or path in declared):
                                    raise ValueError("unsafe or duplicate declared path: " + str(path))
                                declared.add(path)
                                child = owner + "!/" + path
                                nested = read(path)
                                try:
                                    ident, version = entry["identifier"], entry["version"]
                                    group, artifact = ident["group"], ident["artifact"]
                                    requested, actual = version["range"], version["artifactVersion"]
                                    if not all(isinstance(x, str) and x for x in (group, artifact, requested, actual)):
                                        raise ValueError("invalid JarJar coordinate/version fields")
                                    edges.append(dict(owner=owner, child=child, side=side, coordinate=group+":"+artifact,
                                                      requested=requested, version=actual, sha256=sha(nested)))
                                except (KeyError, TypeError, ValueError) as exc:
                                    issue(owner, "invalid_jarjar_coordinate", dict(error=str(exc),entry=entry,sha256=sha(nested)))
                                visit(nested, child, side, depth+1, budget, owner)
                            except (KeyError, TypeError, ValueError, UnicodeError, RuntimeError, zipfile.BadZipFile) as exc:
                                issue(owner, "invalid_jarjar_entry", str(exc))
                    except (KeyError, TypeError, ValueError, UnicodeError, RuntimeError, zipfile.BadZipFile) as exc:
                        issue(owner, "invalid_jarjar_metadata", str(exc))
                for path in sorted(jar_members - declared):
                    issue(owner, "undeclared_nested_jar", path)
                    try:
                        visit(read(path), owner+"!/"+path, side, depth+1, budget, owner)
                    except (KeyError, ValueError, RuntimeError, zipfile.BadZipFile) as exc:
                        issue(owner, "invalid_nested_jar", str(exc))
        except (zipfile.BadZipFile, OSError, RuntimeError) as exc:
            issue(owner, "invalid_archive", str(exc))
    for label, side, data in archives:
        if side not in SIDES:
            raise ValueError("invalid installed side: " + side)
        visit(data, label, side, 0, [0])
    coordinates, native = defaultdict(list), defaultdict(list)
    for edge in edges:
        for side in SIDES[edge["side"]]:
            coordinates[(side, edge["coordinate"])].append(edge)
    for node in nodes:
        for mod in node["mods"]:
            for side in SIDES[node["side"]]:
                native[(side, mod["id"])].append(dict(owner=node["owner"], parent=node["parent"], version=mod["version"], sha256=node["sha256"]))
    shared = []
    for (side, coord), rows in sorted(coordinates.items()):
        variants = sorted({(r["version"],r["sha256"]) for r in rows})
        if len(rows) > 1:
            versions = {v for v,h in variants}
            same_version_different_bytes = len(variants) > len(versions)
            status = ("same_version_different_bytes" if same_version_different_bytes else
                      "version_selection_review" if len(variants)>1 else "identical_bytes")
            shared.append(dict(side=side, coordinate=coord, status=status, occurrences=rows))
    collisions = []
    for (side, mod), rows in sorted(native.items()):
        if len(rows) > 1:
            status = ("duplicate_top_level" if sum(r["parent"] is None for r in rows)>1 else
                      "top_level_nested_overlap" if any(r["parent"] is None for r in rows) else
                      "identical_nested_bytes" if len({r["sha256"] for r in rows})==1 else "nested_provider_selection_review")
            collisions.append(dict(side=side, mod_id=mod, status=status, occurrences=rows))
    return dict(nodes=nodes, jarjar=edges, shared_coordinates=shared, native_overlaps=collisions, issues=issues)


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--root", type=Path, default=ROOT)
    p.add_argument("--slug", action="append", default=[])
    p.add_argument("--jar", type=Path, action="append", default=[])
    p.add_argument("--mods-dir", type=Path)
    p.add_argument("--side", choices=("client","server"), default="server")
    p.add_argument("--extra", type=Path, action="append", default=[])
    p.add_argument("--output", type=Path, required=True)
    args = p.parse_args()
    if sum(bool(x) for x in (args.slug,args.jar,args.mods_dir)) != 1:
        p.error("select exact pins, local diagnostic jars, or a verified installed directory")
    failures = []
    def inputs():
        if args.slug:
            pins = pinned_paths(args.root)
            for slug in sorted(set(args.slug)):
                try:
                    pin = tomllib.loads(pins[slug].read_text())
                    data = fetch_verified(pin)
                    yield pin["filename"], pin.get("side","both"), data
                except (KeyError, ValueError, OSError) as exc:
                    failures.append(dict(slug=slug,error=str(exc)))
        elif args.mods_dir:
            from verify_qa_inventory import inventory, for_side, verify_directory
            rows = for_side(inventory(args.root), args.side, args.extra)
            verify_directory(args.mods_dir, rows)
            for row in rows:
                path = args.mods_dir / row["filename"]
                yield path.name, args.side, path.read_bytes()
        else:
            for path in args.jar:
                yield path.name, args.side, path.read_bytes()
    result = scan(inputs())
    result.update(schema=1, scope=("targeted_hash_verified_pins" if args.slug else "verified_installed_directory" if args.mods_dir else "local_unverified_diagnostic"),
                  requested=sorted(set(args.slug)), fetch_failures=failures,
                  limit="Inventory only; does not select Maven versions or prove native loader closure.")
    args.output.write_text(json.dumps(result, indent=2, sort_keys=True)+"\n")
    print("JarJar inventory: %d archives, %d declarations, %d shared coordinates, %d native overlaps, %d diagnostics, %d retrieval failures" %
          tuple(len(result[k]) for k in ("nodes","jarjar","shared_coordinates","native_overlaps","issues","fetch_failures")))
    if failures:
        raise SystemExit(1)


if __name__ == "__main__":
    main()
