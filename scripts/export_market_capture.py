"""Export loaded Market rows for matching to a separately verified #47 snapshot."""
import argparse
import json
from pathlib import Path

if __package__:
    from .registry_observations import observed, records
else:
    from registry_observations import observed, records


def extract(path, build):
    items, recipes = [], []
    for registry, key, value in records(path, build):
        if registry == "manifest":
            generation = observed(value.get("projecte_start"), "ProjectE map at start")
            end = observed(value.get("projecte_end"), "ProjectE map at end")
            if type(generation) is not int or generation < 0 or type(end) is not int or end != generation:
                raise ValueError("ProjectE map missing or changed during survey")
        elif registry == "item":
            items.append(key)
        elif observed(value.get("type"), key) == "farmingforblockheads:market":
            row = observed(value.get("market"), key)
            summary = observed(value.get("result_summary"), key)
            if any(row["output"][k] != summary[k] for k in ("id", "count")):
                raise ValueError(f"Market output mismatch for {key}")
            recipes.append(dict(row, id=key))
    if not recipes:
        raise ValueError("No loaded Market recipes in capture")
    return dict(schema=1, build_sha=build, projecte_map_generation=generation,
                items=sorted(items), recipes=sorted(recipes, key=lambda r: r["id"]))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("manifest", type=Path)
    parser.add_argument("integration_commit")
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    data = extract(args.manifest, args.integration_commit)
    with args.output.open("x", encoding="utf-8") as handle:
        json.dump(data, handle, separators=(",", ":"))
