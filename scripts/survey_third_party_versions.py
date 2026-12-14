#!/usr/bin/env python3
"""Read-only TMM provider discovery. Never changes pins, downloads JARs or boots.
Provider-advertised hashes are not binary verification. Missing evidence is a hold.
Run from an exact checkout with Python 3.11+; CURSEFORGE_API_KEY is optional.
"""
from __future__ import annotations

import argparse
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import time
import tomllib
from urllib.error import HTTPError, URLError
from urllib.parse import quote, urlencode
from urllib.request import HTTPRedirectHandler, Request, build_opener

from verify_first_party_dependency_closure import pinned_paths, PROVIDERS

ROOT = Path(__file__).resolve().parents[1]
MR = "https://api.modrinth.com/v2"
CF = "https://api.curseforge.com/v1"
MAX_RESPONSE = 16 * 1024 * 1024


class SurveyError(ValueError):
    pass


class NoRedirect(HTTPRedirectHandler):
    # In particular, never forward the CurseForge credential to another host.
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


def metadata(url, key=None):
    if not (url.startswith(MR + "/") or url.startswith(CF + "/")):
        raise SurveyError("unapproved metadata endpoint")
    headers = {"User-Agent": "heatwaveqc/TMM-provider-survey/1.0",
               "Accept": "application/json"}
    if url.startswith(CF + "/"):
        if not key:
            raise SurveyError("CurseForge API credential absent")
        headers["x-api-key"] = key
    for attempt in range(2):
        try:
            with build_opener(NoRedirect()).open(Request(url, headers=headers), timeout=12) as f:
                raw = f.read(MAX_RESPONSE + 1)
                if len(raw) > MAX_RESPONSE:
                    raise SurveyError("metadata response exceeds limit")
                return json.loads(raw)
        except HTTPError as exc:
            if attempt == 0 and (exc.code == 429 or 500 <= exc.code < 600):
                time.sleep(2)
                continue
            raise SurveyError("provider HTTP " + str(exc.code)) from None
        except (URLError, TimeoutError, OSError):
            raise SurveyError("provider network unavailable") from None
        except (ValueError, UnicodeError):
            raise SurveyError("invalid or oversized provider response") from None
    raise SurveyError("metadata retry exhausted")


def valid_hash(algorithm, value):
    return (algorithm in {"sha1", "sha256", "sha512"} and isinstance(value, str)
            and re.fullmatch(r"[0-9a-fA-F]+", value) is not None
            and len(value) == hashlib.new(algorithm).digest_size * 2)


def safe_jar(name):
    return (isinstance(name, str) and name.endswith(".jar") and name == Path(name).name
            and "\\" not in name and not any(ord(c) < 32 for c in name))


def inventory(root):
    pack = tomllib.loads((root / "pack.toml").read_text(encoding="utf-8"))
    if pack["versions"].get("minecraft") != "1.21.1" or "neoforge" not in pack["versions"]:
        raise SurveyError("unexpected Minecraft/NeoForge target")
    result = []
    for slug, path in sorted(pinned_paths(root).items()):
        p = tomllib.loads(path.read_text(encoding="utf-8"))
        d = p["download"]
        alg, value = d["hash-format"], d["hash"]
        if not safe_jar(p["filename"]) or not valid_hash(alg, value):
            raise SurveyError("invalid pinned artifact: " + slug)
        side = p.get("side", "both")
        if side not in {"both", "client", "server"}:
            raise SurveyError("invalid pinned side: " + slug)
        updates = p.get("update", {})
        ids = {}
        if "modrinth" in updates:
            m = updates["modrinth"]
            ids["modrinth"] = {"project": str(m["mod-id"]), "version": str(m["version"])}
        if "curseforge" in updates:
            c = updates["curseforge"]
            ids["curseforge"] = {"project": str(c["project-id"]), "version": str(c["file-id"])}
        result.append({"slug": slug, "name": p["name"], "side": side,
                       "filename": p["filename"], "hash_algorithm": alg, "hash": value.lower(),
                       "identities": ids, "origin": d.get("url", d.get("mode"))})
    if not result or len({x["filename"] for x in result}) != len(result):
        raise SurveyError("empty roster or duplicate pinned filename")
    return pack["versions"], result


def moment(value):
    return datetime.fromisoformat(value.replace("Z", "+00:00"))


