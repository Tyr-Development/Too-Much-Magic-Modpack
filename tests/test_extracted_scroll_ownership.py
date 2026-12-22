import io
import json
from pathlib import Path
import sys
import unittest
import zipfile
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
from verify_extracted_products import verify_scroll_ownership, SCROLL_SLOTS


class ScrollOwnershipTest(unittest.TestCase):
    def test_retired_donor(self):
        for name in ("unrelated.class", "tyr_progression/curious_scroll_catalogue.json",
                     "some/path/CuriousScrollRegistration.class",
                     "assets/tyr_progression/models/item/curious_scroll_bundle.json"):
            with self.subTest(name=name):
                buf = io.BytesIO()
                with zipfile.ZipFile(buf, "w") as z:
                    z.writestr(name, b"fixture")
                with zipfile.ZipFile(buf) as z:
                    if name == "unrelated.class":
                        verify_scroll_ownership(z, {}, "tyr_progression")
                    else:
                        with self.assertRaises(ValueError):
                            verify_scroll_ownership(z, {}, "tyr_progression")

    def test_receiver(self):
        pkg = "io.github.heatwaveqc.tmm.economy.runtime.curios.mixin"
        mixins = ["CuriosPlayerDefinitionsMixin", "CataclysmCuriousAliasMixin", "CuriosLegacyInventoryMixin"]
        meta = {"mixins": [{"config": "tmm_economy_curious_layout.mixins.json"}]}
        for case in ("valid", "wrong_coin", "missing_slot", "missing_model", "wrong_plugin"):
            with self.subTest(case=case):
                buf = io.BytesIO()
                with zipfile.ZipFile(buf, "w") as z:
                    slots = sorted(SCROLL_SLOTS)
                    z.writestr("tyr_progression/curious_scroll_catalogue.json", json.dumps({
                        "schema": 1, "coin_emc": 64 if case == "wrong_coin" else 16,
                        "entries": [{"slot": s} for s in (slots[:-1] if case == "missing_slot" else slots)]}))
                    for cls in ("CuriousScrollRegistration", "CuriousPlayerLayout", "CuriousScrollItem"):
                        z.writestr("io/github/heatwaveqc/tmm/economy/runtime/curios/" + cls + ".class", b"fixture")
                    for slot in slots[:-1] if case == "missing_model" else slots:
                        z.writestr("assets/tyr_progression/models/item/curious_scroll_" + slot + ".json", "{}")
                    z.writestr("tmm_economy_curious_layout.mixins.json", json.dumps({
                        "package": pkg, "plugin": "wrong" if case == "wrong_plugin" else pkg + ".CuriousLayoutMixinPlugin",
                        "mixins": mixins}))
                    for mixin in mixins:
                        z.writestr(pkg.replace(".", "/") + "/" + mixin + ".class", b"fixture")
                with zipfile.ZipFile(buf) as z:
                    if case == "valid":
                        verify_scroll_ownership(z, meta, "tmm_economy")
                    else:
                        with self.assertRaises(ValueError):
                            verify_scroll_ownership(z, meta, "tmm_economy")


if __name__ == "__main__":
    unittest.main()
