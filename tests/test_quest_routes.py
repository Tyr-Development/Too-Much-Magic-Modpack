"""Check both kinds of navigation on the maps the player receives."""
import json
import math
import re
import unittest
from graphlib import TopologicalSorter
from itertools import combinations, pairwise
from pathlib import Path

from scripts.quest_routes import LINK, project_guides, segment
from scripts.validate_quests import quest_blocks

ROOT = Path(__file__).resolve().parents[1]


def manifest(name):
    return json.loads((ROOT / "manifest" / f"{name}.json").read_text(encoding="utf-8"))


def side(a, b, c):
    return (b[0] - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (b[1] - a[1])


def distance_to_line(point, start, end):
    x, y = start
    dx, dy = end[0] - x, end[1] - y
    t = ((point[0] - x) * dx + (point[1] - y) * dy) / (dx * dx + dy * dy)
    t = min(1, max(0, t))
    return math.dist(point, (x + t * dx, y + t * dy))


class QuestRoutes(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.titles = {r["quest_id"]: r["title"] for r in manifest("quest_content_resolved")["quests"]}
        cls.maps = {}
        cls.parents = {}
        cls.blocks = {}
        for chapter in manifest("quest_chapters")["chapters"]:
            name = chapter["name"]
            file = ROOT / "config/ftbquests/quests/chapters" / chapter["filename"]
            text = file.read_text(encoding="utf-8")
            points = {}
            for block in quest_blocks(text, file.name):
                qid = re.search(r'id: "([0-9A-F]{16})"', block)[1]
                cls.blocks[qid] = block
                deps = re.search(r'dependencies: (\[.*?\])', block)
                cls.parents[qid] = json.loads(deps[1]) if deps else []
                points[qid] = tuple(float(re.search(rf'\n\t\t\t{k}: ([-.\d]+)d', block)[1]) for k in "xy")
            native = [(p, q) for q in points for p in cls.parents[q] if p in points]
            for dest, x, y in LINK.findall(text):
                if dest in points:
                    raise ValueError(f"Duplicate link on {name}")
                points[dest] = (float(x), float(y))
            ids = {cls.titles[q]: q for q in points}
            guides = [(ids[a], ids[b]) for path in chapter.get("guide_paths", []) for a, b in pairwise(path)]
            cls.maps[name] = (chapter, text, points, native, guides)

    def test_one_map_per_chapter_including_links(self):
        self.assertEqual(self.parents.keys(), self.titles.keys())
        self.assertEqual(set(TopologicalSorter(self.parents).static_order()), set(self.titles))
        for name, (chapter, text, points, native, guides) in self.maps.items():
            with self.subTest(chapter=name):
                self.assertGreater(len(points), 1)
                self.assertEqual(project_guides(text, chapter, self.titles), text)
                targets = re.findall(r'click_action: "open_quest:([0-9A-F]{16})"', text)
                self.assertEqual(targets, [b for a, b in guides])
                graph = {q: set() for q in points}
                for a, b in native + guides:
                    self.assertNotEqual(a, b)
                    self.assertNotIn(b, graph[a])
                    graph[a].add(b)
                    graph[b].add(a)
                todo = [next(iter(graph))]
                seen = set()
                while todo:
                    node = todo.pop()
                    seen.add(node)
                    todo.extend(graph[node] - seen)
                self.assertEqual(seen, set(points))

    def test_guided_maps_have_clear_lines(self):
        for name, (_, _, points, native, guides) in self.maps.items():
            if not guides:
                continue
            with self.subTest(chapter=name):
                paths = native + guides
                for a, b in paths:
                    for q in points.keys() - {a, b}:
                        self.assertGreaterEqual(distance_to_line(points[q], points[a], points[b]),
                                                1.25, self.titles[q])
                for (i, j), (k, m) in combinations(paths, 2):
                    a, b, c, d = (points[q] for q in (i, j, k, m))
                    self.assertFalse(side(a, b, c) * side(a, b, d) < 0 and
                                     side(c, d, a) * side(c, d, b) < 0, (i, j, k, m))

    def test_branches_and_alternatives(self):
        ids = {title: qid for qid, title in self.titles.items()}
        joint = ids["Three Roads Meet"]
        self.assertEqual({self.titles[p] for p in self.parents[joint]},
                         {"Count the Heads", "A Trap in the Tower", "Above the Glacier"})
        self.assertNotIn("one_completed", self.blocks[joint])
        for trial in ("Red or Blue", "Green or Purple", "Yellow or White"):
            self.assertEqual(self.parents[ids[trial]], [ids["An Empty Hand"]])
        for q in ("544D820100000009", "544D82010000000A", "544D504001400000", ids["Pick Your First Magic"]):
            self.assertFalse(self.parents[q])

    def test_links_use_real_quests(self):
        intro = self.maps["Information"][4]
        schools = [self.titles[end] for start, end in intro if self.titles[start] == "Pick Your First Magic"]
        for title in ("Three Ways to Begin", "What the Grass Conceals", "The Words We Lost"):
            self.assertIn(title, schools)
        routes = {(self.titles[a], self.titles[b]) for a, b in intro}
        self.assertTrue({("Claim Your Starter Supplies", "Punch a Tree"),
                         ("Making Money", "Sell Copper I — First Trade"),
                         ("When the Moon Goes Out", "Plan for Death"),
                         ("Graduation", "Hard Mode • Seven Curses"),
                         ("Hard Mode • Seven Curses", "An Offer You May Refuse")} <= routes)
        self.assertFalse(any("544DE11900000001" in deps for deps in self.parents.values()))
        for a, b in (("Five Waves of Slime", "Gather Ender Pearls"), ("Gather Ender Pearls", "Five Waves of Slime")):
            self.assertTrue(any(self.titles[start] == a and self.titles[end] == b
                                for *_, guides in self.maps.values() for start, end in guides))

    def test_tips_open_on_the_index_and_link_to_existing_lessons(self):
        chapter, text, _, required, guides = self.maps["Tips & Tricks"]
        self.assertIn(f'autofocus_id: "{chapter["overview_quest_id"]}"', text)
        self.assertFalse(required)
        rows = {q["quest_id"]: q for q in manifest("quest_content_resolved")["quests"]}
        exits = {(rows[a]["title"], rows[b]["chapter"], rows[b]["title"]) for a, b in guides
                 if rows[b]["chapter"] != chapter["name"]}
        self.assertTrue({
            ("Tips & Tricks Index", "Information", "Claim Your Starter Supplies"),
            ("Claim Your Base", "Information", "Graduation"),
            ("Plan for Death", "Corail Tombstone", "If You Find a Key"),
            ("Comforts: Sleep Away from Home", "Information", "Rest Easy"),
            ("Three Bottles at a Time", "Alcohol is Magic", "Nine Leaves to Dry"),
        } <= exits)
        # Every exit has a text route even if the player misses its line.
        descriptions = {q["title"]: q["description"] for q in manifest("quest_content")["quests"]
                        if q["chapter"] == chapter["name"]}
        for origin, destination, title in exits:
            body = descriptions[origin].replace("’", "'")
            self.assertIn(destination, body)
            self.assertIn(title, body)

    def test_vanilla_guides_reach_shelter_and_breath_before_the_fight_ends(self):
        chapter, text, _, _, guides = self.maps["Vanilla"]
        self.assertIn(f'autofocus_id: "{chapter["overview_quest_id"]}"', text)
        routes = {(self.titles[a], self.titles[b]) for a, b in guides}
        self.assertTrue({
            ("Punch a Tree", "A Dangerous World"),
            ("A Place for Your Things", "Comforts: Sleep Away from Home"),
            ("Light the Furnace", "When the Moon Goes Out"),
            ("An Invitation You Can Decline", "The Last Few Eyes"),
            ("The Far Side of the Pool", "Bring a Bottle"),
        } <= routes)
        ids = {title: key for key, title in self.titles.items()}
        self.assertEqual(self.parents[ids["Bring a Bottle"]], [ids["The Last Few Eyes"]])
        self.assertFalse(self.parents[ids["The Last Few Eyes"]])

    def test_basic_contracts_show_what_submit_spends_and_claim_pays(self):
        chapter, text, points, _, guides = self.maps["Basic"]
        start = chapter["overview_quest_id"]
        self.assertIn(f'autofocus_id: "{start}"', text)
        self.assertEqual(self.titles[start], "Start With a Problem")
        edges = {(self.titles[a], self.titles[b]) for a, b in guides}
        for edge in (("Equip the Expedition", "Map Out Your Infrastructure"),
                     ("Sell Copper I — First Trade", "The Magic Market"),
                     ("Sell Emeralds I — First Trade", "Curious Purchases"),
                     ("Reach the Nether for Ingredients", "A Fortress in the Haze")):
            self.assertIn(edge, edges)
        lessons = {r["title"]: r["description"] for r in manifest("quest_content")["quests"]
                   if r["chapter"] == "Basic"}
        sales = [qid for qid in points if 'command: "qshop ' in self.blocks[qid]]
        self.assertEqual(len(sales), 16)
        for qid in sales:
            block = self.blocks[qid]
            with self.subTest(contract=self.titles[qid]):
                body = lessons[self.titles[qid]]
                task = block.split("tasks: [")[1]
                count = re.search(r"count: (\d+)L", task)
                quantity = int(count[1]) if count else 1
                material = re.search(r'item: \{ id: "minecraft:(\w+)"', task)[1].replace("_", " ")
                coins = int(re.search(r'qshop currency give \{p\} coins (\d+)"', block)[1])
                unit = material if quantity == 1 else material + "s"
                self.assertIn(f"Submit {quantity} {unit} for {coins:,} coins", body)
                self.assertIn("consumes", body)
                self.assertIn("wallet", body)
                self.assertRegex(block, r'type: "xp", [^}]*team_reward: true')
                self.assertRegex(block, r'coins \d+", [^}]*team_reward: false')
                if "can_repeat: true" in block:
                    self.assertIn("repeat_cooldown: 2\n", block)
                    self.assertIn("two seconds after reset", body)
                else:
                    self.assertIn("One-time", body)

    def test_invalid_guide_rejected(self):
        chapter, text, *_ = self.maps["Information"]
        with self.assertRaises(ValueError):
            project_guides(text, dict(chapter, guide_paths=[["Missing"]]), self.titles)
        duplicate = chapter["guide_paths"][:1] * 2
        with self.assertRaises(ValueError):
            project_guides(text, dict(chapter, guide_paths=duplicate), self.titles)

    def test_written_chapter_directions_follow_current_titles(self):
        # Native links survive a chapter move. Directions in prose can go stale.
        def plain(s):
            return s.replace("’", "'")

        chapters = {}
        for row in manifest("quest_content_resolved")["quests"]:
            chapters.setdefault(row["chapter"], []).append(plain(row["title"]))
        for lesson in manifest("quest_content")["quests"]:
            body = plain(lesson["description"])
            for chapter, titles in chapters.items():
                for destination in body.split(plain(chapter) + " → ")[1:]:
                    self.assertTrue(destination.startswith(tuple(titles)),
                                    (lesson["title"], chapter, destination[:60]))

    def test_first_session_points_to_prerequisites_before_their_use(self):
        rows = {(q["chapter"], q["title"]): q for q in manifest("quest_content")["quests"]}
        portal = rows["Information", "Being a Newbie"]["description"]
        for title in ("A Dangerous World", "Rest Easy", "When the Moon Goes Out"):
            self.assertIn(title, portal)
        for lesson, chapter, target in (
                ("When the Moon Goes Out", "Vanilla", "Light the Furnace"),
                ("Try a First Spell or Ritual", "Scriptor Magicae", "A Desk for Two")):
            text = rows["Information", lesson]["description"]
            previous = rows[chapter, target]["depends"]
            self.assertLess(text.index(previous), text.index(target))
        count = rows["Vanilla", "Gather Stone"]["criterion"]["count"]
        self.assertIn(f"{count} cobblestone", rows["Information", "When the Moon Goes Out"]["description"])

    def test_line_stops_before_each_icon(self):
        x, y, width, angle = segment((0, 0, 2), (3, 0, 1))
        self.assertEqual((y, angle), (0, 0))
        self.assertAlmostEqual(x * 7 / 6 - width / 2, 1.06)
        self.assertAlmostEqual((3 - x) * 7 / 6 - width / 2, 0.56)
        with self.assertRaises(ValueError):
            segment((0, 0, 1), (0, 0, 1))
