#!/usr/bin/env python3
"""Reproduce the tested C3 terrain router locally; original TMM logic only.
No game, network, or shipped upstream resources. Default operation verifies in memory.
"""
import argparse
import io
import os
import tempfile
import tomllib
import copy
import hashlib
import json
import zipfile
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
CONTRACT = ROOT / "manifest/infinity-compat.json"

LOW=-64
HIGH=-48
PACK="tmm-cave-router"
TARGET="data/infinity_cave/worldgen/noise_settings/overworld.json"
FIELDS={"barrier","fluid_level_floodedness","fluid_level_spread","lava","temperature","vegetation","continents","erosion","depth","ridges","initial_density_without_jaggedness","final_density","vein_toggle","vein_ridged","vein_gap"}

def choose(lo,hi,inside,outside):
    return {"type":"minecraft:range_choice","input":"minecraft:y","min_inclusive":lo,"max_exclusive":hi,"when_in_range":inside,"when_out_of_range":outside}

def gradient(start,end):
    return {"type":"minecraft:y_clamped_gradient","from_y":LOW,"to_y":HIGH,"from_value":start,"to_value":end}

def pair(op,a,b):
    return {"type":"minecraft:"+op,"argument1":a,"argument2":b}

def splice(deep,upper):
    # Branch selection outside the transition avoids evaluating the other provider.
    # Do not wrap the Y-dependent selection in a 2D cache.
    blended=pair("add",pair("mul",gradient(1,0),deep),pair("mul",gradient(0,1),upper))
    return choose(-4096,LOW,deep,choose(LOW,HIGH,blended,upper))

def make_settings(infinity,tectonic):
    if infinity["noise"]!={"min_y":-128,"height":384,"size_horizontal":1,"size_vertical":2} or tectonic["noise"]!={"min_y":-64,"height":384,"size_horizontal":1,"size_vertical":2}:
        raise ValueError("unreviewed noise range/cell settings")
    i=infinity["noise_router"];t=tectonic["noise_router"]
    if set(i)!=FIELDS or set(t)-FIELDS!={"preliminary_surface_level"} or not FIELDS<=set(t):
        raise ValueError("unreviewed router fields")
    for k in set(infinity)-{"noise","noise_router","surface_rule"}:
        if infinity[k]!=tectonic[k]:
            raise ValueError("unreviewed settings difference: "+k)
    # Preserve the exact holder identity and all other native settings. The extra
    # future-version preliminary_surface_level key is not part of the 1.21.1 router.
    result=copy.deepcopy(infinity)
    result["noise"]["height"]=448
    result["noise_router"]={k:splice(i[k],t[k]) for k in sorted(FIELDS)}
    ir=infinity["surface_rule"]["sequence"];tr=tectonic["surface_rule"]["sequence"]
    if len(ir)!=7 or len(tr)!=3 or ir[0]!=tr[0]:
        raise ValueError("unreviewed surface rule structure")
    if ir[0]["if_true"]["true_at_and_below"]!={"above_bottom":0}:
        raise ValueError("bedrock floor must be bottom-relative")
    cave_rules=ir[1:5]
    if not all(r["if_true"]["type"]=="minecraft:biome" and all(b.startswith("infinity_cave:") for b in r["if_true"]["biome_is"]) for r in cave_rules):
        raise ValueError("unreviewed custom cave material rules")
    # Retain exactly one bottom-relative floor; cave material rules are evaluated
    # only below the transition's upper edge. All other material rules remain Tectonic.
    below={"type":"minecraft:not","invert":{"type":"minecraft:y_above","anchor":{"absolute":HIGH},"surface_depth_multiplier":0,"add_stone_depth":False}}
    result["surface_rule"]={"type":"minecraft:sequence","sequence":[copy.deepcopy(tr[0]),{"type":"minecraft:condition","if_true":below,"then_run":{"type":"minecraft:sequence","sequence":copy.deepcopy(cave_rules)}},*copy.deepcopy(tr[1:])]}
    return result


def verify(path, digest):
    if not path.is_file() or path.is_symlink():
        raise ValueError("missing or nonregular exact provider: "+path.name)
    with path.open("rb") as stream:
        if hashlib.file_digest(stream, "sha512").hexdigest()!=digest:
            raise ValueError("exact pin mismatch "+path.name)
    with zipfile.ZipFile(path) as z:
        if z.testzip() is not None:
            raise ValueError("CRC failure "+path.name)

def mod_ids(root):
    def visit(z, depth):
        if depth > 5:
            raise ValueError("nested provider depth exceeded")
        ids=set()
        for meta in ("META-INF/neoforge.mods.toml", "META-INF/mods.toml"):
            if meta in z.namelist():
                ids.update(m["modId"] for m in tomllib.loads(z.read(meta).decode("utf-8-sig")).get("mods", []))
                break
        if "META-INF/jarjar/metadata.json" in z.namelist():
            for entry in json.loads(z.read("META-INF/jarjar/metadata.json"))["jars"]:
                info=z.getinfo(entry["path"])
                if info.file_size>64*1024*1024:
                    raise ValueError("nested provider too large")
                with zipfile.ZipFile(io.BytesIO(z.read(info))) as child:
                    ids.update(visit(child, depth+1))
        return ids
    ids=set()
    for jar in sorted(root.glob("*.jar")):
        with zipfile.ZipFile(jar) as z:
            ids.update(visit(z, 0))
    return ids

