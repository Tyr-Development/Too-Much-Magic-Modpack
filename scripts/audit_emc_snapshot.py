#!/usr/bin/env python3
"""Validate an actual TMM Economy same-invocation ProjectE snapshot and report missing EMC.

Unlike a source-only candidate census, a runtime snapshot has items.json,
emc.json, status.json, and metadata.json emitted together by the admin command.
The operator-provided integration SHA is a *label*, not cryptographic attestation;
verify the assembled manifest and mod hashes separately.
"""
from __future__ import annotations

from fractions import Fraction
import argparse
import hashlib
import json
from pathlib import Path

from emc_food_review import food_review
from emc_quote_units import runtime_currency_policy
from audit_emc_coverage import analyze, emc_values, items, policy_exclusions, non_transmutable_exclusions, ROOT


def shop_payload(path, meta, report, registry):
    fact_file = path / "shop-items.json"
    raw = fact_file.read_bytes()
    if hashlib.sha256(raw).hexdigest() != meta.get("shop_items_sha256"):
        raise ValueError("Shop facts missing or digest mismatch; recapture augmented #47 export")
    payload = json.loads(raw)
    if (payload.get("schema_version") != 2
        or payload.get("source_sha_label") != report["source_sha_label"]
        or payload.get("projecte_map_generation") != report["projecte_map_generation"]):
        raise ValueError("Shop facts are not from this EMC snapshot")
    facts = payload["items"]
    if set(facts) != registry:
        raise ValueError("Shop fact registry differs from EMC snapshot")
    for key, row in facts.items():
        if (type(row.get("max_stack")) is not int or row["max_stack"] < 1
            or type(row.get("food")) is not bool or type(row.get("spawn_egg")) is not bool
            or type(row.get("block_item")) is not bool or type(row.get("relic_template")) is not bool
            or not isinstance(row.get("tags"), list)
            or any(not isinstance(t, str) or ":" not in t for t in row["tags"])):
            raise ValueError("Invalid shop facts: " + key)
    return payload


def validate(snapshot: Path, expected_sha: str | None = None, *, expected_multiplier=None,
             include_food=True) -> dict:
    if not snapshot.is_dir() or snapshot.name.startswith("incomplete-"):
        raise ValueError("Use a completed EMC audit snapshot directory")
    paths = {name: snapshot / f"{name}.json" for name in
             ("items", "emc", "status", "metadata")}
    if any(not p.is_file() for p in paths.values()):
        raise ValueError("Incomplete same-invocation snapshot: items/emc/status/metadata required")

    registry = items(paths["items"])
    mapped = emc_values(paths["emc"])
    status = json.loads(paths["status"].read_text(encoding="utf-8"))
    meta = json.loads(paths["metadata"].read_text(encoding="utf-8"))
    if status.get("schema_version") != 1 or meta.get("schema_version") != 1:
        raise ValueError("Unsupported snapshot schema")
    source_sha = meta.get("source_sha_label")
    if not isinstance(source_sha, str) or len(source_sha) != 40 or any(
            c not in "0123456789abcdef" for c in source_sha):
        raise ValueError("Missing/invalid operator-provided integration SHA label")
    if expected_sha is not None and source_sha != expected_sha.lower():
        raise ValueError("Snapshot source SHA differs from expected integration SHA")

    missing = sorted(registry - mapped.keys())
    zero = sorted(key for key, val in mapped.items() if val == 0)
    positive = sum(1 for val in mapped.values() if val > 0)
    for field, computed in (
        ("registry_items", len(registry)),
        ("mapped_positive", positive),
        ("mapped_zero", len(zero)),
        ("unmapped", len(missing)),
    ):
        if status.get(field) != computed or meta.get(field) != computed:
            raise ValueError(f"{field}: registry/EMC/status/metadata disagree")
    if status.get("unmapped_ids") != missing or status.get("mapped_zero_ids") != zero:
        raise ValueError("Snapshot status IDs do not match actual registry and EMC values")
    if not set(mapped).issubset(registry):
        raise ValueError("EMC map contains registry IDs missing from this export")

    policy = json.loads((ROOT / "manifest/emc-coverage-policy.json").read_text(encoding="utf-8"))
    report = analyze(registry, mapped, policy_exclusions(policy), non_transmutable_exclusions(policy), policy)
    report["source_sha_label"] = source_sha
    report["source_sha_verified"] = False
    report["projecte_map_generation"] = meta.get("projecte_map_generation")
    report["captured_utc"] = meta.get("captured_utc")
    report["snapshot_file_sha256"] = {name: hashlib.sha256(
        path.read_bytes()).hexdigest() for name, path in sorted(paths.items())}
    if include_food and ("shop_items_sha256" in meta or (snapshot / "shop-items.json").exists()):
        payload = shop_payload(snapshot, meta, report, registry)
        report["snapshot_file_sha256"]["shop-items"] = meta["shop_items_sha256"]
        if not all(mapped.get(item, 0) > 0 for item in ("tmm:coin", "tmm:penny")):
            report["food"] = None
            report["food_hold"] = "Missing or zero physical currency anchor. Check review_flags."
            return report
        base = json.loads((ROOT / "manifest/adventurer-shop-policy.json").read_text())
        # Only normalize current receipts after checking BOTH physical anchors.
        scale = expected_multiplier if expected_multiplier is not None else mapped.get("tmm:penny")
        policy = runtime_currency_policy(base, mapped, scale)
        settings = json.loads((ROOT / "config/tyr-economy-shop.json").read_text())
        report["denomination_multiplier"] = scale
        report["food"] = food_review(payload["items"], mapped, payload.get("food_crafting", {}),
                                     policy["coin_emc"], settings["food_emc_multiplier"], policy["max_price"])
        for flag in report["review_flags"]:
            routes = report["food"]["crafting_by_output"].get(flag["id"])
            if routes:
                flag["recipes"] = [row["id"] for row in routes]
    else:
        report["food"] = None
    return report


