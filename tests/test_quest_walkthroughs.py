"""Offline checks for the #820 Road migration and authored walkthroughs."""
from __future__ import annotations

import hashlib
import json
from pathlib import Path
import re
import tomllib
import unittest

from scripts.validate_quests import quest_blocks

ROOT = Path(__file__).resolve().parents[1]
FTB = ROOT / "config/ftbquests/quests"
ROAD = "Road to the Endgame"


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

    def test_road_keeps_all_predecessor_quests(self):
        # IDs in the 64f1f2b integration book, including all three orientations.
        expected = {f"544D302000{i}00001" for i in (1, 2, 3)}
        for prefix, numbers in (("544D504", set(range(1, 27)) - {20}),
                                ("544D505", [*range(1, 9), 10]),
                                ("544D506", range(1, 7))):
            expected.update(f"{prefix}{n:04X}00000" for n in numbers)
        actual = {q["quest_id"] for q in self.rows if q["chapter"] == ROAD}
        self.assertEqual(expected, actual)
        self.assertEqual(self.chapters[ROAD]["chapter_id"], "544D202000300000")
        self.assertFalse(any("dependencies:" in self.blocks[q] for q in actual
                             if 'command: "qshop' not in self.blocks[q]))

    def test_sales_keep_consumption_payout_and_repeat_tiers(self):
        sales = [q for q in self.rows if q["chapter"] == ROAD and "coin" in q["reward"]]
        self.assertEqual(len(sales), 16)
        for start, counts, amounts in (
            (1, (8, 32, 16, 256), (40, 140, 420, 1620)),
            (5, (2, 8, 16, 128), (20000, 60000, 740000, 1480000)),
            (9, (1, 4, 8, 64), (5000, 15400, 186000, 368000)),
            (23, (8, 32, 16, 256), (80, 280, 840, 3240)),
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
            # Include vanilla members of the three native starter material filters.
            self.assertNotRegex(item, r"^minecraft:.*_(planks|log|wood|stem|hyphae)$")
            self.assertNotIn(item, {"minecraft:cobblestone", "minecraft:cobbled_deepslate",
                                    "minecraft:blackstone", "minecraft:experience_bottle"})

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
                self.assertTrue(q["reward"]["item"].startswith("minecraft:"))

    def test_hunt_overviews_keep_spent_claims_and_their_tasks(self):
        for i, name in enumerate(("L_Ender's Cataclysm", "Deeper and Darker"), 1):
            qid = f"544D304000{i}00001"
            self.assertEqual(self.chapters[name]["overview_quest_id"], qid)
            row = next(q for q in self.rows if q["quest_id"] == qid)
            self.assertEqual(row["criterion"], {"type": "checkmark"})
            self.assertEqual(row["task_id"], f"544D404000{i}00001")
            self.assertEqual(row["xp_reward_id"], f"544D904000{i}00001")
            self.assertEqual(row["item_reward_id"], f"544DA04000{i}00002")
            self.assertEqual(row["reward"], {"xp": 2, "item": "minecraft:paper", "count": 1})
