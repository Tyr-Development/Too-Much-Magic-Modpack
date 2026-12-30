import gzip, tempfile, unittest
from pathlib import Path
import nbtlib as n
from convert_structure import convert,geometry,inverse,FACES
class ConversionTests(unittest.TestCase):
    def test_geometry(self):
        for face in ("north","east","south","west"):
            a,c=geometry((3,4,5),2,face)
            self.assertEqual(c["shape"]["height"],3)
            self.assertEqual(c["shape"]["width"]*c["shape"]["length"],15)
            self.assertEqual(inverse(c["startingPosition"])[1],-2)
            from native_geometry import construction_bounds
            low,high=construction_bounds(c,origin=a,facing=face)
            self.assertEqual(low,(0,0,0))
            self.assertEqual(high,(2,3,4))
    def test_original_corners_rejected_for_each_authored_face(self):
        from convert_structure import offset
        from native_geometry import validate_construction_bounds
        old={"north":(0,0,4),"east":(0,0,0),"south":(2,0,0),"west":(2,0,4)}
        for face in FACES:
            with self.subTest(face=face):
                anchor,clear=geometry((3,4,5),2,face)
                fixture={"name":"asymmetric regression","clearSpace":clear,
                         "blocks":[{"startingPosition":offset((0,0,0),anchor),
                                    "subBlock":{"startingPosition":offset((2,3,4),anchor)}}],
                         "tileEntities":[{"startingPosition":offset((1,1,2),anchor)}]}
                validate_construction_bounds(fixture)
                clear["startingPosition"]=offset(old[face],anchor)
                with self.assertRaisesRegex(ValueError,"outside native"):
                    validate_construction_bounds(fixture)
    def test_subblocks_and_block_entities_outside_bounds_are_rejected(self):
        from convert_structure import offset
        from native_geometry import validate_construction_bounds
        import copy
        anchor,clear=geometry((3,4,5),2,"north")
        fixture={"name":"containment types","clearSpace":clear,
                 "blocks":[{"startingPosition":offset((0,0,0),anchor)}],"tileEntities":[]}
        for kind in ("sub-block","block-entity"):
            candidate=copy.deepcopy(fixture)
            outside={"startingPosition":offset((3,1,2),anchor)}
            if kind=="sub-block": candidate['blocks'][0]['subBlock']=outside
            else: candidate['tileEntities'].append(outside)
            with self.subTest(kind=kind),self.assertRaisesRegex(ValueError,kind):
                validate_construction_bounds(candidate)
    def test_house_glass_substitution_is_scoped(self):
        import json
        names = ["minecraft:glass", "minecraft:red_stained_glass", "minecraft:glass_pane",
                 "minecraft:blue_stained_glass_pane", "minecraft:tinted_glass",
                 "neovitae:blood_stained_glass"]
        with tempfile.TemporaryDirectory() as d:
            path = Path(d) / "windows.nbt"
            n.File({
                "DataVersion": n.Int(3955), "size": n.List[n.Int]([len(names), 2, 2]),
                "palette": n.List[n.Compound]([{"Name": n.String(name)} for name in names]),
                "blocks": n.List[n.Compound]([
                    {"pos": n.List[n.Int]([x, 0, 0]), "state": n.Int(x)} for x in range(len(names))
                ]),
            }).save(path, gzipped=True)
            clear = "crystalix:clear_crystalix_glass"
            for enabled, expected in [(False, names), (True, [clear, clear] + names[2:])]:
                data, _ = convert(path, "Workshop", 0, "north", crystalix_windows=enabled)
                house = json.loads(gzip.decompress(data))
                self.assertEqual(house["name"], "Workshop")
                self.assertEqual([b["blockDomain"] + ":" + b["blockName"] for b in house["blocks"]], expected)
                self.assertEqual(len(house["tileEntities"]), int(enabled))
                if enabled:
                    plain, stained = house["blocks"][:2]
                    self.assertEqual(plain["properties"], [])
                    self.assertEqual(stained["properties"], [{"name": "transparent", "value": "false"}])
                    tile, = house["tileEntities"]
                    self.assertEqual(tile["startingPosition"], stained["startingPosition"])
                    self.assertEqual(n.parse_nbt(tile["entityNBTData"]),
                                     n.parse_nbt('{id:"crystalix:glass_tile",color:11546150,x:1,y:0,z:0}'))

    def test_sparse_furnished(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/"test.nbt"
            def pos(*v):return n.List[n.Int](v)
            f=n.File({"DataVersion":n.Int(3955),"size":pos(3,2,3),
                "palette":n.List[n.Compound]([{"Name":n.String("minecraft:air")},{"Name":n.String("minecraft:chest"),"Properties":n.Compound({"facing":n.String("north")})}]),
                "blocks":n.List[n.Compound]([{"pos":pos(0,0,0),"state":n.Int(0)},{"pos":pos(1,1,1),"state":n.Int(1),"nbt":n.Compound({"id":n.String("minecraft:chest"),"Items":n.List[n.Compound]([{"id":n.String("minecraft:stick"),"count":n.Int(2),"Slot":n.Byte(0)}])})}]),
                "entities":n.List[n.Compound]()})
            f.save(p,gzipped=True)
            data,report=convert(p,"Fixture",0,"north")
            self.assertEqual((report["nonair"],report["explicit_air"],report["omitted"],report["block_entities"]),(1,1,16,1))
            self.assertIn(b"Slot:0b",gzip.decompress(data))

class StarterKitTests(unittest.TestCase):
    def test_installed_stained_windows_keep_their_dye_colors(self):
        import json
        root = Path(__file__).resolve().parents[3]
        frozen = json.loads((root / "docs/qa/bug059-native-house-bounds/preservation.json").read_text())
        rgb = {"red": 0xB02E26, "purple": 0x8932B8, "orange": 0xF9801D,
               "lime": 0x80C71F, "gray": 0x474F52, "cyan": 0x169C9C}
        for house, source in frozen["houses"].items():
            if "original_windows" not in source:
                continue
            with self.subTest(house=house):
                path = root / "config/tyr_prefab" / source["metadata"]["file"]
                asset = json.loads(gzip.decompress(path.read_bytes()))
                colors = [rgb[name.removesuffix("_stained_glass")] for name, count in source["original_windows"]
                          if name != "glass" for _ in range(count)]
                tiles = [t for t in asset["tileEntities"] if t["entityDomain"] == "crystalix"]
                for tile, color in zip(tiles, colors, strict=True):
                    tag = n.parse_nbt(tile["entityNBTData"])
                    self.assertEqual(tag["id"], "crystalix:glass_tile")
                    self.assertIsInstance(tag["color"], n.Int)
                    self.assertEqual(tag["color"], color)
                    self.assertEqual(set(tag), {"id", "color", "x", "y", "z"})

    def test_frozen_houses_after_removing_equipment_windows_and_entrances(self):
        """Undo only the declared additions and recover the original BUG-059 digests."""
        import json
        import sys
        from convert_structure import offset
        root = Path(__file__).resolve().parents[3]
        sys.path.insert(0, str(root / "scripts"))
        from verify_prefab_catalog_bounds import preserved_content_digest

        kits = json.loads((root / "research/prefab-donors/starter-kits.json").read_text())
        catalog = root / "config/tyr_prefab"
        frozen = json.loads((root / "docs/qa/bug059-native-house-bounds/preservation.json").read_text())["houses"]
        self.assertEqual({"tmm:" + k for k in kits}, set(frozen))
        for name, plans in kits.items():
            with self.subTest(house=name):
                asset = json.loads(gzip.decompress((catalog / (name + ".gz")).read_bytes()))
                clear = asset["clearSpace"]
                shape = clear["shape"]
                size = (shape["width"], shape["height"] + 1, shape["length"])
                if shape["direction"] in ("east", "west"):
                    size = size[::-1]
                anchor, _ = geometry(size, -clear["startingPosition"]["heightOffset"], shape["direction"])
                blocks = {inverse(b["startingPosition"]): b["blockName"] for b in asset["blocks"]}
                tiles = asset["tileEntities"]
                for plan in plans:
                    point = offset(plan["at"], anchor)
                    tile, = [t for t in tiles if t["startingPosition"] == point]
                    kind = "barrel" if "barrel" in plan else "chest"
                    x, y, z = inverse(point)
                    self.assertEqual(blocks[x, y, z], kind)
                    if kind == "chest":
                        self.assertEqual(blocks[x, y + 1, z], "air")
                    self.assertTrue(any(
                        blocks.get((x + dx, y - 1, z + dz), "air") != "air"
                        and all(blocks.get((x + dx, y + h, z + dz)) == "air" for h in (0, 1))
                        for dx, dz in ((1, 0), (-1, 0), (0, -1), (0, 1))
                    ), f"No clear approach to {plan['at']}")
                    self.assertEqual((tile["entityDomain"], tile["entityName"]), ("minecraft", kind))
                    data = n.parse_nbt(tile["entityNBTData"])
                    self.assertEqual([data[k] for k in "xyz"], plan["at"])
                    self.assertEqual(data["id"], "minecraft:" + kind)
                    self.assertNotIn("LootTable", data)
                    items = data["Items"]
                    slots = [stack["Slot"] for stack in items]
                    self.assertEqual(len(set(slots)), len(items))
                    self.assertTrue(all(isinstance(s, n.Byte) and 0 <= s < 27 for s in slots))
                    for item, count in reversed(plan["items"].items()):
                        stack = items.pop()
                        self.assertEqual((str(stack["id"]), int(stack["count"])), (item, count))
                        self.assertEqual(set(stack), {"Slot", "id", "count"})
                    if kind == "barrel":
                        self.assertEqual(json.loads(data["CustomName"]), {"text": plan["barrel"]})
                        self.assertFalse(items)
                        tiles.remove(tile)
                    else:
                        tile["entityNBTData"] = data.snbt(compact=True)
                original = frozen["tmm:" + name]
                self.assertEqual(preserved_content_digest(asset, original.get("original_windows"), name),
                                 original["preserved_content_sha256"])

    def test_missing_or_occupied_container_rejected(self):
        from starter_kits import stock
        plan = [{"at": [0, 0, 0], "barrel": "Test", "items": {"minecraft:stick": 1}}]
        with self.assertRaisesRegex(ValueError, "Missing"):
            stock({"blocks": []}, plan)
        block = {"pos": [0, 0, 0], "state": 0, "nbt": {"LootTable": "old"}}
        with self.assertRaisesRegex(ValueError, "Occupied"):
            stock({"blocks": [block], "palette": [{"Name": "minecraft:barrel"}]}, plan)

if __name__=="__main__": unittest.main()
