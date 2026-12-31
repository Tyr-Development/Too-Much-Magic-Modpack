import unittest
from scripts.quest_gifts import reason, successors


class GiftEvidence(unittest.TestCase):
    def setUp(self):
        self.policy = dict(providers={"Brew": ["brew"]}, mixed={"Camp": "Provisions"},
                           lessons={"a": ["minecraft:bread"]}, tags={"#c:dusts": ["other:dust"]},
                           recipes={"brew:kettle": [{"inputs": ["#c:dusts", "other:iron"]}]})
        self.a = dict(chapter="Brew", quest_id="a", title="Start", criterion={"type": "checkmark"})
        self.b = dict(self.a, quest_id="b", criterion={"type": "item", "id": "brew:kettle"})

    def test_provider_and_recipe(self):
        self.assertEqual(reason(self.a, "brew:leaf", self.policy, []), "provider")
        for item in ("other:iron", "other:dust"):
            self.assertEqual(reason(self.b, item, self.policy, []), "current recipe")
            linked = successors({"b": 'dependencies: ["a"]'}, {"a": self.a, "b": self.b})
            self.assertEqual(reason(self.a, item, self.policy, linked["a"]), "next recipe")
            with self.assertRaises(ValueError):
                reason(self.a, item, self.policy, [])

    def test_wrong_chapter_missing_recipe_and_shortcuts(self):
        for row, item in [(self.a, "minecraft:bread"), (self.a, "brew_addon:flower"),
                          (self.b, "brew:kettle"), (self.b, "other:lamp"),
                          (dict(self.b, criterion={"type": "item", "id": "brew:cup"}), "other:dust")]:
            with self.subTest(item=item), self.assertRaises(ValueError):
                reason(row, item, self.policy, [])

    def test_secondary_grant_and_choices_are_independent(self):
        camp = dict(self.a, chapter="Camp")
        self.assertEqual(reason(camp, "minecraft:bread", self.policy, []), "lesson")
        with self.assertRaisesRegex(ValueError, "other:lamp"):
            for gift in ("minecraft:bread", "other:lamp"):
                reason(camp, gift, self.policy, [])

    def test_replication_supplies_are_lesson_specific(self):
        import json
        from scripts.quest_gifts import POLICY

        policy = json.loads(POLICY.read_text())
        row = dict(self.a, chapter="Replication", quest_id="544D305000300001")
        self.assertEqual(reason(row, "minecraft:deepslate", policy, []), "lesson")
        for other in ("minecraft:lever", "tmm:replica_nugget", "minecraft:diamond"):
            with self.assertRaises(ValueError):
                reason(row, other, policy, [])
