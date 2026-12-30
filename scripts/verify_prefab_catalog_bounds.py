#!/usr/bin/env python3
"""Offline catalog guard: native-formula containment and frozen BUG-059 content parity."""
import copy
import gzip
import hashlib
import json
from pathlib import Path
import sys

ROOT=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(ROOT/'compat/tyr-prefab/tools'))
from native_geometry import validate_construction_bounds
from entrances import fit_entrances


def preserved_content_digest(asset, original_windows=(), house_id=None):
    # Undo only the approved palette substitutions in original block order.
    # Existing lit Crystalix (Summoner's Lodge) has its own authored properties.
    value=copy.deepcopy(asset)
    fit_entrances(value, house_id, undo=True)
    if original_windows:
        names = (name for name, count in original_windows for _ in range(count))
        colored = [{"name": "transparent", "value": "false"}]
        windows = (b for b in value["blocks"] if b["blockDomain"] == "crystalix"
                   and b["blockName"] == "clear_crystalix_glass" and b["properties"] in ([], colored))
        tinted = []
        for block, name in zip(windows, names, strict=True):
            if name != "glass":
                tinted.append(block["startingPosition"])
            if block["properties"] != ([] if name == "glass" else colored):
                raise ValueError("Crystalix texture differs from the original window")
            block["blockDomain"] = "minecraft"
            block["blockName"] = name
            block["properties"] = []
        # The converter emits color tiles in block order. The SNBT tests verify their RGB values.
        original_tiles, tint_positions = [], []
        for tile in value["tileEntities"]:
            if (tile["entityDomain"], tile["entityName"]) == ("crystalix", "glass_tile"):
                tint_positions.append(tile["startingPosition"])
            else:
                original_tiles.append(tile)
        if tint_positions != tinted:
            raise ValueError("Crystalix tint positions differ from the stained windows")
        value["tileEntities"] = original_tiles
    del value['clearSpace']['startingPosition']
    return hashlib.sha256(json.dumps(value,sort_keys=True,separators=(',',':'),ensure_ascii=False).encode()).hexdigest()


def verify(root=ROOT):
    catalog=root/'config/tyr_prefab'
    entries=json.loads((catalog/'houses.json').read_text())['houses']
    donors=json.loads((root/'research/prefab-donors/houses-qa-v1.json').read_text())
    authored=donors['custom_houses'] + donors['native_only']
    baseline=json.loads((root/'docs/qa/bug059-native-house-bounds/preservation.json').read_text())
    expected={'tmm:'+row['id'] for row in authored}
    ids=[row['id'] for row in entries]
    if len(ids)!=len(expected) or len(ids)!=len(authored) or set(ids)!=expected or set(baseline['houses'])!=expected:
        raise ValueError('Catalog/donor/frozen preservation identities differ')
    count=0
    for row in entries:
        path=catalog/row['file']
        if path.parent!=catalog or path.name!=row['file']:
            raise ValueError('Unsafe catalog file')
        raw=path.read_bytes()
        if hashlib.sha256(raw).hexdigest()!=row['sha256']:
            raise ValueError('Catalog asset digest differs: '+row['id'])
        asset=json.loads(gzip.decompress(raw))
        frozen=baseline['houses'][row['id']]
        digest = preserved_content_digest(asset, frozen.get("original_windows"), row["id"].removeprefix("tmm:"))
        if digest != frozen.get('equipped_content_sha256', frozen['preserved_content_sha256']):
            raise ValueError('BUG-059 authored content changed: '+row['id'])
        metadata={key:value for key,value in row.items() if key!='sha256'}
        if metadata!=frozen['metadata']:
            raise ValueError('House selection/shaft metadata changed: '+row['id'])
        validate_construction_bounds(asset)
        count+=1
    return dict(houses=count,orientations=count*4,status='SOURCE_GEOMETRY_ONLY',
                all_authored_content_and_metadata_preserved=True)


if __name__=='__main__':
    print(json.dumps(verify(),sort_keys=True))
