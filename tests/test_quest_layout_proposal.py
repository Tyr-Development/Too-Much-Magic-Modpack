"""Regression coverage for layout proposals, never runtime source rewrites."""
from copy import deepcopy
import shutil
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


if __name__ == "__main__":
    unittest.main()
