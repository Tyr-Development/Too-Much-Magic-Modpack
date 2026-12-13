#!/usr/bin/env python3
"""Generate an isolated #895 datapack overlay from exact pinned upstream JARs.

No network, pack assembly, index changes, or game launch. Output is a review
candidate, NOT a runtime activation. Unknown upstream data fails closed.
"""
import argparse
import copy
import hashlib
import json
import math
from fractions import Fraction
from pathlib import Path
from zipfile import ZipFile

CHEST_MODIFIERS = {'bastion', 'bastion_treasure', 'dungeon', 'end_city_treasure', 'nether_bridge', 'pillager_outpost', 'ruined_portal', 'stronghold', 'treasure', 'woodland_mansion'}
SWEM_SHA1 = "55ba0684e7bd852ba298a666595ac9c9f83977af"
CHAOS_SHA1 = "73704f38ac368c03716f9cc8f537470d3b352fa2"
CHANCE = 0.075
POOL = "tmm:chests/wild_hunt"
NAMESPACE = "born_in_chaos_v1"
FELSTEED = NAMESPACE + ":felsteed"
KNIGHT = NAMESPACE + ":fallen_chaos_knight"
SIR = NAMESPACE + ":sir_pumpkinhead"
PUMPKIN = NAMESPACE + ":infernal_evil_pumpkin"

def require(ok, message):
    if not ok:
        raise ValueError(message)

def checked_jar(path, digest):
    h = hashlib.sha1()
    with path.open("rb") as src:
        for chunk in iter(lambda: src.read(1024 * 1024), b""):
            h.update(chunk)
    require(h.hexdigest() == digest, f"Wrong pinned JAR: {path}")
    jar = ZipFile(path)
    require(jar.testzip() is None, f"CRC failure: {path}")
    return jar

def read(jar, path):
    return json.loads(jar.read(path))

def path_for(rid, folder):
    ns, name = rid.split(":", 1)
    require(all(x not in ("", ".", "..") for x in name.split("/")), f"Bad ID: {rid}")
    return f"data/{ns}/{folder}/{name}.json"

def ids_from_conditions(conditions):
    # Accept only a direct table ID, or an OR of explicit table IDs.
    # Unknown conditions must be reviewed rather than silently broadened.
    def parse(c):
        kind = c["condition"]
        if kind == "neoforge:loot_table_id":
            rid = c["loot_table_id"]
            require(rid.startswith("minecraft:chests/"), f"Non-vanilla chest target: {rid}")
            return {rid}
        if kind == "minecraft:any_of":
            return set().union(*(parse(t) for t in c["terms"]))
        raise ValueError(f"Unexpected native target condition: {c}")
    require(len(conditions) == 1, f"Review native condition conjunction: {conditions}")
    return parse(conditions[0])

def native_modifiers(jar):
    reg = read(jar, "data/neoforge/loot_modifiers/global_loot_modifiers.json")
    ids = [x for x in reg["entries"] if x.startswith("swem:")]
    require(set(ids) == {"swem:grass_drops"} | {"swem:" + name for name in CHEST_MODIFIERS} and len(ids) == 11,
            f"Unexpected native SWEM modifier inventory: {ids}")
    out = []
    for rid in ids:
        if rid == "swem:grass_drops":
            continue  # Preserve farming seed acquisition exactly.
        data = read(jar, path_for(rid, "loot_modifiers"))
        require(data["type"] == "neoforge:add_table", f"Review non-add-table modifier {rid}")
        targets = ids_from_conditions(data["conditions"])
        source = data["table"]
        require(source.startswith("swem:"), f"Non-SWEM source {source}")
        require("lonely_cottage" not in source, "Refusing to repurpose cottage loot")
        out.append((rid, data, targets, source))
    require(any("minecraft:chests/simple_dungeon" in x[2] for x in out), "Dungeon injection missing")
    return out

def mean_rolls(value):
    if isinstance(value, (int, float)) and value > 0 and int(value) == value:
        return Fraction(int(value))
    if isinstance(value, dict) and value.get("type") == "minecraft:uniform":
        lo, hi = value["min"], value["max"]
        require(int(lo) == lo and int(hi) == hi and 0 <= lo <= hi, f"Unsupported rolls: {value}")
        return Fraction(int(lo + hi), 2)
    raise ValueError(f"Unsupported rolls: {value}")

def chance(conditions):
    product = Fraction(1)
    for c in conditions:
        require(c["condition"] == "minecraft:random_chance", f"Context-dependent native pool: {c}")
        p = Fraction(str(c["chance"]))
        require(0 <= p <= 1, f"Invalid chance {p}")
        product *= p
    return product

