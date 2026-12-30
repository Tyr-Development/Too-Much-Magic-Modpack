#!/usr/bin/env python3
"""Offline #930 review of observed Farming for Blockheads listings against the #47 census.

Print an audit to stdout. Never encode a recipe, choose a preset or edit installed stock.
"""
import argparse
from collections import Counter, defaultdict
import hashlib
import json
from pathlib import Path
import re

from audit_emc_coverage import emc_values, items
from audit_emc_snapshot import shop_payload, validate
from emc_quote_units import runtime_currency_policy
from generate_adventurer_shop import POLICY, quote

COIN = "tmm:coin"
EXCLUDED = frozenset({
    "pastel:glistering_melon_seeds", "pastel:doombloom_seed",
    "primalmagick:hydromelon_seeds", "witchery:wormwood_seeds",
    "witchery_forbidden_magic:lifeblood", "totemic:cedar_sapling",
    "pastel:nightdew_sprout", "pastel:weeping_gala_sprig",
    "pastel:germinated_jade_vine_bulb", "pastel:nephrite_blossom_bulb",
    "pastel:jadeite_lotus_bulb", "pastel:sawblade_holly_berry", "primalmagick:treefolk_seed",
})
# #930 c6d615ac7c94f621eb064ad91296fa18ea775405, identities only. No draft prices.
DRAFT = {
    "eidolon_repraised:illwood_sapling", "enchanted:alder_sapling", "enchanted:belladonna_seeds",
    "enchanted:hawthorn_sapling", "enchanted:mandrake_seeds", "enchanted:rowan_sapling",
    "enchanted:snowbell_seeds", "enchanted:water_artichoke_seeds", "enchanted:wolfsbane_seeds",
    "feywild:mandrake", "hexerei:mahogany_sapling", "hexerei:sage_seed", "hexerei:willow_sapling",
    "hexerei:witch_hazel_sapling", "minecraft:pitcher_pod", "minecraft:poisonous_potato",
    "minecraft:torchflower_seeds", "occultism:datura_seeds",
}
CHECKS = {"forbidden_arcanus:aurum_sapling", "forbidden_arcanus:growing_edelwood",
          "malum:runewood_sapling", "malum:azure_runewood_sapling",
          "farm_and_charm:barley_seeds", "herbalbrews:tea_blossom"}
STARTER_TAGS = {"c:seeds", "minecraft:saplings"}
ID = re.compile(r"[a-z0-9_.-]+:[a-z0-9_./-]+")


def valid_id(value):
    return isinstance(value, str) and ID.fullmatch(value) is not None


def validate_market(capture, sha, generation, facts):
    if (not isinstance(capture, dict) or type(capture.get("schema")) is not int
            or capture["schema"] != 1 or capture.get("build_sha") != sha
            or type(generation) is not int or generation < 0
            or type(capture.get("projecte_map_generation")) is not int
            or capture["projecte_map_generation"] != generation
            or capture.get("items") != sorted(facts) or capture.get("errors", [])
            or not isinstance(capture.get("recipes"), list)):
        raise ValueError("Require a complete Market export matching the #47 SHA, generation and registry")
    previous = ""
    for row in capture["recipes"]:
        if (not isinstance(row, dict) or not valid_id(row.get("id")) or row["id"] <= previous
                or type(row.get("enabled")) is not bool
                or any(row.get(k) is not None and not valid_id(row[k]) for k in ("preset", "category"))):
            raise ValueError("Expected sorted unique Market recipe IDs and explicit enabled state")
        previous = row["id"]
        output = row.get("output")
        if (not isinstance(output, dict) or not valid_id(output.get("id")) or output["id"] not in facts
                or type(output.get("count")) is not int or output["count"] < 1
                or type(output.get("default_stack")) is not bool):
            raise ValueError("Invalid Market output for " + previous)
    return capture["recipes"]


def payment_hold(payment, facts):
    if not payment:
        return "missing_payment"
    if (not isinstance(payment, dict) or payment.get("special") is not False
            or not isinstance(payment.get("items"), list) or len(payment["items"]) != 1
            or not valid_id(payment["items"][0]) or payment["items"][0] not in facts
            or type(payment.get("count")) is not int or payment["count"] <= 0):
        return "unsupported_payment"
    if payment["count"] > min(64, facts[payment["items"][0]]["max_stack"]):
        return "existing_payment_over_cap"
    return None