def lithosphere_settings(infinity, upper):
    """Independent A4 oracle for the router. Utilities supplies vanilla aliases in memory."""
    if (upper["noise"]!={"min_y":-64,"height":576,"size_horizontal":1,"size_vertical":2}
            or set(upper["noise_router"])!=FIELDS):
        raise ValueError("unreviewed Lithosphere settings")
    deep=copy.deepcopy(infinity)
    climate=deep["noise_router"]
    for field in ("continents","erosion","ridges","depth"):
        if climate[field]!="minecraft:overworld/"+field:
            raise ValueError("unexpected deep climate field "+field)
        climate[field]="tyr_utilities:infinity/overworld/"+field
    temperature=climate["temperature"]
    for field in ("shift_x","shift_z"):
        if temperature[field]!="minecraft:"+field:
            raise ValueError("unexpected temperature shift")
        temperature[field]="tyr_utilities:infinity/"+field
    if temperature["noise"]!="minecraft:temperature":
        raise ValueError("unexpected temperature noise")
    temperature["noise"]="tyr_utilities:infinity_temperature"
    normalized=copy.deepcopy(upper)
    normalized["noise"]["height"]=384
    normalized["noise_router"]["preliminary_surface_level"]=None
    normalized["spawn_target"]=deep["spawn_target"]
    combined=make_settings(deep,normalized)
    combined["spawn_target"]=upper["spawn_target"]
    combined["noise"]["height"]=640
    return combined

def generate_bytes(root, contract):
    terrain=contract.get("terrain","tectonic")
    rows=contract["providers"]
    providers={row["slug"]:row for row in rows}
    if (contract["schema"]!=1 or contract["transition"]!=[LOW,HIGH]
            or contract["target"]!=TARGET or len(rows)!=5
            or terrain not in {"tectonic","lithosphere"}
            or set(providers)!={"infinity-cave",terrain,"lithostitched","alexs-caves-continued","codxlib"}):
        raise ValueError("unreviewed terrain provider contract")
    for row in rows:
        if Path(row["filename"]).name!=row["filename"]:
            raise ValueError("invalid provider filename")
        verify(root/row["filename"],row["sha512"])
    ids=mod_ids(root)
    conflict="tectonic" if terrain=="lithosphere" else "mr_lithosphere"
    if conflict in ids or ids & set(contract["excluded_mod_ids"]):
        raise ValueError("conflicting terrain provider")
    with zipfile.ZipFile(root/providers["infinity-cave"]["filename"]) as z:
        infinity=json.loads(z.read("resourcepacks/infinity_cave/"+TARGET))
        dim=json.loads(z.read("resourcepacks/infinity_cave/data/minecraft/dimension_type/overworld.json"))
        if (dim["min_y"],dim["height"],dim["logical_height"])!=(-128,448,448):
            raise ValueError("unexpected extended dimension")
    with zipfile.ZipFile(root/providers[terrain]["filename"]) as z:
        path="data/minecraft/worldgen/noise_settings/overworld.json"
        if terrain=="lithosphere":
            if "mr_lithosphere" not in ids:
                raise ValueError("missing Lithosphere provider")
            settings=lithosphere_settings(infinity,json.loads(z.read(path)))
        else:
            tectonic=json.loads(z.read("resourcepacks/tectonic/"+path))
            overlays=[n for n in z.namelist() if n.startswith("resourcepacks/tectonic/overlay.") and n.endswith("/"+path)]
            reviewed={"overlay.26_1","overlay.26_2","overlay.clifftree","overlay.terratonic","overlay.terratonic_26_2"}
            if any(n.split("/")[2] not in reviewed for n in overlays):
                raise ValueError("unreviewed noise settings root overlay")
            settings=make_settings(infinity,tectonic)
    raw=(json.dumps(settings,indent=2,sort_keys=True)+"\n").encode("utf-8")
    digest=hashlib.sha256(raw).hexdigest()
    if digest!=contract["expected_router_sha256"]:
        raise ValueError("generated router differs from validated digest: "+digest)
    return raw

def write_local(output, raw):
    # Explicit local-only destination, never the source or Packwiz index.
    if output.exists() or output.is_symlink():
        raise ValueError("refuse to overwrite existing output")
    output.parent.mkdir(parents=True,exist_ok=True)
    with tempfile.TemporaryDirectory(prefix=".tmm-router-",dir=output.parent) as tmp:
        stage=Path(tmp)/"pack"; stage.mkdir()
        target=stage/TARGET; target.parent.mkdir(parents=True)
        target.write_bytes(raw)
        (stage/"pack.mcmeta").write_text(json.dumps({"pack":{"pack_format":48,"description":"Locally generated TMM Infinity Cave / Tectonic compatibility"}},indent=2)+"\n")
        if output.exists() or output.is_symlink():
            raise ValueError("output appeared during generation")
        os.rename(stage,output)

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mods",type=Path,required=True)
    parser.add_argument("--contract",type=Path,default=CONTRACT)
    parser.add_argument("--output",type=Path,help="optional new local datapack directory; never distribute generated files")
    args=parser.parse_args()
    contract=json.loads(args.contract.read_text())
    raw=generate_bytes(args.mods,contract)
    if args.output:
        if contract.get("terrain")=="lithosphere":
            raise ValueError("Lithosphere requires the Utilities in-memory dimension and climate resources")
        if args.output.resolve().is_relative_to(ROOT.resolve()):
            raise ValueError("local output must be outside repository checkout")
        write_local(args.output,raw)
    print("PASS exact "+contract.get("terrain","tectonic")+" router SHA256 "+hashlib.sha256(raw).hexdigest())

if __name__=="__main__":
    main()
