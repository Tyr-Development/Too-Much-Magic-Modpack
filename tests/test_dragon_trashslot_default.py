"""Native TrashSlot 21.1.11 default state, not a replacement for personal settings."""
import hashlib
import json
from pathlib import Path
import tomllib
import unittest

ROOT = Path(__file__).resolve().parents[1]
KEY = "by/dragonsurvivalteam/dragonsurvival/client/gui/screens/DragonInventoryScreen"

class DragonTrashSlotDefault(unittest.TestCase):
    def test_only_dragon_inventory_enabled(self):
        state = json.loads((ROOT / "TrashSlotSaveState.default.json").read_text())
        self.assertEqual(state["hintsSeen"], [])
        self.assertEqual(set(state["cachedSettings"]), {KEY})
        settings = state["cachedSettings"][KEY]
        self.assertIs(settings["isEnabled"], True)
        self.assertIs(settings["isLocked"], False)
        # Source-verified 203x166 screen, bottom center anchor.
        self.assertEqual(settings["slotY"] + int(166 * settings["anchorY"]), 166)
        x = settings["slotX"] + int(203 * settings["anchorX"])
        self.assertTrue(0 <= x <= 203 - 28)
    def test_only_default_state_indexed_and_hashed(self):
        raw = (ROOT / "index.toml").read_bytes()
        index = tomllib.loads(raw.decode())
        pack = tomllib.loads((ROOT / "pack.toml").read_text())
        self.assertEqual(pack["index"]["hash"], hashlib.sha256(raw).hexdigest())
        records = {v["file"]: v for v in index["files"]}
        self.assertNotIn("TrashSlotSaveState.json", records)
        self.assertEqual(records["TrashSlotSaveState.default.json"]["hash"],
                         hashlib.sha256((ROOT / "TrashSlotSaveState.default.json").read_bytes()).hexdigest())