def file_row(provider, project, version, filename, hashes, channel, published,
             dependencies, compatible, version_number, size, url=None):
    if not safe_jar(filename):
        raise SurveyError("provider artifact is not a safe JAR filename")
    hashes = {k: v.lower() for k, v in hashes.items() if valid_hash(k, v)}
    if not hashes:
        raise SurveyError("provider has no usable advertised hash")
    if not isinstance(size, int) or size <= 0:
        raise SurveyError("provider has no positive artifact size")
    moment(published)
    return {"provider": provider, "project": str(project), "version": str(version),
            "version_number": str(version_number), "filename": filename, "hashes": hashes,
            "channel": channel, "published": published, "dependencies": dependencies,
            "compatible": compatible, "size": size, "url": url}


def mr_version(v, mc, *, pinned_filename=None):
    files = [f for f in v["files"] if safe_jar(f.get("filename"))]
    if pinned_filename is not None:
        files = [f for f in files if f["filename"] == pinned_filename]
    else:
        files = [f for f in files if f.get("primary") is True]
    if len(files) != 1:
        raise SurveyError("ambiguous or missing Modrinth JAR")
    f = files[0]
    deps = [{"project": d.get("project_id"), "version": d.get("version_id"),
             "kind": d.get("dependency_type"), "filename": d.get("file_name")}
            for d in v["dependencies"]]
    return file_row("modrinth", v["project_id"], v["id"], f["filename"], f["hashes"],
                    v["version_type"], v["date_published"], deps,
                    mc in v["game_versions"] and "neoforge" in v["loaders"],
                    v["version_number"], f["size"], f.get("url"))


def cf_version(v, mc):
    kinds = {1: "embedded", 2: "optional", 3: "required", 4: "tool",
             5: "incompatible", 6: "include"}
    deps = [{"project": str(d["modId"]), "version": None,
             "kind": kinds.get(d["relationType"], "unknown")} for d in v["dependencies"]]
    hashes = {"sha1": x["value"] for x in v["hashes"] if x["algo"] == 1}
    return file_row("curseforge", v["modId"], v["id"], v["fileName"], hashes,
                    {1: "release", 2: "beta", 3: "alpha"}.get(v["releaseType"], "unknown"),
                    v["fileDate"], deps,
                    mc in v["gameVersions"] and "NeoForge" in v["gameVersions"],
                    v["displayName"], v["fileLength"], v.get("downloadUrl"))


def require_identity(current, pin, provider, identity):
    if (current["provider"] != provider or current["project"] != identity["project"]
            or current["version"] != identity["version"]
            or current["filename"] != pin["filename"]
            or current["hashes"].get(pin["hash_algorithm"]) != pin["hash"]):
        raise SurveyError("provider baseline identity or advertised hash differs from lock")


def select_candidate(current, releases):
    # Publication ordering, not guessed semantic version ordering. Stable only.
    # A pre-release baseline requires an explicit channel decision.
    if current["channel"] != "release":
        return None, "held_prerelease_baseline"
    choices = [v for v in releases if v["provider"] == current["provider"]
               and v["project"] == current["project"] and v["version"] != current["version"]
               and v["compatible"] and v["channel"] == "release"
               and moment(v["published"]) > moment(current["published"])]
    if not choices:
        return None, "no_newer_stable_metadata"
    newest = max(moment(v["published"]) for v in choices)
    matches = [v for v in choices if moment(v["published"]) == newest]
    if len({v["version"] for v in matches}) != 1:
        raise SurveyError("ambiguous same-date candidate")
    return matches[0], "candidate_metadata_only"


