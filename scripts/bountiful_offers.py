"""Paired contracts for #365/#523. Only the two ordinary staples have a native preview."""
from collections import Counter
from fractions import Fraction
import json
from math import ceil
from pathlib import Path
import random

ROOT = Path(__file__).resolve().parents[1]
HUNTING = "tmm_hunting"
INN = (HUNTING, "tmm_culinary", "tmm_fishing")
STAPLES = {"Zombie": ("minecraft:zombie", 8), "Skeleton": ("minecraft:skeleton", 6)}
POOLS = {"Local": 1, "Field": 2, "Danger": 1}
BASE = {"Zombie": (8, 1200, 90), "Skeleton": (6, 1200, 90), "Local": (5, 1800, 120),
        "Field": (3, 3000, 180), "Danger": (2, 4500, 240), "Reserve": (0, 0, 0)}


def read(path):
    return json.loads((ROOT / path).read_text(encoding="utf-8"))


def ledger():
    return read("manifest/bountiful-paired-contracts.json")


def pilot(data=None):
    """Exact Tyr Economy opt-in schema. Never send a reserve, delivery or regional claim."""
    if data is None:
        data = ledger()
    offers = []
    for name, (target, count) in STAPLES.items():
        row, = (h for h in data["hunts"] if h["pool"] == name)
        if (row["id"], row["qty"], row["coins"], row["source"]) != (target, count, 1200, "Overworld"):
            raise ValueError("unreviewed staple " + name)
        offers.append({"id": "tmm:" + name.lower(), "decree": HUNTING, "kind": "hunt",
                       "target": target, "count": count, "coins": row["coins"], "minutes": 20,
                       "hint": row["source"], "slot": "staple"})
    return {"schema": 1, "offers": offers}


def reputation(level):
    """Existing shared board level, never the player's personal completion count."""
    return 8 if level >= 25 else 4 if level >= 15 else 2 if level >= 5 else 1


def delivery_quote(count, unit_emc, same_lot, *, coin_emc=16, costs=0, outside=0, minutes=0):
    if min(unit_emc, coin_emc, count) <= 0 or min(same_lot, costs, outside, minutes) < 0:
        raise ValueError("invalid lot inputs")
    return ceil(max(Fraction(3 * count * unit_emc, 2 * coin_emc),
                    Fraction(6, 5) * same_lot, costs + Fraction(6, 5) * outside * minutes))


def hunt_quote(fee, level, seconds, *, costs=0, outside=0, delivery=0, repeat_floor=0):
    if min(seconds, fee) <= 0 or min(costs, outside, delivery, repeat_floor) < 0:
        raise ValueError("invalid hunt inputs")
    required = costs + max(outside, delivery) * Fraction(3, 2) * Fraction(seconds, 60)
    return 10 * ceil(max(fee * reputation(level), required, repeat_floor) / Fraction(10))


def compare(hunt, lot, level, seconds, costs, units_per_min, *, handling=0, lot_costs=0,
            prior=0, outside=0, loot=0):
    """Whole-cycle rates in coins per minute. Industrial board rates are counterfactual."""
    if units_per_min <= 0 or seconds <= 0 or min(costs, handling, lot_costs, prior, outside) < 0:
        raise ValueError("invalid trial")
    units = lot["qty"] * (9 if lot["group"] == "Industrial" else 1)
    production = Fraction(units, units_per_min)
    cycle = production + Fraction(handling, 60)
    direct = Fraction(lot["shop"]) * lot["qty"]
    competitor = max(outside, (max(direct, prior) - lot_costs) / production)
    wage = hunt["coins"] * reputation(level)
    net = Fraction((wage - costs) * 60, seconds)
    delivery = (lot["coins"] - lot_costs) / cycle
    tuned = delivery_quote(lot["qty"], lot["emc"], max(direct, prior), costs=lot_costs,
                           outside=competitor, minutes=cycle)
    arguments = (hunt["coins"], level, seconds)
    return {"huntNet": round(float(net), 2), "lootNet": round(loot * 60 / seconds, 2),
            "deliveryNet": round(float(delivery), 2), "outsideNet": round(float(competitor), 2),
            "meetsLead": net > 0 and net >= Fraction(3, 2) * max(delivery, competitor),
            "requiredAtLedgerPrices": hunt_quote(*arguments, costs=costs, outside=competitor,
                                                 delivery=max(delivery, 0)),
            "tunedDelivery": tuned,
            "tunedHunt": hunt_quote(*arguments, costs=costs, outside=competitor,
                                    delivery=(tuned - lot_costs) / cycle)}