def compare(current, previous, scale, prior_scale):
    """Treat absent IDs, absent mappings and mapped zeros independently."""
    rows = []
    def normalized(item, registry, prices, multiplier):
        if item not in registry:
            return "not_registered"
        if item not in prices:
            return "unmapped"
        return str(Fraction(prices[item], multiplier))

    if any(type(n) is not int or n <= 0 for n in (scale, prior_scale)):
        raise ValueError("Specify positive denomination multipliers for both snapshots")
    now, old = items(current / "items.json"), items(previous / "items.json")
    prices, prior = emc_values(current / "emc.json"), emc_values(previous / "emc.json")
    for item in sorted(now | old):
        before = normalized(item, old, prior, prior_scale)
        after = normalized(item, now, prices, scale)
        if before != after:
            rows.append({"id": item, "previous_base_emc": before, "current_base_emc": after})
    return rows


def main() -> int:
    p = argparse.ArgumentParser()
    p.add_argument("snapshot", type=Path,
                   help="Complete world/tmm-economy/emc-audits/source-*/ directory")
    p.add_argument("--expected-source-sha",
                   help="40-hex commit SHA from the immutable integrated pack manifest")
    p.add_argument("--output", type=Path, help="Write JSON report to this path")
    p.add_argument("--enforce", action="store_true",
                   help="Fail if any non-excepted registered ID remains zero/absent")
    p.add_argument("--expected-denomination-multiplier", type=int)
    p.add_argument("--previous", type=Path, help="Another complete census directory for normalized deltas")
    p.add_argument("--previous-denomination-multiplier", type=int)
    args = p.parse_args()

    report = validate(args.snapshot, args.expected_source_sha,
                      expected_multiplier=args.expected_denomination_multiplier)
    if args.previous:
        old = validate(args.previous, expected_multiplier=args.previous_denomination_multiplier)
        scale = report.get("denomination_multiplier", args.expected_denomination_multiplier)
        prior_scale = old.get("denomination_multiplier", args.previous_denomination_multiplier)
        report["comparison"] = {
            "previous_source": old["source_sha_label"], "previous_snapshot": old["snapshot_file_sha256"],
            "previous_multiplier": prior_scale, "current_multiplier": scale,
            "changes": compare(args.snapshot, args.previous, scale, prior_scale)}
        print("Normalized registry or value changes:", len(report["comparison"]["changes"]))
    if args.output:
        args.output.parent.mkdir(parents=True, exist_ok=True)
        args.output.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    print(json.dumps({key:report[key] for key in (
        "registry_items", "positive_items", "missing_count",
        "unmapped_count", "mapped_zero_count", "complete")}, indent=2))
    print("Operator-source-SHA label:", report["source_sha_label"],
          "(verify against immutable build manifest; not auto-attested)")
    if report["food"] is None:
        print(report.get("food_hold", "Food ranking unavailable without matched shop facts."))
    else:
        food = report["food"]
        print("Foods:", food["food_count"], "Held:", len(food["held"]), "Menu candidates:", food["menu_candidates"])
        for row in food["top_menu"][:5]:
            print(row["id"], row["menu_coins"], "coins", ", ".join(row["review"]))
    if report["positive_non_transmutable_exception_ids"]:
        print("Positive protected items:", ", ".join(report["positive_non_transmutable_exception_ids"]))
    if report["missing_ids"]:
        print("First missing IDs:", ", ".join(report["missing_ids"][:30]))
    return 1 if args.enforce and not report["complete"] else 0


if __name__ == "__main__":
    raise SystemExit(main())
