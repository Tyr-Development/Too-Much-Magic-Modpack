#!/usr/bin/env python3
"""#910: offline compatibility checks only; no game loading or full-pack downloads."""
import argparse
import hashlib
import io
import json
from pathlib import Path
import tomllib
import zipfile

from audit_worldgen_resources import read_pins
from download_mods import fetch_verified

ROOT = Path(__file__).resolve().parents[1]
BIOMES = [
    "betterend:amber_land",
    "betterend:chorus_forest",
    "betterend:dry_shrubland",
    "betterend:foggy_mushroomland",
    "betterend:glowing_grasslands",
    "betterend:lantern_woods",
    "betterend:neon_oasis",
    "betterend:shadow_forest",
    "betterend:umbrella_jungle"
]
TARGETS = {
    "dragon-survival": ("dragonsurvival", "treasure_end", "is_treasure_end_spawn"),
    "l_enders-cataclysm": ("cataclysm", "ruined_citadel", "has_structure/ruined_citadel_biomes"),
    "goety": ("goety", "final_terminal", "has_structure/final_terminal"),
}
VANILLA = {"minecraft:end_highlands", "minecraft:end_midlands"}

def tag_path(namespace, key):
    return f"data/{namespace}/tags/worldgen/biome/{key}.json"

def static():
    index_bytes = (ROOT / "index.toml").read_bytes()
    assert hashlib.sha256(index_bytes).hexdigest() == tomllib.loads((ROOT / "pack.toml").read_text())["index"]["hash"]
    indexed = {row["file"]: row["hash"] for row in tomllib.loads(index_bytes.decode())["files"]}
    assert len(BIOMES) == len(set(BIOMES)) == 9
    for ns, structure, key in TARGETS.values():
        path = "kubejs/" + tag_path(ns, key)
        raw = (ROOT / path).read_bytes()
        assert json.loads(raw) == {"replace": False, "values": BIOMES}, path
        assert indexed[path] == hashlib.sha256(raw).hexdigest(), path
        assert not (ROOT / f"kubejs/data/{ns}/worldgen/structure/{structure}.json").exists(), "Unexpected structure override"
        print("PASS additive biome tag:", path)
    print("PASS: three scoped compatibility tags, no structure definition edits; packwiz hashes")

def read_json(jar, name):
    return json.loads(jar.read(name))

def verify_jars():
    slugs = ["betterend-new-dawn", *TARGETS, "ars-additions"]
    paths = [f"mods/{slug}.pw.toml" for slug in slugs]
    pins = read_pins(ROOT, "server", paths)
    assert len(pins) == len(paths)
    by_path = {pin["pin"]: filename for filename, pin in pins.items()}

    def archive(slug):
        p = f"mods/{slug}.pw.toml"
        pin = tomllib.loads((ROOT / p).read_text())
        assert by_path[p] == pin["filename"]
        data = fetch_verified(pin)
        print("HASH VERIFIED:", pin["filename"], flush=True)
        return zipfile.ZipFile(io.BytesIO(data))

    with archive("betterend-new-dawn") as jar:
        native = read_json(jar, tag_path("minecraft", "has_structure/end_city"))["values"]
        assert sorted(x for x in native if isinstance(x, str) and x.startswith("betterend:")) == sorted(BIOMES)
        for biome in BIOMES:
            assert f"data/betterend/worldgen/biome/{biome.split(':')[1]}.json" in jar.namelist(), biome
    for slug, (ns, structure, key) in TARGETS.items():
        with archive(slug) as jar:
            definition = read_json(jar, f"data/{ns}/worldgen/structure/{structure}.json")
            assert definition["biomes"] == f"#{ns}:{key}", definition
            native = read_json(jar, tag_path(ns, key))
            assert VANILLA <= set(native["values"]), native
            print("PASS native structure and biome tag:", f"{ns}:{structure}", native, flush=True)
            if slug == "dragon-survival":
                pool = read_json(jar, f"data/{ns}/worldgen/template_pool/treasure_end_spawn_pool.json")
                locations = {x["element"]["location"] for x in pool["elements"]}
                assert {f"{ns}:treasure_end/treasure_end_spin", f"{ns}:treasure_end/treasure_end_soul"} <= locations
                print("PASS both native Dragon Survival treasure variants", flush=True)
    with archive("ars-additions") as jar:
        native = read_json(jar, tag_path("ars_additions", "has_structure/nexus_tower"))
        assert "#minecraft:has_structure/end_city" in native["values"], native
        print("PASS Ars Additions Nexus Tower already inherits End City compatibility", flush=True)
    print("PASS exact five-archive scope; terrain, code-driven placement, effective load order and other mods remain unverified")

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--verify-jars", action="store_true")
    args = parser.parse_args()
    static()
    if args.verify_jars:
        verify_jars()
