#!/usr/bin/env python3
"""Populate a REVIEW-ONLY offer list from the real archived Thanksgiving EMC census.

Use historical stack evidence and the reviewed metal and direct-ore projections only.
The review artifact now includes an owner-approved provisional stock proposal;
unverified nested members stay out, historical assumptions labeled, no live config write.
"""
from __future__ import annotations
import argparse
import collections
import gzip
import json
import tempfile
from pathlib import Path
from audit_emc_coverage import items, emc_values
from audit_emc_snapshot import validate
from generate_adventurer_shop import ROOT, POLICY, PARDON, generate, quote

ARCHIVE = ROOT / "docs/qa/thanksgiving-2026-11-25/collection/emc"
TAG_ROOT = ROOT / "kubejs/data/tmm/tags/item/shop"
SINGLE = {"minecraft:mushroom_stew", "minecraft:beetroot_soup", "minecraft:rabbit_stew"}
SIXTEEN = {"minecraft:egg", "minecraft:honey_bottle", "minecraft:ender_pearl"}

def explicit_policy_facts(registry):
    if not TAG_ROOT.is_dir() or not any(TAG_ROOT.rglob("*.json")):
        raise ValueError("Missing active pack-owned shop policy tags")
    tags = collections.defaultdict(set)
    observed = json.loads((ROOT / "docs/qa/donor-reconciliation-20261204/shop-stack-evidence.json").read_text())
    nested = dict(observed["vanilla_tag_members"])
    for name, members in observed["ordinary_tags"].items():
        active = json.loads((TAG_ROOT.parent / "emc/ordinary" / (name + ".json")).read_text())
        nested["tmm:emc/ordinary/" + name] = set(members).intersection(active["values"])
    verified_bulk = {item for group in nested.values() for item in group}
    unresolved = []
    absent = []
    for path in sorted(TAG_ROOT.rglob("*.json")):
        relative = path.relative_to(TAG_ROOT).with_suffix("").as_posix()
        for value in json.loads(path.read_text())["values"]:
            item = value if isinstance(value, str) else value["id"]
            if item.startswith("#") and item[1:] in nested:
                for member in nested[item[1:]]:
                    if member in registry:
                        tags[member].add("tmm:shop/" + relative)
            elif item.startswith("#"):
                unresolved.append({"policy_tag": relative, "reference": item})
            elif item in registry:
                tags[item].add("tmm:shop/" + relative)
            else:
                absent.append({"policy_tag":relative,"item":item})
    facts = {}
    for item, tag_set in tags.items():
        relic = bool(tag_set & {"tmm:shop/buy/relics","tmm:shop/buy/artifacts"})
        ore = "tmm:shop/buy/ores" in tag_set
        gear = "tmm:shop/buy/iron_gear" in tag_set
        # Review assumptions only, not actual runtime component/stack facts.
        if item in verified_bulk:
            max_stack = observed["max_stack"]
        elif item == "minecraft:arrow":
            max_stack = 64
        elif not item.startswith("minecraft:") and any(tag.startswith("tmm:shop/sell/") for tag in tag_set):
            continue  # no guessed stack sizes for wholesale transactions
        else:
            max_stack = (1 if relic or gear or item in SINGLE or not item.startswith("minecraft:")
                     else 16 if item in SIXTEEN else 64)
        facts[item] = {"tags":sorted(tag_set),"max_stack":max_stack,"food":False,
                       "spawn_egg":False,"block_item":ore,"relic_template":relic}
    return facts, unresolved, absent

