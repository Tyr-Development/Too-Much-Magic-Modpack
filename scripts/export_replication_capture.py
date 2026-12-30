"""Select observed item tags, recipe results and scoped matter payloads from one QA capture."""
import argparse
import json
from pathlib import Path
import re

if __package__:
    from .build_replication_stonecutter_runtime import catalog, read_json, validate_capture, unique_fields
else:
    from build_replication_stonecutter_runtime import catalog, read_json, validate_capture, unique_fields


def observed(field, key, member="value"):
    if not field or field.get("status") != "observed":
        raise ValueError(f"Missing observation for {key}")
    return field[member]


def extract(path, build):
    manifest = read_json(path)
    if (not re.fullmatch("[a-f0-9]{40}", build) or manifest.get("build_sha") != build
            or manifest.get("schema") != "tmm-registry-capture/2"
            or manifest.get("command_completed") is not True or manifest.get("running") is not False
            or manifest.get("errors") != []):
        raise ValueError("Expected a completed, error-free registry capture for this integration commit")
    data = dict(schema=1, build_sha=build, errors=[], items=[], recipes=[])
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
            key, value = row["id"], row["value"]
            if row["registry"] == "item":
                if observed(value.get("tags_observation"), key) is not True:
                    raise ValueError(f"Missing tags for {key}")
                data["items"].append(dict(id=key, tags=value["tags"]))
            elif row["registry"] == "recipe":
                kind = observed(value.get("type"), key)
                recipe = dict(id=key, type=kind, output=observed(value.get("result_summary"), key))
                if kind == catalog.MATTER_VALUE_TYPE:
                    field = value.get("matter_payload")
                    payload = json.loads(observed(field, key, "raw_json"), object_pairs_hook=unique_fields)
                    if not isinstance(payload, dict) or set(payload) != {"input", "matter"}:
                        raise ValueError(f"Unexpected native matter fields on {key}")
                    recipe["payload"] = dict(type=kind, **payload)
                data["recipes"].append(recipe)
    if total != manifest["total_entries"]:
        raise ValueError("Registry entry count mismatch")
    for task, records in (("minecraft:item", "items"), ("effective:recipe", "recipes")):
        report = manifest["coverage"][task]
        if report["status"] != "enumerated" or report["entries"] != len(data[records]) or not data[records]:
            raise ValueError(f"Incomplete coverage for {task}")
    validate_capture(data)
    return data


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("manifest", type=Path)
    parser.add_argument("integration_commit")
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    data = extract(args.manifest, args.integration_commit)
    with args.output.open("x", encoding="utf-8") as handle:
        json.dump(data, handle, separators=(",", ":"))