def trials(data):
    hunts = {h["id"]: h for h in data["hunts"]}
    lots = {r["id"]: r for r in data["orders"]}
    prior = {name: coins for name, _, coins, _ in data["bulk"]}
    zombie = hunts["minecraft:zombie"]
    return {
        "firstNight": compare(zombie, lots["minecraft:rotten_flesh"], 0, 90, 70, 40, handling=20),
        "skeletonSpawner": compare(hunts["minecraft:skeleton"], lots["minecraft:bone"], 5, 25, 50, 120),
        "industrial": compare(zombie, lots["minecraft:emerald_block"], 25, 20, 70, 12, prior=prior["emerald"]),
        "stress": compare(zombie, lots["minecraft:emerald_block"], 25, 20, 70, 60, prior=prior["emerald"]),
    }


def draw(rows, seed, pool, turn, width, accessible=None):
    """One server-seeded permutation per roster. No new shuffle at wraparound."""
    if not rows:
        return []
    cycle = list(rows)
    if seed is not None:
        random.Random(f"{seed}:{pool}").shuffle(cycle)
    start = turn * width % len(cycle)
    choices = cycle[start:] + cycle[:start]
    if accessible is not None:
        choices = [row for row in choices if row["id"] in accessible]
    return choices[:width]


def eligible_eggs(data, snapshot, *, reserve=False):
    """Return canonical matches for subsequent survival tests. This grants no eligibility."""
    if snapshot is None:
        return {}
    if snapshot["schema"] != 1 or snapshot["tag"] != "apothic_spawners:blacklisted_from_spawners":
        raise ValueError("unsupported Capturing snapshot")
    pairs = snapshot["native_eligible_pairs"]
    blocked = set(snapshot["blocked_entity_ids"])
    held = set(snapshot["held_noncanonical_eggs"])
    return {h["id"]: h["egg"] for h in data["hunts"] if (h["pool"] == "Reserve") == reserve
            and h["id"] not in blocked and h["egg"] not in held and pairs.get(h["id"]) == h["egg"]}


def verified_repeats(data, snapshot, tested):
    """Join an actual native snapshot to independent hostile, survival and spawner checks."""
    matched = eligible_eggs(data, snapshot)
    return {target: proof for target, proof in tested.items()
            if target in matched and matched[target] == proof["egg"]
            and all(proof.get(k) is True for k in ("hostile", "survival", "spawner"))
            and proof.get("timing", {}).get("seconds", 0) > 0}


def requested_repeat(repeats, *, egg=None, completed=None):
    """Verified offhand identity or completed exact-target slip. Neither is consumed."""
    if bool(egg) == bool(completed):
        raise ValueError("provide one egg or completed target")
    for target, proof in repeats.items():
        if (egg and proof["egg"] == egg) or completed == target:
            return target
    return None


def hunting(data, seed, turn, level, routes, *, repeats=None, request=None, gateways=None):
    """Offline projection. Supply only verified routes accessible to this viewer.

    Each repeat needs an independently tested spawner, native egg identity and
    measured cycle. Gateway allowances are fixed from the reviewed recipe.
    """
    repeats = repeats or {}
    gateways = gateways or {}
    offers = [{**o, "coins": o["coins"] * reputation(level)} for o in pilot(data)["offers"]]
    candidates = {h["id"]: h for h in data["hunts"] if h["pool"] in POOLS and routes.get(h["id"])}
    if request not in candidates or request not in repeats:
        request = None
    for pool, width in POOLS.items():
        choices = [h for h in data["hunts"] if h["pool"] == pool]
        chosen = draw(choices, seed, pool, turn, width, candidates.keys() - {request})
        if pool == "Field" and request:
            chosen = chosen[:1] + [candidates[request]]
        for h in chosen:
            target = h["id"]
            repeat = repeats.get(target)
            floor = hunt_quote(1200, level, **repeat["timing"]) if repeat else 0
            targeted = target == request
            offers.append({"id": "tmm:hunt/" + target.replace(":", "/"), "decree": HUNTING,
                           "kind": "hunt", "target": target, "count": h["qty"],
                           "coins": floor if targeted else max(h["coins"] * reputation(level), floor),
                           "minutes": 20 if h["pool"] == "Local" else 40, "hint": routes[target],
                           "slot": "repeat" if targeted else pool.lower()})
    ready = [g for g in data["gateways"] if gateways.get(g["id"], 0) > 0]
    for gate in draw(ready, seed, "Gateway", turn, 1):
        offers.append({"id": "tmm:gateway/" + gate["id"].split(":")[1], "decree": HUNTING,
                       "kind": "gateway", "target": gate["id"], "count": 1,
                       "coins": gate["fee"] * reputation(level), "allowance": gateways[gate["id"]],
                       "minutes": 40, "hint": "Win this encounter with a personal kill", "slot": "gateway"})
    for offer in offers:
        if offer["slot"] in ("local", "field", "danger", "gateway"):
            offer["postedRound"] = turn
    return offers