def discover(pin, target, key, get=metadata):
    row = dict(pin, status="held_no_provider_identity", current=None, candidate=None,
               evidence=[], dependency_holds=[])
    identities = pin["identities"]
    if len(identities) != 1:
        if identities:
            row["status"] = "held_multiple_provider_identities"
        return row
    provider, identity = next(iter(identities.items()))
    project, version = (quote(identity[k], safe="") for k in ("project", "version"))
    mc = target["minecraft"]
    try:
        if provider == "modrinth":
            current = mr_version(get(MR + "/version/" + version), mc,
                                 pinned_filename=pin["filename"])
            info = get(MR + "/project/" + project)
            if str(info["id"]) != identity["project"]:
                raise SurveyError("Modrinth project identity mismatch")
            required_sides = ("client", "server") if pin["side"] == "both" else (pin["side"],)
            sides = {side: info.get(side + "_side") for side in required_sides}
            row["evidence"].append({"project_sides": sides})
            if any(value not in {"required", "optional"} for value in sides.values()):
                raise SurveyError("Modrinth project side unsupported or unknown")
            query = urlencode({"loaders": json.dumps(["neoforge"]),
                               "game_versions": json.dumps([mc])})
            raw = get(MR + "/project/" + project + "/version?" + query)
            releases = [mr_version(v, mc) for v in raw
                        if v["version_type"] == "release" and
                        mc in v["game_versions"] and "neoforge" in v["loaders"]]
        else:
            if not key:
                raise SurveyError("CurseForge API credential absent")
            current = cf_version(get(CF + "/mods/" + project + "/files/" + version, key)["data"], mc)
            releases = []
            index = 0
            for _ in range(20):
                query = urlencode({"gameVersion": mc, "modLoaderType": 6,
                                   "pageSize": 50, "index": index})
                page = get(CF + "/mods/" + project + "/files?" + query, key)
                p = page["pagination"]
                data = page["data"]
                if p["index"] != index or p["resultCount"] != len(data):
                    raise SurveyError("CurseForge inconsistent pagination")
                releases.extend(cf_version(v, mc) for v in data if v["releaseType"] == 1)
                index += len(data)
                if index >= p["totalCount"]:
                    break
                if not data:
                    raise SurveyError("CurseForge incomplete pagination")
            else:
                raise SurveyError("CurseForge pagination bound reached")
            row["evidence"].append("CurseForge side metadata is not sufficient; verify JAR sides separately")
        require_identity(current, pin, provider, identity)
        row["current"] = current
        if not current["compatible"]:
            row["status"] = "held_baseline_target_metadata"
            return row
        row["candidate"], row["status"] = select_candidate(current, releases)
    except SurveyError as exc:
        row["status"] = "lookup_failed"
        row["evidence"].append(str(exc))
    except (KeyError, TypeError, ValueError, AttributeError):
        row["status"] = "lookup_failed"
        row["evidence"].append("missing or malformed provider fields")
    return row


def dependency_closure(rows):
    # All pins accounted for. Resolve only declared identities, never infer that
    # same-name mods on different providers represent the same project.
    by_project = {}
    by_version = {}
    for row in rows:
        for provider, ident in row["identities"].items():
            by_project.setdefault((provider, ident["project"]), []).append(row)
            by_version.setdefault((provider, ident["version"]), []).append(row)
        v = row["candidate"]
        if v is not None:
            by_version.setdefault((v["provider"], v["version"]), []).append(row)
    edges, holds = [], []
    for row in rows:
        v = row["candidate"] or row["current"]
        if v is None:
            continue
        for dep in v["dependencies"]:
            kind = dep["kind"]
            key = (v["provider"], str(dep["project"]))
            targets = by_project.get(key, []) if dep["project"] is not None else by_version.get(
                (v["provider"], str(dep.get("version"))), [])
            target = targets[0] if len(targets) == 1 else None
            selected = (target["candidate"] or target["current"]) if target else None
            outcome = "review_non_required"
            if kind in {"required", "include", "optional", "incompatible"}:
                if kind == "incompatible":
                    outcome = "incompatible_present" if targets else "incompatible_not_identified"
                elif target is None:
                    outcome = ("unresolved_required_identity" if kind in {"required", "include"}
                               else "optional_not_identified")
                elif selected is None:
                    outcome = "dependency_metadata_unknown"
                elif dep.get("version") and selected["version"] != str(dep["version"]):
                    outcome = "required_exact_version_mismatch" if kind == "required" else "version_mismatch"
                elif (row["side"] == "both" and target["side"] != "both" or
                      row["side"] != "both" and target["side"] not in {"both", row["side"]}):
                    outcome = "dependency_side_mismatch"
                else:
                    outcome = "declared_identity_present"
            elif kind not in {"embedded", "tool"}:
                outcome = "unknown_dependency_relation"
            edge = {"consumer": row["slug"], "provider": v["provider"],
                    "dependency": dep, "selected_slug": target["slug"] if target else None,
                    "outcome": outcome}
            edges.append(edge)
            if outcome in {"incompatible_present", "unresolved_required_identity",
                           "dependency_metadata_unknown", "required_exact_version_mismatch",
                           "version_mismatch", "dependency_side_mismatch", "unknown_dependency_relation"}:
                holds.append(edge)
                row["dependency_holds"].append(edge)
    # Propagate required-edge holds to every consumer in the proposed graph.
    blocked = {r["slug"] for r in rows if r["dependency_holds"] or
               r["status"] in {"lookup_failed", "held_no_provider_identity",
                               "held_multiple_provider_identities", "held_baseline_target_metadata"}}
    changed = True
    while changed:
        changed = False
        for edge in edges:
            if (edge["dependency"]["kind"] in {"required", "include"} and
                    edge["selected_slug"] in blocked and edge["consumer"] not in blocked):
                blocked.add(edge["consumer"])
                changed = True
    for row in rows:
        if row["candidate"] and row["slug"] in blocked:
            row["status"] = "candidate_dependency_hold"
    return {"edges": edges, "direct_holds": holds, "transitive_blocked_slugs": sorted(blocked),
            "native_maven_ranges_and_cross_provider_aliases": "not verified"}


