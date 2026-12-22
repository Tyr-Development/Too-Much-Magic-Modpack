#!/usr/bin/env python3
"""Generate an auditable Q Shop candidate from a same-invocation #47 export.
Never install or overwrite a live shop, and never manufacture EMC estimates.
"""
from __future__ import annotations

import argparse
import base64
import binascii
import re
import hashlib
import json
from fractions import Fraction
from pathlib import Path
from uuid import UUID, uuid5

from audit_emc_coverage import items, emc_values
from audit_emc_snapshot import validate
from emc_quote_units import runtime_currency_policy

ROOT = Path(__file__).resolve().parents[1]
POLICY = ROOT / "manifest/adventurer-shop-policy.json"
NICE_COUNTS = (1, 2, 4, 8, 16, 32, 64)
NICE_PRICE_STEPS = (100, 50, 25, 10, 5, 2, 1)
UUID_NS = UUID("bf5bb0e1-0429-4a67-9630-4a14c928e6b2")
def stock_tab(key, name, icon, entries=()):
    tab = {"uuid": "tmm-" + key, "name": name, "icon": "minecraft:" + icon, "entries": list(entries or ())}
    if not entries:
        tab["hideWhenEmpty"] = True
    return tab


def catalogue(entries, diamond, entitlement, exchange):
    """Keep stable tab identities, including hidden stock awaiting component evidence."""
    tabs = [
        stock_tab("generated-buy-iron_gear", "Adventuring Gear", "iron_sword", entries.get(("BUY", "iron_gear"))),
        stock_tab(diamond["tab_uuid"].removeprefix("tmm-"), "Enchanted Equipment", "diamond_sword"),
        stock_tab("rotating-food", "Food & Drink", "bread"),
        stock_tab("generated-buy-ores", "Prospector's Supplies", "iron_ore", entries.get(("BUY", "ores"))),
        stock_tab("gateways", "Gateways", "ender_pearl"),
    ]
    if entitlement is not None:
        tabs.append(entitlement)
    tabs += [
        stock_tab("generated-sell-ingots", "Minerals", "diamond",
                  entries.get(("SELL", "ingots"), []) + entries.get(("SELL", "gems"), [])),
        stock_tab("generated-sell-plant_products", "Agriculture & Forestry", "wheat",
                  entries.get(("SELL", "plant_products"))),
        stock_tab("generated-sell-animal_products", "Animal Products", "leather",
                  entries.get(("SELL", "animal_products"))),
        stock_tab("monster-drops", "Monster Drops", "bone", entries.get(("SELL", "monster_drops"))),
        stock_tab("generated-sell-apotheosis_gems", "Apotheosis Gems", "amethyst_shard",
                  entries.get(("SELL", "apotheosis_gems"))),
        exchange,
    ]
    return tabs