def provisional_candidate(facts, values, policy, template):
    """Reproduce the checked-in stock without carrying forward old commodity quotes."""
    if (policy["coin_emc"], policy["penny_emc"]) != (16, 1):
        raise ValueError("Expected the approved 16/1 base policy")
    verified = values.get("tmm:coin") == 64
    mapped = dict(values) if verified else {}
    # The 0.1.3-dev provider postdates the archive. Replay the explicit
    # ProjectE anchor only for this pinned shop item, never generic fallbacks.
    if verified and PARDON in facts:
        anchors = json.loads((ROOT / "config/ProjectE/custom_emc.json").read_text())["entries"]
        mapped[PARDON] = next(e["emc"] for e in anchors if e["id"] == PARDON)
    # The old census predates the reviewed direct-drop ore roots. Use the
    # actual pack mappings and require the corresponding measured output.
    roots = ROOT / "kubejs/data/projecte/pe_custom_conversions/defaults.json"
    for value in json.loads(roots.read_text())["values"]["before"]:
        item = value.get("id", "")
        if verified and item.endswith("_ore") and item in facts:
            mapped[item] = value["emc_value"]
    if verified:
        # Only for this provisional replay. Production quotes always use the
        # matching post-map export (including actual resolved recipes and tags).
        metals = json.loads(roots.with_name("metals.json").read_text())
        anchors = {v["tag"]: v["emc_value"] for v in metals["values"]["before"]}
        for item, family in policy["ore_family_overrides"].items():
            # Nether gold shares the price anchor but has a distinct drop family.
            tag = "c:ores/" + ("gold" if family == "gold_nuggets" else family)
            if item in facts and item in mapped and tag in anchors:
                mapped[item] = anchors[tag]
        for metal in ("iron", "copper", "gold"):
            item = "minecraft:" + metal + "_ingot"
            if item in mapped:
                mapped[item] = anchors["c:ingots/" + metal]
        # Historical gear agrees exactly with the vanilla ingredient totals.
        # Hold a divergent or incomplete recipe instead of retaining a stale quote.
        for part, (ingots, sticks) in {
            "axe": (3, 2), "pickaxe": (3, 2), "sword": (2, 1), "boots": (4, 0),
            "helmet": (5, 0), "leggings": (7, 0), "chestplate": (8, 0),
        }.items():
            item = "minecraft:iron_" + part
            if item not in mapped:
                continue
            iron = values.get("minecraft:iron_ingot", 0)
            stick = values.get("minecraft:stick", 0)
            if iron and (not sticks or stick) and mapped[item] == ingots * iron + sticks * stick:
                mapped[item] = ingots * anchors["c:ingots/iron"] + sticks * stick
            else:
                del mapped[item]
    generated, audit = generate(facts, mapped, policy, template)
    # Scrolls were added after the historical EMC export.
    # Keep the approved exceptions separate from that export's commodity evidence.
    fixed = next(t for t in template["tabs"] if t["uuid"] == "tmm-curious-scrolls")
    if not any(t["uuid"] == fixed["uuid"] for t in generated["tabs"]):
        generated["tabs"].insert(5, fixed)
    return generated, {
        "historical_unit_anchor_verified": verified,
        "historical_coin_emc": values.get("tmm:coin"),
        "offer_count": sum(len(t["entries"]) for t in generated["tabs"]),
        "tabs": {t["name"]: len(t["entries"]) for t in generated["tabs"]},
        "offers": audit,
        "remaining_gates": ["Same-build #47 export, actual mapped values and caps",
                            "Component evidence for gems, potions and Gateways",
                            "Live stock, scrolling, stages and settlement"],
    }


