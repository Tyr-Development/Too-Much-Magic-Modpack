#!/usr/bin/env python3
"""Build/check B19 Gateways to Eternity native JSON from the verified manual mob cohort.

Inputs: manifest/gateway_required_mobs.json. Writes to a precisely scoped,
generator-owned family of kubejs/data/tmm/gateways/mob_*.json and
kubejs/data/tmm/recipe/gateways/mob_*.json files.
After --write, update packwiz index.toml and pack.toml before playing.
"""
from __future__ import annotations

import argparse
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = ROOT / "manifest/gateway_required_mobs.json"
ID = re.compile(r"^[a-z0-9_.-]+:[a-z0-9_./-]+$")


CASTER_LOOT = "kubejs/data/tmm/loot_table/gateways"
CASTER_REWARD = "reward.tmm.caster_supplies"


def scroll_pool(rolls, school=None):
    # Let Iron's populate real scroll components and enforce its loot exclusions.
    spell = {"function": "irons_spellbooks:randomize_spell",
             "quality": {"min": 0.0, "max": 1.0}}
    if school:
        spell["spell_filter"] = {"school": "irons_spellbooks:" + school}
    return {"rolls": rolls, "entries": [{"type": "minecraft:item",
            "name": "irons_spellbooks:scroll", "functions": [spell]}]}


def completion_loot():
    ink = {"rolls": {"type": "minecraft:uniform", "min": 16, "max": 24},
           "entries": [{"type": "minecraft:item", "weight": weight,
                        "name": "irons_spellbooks:" + tier + "_ink"}
                       for tier, weight in (("common", 55), ("uncommon", 28),
                                            ("rare", 12), ("epic", 4), ("legendary", 1))]}
    runes = {"rolls": 3, "entries": [{"type": "minecraft:item",
                                      "name": "irons_spellbooks:blank_rune"}]}
    return {"type": "minecraft:chest", "pools": [ink, runes, scroll_pool(1)]}


def caster_encounter(gate, school, files):
    for level, wave in enumerate(gate["waves"][1:], 1):
        wave["max_wave_time"] += 800 * level
        wave["modifiers"] = [
            {"type": "gateways:attribute", "attribute": "minecraft:generic.max_health",
             "operation": "add_multiplied_total", "value": 0.5 * level},
            {"type": "gateways:mob_effect", "effect": {"effect": "minecraft:resistance",
             "amplifier": level - 1, "visible": True}}]
    # Keep the shared supplies and themed scrolls in one completion reward.
    name = "mob_caster_" + school
    pools = [{"rolls": 1, "entries": [{"type": "minecraft:loot_table",
                                      "value": "tmm:gateways/mob_caster_supplies"}]},
             scroll_pool(2, None if school == "any" else school)]
    files[f"{CASTER_LOOT}/{name}.json"] = json.dumps(
        {"type": "minecraft:chest", "pools": pools}, indent=2) + "\n"
    gate["rewards"].append({"type": "gateways:loot_table",
                            "loot_table": "tmm:gateways/" + name, "desc": CASTER_REWARD})


