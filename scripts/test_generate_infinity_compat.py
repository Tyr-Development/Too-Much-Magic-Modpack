import copy
import hashlib
import json
import tempfile
import unittest
import zipfile
from pathlib import Path

import generate_infinity_compat as gen

class RouterTests(unittest.TestCase):
    def settings(self):
        floor={"if_true":{"true_at_and_below":{"above_bottom":0}}}
        caves=[{"if_true":{"type":"minecraft:biome","biome_is":["infinity_cave:test"]},"then_run":i} for i in range(4)]
        i={"noise":{"min_y":-128,"height":384,"size_horizontal":1,"size_vertical":2},"noise_router":{k:1 for k in gen.FIELDS},"surface_rule":{"sequence":[floor,*caves,{"test":1},{"test":2}]},"sea_level":63}
        t={"noise":{"min_y":-64,"height":384,"size_horizontal":1,"size_vertical":2},"noise_router":{**{k:2 for k in gen.FIELDS},"preliminary_surface_level":3},"surface_rule":{"sequence":[floor,{"test":3},{"test":4}]},"sea_level":63}
        return i,t

    def test_lithosphere_preserves_upper_spawn_and_private_deep_climate(self):
        deep,upper=self.settings()
        deep["spawn_target"]=["original"]
        upper["spawn_target"]=["upper"]
        upper["noise"]["height"]=576
        del upper["noise_router"]["preliminary_surface_level"]
        for field in ("continents","erosion","ridges","depth"):
            deep["noise_router"][field]="minecraft:overworld/"+field
        deep["noise_router"]["temperature"]=dict(shift_x="minecraft:shift_x",shift_z="minecraft:shift_z",
                                                   noise="minecraft:temperature")
        original=copy.deepcopy((deep,upper))
        out=gen.lithosphere_settings(deep,upper)
        self.assertEqual((deep,upper),original)
        self.assertEqual(out["noise"]["height"],640)
        self.assertEqual(out["spawn_target"],["upper"])
        router=out["noise_router"]
        self.assertEqual(router["depth"]["when_in_range"],"tyr_utilities:infinity/overworld/depth")
        self.assertEqual(router["temperature"]["when_in_range"]["noise"],"tyr_utilities:infinity_temperature")
        self.assertEqual(router["temperature"]["when_out_of_range"]["when_out_of_range"],2)
        deep["noise_router"]["depth"]="example:wrong"
        with self.assertRaisesRegex(ValueError,"deep climate"):
            gen.lithosphere_settings(deep,upper)

    def test_exact_blend_structure(self):
        i,t=self.settings()
        before=copy.deepcopy((i,t))
        r=gen.make_settings(i,t)
        self.assertEqual((i,t),before)
        self.assertEqual(r["noise"]["height"],448)
        self.assertEqual(r["noise"]["min_y"],-128)
        self.assertEqual(set(r["noise_router"]),gen.FIELDS)
        f=r["noise_router"]["lava"]
        self.assertEqual(f["when_in_range"],1)
        self.assertEqual(f["max_exclusive"],-64)
        self.assertEqual(f["when_out_of_range"]["max_exclusive"],-48)
        self.assertEqual(f["when_out_of_range"]["when_out_of_range"],2)

    def test_unreviewed_settings_rejected(self):
        i,t=self.settings()
        t["noise"]["height"]=448
        with self.assertRaisesRegex(ValueError,"noise range"):
            gen.make_settings(i,t)

    def test_changed_surface_rejected(self):
        i,t=self.settings()
        i["surface_rule"]["sequence"][1]["if_true"]["biome_is"]=["minecraft:plains"]
        with self.assertRaisesRegex(ValueError,"cave material"):
            gen.make_settings(i,t)

    def test_pin_and_crc(self):
        with tempfile.TemporaryDirectory() as tmp:
            path=Path(tmp)/"test.jar"
            with zipfile.ZipFile(path,"w") as z:
                z.writestr("sample","test")
            gen.verify(path,hashlib.sha512(path.read_bytes()).hexdigest())
            with self.assertRaisesRegex(ValueError,"pin mismatch"):
                gen.verify(path,"0"*128)

    def test_missing_provider_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            c=json.loads(gen.CONTRACT.read_text())
            with self.assertRaisesRegex(ValueError,"missing or nonregular"):
                gen.generate_bytes(Path(tmp),c)

    def test_output_never_overwrites(self):
        with tempfile.TemporaryDirectory() as tmp:
            p=Path(tmp)/"local"
            gen.write_local(p,b"synthetic")
            self.assertEqual((p/gen.TARGET).read_bytes(),b"synthetic")
            with self.assertRaisesRegex(ValueError,"overwrite"):
                gen.write_local(p,b"replacement")
            self.assertEqual((p/gen.TARGET).read_bytes(),b"synthetic")

    def test_excluded_provider_inventory(self):
        with tempfile.TemporaryDirectory() as tmp:
            p=Path(tmp)/"test.jar"
            with zipfile.ZipFile(p,"w") as z:
                z.writestr("META-INF/neoforge.mods.toml",'[[mods]]\nmodId="terralith"\n')
            self.assertEqual(gen.mod_ids(Path(tmp)),{"terralith"})

if __name__=="__main__":
    unittest.main()