def quote(unit, max_stack, direction, policy, *, wholesale=False):
    """Exact rational bounds, then choose a readable price near the target.
    Prefer smaller sensible lots when several options are similarly readable.
    Never exceed the actual default stack size or provider integer limit.
    """
    if type(unit) is not int or unit <= 0 or type(max_stack) is not int or max_stack < 1:
        return None
    if direction not in ("BUY", "SELL"):
        raise ValueError("Invalid direction")
    coin = policy["coin_emc"]
    target = Fraction(policy["target_efficiency_pct"], 100)
    low = Fraction(policy["min_efficiency_pct"], 100)
    high = Fraction(policy["max_efficiency_pct"], 100)
    counts = sorted({n for n in (*NICE_COUNTS, max_stack) if n <= max_stack})
    if wholesale:
        counts = [max_stack]
    best = None
    for n in counts:
        total = n * unit
        a, b, ideal = ((total / (high * coin), total / (low * coin),
                        total / (target * coin)) if direction == "BUY"
                       else (total * low / coin, total * high / coin, total * target / coin))
        lo = max(1, -(-a.numerator // a.denominator))
        hi = min(policy["max_price"], b.numerator // b.denominator)
        if lo > hi:
            continue
        for step in NICE_PRICE_STEPS:
            lower, upper = -(-lo // step) * step, hi // step * step
            if lower > upper:
                continue
            price = min(upper, max(lower, int(ideal / step + Fraction(1, 2)) * step))
            efficiency = (Fraction(total, price * coin) if direction == "BUY"
                          else Fraction(price * coin, total))
            # Reward target accuracy, round prices and small transaction size.
            # Prefer 1–64 coins; do not enlarge cheap batches just to find round hundreds.
            rank = (abs(efficiency-target) + Fraction(n-1, 6400)
                    + Fraction(len(str(price))-1, 1000) - Fraction(min(step, 10), 10000),
                    n, price)
            if best is None or rank < best[0]:
                best = (rank, n, price, efficiency)
    return best[1:] if best else None


def ore_family(item, tags, policy):
    """Conventional material tags outrank name inference; never merge unknown
    unrelated mod ores just because they happen to have similar names."""
    if item in policy["ore_family_overrides"]:
        return policy["ore_family_overrides"][item]
    families = sorted(t.removeprefix("c:ores/") for t in tags if t.startswith("c:ores/"))
    if len(families) == 1:
        return families[0]
    ns, path = item.split(":", 1)
    normal = path.removeprefix("deepslate_").removeprefix("deep_").removesuffix("_deepslate")
    normal = normal.removesuffix("_ore")
    if normal in families:
        return normal
    return ns + ":" + normal


def ore_rank(item, dimension):
    # Do not replace an accessible ordinary resource with a later-dimensional
    # decorative variant. Prefer Deepslate within the earliest access tier.
    path = item.split(":", 1)[1]
    deep = path.startswith(("deepslate_", "deep_")) or path.endswith("_deepslate")
    return ({"overworld": 0, "nether": 1, "end": 2, "otherside": 3}.get(dimension, 99),
            not deep, item)


def is_raw_metal(item, tags, policy):
    return (item in policy["raw_metal_ids"] or "c:raw_materials" in tags
            or any(t.startswith(("c:raw_materials/", "c:storage_blocks/raw_")) for t in tags)
            or item.split(":",1)[1].startswith("raw_") and "c:ores" in tags)


GEM_PURITIES = ("cracked", "chipped", "flawed", "normal", "flawless", "perfect")
RESOURCE_ID = re.compile(r"[a-z0-9_.-]+:[a-z0-9_/.-]+")


def validate_gem_variants(rows, provider):
    """The authenticated same-invocation export is the only codec source.
    Never construct component payloads in Python or accept arbitrary item IDs.
    """
    if type(provider) is not bool or not isinstance(rows, list) or (not provider and rows):
        raise ValueError("Invalid gem provider snapshot")
    seen = set()
    encodings = set()
    for row in rows:
        if (not isinstance(row, dict) or row.get("item") != "apotheosis:gem"
            or not isinstance(row.get("gem_id"), str) or not RESOURCE_ID.fullmatch(row["gem_id"])
            or row.get("purity") not in GEM_PURITIES
            or type(row.get("unit_emc")) is not int or row["unit_emc"] < 0
            or type(row.get("max_stack")) is not int or row["max_stack"] < 1
            or row.get("status") not in ("roundtrip_ok", "invalid_stack", "missing_emc",
                "invalid_emc", "noncanonical_normalization", "codec_mismatch", "codec_or_provider_error")
            or not isinstance(row.get("lots"), dict)):
            raise ValueError("Invalid gem variant facts")
        key = (row["gem_id"], row["purity"])
        if key in seen:
            raise ValueError("Duplicate gem identity/purity")
        seen.add(key)
        if row["status"] == "roundtrip_ok":
            expected = {str(n) for n in (*NICE_COUNTS, row["max_stack"]) if n <= row["max_stack"]}
            if set(row["lots"]) != expected or row["unit_emc"] <= 0:
                raise ValueError("Incomplete verified gem lots")
        elif row["lots"]:
            raise ValueError("Unverified gem must not contain a trade payload")
        for count, encoded in row["lots"].items():
            if not isinstance(encoded, str) or not encoded.startswith("H4sI") or len(encoded) > 65536:
                raise ValueError("Invalid Q Shop gem encoding")
            try:
                decoded = base64.b64decode(encoded, validate=True)
            except (ValueError, binascii.Error) as exc:
                raise ValueError("Invalid Q Shop gem encoding") from exc
            if not decoded.startswith(b"\x1f\x8b\x08") or decoded in encodings:
                raise ValueError("Invalid or duplicate gem lot encoding")
            encodings.add(decoded)
    return rows


def gem_offers(rows, policy):
    offers, audit = [], []
    for row in sorted(rows, key=lambda r: (r["gem_id"], GEM_PURITIES.index(r["purity"]))):
        record = {k: row[k] for k in ("item", "gem_id", "purity", "unit_emc")}
        record.update(direction="SELL", category="apotheosis_gems")
        if row["status"] != "roundtrip_ok":
            audit.append({**record, "status": row["status"]})
            continue
        result = quote(row["unit_emc"], row["max_stack"], "SELL", policy)
        if not result:
            audit.append({**record, "status": "no_valid_lot"})
            continue
        count, price, efficiency = result
        uid = "tmm-generated-" + str(uuid5(UUID_NS, "SELL:apotheosis:gem:" + row["gem_id"] + ":" + row["purity"]))
        # Q Shop's primitive compressed stack representation preserves count and
        # all data components, unlike the simple item/nbt JSON representation.
        offers.append({"uuid": uid, "type": "SELL", "item": row["lots"][str(count)],
                       "currency": "coins", "price": price})
        audit.append({**record, "status": "quoted", "count": count, "price": price,
                      "efficiency_pct": round(float(efficiency * 100), 4), "uuid": uid,
                      "codec": "qshop_1_8_5_server_registry_roundtrip"})
    return offers, audit


def fixed_entitlement_tab(facts, values, policy, template):
    """Flat owner-approved purchases, deliberately independent of mapped EMC.
    All IDs must exist and have zero/no EMC in the same registry snapshot.
    This offline gate is not a substitute for native Replication acceptance.
    """
    prices = policy.get("fixed_entitlement_prices", {})
    matching = [t for t in template["tabs"] if t["uuid"] == "tmm-curious-scrolls"]
    if not prices and not matching:
        return None, []
    if len(matching) != 1 or len(prices) != 21:
        raise ValueError("Expected one complete Curious Scroll tab and 21 approved prices")
    expected = {"uuid": "tmm-curious-scrolls", "name": "Curious Scrolls",
                "icon": "tyr_progression:curious_scroll_bundle",
                "entries": [{"uuid": "tmm-curious-scrolls-" + item.removeprefix("tyr_progression:curious_scroll_"),
                             "type": "BUY", "item": {"item": item, "count": 1},
                             "currency": "coins", "price": price}
                            for item, price in prices.items()]}
    if matching[0] != expected or any(
            not item.startswith("tyr_progression:curious_scroll_") or
            type(price) is not int or price < 1 or price > policy["max_price"]
            for item, price in prices.items()):
        raise ValueError("Curious Scroll tab differs from approved flat prices")
    eligible = all(item in facts and values.get(item, 0) == 0 for item in prices)
    audit = [{"item": item, "direction": "BUY", "category": "curious_scrolls",
              "unit_emc": values.get(item, 0), "count": 1, "price": price,
              "uuid": entry["uuid"],
              "status": "fixed_entitlement" if eligible else "entitlement_registry_or_emc_hold"}
             for (item, price), entry in zip(prices.items(), expected["entries"])]
    return (expected if eligible else None), audit


def generate(facts, values, policy, template, gem_variants=()):
    entries = {}
    audit = []
    ore_choices = {}
    prefix = "tmm:shop/"
    blocked_namespaces = set(policy["component_sensitive_namespaces"])
    for item, row in sorted(facts.items()):
        if item in ("tmm:coin", "tmm:penny") or item in policy.get("fixed_entitlement_prices", {}):
            continue  # shop-only entitlements never enter commodity buy/sell quoting
        tags = set(row["tags"])
        ns, path = item.split(":", 1)
        for direction, categories in policy["category_order"].items():
            matched = [cat for cat in categories
                       if prefix + direction.lower() + "/" + cat in tags]
            if not matched:
                continue
            cat = matched[0]
            record = {"item": item, "direction": direction, "category": cat,
                      "matched_categories": matched, "unit_emc": values.get(item)}
            reason = None
            stages = []
            if prefix + "excluded" in tags or row["spawn_egg"]:
                reason = "excluded"
            elif direction == "BUY" and (prefix + "buy/excluded" in tags
                   or path in ("seed", "seeds", "sapling")
                   or path.endswith(("_sapling", "_spawn_egg", "_seeds", "_seed"))
                   or "seeditem" in path):
                reason = "market_only"
            elif direction == "BUY" and (prefix + "buy/progression_excluded" in tags
                   or any(token in path for token in policy["buy_protected_material_tokens"].get(ns, []))):
                reason = "progression_excluded"
            elif direction == "BUY" and is_raw_metal(item, tags, policy):
                reason = "raw_metal_excluded"
            elif direction == "BUY" and cat == "ores" and not row.get("block_item", False):
                reason = "not_ore_block"
            elif ns in blocked_namespaces:
                reason = "component_review"
            elif direction == "SELL" and (is_raw_metal(item, tags, policy)
                    or "c:ores" in tags or "c:foods/cooked_meat" in tags
                    or "c:foods/cooked_fish" in tags or path.startswith("cooked_")):
                reason = "excluded"
            elif direction == "BUY" and item in ("forbidden_arcanus:stella_arcanum",
                    "irons_spellbooks:deepslate_mithril_ore", "pastel:deepslate_azurite_ore"):
                reason = "acquisition_review"
            elif direction == "BUY" and cat == "iron_gear" and row["food"]:
                reason = "component_review"
            elif direction == "BUY":
                eligible = [d for d in policy["dimensions"] if prefix + "eligible/" + d in tags]
                if not eligible:
                    reason = "acquisition_review"
                else:
                    # Overworld takes precedence. Multiple non-overworld gates are
                    # ambiguous (OR is not native AND); hold for explicit provenance.
                    if "overworld" in eligible:
                        eligible = ["overworld"]
                    if len(eligible) != 1:
                        reason = "ambiguous_dimension"
                    else:
                        stage = policy["dimensions"][eligible[0]]
                        if stage:
                            stages.append(stage)
                        record["dimension"] = eligible[0]
            if reason is None and direction == "BUY" and cat == "ores":
                family = ore_family(item, tags, policy)
                record["ore_family"] = family
                rank = ore_rank(item, record["dimension"])
                if family not in ore_choices or rank < ore_choices[family][0]:
                    ore_choices[family] = (rank, item)
            if reason is None:
                unit = values.get(item, 0)
                direct = policy["direct_ores"].get(record.get("ore_family"))
                if direct and (not unit or 2 * unit != 3 * direct["base_yield_twice"] * values.get(direct["drop"], 0)):
                    reason = "ore_appraisal_mismatch"
                    result = None
                elif direction == "BUY" and item == "minecraft:arrow":
                    count = row["max_stack"]
                    total = count * unit * policy["convenience_multiplier"]
                    price = -(-total // policy["coin_emc"])
                    result = ((count, price, Fraction(count * unit, price * policy["coin_emc"]))
                              if 0 < price <= policy["max_price"] else None)
                else:
                    result = quote(unit, row["max_stack"], direction, policy, wholesale=direction == "SELL")
                if result is None and not reason:
                    reason = "missing_emc" if not values.get(item) else "no_valid_lot"
            if reason:
                audit.append({**record, "status": reason})
                continue
            count, price, eff = result
            entry = {"uuid": "tmm-generated-" + str(uuid5(UUID_NS, direction + ":" + item)),
                     "type": direction, "item": {"item": item, "count": count},
                     "currency": "coins", "price": price}
            if stages:
                entry["requiredStages"] = stages
                entry["requiredStageDescriptions"] = [policy["dimension_labels"][record["dimension"]]]
            entries.setdefault((direction, cat), []).append(entry)
            audit.append({**record, "status": "gated_quote" if stages else "quoted",
                          "count": count, "price": price,
                          "efficiency_pct": round(float(eff * 100), 4),
                          "uuid": entry["uuid"]})
    # Select before considering price availability: never silently substitute
    # a lower-ranked ore because preferred Deepslate has missing EMC.
    for record in audit:
        family = record.get("ore_family")
        if family and record["item"] != ore_choices[family][1]:
            record["status"] = "duplicate_ore_variant"
            record["preferred_ore"] = ore_choices[family][1]
    kept_ore_ids = {choice[1] for choice in ore_choices.values()}
    if ("BUY", "ores") in entries:
        entries[("BUY", "ores")] = [e for e in entries[("BUY", "ores")]
                                      if e["item"]["item"] in kept_ore_ids]
    gem_rows, gem_audit = gem_offers(gem_variants, policy)
    if gem_rows:
        entries[("SELL", "apotheosis_gems")] = gem_rows
    audit.extend(gem_audit)
    # Wallet remains coin-denominated; exchange physical pennies in exact lots.
    denominations = {"tmm:coin": (1, 1)}
    penny_emc = policy.get("penny_emc")
    if penny_emc is not None:
        if penny_emc <= 0 or policy["coin_emc"] % penny_emc:
            raise ValueError("Coin is not an integral number of pennies")
        denominations["tmm:penny"] = (policy["coin_emc"] // penny_emc, 1)
    exchange = [tab for tab in template["tabs"] if tab["entries"] and
                all(isinstance(e.get("item"), dict) and e["item"].get("item") in denominations for e in tab["entries"])]
    if len(exchange) != 1:
        raise ValueError("Expected one native denomination exchange tab")
    money = exchange[0]["entries"]
    expected = {(item, side) for item in denominations for side in ("BUY", "SELL")}
    actual = {(e["item"]["item"], e["type"]) for e in money}
    if actual != expected or len(money) != len(expected) or any(
            (e["item"]["count"], e["price"]) != denominations[e["item"]["item"]] or
            e["currency"] != "coins" for e in money):
        raise ValueError("Currency exchange is not exact parity")
    # Empty managed tab is opt-in for the runtime rotator. Nothing is
    # installed in the live shop by this offline generator.
    diamond = policy["diamond_stock"]
    for item in diamond["items"]:
        audit.append({"item": item, "direction": "BUY", "category": "enchanted_diamond",
                      "unit_emc": values.get(item), "status": "runtime_rotation_pending"})
    entitlement, entitlement_audit = fixed_entitlement_tab(facts, values, policy, template)
    audit.extend(entitlement_audit)
    tabs = catalogue(entries, diamond, entitlement, exchange[0])
    return {**template, "tabs": tabs}, audit


def load_snapshot(path, expected_sha):
    report = validate(path, expected_sha)
    fact_file = path / "shop-items.json"
    raw = fact_file.read_bytes()
    meta = json.loads((path / "metadata.json").read_text())
    if hashlib.sha256(raw).hexdigest() != meta.get("shop_items_sha256"):
        raise ValueError("Shop facts missing or digest mismatch; recapture augmented #47 export")
    payload = json.loads(raw)
    if (payload.get("schema_version") != 2
        or payload.get("source_sha_label") != report["source_sha_label"]
        or payload.get("projecte_map_generation") != report["projecte_map_generation"]):
        raise ValueError("Shop facts are not from this EMC snapshot")
    facts = payload["items"]
    if set(facts) != items(path / "items.json"):
        raise ValueError("Shop fact registry differs from EMC snapshot")
    for key, row in facts.items():
        if (type(row.get("max_stack")) is not int or row["max_stack"] < 1
            or type(row.get("food")) is not bool or type(row.get("spawn_egg")) is not bool
            or type(row.get("block_item")) is not bool or type(row.get("relic_template")) is not bool
            or not isinstance(row.get("tags"), list)
            or any(not isinstance(t, str) or ":" not in t for t in row["tags"])):
            raise ValueError("Invalid shop facts: " + key)
    variants = validate_gem_variants(payload.get("gem_variants"), payload.get("gem_provider"))
    if variants and "apotheosis:gem" not in facts:
        raise ValueError("Gem variants absent from same registry snapshot")
    return facts, emc_values(path / "emc.json"), report, variants


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("snapshot", type=Path)
    p.add_argument("--expected-source-sha", required=True)
    p.add_argument("--expected-denomination-multiplier", required=True, type=int,
                   help="Exact pack startup multiplier for this snapshot (TMM fresh-world target: 100)")
    p.add_argument("--output-dir", required=True, type=Path, help="New directory outside active shop config")
    args = p.parse_args()
    facts, values, report, variants = load_snapshot(args.snapshot, args.expected_source_sha)
    base_policy = json.loads(POLICY.read_text())
    policy = runtime_currency_policy(base_policy, values, args.expected_denomination_multiplier)
    template = json.loads((ROOT / "config/qshop/shops/tmm.json").read_text())
    candidate, audit = generate(facts, values, policy, template, variants)
    # No overwrite and no live config filename: explicit review/cutover required.
    args.output_dir.mkdir(parents=True, exist_ok=False)
    (args.output_dir / "shop-candidate.json").write_text(json.dumps(candidate, indent=2) + "\n")
    counts = {}
    for row in audit:
        counts[row["status"]] = counts.get(row["status"], 0) + 1
    (args.output_dir / "shop-audit.json").write_text(json.dumps({
        "source_sha_label": report["source_sha_label"], "source_sha_verified": False,
        "projecte_map_generation": report["projecte_map_generation"],
        "valuation_unit": "mapped_runtime_emc", "denomination_multiplier": args.expected_denomination_multiplier,
        "base_coin_emc": base_policy["coin_emc"], "runtime_coin_emc": policy["coin_emc"],
        "base_penny_emc": base_policy["penny_emc"], "runtime_penny_emc": policy["penny_emc"], "counts": counts,
        "legacy_entries_not_migrated": [e["uuid"] for t in template["tabs"] for e in t["entries"]
                                         if (not isinstance(e["item"], dict) or e["item"]["item"] not in ("tmm:coin", "tmm:penny"))
                                         and e["uuid"] not in {a["uuid"] for a in audit if a["status"] == "fixed_entitlement"}],
        "offers": audit, "install_ready": False}, indent=2) + "\n")
    print(json.dumps(counts, indent=2))


if __name__ == "__main__":
    main()
