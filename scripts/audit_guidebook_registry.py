#!/usr/bin/env python3
"""Read-only guidebook candidate extraction from actual same-invocation EMC snapshot."""
import gzip
import hashlib
import json
import re
import sys
from pathlib import Path

root = Path(sys.argv[1])
expected = {"items": "a706ad917c9d513a7e91e9b4e6d4b0c1ea693bc7f84cf26418060eb38ab61f52",
            "emc": "05bf84895be4a2438b9275e0a372d39fd1c5f3c89c1515773c1651789c9d2501"}
def read(name):
    data = (root / "emc" / (name + ".json.gz")).read_bytes()
    assert hashlib.sha256(data).hexdigest() == expected[name], name
    return json.loads(gzip.decompress(data))
items = read("items")
if isinstance(items, dict):
    items = items["items"]
assert len(items) == len(set(items)) == 27125
raw = read("emc")
raw = raw.get("values", raw.get("entries", raw))
values = {k.removeprefix("item|"): v.get("emc") if isinstance(v, dict) else v for k,v in raw.items()}
assert set(values) <= set(items)
assert sum(v > 0 for v in values.values()) == 11410
def row(i):
    return {"id": i, "emc": values.get(i)}
frameworks = {"patchouli", "modonomicon", "modopedia"}
exact = [row(i) for i in sorted(items) if i.split(":")[0] in frameworks]
manifest = json.loads(Path("manifest/starter_guidebooks.json").read_text())
known = {b["item"] for b in manifest["books"]}
pattern = re.compile(r"book|guide|codex|lexic|compendium|grimoire|manual|onomicon|pedia|tome|tablet|handbook|journal|dictionary|chronicle|notebook|documentation", re.I)
candidates = [row(i) for i in sorted(items) if pattern.search(i.split(":")[1]) and i not in known and i.split(":")[0] not in frameworks]
report = {"source": "20729a369e6f811730cea04cadfd12f265c96424", "count": len(items),
          "framework_items": exact, "starter_manifest_items": [row(i) | {"registered": i in items} for i in sorted(known)],
          "lexical_candidates_not_in_manifest": candidates,
          "limitations": "Registry IDs/default EMC only; lexical matches are candidates, not confirmed manuals. No component variants or native book registry enumerated."}
print("GUIDEBOOK_AUDIT_BEGIN")
print(json.dumps(report, ensure_ascii=False, separators=(",", ":")))
print("GUIDEBOOK_AUDIT_END")