def first_party_impacts(root, rows):
    """Local donor evidence only; published consumers require exact standalone source review."""
    doc = json.loads((root / "manifest/first-party-runtime.json").read_text(encoding="utf-8"))
    by_slug = {r["slug"]: r for r in rows}
    providers = dict(PROVIDERS, tectonic="tectonic", lithostitched="lithostitched",
                     infinity_cave="infinity-cave")
    result = []
    for module in doc["modules"]:
        directory = root / module["directory"]
        deps = {}
        if not directory.is_relative_to(root / "compat"):
            raise SurveyError("unsafe first-party directory")
        build = directory / "build.gradle"
        if build.is_file():
            source = build.read_text(encoding="utf-8")
            for slug, row in by_slug.items():
                if row["filename"] in source or ("maven.modrinth:" + slug + ":") in source:
                    deps.setdefault(slug, []).append(str(build.relative_to(root)))
        for path in (directory / "src/main/templates/META-INF/neoforge.mods.toml",
                     directory / "src/main/resources/META-INF/neoforge.mods.toml"):
            if not path.is_file():
                continue
            source = path.read_text(encoding="utf-8")
            for dep in re.findall(r'(?m)^\s*modId\s*=\s*"([^"]+)"', source):
                slug = providers.get(dep)
                if slug in by_slug:
                    deps.setdefault(slug, []).append(str(path.relative_to(root)))
        result.append({"module": module["mod_id"], "directory": module["directory"],
                       "release": module.get("release"), "local_provider_evidence": deps,
                       "candidate_impacts": {s: by_slug[s]["candidate"] for s in sorted(deps)
                                             if by_slug[s]["candidate"]},
                       "coverage": "local exact filename/native ID evidence only; standalone source, "
                                   "transitive classpath, mixin ABI and runtime acceptance required"})
    return result


def run(root, key, workers=4, get=metadata):
    target, pins = inventory(root)
    with ThreadPoolExecutor(max_workers=workers) as pool:
        rows = list(pool.map(lambda p: discover(p, target, key, get), pins))
    closure = dependency_closure(rows)
    counts = {}
    for row in rows:
        counts[row["status"]] = counts.get(row["status"], 0) + 1
    return {"schema": 1, "target": target,
            "roster_sha256": hashlib.sha256(json.dumps(pins, sort_keys=True).encode()).hexdigest(),
            "index_sha256": hashlib.sha256((root / "index.toml").read_bytes()).hexdigest(),
            "counts": counts, "rows": rows, "closure": closure,
            "first_party": first_party_impacts(root, rows),
            "limits": ["provider-advertised hashes, not independently verified binary bytes",
                       "no semantic version/ABI, native JAR ranges or gameplay compatibility claim",
                       "no automatic new projects, provider switches or pin changes"]}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=ROOT)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--workers", type=int, choices=range(1, 9), default=4)
    parser.add_argument("--require-complete", action="store_true")
    args = parser.parse_args()
    root = args.root.resolve()
    source = subprocess.check_output(["git", "-C", str(root), "rev-parse", "HEAD"], text=True).strip()
    subprocess.run(["git", "-C", str(root), "diff", "--quiet", "HEAD", "--",
                    "pack.toml", "index.toml", "mods", "manifest/first-party-runtime.json"], check=True)
    report = run(root, os.environ.get("CURSEFORGE_API_KEY"), args.workers)
    report["source_sha"] = source
    report["surveyed_utc"] = datetime.now(timezone.utc).isoformat()
    args.output.write_text(json.dumps(report, indent=2, sort_keys=True) + "\n", encoding="utf-8")
    print("source", source, "index", report["index_sha256"], "rows", len(report["rows"]))
    print("status counts:", json.dumps(report["counts"], sort_keys=True))
    for row in report["rows"]:
        candidate = row["candidate"]
        if candidate:
            print(row["slug"], row["status"], row["filename"], "->", candidate["filename"],
                  candidate["provider"], candidate["project"], candidate["version"],
                  json.dumps(candidate["hashes"], sort_keys=True))
    for module in report["first_party"]:
        print("first-party", module["module"], "candidate evidence", sorted(module["candidate_impacts"]))
    if args.require_complete and any(k.startswith("held_") or k == "lookup_failed"
                                    or k == "candidate_dependency_hold" for k in report["counts"]):
        raise SystemExit(2)


if __name__ == "__main__":
    main()
