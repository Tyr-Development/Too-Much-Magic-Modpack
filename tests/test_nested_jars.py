"""Synthetic recursive JarJar fixtures; no network or loader."""
import io
import json
from pathlib import Path
import sys
import unittest
import zipfile
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
from audit_nested_jars import scan

def jar(mod=None, children=(), extra=()):
    stream = io.BytesIO()
    with zipfile.ZipFile(stream, "w") as z:
        if mod:
            z.writestr("META-INF/neoforge.mods.toml", '[[mods]]\nmodId="'+mod+'"\nversion="1"\n')
        entries = []
        for i,(group,artifact,version,data) in enumerate(children):
            path = f"META-INF/jarjar/{i}.jar"
            entries.append(dict(identifier=dict(group=group,artifact=artifact),version=dict(range="[1,)",artifactVersion=version),path=path))
            z.writestr(path,data)
        if entries:
            z.writestr("META-INF/jarjar/metadata.json",json.dumps(dict(jars=entries)))
        for path,data in extra:
            z.writestr(path,data)
    return stream.getvalue()

class NestedJarTest(unittest.TestCase):
    def test_recursive_shared_identical(self):
        library=jar("shared")
        container=jar(children=[("g","lib","1",library)])
        wrapper=jar("wrapper",children=[("g","container","1",container)])
        result=scan([("a","both",wrapper),("b","both",container)])
        self.assertEqual(len(result["nodes"]),5)
        self.assertEqual(len(result["jarjar"]),3)
        self.assertEqual({x["status"] for x in result["shared_coordinates"]},{"identical_bytes"})
        self.assertEqual({x["status"] for x in result["native_overlaps"]},{"identical_nested_bytes"})
        self.assertEqual(result["issues"],[])

    def test_different_versions_and_bytes(self):
        a=jar(children=[("g","lib","1",jar("one"))])
        b=jar(children=[("g","lib","2",jar("two"))])
        c=jar(children=[("g","lib","1",jar("three"))])
        self.assertEqual(scan([("a","server",a),("b","server",b)])["shared_coordinates"][0]["status"],"version_selection_review")
        self.assertEqual(scan([("a","server",a),("c","server",c)])["shared_coordinates"][0]["status"],"same_version_different_bytes")

    def test_side_and_top_level_overlap(self):
        lib=jar("shared")
        container=jar(children=[("g","lib","1",lib)])
        self.assertEqual(scan([("a","client",container),("b","server",lib)])["native_overlaps"],[])
        self.assertEqual(scan([("a","both",container),("b","server",lib)])["native_overlaps"][0]["status"],"top_level_nested_overlap")
        self.assertEqual(scan([("a","server",lib),("b","server",lib)])["native_overlaps"][0]["status"],"duplicate_top_level")

    def test_dual_metadata_and_invalid_coordinate(self):
        metadata='[[mods]]\nmodId="shared"\nversion="1"\n'
        dual=jar("shared",extra=[("META-INF/mods.toml",metadata)])
        result=scan([("dual","server",dual)])
        self.assertEqual(len(result["nodes"][0]["metadata_candidates"]),2)
        self.assertEqual(result["issues"],[])
        alternate=jar("shared",extra=[("META-INF/mods.toml",metadata.replace("shared","other"))])
        self.assertEqual(scan([("alternate","server",alternate)])["issues"][0]["kind"],"dual_metadata_requires_review")
        entry={"identifier":{"group":"g","artifact":""},"version":{"range":"[1,)","artifactVersion":"1"},"path":"META-INF/jarjar/lib.jar"}
        wrapper=jar(extra=[("META-INF/jarjar/lib.jar",dual),("META-INF/jarjar/metadata.json",json.dumps({"jars":[entry]}))])
        result=scan([("wrapper","server",wrapper)])
        self.assertEqual([x["kind"] for x in result["issues"]],["invalid_jarjar_coordinate"])
        self.assertEqual(result["issues"][0]["detail"]["entry"],entry)
        self.assertEqual(len(result["nodes"]),2)

    def test_undeclared_missing_and_invalid(self):
        bad=jar(extra=[("META-INF/jarjar/bad.jar",b"not zip")])
        result=scan([("bad","both",bad)])
        self.assertEqual({x["kind"] for x in result["issues"]},{"undeclared_nested_jar","invalid_archive"})
        missing=jar(extra=[("META-INF/jarjar/metadata.json",json.dumps({"jars":[{"identifier":{"group":"g","artifact":"a"},"version":{"range":"[1,)","artifactVersion":"1"},"path":"META-INF/jarjar/missing.jar"}]}))])
        self.assertEqual(scan([("missing","server",missing)])["issues"][0]["kind"],"invalid_jarjar_entry")

if __name__=="__main__":
    unittest.main()
