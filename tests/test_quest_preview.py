"""Regression coverage for the independent, read-only quest preview."""
import tempfile
import unittest
from pathlib import Path
import xml.etree.ElementTree as ET
import zipfile

from scripts.render_quest_chapter import Assets, ROOT, diagnostics, geometry, parse, svg_preview


FIXTURE = '''
{
  default_quest_shape: "rsquare"
  images: [{image: "tmm:textures/questpics/header.png", x: 2d, y: -4d, width: 5d, height: 2d, rotation: 15d}]
  quests: [
    {id: "A", x: 0d, y: 0d, size: 1.6d, icon: {id: "demo:book"}, tasks: [{id: "X", item: {id: "demo:book", data: [I; 1, 2]}}]}
    {id: "B", x: 4d, y: 0d, dependencies: ["A", "OTHER"], optional: true, shape: "circle"}
    {id: "C", x: 2d, y: 0d, icon: {id: "demo:gem"}, tasks: [{id: "Y", title: "Nested x: 200 and } ]"}]}
    {id: "D", x: 2.2d, y: 0d, dependencies: ["A"], hide_dependency_lines: true}
  ]
}
'''


class QuestPreviewTests(unittest.TestCase):
    def test_geometry_and_visible_edge_diagnostics(self):
        chapter = parse(FIXTURE)
        nodes, images = geometry(chapter)
        self.assertEqual(nodes["A"]["icon"], "demo:book")
        self.assertEqual(nodes["A"]["w"], 1.6)
        self.assertEqual(nodes["C"]["x"], 2)
        self.assertEqual(images[0]["angle"], 15)
        report = diagnostics(nodes, images)
        self.assertEqual(report["quest_count"], 4)
        self.assertEqual(report["visible_local_edges"], 1)
        self.assertEqual(report["unresolved_or_external_dependencies"], [["OTHER", "B"]])
        self.assertIn(["C", "D"], report["node_overlaps"])
        self.assertIn(["A", "B", "C"], report["edge_through_node_bounds"])

    def test_assets_fallback_and_standalone_svg(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            local = root / "kubejs/assets/tmm/textures/questpics/header.png"
            local.parent.mkdir(parents=True)
            local.write_bytes(b"fixture-image")
            with zipfile.ZipFile(root / "demo.jar", "w") as jar:
                jar.writestr("assets/demo/textures/item/book.png", b"fixture-book")
            assets = Assets(root, root)
            self.assertEqual(assets.png("demo:book"), b"fixture-book")
            self.assertIsNone(assets.png("demo:../book"))
            chapter = parse(FIXTURE)
            svg, report = svg_preview(chapter, {"A": 'A & <B> "quoted"'}, assets, labels=True)
            self.assertEqual(svg_preview(chapter, {"A": 'A & <B> "quoted"'}, assets, labels=True), (svg, report))
            doc = ET.fromstring(svg)
            ns = {"s": "http://www.w3.org/2000/svg"}
            self.assertEqual(len(doc.findall(".//s:image", ns)), 2)
            self.assertIn("A &amp; &lt;B&gt;", svg)
            self.assertNotIn("A", report["fallback_icons"])
            self.assertIn("C", report["fallback_icons"])
            self.assertEqual(report["missing_images"], [])
            self.assertEqual(local.read_bytes(), b"fixture-image")

    def test_malformed_and_duplicate_data_fail_loudly(self):
        for text in ('{quests: [{id: "A"}', '{a: 1 a: 2}', '{a: "unfinished}'):
            with self.subTest(text=text), self.assertRaises(ValueError):
                parse(text)
        with self.assertRaisesRegex(ValueError, "Duplicate quest ID"):
            geometry(parse('{quests: [{id: "A", x: 0, y: 0}, {id: "A", x: 1, y: 1}]}'))

    def test_current_ars_runtime_chapter(self):
        path = ROOT / "config/ftbquests/quests/chapters/ars_nouveau.snbt"
        original = path.read_bytes()
        chapter = parse(original.decode("utf-8"))
        nodes, images = geometry(chapter)
        self.assertGreater(len(nodes), 0)
        self.assertGreater(len(images), 0)
        svg, report = svg_preview(chapter, {}, Assets(ROOT))
        self.assertEqual(report["quest_count"], len(chapter["quests"]))
        self.assertEqual(report["image_count"], len(chapter["images"]))
        self.assertGreater(report["visible_local_edges"], 0)
        ET.fromstring(svg)
        self.assertEqual(path.read_bytes(), original)


if __name__ == "__main__":
    unittest.main()