def price(item, fact, values, policy):
    if (fact["spawn_egg"] or fact["relic_template"] or item in (COIN, "tmm:penny", "minecraft:air")
            or item in policy.get("fixed_entitlement_prices", {})
            or item.split(":")[0] in policy["component_sensitive_namespaces"]):
        return None, "unsupported_item"
    unit = values.get(item)
    if fact["food"]:
        # A held effective stack or legacy receipt must not fall back to a bare mapping.
        if (fact.get("food_status") != "VALUED" or type(fact.get("food_stack_count")) is not int
                or fact["food_stack_count"] != 1):
            return None, "food_quote_unavailable"
        unit = fact.get("food_unit_emc")
    if type(unit) is not int or unit <= 0:
        return None, "no_positive_value"
    result = quote(unit, min(64, fact["max_stack"]), "BUY", policy)
    if result is None:
        return None, "no_single_stack_coin_lot"
    count, coins, efficiency = result
    return {"item": item, "count": count, "unit_emc": unit, "payment_item": COIN,
            "payment_count": coins, "efficiency": str(efficiency)}, None


def review(recipes, facts, values, policy):
    # Native MarketMenu has a single input buffer and quick-move tops out at 64.
    # Constrain the search itself so a smaller legal batch is still considered.
    limit = min(64, facts[COIN]["max_stack"], policy["max_price"])
    policy = dict(policy, max_price=limit)
    active = Counter(r["output"]["id"] for r in recipes if r["enabled"])
    observed = defaultdict(list)
    rows = []
    for recipe in recipes:
        output = recipe["output"]
        item = output["id"]
        observed[item].append(recipe["id"])
        reasons = []
        if item in EXCLUDED:
            reasons.append("protected_acquisition")
        if not recipe["enabled"]:
            reasons.append("disabled")
        if active[item] > 1:
            reasons.append("duplicate_enabled_result")
        if not recipe.get("preset") or not recipe.get("category"):
            reasons.append("missing_preset_or_category")
        if not output["default_stack"]:
            reasons.append("component_result")
        if output["count"] > min(64, facts[item]["max_stack"]):
            reasons.append("existing_result_over_cap")
        problem = payment_hold(recipe.get("payment"), facts)
        if problem:
            reasons.append(problem)
        proposed = None
        if not reasons:
            proposed, problem = price(item, facts[item], values, policy)
            if problem:
                reasons.append(problem)
        rows.append({"id": recipe["id"], "enabled": recipe["enabled"], "preset": recipe.get("preset"),
                     "category": recipe.get("category"), "output": output, "payment": recipe.get("payment"),
                     "holds": reasons, "proposed_lot": proposed})

    tagged = {item for item, fact in facts.items() if STARTER_TAGS.intersection(fact["tags"])}
    gaps = []
    for item in sorted((tagged | DRAFT | CHECKS) - EXCLUDED - active.keys()):
        gaps.append({"item": item, "registered": item in facts, "draft": item in DRAFT,
                     "tags": sorted(STARTER_TAGS.intersection(facts.get(item, {}).get("tags", []))),
                     "disabled_recipes": observed[item]})
    blocked = {item: observed[item] for item in sorted(EXCLUDED)}
    holds = []
    if not active or any(row["enabled"] and row["holds"] for row in rows):
        holds.append("incomplete_enabled_stock")
    if any(blocked.values()):
        holds.append("protected_listing_present")
    if gaps:
        holds.append("starter_coverage_review")
    return {"mode": "offline_review_only", "coin_emc": policy["coin_emc"], "payment_cap": limit,
            "enabled": sum(active.values()), "quoted": sum(r["proposed_lot"] is not None for r in rows),
            "holds": holds, "protected_listing_ids": blocked, "coverage_gaps": gaps, "listings": rows}


def preview(snapshot, market, expected_sha, multiplier):
    report = validate(snapshot, expected_sha, include_food=False)
    meta = json.loads((snapshot / "metadata.json").read_text())
    payload = shop_payload(snapshot, meta, report, items(snapshot / "items.json"))
    facts = payload["items"]
    values = emc_values(snapshot / "emc.json")
    policy = runtime_currency_policy(json.loads(POLICY.read_text()), values, multiplier)
    raw = market.read_bytes()
    generation = report["projecte_map_generation"]
    recipes = validate_market(json.loads(raw), report["source_sha_label"], generation, facts)
    result = review(recipes, facts, values, policy)
    result.update(build_sha=report["source_sha_label"], source_sha_verified=False,
                  projecte_map_generation=generation,
                  denomination_multiplier=multiplier, market_sha256=hashlib.sha256(raw).hexdigest(),
                  snapshot_sha256={**report["snapshot_file_sha256"], "shop-items": meta["shop_items_sha256"]})
    return result


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("snapshot", type=Path, help="Complete, unpacked #47 snapshot")
    parser.add_argument("--market", type=Path, required=True, help="Matched Market observation export")
    parser.add_argument("--expected-source-sha", required=True)
    parser.add_argument("--expected-denomination-multiplier", required=True, type=int)
    args = parser.parse_args()
    print(json.dumps(preview(args.snapshot, args.market, args.expected_source_sha,
                             args.expected_denomination_multiplier), indent=2, sort_keys=True))