def weighted_native_entries(table):
    """Convert expected independent native item draws to one weighted draw.

    Pinned SWEM chest tables use one random-chance item per pool and set_count
    at pool level. The synthetic weighted item/empty case is also supported.
    Unknown context-dependent combinations fail closed.
    """
    require(table.get("type", "minecraft:chest") == "minecraft:chest", "Non-chest source")
    require(not table.get("functions"), "Review table-level functions")
    for pool in table["pools"]:
        require(pool.get("bonus_rolls", 0) == 0, "Review luck-dependent bonus rolls")
        draws = mean_rolls(pool["rolls"]) * chance(pool.get("conditions", []))
        entries = pool["entries"]
        for e in entries:
            require(e["type"] in ("minecraft:item", "minecraft:empty"), f"Review compound native entry: {e}")
            require(e.get("quality", 0) == 0, f"Review luck-dependent entry: {e}")
            require(len(entries) == 1 or not e.get("conditions"), f"Review competing conditional entries: {e}")
            require(isinstance(e.get("weight", 1), int) and e.get("weight", 1) > 0, f"Invalid weight: {e}")
        total = sum(e.get("weight", 1) for e in entries)
        require(total > 0, "Empty native pool")
        for e in entries:
            if e["type"] == "minecraft:empty":
                continue
            require(e["name"].startswith("swem:"), f"Refusing to remove non-SWEM injected loot: {e}")
            p = chance(e.get("conditions", []))
            functions = e.get("functions", []) + pool.get("functions", [])
            require(len(functions) <= 1, f"Review multiple native functions: {functions}")
            for f in functions:
                require(f.get("function") == "minecraft:set_count" and not f.get("conditions")
                        and not f.get("add", False), f"Review native function: {f}")
                count = f["count"]
                if isinstance(count, (int, float)):
                    lo = hi = count
                else:
                    require(count.get("type") == "minecraft:uniform", f"Review count: {count}")
                    lo, hi = count["min"], count["max"]
                require(int(lo) == lo and int(hi) == hi and 1 <= lo <= hi <= 64,
                        f"Review stack bounds: {f}")
            item = copy.deepcopy(e)
            for k in ("weight", "quality", "conditions", "functions"):
                item.pop(k, None)
            if functions:
                # Only confirmed bulk materials retain their original count
                # distribution. Gear, XP potions and other uncertain stack
                # limits conservatively award one item so one draw cannot
                # produce multiple inventory stacks. No change to native tables.
                material = item["name"].split(":", 1)[1]
                if material.startswith(("plate_", "rivet_", "leather_")) or material in (
                    "glistening_melon", "star_worm", "star_worm_goop"
                ):
                    item["functions"] = copy.deepcopy(functions)
            yield item, draws * p * Fraction(e.get("weight", 1), total)