def premium_key(offer, player):
    """Use the posting round saved with the slip, even after travel or a board change."""
    if "postedRound" in offer:
        return player, offer["postedRound"], offer["id"]
    return None


def stack_count(count, limit):
    """Reserve a slip plus the rest of the hotbar. Never require remote storage."""
    if type(limit) is not int or limit < 1 or type(count) is not int or count < 1:
        raise ValueError("invalid stack facts")
    return (count + limit - 1) // limit


def shipment(lot, limit):
    if lot["group"] == "Industrial" or stack_count(lot["qty"], limit) > 27:
        return None
    key = "crafting_forestry" if lot["group"] == "Forestry" else lot["group"].lower()
    return {"id": "tmm:deliver/" + lot["id"].replace(":", "/"), "decree": "tmm_" + key,
            "kind": "delivery", "target": lot["id"], "count": lot["qty"], "coins": lot["coins"],
            "minutes": 60, "hint": "Main inventory", "slot": "delivery"}


def production(coins, materials, approved):
    """Up to two reviewed alternatives priced in base EMC. Keep the displaced quote visible."""
    result = list(coins)
    used = set()
    available = min(2, len(result) - 5)
    for i, offer in enumerate(result[:7]):
        if len(used) >= available:
            break
        reward = materials.get(offer["target"])
        if (not reward or reward["item"] not in approved or reward["item"] in used
                or reward["item"] in (offer["target"], "tmm:coin")
                or not 0 < reward["count"] <= reward["max_stack"]
                or reward["unit_emc"] * reward["count"] < offer["coins"] * 16):
            continue
        used.add(reward["item"])
        item = {"item": reward["item"], "count": reward["count"]}
        result[i] = {**offer, "coins": 0, "material": item, "opportunityCost": offer["coins"]}
    return result


def board(data, seed, loaded_seconds, level, routes, limits, *, decrees=INN, materials=None, **options):
    """Preview the visible rows. No installed/persistent board, clock, player or inventory writes."""
    if len(decrees) > 3 or len(set(decrees)) != len(decrees) or loaded_seconds < 0:
        raise ValueError("invalid board")
    turn = loaded_seconds // 120
    rows = {decree: [] for decree in decrees}
    approved = {}
    if materials:
        catalog = read("manifest/bountiful-contract-candidates.json")
        approved = {"tmm_" + family["id"]: {r["item"] for r in family["balance_reward_draft"]}
                    for family in catalog["general"]}
    for lot in data["orders"]:
        if lot["id"] in limits:
            offer = shipment(lot, limits[lot["id"]])
            if offer and offer["decree"] in rows:
                rows[offer["decree"]].append(offer)
    for decree, row in rows.items():
        if decree == HUNTING:
            rows[decree] = hunting(data, seed, turn, level, routes, **options)
        else:
            # Cycle seven at a time even when extra choices fit in unused board slots.
            shuffled = draw(row, seed, decree, turn, 7)
            extras = [offer for offer in row if offer not in shuffled]
            rows[decree] = production(shuffled, materials or {}, approved.get(decree, set())) + extras
    visible = [offer for row in rows.values() for offer in row[:7]]
    spare = [offer for row in rows.values() for offer in row[7:]]
    return visible + spare[:21 - len(visible)]


def pearl(gateway, values, coin_emc):
    path = gateway["id"].split(":")[1]
    recipe = read(f"kubejs/data/tmm/recipe/gateways/{path}.json")
    if (recipe["type"] != "gateways:gate_recipe" or recipe["gateway"] != gateway["id"]
            or recipe["result"] != {"id": "gateways:gate_pearl"}):
        raise ValueError("unreviewed Gateway recipe")
    items = Counter(recipe["key"][symbol]["item"] for symbol in "".join(recipe["pattern"]) if symbol != " ")
    missing = sorted(item for item in items if values.get(item, 0) <= 0)
    cost = None if missing else ceil(Fraction(sum(values[item] * n for item, n in items.items()), coin_emc))
    return {"target": gateway["id"], "count": 1, "coins": gateway["fee"], "minutes": 40,
            "ingredients": items, "missing": missing, "allowance": cost}


def review_lots(data, facts, values, coin_emc):
    prior = {"minecraft:" + name + "_block": price for name, _, price, _ in data["bulk"]}
    history = read("docs/qa/donor-reconciliation-20261204/shop-stack-evidence.json")
    known = {item for group in ("ordinary_tags", "vanilla_tag_members")
             for ids in history[group].values() for item in ids}
    result = []
    for lot in data["orders"]:
        target = lot["id"]
        limit = facts.get(target, {}).get("max_stack")
        unit = values.get(target, 0)
        competing = max(prior.get(target, 0), Fraction(lot["shop"]) * lot["qty"])
        price = delivery_quote(lot["qty"], unit, competing, coin_emc=coin_emc) if unit > 0 else None
        stacks = stack_count(lot["qty"], limit) if limit else None
        result.append({"target": target, "count": lot["qty"], "minutes": 60, "ledgerCoins": lot["coins"],
                       "questIV": prior.get(target), "historicalMaxStack": history["max_stack"] if target in known else None,
                       "mappedFloorCoins": price, "stacks": stacks, "oneTrip": stacks <= 27 if stacks else None})
    return result


