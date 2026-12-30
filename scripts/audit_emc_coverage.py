#!/usr/bin/env python3
"""Audit ProjectE EMC completeness against *actual exported* loaded item IDs.

This does not invent an inventory or assign guesses. Export the registry and
POST-MAPPING EMC values from the same installed full integration build first.
Accepted minimal JSON:
  items: ["minecraft:stick", ...] or {"items": [...]}
  emc: {"minecraft:stick": 4, ...} or {"entries": {"...": {"emc": 4}}}
If JSON keys use NSS 'item|minecraft:stick', normalize that prefix.
"""
from __future__ import annotations

import argparse
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
POLICY = ROOT / "manifest/emc-coverage-policy.json"

def item_id(key: str) -> str:
    if key.startswith("item|"):
        key = key[5:]
    return key

def items(path: Path) -> set[str]:
    data = json.loads(path.read_text(encoding="utf-8"))
    content = data if isinstance(data, list) else data.get("items")
    if not isinstance(content, list):
        raise ValueError("Items JSON must be an array or {items:[...]}")
    result = set()
    for value in content:
        if not isinstance(value, str) or value.count(":") != 1:
            raise ValueError("Invalid item registry ID: " + repr(value))
        if value in result:
            raise ValueError("Duplicate item registry ID: " + value)
        result.add(value)
    if not result:
        raise ValueError("Real registry list cannot be empty")
    return result

def emc_values(path: Path) -> dict[str, int]:
    data = json.loads(path.read_text(encoding="utf-8"))
    if not isinstance(data, dict):
        raise ValueError("EMC JSON must be a map")
    content = data.get("values", data.get("entries", data))
    if not isinstance(content, dict):
        raise ValueError("EMC table must be a map")
    result = {}
    for key, value in content.items():
        key = item_id(key)
        if not isinstance(key, str) or key.count(":") != 1:
            raise ValueError("Invalid EMC item ID: " + repr(key))
        if isinstance(value, dict):
            value = value.get("emc")
        if isinstance(value, bool) or not isinstance(value, int) or value < 0:
            raise ValueError("EMC must be a non-negative integer: " + key)
        if key in result and result[key] != value:
            raise ValueError("Conflicting EMC value for item: " + key)
        result[key] = value
    return result

def non_transmutable_exclusions(policy: dict) -> set[str]:
    ids = []
    for category, values in policy.items():
        if category.startswith("non_transmutable_") and category.endswith("_exceptions"):
            if not isinstance(values, list) or any(not isinstance(id, str) or id.count(":") != 1 for id in values):
                raise ValueError("Invalid non-transmutable exception list: " + category)
            ids.extend(values)
    if len(ids) != len(set(ids)):
        raise ValueError("Duplicate non-transmutable exception ID")
    return set(ids)


def policy_exclusions(policy: dict) -> set[str]:
    tiny = policy["explicitly_tiny_exceptions"]
    protected = non_transmutable_exclusions(policy)
    if len(tiny) != len(set(tiny)) or protected & set(tiny):
        raise ValueError("Duplicate EMC coverage exception ID")
    return set(tiny) | protected


def analyze(registry: set[str], emc: dict[str, int], exclusions: set[str], protected: set[str],
            policy: dict | None = None) -> dict:
    if not protected <= exclusions:
        raise ValueError("Non-transmutable items must be explicit coverage exceptions")
    if any(type(value) is not int or value < 0 for value in emc.values()):
        raise ValueError("EMC must be a non-negative integer")
    zero = sorted(item for item in registry if emc.get(item) == 0)
    absent = sorted(registry - emc.keys())
    categories = {item: key for key, ids in (policy or {}).items() if key.endswith("_exceptions")
                  for item in ids if item in exclusions}
    flags = []
    for state, ids in (("mapped_zero", zero), ("unmapped", absent)):
        for item in ids:
            reason = ("non_transmutable" if item in protected else
                      "approved_tiny" if item in exclusions else "unresolved")
            flags.append({"id": item, "namespace": item.split(":")[0], "state": state,
                          "reason": reason, "policy_key": categories.get(item)})
    priced_protected = sorted(id for id in registry & protected if emc.get(id, 0) > 0)
    pending = sorted(id for id in registry - exclusions if emc.get(id, 0) == 0)
    tiny = sorted(registry & exclusions)
    by_mod: dict[str, dict] = {}
    for id in sorted(registry):
        mod = id.split(":")[0]
        if mod not in by_mod:
            by_mod[mod] = {"registered":0, "positive_emc":0, "missing":0, "excepted":0}
        data = by_mod[mod]
        data["registered"] += 1
        if id in exclusions:
            data["excepted"] += 1
        elif emc.get(id,0) > 0:
            data["positive_emc"] += 1
        else:
            data["missing"] += 1
    valid = len(registry - exclusions)
    return {
        "goal": "100 percent positive EMC for each actual registered item except explicit cheap exceptions",
        "registry_items": len(registry), "approved_exceptions_in_registry": len(tiny),
        "applicable_items": valid, "positive_items": valid - len(pending),
        "mapped_zero_ids": zero, "mapped_zero_count": len(zero),
        "unmapped_ids": absent, "unmapped_count": len(absent),
        "review_flags": flags, "policy_source": "manifest/emc-coverage-policy.json",
        "missing_count": len(pending),
        "complete": len(pending) == 0 and not priced_protected,
        "positive_non_transmutable_exception_ids": priced_protected,
        "missing_ids": pending, "approved_exception_ids": tiny,
        "per_mod": by_mod,
        "unregistered_emc_keys": sorted(set(emc) - registry),
        "exception_policy": "No auto-priced items and no undeclared silent skips"
    }

def main() -> int:
    p=argparse.ArgumentParser()
    p.add_argument("--items",required=True,type=Path,help="Actual loaded item ID JSON export")
    p.add_argument("--emc",required=True,type=Path,help="Actual post-mapping item EMC export; not just the custom override file")
    p.add_argument("--output",type=Path,default=None)
    p.add_argument("--enforce",action="store_true",help="Fail CI if any non-excepted item has zero/missing EMC")
    a=p.parse_args()
    policy=json.loads(POLICY.read_text(encoding="utf-8"))
    if policy.get("schema_version") != 1 or "explicitly_tiny_exceptions" not in policy:
        raise ValueError("Unknown EMC coverage policy")
    exceptions=policy_exclusions(policy)
    report=analyze(items(a.items),emc_values(a.emc),exceptions,non_transmutable_exclusions(policy),policy)
    if a.output:
        a.output.parent.mkdir(parents=True,exist_ok=True)
        a.output.write_text(json.dumps(report,indent=2)+"\n",encoding="utf-8")
    print(json.dumps({key:report[key] for key in (
      "registry_items","approved_exceptions_in_registry","applicable_items",
      "positive_items","mapped_zero_count","unmapped_count","missing_count","complete"
    )},indent=2))
    if report["missing_count"]:
        print("FIRST MISSING:",", ".join(report["missing_ids"][:30]))
    if report["positive_non_transmutable_exception_ids"]:
        print("POSITIVE EMC FOR PROTECTED ITEMS:", ", ".join(report["positive_non_transmutable_exception_ids"]))
    if a.enforce and not report["complete"]:
        print("FAIL: missing ordinary EMC or positive protected-item EMC")
        return 1
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
