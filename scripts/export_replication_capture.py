"""Select observed item tags, recipe results and scoped matter payloads from one QA capture."""
import argparse
import json
from pathlib import Path

if __package__:
    from .build_replication_stonecutter_runtime import catalog, validate_capture
    from .registry_observations import observed, records, unique_fields
else:
    from build_replication_stonecutter_runtime import catalog, validate_capture
    from registry_observations import observed, records, unique_fields


def extract(path, build):
    data = dict(schema=1, build_sha=build, errors=[], items=[], recipes=[])
    for registry, key, value in records(path, build):
        if registry == "item":
            if observed(value.get("tags_observation"), key) is not True:
                raise ValueError(f"Missing tags for {key}")
            data["items"].append(dict(id=key, tags=value["tags"]))
        elif registry == "recipe":
            kind = observed(value.get("type"), key)
            recipe = dict(id=key, type=kind, output=observed(value.get("result_summary"), key))
            if kind == catalog.MATTER_VALUE_TYPE:
                field = value.get("matter_payload")
                payload = json.loads(observed(field, key, "raw_json"), object_pairs_hook=unique_fields)
                if not isinstance(payload, dict) or set(payload) != {"input", "matter"}:
                    raise ValueError(f"Unexpected native matter fields on {key}")
                recipe["payload"] = dict(type=kind, **payload)
            data["recipes"].append(recipe)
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
