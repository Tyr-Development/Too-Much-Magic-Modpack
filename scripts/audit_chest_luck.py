"""Read-only #1101 triage using the retained #274 snapshot and optional current JARs.

Report expected extra pool draws, before stack functions, conditions, caps or slot filling.
The historical runtime capture includes code injections invisible in static loot JSON.
"""
import argparse
from collections import Counter
import hashlib
import json
import math
from pathlib import Path
import tomllib
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
SNAPSHOT = ROOT / "docs/registry/2026-11-29-2fb5d1cf/research"
LUCK = (0, 5, 37, 100, 150.65)


def expected_bonus(provider, luck):
    if isinstance(provider, (int, float)):
        return math.floor(provider * luck)
    kind = provider.get("type", "minecraft:uniform")
    if kind == "minecraft:constant":
        return expected_bonus(provider["value"], luck)
    if kind != "minecraft:uniform":
        raise ValueError(f"Unreviewed number provider {provider!r}")

    # Integrate floor(x) over the scaled interval. At 37, uniform(0,1) adds 18, not 18.5.
    def integral(x):
        n = math.floor(x)
        return n * (n - 1) / 2 + n * (x - n)

    lo, hi = provider["min"] * luck, provider["max"] * luck
    if lo == hi:
        return math.floor(lo)
    return (integral(hi) - integral(lo)) / (hi - lo)


def container_candidate(key):
    return "chest" in key or key.startswith("the_bumblezone:structures/")


def historical():
    rows = []
    for shard in sorted((SNAPSHOT / "luck-tables").glob("*/*.json")):
        for item in json.loads(shard.read_text(encoding="utf-8")):
            if item["evidence"] == "runtime_observed_serialized_table" and container_candidate(item["id"]):
                rows.append(item)
    if not rows or len(rows) != len({x["id"] for x in rows}):
        raise ValueError("Missing or duplicate runtime observations")
    result = {}
    for item in rows:
        bonuses = [w["provider"] for w in item["witnesses"] if w["kind"] == "bonus_rolls"]
        if any(expected_bonus(p, 100) > 0 for p in bonuses):
            result[item["id"]] = {
                "source": item["path"],
                "bonus_rolls": bonuses,
                "extra": [round(sum(expected_bonus(p, luck) for p in bonuses), 3) for luck in LUCK],
            }
    return {
        "luck": LUCK,
        "runtime_candidates": len(rows),
        "parchment_tables": sum(any(w.get("name") == "improvableskills:parchment_fragment"
                                    for w in row["witnesses"]) for row in rows),
        "bonus_tables": len(result),
        "bonus_pools": sum(len(row["bonus_rolls"]) for row in result.values()),
        "tables": dict(sorted(result.items(), key=lambda pair: (-pair[1]["extra"][2], pair[0]))),
    }


def positive_bonus(pool):
    provider = pool.get("bonus_rolls", 0)
    if isinstance(provider, dict):
        # Unknown dynamic providers remain candidates. A uniform zero range is inert.
        provider = provider.get("max", provider.get("value"))
    return not isinstance(provider, (int, float)) or provider > 0


def weighted_entries(entries):
    for entry in entries:
        if isinstance(entry.get("quality"), (int, float)) and entry["quality"] != 0:
            yield {"name": entry.get("name", entry.get("type")), "quality": entry["quality"]}
        yield from weighted_entries(entry.get("children", []))