def single_draw(table):
    weights = {}
    for item, weight in weighted_native_entries(table):
        key = json.dumps(item, sort_keys=True, separators=(",", ":"))
        weights[key] = weights.get(key, Fraction(0)) + weight
    weights = {k: v for k, v in weights.items() if v > 0}
    require(weights, "No eligible SWEM items")
    denominator = math.lcm(*(v.denominator for v in weights.values()))
    ints = {k: int(v * denominator) for k, v in weights.items()}
    divisor = math.gcd(*ints.values())
    require(sum(v // divisor for v in ints.values()) <= 2**31 - 1, "Pool weights exceed Java int range")
    entries = [dict(json.loads(k), weight=v // divisor) for k, v in sorted(ints.items())]
    return {"type": "minecraft:chest", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": entries}]}

def overlay(jar):
    mods = native_modifiers(jar)
    out = {}
    targets = set()
    report = []
    # The ten native modifier target sets are disjoint. Preserve the original
    # source-specific item rarity and dimensional gear gates; each modifier
    # now draws from its own normalized one-item pool at the same 7.5% chance.
    # Ordinary dungeon and both Wild Hunt variants share exactly one pool.
    for rid, data, chest_ids, source in mods:
        require(not (targets & chest_ids), f"Overlapping chest targets: {targets & chest_ids}")
        targets.update(chest_ids)
        name = rid.split(":", 1)[1]
        dest_id = POOL if name == "dungeon" else "tmm:chests/swem/" + name
        native = read(jar, path_for(source, "loot_table"))
        draw = single_draw(native)
        out[path_for(dest_id, "loot_table")] = draw
        replacement = copy.deepcopy(data)
        replacement["table"] = dest_id
        replacement["conditions"].append({"condition": "minecraft:random_chance", "chance": CHANCE})
        out[path_for(rid, "loot_modifiers")] = replacement
        report.append({"modifier": rid, "source": source, "replacement": dest_id,
                       "targets": sorted(chest_ids), "entries": len(draw["pools"][0]["entries"]),
                       "native_expected_stacks": float(sum(w for _, w in weighted_native_entries(native)))})
    return out, {"native_modifiers": report, "targets": sorted(targets),
                 "dungeon_entries": len(out[path_for(POOL, "loot_table")]["pools"][0]["entries"]),
                 "preserved_nonchest_modifier": "swem:grass_drops"}

def enemy(rid, count, **extra):
    return dict(entity=rid, count=count, finalize_spawn=True, **extra)

def horsemen(count):
    # NBT mounts are a candidate only: upstream tracks the root entity.
    # Do not ship until the rider/horse completion and cleanup case passes.
    return dict(entity="minecraft:skeleton_horse", count=count, finalize_spawn=False,
                nbt={"Tame": 0, "Passengers": [{"id": "minecraft:skeleton",
                     "HandItems": [{"id": "minecraft:bow", "count": 1}, {}]}]})

def wave(*entities, ticks=1800):
    return {"entities": list(entities), "max_wave_time": ticks, "setup_time": 120}

def gateways():
    waves = [wave(horsemen(2)), wave(horsemen(4)),
             wave(enemy(FELSTEED, 2)),
             wave(enemy(FELSTEED, 3), enemy(KNIGHT, 2)),
             wave(horsemen(4), enemy(FELSTEED, 2), enemy(KNIGHT, 1), ticks=2400)]
    # No reward on individual waves. Native boss transformations may create
    # untracked successors: greater candidate remains held for phase QA.
    def gateway(waves, count, color, size):
        return {"type": "gateways:normal", "size": size, "color": color,
                "rules": {"spawn_range": 10, "leash_range": 40, "spacing": 56,
                          "remove_mobs_on_failure": True, "requires_nearby_player": True},
                "waves": waves, "rewards": [{"type": "gateways:loot_table", "loot_table": POOL,
                                            "rolls": count, "desc": "SWEM equestrian supplies"}],
                "failures": []}
    def recipe(name, middle):
        return {"type": "gateways:gate_recipe", "group": "tmm_wild_hunt",
                "pattern": [" B ", "LML", " E "],
                "key": {"B": {"item": "minecraft:bone"}, "L": {"item": "minecraft:leather"},
                        "M": {"item": middle}, "E": {"item": "minecraft:ender_pearl"}},
                "result": {"id": "gateways:gate_pearl"}, "gateway": "tmm:" + name}
    # Use infernal pumpkin for the greater recipe, not cheap bypass of the
    # native Sir Pumpkinhead summon. 20 draws is the proposed boss premium.
    return {
        "data/tmm/gateways/wild_hunt.json": gateway(waves, 10, "#736C94", "medium"),
        "data/tmm/gateways/wild_hunt_pumpkinhead.json": gateway(
            waves + [wave(enemy(SIR, 1), ticks=6000)], 20, "#C76825", "medium"),
        "data/tmm/recipe/gateways/wild_hunt.json": recipe("wild_hunt", "minecraft:iron_ingot"),
        "data/tmm/recipe/gateways/wild_hunt_pumpkinhead.json": recipe("wild_hunt_pumpkinhead", PUMPKIN)
    }

def verify_chaos(jar):
    lang = read(jar, f"assets/{NAMESPACE}/lang/en_us.json")
    for rid in (FELSTEED, KNIGHT, SIR):
        ns, name = rid.split(":")
        require(f"entity.{ns}.{name}" in lang, f"Missing exact entity lang key: {rid}")
    ns, name = PUMPKIN.split(":")
    require(f"block.{ns}.{name}" in lang or f"item.{ns}.{name}" in lang,
            f"Missing exact recipe ingredient lang key: {PUMPKIN}")

def main():
    p = argparse.ArgumentParser()
    p.add_argument("--swem", type=Path, required=True)
    p.add_argument("--born-in-chaos", type=Path, required=True)
    p.add_argument("--out", type=Path, required=True, help="New empty review staging directory")
    args = p.parse_args()
    require(not args.out.exists() or (args.out.is_dir() and not any(args.out.iterdir())),
            "Refusing to overwrite any existing output")
    with checked_jar(args.swem, SWEM_SHA1) as swem, checked_jar(args.born_in_chaos, CHAOS_SHA1) as chaos:
        verify_chaos(chaos)
        files, report = overlay(swem)
        files.update(gateways())
    # All checks before writing. No index or shared integration mutations.
    for rel, value in sorted(files.items()):
        dest = args.out / "kubejs" / rel
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text(json.dumps(value, indent=2) + "\n", encoding="utf-8")
    report.update({"chance": CHANCE, "normal_rolls": 10, "greater_rolls": 20,
                   "swem_sha1": SWEM_SHA1, "born_in_chaos_sha1": CHAOS_SHA1,
                   "files": sorted(files), "status": "review candidate; not runtime accepted"})
    (args.out / "report.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(report, indent=2))

if __name__ == "__main__":
    main()