def review_creatures(data):
    entities = read("docs/creatures/registry-v1.json")["entities"]
    folder = ROOT / "docs/registry/2026-11-29-2fb5d1cf/indexes/capability/entity_type"
    observed = {entity for path in folder.glob("*.json") for kind, entity, source in read(path)["rows"]
                if kind == "entity_type" and source == "runtime"}
    for h in data["hunts"]:
        entity = entities.get(h["id"])
        if (not entity or h["id"] not in observed or entity["category"] != "monster"
                or entity["hunter"]["prey"] != "allow"
                or entity["boss"]["classification"] != "no_boss_evidence"
                or entity["capture"]["disposition"] != "native_policy_pending"
                or (h["qty"], h["coins"], h["sec"]) != BASE.get(h["pool"])):
            raise ValueError("recheck candidate " + h["id"])


def rotation_summary(data):
    """Inspect the full, hypothetical ledger cycle in original order before route filtering."""
    routes = {h["id"]: h["source"] for h in data["hunts"]}
    counts = Counter(o["target"] for turn in range(43)
                     for o in hunting(data, None, turn, 0, routes))
    return {"species": len(counts), "frequency": Counter(counts.values())}


def review_shop(data):
    shop = read("config/qshop/shops/tmm.json")
    purchases = {}
    sales = set()
    for tab in shop["tabs"]:
        for entry in tab["entries"]:
            item = entry["item"]
            if entry["currency"] != "coins" or not isinstance(item, dict):
                continue
            key = (item["item"], item["count"])
            if entry["type"] == "BUY":
                purchases[key] = entry["price"]
            elif entry["type"] == "SELL":
                sales.add((*key, entry["price"], tab["name"]))
    equipment = ["helmet", "chestplate", "leggings", "boots", "sword"]
    gear = sum(purchases["minecraft:iron_" + piece, 1] for piece in equipment) + purchases["minecraft:arrow", 64]
    return {"starterGear": gear, "remaining": pilot(data)["offers"][0]["coins"] - gear,
            "staleBenchmarks": [row for row in data["shop"] if tuple(row) not in sales]}


def review_decrees():
    catalog = read("manifest/bountiful-contract-candidates.json")
    reagents = {f["id"]: f["test_decree_recipe_reagent"] for f in catalog["general"]}
    reagents.update(salvage="minecraft:rotten_flesh", mining="minecraft:cobblestone")
    by_reagent = {item: [key] for key, item in reagents.items()}
    if len(by_reagent) != len(reagents):
        raise ValueError("conflicting general decree proposals")
    for family in catalog["schools"] + catalog["transformations"]:
        item = family.get("test_decree_recipe_reagent")
        if item:
            by_reagent.setdefault(item, []).append(family["id"])
    return {"paperPlus": reagents, "specialistConflicts": {k: v for k, v in by_reagent.items() if len(v) > 1},
            "heldSchools": [f["id"] for f in catalog["schools"]],
            "heldFormsAndClasses": [f["id"] for f in catalog["transformations"]]}


def report(snapshot=None, expected_sha=None, multiplier=None, capturing=None):
    """Keep evidence from an actual export separate from the original price assumptions."""
    data = ledger()
    review_creatures(data)
    policy = read("manifest/adventurer-shop-policy.json")
    facts, values, source = {}, {}, None
    if snapshot:
        from generate_adventurer_shop import load_snapshot
        from emc_quote_units import runtime_currency_policy
        facts, values, evidence, _ = load_snapshot(snapshot, expected_sha)
        policy = runtime_currency_policy(policy, values, multiplier)
        source = {"source_sha_label": evidence["source_sha_label"], "source_sha_verified": False,
                  "projecte_map_generation": evidence["projecte_map_generation"]}
    capture = read(Path(capturing).resolve()) if capturing else None
    return {"installReady": False, "snapshot": source, "design": data["design"],
            "shopReview": review_shop(data), "decreeReview": review_decrees(),
            "assumedAllRoutes43Rounds": rotation_summary(data),
            "trials": trials(data), "historicalHuntPools": Counter(h["pool"] for h in data["hunts"]),
            "nativeMatchesAwaitingSurvivalTest": eligible_eggs(data, capture),
            "heldReserveMatches": eligible_eggs(data, capture, reserve=True),
            "orders": review_lots(data, facts, values, policy["coin_emc"]),
            "gateways": [pearl(g, values, policy["coin_emc"]) for g in data["gateways"]]}