def render(manifest: dict) -> dict[str, str]:
    assert manifest["gateway_mod"] == "GatewaysToEternity-1.21.1-5.1.0"
    targets = manifest["targets"]
    assert targets
    assert len({x["entity"] for x in targets}) == len(targets), "duplicate entity"
    files: dict[str, str] = {}
    lang: dict[str, str] = {}
    recipes: set[str] = set()
    for t in targets:
        entity = t["entity"]
        assert ID.fullmatch(entity), entity
        assert t["family"] in ("ars", "irons"), entity
        assert t["tier"] in ("common", "elite"), entity
        assert t.get("kind", "combat") in ("combat", "friendly_reward"), entity
        if t.get("kind") == "friendly_reward":
            assert ID.fullmatch(t["encounter_entity"]), entity
            assert t["family"] == "ars", entity
        assert ID.fullmatch(t["catalyst"]) and t["catalyst"].startswith("minecraft:"), entity
        rid = f"mob_{t['family']}_{entity.split(':', 1)[1]}"
        assert rid not in recipes, rid
        recipes.add(rid)
        gateway = f"tmm:{rid}"
        elite = t["tier"] == "elite"
        n = [1, 1, 1] if elite else [1, 2, 3]
        friendly = t.get("kind") == "friendly_reward"
        opponent = t["encounter_entity"] if friendly else entity
        rewards = ([{"type": "gateways:summon", "entity": {
            "entity": entity, "count": 1, "finalize_spawn": True}}] if friendly else [])
        rewards.append({"type": "gateways:experience", "experience": 100 if elite else 40, "orb_size": 20})
        parchment = t.get("parchment_completion_count", 0)
        assert type(parchment) is int and 0 <= parchment <= 2
        if parchment:
            assert t["family"] == "irons" and not friendly
            rewards.append({"type": "gateways:stack", "stack": {"id": "improvableskills:parchment_fragment", "count": parchment}})
        definition = {
            "type": "gateways:normal",
            "size": "medium" if elite else "small",
            "color": "#5AA6D8" if t["family"] == "ars" else "#9D63C9",
            "rules": {
                "spawn_range": 8, "leash_range": 32, "spacing": 48,
                "remove_mobs_on_failure": True, "requires_nearby_player": True},
            "waves": [
                {"entities": [{"entity": opponent, "count": count, "finalize_spawn": True}],
                 "max_wave_time": 1400 if elite else 1000,
                 "setup_time": 100 if i == 0 else 160}
                for i, count in enumerate(n)],
            "rewards": rewards,
            "failures": []}
        if "scroll_school" in t:
            assert t["family"] == "irons" and not friendly
            caster_encounter(definition, t["scroll_school"], files)
        recipe = {
            "type": "gateways:gate_recipe", "group": "tmm_progression_mobs",
            "pattern": [" C ", "SMS", " E "],
            "key": {
                "C": {"item": t["catalyst"]},
                "S": {"item": "minecraft:iron_ingot"},
                "M": {"item": manifest["recipe"]["magic_token"][t["family"]]},
                "E": {"item": "minecraft:ender_pearl"}},
            "result": {"id": "gateways:gate_pearl"},
            "gateway": gateway}
        files[f"kubejs/data/tmm/gateways/{rid}.json"] = json.dumps(definition, indent=2) + "\n"
        files[f"kubejs/data/tmm/recipe/gateways/{rid}.json"] = json.dumps(recipe, indent=2) + "\n"
        lang[gateway.replace(":", ".")] = t["display_name"] + " Encounter"
    files[f"{CASTER_LOOT}/mob_caster_supplies.json"] = json.dumps(completion_loot(), indent=2) + "\n"
    lang[CASTER_REWARD] = "16–24 inks, 3 blank runestones and 3 spell scrolls"
    files["kubejs/assets/tmm/lang/en_us.json"] = json.dumps(lang, indent=2) + "\n"
    return files


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--write", action="store_true")
    args = ap.parse_args()
    expected = render(json.loads(MANIFEST.read_text(encoding="utf-8")))
    existing = [p.relative_to(ROOT).as_posix() for prefix in (
        "kubejs/data/tmm/gateways", "kubejs/data/tmm/recipe/gateways", CASTER_LOOT)
        for p in (ROOT / prefix).glob("mob_*.json")]
    if args.write:
        for old in existing:
            if old not in expected:
                (ROOT / old).unlink()
        for path, content in expected.items():
            p = ROOT / path
            p.parent.mkdir(parents=True, exist_ok=True)
            if "/lang/" in path:
                current = json.loads(p.read_text(encoding="utf-8")) if p.is_file() else {}
                incoming = json.loads(content)
                conflicts = {k for k, v in incoming.items() if k in current and current[k] != v}
                assert not conflicts, "Conflicting shared locale keys: " + ", ".join(sorted(conflicts))
                current.update(incoming)
                content = json.dumps(current, indent=2, ensure_ascii=False) + "\n"
            p.write_text(content, encoding="utf-8")
        print(f"WROTE {len(expected)} files; shared locale keys merged; run packwiz refresh and runtime QA")
    else:
        assert set(existing) == {p for p in expected if p.endswith(".json") and "/lang/" not in p}, "generated JSON files mismatch catalog"
        for path, content in expected.items():
            actual = (ROOT / path).read_text(encoding="utf-8")
            if "/lang/" in path:
                expected_keys = json.loads(content)
                actual_keys = json.loads(actual)
                assert all(actual_keys.get(k) == v for k, v in expected_keys.items()), "missing/conflicting locale keys: " + path
            else:
                assert actual == content, f"out of date: {path}"
        print(f"PASS: {len(expected)} generated gateway/recipe files and shared locale subset match manifest; no runtime claims")


if __name__ == "__main__":
    main()
