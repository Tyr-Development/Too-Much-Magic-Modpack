#!/usr/bin/env python3
"""Stage #565 offline from a verified #561 catalog. Never install the historical replay."""

from __future__ import annotations

import argparse
import csv
import gzip
import hashlib
import json
import math
import re
import tomllib
from pathlib import Path
from zipfile import ZipFile

if __package__:
    from . import build_replication_stonecutter_catalog as catalog
else:
    import build_replication_stonecutter_catalog as catalog

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / "kubejs/data"
FROZEN = ROOT / "docs/qa/surveys-2026-11-18/runtime-capture.json.gz"
FROZEN_SHA256 = "193076c93bb39a31ee082961d53cbaaa25d9702918e9c8721508bbd82b4586a4"
STONES = "replication:matter_values/c/tags/stones"
STONE_PATH = "replication/recipe/matter_values/c/tags/stones.json"
EARTH = [{"type": "replication:earth", "amount": 2.0}]


CANONICAL = "tmm:replication/stonecutter_outputs"
NATIVE_TAGS = catalog.TAG_NAMES
ITEM_ID = re.compile(r"^[a-z0-9_.-]+:[a-z0-9_./-]+$")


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


def valid_id(value):
    return isinstance(value, str) and ITEM_ID.fullmatch(value) is not None


def native_anchors(path):
    pin = tomllib.loads((ROOT / "mods/replication.pw.toml").read_text())["download"]
    if pin["hash-format"] != "sha512" or hashlib.sha512(path.read_bytes()).hexdigest() != pin["hash"]:
        raise ValueError("Replication JAR differs from the current Packwiz pin")
    with ZipFile(path) as jar:
        original = json.loads(jar.read("data/" + STONE_PATH))
        if original != {"type": catalog.MATTER_VALUE_TYPE, "input": {"tag": "c:stones"}, "matter": EARTH}:
            raise ValueError("Unreviewed native c:stones value")
        prefix = "data/replication/recipe/"
        return {"replication:" + name[len(prefix):-5] for name in jar.namelist()
                if name.startswith(prefix + "matter_values/") and name.endswith(".json")}


def validate_capture(data, historical=False):
    if (type(data.get("schema")) is not int or data["schema"] != 1 or data.get("errors") != []
            or not isinstance(data.get("recipes"), list) or not isinstance(data.get("items"), list)):
        raise ValueError("Expected an error-free survey with recipe and item arrays")
    items = set()
    for row in data["items"]:
        if not isinstance(row, dict) or not valid_id(row.get("id")) or row["id"] in items:
            raise ValueError("Invalid or duplicate item in capture")
        items.add(row["id"])
        tags = row.get("tags")
        if not isinstance(tags, list) or not all(map(valid_id, tags)):
            raise ValueError(f"Missing or malformed resolved tags for {row['id']}")
    recipes, anchors = set(), set()
    for row in data["recipes"]:
        if (not isinstance(row, dict) or not valid_id(row.get("id")) or row["id"] in recipes
                or not valid_id(row.get("type"))):
            raise ValueError("Invalid or duplicate recipe in capture")
        rid = row["id"]
        recipes.add(rid)
        output = row.get("output")
        if (not isinstance(output, dict) or not valid_id(output.get("id"))
                or type(output.get("count")) is not int or output["count"] < 0
                or (output["id"] != "minecraft:air" and output["count"] == 0)):
            raise ValueError(f"Missing or malformed result for {rid}")
        if row["type"] == catalog.STONECUTTING_TYPE and (
                output["id"] == "minecraft:air" or output["id"] not in items):
            raise ValueError(f"Unresolved stonecutting result for {rid}")
        if row["type"] != catalog.MATTER_VALUE_TYPE:
            continue
        target = catalog.anchor_target(rid)
        if not target or not valid_id(target[1]):
            raise ValueError(f"Unreviewed matter anchor {rid}")
        anchors.add(rid)
        if historical:
            continue  # Only the digest-locked November fixture predates payload capture.
        payload = row.get("payload")
        if (not isinstance(payload, dict) or set(payload) != {"type", "input", "matter"}
                or payload.get("type") != catalog.MATTER_VALUE_TYPE
                or payload.get("input") != {target[0]: target[1]}):
            raise ValueError(f"Missing or unexpected matter input for {rid}")
        matter = payload.get("matter")
        if (not isinstance(matter, list) or not matter or any(
                not isinstance(part, dict) or not valid_id(part.get("type"))
                or type(part.get("amount")) not in (int, float)
                or not math.isfinite(part["amount"]) or part["amount"] <= 0 for part in matter)
                or (rid == STONES and matter != EARTH)):
            raise ValueError(f"Missing or unreviewed matter value for {rid}")
    if STONES not in anchors:
        raise ValueError("Missing effective c:stones matter recipe")
    return anchors


