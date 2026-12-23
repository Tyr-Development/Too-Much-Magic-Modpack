"""Source contract for the base-only Thaumaturge chapter. No game boot."""
from graphlib import TopologicalSorter
import json
from pathlib import Path
import re
import unittest

from scripts.validate_quests import quest_blocks

ROOT = Path(__file__).resolve().parents[1]
CHAPTER = ROOT / "config/ftbquests/quests/chapters/thaumaturge.snbt"


class ThaumaturgeQuests(unittest.TestCase):
    def test_base_route_and_alternatives(self):
        text = CHAPTER.read_text(encoding="utf-8")
        self.assertEqual(set(re.findall(r'id: "([a-z_]+):', text)), {"minecraft", "thaumaturge"})
        blocks = {re.search(r'id: "([0-9A-F]{16})"', b)[1]: b
                  for b in quest_blocks(text, CHAPTER.name)}
        rows = json.loads((ROOT / "manifest/quest_content_resolved.json").read_text())["quests"]
        titles = {q["quest_id"]: q["title"] for q in rows if q["chapter"] == "Thaumaturge"}
        self.assertEqual(set(blocks), set(titles))
        parents = {}
        for qid, block in blocks.items():
            self.assertIn("optional: true", block)
            self.assertEqual(block.count("team_reward: false"), 2)
            match = re.search(r"dependencies: (\[.*?\])", block)
            deps = json.loads(match[1]) if match else []
            parents[titles[qid]] = {titles[dep] for dep in deps}

        self.assertEqual([k for k, v in parents.items() if not v], ["A Dream You Can Hold"])
        paths = {}
        for name in TopologicalSorter(parents).static_order():
            paths[name] = parents[name].union(*(paths[p] for p in parents[name]))
        self.assertEqual(parents["Six Colors, Then Ten"], {"A Better Kind of Coal", "Brass Before Thaumium"})
        self.assertNotIn("Light That Boils Water", paths["A Crucible with a Memory"])
        self.assertNotIn("One Focus, Four Offerings", paths["Boots Made for Exploring"])
        self.assertNotIn("Closing a Wound", paths["Bring the Sky Home"])
        for goal in ("My First Singed Sleeve", "From Floor to Chest", "An Altar in Balance"):
            self.assertIn("A Library in One Book", paths[goal])
            self.assertNotIn("A Price You Keep", paths[goal])