def scan_jar(path, pin):
    download = pin["download"]
    with path.open("rb") as stream:
        actual = hashlib.file_digest(stream, download["hash-format"]).hexdigest()
    if actual != download["hash"]:
        raise ValueError(f"Pin mismatch for {path.name}")
    result = {"hash": actual, "tables": {}, "modifiers": 0, "modifier_signals": [],
              "unparsed": [], "getLuck_candidates": [], "setBonusRolls_candidates": [],
              "quality_tables": {}, "other_bonuses": {}, "container_definitions": 0}
    with ZipFile(path) as jar:
        for name in jar.namelist():
            if name.endswith(".class"):
                code = jar.read(name)
                if b"getLuck" in code:
                    result["getLuck_candidates"].append(name)
                if b"setBonusRolls" in code:
                    result["setBonusRolls_candidates"].append(name)
                continue
            if not name.startswith("data/") or not name.endswith(".json"):
                continue
            parts = name.split("/", 3)
            if len(parts) != 4:
                continue
            if parts[2] == "loot_modifiers" and not name.endswith("/global_loot_modifiers.json"):
                result["modifiers"] += 1
                raw = jar.read(name).lower()
                if any(token in raw for token in (b"luck", b"bonus_rolls", b"quality")):
                    result["modifier_signals"].append(name)
            if parts[2] != "loot_table":
                continue
            key = name[5:-5].replace("/loot_table/", ":")
            try:
                table = json.loads(jar.read(name))
            except (UnicodeDecodeError, json.JSONDecodeError):
                result["unparsed"].append(name)
                continue
            if not container_candidate(key) and table.get("type") not in ("minecraft:chest", "chest"):
                bonuses = [pool["bonus_rolls"] for pool in table.get("pools", [])
                           if positive_bonus(pool)]
                if bonuses:
                    result["other_bonuses"][key] = bonuses
                continue
            result["container_definitions"] += 1
            for i, pool in enumerate(table.get("pools", [])):
                quality = list(weighted_entries(pool.get("entries", [])))
                if quality:
                    result["quality_tables"].setdefault(key, []).extend(quality)
                if positive_bonus(pool):
                    result["tables"].setdefault(key, []).append({
                        "pool": i, "bonus_rolls": pool["bonus_rolls"],
                        "conditional": bool(pool.get("conditions")),
                        "nested": [e.get("value", e.get("name")) for e in pool.get("entries", [])
                                   if e.get("type", "").split(":")[-1] == "loot_table"],
                    })
    return result


def current(directories, observations):
    indexed = tomllib.loads((ROOT / "index.toml").read_text(encoding="utf-8"))["files"]
    pins, verified = {}, {}
    for row in indexed:
        if not row["file"].startswith("mods/") or not row.get("metafile"):
            continue
        pin = tomllib.loads((ROOT / row["file"]).read_text(encoding="utf-8"))
        name = pin["filename"]
        pins[name] = row["file"]
        for directory in directories:
            path = directory / name
            if path.is_file():
                verified[name] = scan_jar(path, pin)
                break
    tables = {key: pools for jar in verified.values() for key, pools in jar["tables"].items()}
    static_changes = []
    for key, pools in tables.items():
        extra = [round(sum(expected_bonus(pool["bonus_rolls"], luck) for pool in pools), 3)
                 for luck in LUCK]
        if key not in observations or extra != observations[key]["extra"]:
            static_changes.append(key)
    return {
        "indexed_pins": len(pins),
        "verified_count": len(verified),
        "uninspected": sorted(pins.keys() - verified.keys()),
        "bonus_table_counts": dict(Counter(key.split(":")[0] for key in tables)),
        "static_bonus_pools": sum(map(len, tables.values())),
        "container_definitions": sum(jar["container_definitions"] for jar in verified.values()),
        "modifier_count": sum(jar["modifiers"] for jar in verified.values()),
        "signal_counts": {
            signal: sum(len(jar[signal]) for jar in verified.values())
            for signal in ("quality_tables", "other_bonuses", "setBonusRolls_candidates",
                           "getLuck_candidates", "modifier_signals", "unparsed")
        },
        "static_draws_different_or_unobserved": sorted(static_changes),
        "historical_only_or_injected": sorted(observations.keys() - tables.keys()),
        "verified": verified,
    }


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mods", type=Path, action="append", default=[], help="Local directory of pinned JARs")
    args = parser.parse_args()
    snapshot = historical()
    print(json.dumps({"historical": snapshot, "current": current(args.mods, snapshot["tables"])}, indent=2))
