"""Read-only review of matched food facts. Never use this as a pricing mapper."""
from collections import defaultdict
from fractions import Fraction


def recipe_detail(name, row, values):
    """Explain ordinary crafting only. An unknown input is never free."""
    slots = []
    flags = set()
    subtotal = 0
    for alternatives in row["slots"]:
        if len(alternatives) > 1:
            flags.add("alternative_inputs")
        costs = {}
        for item, remainder in sorted(alternatives.items()):
            if remainder:
                flags.add("reusable_tool" if remainder == item else "container_return")
            if item == remainder:
                costs[item] = 0
            elif item not in values or (remainder and remainder not in values):
                flags.add("unmapped_input_or_return")
                costs[item] = None
            else:
                costs[item] = values[item] - (values[remainder] if remainder else 0)
                if values[item] == 0:
                    flags.add("mapped_zero_input")
                if costs[item] < 0:
                    flags.add("return_exceeds_input")
        if subtotal is not None:
            subtotal = None if None in costs.values() else subtotal + min(costs.values())
        slots.append({"returns": alternatives, "net_runtime_emc": costs})
    item = row["output"]
    count = row["count"]
    if type(count) is not int or count <= 0 or not slots:
        raise ValueError("Invalid crafting output or input count for " + name)
    if subtotal is not None and item in values:
        delta = values[item] * count - subtotal
        if delta > 0:
            flags.add("above_cheapest_ingredients")
        if delta <= -count:
            flags.add("below_this_route")
    return {"id": name, "output_count": count, "slots": slots,
            "least_net_batch_emc": subtotal, "flags": sorted(flags)}


def food_review(facts, values, crafting, coin, multiplier, maximum, top=25):
    """Rank all foods and eligible menu candidates independently of today's random roll."""
    if type(coin) is not int or coin <= 0 or type(multiplier) is not int or multiplier <= 0:
        raise ValueError("Invalid food or coin multiplier")
    by_output = defaultdict(list)
    for name, recipe in sorted(crafting.get("recipes", {}).items()):
        by_output[recipe["output"]].append(recipe_detail(name, recipe, values))
    rows, held = [], []
    for item, fact in sorted(facts.items()):
        if not fact["food"]:
            continue
        tagged = "tmm:shop/buy/food" in fact["tags"] and not item.startswith("minecraft:")
        # A held component quote cannot fall back to the bare map. Old receipts
        # support a separate, explicitly provisional ranking only.
        native = "food_status" in fact
        status = fact.get("food_status", "bare_map_only")
        amount = fact.get("food_unit_emc") if native else values.get(item)
        if native and ((status == "VALUED") != ("food_unit_emc" in fact)):
            raise ValueError("Inconsistent food quote for " + item)
        if native and status == "VALUED" and (type(amount) is not int or amount <= 0):
            raise ValueError("Invalid valued food quote for " + item)
        if amount is None or amount == 0:
            held.append({"id": item, "status": status, "menu_tag": tagged})
            continue
        if type(amount) is not int or amount < 0:
            raise ValueError("Invalid food EMC for " + item)
        price = -(-amount * multiplier // coin)
        reasons = set()
        if fact.get("food_effects"):
            reasons.add("food_effects")
        if not by_output.get(item):
            reasons.add("no_simple_crafting_evidence")
        if price > maximum:
            reasons.add("price_overflow")
        if not native:
            reasons.add("verify_default_stack")
        if values.get(item) != amount:
            reasons.add("component_price_differs")
        for route in by_output.get(item, []):
            reasons.update(route["flags"])
        eligible = tagged and fact.get("food_stack_count", 1) == 1 and price <= maximum
        rows.append({"id": item, "unit_emc": amount, "coin_equivalent": str(Fraction(amount, coin)),
                     "price_basis": status, "menu_candidate": eligible,
                     "menu_coins": price if eligible else None, "review": sorted(reasons)})
    rows.sort(key=lambda r: (-r["unit_emc"], r["id"]))
    menu = [r for r in rows if r["menu_candidate"]]
    return {"food_count": len(rows) + len(held), "held": held, "menu_candidates": len(menu),
            "top_foods": rows[:top], "top_menu": menu[:top], "coin_runtime_emc": coin,
            "food_multiplier": multiplier, "crafting_by_output": dict(by_output),
            "unsupported_recipes": crafting.get("unsupported", []),
            "scope": "Plain crafting routes only. Check machine recipes and actual map provenance before changing anchors."}
