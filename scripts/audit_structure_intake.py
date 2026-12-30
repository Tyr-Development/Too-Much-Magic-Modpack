#!/usr/bin/env python3
"""Reproduce the #830 candidate review from local archives. No downloads or pack changes."""
import argparse
import json
import tomllib
from collections import Counter
from pathlib import Path
from zipfile import ZipFile

from audit_worldgen_resources import digest, parse_resource, read_pins
from check_surface_density import check

ROOT = Path(__file__).resolve().parents[1]
EVIDENCE = ROOT / "research/worldgen-surface-density/intake-830.json"
COMPARISONS = ("cloth-config", "lithosphere", "lithostitched", "scriptor-magicae",
               "bountiful", "villagerstradingplus")


def inspect(path, algorithm, expected):
    if digest(path, algorithm) != expected:
        raise ValueError(f"Digest mismatch for {path.name}")
    with ZipFile(path) as jar:
        if jar.testzip() is not None:
            raise ValueError(f"Failed CRC check for {path.name}")
        names = [p for p in jar.namelist() if p.startswith("data/") and p.endswith(".json")]
        sets = {}
        village_biomes = set()
        steps = Counter()
        loot_refs = Counter()
        for name in names:
            if "/loot_table/" in name:
                raw = jar.read(name)
                for item in ("elytra", "netherite_ingot", "totem_of_undying", "enchanted_golden_apple"):
                    if f'"minecraft:{item}"'.encode() in raw:
                        loot_refs[item] += 1
            if "/worldgen/structure/" in name and "/tags/" not in name:
                body, _ = parse_resource(jar.read(name))
                steps[body["step"]] += 1
                if "/village_" in name:
                    biomes = body.get("biomes", [])
                    if isinstance(biomes, str) and biomes.startswith("#"):
                        namespace, tag = biomes[1:].split(":", 1)
                        tag_path = f"data/{namespace}/tags/worldgen/biome/{tag}.json"
                        biomes = parse_resource(jar.read(tag_path))[0]["values"] if tag_path in names else []
                    if isinstance(biomes, str):
                        biomes = [biomes]
                    village_biomes.update(b for b in biomes if isinstance(b, str) and b.startswith("minecraft:"))

            if "/worldgen/structure_set/" not in name or "/tags/" in name:
                continue
            record, _ = parse_resource(jar.read(name))
            _, namespace, _, _, relative = name.split("/", 4)
            key = namespace + ":" + relative.removesuffix(".json")
            if key in sets:
                raise ValueError(f"Duplicate set {key} in {path.name}")
            sets[key] = {"members": [s["structure"] for s in record["structures"]], **record["placement"]}
        metadata = tomllib.loads(jar.read("META-INF/neoforge.mods.toml").decode())
        return {
            "mods": {m["modId"]: m["version"] for m in metadata["mods"]},
            "dependencies": metadata.get("dependencies", {}),
            "sets": sets,
            "generation_steps": steps,
            "direct_vanilla_village_biomes": sorted(village_biomes),
            "minecraft_structure_definitions": sorted(
                p for p in names if p.startswith("data/minecraft/worldgen/structure/")),
            "loot_table_references": loot_refs,
            "loot_tables": sum("/loot_table/" in p for p in names),
            "enchantments": sorted(p for p in names if "/enchantment/" in p and "/tags/" not in p),
            "minecraft_tags": {p: json.loads(jar.read(p)) for p in names
                               if p.startswith(("data/minecraft/tags/worldgen/structure/",
                                                "data/minecraft/tags/enchantment/"))},
        }


def survey(folder):
    candidates = json.loads(EVIDENCE.read_text())["artifacts"]
    reports = {}
    for slug, pin in candidates.items():
        report = inspect(folder / Path(pin["url"]).name, "sha512", pin["sha512"])
        if report["mods"].get(pin["mod_id"]) != pin["mod_version"]:
            raise ValueError(f"Unexpected native module identity for {slug}")
        reports[slug] = report

    paths = [f"mods/{slug}.pw.toml" for slug in COMPARISONS]
    for filename, pin in read_pins(ROOT, "server", paths).items():
        slug = Path(pin["pin"]).name.removesuffix(".pw.toml")
        download = pin["download"]
        reports[slug] = inspect(folder / filename, download["hash-format"], download["hash"])
    modules = json.loads((ROOT / "manifest/first-party-runtime.json").read_text())["modules"]
    tv = next(m["release"] for m in modules if m["mod_id"] == "traders_vengeance")
    reports["traders_vengeance"] = inspect(folder / tv["filename"], "sha256", tv["sha256"])

    overlays = json.loads((ROOT / "research/worldgen-surface-density/first-pass.json").read_text())
    existing = {row["id"] for row in overlays["entries"]}
    for slug, report in reports.items():
        if slug not in candidates:
            existing.update(report["sets"])
    for slug in candidates:
        report = reports[slug]
        others = set(existing)
        for other in candidates:
            if other != slug:
                others.update(reports[other]["sets"])
        report["set_collisions_with_sample"] = sorted(others.intersection(report["sets"]))
    return reports


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--archives", required=True, type=Path, help="Flat directory of published JARs")
    args = parser.parse_args()
    check(ROOT)
    for name, report in survey(args.archives).items():
        print(name, json.dumps(report, sort_keys=True))
