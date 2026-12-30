"""Offline checks for the #820 Road migration and authored walkthroughs."""
from __future__ import annotations

import hashlib
import json
from pathlib import Path
import re
import tomllib
import unittest

from scripts.validate_quests import exclusive_gift_quests, is_starter_material, quest_blocks

ROOT = Path(__file__).resolve().parents[1]
FTB = ROOT / "config/ftbquests/quests"
ROAD = "Basic"


def manifest(stem):
    return json.loads((ROOT / "manifest" / (stem + ".json")).read_text(encoding="utf-8"))


class WalkthroughTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.spec = manifest("quest_chapters")
        cls.rows = manifest("quest_content_resolved")["quests"]
        cls.chapters = {c["name"]: c for c in cls.spec["chapters"]}
        cls.names = set(cls.spec["walkthroughs"]) | {"Aura Cascade", "Corail Tombstone"}
        cls.blocks = {}
        for name in cls.names:
            path = FTB / "chapters" / cls.chapters[name]["filename"]
            for block in quest_blocks(path.read_text(encoding="utf-8"), path.name):
                cls.blocks[re.search(r'id: "([A-F0-9]{16})"', block)[1]] = block

    def test_exclusive_gifts_use_quest_and_item_identity(self):
        gifts = [
            ("a", "minecraft:paper", 1), ("b", "minecraft:paper", 64),
            ("c", "minecraft:apple", 1), ("c", "minecraft:apple", 2),
            ("c", "minecraft:bread", 1), ("d", "other:apple", 1),
        ]
        self.assertEqual(exclusive_gift_quests(gifts), {"c", "d"})

    def test_operating_supplies(self):
        rewards = {row["title"]: (row["reward"].get("item"), row["reward"].get("count"))
                   for row in self.rows}
        for title, item, count in [
            ("Take Your Magic Into the World", "farmersdelight:grilled_salmon", 3),
            ("A Quiet House", "hexerei:dried_sage_bundle", 1),
            ("Ready Your Fishing Rod", "aquaculture:tackle_box", 1),
            ("Aquaculture: Iron Rod", "aquaculture:iron_hook", 1),
            ("Aquaculture: Gold Rod", "aquaculture:gold_hook", 1),
            ("Aquaculture: Neptunium Rod", "aquaculture:double_hook", 1),
            ("In Your Own Hand", "scriptor:ethereal_fig", 3),
            ("The First Glyph", "occultism:sacrificial_bowl", 2),
            ("Two Things in Common", "reliquary:empty_potion_vial", 3),
            ("One Jar per Aspect", "thaumaturge:label", 4),
        ]:
            with self.subTest(title=title):
                self.assertEqual(rewards[title], (item, count))

    def test_icon_scope_and_starter_filter_rewards(self):
        from scripts.rebuild_quest_ui import apply_icon

        old = 'icon: { id: "minecraft:paper" }'
        block = f'\t{old}\n\t\t\t{old}\n\t\t\titem: {{ id: "minecraft:paper" }}'
        changed = apply_icon(block, "minecraft:apple", "\t\t\t")
        self.assertEqual(changed, block.replace("\t\t\t" + old, '\t\t\ticon: { id: "minecraft:apple" }'))
        with self.assertRaises(ValueError):
            apply_icon(block, "missing_namespace", "\t")
        with self.assertRaises(ValueError):
            apply_icon(block, "minecraft:book", "\t\t")
        for name in ("oak_planks", "cobbled_deepslate", "stripped_birch_log", "bamboo_block",
                     "blackstone", "warped_stem"):
            self.assertTrue(is_starter_material("minecraft:" + name), name)
        for name in ("mossy_cobblestone", "oak_slab", "polished_blackstone", "mushroom_stem"):
            self.assertFalse(is_starter_material("minecraft:" + name), name)

    def test_distinct_manual_lessons_and_registered_stack_names(self):
        lessons = manifest("quest_content")["quests"]
        for chapter in ("Tips & Tricks", "Paths and Transformations", "A Sufficiently Advanced Magic",
                        "Food & Cooking", "Alcohol is Magic", "Replication", "Hex Casting",
                        "Iron's Spells 'n Spellbooks", "Occultism", "Primal Magick", "Roots Classic",
                        "Alex's Caves", "The End"):
            icons = [q["icon"] for q in lessons if q["chapter"] == chapter]
            self.assertTrue(icons, chapter)
            self.assertEqual(len(icons), len(set(icons)), chapter)
        icons = {q["title"]: q["icon"] for q in lessons}
        self.assertEqual(icons["First Brew: Beer"], "brewinandchewin:beer")
        self.assertEqual(icons["Keep One Kind"], "reliquary:void_tear")

    def test_road_keeps_all_predecessor_quests(self):
        # IDs in the 64f1f2b integration book, including all three orientations.
        expected = {f"544D302000{i}00001" for i in (1, 2, 3)}
        for prefix, numbers in (("544D504", set(range(1, 27)) - {20}),
                                ("544D505", [*range(1, 9), 10]),
                                ("544D506", range(1, 7))):
            expected.update(f"{prefix}{n:04X}00000" for n in numbers)
        actual = {q["quest_id"] for q in self.rows if q["chapter"] in {ROAD, "Advanced"}}
        self.assertEqual(expected, actual)
        self.assertEqual(self.chapters[ROAD]["chapter_id"], "544D202000300000")
        self.assertFalse(any("dependencies:" in self.blocks[q] for q in actual
                             if 'command: "qshop' not in self.blocks[q]))

    def test_sales_keep_consumption_payout_and_repeat_tiers(self):
        sales = [q for q in self.rows if q["chapter"] == ROAD and "coin" in q["reward"]]
        self.assertEqual(len(sales), 16)
        for start, counts, amounts in (
            (1, (8, 32, 16, 256), (630, 1890, 5670, 22680)),
            (5, (2, 8, 16, 128), (20000, 60000, 740000, 1480000)),
            (9, (1, 4, 8, 64), (5000, 15400, 186000, 368000)),
            (23, (8, 32, 16, 256), (1260, 3780, 11340, 45360)),
        ):
            for tier, (amount, coins) in enumerate(zip(counts, amounts)):
                suffix = f"{start + tier:04X}0000"
                block = self.blocks["544D504" + suffix + "0"]
                self.assertIn('id: "544D804' + suffix + '0"', block)
                self.assertIn('id: "544D604' + suffix + '1"', block)
                self.assertIn('id: "544D704' + suffix + '2"', block)
                quantity = re.search(r"count: ([0-9]+)L", block.split("tasks: [")[1])
                self.assertEqual(int(quantity[1]) if quantity else 1, amount)
                self.assertIn("consume_items: true", block)
                self.assertIn(f'qshop currency give {{p}} coins {coins}"', block)
                self.assertEqual("can_repeat: true" in block, tier == 3)

    def test_optional_guides_and_personal_supplies(self):
        tasks = {item for row in self.rows for item in
                 row["criterion"].get("ids", [row["criterion"].get("id")])}
        for row in self.rows:
            if row["chapter"] not in self.names or "coin" in row["reward"]:
                continue
            block = self.blocks[row["quest_id"]]
            self.assertIn("optional: true", block)
            self.assertNotIn("consume_items: true", block)
            self.assertNotIn('type: "command"', block)
            self.assertEqual(block.count("team_reward: false"), 2)
            item = row["reward"]["item"]
            self.assertNotIn(item, tasks)
            self.assertFalse(is_starter_material(item), item)
            self.assertNotEqual(item, "minecraft:experience_bottle")

    def test_every_link_has_a_start(self):
        rows = {q["quest_id"]: q for q in self.rows if q["chapter"] in self.names}
        self.assertEqual(rows.keys(), self.blocks.keys())
        for qid, row in rows.items():
            seen = set()
            while qid:
                self.assertNotIn(qid, seen)
                seen.add(qid)
                self.assertEqual(rows[qid]["chapter"], row["chapter"])
                match = re.search(r'dependencies: \["([A-F0-9]{16})"\]', self.blocks[qid])
                qid = match[1] if match else None

    def test_packwiz_delivery(self):
        index = (ROOT / "index.toml").read_bytes()
        pack = tomllib.loads((ROOT / "pack.toml").read_text(encoding="utf-8"))
        self.assertEqual(pack["index"]["hash"], hashlib.sha256(index).hexdigest())
        files = {row["file"]: row["hash"] for row in tomllib.loads(index.decode())["files"]}
        paths = [FTB / "chapters" / c["filename"] for c in self.chapters.values()]
        for path in paths + [FTB / "lang/en_us.snbt"]:
            self.assertEqual(files[path.relative_to(ROOT).as_posix()],
                             hashlib.sha256(path.read_bytes()).hexdigest(), path.name)
        for old in ("basic_progression", "advanced_progression"):
            self.assertNotIn(f"config/ftbquests/quests/chapters/{old}.snbt", files)
        for name in self.names:
            for mod in self.chapters[name]["mod_ids"]:
                self.assertIn(f"mods/{mod}.pw.toml", files, mod)

    def test_hunts_and_otherside_keep_native_credit_independent(self):
        # All displayed advancements except Cataclysm's generic crafting-table root.
        expected = {
            "L_Ender's Cataclysm": ("cataclysm:", """
                find_acropolis find_ancient_factory find_burning_arena find_cursed_pyramid
                find_frosted_prison find_ruined_citadel find_soul_black_smith find_sunken_city
                kill_all_bosses kill_clawdian kill_ender_golem kill_ender_guardian kill_harbinger
                kill_ignis kill_leviathan kill_maledictus kill_monstrosity kill_remnant
                kill_revenant kill_scylla
            """),
            "Deeper and Darker": ("deeperdarker:main/", """
                root find_ancient_city kill_warden enter_otherside explore_otherside
                find_ancient_temple obtain_reinforced_echo_shard obtain_sculk_transmitter
                obtain_sonorous_staff warden_armor kill_all_sculk_mobs
            """),
        }
        for name, (prefix, paths) in expected.items():
            rows = [q for q in self.rows if q["chapter"] == name]
            self.assertEqual({prefix + p for p in paths.split()},
                             {q["criterion"]["id"] for q in rows
                              if q["criterion"]["type"] == "advancement"})
            for q in rows:
                if q["criterion"]["type"] != "checkmark":
                    self.assertNotIn("dependencies:", self.blocks[q["quest_id"]])
                self.assertTrue(q["reward"]["item"].startswith(prefix.split(":")[0] + ":"))

    def test_hunt_overviews_keep_spent_claims_and_their_tasks(self):
        for i, name in enumerate(("L_Ender's Cataclysm", "Deeper and Darker"), 1):
            qid = f"544D304000{i}00001"
            self.assertEqual(self.chapters[name]["overview_quest_id"], qid)
            row = next(q for q in self.rows if q["quest_id"] == qid)
            self.assertEqual(row["criterion"], {"type": "checkmark"})
            self.assertEqual(row["task_id"], f"544D404000{i}00001")
            self.assertEqual(row["xp_reward_id"], f"544D904000{i}00001")
            self.assertEqual(row["item_reward_id"], f"544DA04000{i}00002")
            gift = ("cataclysm:stone_tiles", 4) if i == 1 else ("deeperdarker:bloom_sign", 2)
            self.assertEqual(row["reward"], {"xp": 2, "item": gift[0], "count": gift[1]})

    def test_expedition_rewards_and_icons(self):
        authored = manifest("quest_content")["quests"]
        for chapter in ("L_Ender's Cataclysm", "Deeper and Darker"):
            rows = [r for r in authored if r["chapter"] == chapter]
            self.assertTrue(all(r["reward"]["count"] > 0 for r in rows))
            self.assertEqual(len({r["icon"] for r in rows}), len(rows), chapter)
        gifts = {r["criterion"]["id"]: (r["reward"]["item"], r["reward"]["count"])
                 for r in self.rows if r["criterion"]["type"] == "advancement"}
        windows = {
            "harbinger": "stone_tiles", "monstrosity": "obsidian_bricks",
            "ignis": "chiseled_obsidian_bricks", "ender_guardian": "purpur_tiles",
            "leviathan": "azure_seastone_bricks", "remnant": "polished_sandstone",
            "maledictus": "frosted_stone_bricks", "scylla": "azure_seastone_tiles",
        }
        for boss, surround in windows.items():
            self.assertEqual(gifts["cataclysm:kill_" + boss], ("cataclysm:" + surround, 8))
        self.assertEqual(gifts["cataclysm:kill_all_bosses"], ("cataclysm:stone_pillar", len(windows)))
        self.assertEqual(gifts["deeperdarker:main/obtain_sculk_transmitter"], ("deeperdarker:bloom_door", 1))
        self.assertEqual(gifts["deeperdarker:main/kill_all_sculk_mobs"], ("deeperdarker:bloom_door", 1))
