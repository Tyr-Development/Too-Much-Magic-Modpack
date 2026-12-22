#!/usr/bin/env python3
"""Fixture-based contract for EMC coverage audit. Never substitutes for live export."""
from __future__ import annotations

import importlib.util
import json
import tempfile
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]
path=ROOT/"scripts/audit_emc_coverage.py"
spec=importlib.util.spec_from_file_location("emc_audit",path)
assert spec and spec.loader
mod=importlib.util.module_from_spec(spec)
spec.loader.exec_module(mod)

policy=json.loads((ROOT/"manifest/emc-coverage-policy.json").read_text(encoding="utf-8"))
exceptions=mod.policy_exclusions(policy)
protected=mod.non_transmutable_exclusions(policy)
assert "minecraft:glass_pane" in exceptions
registry={"minecraft:glass_pane","minecraft:stick","ars_nouveau:wilden_tribute","neovitae:mine_key"}
data={"item|minecraft:stick":{"emc":4},
      "ars_nouveau:wilden_tribute":{"emc":1048576},
      "neovitae:mine_key":{"emc":4096}}
with tempfile.TemporaryDirectory(prefix="emc-audit-fixture-") as temp:
    root=Path(temp)
    items=root/"items.json"; emc=root/"emc.json"
    items.write_text(json.dumps({"items":sorted(registry)}),encoding="utf-8")
    emc.write_text(json.dumps({"entries":data}),encoding="utf-8")
    result=mod.analyze(mod.items(items),mod.emc_values(emc),exceptions,protected)
    assert result["registry_items"]==4
    assert result["applicable_items"]==3
    assert result["approved_exceptions_in_registry"]==1
    assert result["missing_count"]==0
    assert result["complete"]
    data.pop("neovitae:mine_key")
    emc.write_text(json.dumps({"entries":data}),encoding="utf-8")
    missing=mod.analyze(mod.items(items),mod.emc_values(emc),exceptions,protected)
    assert missing["missing_ids"]==["neovitae:mine_key"]
    assert not missing["complete"]
    data["neovitae:mine_key"]={"emc":0}
    emc.write_text(json.dumps({"entries":data}),encoding="utf-8")
    zeros=mod.analyze(mod.items(items),mod.emc_values(emc),exceptions,protected)
    assert zeros["missing_ids"]==["neovitae:mine_key"]
    assert not zeros["complete"]
    assert policy["coverage_target"].startswith("100%")
scrolls=set(policy["non_transmutable_entitlement_exceptions"])
assert len(scrolls)==21 and scrolls <= protected
assert "tyr_progression:curious_scroll_spellbook" not in exceptions
custom=json.loads((ROOT/"config/ProjectE/custom_emc.json").read_text(encoding="utf-8"))
overrides={row["id"]:row["emc"] for row in custom["entries"]}
assert all(overrides[id]==0 for id in scrolls)
assert overrides["tmm:coin"]==16 and overrides["tmm:penny"]==1
for scroll in scrolls:
    assert mod.analyze({scroll,"minecraft:stick"},{"minecraft:stick":4},exceptions,protected)["complete"]
    bad=mod.analyze({scroll,"minecraft:stick"},{scroll:1,"minecraft:stick":4},exceptions,protected)
    assert not bad["complete"] and bad["positive_non_transmutable_exception_ids"]==[scroll]
assert not mod.analyze({"tyr_progression:curious_scroll_spellbook"},{},exceptions,protected)["complete"]
for document in policy["non_transmutable_document_exceptions"]:
    assert not mod.analyze({document},{document:1},exceptions,protected)["complete"]
trophy="apotheosis:sigil_of_supremacy"
malice="apotheosis:sigil_of_malice"
assert trophy in protected and malice not in exceptions
for scale in (1,100):
    assert mod.analyze({trophy,malice},{malice:1179648*scale},exceptions,protected)["complete"]
    bad=mod.analyze({trophy,malice},{trophy:scale,malice:1179648*scale},exceptions,protected)
    assert not bad["complete"] and bad["positive_non_transmutable_exception_ids"]==[trophy]
    assert not mod.analyze({trophy,malice},{},exceptions,protected)["complete"]
material=json.loads((ROOT/"kubejs/data/tmm/pe_custom_conversions/apotheosis_materials.json").read_text())
for timing in ("before","after"):
    assert [x["emc_value"] for x in material["values"][timing] if x.get("id")==malice]==[1179648]
print("PASS: protected documents, entitlements and Supremacy must have zero or absent EMC; Malice remains positive")