def preview(archive, out):
    with tempfile.TemporaryDirectory() as d:
        snapshot = Path(d)
        for name in ("items","emc","status","metadata"):
            (snapshot / (name+".json")).write_bytes(gzip.decompress((archive/(name+".json.gz")).read_bytes()))
        report = validate(snapshot)
        registry = items(snapshot/"items.json")
        values = emc_values(snapshot/"emc.json")
    policy = json.loads(POLICY.read_text())
    catalog = json.loads((ROOT/"manifest/quest_shop_catalog.json").read_text())
    receipt = catalog.get("provisional_receipt")
    template_path = ROOT / (receipt["legacy_template"] if receipt else "config/qshop/shops/tmm.json")
    template = json.loads(template_path.read_text())
    facts, unresolved, absent = explicit_policy_facts(registry)
    candidate, audit = generate(facts, values, policy, template)
    # Historical review remains distinct from the provisional stock proposal.
    # Separate the current pinned item from the unmodified historical audit.
    provisional_facts, _, _ = explicit_policy_facts(registry | {PARDON})
    provisional, rollout = provisional_candidate(provisional_facts, values, policy, template)
    if receipt:
        import hashlib
        expected = (json.dumps(provisional, indent=2) + "\n").encode()
        installed = (ROOT/"config/qshop/shops/tmm.json").read_bytes()
        if expected != installed or hashlib.sha256(expected).hexdigest() != receipt["shop_sha256"]:
            raise ValueError("Active provisional shop is not the reviewed deterministic historical candidate")
        if rollout["offer_count"] != receipt["offer_count"]:
            raise ValueError("Provisional offer count mismatch")
    by_category = collections.Counter()
    status = collections.Counter()
    for row in audit:
        status[row["status"]] += 1
        if row["status"] in ("quoted","gated_quote"):
            by_category[row["direction"]+":"+row["category"]] += 1
    diamond = []
    for item in policy["diamond_stock"]["items"]:
        base = values.get(item,0)
        tiers = {}
        for mult in policy["diamond_stock"]["multipliers"]:
            q = quote(base*mult,1,"BUY",policy)
            tiers[str(mult)] = q[1] if q else None
        diamond.append({"item":item,"base_emc":base,"illustrative_prices_coins":tiers})
    data = {"review_only":True,"install_ready":False,
            "source_sha_label":report["source_sha_label"],
            "source_sha_verified":False,"captured_utc":report.get("captured_utc"),
            "registry_items":report["registry_items"],"positive_items":report["positive_items"],
            "snapshot_file_sha256":report["snapshot_file_sha256"],
            "assumptions":["Historical EMC values only; not current build",
                "Explicit policy IDs plus recorded ordinary and vanilla tag members only",
                "Wholesale uses observed bulk members and known vanilla caps. Ore block identity follows reviewed policy.",
                "No gem variants or actual enchanted stacks; no live shop deployment"],
            "status_counts":dict(sorted(status.items())),
            "quoted_by_category":dict(sorted(by_category.items())),
            "quoted_total":sum(by_category.values()),"unresolved_tag_refs":unresolved,
            "absent_policy_ids":absent,"diamond_price_preview":diamond,"offers":audit,
            "provisional_rollout":rollout,"provisional_shop_candidate":provisional}
    out.mkdir(parents=True,exist_ok=False)
    (out/"historical-shop-review.json").write_text(json.dumps(data,indent=2)+"\n")
    print(json.dumps({k:data[k] for k in ("source_sha_label","captured_utc","registry_items",
        "positive_items","quoted_total","quoted_by_category","status_counts","diamond_price_preview")},indent=2))
    print("Absent explicit IDs:",len(absent),"Unresolved tag references:",len(unresolved))
    print("PROVISIONAL_ROLLOUT",json.dumps({k:v for k,v in rollout.items() if k not in ("offers","legacy_preserved","legacy_held")},sort_keys=True))
    for row in audit:
        if row["status"] in ("quoted","gated_quote") and row["item"] in {
            "minecraft:deepslate_diamond_ore","minecraft:deepslate_iron_ore","minecraft:diamond",
            "minecraft:iron_ingot","minecraft:cooked_beef","artifacts:cloud_in_a_bottle","relics:chorus_staff"}:
            print("OFFER",json.dumps(row,sort_keys=True))
    return data

if __name__ == "__main__":
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("--archive",type=Path,default=ARCHIVE)
    p.add_argument("--output-dir",type=Path,required=True)
    a=p.parse_args()
    preview(a.archive,a.output_dir)
