#!/usr/bin/env python3
"""Targeted resource regression evidence from exact selected JARs; no game boot."""
import hashlib
import io
import json
import pathlib
import subprocess
import sys
import tomllib
import zipfile

from audit_worldgen_resources import parse_resource
from check_surface_density import MANIFEST, path_for
from download_mods import fetch_verified
from verify_first_party_dependency_closure import pinned_paths
from verify_botania_creative_bans import EXPECTED

ROOT = pathlib.Path(__file__).resolve().parents[1]
SLUGS = ("botania-revived", "irons-spells-n-spellbooks",
         "just-another-witchery-remake", "curios")

def member(z, name):
    if z.namelist().count(name) != 1 or z.getinfo(name).file_size > 2 * 1024 * 1024:
        raise ValueError("missing/duplicate/oversized resource: " + name)
    return z.read(name)

def audit(slug, z, surface):
    result = {}
    source_pin = "mods/" + slug + ".pw.toml"
    rows = [r for r in surface["entries"] if r["pin"] == source_pin]
    if rows:
        matches, changed = [], []
        for row in rows:
            path = path_for(row["id"]).removeprefix("kubejs/")
            try:
                actual, _ = parse_resource(member(z, path))
                (matches if actual == row["original"] else changed).append(row["id"])
            except (KeyError, ValueError):
                changed.append(row["id"])
        result["surface"] = {"unchanged": matches, "changed_or_missing": changed}
    if slug == "curios":
        name = "assets/curios/textures/slot/empty_curio_slot.png"
        png = member(z, name)
        slot = json.loads(member(z, "data/curios/curios/slots/curio.json"))
        result["icon"] = {"path": name, "sha256": hashlib.sha256(png).hexdigest(),
                          "png": png.startswith(b"\x89PNG\r\n\x1a\n"),
                          "native_reference": slot.get("icon")}
    if slug == "botania-revived":
        observed = {}
        for name, (kind, item, marker) in EXPECTED.items():
            path = "data/botania/recipe/creative/" + name + ".json"
            obj = json.loads(member(z, path))
            res = obj.get("result", {})
            val = res.get("components", {}).get("minecraft:custom_data", {}).get("creative")
            observed[name] = {"type": obj.get("type"), "output": res.get("id"),
                              "marker": val, "matches": obj.get("type") == kind
                              and res.get("id") == item and res.get("count") == 1
                              and (marker is None or (type(val) is type(marker) and val == marker))}
        known = {"data/botania/recipe/creative/" + name + ".json" for name in EXPECTED}
        extra = []
        for path in z.namelist():
            if not path.startswith("data/") or "/recipe/" not in path or not path.endswith(".json") or path in known:
                continue
            obj, _ = parse_resource(member(z, path))
            if not isinstance(obj, dict): continue
            res = obj.get("result", {})
            if not isinstance(res, dict): continue
            item = res.get("id", res.get("item"))
            marker = res.get("components", {}).get("minecraft:custom_data", {}).get("creative")
            if item in {"botania:creative_pool", "botania:corporea_spark_creative"} or (item == "botania:mana_tablet" and marker):
                extra.append(path)
        result["creative"] = {"six": observed, "additional_direct_results": sorted(extra),
                              "infrangible_platform_present": "data/botania/recipe/creative/terra_plate/infrangible_platform.json" in z.namelist()}
    return result

def main():
    pins = pinned_paths(ROOT)
    surface = json.loads((ROOT / MANIFEST).read_text())
    reports = {}
    for slug in SLUGS:
        try:
            p = pins[slug]
            pin = tomllib.loads(p.read_text())
            binary = fetch_verified(pin)
            with zipfile.ZipFile(io.BytesIO(binary)) as z:
                reports[slug] = {"filename": pin["filename"], "pin_sha256": hashlib.sha256(p.read_bytes()).hexdigest(),
                                 "jar_sha512": hashlib.sha512(binary).hexdigest(), **audit(slug, z, surface)}
        except Exception as exc:
            reports[slug] = {"hold": type(exc).__name__ + ": " + str(exc)[:250]}
        print("RESOURCE_AUDIT", slug, json.dumps(reports[slug], sort_keys=True), flush=True)
    out = {"source": subprocess.check_output(["git","rev-parse","HEAD"], text=True).strip(), "rows": reports}
    pathlib.Path(sys.argv[1]).write_text(json.dumps(out, indent=2, sort_keys=True) + "\n")

if __name__ == "__main__":
    main()
