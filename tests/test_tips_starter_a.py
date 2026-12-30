"""Type-A static regression for the TMM informational starter hub (no game boot)."""
from __future__ import annotations

import hashlib
import json
import re
import tomllib
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
STARTER_ID = "544D502001500000"
QUESTDIR = ROOT / "config/ftbquests/quests"
KUBE = ROOT / "kubejs/data/tmm"


def load(path: str):
    return json.loads((ROOT / path).read_text(encoding="utf-8"))


class TipsStarterA(unittest.TestCase):
    def test_all_tips_are_browsable_and_guide_nodes_are_personal(self):
        authored = [q for q in load("manifest/quest_content.json")["quests"]
                    if q["chapter"] == "Tips & Tricks"]
        resolved = [q for q in load("manifest/quest_content_resolved.json")["quests"]
                    if q["chapter"] == "Tips & Tricks"]
        self.assertEqual(len(authored), 35)
        self.assertEqual(len(resolved), 35)
        self.assertEqual(len({q["title"] for q in authored}), 35)
        self.assertTrue(all(q["optional"] and not q.get("depends") for q in authored))
        self.assertEqual([(q["title"], q["criterion"]) for q in authored if q["criterion"]["type"] != "checkmark"],
                         [("CobbleGen Galore", {"type": "item", "id": "cobblegengalore:block_gen_stone", "count": 1})])
        self.assertEqual(len({q["quest_id"] for q in resolved}), 35)
        kit = next(q for q in load("manifest/quest_content_resolved.json")["quests"]
                   if q["quest_id"] == STARTER_ID)
        self.assertEqual(kit["chapter"], "Information")
        self.assertEqual(kit["title"], "Claim Your Starter Supplies")
        self.assertEqual(kit["reward"]["command"],
                         "execute as {p} run function tmm:rewards/starter_kit")
        self.assertFalse(any(q["reward"].get("command") for q in resolved
                             if q["quest_id"] != STARTER_ID))

    def test_single_claim_marker_and_no_automatic_item_grants(self):
        old = load("kubejs/data/tmm/advancement/starter_kit.json")
        self.assertEqual(old["criteria"]["first_tick"]["trigger"], "minecraft:impossible")
        self.assertNotIn("rewards", old)
        login = load("kubejs/data/tmm/advancement/starter_first_login.json")
        self.assertEqual(login["criteria"]["first_tick"]["trigger"], "minecraft:tick")
        self.assertEqual(login["rewards"]["function"], "tmm:rewards/starter_first_login")
        login_cmd = (KUBE / "function/rewards/starter_first_login.mcfunction").read_text()
        self.assertIn("improvableskills book unlock @s true", login_cmd)
        self.assertNotIn("give @s", login_cmd)
        claimed = load("kubejs/data/tmm/advancement/starter_kit_claimed.json")
        self.assertEqual(claimed["criteria"]["claimed"]["trigger"], "minecraft:impossible")
        cmd = (KUBE / "function/rewards/starter_kit.mcfunction").read_text()
        meaningful = [line.strip() for line in cmd.splitlines()
                      if line.strip() and not line.lstrip().startswith("#")]
        self.assertEqual(len(meaningful), 3)
        for line in meaningful[:2]:
            self.assertIn("unless entity @s[advancements={tmm:starter_supplies=true}]", line)
            self.assertIn("unless entity @s[advancements={tmm:starter_kit_claimed=true}]", line)
            self.assertIn("unless entity @s[advancements={tmm:starter_kit=true}]", line)
        manifest = load("manifest/starter_guidebooks.json")
        self.assertEqual(manifest["schema"], 1)
        books = manifest["books"]
        self.assertGreaterEqual(len(books), 22)
        self.assertEqual(len({b["mod"] for b in books}), len(books))
        self.assertEqual(len({(b["item"], tuple(sorted(b.get("components", {}).items())))
                              for b in books}), len(books))
        for book in books:
            self.assertRegex(book["item"], r"^[a-z0-9_.-]+:[a-z0-9_./-]+$")
            self.assertRegex(book["mod"], r"^[a-z0-9_.-]+$")
            self.assertTrue(book["name"] and book["source"])
            self.assertNotIn("akashictome:defined_mod", book.get("components", {}))
            self.assertTrue(all(isinstance(v, str) for v in book.get("components", {}).values()))
        by_mod = {b["mod"]: b for b in books}
        self.assertEqual(by_mod["occultism"]["item"], "occultism:dictionary_of_spirits")
        self.assertEqual(by_mod["rootsclassic"]["item"], "rootsclassic:runic_tablet")
        self.assertEqual(by_mod["theurgy"]["item"], "modonomicon:modonomicon")
        self.assertEqual(by_mod["theurgy"]["components"], {"modonomicon:book_id": "theurgy:the_hermetica"})
        self.assertEqual(by_mod["goety"]["item"], "patchouli:guide_book")
        self.assertEqual(by_mod["goety"]["components"], {"patchouli:book": "goety:black_book"})
        self.assertEqual(by_mod["feywild"]["item"], "feywild:feywild_lexicon")
        self.assertEqual(by_mod["feywild"]["components"], {})
        self.assertEqual(by_mod["astralsorcery"]["item"], "astralsorcery:tome")
        approved_additions = {
            "witchery": "witchery:guidebook",
            "mahoutsukai": "mahoutsukai:guidebook",
            "malum": "malum:encyclopedia_arcana",
            "pastel": "pastel:guidebook",
            "aura": "aura:encyclopedia_aura",
            "arcanearchives": "arcanearchives:tome_arcana",
            "embers": "embers:ancient_codex",
            "gaze": "gaze:encyclopedia_unveiled",
            "aether": "aether:book_of_lore",
            "eternal_starlight": "eternal_starlight:book",
        }
        for mod, item in approved_additions.items():
            self.assertEqual(by_mod[mod]["item"], item)
            self.assertEqual(by_mod[mod]["components"], {})
        self.assertNotIn("draconicevolution:info_tablet", {b["item"] for b in books})
        self.assertNotIn("scriptor:book_of_books", {b["item"] for b in books})
        self.assertTrue(any(b["item"] == "draconicevolution:info_tablet" for b in manifest["excluded"]))
        self.assertTrue(any(b.get("candidate") == "scriptor:book_of_books" for b in manifest["pending_review"]))
        self.assertTrue(manifest["pending_review"])

        def render_stack(book):
            components = {"akashictome:defined_mod": book["mod"], **book.get("components", {})}
            fields = ",".join(f"{json.dumps(k)}:{json.dumps(v)}" for k, v in components.items())
            return f'{{id:{json.dumps(book["item"])},count:1,components:{{{fields}}}}}'

        payload = "akashictome:tome[akashictome:tool_content=[" + ",".join(map(render_stack, books)) + "]] 1"
        self.assertEqual(meaningful[0],
            "execute unless entity @s[advancements={tmm:starter_supplies=true}] "
            "unless entity @s[advancements={tmm:starter_kit_claimed=true}] "
            "unless entity @s[advancements={tmm:starter_kit=true}] run give @s " + payload)
        config = tomllib.loads((ROOT / "config/ars_nouveau-common.toml").read_text())
        self.assertIs(config["general"]["spawnBook"], False)
        feywild = tomllib.loads((ROOT / "config/feywild-common.toml").read_text())
        self.assertIs(feywild["feywild"]["spawn_with_lexicon"], False)
        astral = tomllib.loads((ROOT / "config/astralsorcery.toml").read_text())
        self.assertIs(astral["general"]["giveTomeOnJoin"], False)
        # #509: these misleading filenames were ignored by the pinned native mods.
        self.assertFalse((ROOT / "defaultconfigs/ars_nouveau-server.toml").exists())
        self.assertFalse((ROOT / "defaultconfigs/astralsorcery-server.toml").exists())
        self.assertEqual(config, {"general": {"spawnBook": False}})
        self.assertEqual(astral, {"general": {"giveTomeOnJoin": False}})
        self.assertIn("run give @s minecraft:cooked_beef 2", meaningful[1])
        self.assertNotIn("sleeping_bag", cmd)
        self.assertEqual(meaningful[2], "advancement grant @s only tmm:starter_supplies")
        receipt = load("kubejs/data/tmm/advancement/starter_supplies.json")
        self.assertEqual(receipt["criteria"]["claimed"]["trigger"], "minecraft:impossible")

    def test_personal_sleeping_bag_choice_respects_old_white_bag_receipt(self):
        table = (QUESTDIR / "reward_tables/sleeping_bags.snbt").read_text()
        self.assertIn("loot_size: 1", table)
        choices = re.findall(r"execute unless entity @s\[advancements=\{tmm:starter_kit_claimed=true\}\] "
                             r"run give @s comforts:sleeping_bag_([a-z_]+) 1", table)
        self.assertEqual(len(choices), 16)
        self.assertEqual(len(set(choices)), 16)
        self.assertEqual(table.count("team_reward: false"), 16)
        table_id = int(re.search(r'id: "([A-F0-9]{16})"', table)[1], 16)
        intro = (QUESTDIR / "chapters/intro.snbt").read_text()
        self.assertIn(f'type: "choice", table_id: {table_id}L, team_reward: false', intro)

    def test_ftb_live_ids_positions_and_reward_contract(self):
        chapter = (QUESTDIR / "chapters/tips_tricks.snbt").read_text()
        ids = re.findall(r'^\t\t\tid: "([0-9A-F]{16})"', chapter, re.M)
        self.assertEqual(len(ids), 35)
        self.assertEqual(len(set(ids)), 35)
        self.assertIn('command: "execute as {p} run function tmm:rewards/starter_kit", permission_level: 2, team_reward: false', (QUESTDIR / "chapters/intro.snbt").read_text())
        self.assertIn('image: "minecraft:textures/item/book.png"', chapter)
        self.assertEqual(chapter.count('image: "minecraft:textures/item/'), 5)
        loc = (QUESTDIR / "lang/en_us.snbt").read_text()
        for q in load("manifest/quest_content_resolved.json")["quests"]:
            if q["chapter"] == "Tips & Tricks":
                self.assertIn("quest." + q["quest_id"] + ".title:", loc)
        layout = load("manifest/quest_layouts.json")
        self.assertEqual(layout["quest_count"], len(layout["positions"]))
        self.assertEqual(len([q for q in layout["positions"] if q["chapter"] == "Tips & Tricks"]), 35)
        self.assertEqual(len({tuple(x["position"]) for x in layout["positions"]
                              if x["chapter"] == "Tips & Tricks"}), 35)

    def test_packwiz_references_starter_files_and_hash_chain(self):
        pack = tomllib.loads((ROOT / "pack.toml").read_text())
        index_bytes = (ROOT / "index.toml").read_bytes()
        self.assertEqual(pack["index"]["hash"], hashlib.sha256(index_bytes).hexdigest())
        files = tomllib.loads(index_bytes.decode("utf-8"))["files"]
        selected = {r["file"]: r["hash"] for r in files}
        self.assertNotIn("defaultconfigs/ars_nouveau-server.toml", selected)
        self.assertNotIn("defaultconfigs/astralsorcery-server.toml", selected)
        for rel in ("kubejs/data/tmm/advancement/starter_kit.json",
                    "kubejs/data/tmm/advancement/starter_supplies.json",
                    "config/ftbquests/quests/reward_tables/sleeping_bags.snbt",
                    "kubejs/data/tmm/advancement/starter_first_login.json",
                    "kubejs/data/tmm/advancement/starter_kit_claimed.json",
                    "kubejs/data/tmm/function/rewards/starter_kit.mcfunction",
                    "kubejs/data/tmm/function/rewards/starter_first_login.mcfunction",
                    "config/ars_nouveau-common.toml",
                    "config/astralsorcery.toml",
                    "config/feywild-common.toml",
                    "config/ftbquests/quests/chapters/tips_tricks.snbt",
                    "config/ftbquests/quests/lang/en_us.snbt"):
            self.assertIn(rel, selected)
            self.assertEqual(selected[rel], hashlib.sha256((ROOT / rel).read_bytes()).hexdigest())


if __name__ == "__main__":
    unittest.main()
