import gzip
import json
from pathlib import Path
import sys
import unittest

ROOT=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(ROOT/'scripts'))
sys.path.insert(0,str(ROOT/'compat/tyr-prefab/tools'))
from verify_prefab_catalog_bounds import verify
from native_geometry import validate_construction_bounds


class NativeCatalogBoundsTests(unittest.TestCase):
    def test_all_approved_houses_all_rotations_and_preserved_payloads(self):
        result=verify()
        self.assertTrue(result['all_authored_content_and_metadata_preserved'])
    def test_clear_windows_retain_the_old_material_only_for_panes_and_special_glass(self):
        catalog = ROOT / "config/tyr_prefab"
        for entry in json.loads((catalog / "houses.json").read_text())["houses"]:
            with self.subTest(house=entry["id"]):
                asset = json.loads(gzip.decompress((catalog / entry["file"]).read_bytes()))
                for block in asset["blocks"]:
                    if block["blockDomain"] == "minecraft":
                        name = block["blockName"]
                        self.assertFalse(name == "glass" or name.endswith("_stained_glass"), name)

    def test_original_corner_defect_rejected_on_every_catalog_asset(self):
        catalog=ROOT/'config/tyr_prefab'
        baseline=json.loads((ROOT/'docs/qa/bug059-native-house-bounds/preservation.json').read_text())
        for row in json.loads((catalog/'houses.json').read_text())['houses']:
            with self.subTest(house=row['id']):
                asset=json.loads(gzip.decompress((catalog/row['file']).read_bytes()))
                asset['clearSpace']['startingPosition']=baseline['houses'][row['id']]['original_clear_start']
                with self.assertRaisesRegex(ValueError,'outside native'):
                    validate_construction_bounds(asset)
