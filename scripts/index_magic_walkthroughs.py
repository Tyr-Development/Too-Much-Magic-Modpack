#!/usr/bin/env python3
"""Index candidate acquisition edges from local pinned jars and TMM recipes.

Pass a directory containing the original Packwiz filenames. No mod is executed.
This index is for source review, never a runtime registry or a reachability proof.
"""
import argparse
from collections import defaultdict
import hashlib
import json
from pathlib import Path
import re
import tomllib
import zipfile

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "docs/mod-capabilities/magic"
PIN = {"totemic": "fenns_totemic", "irons-spells": "irons-spells-n-spellbooks",
       "witchery-remake": "just-another-witchery-remake", "forbidden-magic": "jawr-forbidden-magic",
       "gaze-malum": "gaze-a-malum-addon", "psi-tweaks": "psitweaks"}
PACK = re.compile(r"kubejs/data/(?:(?:botania|eidolon_repraised|hexerei|irons_spellbooks|malum|neovitae|"
                  r"occultism|pastel|reliquary)/recipe/|tmm/recipe/(?:alkahestry|altar|hexerei|irons_spellbooks|"
                  r"mana_infusion|miner|orechid|ritual|spirit_fire|stonecutting)/)")
OUTPUT = set("result results output outputs output_item outputItem outputItems item_result guaranteed_outputs".split())
LIMITS = set(("tier minTier level duration bloodNeeded syphon ev_cost charge xp experience soulCost altar_power altarPower "
              "pentacle_id ritual_type craftType research requirement required_advancement required_type only_night "
              "required_constellation required_lumen required_fluid required_starlight mana spirits entity_to_sacrifice "
              "entity_to_convert entity_to_convert_into item_to_use neoforge:conditions conditions minDrain drain spiritus_costs focus_constellation weight fire_type xp_cost").split())
RESOURCE = re.compile(r"#?[a-z0-9_.-]+:[a-z0-9_./-]+$")


# Explicit removals in material_unification, material_processing_cleanup and
# silver_equipment_unification. Keep the evidence row, omit it as a producer.
REMOVED = {
    "occultism:crushing/iron_dust_from_ingot", "occultism:crushing/gold_dust_from_ingot",
    "malum:copper_ingot_from_nugget", "pastel:smelting/calcite_to_polished_calcite",
    "botania:botania_extras/smelting/charcoal_white_iridescent",
    "botania:botania_extras/smelting/charcoal_pink_iridescent",
} | {f"eidolon_repraised:{process}_{metal}_dust" for process in ("smelt", "blast") for metal in ("silver", "lead")}
REMOVED.update(f"embers:silver_{slot}" for slot in ("sword", "pickaxe", "axe", "shovel", "hoe"))
for process in ("smelting", "blasting"):
    REMOVED.update({f"neovitae:{process}/hellforged_ingot_from_dust",
                    f"occultism:{process}/netherite_scrap_from_dust",
                    f"neovitae:materials/{process}_netherite_scrap_dust"})


def compact(value):
    return json.dumps(value, ensure_ascii=False, separators=(",", ":"), sort_keys=True)


def stacks(value):
    """Read resource identifiers only in plausible ingredient or result fields."""
    if isinstance(value, str) and RESOURCE.fullmatch(value):
        yield value, 1
    elif isinstance(value, list):
        for child in value:
            yield from stacks(child)
    elif isinstance(value, dict):
        for key in ("id", "item", "tag", "name", "block", "fluid", "stack", "ingredient"):
            if key in value:
                for name, count in stacks(value[key]):
                    yield ("#" if key == "tag" else "") + name, value.get("count", value.get("amount", count))
                return
        for key in ("items", "children", "input", "inputs", "first", "second"):
            yield from stacks(value.get(key))


def display(value):
    if isinstance(value, dict) and value.get("type") == "neoforge:compound":
        return " | ".join(display(child) or compact(child) for child in value["children"])
    return " | ".join(name + ("*" + str(n) if n != 1 else "") for name, n in stacks(value))


def ingredients(recipe):
    out = []
    grid = recipe.get("grid", recipe)
    if isinstance(grid, dict) and isinstance(grid.get("key"), dict):
        for symbol, val in sorted(grid["key"].items()):
            count = sum(row.count(symbol) for k in ("pattern", "relay_pattern") for row in grid.get(k, []))
            out.append(f"{count or 1}×({display(val) or compact(val)})")
    for key, val in recipe.items():
        if key in OUTPUT | LIMITS | {"type", "key", "grid", "pattern", "ritual_dummy", "effects", "group", "effect", "texture", "output_modifiers"}:
            continue
        if key == "ingredients" and isinstance(val, dict) and "first" in val:
            val = [val.get("first"), val.get("second")]
        if key == "ritual_events":
            val = [e.get("items", []) for e in val if e.get("type") == "witchery:consume_items"]
        parts = val if isinstance(val, list) else [val]
        for part in parts:
            values = display(part)
            if values:
                out.append(key + "=" + values)
    return " + ".join(out)


def edge(data):
    gains = [s for key in sorted(OUTPUT) for s in stacks(data.get(key))]
    if data.get("type") == "reliquary:alkahestry_crafting":
        gains.extend((name, data.get("result_count", 1)) for name, _ in stacks(data.get("ingredient")))
    if data.get("type") == "rootsclassic:ritual":
        gains.extend(stacks(data.get("effectConfig", {}).get("result")))
    limits = {k: data[k] for k in LIMITS & data.keys() if data[k] not in (None, [], "")}
    if isinstance(data.get("result"), dict) and "weight" in data["result"]:
        limits["result_weight"] = data["result"]["weight"]
    return gains, ingredients(data), compact(limits) if limits else ""


