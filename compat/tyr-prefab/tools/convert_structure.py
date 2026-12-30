#!/usr/bin/env python3
"""Offline vanilla structure -> native Prefab 1.0.9 scanner JSON. No world writes.
Uses nbtlib to retain typed SNBT including item components and inventory slots.
"""
import argparse
import gzip
import hashlib
import json
import math
from pathlib import Path

import nbtlib
from native_geometry import validate_construction_bounds

FACES = {"north": (0, -1), "east": (1, 0), "south": (0, 1), "west": (-1, 0)}
AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air"}
FORBIDDEN = {"minecraft:command_block", "minecraft:chain_command_block",
             "minecraft:repeating_command_block", "minecraft:structure_block", "minecraft:jigsaw"}

# Minecraft 1.21.1 DyeColor texture diffuse colors, without the alpha byte.
DYE_RGB = {
    "white": 0xF9FFFE, "orange": 0xF9801D, "magenta": 0xC74EBD, "light_blue": 0x3AB3DA,
    "yellow": 0xFED83D, "lime": 0x80C71F, "pink": 0xF38BAA, "gray": 0x474F52,
    "light_gray": 0x9D9D97, "cyan": 0x169C9C, "purple": 0x8932B8, "blue": 0x3C44AA,
    "brown": 0x835432, "green": 0x5E7C16, "red": 0xB02E26, "black": 0x1D1D21,
}


def apply_crystalix_windows(root):
    # Crystalix 3.0.3 selects the translucent colored texture with transparent=false.
    # Color is per block entity, even when many windows share one palette entry.
    tints = {}
    for index, state in enumerate(root["palette"]):
        material = str(state["Name"])
        if material.startswith("minecraft:") and material.endswith("_stained_glass"):
            dye = material.removeprefix("minecraft:").removesuffix("_stained_glass")
            tints[index] = DYE_RGB[dye]
            state["Properties"] = nbtlib.Compound(transparent=nbtlib.String("false"))
        elif material != "minecraft:glass":
            continue
        state["Name"] = nbtlib.String("crystalix:clear_crystalix_glass")
    for block in root["blocks"]:
        color = tints.get(int(block["state"]))
        if color is not None:
            block["nbt"] = nbtlib.Compound(id=nbtlib.String("crystalix:glass_tile"),
                                           color=nbtlib.Int(color))


def offset(pos, anchor):
    x, y, z = (int(p)-int(a) for p,a in zip(pos,anchor,strict=True))
    return dict(northOffset=max(z,0),southOffset=max(-z,0),
                eastOffset=max(-x,0),westOffset=max(x,0),heightOffset=y)

def inverse(o):
    return (o["westOffset"]-o["eastOffset"],o["heightOffset"],
            o["northOffset"]-o["southOffset"])

