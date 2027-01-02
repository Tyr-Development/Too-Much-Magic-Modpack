"""Migration receipts and the #820 team tally / personal claim contract."""
from collections import Counter
import hashlib
import json
from pathlib import Path
import re
import tomllib
import unittest

from scripts.quest_survey import hunt_review
from scripts.validate_quests import check_kill, quest_blocks

ROOT = Path(__file__).resolve().parents[1]
FTB = ROOT / "config/ftbquests/quests"
TAGS = ROOT / "kubejs/data/tmm/tags/entity_type/hunts"


class Recovery(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.chapters = json.loads((ROOT / "manifest/quest_chapters.json").read_text())["chapters"]
        cls.rows = json.loads((ROOT / "manifest/quest_content_resolved.json").read_text())["quests"]
        cls.blocks = {}
        for path in (FTB / "chapters").glob("*.snbt"):
            for block in quest_blocks(path.read_text(), path.name):
                cls.blocks[re.search(r'id: "([A-F0-9]{16})"', block)[1]] = block

    def test_legacy_tasks_links_and_receipts(self):
        # Compare with the original 5fc73bc8 native book. Ignore chapter moves,
        # layouts, descriptions and gift contents. Include every secondary ID.
        # The ring moved from Welcome to Hard Mode. FTB's personal QuestKey
        # uses the UUID and reward ID. Normalize just that verified move for
        # the historical digest, keeping all other ordering and tasks exact.
        ring = "544D701000100003"
        self.assertEqual([k for k, b in self.blocks.items() if ring in b], ["544DE11900000001"])
        [receipt] = re.findall(r'id: "([0-9A-F]{16})", type: "item", item: \{ id: "enigmaticlegacyplus:cursed_ring", '
                               r'count: 1 \}, count: 1, team_reward: false, exclude_from_claim_all: true',
                               self.blocks["544DE11900000001"])
        self.assertEqual(receipt, ring)
        # Shortcuts retain their tasks and receipts. Check the live
        # parent before reconstructing the original edge for the frozen digest.
        foliot = "544D7C0E03000004"
        djinni = "544D7C0E03000006"
        shortcuts = {
            # Fading follows the first craft. The Focus serves a separate branch.
            "544D7C0F03000002": (None, "544D303001000001"),
            "544D7C0F03000003": (None, "544D7C0F03000002"),
            "544D7C0F03000004": ("544D7C0F03000002", "544D7C0F03000003"),
            "544D8C1003000003": (None, "544D8C1003000002"),  # a Magic Map Focus is optional
            # Scriptor books and expeditions can be found in any order.
            "544D7B0300000004": (None, "544D303001400001"),  # trade via desk
            "544D7B0300000007": (None, "544D7B0300000006"),  # End independently
            "544D7B0300000008": (None, "544D7B0300000006"),  # desert pyramid
            "544D7B0300000012": (None, "544D7B030000000C"),  # found tool spell
            "544D7B0300000015": (None, "544D7B030000000C"),  # found lectern text
            # Iron's Spells has several independent entry points.
            "544D7C0A03000004": (None, "544D7C0A03000003"),  # found book
            "544D7C0A03000006": (None, "544D7C0A03000005"),  # looted scrolls
            "544D7C0A0300000C": (None, "544D7C0A03000004"),  # independent mine
            "544D7C0A0300000D": (None, "544D7C0A0300000C"),  # Bone Vault
            "544D7C0A0300000E": (None, "544D7C0A0300000C"),  # Citadel
            "544D7C0A0300000F": (None, "544D7C0A03000005"),  # source ink first
            "544D7C0A03000010": (None, "544D7C0A03000006"),  # binding without anvil
            "544D7C0E0300000D": (foliot, djinni),  # Transporter
            "544D7C0E03000010": (foliot, djinni),  # Familiar
            "544D7C0E03000012": ("544D7C0E0300000B", "544D7C0E0300000C"),  # Actuator
            # Enigmatic Legacy+ retains these seven edges as guides only.
            "544D8C0803000005": (None, "544D8C0803000004"),  # found spellstones
            "544D8C0803000006": (None, "544D8C0803000005"),  # resonance
            "544D8C080300000A": (None, "544D8C0803000009"),  # Etherium
            "544D8C080300000B": (None, "544D8C080300000A"),  # Heart of the Cosmos
            "544D8C080300000E": (None, "544D8C080300000D"),  # heart comparison
            "544D8C080300000F": (None, "544D8C080300000E"),  # Worthy
            "544D8C0803000010": (None, "544D8C080300000F"),  # redemption
        }
        legacy = {}
        for key, block in self.blocks.items():
            if key.startswith("544DE"):
                continue
            ids = re.findall(r'\bid: "([0-9A-F]{16})"', block)[1:]
            if key == "544D301000100001":
                ids.insert(ids.index("544D401000100001"), receipt)
            parents = re.findall(r'dependencies: (.*)', block)
            if key in shortcuts:
                current, historical = shortcuts[key]
                self.assertEqual(parents, [] if current is None else [json.dumps([current])], key)
                parents = [json.dumps([historical])]
            legacy[key] = (ids, parents,
                           block.split("tasks: [", 1)[1].rsplit("]", 1)[0])
        # CheckmarkTask and AdvancementTask share one boolean keyed by task ID.
        # Freeze every replacement separately before comparing the original bytes.
        twilight = {
            "01": "twilightforest:root",
            "03": "twilightforest:progress_naga",
            "04": "twilightforest:progress_lich",
            "06": "twilightforest:progress_labyrinth",
            "07": "twilightforest:progress_hydra",
            "08": "twilightforest:progress_knights",
            "09": "twilightforest:progress_ur_ghast",
            "0A": "twilightforest:progress_yeti",
            "0B": "twilightforest:progress_glacier",
            "0C": "twilightforest:progress_merge",
            "0D": "twilightforest:progress_troll",
            "0E": "twilight_forest_final_boss:a_tussel_with_calamity",
            "10": "twilight_lootr:boss_chest",
        }
        boolean_updates = {
            "544D8C10030000" + suffix: ("544D8C10040000" + suffix, goal)
            for suffix, goal in twilight.items()
        }
        boolean_updates.update({
            "544D7C0F03000002": ("544D7C0F04000002", "pastel:craft_using_pedestal"),
            "544D7C0F03000003": ("544D7C0F04000003", "pastel:build_basic_pedestal_structure"),
        })
        for quest, (task, advancement) in boolean_updates.items():
            updated = f'id: "{task}", type: "advancement", advancement: "{advancement}", criterion: ""'
            self.assertIn(updated, self.blocks[quest], quest)
            ids, parents, payload = legacy[quest]
            legacy[quest] = ids, parents, payload.replace(updated, f'id: "{task}", type: "checkmark"')
        self.assertEqual(len(legacy), 1161)
        digest = hashlib.sha256(json.dumps(legacy, sort_keys=True).encode()).hexdigest()
        self.assertEqual(digest, "27744fae30c3e3d76056b0d51e26027a2f657f57f97fc8f38e6487ee92ff1ecf")

    def test_hunts(self):
        quests = [r for r in self.rows if r["chapter"] == "Monster Hunting" and "coin" in r["reward"]]
        payouts = {r["quest_id"] for r in quests}
        self.assertEqual(len(payouts), 24)
        board = hunt_review(TAGS, {})
        seen = set()
        self.assertEqual(sum(r["reward"]["coin"] for r in quests), 2480)
        for family in ("zombies", "skeletons", "spiders", "creepers"):
            members = set(board["tmm:hunts/" + family]["authored"])
            self.assertFalse(members & seen)
            seen.update(members)
            goals = [r for r in quests if family in (r["criterion"].get("family"), r["criterion"].get("id"))]
            self.assertCountEqual([(r["criterion"].get("count"), r["reward"]["coin"]) for r in goals],
                                  [(5, 10), (10, 20), (20, 40), (50, 100), (100, 200), (None, 250)])
            for r in goals:
                key = r["quest_id"]
                block = self.blocks[key]
                self.assertNotIn("dependencies:", block)
                self.assertNotIn("can_repeat:", block)
                self.assertIn('permission_level: 2, team_reward: false', block)
                check_kill(r, block, payouts)
                with self.assertRaises(ValueError):
                    check_kill(r, block.replace('type: "kill"', 'type: "checkmark"', 1), payouts)
                if r["criterion"]["type"] == "coverage":
                    targets = r["criterion"]["entities"]
                    self.assertEqual(len(targets), len(set(targets)))
                    aliases = {m for m in members if m.endswith("_not_despawn")}
                    conversions = {"goety:hostile_zombie_vindicator", "goety:hostile_skeleton_pillager"}
                    self.assertEqual(set(targets), members - aliases - conversions)
                    self.assertEqual(len(targets), len(r["task_ids"]))
                    with self.assertRaises(ValueError):
                        check_kill(r, block + "min_required_tasks: 1", payouts)
        self.assertTrue({"minecraft:zombie", "minecraft:husk", "minecraft:drowned",
                         "creaturefeature:minds", "born_in_chaos_v1:zombie_clown_not_despawn"}
                        <= set(board["tmm:hunts/zombies"]["authored"]))
        self.assertIn("eternal_starlight:zombified_ratlin", board["tmm:hunts/zombies"]["authored"])
        self.assertTrue({"alexscaves:gumbeeper", "alexscaves:nucleeper", "botania:manaseal_creeper"}
                        <= set(board["tmm:hunts/creepers"]["authored"]))
        self.assertFalse({"goety_cataclysm:zombie_amethyst_crab", "rootsclassic:phantom_skeleton",
                          "minecraft:zombie_horse", "twilightforest:loyal_zombie", "goety:zombie_vindicator"} & seen)
        index = tomllib.loads((ROOT / "index.toml").read_text())
        hashes = {entry["file"]: entry["hash"] for entry in index["files"]}
        for tag in TAGS.glob("*.json"):
            self.assertEqual(hashes[tag.relative_to(ROOT).as_posix()], hashlib.sha256(tag.read_bytes()).hexdigest())

    def test_collections_are_scoped_and_optional(self):
        chapters = {c["name"] for c in self.chapters if c["category"] == "Challenges"}
        self.assertEqual(chapters, {"Master Angler", "The Grand Feast", "The Menagerie", "Boss Hunter",
                                    "World Traveller", "Treasure Hunter", "Too Much Magic"})
        starters = [q for q in self.rows if q["chapter"] in chapters]
        self.assertTrue(all(q["optional"] and not q["depends"] for q in starters))
        self.assertEqual(Counter(q["criterion"]["type"] for q in starters),
                         {"advancement": 6, "checkmark": 7, "kill": 1})
        self.assertNotRegex(json.dumps(starters), "cursed_ring|seven_curses|draconium")
        self.assertEqual({q["chapter"] for q in starters if q["criterion"]["type"] != "checkmark"},
                         chapters - {"Too Much Magic"})
