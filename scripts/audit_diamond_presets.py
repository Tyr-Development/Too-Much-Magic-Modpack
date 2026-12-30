"""Offline cross-check of authored stock against Minecraft 1.21.1 and five exact providers."""
import argparse
from collections import defaultdict
from hashlib import new
from itertools import permutations
import json
from pathlib import Path
import tomllib
import zipfile

ROOT = Path(__file__).resolve().parents[1]
PENDING = ROOT / "integration/pending/diamond-stock/diamond_stock.json"
LIVE = ROOT / "config/tyr_economy/diamond_stock.json"
PROVIDERS = ("apothic-enchanting", "ars-nouveau", "corail-tombstone", "evilcraft", "primal-magick")
VANILLA_SHA1 = "30c73b1c5da787909b2f73340419fdf13b9def88"


def catalog():
    if PENDING.exists() == LIVE.exists():
        raise ValueError("Expected exactly one copy of diamond_stock.json")
    return json.loads((LIVE if LIVE.exists() else PENDING).read_text(encoding="utf8"))


def providers(client, folder):
    if new("sha1", client.read_bytes()).hexdigest() != VANILLA_SHA1:
        raise ValueError("Expected Mojang 1.21.1 client archive")
    yield client
    for slug in PROVIDERS:
        pin = tomllib.loads((ROOT / f"mods/{slug}.pw.toml").read_text())
        jar = folder / pin["filename"]
        d = pin["download"]
        if new(d["hash-format"], jar.read_bytes()).hexdigest() != d["hash"]:
            raise ValueError(f"Wrong pin for {slug}")
        yield jar


def read_definitions(files):
    definitions = {}
    tags = {"item": defaultdict(list), "enchantment": defaultdict(list)}
    for file in files:
        with zipfile.ZipFile(file) as jar:
            for path in jar.namelist():
                if not path.startswith("data/") or not path.endswith(".json"):
                    continue
                _, ns, rel = path[:-5].split("/", 2)
                if rel.startswith("enchantment/"):
                    definitions[ns + ":" + rel.split("/", 1)[1]] = json.loads(jar.read(path))
                elif rel.startswith(("tags/item/", "tags/enchantment/")):
                    _, kind, tag = rel.split("/", 2)
                    dst = tags[kind][ns + ":" + tag]
                    record = json.loads(jar.read(path))
                    if record.get("replace"):
                        dst.clear()
                    dst.extend(record["values"])
                    for removed in record.get("remove", []):
                        if removed in dst:
                            dst.remove(removed)
    return definitions, tags


def matches(key, expr, tags):
    if isinstance(expr, list):
        return any(matches(key, part, tags) for part in expr)
    if isinstance(expr, dict):
        if expr.get("type") == "neoforge:or":
            return matches(key, expr["values"], tags)
        expr = expr["id"]
    if expr.startswith("#"):
        return matches(key, tags[expr[1:]], tags)
    return expr == key


def audit(files):
    definitions, tags = read_definitions(files)
    levels = pairs = 0
    for slot, alternatives in catalog()["slots"].items():
        for entry in alternatives:
            ench = entry["enchantments"]
            for key, level in ench.items():
                info = definitions[key]
                if not (1 <= level <= info["max_level"] and
                        matches("minecraft:diamond_" + slot, info["supported_items"], tags["item"])):
                    raise ValueError((entry["name"], key, level, slot))
                if matches(key, "#primalmagick:rune_exclusive_enchantments", tags["enchantment"]):
                    raise ValueError(("Rune-only", key))
                levels += 1
            for key, other in permutations(ench, 2):
                if matches(other, definitions[key].get("exclusive_set", []), tags["enchantment"]):
                    raise ValueError((entry["name"], key, other))
                pairs += 1
    print(f"Verified {levels} assignments and {pairs} directed compatibility checks")
    print("Static data only. The loaded registry and exact paid stack need live verification.")


if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("client", type=Path)
    cli.add_argument("providers", type=Path)
    args = cli.parse_args()
    audit(providers(args.client, args.providers))