def geometry(size, grade, face):
    w,h,l=size
    if not 0 <= grade < h or face not in FACES:
        raise ValueError("Invalid grade or facing")
    # Native clear extends counter-clockwise and opposite from its starting corner.
    # The external clicked anchor is at the center of the authored front, one block outside.
    anchor,corner,width,length={
        "north":((w//2,grade,-1),(w-1,0,0),w,l),
        "east":((w,grade,l//2),(w-1,0,l-1),l,w),
        "south":((w//2,grade,l),(0,0,l-1),w,l),
        "west":((-1,grade,l//2),(0,0,0),l,w)
    }[face]
    clear={"shape":{"width":width,"height":h-1,"length":length,"direction":face},
           "startingPosition":offset(corner,anchor)}
    return anchor,clear

def convert(path, name, grade, face, *, kits=(), crystalix_windows=False, house_id=None):
    if path.stat().st_size > 8*1024*1024:
        raise ValueError("Compressed NBT exceeds 8 MiB")
    with gzip.open(path,"rb") as stream:
        raw=stream.read(32*1024*1024+1)
    if len(raw)>32*1024*1024:
        raise ValueError("Expanded NBT exceeds 32 MiB")
    import io
    root=nbtlib.File.parse(io.BytesIO(raw))
    if int(root["DataVersion"])!=3955 or "palettes" in root or root.get("entities"):
        raise ValueError("Expected 1.21.1 single palette, no entity spawns")
    size=tuple(int(x) for x in root["size"])
    if len(size)!=3 or any(x<1 or x>128 for x in size) or math.prod(size)>500000:
        raise ValueError("Invalid house volume")
    anchor,clear=geometry(size,grade,face)
    if kits:
        from starter_kits import stock
        stock(root, kits)
    if crystalix_windows:
        apply_crystalix_windows(root)
    palette=root["palette"]
    blocks=[]; tiles=[]; seen=set(); nonair=0
    for b in root["blocks"]:
        p=tuple(int(x) for x in b["pos"])
        if len(p)!=3 or any(not 0<=x<n for x,n in zip(p,size)) or p in seen:
            raise ValueError(f"Invalid or duplicate position {p}")
        seen.add(p)
        idx=int(b["state"])
        if not 0<=idx<len(palette):
            raise ValueError("Invalid palette index")
        state=palette[idx]
        rid=str(state["Name"])
        if rid in FORBIDDEN or ":" not in rid:
            raise ValueError(f"Forbidden or invalid block {rid}")
        domain,block=rid.split(":",1)
        props={str(k):str(v) for k,v in state.get("Properties",{}).items()}
        pos=offset(p,anchor)
        # Scanner format properties are string-valued; native BuildBlock owns rotation.
        blocks.append(dict(blockDomain=domain,blockName=block,startingPosition=pos,
            properties=[dict(name=k,value=v) for k,v in sorted(props.items())],
            hasFacing=False,blockStateData=""))
        if rid not in AIR: nonair+=1
        if "nbt" in b:
            nbt=b["nbt"]
            if rid in AIR or "id" not in nbt or ":" not in str(nbt["id"]):
                raise ValueError(f"Invalid block entity at {p}")
            td,tn=str(nbt["id"]).split(":",1)
            payload=nbtlib.Compound(nbt)
            # Prefab constructs the BE at the rotated destination. Position metadata is
            # not authoritative; retain local coordinates as in native scanner exports.
            for key,value in zip(("x","y","z"),p): payload[key]=nbtlib.Int(value)
            snbt=payload.snbt(compact=True)
            if nbtlib.parse_nbt(snbt)!=payload: raise ValueError(f"SNBT round trip failed at {p}")
            tiles.append(dict(entityDomain=td,entityName=tn,startingPosition=pos,entityNBTData=snbt))
    native=dict(name=name,clearSpace=clear,blocks=blocks,tileEntities=tiles,entities=[])
    validate_construction_bounds(native)
    # Independent coordinate and state reconstruction before serialization.
    restored={}
    for b in blocks:
        p=tuple(x+y for x,y in zip(inverse(b["startingPosition"]),anchor))
        restored[p]=(b["blockDomain"]+":"+b["blockName"],
                     {v["name"]:v["value"] for v in b["properties"]})
    original={tuple(map(int,b["pos"])):(str(palette[int(b["state"])]["Name"]),
              {str(k):str(v) for k,v in palette[int(b["state"])].get("Properties",{}).items()})
              for b in root["blocks"]}
    if original!=restored: raise ValueError("Block/state round trip mismatch")
    original_tiles={tuple(map(int,b["pos"])):b["nbt"] for b in root["blocks"] if "nbt" in b}
    for t in tiles:
        p=tuple(x+y for x,y in zip(inverse(t["startingPosition"]),anchor))
        a=nbtlib.parse_nbt(t["entityNBTData"])
        b=nbtlib.Compound(original_tiles.pop(p))
        for key in ("x","y","z"): a.pop(key,None); b.pop(key,None)
        if a!=b: raise ValueError("Payload mismatch")
    if original_tiles: raise ValueError("Lost block entities")
    if house_id is not None:
        from entrances import fit_entrances
        nonair += fit_entrances(native, house_id)
    serialized=json.dumps(native,ensure_ascii=False,separators=(",",":")).encode()
    if len(serialized)>32*1024*1024: raise ValueError("Native JSON too large")
    data=gzip.compress(serialized,compresslevel=9,mtime=0)
    report=dict(size=size,grade=grade,front=face,anchor=anchor,entries=len(blocks),nonair=nonair,
                explicit_air=len(blocks)-nonair,omitted=math.prod(size)-len(blocks),block_entities=len(tiles),
                raw_nbt_sha256=hashlib.sha256(raw).hexdigest(),native_sha256=hashlib.sha256(data).hexdigest(),
                expanded_bytes=len(serialized),compressed_bytes=len(data))
    return data,report

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("source",type=Path); p.add_argument("output",type=Path)
    p.add_argument("--name",required=True); p.add_argument("--grade",type=int,required=True)
    p.add_argument("--front",choices=FACES,required=True)
    a=p.parse_args()
    if a.output.exists(): raise FileExistsError(a.output)
    data,report=convert(a.source,a.name,a.grade,a.front)
    a.output.write_bytes(data)
    print(json.dumps(report,indent=2))
if __name__=="__main__": main()
