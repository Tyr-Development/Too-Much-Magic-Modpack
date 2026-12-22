#!/usr/bin/env python3
"""Rebuild approved houses in temp, convert, and emit candidate config. No install."""
import argparse
import hashlib
import importlib.util
import json
import shutil
import tempfile
from pathlib import Path
from convert_structure import convert

ROOT=Path(__file__).resolve().parents[3]
DONORS=ROOT/"research/prefab-donors"
spec=importlib.util.spec_from_file_location("source_builder", DONORS/"stage_all_houses_qa.py")
builder=importlib.util.module_from_spec(spec); spec.loader.exec_module(builder)

def run(output):
    if output.exists(): raise FileExistsError(output)
    # Preserve source IDs, current approved generators and canonical choice titles.
    _,houses=builder.load_catalog(native=True)
    meta=json.loads(Path(__file__).with_name("tmm-house-anchors.json").read_text())
    choices={x["house"]:x["title"] for x in json.loads((ROOT/"manifest/starter_home_choices.json").read_text())["choices"]}
    kits=json.loads((DONORS/"starter-kits.json").read_text())
    if set(kits)!=set(meta): raise ValueError("Starter kit inventory drift")
    if set(meta)!=set(h["id"] for h in houses): raise ValueError("Anchor inventory drift")
    with tempfile.TemporaryDirectory(prefix="tyr-prefab-convert-") as tmp:
        work=Path(tmp)/"donors"
        shutil.copytree(DONORS,work,ignore=shutil.ignore_patterns("prefab-extension","__pycache__","local-audit.json"))
        sources=builder.build_previews(houses,work)
        dest=Path(tmp)/"candidate"; config=dest/"config/tyr_prefab"; config.mkdir(parents=True)
        entries=[]; reports=[]
        for source in sources:
            key=source["id"]; anchor=meta[key]
            data,report=convert(source["_nbt_path"],choices[key],anchor["grade"],anchor["front"],
                                kits=kits[key],window_glass="crystalix:clear_crystalix_glass")
            if report["raw_nbt_sha256"]!=source["raw_sha256"]: raise ValueError("Input changed")
            filename=key+".gz"; (config/filename).write_bytes(data)
            entries.append(dict(id="tmm:"+key,name=choices[key],file=filename,
                sha256=report["native_sha256"],picture="prefab:textures/item/item_house.png",preserveOmitted=True))
            if key=="dwarven_foundry":
                policy=json.loads((work/"design/dwarven-foundry-v1/shaft-placement-policy.json").read_text())
                def relative(pos): return [x-y for x,y in zip(pos,report["anchor"])]
                entries[-1]["mineShaft"]=dict(hatch=relative(policy["hatch"]),
                    bottomLadder=relative(policy["templateBottomLadder"]),
                    ladderFacing=policy["ladderFacing"],includeChest=False)
            reports.append(dict(id=key,**report,anchor_evidence=anchor["evidence"]))
        if len(entries)!=len(houses) or sum(x["expanded_bytes"] for x in reports)>192*1024*1024:
            raise ValueError("Catalog limit exceeded")
        (config/"houses.json").write_text(json.dumps(dict(schema=1,houses=entries),indent=2)+"\n")
        (dest/"conversion-report.json").write_text(json.dumps(dict(status="OFFLINE_CONVERSION_ONLY",houses=reports,
            note="Native blockstate/rotation, claims, grade/entrance, BE loading, shaft and game UI not accepted; generic thumbnail is placeholder."),indent=2)+"\n")
        # Donor licenses accompany converted candidate content.
        notices=dest/"licenses"; notices.mkdir()
        shutil.copyfile(DONORS/"design/hearthkeeper-v1/LICENSE.txt",notices/"hearthkeeper-MIT.txt")
        shutil.copyfile(DONORS/"design/arcane-forge-v1/LICENSE-MIMICRY",notices/"arcane-forge-MIT.txt")
        shutil.copytree(dest,output)
        print(json.dumps(dict(converted=len(entries),entries=sum(x["entries"] for x in reports),block_entities=sum(x["block_entities"] for x in reports),expanded_bytes=sum(x["expanded_bytes"] for x in reports)),indent=2))
if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("output",type=Path);run(p.parse_args().output)
