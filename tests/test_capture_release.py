"""Offline capture ownership and policy tests; no downloaded or executable fixture."""
import hashlib
import json
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch
import zipfile
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"scripts"))
import verify_capture_release as v

class CaptureReleaseTest(unittest.TestCase):
    def test_canonical_pack_projection(self):
        v.verify_tags(v.ROOT)
        registry=json.loads((v.ROOT/"docs/creatures/registry-v1.json").read_text())
        tags=v.expected_tags(registry)
        self.assertEqual(len(tags),9)
        self.assertEqual(len(tags[v.tag_path("tmm:capture_blacklist")]["values"]),1196)
        self.assertEqual(len(tags[v.tag_path("tmm:replication_blacklist")]["values"]),5)
        registry["entities"]["minecraft:wither"]["capture"]["disposition"]="review_hold"
        with self.assertRaises(ValueError): v.expected_tags(registry)

    def test_exact_capture_archive(self):
        with tempfile.TemporaryDirectory() as tmp:
            jar=Path(tmp)/"fixture.jar"
            for case in ("valid","missing","duplicate","wrong_plugin","non_strict"):
                with zipfile.ZipFile(jar,"w") as z:
                    z.writestr("META-INF/neoforge.mods.toml",'[[mods]]\nmodId="tmm_safe_spawn"\n[[mixins]]\nconfig="tyr_utilities_capture.mixins.json"\n')
                    names=sorted(v.HOOKS)
                    if case=="missing": names=names[:-1]
                    if case=="duplicate": names.append(names[0])
                    prefix="io.github.heatwaveqc.tyr.utilities.mixin"
                    z.writestr("tyr_utilities_capture.mixins.json",json.dumps({"package":prefix,"required":case!="non_strict","injectors":{"defaultRequire":1},"mixins":names,"plugin":"wrong" if case=="wrong_plugin" else "io.github.heatwaveqc.tyr.utilities.compatgate.CaptureMixinPlugin"}))
                    for name in set(names): z.writestr(prefix.replace(".","/")+"/"+name+".class",b"fixture")
                    for name in ("compatgate/CaptureMixinPlugin","EvilCraftReplicationPolicy","CaptureInstancePolicy"):
                        z.writestr("io/github/heatwaveqc/tyr/utilities/"+name+".class",b"fixture")
                pin={"filename":jar.name,"size":jar.stat().st_size,"sha256":hashlib.sha256(jar.read_bytes()).hexdigest()}
                if case=="valid": v.verify_utility_archive(jar,pin)
                else:
                    with self.assertRaises(ValueError): v.verify_utility_archive(jar,pin)

if __name__=="__main__": unittest.main()
