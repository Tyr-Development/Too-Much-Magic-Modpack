"""Regression coverage for layout proposals, never runtime source rewrites."""
from copy import deepcopy
import json
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import unittest
from unittest.mock import patch
from xml.etree import ElementTree

from scripts.propose_quest_layout import (
    apply_positions, dot_source, graphviz_positions, propose, proper_crossing, score,
)
from scripts.render_quest_chapter import Assets, ROOT, geometry, parse, svg_preview


FIXTURE = {
    "quests": [
        {"id": "A", "x": 0, "y": 0, "size": 2, "tasks": [{"id": "task"}]},
        {"id": "B", "x": 5, "y": 0, "dependencies": ["A", "external"], "optional": True},
        {"id": "C", "x": 3, "y": 0, "dependencies": ["A"], "hide_dependency_lines": True},
        {"id": "D", "x": 8, "y": 0, "dependencies": ["B", "C"], "rewards": [{"id": "reward"}]},
    ],
    "images": [{"x": 2, "y": -5, "width": 3, "height": 2,
                "image": "tmm:textures/test.png"}],
}


class LayoutProposalTests(unittest.TestCase):
    def test_dot_aliases_local_edges_groups_and_hidden_prerequisites(self):
        nodes, _ = geometry(FIXTURE)
        dot, names = dot_source(nodes, {"B": "workshop", "C": "workshop"})
        self.assertEqual(set(names), {"A", "B", "C", "D"})
        self.assertIn("n0 -> n2;", dot)
        self.assertIn("n2 -> n3;", dot)
        self.assertIn("subgraph cluster_0 { n1; n2; }", dot)
        self.assertNotIn("external", dot)
        with self.assertRaises(ValueError):
            dot_source(nodes, {"absent": "group"})

    def test_candidate_changes_positions_only_and_pins_are_exact(self):
        original = deepcopy(FIXTURE)
        with patch("scripts.propose_quest_layout.graphviz_positions",
                   return_value={"A": [0, 0], "B": [4, -4], "C": [4, 4], "D": [8, 0]}):
            candidate, report = propose(FIXTURE, pins={"A": [1, 2]})
        self.assertEqual(FIXTURE, original)
        self.assertEqual(report["positions"]["A"], [1, 2])
        self.assertEqual(candidate["images"], original["images"])
        self.assertEqual(report["before"]["visible_local_edges"], report["after"]["visible_local_edges"])
        self.assertEqual(report["after"]["quests"], 4)
        for old, new in zip(original["quests"], candidate["quests"]):
            self.assertEqual({k:v for k,v in old.items() if k not in ("x","y")},
                             {k:v for k,v in new.items() if k not in ("x","y")})
        with self.assertRaises(ValueError):
            apply_positions(FIXTURE, {"A": [0, 0]})
        self.assertTrue(proper_crossing((0,0), (2,2), (0,2), (2,0)))
        self.assertFalse(proper_crossing((0,0), (2,2), (2,2), (3,0)))

    def test_sections_and_fixed_artwork_with_exact_pins(self):
        chapter = deepcopy(FIXTURE)
        chapter["images"] = [
            {"x": 4, "y": 0, "width": 2, "height": 3, "rotation": 45,
             "image": "tmm:textures/art.png"},
            {"x": 8, "y": 0, "width": 20, "height": 20,
             "image": "tmm:textures/background.png"},
        ]
        raw = deepcopy(chapter)
        provisional = {"A": [0, 0], "B": [4, 0], "C": [4, 3], "D": [8, 0]}
        with patch("scripts.propose_quest_layout.graphviz_positions", return_value=deepcopy(provisional)):
            candidate, report = propose(chapter, groups={"B": "Craft & learn", "C": "Craft & learn"},
                                        pins={"D": [8, 0]}, reserve_images=[0])
        self.assertEqual(chapter, raw)
        self.assertEqual(candidate["images"], raw["images"])
        self.assertEqual(report["positions"]["D"], [8, 0])
        self.assertEqual(report["positions"]["A"], provisional["A"])
        self.assertNotEqual(report["positions"]["B"], provisional["B"])
        self.assertEqual(report["reserved_image_conflicts"]["after"], [])
        self.assertEqual(report["remaining_node_overlaps"], [])
        self.assertGreater(report["after"]["image_node_bounds_overlaps"], 0)  # intentional backdrop
        self.assertEqual(report["sections"]["after"]["Craft & learn"]["members"], ["B", "C"])
        svg, _ = svg_preview(candidate, {}, Assets(ROOT), groups={"B": "Craft & learn", "C": "Craft & learn"},
                             reserve_images=[0])
        root = ElementTree.fromstring(svg)
        self.assertIn("Craft & learn", "".join(root.itertext()))
        self.assertIn("Reserved artwork: tmm:textures/art.png", "".join(root.itertext()))
        self.assertNotIn("Reserved artwork: tmm:textures/background.png", "".join(root.itertext()))

    def test_pin_conflicts_are_reported_not_silently_moved(self):
        chapter = deepcopy(FIXTURE)
        chapter["images"][0].update(x=0, y=0)
        with patch("scripts.propose_quest_layout.graphviz_positions",
                   return_value={"A": [0, 0], "B": [4, 0], "C": [0, 0], "D": [8, 0]}):
            candidate, report = propose(chapter, pins={"A": [0, 0], "B": [0, 0]}, reserve_images=[0])
        self.assertEqual(report["positions"]["A"], [0, 0])
        self.assertEqual(report["positions"]["B"], [0, 0])
        self.assertNotEqual(report["positions"]["C"], [0, 0])
        self.assertEqual(report["remaining_node_overlaps"], [["A", "B"]])
        self.assertEqual(report["reserved_image_conflicts"]["after"], [[0, "A"], [0, "B"]])
        self.assertEqual(candidate["images"], chapter["images"])

    def test_manual_image_pins_only_change_centers_and_reserve_new_bounds(self):
        original = deepcopy(FIXTURE)
        with patch("scripts.propose_quest_layout.graphviz_positions",
                   return_value={"A": [0, 0], "B": [4, 0], "C": [4, 3], "D": [8, 0]}):
            candidate, report = propose(original, reserve_images=[0], image_pins={"0": [4, 0]})
        self.assertEqual(report["image_position_overrides"], {"0": [4, 0]})
        self.assertEqual(candidate["images"], [dict(original["images"][0], x=4, y=0)])
        self.assertEqual(original, FIXTURE)
        self.assertNotEqual(report["positions"]["B"], [4, 0])
        self.assertEqual(report["reserved_image_conflicts"]["after"], [])

    def test_invalid_hints_rejected(self):
        nodes, _ = geometry(FIXTURE)
        for kwargs in ({"groups": {"B": ""}}, {"ranksep": float("nan")}, {"nodesep": "1;"}):
            with self.subTest(kwargs=kwargs), self.assertRaises(ValueError):
                dot_source(nodes, **kwargs)
        for reserved in ([1], [-1], [0, 0], [True], "0"):
            with self.subTest(reserved=reserved), self.assertRaises(ValueError):
                propose(FIXTURE, reserve_images=reserved)
        for image_pins in ({"1": [0, 0]}, {"00": [0, 0]}, {"0": [0, float("inf")]}):
            with self.subTest(image_pins=image_pins), self.assertRaises(ValueError):
                propose(FIXTURE, image_pins=image_pins)
        self.assertIn("ranksep=2, nodesep=0.4", dot_source(nodes, ranksep=2, nodesep=.4)[0])

    @unittest.skipUnless(shutil.which("dot"), "Optional local Graphviz executable unavailable")
    def test_real_graphviz_and_actual_ars_chapter(self):
        path = ROOT / "config/ftbquests/quests/chapters/ars_nouveau.snbt"
        original = path.read_bytes()
        chapter = parse(original.decode("utf-8"))
        nodes, _ = geometry(chapter)
        positions = graphviz_positions(nodes)
        self.assertEqual(set(positions), set(nodes))
        self.assertEqual(graphviz_positions(nodes), positions)
        candidate, report = propose(chapter)
        self.assertEqual(report["after"]["node_overlaps"], 0)
        self.assertEqual(report["before"]["visible_local_edges"], report["after"]["visible_local_edges"])
        self.assertEqual(score(candidate), report["after"])
        self.assertEqual(candidate["images"], chapter["images"])
        svg, _ = svg_preview(candidate, {}, Assets(ROOT))
        ElementTree.fromstring(svg)
        self.assertEqual(path.read_bytes(), original)

        # Test the actual CLI with real artwork geometry, exact entry pin and semantic groups.
        groups = {qid: "Source" for qid, node in nodes.items()
                  if "sourcelink" in node["icon"] or node["icon"] == "ars_nouveau:source_jar"}
        entry = chapter["quests"][0]
        pins = {str(entry["id"]): [entry["x"], entry["y"]]}
        hints = {"groups": groups, "pins": pins, "reserve_images": list(range(len(chapter["images"])))}
        with tempfile.TemporaryDirectory() as temp:
            p = Path(temp)
            (p / "hints.json").write_text(json.dumps(hints))
            subprocess.run([sys.executable, str(ROOT / "scripts/propose_quest_layout.py"),
                            str(path), "--hints", str(p / "hints.json"),
                            "--output", str(p / "proposal.json"), "--svg", str(p / "after.svg"),
                            "--before-svg", str(p / "before.svg")], check=True, capture_output=True)
            report = json.loads((p / "proposal.json").read_text())
            self.assertEqual(report["schema_version"], 2)
            self.assertEqual(report["positions"][str(entry["id"])], pins[str(entry["id"])])
            self.assertEqual(report["remaining_node_overlaps"], [])
            self.assertEqual(report["reserved_image_conflicts"]["after"], [])
            self.assertEqual(set(report["positions"]), set(nodes))
            for svg in ("before.svg", "after.svg"):
                ElementTree.parse(p / svg)
            self.assertEqual(path.read_bytes(), original)


if __name__ == "__main__":
    unittest.main()
