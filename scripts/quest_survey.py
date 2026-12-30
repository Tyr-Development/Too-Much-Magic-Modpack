"""Offline #820 candidate review. Run quest_survey.py registry.sqlite --build FULL_SHA > survey.json."""
import argparse
from collections import defaultdict
from contextlib import closing
import hashlib
import json
from pathlib import Path
import re
import sqlite3

TAGS = Path(__file__).resolve().parents[1] / "kubejs/data/tmm/tags/entity_type/hunts"
REGISTRIES = ("item", "entity_type", "worldgen/biome", "dimension", "loot_table")
FAMILIES = {"zombies": "zombi|husk|drowned|zoglin", "skeletons": "skeleton|stray|bogged",
            "spiders": "spider", "creepers": "creeper"}
FISH = {"minecraft:fishes", "c:fishes", "c:fish", "c:raw_fishes", "c:foods/raw_fish",
        "c:foods/safe_raw_fish", "lavafishing:lava_fish"}


def hunt_review(folder, entities):
    """Compare authored tag closure to observed entities and independently captured tag membership."""
    tags = {"tmm:hunts/" + f.stem: json.loads(f.read_text(encoding="utf-8"))["values"]
            for f in sorted(folder.glob("*.json"))}

    def expand(tag, parents=()):
        if tag in parents or tag not in tags:
            raise ValueError(f"Cyclic or unresolved hunt tag {tag}")
        members = set()
        for value in tags[tag]:
            group = expand(value[1:], parents + (tag,)) if value.startswith("#") else {value}
            if members & group:
                raise ValueError(f"Overlapping aliases in {tag}")
            members.update(group)
        return members

    def compare(tag):
        expected = expand(tag)
        observed = {key for key, values in entities.items() if tag in values}
        return dict(authored=sorted(expected), unregistered=sorted(expected - entities.keys()),
                    missing_tag_members=sorted(expected - observed), unexpected_tag_members=sorted(observed - expected))

    review = {tag: compare(tag) for tag in tags}
    for family, pattern in FAMILIES.items():
        tag = "tmm:hunts/" + family
        expected = expand(tag)
        leads = {}
        for key, values in entities.items():
            if key in expected:
                continue
            signals = [t for t in values if t.split(":")[-1] == family]
            if re.search(pattern, key.split(":")[-1]):
                signals.append("ID fragment")
            if signals:
                leads[key] = sorted(signals)
        review[tag]["review_unlisted"] = leads
    return review


def fish_entries(node):
    """Preserve table references and tags for follow-up instead of inferring valid catches."""
    if isinstance(node, list):
        for child in node:
            yield from fish_entries(child)
    elif isinstance(node, dict):
        kind = node.get("type")
        if kind in ("minecraft:item", "minecraft:tag", "minecraft:loot_table"):
            name = node.get("name") or node.get("value")
            if isinstance(name, str):
                yield kind.removeprefix("minecraft:") + "/" + name
        for child in node.values():
            yield from fish_entries(child)