def load_catalog(directory: Path, capture: Path = FROZEN, jar: Path | None = None):
    proposed = read_json(directory / "proposed-native-tag-values.json")
    summary = read_json(directory / "summary.json")
    with (directory / "stonecutter-outputs.csv").open(newline="", encoding="utf-8") as handle:
        reader = csv.DictReader(handle, strict=True)
        if not reader.fieldnames or len(set(reader.fieldnames)) != len(reader.fieldnames):
            raise ValueError("Missing or duplicate CSV columns")
        rows = list(reader)
    if any(type(d.get("schema")) is not int or d["schema"] != 1 for d in (summary, proposed)):
        raise ValueError("Unsupported Replication catalog schema")
    if not isinstance(proposed.get("tags"), dict) or set(proposed["tags"]) != set(NATIVE_TAGS):
        raise ValueError("Expected the three native Replication tags")
    items = proposed["tags"][NATIVE_TAGS[0]]
    if not isinstance(items, list) or not items or not all(map(valid_id, items)) or items != sorted(set(items)):
        raise ValueError("Stonecutter outputs must be nonempty, sorted, unique")
    if any(proposed["tags"][name] != items for name in NATIVE_TAGS):
        raise ValueError("Native prevention tag candidates diverged")
    if [row.get("item_id") for row in rows] != items:
        raise ValueError("CSV output IDs and tag candidates disagree")
    if summary.get("unique_stonecutting_output_count") != len(items):
        raise ValueError("Summary output count disagrees")
    count = summary.get("observed_stonecutting_recipe_count")
    if type(count) is not int or count < len(items):
        raise ValueError("Invalid stonecutting recipe count")

    # The reviewed Replication 1.2.8 anchor c:stones gives 2 earth. A
    # NeoForge difference ingredient preserves raw/base stones' anchor, while
    # avoiding an explicit value for polished stonecutter outputs. Fail closed
    # if future captures show any other explicit item/tag matter anchor.
    overlap = []
    for row in rows:
        tags = row.get("explicit_tag_anchors")
        if row.get("explicit_item_anchor") != "False" or tags not in ("", "c:stones"):
            raise ValueError(f"Uncovered explicit matter anchor on {row['item_id']}")
        if tags:
            overlap.append(row["item_id"])
    if overlap != summary.get("stonecutting_outputs_with_explicit_anchor"):
        raise ValueError("Anchor IDs disagree with the audited summary")
    if summary.get("stonecutting_outputs_with_explicit_anchor_count") != len(overlap):
        raise ValueError("Anchor count disagrees")
    digest = hashlib.sha256(capture.read_bytes()).hexdigest()
    if digest != summary.get("capture_sha256"):
        raise ValueError("Capture digest disagrees with catalog")
    historical = digest == FROZEN_SHA256
    data = read_json(capture)
    anchors = validate_capture(data, historical)
    if jar is not None:
        missing = native_anchors(jar) - anchors
        if missing:
            raise ValueError(f"Missing native matter recipes {sorted(missing)}")
    elif not historical:
        raise ValueError("A current capture requires --replication-jar for anchor review")
    expected, counts = catalog.build_catalog(data)
    if any(type(summary.get(k)) is not type(v) or summary[k] != v for k, v in counts.items()):
        raise ValueError("Catalog summary disagrees with capture")
    for entry, row in zip(expected, rows, strict=True):
        rendered = {k: ";".join(v) if isinstance(v, list) else str(v) for k, v in entry.items()}
        if row != rendered:
            raise ValueError(f"Catalog CSV disagrees with capture at {entry['item_id']}")
    return items, rows, summary


def merge_tag(path):
    tag = read_json(path)
    values = tag.get("values")
    if (set(tag) != {"replace", "values"} or tag["replace"] is not False
            or not isinstance(values, list) or not values):
        raise ValueError(f"Expected an existing additive native tag at {path}")
    # Keep independently owned exclusions in their original order. The canonical
    # reference is required even if a previous draft supplied an optional form.
    reference = "#" + CANONICAL
    merged = {}
    for entry in values:
        if isinstance(entry, dict):
            if set(entry) != {"id", "required"} or type(entry["required"]) is not bool:
                raise ValueError(f"Invalid optional tag member at {path}")
            identifier = entry["id"]
        else:
            identifier = entry
        if not isinstance(identifier, str) or not valid_id(identifier.removeprefix("#")):
            raise ValueError(f"Invalid member in {path}")
        if identifier != reference and (identifier not in merged or
                isinstance(merged[identifier], dict) and not merged[identifier]["required"]):
            merged[identifier] = entry
    return {"replace": False, "values": [*merged.values(), reference]}


def runtime_files(items: list[str], data_root: Path = DATA) -> dict[str, dict]:
    """Produce five KubeJS datapack resources with no Packwiz side effects."""
    files = {
        "tmm/tags/item/replication/stonecutter_outputs.json": {
            "replace": False, "values": items,
        },
        STONE_PATH: {
            "type": "replication:matter_value",
            "input": {
                "type": "neoforge:difference",
                "base": {"tag": "c:stones"},
                "subtracted": {"tag": CANONICAL},
            },
            "matter": EARTH,
        },
    }
    for tag in NATIVE_TAGS:
        namespace, name = tag.split(":", 1)
        relative = f"{namespace}/tags/item/{name}.json"
        files[relative] = merge_tag(data_root / relative)
    return files


def write_runtime(catalog_dir: Path, output_root: Path, capture: Path = FROZEN, jar: Path | None = None):
    output_root = output_root.resolve()
    if output_root.is_relative_to(ROOT / "kubejs") or (output_root.exists() and any(output_root.iterdir())):
        raise ValueError("Use an empty staging directory outside kubejs")
    items, _, summary = load_catalog(catalog_dir, capture, jar)
    written = []
    for name, document in runtime_files(items).items():
        target = output_root / name
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(json.dumps(document, indent=2) + "\n", encoding="utf-8")
        written.append(target)
    label = "HISTORICAL REPLAY ONLY" if summary["capture_sha256"] == FROZEN_SHA256 else "OFFLINE REVIEW ONLY"
    print(f"{label} {len(items)} IDs, {len(written)} files from {summary['capture_sha256']}")
    return written


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--catalog-dir", type=Path, required=True)
    parser.add_argument("--output-root", type=Path, required=True)
    parser.add_argument("--capture", type=Path, required=True)
    parser.add_argument("--replication-jar", type=Path, help="Required for any nonhistorical input")
    args = parser.parse_args()
    write_runtime(args.catalog_dir, args.output_root, args.capture, args.replication_jar)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
