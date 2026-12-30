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

    def test_native_door_pairs_have_consistent_states_and_support(self):
        from native_geometry import relative_position
        for path in sorted((ROOT / 'config/tyr_prefab').glob('*.gz')):
            with self.subTest(house=path.stem):
                asset = json.loads(gzip.decompress(path.read_bytes()))
                face = asset["clearSpace"]["shape"]["direction"]
                blocks = {relative_position(b["startingPosition"], (0, 0, 0), face, face): b
                          for b in asset["blocks"]}
                for (x, y, z), block in blocks.items():
                    if not block["blockName"].endswith("_door"):
                        continue
                    # Native sparse defaults include the original Forge lower half.
                    def state(b):
                        props = dict(facing="north", hinge="left", half="lower", open="false", powered="false")
                        props.update((v["name"], v["value"]) for v in b["properties"])
                        return props
                    props = state(block)
                    lower = props["half"] == "lower"
                    other = blocks[x, y + (1 if lower else -1), z]
                    self.assertEqual(other["blockName"], block["blockName"])
                    self.assertEqual(state(other), dict(props, half="upper" if lower else "lower"))
                    self.assertEqual(props["open"], "false")
                    if lower:
                        self.assertNotEqual(blocks[x, y-1, z]["blockName"], "air")

    def test_exterior_access_in_each_orientation(self):
        """Check straight approaches and flood the two-block interior walking plane."""
        from entrances import ENTRANCES
        from native_geometry import construction_bounds, relative_position, FACING, VECTORS

        for house, (wood, openings) in ENTRANCES.items():
            path = ROOT / "config/tyr_prefab" / (house + ".gz")
            asset = json.loads(gzip.decompress(path.read_bytes()))
            low, _ = construction_bounds(asset["clearSpace"], (0, 0, 0))
            for turn, facing in enumerate(FACING):
                with self.subTest(house=house, facing=facing):
                    # All repaired donors face north. Rotate the shell and approach independently.
                    self.assertEqual(asset["clearSpace"]["shape"]["direction"], "north")
                    blocks = {relative_position(b["startingPosition"], (0, 0, 0), "north", facing): b
                              for b in asset["blocks"]}

                    def name(pos):
                        return blocks[pos]["blockName"] if pos in blocks else None

                    for x, y, z, width, normal, *rest in openings:
                        dx, dz = VECTORS[FACING[(FACING.index(normal) + turn) % 4]]
                        i, j = VECTORS[normal]
                        entries = []
                        for k in range(width):
                            a, b, c = x + abs(j)*k + low[0], y + low[1], z + abs(i)*k + low[2]
                            for _ in range(turn):
                                a, c = -c, a
                            material = name((a, b, c))
                            if material in (wood+"_fence", wood+"_planks"):
                                continue
                            self.assertIn(material, (wood+"_door", wood+"_fence_gate"))
                            props = {p["name"]: p["value"] for p in blocks[a,b,c]["properties"]}
                            self.assertEqual(props["facing"], normal)
                            self.assertEqual((props["open"], props["powered"]), ("false", "false"))
                            for side in (-1, 1):
                                u, v = a + dx*side, c + dz*side
                                self.assertIn(name((u, b, v)), (None, "air", "stone_brick_stairs"))
                                self.assertIn(name((u, b+1, v)), (None, "air"))
                            entries.append((a-dx, c-dz))
                        self.assertTrue(entries)

                        # Omitted terrain is a possible outside route. Stairs and carpets
                        # are permissive here. Step height and collision remain live QA.
                        seen = set()
                        while entries:
                            a, c = entries.pop()
                            if (a, c) in seen:
                                continue
                            seen.add((a, c))
                            foot = name((a, b, c))
                            self.assertIsNotNone(foot, f"Unsealed route to {(a, b, c)}")
                            if foot != "air" and not foot.endswith(("_stairs", "_carpet")):
                                continue
                            if name((a, b+1, c)) != "air":
                                continue
                            entries.extend((a+i, c+j) for i, j in VECTORS.values())
                        self.assertGreater(len(seen), 3)

    def test_entrance_cannot_hide_moved_or_changed_blocks(self):
        from entrances import fit_entrances
        path = ROOT / "config/tyr_prefab/arcane_sanctum.gz"
        asset = json.loads(gzip.decompress(path.read_bytes()))
        door = next(b for b in asset["blocks"] if b["blockName"] == "birch_door")
        door["properties"] = []
        with self.assertRaisesRegex(ValueError, "unexpected entrance"):
            fit_entrances(asset, "arcane_sanctum", undo=True)
        asset["blocks"].remove(door)
        with self.assertRaisesRegex(ValueError, "missing authored entrance"):
            fit_entrances(asset, "arcane_sanctum", undo=True)

    def test_reported_school_placement_footprints(self):
        """Freeze both possible designs for the Christmas placement repro."""
        from native_geometry import construction_bounds
        for house, radius, depth, top in [("mages_academy", 23, 36, 31), ("wizards_tower", 22, 43, 56)]:
            path = ROOT / "config/tyr_prefab" / (house + ".gz")
            clear = json.loads(gzip.decompress(path.read_bytes()))["clearSpace"]
            for facing, (x0, z0, x1, z1) in {
                "north": (-radius, 1, radius, depth),
                "east": (-depth, -radius, -1, radius),
                "south": (-radius, -depth, radius, -1),
                "west": (1, -radius, depth, radius),
            }.items():
                with self.subTest(house=house, facing=facing):
                    self.assertEqual(construction_bounds(clear, (0, 0, 0), facing),
                                     ((x0, -1, z0), (x1, top, z1)))