def survey(db, build, folder):
    meta = {k: json.loads(v) for k, v in db.execute(
        "SELECT key,value FROM metadata WHERE key IN ('build_sha','schema_version') OR key LIKE 'runtime_capture/%'")}
    captures = [(k, v) for k, v in meta.items() if k.startswith("runtime_capture/")]
    if meta.get("schema_version") != 1 or len(captures) != 1:
        raise ValueError("Expected schema 1 and a single runtime capture")
    key, capture = captures[0]
    if not re.fullmatch("[a-f0-9]{40}", build) or build != meta.get("build_sha") or build != capture["build_sha"]:
        raise ValueError("Expected build SHA must match both the warehouse and the capture")
    if capture.get("command_completed") is not True or capture.get("errors"):
        raise ValueError("Incomplete or failed runtime export")
    counts = {}
    unknown = defaultdict(list)
    entities = {}
    fish, tables, food, mobs, bosses, treasure = {}, {}, {}, {}, {}, {}
    travel = {"dimension": [], "worldgen/biome": []}
    for registry in REGISTRIES:
        seen = set()
        rows = db.execute("SELECT registry_id,payload_json FROM entries WHERE evidence='runtime' "
                          "AND registry=? ORDER BY registry_id", (registry,))
        for name, raw in rows:
            if name in seen:
                raise ValueError(f"Multiple runtime sources for {registry} {name}")
            seen.add(name)
            if registry in travel:
                travel[registry].append(name)
                continue
            row = json.loads(raw)
            if registry == "loot_table":
                native = row.get("native_value", {}).get("value")
                if not isinstance(native, dict):
                    unknown["loot_codec"].append(name)
                    continue
                if "fishing" in name.split(":")[-1] or native.get("type") == "minecraft:fishing":
                    refs = tables[name] = sorted(set(fish_entries(native)))
                    if name.endswith("/fish"):
                        for ref in refs:
                            if ref.startswith("item/"):
                                fish.setdefault(ref, []).append("table/" + name)
                continue
            tags = set(row.get("tags") or [])
            if row.get("tags_observation", {}).get("status") != "observed":
                unknown[registry + "_tags"].append(name)
            if tags & FISH:
                fish[registry + "/" + name] = sorted(tags & FISH)
            if registry == "entity_type":
                entities[name] = tags
                category = row.get("category", {}).get("value") or "unknown"
                mobs[name] = category
                signals = sorted(t for t in tags if t.split(":")[-1] in
                                 {"bosses", "boss", "raid_boss", "mini_bosses", "minibosses"})
                if signals:
                    bosses[name] = signals
                continue
            components = row.get("default_components", {}).get("value")
            if not isinstance(components, dict):
                unknown["default_components"].append(name)
                components = {}
            signals = tags & {"c:foods", "c:drinks", "c:foods/edible_when_placed"}
            if row.get("food") is not None or "minecraft:food" in components:
                signals.add("minecraft:food")
            if re.search(r"(?:^|[:_])(cake|feast|serving|pie|drink|juice|tea)$", name):
                signals.add("ID fragment")
            if signals:
                food[name] = sorted(signals)
            signals = tags & {"artifacts:artifacts", "relics:relic", "reliquified_artifacts:mimificable"}
            if "relics:data" in components:
                signals.add("relics:data")
            if name.startswith(("artifacts:", "relics:", "reliquified_artifacts:")):
                signals.add("provider")
            if signals:
                treasure[name] = sorted(signals)
        counts[registry] = len(seen)
        coverage = capture["coverage"].get("minecraft:" + registry, {})
        if not seen or coverage.get("status") != "enumerated" or coverage.get("entries") != len(seen):
            raise ValueError(f"Unverified capture count for {registry}")
    chapters = {"Master Angler": {"leads": fish, "tables": tables}, "The Grand Feast": food,
                "The Menagerie": mobs, "Boss Hunter": bosses, "World Traveller": travel, "Treasure Hunter": treasure}
    chapters["Too Much Magic"] = {"review_after": sorted(chapters), "completion": "unverified"}
    return dict(build_sha=build, capture=key, captured_utc=capture["captured_utc"], counts=counts,
                limits=capture.get("limits", []), unknown=unknown, chapters=chapters,
                hunts=hunt_review(folder, entities),
                scope="Candidates only. Verify survival access, personal credit, aliases, friendly and technical "
                      "exclusions, boss phases, custom foods, catches, treasure sources and travel in game. "
                      "Missing tag members may indicate an older capture or unknown tags. No completion claims.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("database", type=Path)
    parser.add_argument("--build", required=True, help="Installed build manifest SHA")
    parser.add_argument("--tags", type=Path, default=TAGS, help="Authored hunts tag directory")
    args = parser.parse_args()
    try:
        with closing(sqlite3.connect(args.database.resolve().as_uri() + "?mode=ro", uri=True)) as db:
            report = survey(db, args.build, args.tags)
        with args.database.open("rb") as source:
            report["sqlite_sha256"] = hashlib.file_digest(source, "sha256").hexdigest()
    except (sqlite3.Error, OSError, KeyError, ValueError, TypeError) as exc:
        parser.error(str(exc))
    print(json.dumps(report, indent=2, sort_keys=True, ensure_ascii=True))


if __name__ == "__main__":
    main()
