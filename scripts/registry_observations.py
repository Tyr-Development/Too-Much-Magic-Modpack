"""Validate and stream one opt-in item and recipe capture for offline QA."""
import gzip
import json
import re


def unique_fields(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError(f"Duplicate JSON field {key}")
        result[key] = value
    return result


def read_json(path):
    opener = gzip.open if path.suffix == ".gz" else open
    with opener(path, "rt", encoding="utf-8") as handle:
        result = json.load(handle, object_pairs_hook=unique_fields)
    if not isinstance(result, dict):
        raise ValueError(f"Expected an object in {path.name}")
    return result


def observed(field, key, member="value"):
    if not field or field.get("status") != "observed":
        raise ValueError(f"Missing observation for {key}")
    return field[member]


def records(path, build):
    manifest = read_json(path)
    if (not re.fullmatch("[a-f0-9]{40}", build) or manifest.get("build_sha") != build
            or manifest.get("schema") != "tmm-registry-capture/2"
            or manifest.get("command_completed") is not True or manifest.get("running") is not False
            or manifest.get("errors") != []):
        raise ValueError("Expected a completed, error-free registry capture for this integration commit")
    seen = {"item": set(), "recipe": set()}
    yield "manifest", build, manifest
    base = path.parent.resolve()
    total = 0
    for shard in manifest["shards"]:
        part = (base / shard["file"]).resolve()
        if not part.is_relative_to(base):
            raise ValueError("Shard outside the capture")
        rows = json.loads(part.read_text(encoding="utf-8"), object_pairs_hook=unique_fields)
        if len(rows) != shard["entries"]:
            raise ValueError(f"Truncated shard {part.name}")
        total += len(rows)
        for row in rows:
            kind = row["registry"]
            if kind not in seen:
                continue
            key = row["id"]
            if key in seen[kind]:
                raise ValueError(f"Duplicate {kind} {key}")
            seen[kind].add(key)
            yield kind, key, row["value"]
    if total != manifest["total_entries"]:
        raise ValueError("Registry entry count mismatch")
    for task, kind in (("minecraft:item", "item"), ("effective:recipe", "recipe")):
        report = manifest["coverage"][task]
        if report["status"] != "enumerated" or report["entries"] != len(seen[kind]) or not seen[kind]:
            raise ValueError(f"Incomplete coverage for {task}")
