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
                frozen = baseline['houses'][row['id']]
                # Houses authored after BUG-059 have a synthetic wrong-corner fixture.
                asset['clearSpace']['startingPosition'] = (frozen.get('regression_clear_start')
                                                           or frozen['original_clear_start'])
                with self.assertRaisesRegex(ValueError,'outside native'):
                    validate_construction_bounds(asset)

    def test_cloister_paths_and_research_setup(self):
        from native_geometry import relative_position
        raw = (ROOT / 'config/tyr_prefab/thaumaturges_cloister.gz').read_bytes()
        asset = json.loads(gzip.decompress(raw))
        def point(block):
            return relative_position(block['startingPosition'], (18, 0, -1), 'north', 'north')
        blocks = {point(b): b['blockDomain'] + ':' + b['blockName'] for b in asset['blocks']}
        air = 'minecraft:air'
        self.assertEqual({p for p, b in blocks.items() if b.startswith('thaumaturge:')},
                         {(4, 1, 8), (5, 1, 8)})
        for x in (4, 5):
            self.assertEqual(blocks[x, 1, 8], 'thaumaturge:table_wood')
            self.assertEqual(blocks[x, 2, 8], air)
        self.assertEqual(list(blocks.values()).count('minecraft:crafting_table'), 2)
        self.assertEqual(list(blocks.values()).count('minecraft:purple_bed'), 2)
        for x in range(11, 26):
            for z in range(6, 21):
                self.assertNotEqual(blocks[x, 0, z], air)
                self.assertTrue(all(blocks[x, y, z] == air for y in range(1, 13)))
        # Flood the standing plane from the gate, with doors open.
        seen = set()
        pending = [(18, 0)]
        while pending:
            x, z = pending.pop()
            if (x, z) in seen or blocks.get((x, 0, z), air) == air:
                continue
            if any(blocks[x, y, z] not in (air, 'minecraft:spruce_door') for y in (1, 2)):
                continue
            seen.add((x, z))
            pending.extend([(x+1, z), (x-1, z), (x, z+1), (x, z-1)])
        for (x, y, z), name in blocks.items():
            if name.split(':')[1] in {'barrel', 'table_wood', 'bookshelf', 'crafting_table',
                                     'purple_bed', 'cauldron', 'water_cauldron', 'chest'}:
                self.assertTrue(seen.intersection({(x+1, z), (x-1, z), (x, z+1), (x, z-1)}), name)
