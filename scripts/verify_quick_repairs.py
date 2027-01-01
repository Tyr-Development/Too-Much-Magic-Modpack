#!/usr/bin/env python3
"""Source-only regression guard, no Minecraft boot or world mutation."""
import hashlib
import json
from pathlib import Path
from verify_ftb_filter_pin import validate_ftb_filter_pin

ROOT = Path(__file__).resolve().parents[1]
def read(p): return (ROOT / p).read_text(encoding="utf-8")

BIO_MUTAGEN = "data/tyr_progression/recipe/bio_mutagen.json"


def verify_bio_mutagen(rec):
    assert rec["type"] == "minecraft:crafting_shapeless" and len(rec["ingredients"]) == 9
    assert all(isinstance(v, dict) and set(v) == {"item"} for v in rec["ingredients"])
    ids = [v["item"] for v in rec["ingredients"]]
    assert ids.count("minecraft:moss_block") == 4
    assert ids.count("minecraft:rotten_flesh") == 4
    assert ids.count("minecraft:spider_eye") == 1
    assert rec["result"] == {"id": "tyr_progression:bio_mutagen", "count": 1}


def main():
    from verify_extracted_products import mode, verify_receipts
    if mode() == "release":
        verify_receipts(ROOT)
        receipt = json.loads(read("docs/qa/provider-refresh-20261204.json"))["first_party_release_receipts"]["tyr_progression"]
        # Exact released archive is independently checked by first-party CI.
        rec = receipt["bio_mutagen_recipe"]["recipe"]
    else:
        rec = json.loads(read("compat/progression/src/main/resources/" + BIO_MUTAGEN))
    verify_bio_mutagen(rec)
    intro = read("config/ftbquests/quests/chapters/intro.snbt")
    assert intro.count('id: "enigmaticlegacyplus:unwitnessed_amulet"') == 1
    # Hard Mode uses the ring as both its map icon and its one personal item.
    hard_mode = intro.split('id: "544DE11900000001"', 1)[1].split("\n\t\t}", 1)[0]
    assert 'icon: { id: "enigmaticlegacyplus:cursed_ring" }' in hard_mode
    assert intro.count('item: { id: "enigmaticlegacyplus:cursed_ring"') == 1
    assert ('id: "544D701000100003", type: "item", item: { id: "enigmaticlegacyplus:cursed_ring", '
            'count: 1 }, count: 1, team_reward: false, exclude_from_claim_all: true') in hard_mode
    assert intro.count('id: "ars_elemental:curio_bag"') == 2 # icon + reward
    assert not (ROOT / "kubejs/data/tmm/function/rewards/first_log.mcfunction").exists()
    vanilla = read("config/ftbquests/quests/chapters/vanilla.snbt")
    log_quest = vanilla.split('id: "544D4D1100000001"', 1)[1].split("\n\t\t}", 1)[0]
    assert 'id: "544D701000200003"' in intro and 'ars_elemental:curio_bag' not in log_quest
    assert 'id: "minecraft:torch"' not in log_quest
    assert not (ROOT / "kubejs/data/tmm/advancement/first_log.json").exists()
    assert 'advancement: "tmm:first_log"' not in vanilla
    assert 'item: { components: { "ftbfiltersystem:filter": "ftbfiltersystem:item_tag(minecraft:logs)" }, count: 1, id: "ftbfiltersystem:smart_filter" }' in log_quest
    assert 'task.544D4D1200000001.title: "Any Log or Stem"' in read("config/ftbquests/quests/lang/en_us.snbt")
    pin = read("mods/ftb-filter-system.pw.toml")
    validate_ftb_filter_pin(pin)
    authored = json.loads(read("manifest/quest_content.json"))["quests"]
    resolved = json.loads(read("manifest/quest_content_resolved.json"))["quests"]
    for records in (authored, resolved):
        welcome = next(v for v in records if v["chapter"] == "Information" and v["title"] == "Welcome to Too Much Magic")
        assert welcome["reward"]["item"] == "enigmaticlegacyplus:unwitnessed_amulet"
    for rec in authored:
        if rec["title"] == "Punch a Tree" and rec["chapter"] == "Vanilla":
            assert rec["reward"] == {"xp": 10, "item": "minecraft:stick", "count": 2}
            assert rec["criterion"] == {"type": "item_tag", "id": "minecraft:logs", "filter": "ftbfiltersystem"}
    dragon = read("defaultconfigs/dragonsurvival-server.toml")
    for s in ("start_with_dragon_choice = false", "allow_dragon_choice_from_inventory = false",
              "transform_altar = true", "no_humans_allowed = false"):
        assert s in dragon, s
    enig = read("defaultconfigs/enigmaticlegacyplus-server.toml")
    assert "[sevenCurses]" in enig and "giveStarterGear = false" in enig and "autoEquip = false" in enig
    sources = json.loads(read("manifest/integration-sources.json"))
    # Historical retirement-only QA deferred the draft; once source is merged,
    # require exact original provenance PLUS a positive pending-JAR gate instead.
    # Never silently treat source-only installation as a playable mod.
    trader_source = next(
        (s for s in sources["streams"] if s["name"] == "traders-vengeance-module"),
        None,
    )
    if trader_source is None:
        assert "feature/traders-vengence" in sources["deferred_pending_runtime"]
    else:
        assert trader_source["branch"] == "test/full-integration"
        assert trader_source["integrated_into_baseline"] is True
        assert trader_source["source_commit"] == "a5c8f32bd50744e2b3e083273c50e75d93b27c82"
        assert trader_source["paths"] == ["compat/traders-vengeance/"]
        assert "feature/traders-vengence" in sources["covered_by_baseline"]
        if trader_source["mode"] == "pinned-upstream-release":
            from first_party_runtime import release_pins, selected
            pins = release_pins(ROOT)
            assert "traders_vengeance" in pins
            assert pins["traders_vengeance"]["repository"] == "Tyr-Development/Traders-Vengeance"
            assert any(mod == "traders_vengeance" for _, mod, _ in selected(ROOT))
            assert not (ROOT / "compat/traders-vengeance/src").exists()
            assert any("TRADER'S VENGEANCE" in s and "pending" in s
                       for s in sources["pending_runtime_work"])
        else:
            assert trader_source["mode"] == "source-module-ci-not-installed"
            assert any("TRADER'S VENGEANCE" in s and "NOT an installed" in s
                       for s in sources["pending_runtime_work"])
        # Do not confuse a compiled source directory with a Packwiz-installed JAR.
        assert not (ROOT / "mods/traders-vengeance.pw.toml").exists()

    index, pack = read("index.toml"), read("pack.toml")
    assert f'hash = "{hashlib.sha256(index.encode()).hexdigest()}"' in pack
    files = ("config/ftbquests/quests/chapters/intro.snbt",
             "config/ftbquests/quests/chapters/vanilla.snbt",
             "config/ftbquests/quests/lang/en_us.snbt",
             "mods/ftb-filter-system.pw.toml",
             "defaultconfigs/dragonsurvival-server.toml",
             "defaultconfigs/enigmaticlegacyplus-server.toml")
    for p in files:
        digest = hashlib.sha256(read(p).encode()).hexdigest()
        assert f'file = "{p}"\\nhash = "{digest}"'.replace("\\n", "\n") in index, p
    print("PASS quick fixes: recipe shape, reward IDs, no auto-gifts, configs, trader registry, packwiz chain")

if __name__ == "__main__":
    main()
