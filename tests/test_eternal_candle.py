"""Inactive #1115 consumer fixture. Runtime registration requires the matching Utilities artifact."""
import copy
import json
from pathlib import Path
import tomllib
import unittest

ROOT = Path(__file__).resolve().parents[1]
PENDING = ROOT / "integration/pending/eternal-candle"
RECIPE = Path("kubejs/data/tmm/recipe/ritual/eternal_candle.json")
BOOK = Path("kubejs/data/occultism/modonomicon/books/dictionary_of_spirits/entries/"
            "crafting_rituals/tmm_eternal_candle.json")


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


class EternalCandle(unittest.TestCase):
    def test_exact_cost_and_single_preserving_output_preview(self):
        recipe = read(PENDING / RECIPE)
        self.assertEqual(recipe["type"], "occultism:ritual")
        self.assertEqual(recipe["ritual_type"], "tmm_safe_spawn:eternal_candle")
        self.assertEqual(recipe["pentacle_id"], "occultism:craft_foliot")
        self.assertEqual(recipe["activation_item"], {"item": "occultism:book_of_binding_bound_foliot"})
        self.assertEqual(recipe["duration"], 60)
        candle, stella, rod = recipe["ingredients"]
        self.assertEqual(candle["type"], "tmm_safe_spawn:enchanted_candle")
        self.assertEqual(stella, {"item": "forbidden_arcanus:eternal_stella"})
        self.assertEqual(rod, {"item": "minecraft:blaze_rod"})
        example = copy.deepcopy(candle["example"])
        self.assertEqual(example["effect"], "minecraft:water_breathing")
        self.assertEqual(example["glow"]["layer"], "hexerei:textures/block/potion_layer.png")
        self.assertEqual(example["glow"]["meltingSpeedMultiplier"], 1.0)
        example["glow"]["meltingSpeedMultiplier"] = 0.0
        self.assertEqual(recipe["result"], {"id": "hexerei:candle", "count": 1,
                                               "components": {"minecraft:custom_data": example}})
        self.assertEqual(recipe["ritual_dummy"], recipe["result"])

    def test_dictionary_and_localization(self):
        entry = read(PENDING / BOOK)
        self.assertEqual(entry["condition"]["entry_id"], "pentacles/craft_foliot")
        self.assertEqual(entry["parents"][0]["entry"], "crafting_rituals/overview")
        self.assertEqual(entry["icon"], {"item": "hexerei:candle"})
        spotlight, page = entry["pages"]
        self.assertEqual(page["type"], "occultism:ritual_recipe")
        self.assertEqual(page["recipe_id_1"], "tmm:ritual/eternal_candle")
        strings = read(PENDING / "en_us.additions.json")
        self.assertEqual(set(strings), {entry["name"], entry["description"], spotlight["text"], page["text"]})
        self.assertTrue(all(strings.values()))
        self.assertTrue(set(strings).isdisjoint(read(ROOT / "kubejs/assets/tmm/lang/en_us.json")))
        for other in (ROOT / BOOK.parent).glob("*.json"):
            data = read(other)
            self.assertNotEqual((entry["x"], entry["y"]), (data["x"], data["y"]), other)

    def test_excluded_from_active_pack_until_verified_pin(self):
        self.assertIn("/integration/", (ROOT / ".packwizignore").read_text().splitlines())
        files = {f["file"] for f in tomllib.loads((ROOT / "index.toml").read_text())["files"]}
        self.assertFalse(any(f.startswith("integration/pending/eternal-candle/") for f in files))
        for path in (RECIPE, BOOK):
            self.assertNotIn(path.as_posix(), files)
            self.assertFalse((ROOT / path).exists())


if __name__ == "__main__":
    unittest.main()