def write(directory, name, rows):
    directory.mkdir(parents=True, exist_ok=True)
    with (directory / name).open("w", encoding="utf-8", newline="\n") as stream:
        for row in rows:
            line = "\t".join(str(x) if x != "" else "-" for x in row)
            if "\n" in line or "\r" in line or line.count("\t") != len(row)-1:
                raise ValueError(f"Malformed row in {name}")
            stream.write(line + "\n")


def scan(jars, root=ROOT, out=OUT):
    spec = json.loads((root / "manifest/quest_chapters.json").read_text(encoding="utf-8"))
    names = json.loads((root / "manifest/magic_walkthroughs.json").read_text(encoding="utf-8"))
    tasks = json.loads((root / "manifest/quest_content_resolved.json").read_text(encoding="utf-8"))["quests"]
    claims = {r["criterion"]["id"]: r["quest_id"] for r in tasks
              if r["chapter"] in names and r["criterion"]["type"] == "item"}
    recipes, models, loot = {}, defaultdict(set), defaultdict(set)
    pins = [["chapter", "mod", "filename", "hash", "native_recipes", "model_paths"]]
    for chapter in spec["chapters"]:
        if chapter["name"] not in names:
            continue
        for mod in chapter["mod_ids"]:
            path = root / "mods" / (PIN.get(mod, mod) + ".pw.toml")
            pin = tomllib.loads(path.read_text(encoding="utf-8"))
            f = jars / pin["filename"]
            alg = pin["download"]["hash-format"]
            with f.open("rb") as fh:
                digest = hashlib.file_digest(fh, alg).hexdigest()
            if digest != pin["download"]["hash"]:
                raise ValueError(f"Wrong pin for {mod}")
            nr = nm = 0
            with zipfile.ZipFile(f) as binary:
                for entry in binary.namelist():
                    m = re.fullmatch(r"assets/([^/]+)/models/item/(.+)\.json", entry)
                    if m:
                        models[":".join(m.groups())].add(mod)
                        nm += 1
                    match = re.fullmatch(r"data/([^/]+)/(recipe|loot_table)/(.+)\.json", entry)
                    if not match:
                        continue
                    namespace, category, suffix = match.groups()
                    key = f"{namespace}:{suffix}"
                    if category == "recipe":
                        if key in recipes:
                            raise ValueError(f"Conflicting native recipe {key}")
                        recipes[key] = mod, json.loads(binary.read(entry))
                        nr += 1
                    else:
                        for name in re.findall(rb'"name"\s*:\s*"([a-z0-9_.-]+:[a-z0-9_./-]+)"', binary.read(entry)):
                            loot[name.decode()].add(key)
            pins.append([chapter["name"], mod, f.name, alg + ":" + digest, nr, nm])
    table = tomllib.loads((root / "index.toml").read_text(encoding="utf-8"))
    matched = 0
    for rec in table["files"]:
        if not PACK.match(rec["file"]) or not rec["file"].endswith(".json"):
            continue
        f = root / rec["file"]
        raw = f.read_bytes()
        if hashlib.new(rec.get("hash-format", table["hash-format"]), raw).hexdigest() != rec["hash"]:
            raise ValueError(f"Wrong override {f}")
        key = rec["file"][len("kubejs/data/"):-5].replace("/recipe/", ":")
        recipes[key] = "TMM", json.loads(raw)
        matched += 1
    by_file, direct = defaultdict(list), defaultdict(set)
    for key, (mod, rec) in sorted(recipes.items()):
        results, parts, cost = edge(rec)
        is_disabled = any(c.get("type") == "neoforge:false" for c in rec.get("neoforge:conditions", []))
        row = [key, rec.get("type", ""), " + ".join(f"{i}*{n}" for i, n in results), parts, cost]
        if key in REMOVED:
            row[-1] = "KubeJS removal " + (cost or "{}")
            is_disabled = True
        by_file[mod].append(row)
        if not is_disabled:
            for item, _ in results:
                direct[item].add(key)
    for mod, rows in by_file.items():
        write(out, mod+".tsv", [["recipe", "type", "candidate_outputs", "input_references", "gate_fields"], *rows])
    write(out, "pins.tsv", pins)
    inventory = [["model_path", "source", "candidate_recipes", "loot_references", "item_task"]]
    for item, owners in sorted(models.items()):
        inventory.append([item, " ".join(sorted(owners)), " ".join(sorted(direct[item])),
                          " ".join(sorted(loot[item])), claims.get(item, "")])
    for filename, subset in (("inventory-a-m.tsv", True), ("inventory-n-z.tsv", False)):
        write(out, filename, [inventory[0], *(r for r in inventory[1:] if (r[0][0] < "n") == subset)])
    with_recipe = sum(bool(r[2]) for r in inventory[1:])
    loot_only = sum(bool(r[3]) and not r[2] for r in inventory[1:])
    print(f"{len(pins)-1} pins, {matched} pack records, {len(recipes)} resulting recipe keys")
    print(f"{len(models)} model paths, {with_recipe} recipe candidates, {loot_only} loot only")
    print("Task items needing non-recipe review", sorted(set(claims) - {k for k, v in direct.items() if v}))


if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("jars", type=Path)
    scan(cli.parse_args().jars)
