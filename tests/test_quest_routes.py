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

    def test_spirit_workshop_distinguishes_rituals_from_operations(self):
        chapter, text, _, native, guides = self.maps["Occultism"]
        self.assertIn(f'autofocus_id: "{chapter["overview_quest_id"]}"', text)
        names = self.titles
        parents = {names[q]: names[p] for p, q in native}
        self.assertEqual(parents["The Workshop Has Opinions"], "A Name in Blue")
        self.assertEqual(parents["A Friend With a Trade"], "A Name in Blue")
        self.assertEqual(parents["Room for Another Thousand"], "An Entire Room in a Block")
        lessons = {x["title"]: x for x in manifest("quest_content")["quests"]
                   if x["chapter"] == "Occultism"}
        # These are true advancement IDs, including invisible ritual completions.
        # A summons cannot prove that a delivery arrived or capacity increased.
        proofs = {
            "Four Metals, One Worker": "summon_foliot_crusher",
            "Hire a Courier": "summon_foliot_transport_items",
            "A Star by Your Name": "familiar/blacksmith_upgrade",
            "One Real Increase": "craft_stabilizer_tier1",
            "Run the Master First": "craft_miner_marid_master",
            "Thirteen Minutes": "misc_miner_ancient_eldritch",
        }
        for lesson, path in proofs.items():
            self.assertEqual(lessons[lesson]["criterion"],
                             {"type": "advancement", "id": f"occultism:occultism/{path}"})
            self.assertIsNone(lessons[lesson]["depends"])
        for trial in ("One Ingot in Each Bowl", "The Workshop Has Opinions",
                      "Room for Another Thousand", "A Very Long Shift"):
            self.assertEqual(lessons[trial]["criterion"]["type"], "checkmark")
        self.assertEqual(len(lessons), 40)
        self.assertEqual(sum(r["criterion"]["type"] == "advancement" for r in lessons.values()), 22)
        self.assertIn(("The Workshop Has Opinions", "One Stack, One Destination"),
                      {(names[a], names[b]) for a, b in guides})

    def test_two_maps_can_open_the_same_lesson_without_sharing_an_image_id(self):
        # The navigation image belongs to this map. The real quest and its
        # reward stay in Storage & Logistics regardless of where we start.
        destination = next(q for q, title in self.titles.items() if title == "One Stack, One Destination")
        images = set()
        for name in ("Occultism", "Advanced"):
            _, text, _, _, guides = self.maps[name]
            self.assertEqual([q for _, q in guides if q == destination], [destination])
            image, = re.findall(r'\{ id: "([0-9A-F]{16})", image: "#62C4F0", [^\n]*'
                                rf'click_action: "open_quest:{destination}"', text)
            images.add(image)
        self.assertEqual(len(images), 2)

    def test_both_couriers_reach_the_same_blocked_delivery_trial(self):
        chapters = {(row["chapter"], row["title"]): row for row in manifest("quest_content")["quests"]}
        name = "Storage & Logistics"
        lesson = "One Stack, One Destination"
        _, _, _, _, guides = self.maps[name]
        exits = {self.titles[q] for p, q in guides if self.titles[p] == lesson}
        self.assertEqual(exits, {"The Workshop Has Opinions", "Hire a Small Orange Courier"})
        trial = chapters[name, lesson]
        self.assertEqual(trial["criterion"]["type"], "checkmark")
        self.assertEqual(trial["reward"]["item"], "minecraft:comparator")
        self.assertEqual(chapters[name, "Leave Room for the Next Batch"]["depends"], lesson)
        body = trial["description"]
        steps = ["Set Extract", "Set Deposit", "empty-handed", "whitelist", "glass panes",
                 "two iron ingots", "Fill every slot", "eight sand", "freeing one slot"]
        offsets = [body.index(step) for step in steps]
        self.assertEqual(offsets, sorted(offsets))
        for chapter in (name, "Occultism"):
            for (book, title), row in chapters.items():
                if book == chapter:
                    self.assertNotIn("Crafting Rituals", row["description"], title)
        self.assertIn("Binding Rituals", chapters[name, "A Sandwich for Later"]["description"])

    def test_orechid_follows_alfheim_and_guardians_check_kills(self):
        chapter, text, points, native, guides = self.maps["Botania Revived"]
        self.assertIn(f'autofocus_id: "{chapter["overview_quest_id"]}"', text)
        names = self.titles
        orechid = "Orechid on Deepslate"
        self.assertIn(("A Parcel for Alfheim", orechid), [(names[a], names[b]) for a, b in native])
        self.assertEqual({names[b] for a, b in guides if names[a] == orechid},
                         {"A Copy Needs an Original", "The Purple Thread"})
        # The first native predicate accepts either Guardian. Only the second
        # requires hardMode. Extra Botany has three separate entity types.
        for title, proof in {
            "An Open Door": "botania:main/elf_portal_open",
            "A Guardian Falls": "botania:main/gaia_guardian_kill",
            "The Stronger Guardian": "botania:challenge/gaia_guardian_hardmode",
            "The Third Trial": "extrabotany:main/gaia_trial",
            "The Last Reflection": "extrabotany:main/ego_defeat",
            "Beyond the Last Rank": "extrabotany:main/herrscher_defeat",
        }.items():
            qid, = [q for q in points if names[q] == title]
            self.assertIn(f'type: "advancement", advancement: "{proof}"', self.blocks[qid])
            self.assertEqual(self.parents[qid], [])

    def test_replica_routes_reach_the_supplier_and_the_counted_delivery(self):
        def exits(chapter, title):
            return {self.titles[b] for a, b in self.maps[chapter][4] if self.titles[a] == title}

        for chapter, root in (("Replication", "A Copy Needs an Original"),
                              ("Draconic Evolution", "The Purple Thread")):
            self.assertTrue({"Orechid on Deepslate", "A Very Long Shift"} <= exits(chapter, root))
        delivery = "A Factory With an Off Switch"
        self.assertEqual(exits("Replication", delivery),
                         {"One Stack, One Destination", "A World You Can Rebuild"})
        lessons = {q["title"]: q for q in manifest("quest_content")["quests"]
                   if q["chapter"] == "Replication"}
        self.assertEqual(lessons[delivery]["depends"], "A Very Expensive Clod")
        self.assertEqual(lessons[delivery]["reward"]["item"], "minecraft:sea_lantern")
        self.assertEqual(lessons[delivery]["reward"]["count"], 16)
        body = lessons[delivery]["description"]
        steps = ["Set aside", "twelve Earth", "Order six sand once", "while matter is reserved",
                 "six glass", "sixteen plain glass panes", "Empty Mine and Works",
                 "Transporter whitelist", "all sixteen reach Works"]
        offsets = [body.index(step) for step in steps]
        self.assertEqual(offsets, sorted(offsets))

    def test_window_repair_has_two_suppliers_and_a_direct_path_past_side_trips(self):
        _, text, points, native, guides = self.maps["Advanced"]
        names = self.titles
        start = "Map Out Your Infrastructure"
        choice = "Two Ways to Make More"
        repair = "A World You Can Rebuild"
        entry, = [q for q in points if names[q] == start]
        self.assertIn(f'autofocus_id: "{entry}"', text)
        self.assertFalse(native)
        edges = {(names[a], names[b]) for a, b in guides}
        self.assertTrue({
            (start, "One Stack, One Destination"), (start, choice), (choice, repair),
            (choice, "A Copy Needs an Original"), (choice, "A Price in Twelve Parts"),
            (repair, "Teach the Table"), (repair, "A Factory With an Off Switch"),
        } <= edges)
        finale, = [q for q in manifest("quest_content")["quests"]
                   if q["chapter"] == "Advanced" and q["title"] == repair]
        self.assertEqual(finale["criterion"]["type"], "checkmark")
        self.assertEqual(finale["reward"]["item"], "minecraft:lantern")
        self.assertLess(finale["description"].index("Count all sixteen at Works"),
                        finale["description"].index("Fit the missing pane"))

    def test_exchange_checklist_matches_the_live_offering_groups(self):
        data = ROOT / "kubejs/data/tmm"
        recipe = json.loads((data / "recipe/ritual/equivalent_exchange.json").read_text())
        checklist = next(q["description"] for q in manifest("quest_content")["quests"]
                         if q["title"] == "A Price in Twelve Parts")
        self.assertIn("Binding Rituals", checklist)
        offerings = re.findall(r"^(\d+)\. (.+) · (.+)$", checklist, re.M)
        examples = {
            "Nether Star": "minecraft:nether_star", "Gaia Spirit": "botania:life_essence",
            "Abyssal Egg": "cataclysm:abyssal_egg", "Ignitium Ingot": "cataclysm:ignitium_ingot",
            "Cursium Ingot": "cataclysm:cursium_ingot", "Moon Queen trophy": "theaurorian:trophy_moon_queen",
            "Malignant Lead": "malum:malignant_lead", "Eternal Stella": "forbidden_arcanus:eternal_stella",
            "Demon Heart": "witchery:demon_heart", "Hellforged Block": "neovitae:hellforged_block",
            "Ebony Psimetal": "psi:ebony_psimetal", "Replicator Enclosure": "replication:replicator_enclosure",
        }
        self.assertEqual({label for _, _, label in offerings}, set(examples))
        self.assertEqual(len(offerings), 12)
        choices = []
        for i, ((n, group, label), item) in enumerate(zip(offerings, recipe["ingredients"], strict=True), 1):
            self.assertEqual(int(n), i)
            path = "ritual_of_equivalent_exchange/" + group.lower().replace(" ", "_")
            self.assertEqual(item, {"tag": "tmm:" + path})
            choices.append(json.loads((data / "tags/item" / (path + ".json")).read_text())["values"])
            self.assertIn(examples[label], choices[-1])
        # The rehearsal replaces Gaia with a second Primordial trophy.
        rehearsal = {examples[label] for _, _, label in offerings} - {"botania:life_essence"}
        rehearsal.add("draconicevolution:dragon_heart")
        self.assertEqual([i for i, group in enumerate(choices) if not rehearsal.intersection(group)], [1])
        self.assertEqual(len(rehearsal.intersection(choices[0])), 2)

    def test_exchange_proof_is_separate_from_possession_and_withdrawal(self):
        import hashlib

        chapter, text, points, _, guides = self.maps["ProjectE"]
        self.assertIn(f'autofocus_id: "{chapter["overview_quest_id"]}"', text)
        ids = {self.titles[q]: q for q in points}
        event = ids["When the Last Bowl Empties"]
        pickup = ids["The Marid’s Bargain"]
        self.assertIn((event, pickup), guides)
        self.assertFalse(self.parents[event])
        self.assertFalse(self.parents[pickup])
        self.assertIn('type: "item"', self.blocks[pickup])
        self.assertIn('advancement: "tmm:quests/equivalent_exchange"', self.blocks[event])
        path = "kubejs/data/tmm/advancement/quests/equivalent_exchange.json"
        source = (ROOT / path).read_bytes()
        self.assertIn(f'file = "{path}"\nhash = "{hashlib.sha256(source).hexdigest()}"',
                      (ROOT / "index.toml").read_text())
        self.assertEqual(json.loads(source), {"criteria": {"finish_exchange": {
            "trigger": "occultism:ritual",
            "conditions": {"ritual_id": "tmm:ritual/equivalent_exchange", "ritual_factory_id": "occultism:craft"},
        }}})
        trial = ids["Carry Your Knowledge"]
        self.assertIn('type: "checkmark"', self.blocks[trial])
        self.assertEqual(self.parents[trial], [ids["Teach the Table"]])
        self.assertIn((trial, ids["A World You Can Rebuild"]), guides)

    def test_projecte_gifts_do_not_supply_dust_or_exceed_the_ring_set(self):
        gifts = [q["reward"] for q in manifest("quest_content_resolved")["quests"] if q["chapter"] == "ProjectE"]
        self.assertFalse(any("covalence_dust" in gift["item"] for gift in gifts))
        # Six originals, four for Arcana, one for Void, one for leggings and two for boots.
        self.assertEqual(sum(g["count"] for g in gifts if g["item"] == "projecte:iron_band"), 6 + 4 + 1 + 1 + 2)

    def test_ring_choice_links_both_ways_without_another_offer(self):
        rows = [q for q in manifest("quest_content_resolved")["quests"]
                if q["chapter"] == "Enigmatic Legacy+"]
        hard = "544DE11900000001"
        choice = next(q["quest_id"] for q in rows if q["title"] == "An Offer You May Refuse")
        self.assertIn((hard, choice), self.maps["Information"][4])
        self.assertIn((choice, hard), self.maps["Enigmatic Legacy+"][4])
        self.assertFalse(self.parents[choice])
        for row in rows:
            self.assertNotIn(hard, self.parents[row["quest_id"]])
            self.assertNotEqual(row["reward"].get("item"), "enigmaticlegacyplus:cursed_ring")

    def test_library_and_return_are_open_to_readers_who_decline(self):
        _, _, points, _, guides = self.maps["Enigmatic Legacy+"]
        ids = {self.titles[q]: q for q in points}
        bag = ids["A Library in Twelve Slots"]
        self.assertFalse(self.parents[bag])
        self.assertIn((ids["Two Distant Skies"], bag), guides)
        self.assertIn('advancement: "enigmaticlegacyplus:main/antique_bag_filled"', self.blocks[bag])
        self.assertIn('id: "enigmaticlegacyplus:enchantment_transposer"', self.blocks[bag])
        self.assertFalse(self.parents[ids["Prepare for a Return"]])
        self.assertIn((ids["Six Different Answers"], ids["Prepare for a Return"]), guides)
        panes = [q for q in manifest("quest_content_resolved")["quests"]
                 if q["chapter"] == "Enigmatic Legacy+"
                 and q["reward"].get("item") == "enigmaticlegacyplus:astral_glass_pane"]
        self.assertCountEqual([q["reward"]["count"] for q in panes], [4, 6] * 5 + [4])
        for path in (("Seven Places", "Every Stone Has a Price", "Resonance"),
                     ("Two Distant Skies", "Metal From the End", "Six Different Answers"),
                     ("An Offer You May Refuse", "Two Hearts, Two Purposes",
                      "The Weight of Time", "A Way Back")):
            for start, end in pairwise(path):
                self.assertIn((ids[start], ids[end]), guides)
                self.assertFalse(self.parents[ids[end]], end)
        self.assertEqual(self.parents[ids["Seven Places"]], [ids["Reconstruct a Treasure"]])
        self.assertEqual(self.parents[ids["What the Cube Cost"]], [ids["Six Different Answers"]])

    def test_three_professions_are_a_readable_plan_in_order(self):
        name = "Paths and Transformations"
        _, text, points, _, guides = self.maps[name]
        ids = {self.titles[q]: q for q in points}
        self.assertIn(f'autofocus_id: "{ids["Where Your Experience Goes"]}"', text)
        for path in (("Check Path Compatibility", "Multiclassing", "Dedicated Human",
                      "The Monk Path", "Scholar", "The Hunter Path", "Hunter Brewing"),
                     ("The Monk Path", "Unlimited Monk"),
                     ("Scholar", "Comparative Magic", "What the Grass Conceals"),
                     ("Scholar", "Install an Enchanting Table"),
                     ("The Hunter Path", "Build a Brewing Stand")):
            for a, b in pairwise(path):
                self.assertIn((ids[a], ids[b]), guides)
        for row in manifest("quest_content_resolved")["quests"]:
            if row["chapter"] == name:
                self.assertEqual(row["criterion"], {"type": "checkmark"})
                self.assertTrue(row["optional"])
                self.assertNotIn('type: "command"', self.blocks[row["quest_id"]])

    def test_paths_hand_off_to_rite_and_recovery_instructions(self):
        _, _, _, _, guides = self.maps["Paths and Transformations"]
        links = {(self.titles[a], self.titles[b]) for a, b in guides}
        for edge in [("Newbie and Normie", "Graduation"), ("Rōnin", "First Brew: Beer"),
                     ("Becoming a Vampire", "A Guest Named Elle"),
                     ("Becoming a Werewolf", "A Different Moon"),
                     ("Lichdom: Forbidden Magic", "A Vessel With a Name"),
                     ("Lichdom: Goety", "Your Soul Has an Address")]:
            self.assertIn(edge, links)
        lessons = {q["title"]: q["description"] for q in manifest("quest_content")["quests"]
                   if q["chapter"] == "Paths and Transformations"}
        for title, clue in [("The Monk Path", "Deep Breath"), ("The Hunter Path", "No free profession slot"),
                            ("Scholar", "Brushings"), ("Scholar", "Purification"),
                            ("Unlimited Monk", "before finishing Classic")]:
            self.assertIn(clue, lessons[title])

    def test_iron_school_and_expedition_shortcuts(self):
        name = "Iron's Spells 'n Spellbooks"
        _, _, points, _, guides = self.maps[name]
        ids = {self.titles[q]: q for q in points}
        for start, end in (("Let the Ink Set", "A First Cast"),
                           ("A First Cast", "I Saw That Spark"),
                           ("Five Empty Pages", "The Road to Mithril"),
                           ("The Road to Mithril", "One Heirloom at a Time"),
                           ("A Bargain for Ink", "A Name in Blue"),
                           ("Below the Last Stair", "Wait for the Silence"),
                           ("Where the Ash Settles", "The Last Answer")):
            self.assertIn((ids[start], ids[end]), guides)
        for title in ("A First Cast", "The Road to Mithril", "A Bargain for Ink",
                      "Below the Last Stair", "Wait for the Silence", "The Last Answer"):
            self.assertFalse(self.parents[ids[title]])
        self.assertIn('advancement: "irons_spellbooks:irons_spellbooks/spell_book_equip"',
                      self.blocks[ids["A Place Against Your Heart"]])
        self.assertIn('advancement: "irons_spellbooks:irons_spellbooks/enter_catacombs"',
                      self.blocks[ids["Below the Last Stair"]])
        for row in manifest("quest_content_resolved")["quests"]:
            if row["chapter"] == name:
                self.assertFalse(row["reward"]["item"].endswith("_ink"), row["title"])

    def test_iron_actions_have_distinct_targets(self):
        base = ROOT / "kubejs/data/tmm/advancement/quests"
        ids = {title: qid for qid, title in self.titles.items()}

        def check(title, key, trigger):
            self.assertIn(f'advancement: "tmm:quests/iron_{key}"', self.blocks[ids[title]])
            spec = json.loads((base / f"iron_{key}.json").read_text(encoding="utf-8"))
            self.assertEqual(set(spec), {"criteria"})
            criterion, = spec["criteria"].values()
            self.assertEqual(criterion["trigger"], "minecraft:" + trigger)
            return criterion["conditions"]

        self.assertEqual(check("I Saw That Spark", "firebolt", "player_hurt_entity"),
                         {"damage": {"blocked": False, "taken": {"min": 0.001}, "type": {
                             "direct_entity": {"type": "irons_spellbooks:firebolt"}}}})
        for title, boss in (("Wait for the Silence", "dead_king"), ("The Last Answer", "fire_boss")):
            self.assertEqual(check(title, boss, "player_killed_entity"),
                             {"entity": {"type": "irons_spellbooks:" + boss}})
        for title, recipe in (("The Weight of Four", "mithril_ingot_from_scrap"),
                              ("A Shorter Wait", "cooldown_ring"),
                              ("A Page That Reads You", "eldritch_manuscript")):
            self.assertEqual(check(title, recipe, "recipe_crafted"),
                             {"recipe_id": "irons_spellbooks:" + recipe})
        self.assertEqual(check("The Door on the Inside", "pocket_dimension", "changed_dimension"),
                         {"to": "irons_spellbooks:pocket_dimension"})
        for title, site in (("A Light Above the Trees", "pyromancer_tower"),
                            ("Silk Under the Snow", "ice_spider_den"),
                            ("Where the Ash Settles", "citadel")):
            player, = check(title, site, "location")["player"]
            self.assertEqual(player["entity"], "this")
            self.assertEqual(player["predicate"]["location"], {"structures": "irons_spellbooks:" + site})

    def test_iron_boot_recipes_are_alternatives(self):
        path = ROOT / "kubejs/data/tmm/advancement/quests/iron_school_boots.json"
        data = json.loads(path.read_text(encoding="utf-8"))
        alternatives, = data["requirements"]
        self.assertCountEqual(alternatives, list(data["criteria"]))
        expected = {f"irons_spellbooks:{school}_boots_{method}"
                    for school in ("archevoker", "cryomancer", "cultist", "electromancer",
                                   "plagued", "priest", "pyromancer", "shadowwalker")
                    for method in ("crafting", "smithing")}
        self.assertEqual({v["conditions"]["recipe_id"] for v in data["criteria"].values()}, expected)
        self.assertEqual({v["trigger"] for v in data["criteria"].values()}, {"minecraft:recipe_crafted"})

    def test_scriptor_reading_precedes_observation(self):
        _, text, points, native, guides = self.maps["Scriptor Magicae"]
        ids = {self.titles[q]: q for q in points}
        for start, end in (("A Desk for Two", "The Village Linguist"),
                           ("The Village Linguist", "The First Word Back"),
                           ("A Book in an Unknown Hand", "Read It Before You Say It"),
                           ("The First Word Back", "Try a First Spell or Ritual"),
                           ("The Night Shift", "Smelt Without Fuel: Scriptor Lectern")):
            self.assertIn((ids[start], ids[end]), guides)
        read = ids["Read It Before You Say It"]
        cast = ids["The First Word Back"]
        self.assertIn((read, cast), native)
        self.assertEqual(self.parents[cast], [read])
        self.assertIn('type: "checkmark"', self.blocks[cast])
        self.assertFalse(self.parents[read])
        self.assertFalse(self.parents[ids["The Village Linguist"]])
        self.assertIn('advancement: "scriptor:tome"', self.blocks[ids["A Book in an Unknown Hand"]])
        self.assertEqual(text.count('image: "#62C4F0"'), len(guides))
        self.assertEqual(text.count('image: "'), len(guides) + 1)

    def test_scriptor_books_are_not_scraps_and_scrolls_are_not_blanks(self):
        base = ROOT / "kubejs/data/tmm/advancement/quests"
        ids = {title: qid for qid, title in self.titles.items()}
        for title, key, item in (("Read It Before You Say It", "readable", "#scriptor:readable_spellbooks"),
                                 ("A Single Reading", "written_scroll", "scriptor:spell_scroll")):
            self.assertIn(f'advancement: "tmm:quests/scriptor_{key}"', self.blocks[ids[title]])
            data = json.loads((base / f"scriptor_{key}.json").read_text(encoding="utf-8"))
            self.assertEqual(data, {"criteria": {key: {"trigger": "minecraft:inventory_changed",
                                                       "conditions": {"items": [{"items": item}]}}}})
        rows = {row["title"]: row for row in manifest("quest_content_resolved")["quests"]
                if row["chapter"] == "Scriptor Magicae"}
        self.assertEqual(rows["One Good Turn"]["criterion"]["id"], "scriptor:unwritten_scroll")
        for tier, title in enumerate(("A Shelf of Tricks", "An Archivist at Sea",
                                      "The Stacks Below", "A Library Across the Void"), start=1):
            self.assertEqual(rows[title]["criterion"]["id"], f"scriptor:tier_{tier}")
        self.assertEqual({name: row["reward"]["count"] for name, row in rows.items()
                          if row["reward"]["item"] == "scriptor:ethereal_fig"},
                         {"The Words We Lost": 1, "In Your Own Hand": 3})
        self.assertEqual(rows["A Place for Every Word"]["reward"]["item"], "scriptor:player_tag")

    def test_twilight_personal_progress_and_team_routes(self):
        _, _, points, _, guides = self.maps["The Twilight Forest"]
        ids = {self.titles[q]: q for q in points}
        for start, end in (("Ink in the Leaves", "Before the Chest Fades"),
                           ("Ink in the Leaves", "The Courtyard"),
                           ("A Head for the Door", "The Dark Forest Route"),
                           ("Mind the Floor", "Back Underground"),
                           ("Past the Last Thorn", "The Castle Keeper"),
                           ("A Tool for the End of the World", "A Very Clean Cut")):
            self.assertIn((ids[start], ids[end]), guides)
        self.assertFalse(self.parents[ids["The Courtyard"]])
        self.assertIn('advancement: "twilightforest:progress_merge", criterion: ""',
                      self.blocks[ids["Three Roads Meet"]])
        self.assertIn('advancement: "twilightforest:giants"', self.blocks[ids["The Miner in the Clouds"]])
        self.assertIn('type: "item", item: { id: "twilightforest:giant_pickaxe"',
                      self.blocks[ids["Mind the Floor"]])
        self.assertIn('consume_items: false', self.blocks[ids["Mind the Floor"]])
        self.assertIn('advancement: "twilight_forest_final_boss:no_stone_left_unturned"',
                      self.blocks[ids["A Tool for the End of the World"]])
        self.assertIn('type: "checkmark"', self.blocks[ids["A Very Clean Cut"]])
        self.assertEqual({self.titles[pid] for pid in self.parents[ids["Three Roads Meet"]]},
                         {"Count the Heads", "A Trap in the Tower", "Above the Glacier"})

    def test_herbalbrews_directions_and_first_serving(self):
        rows = manifest("quest_content_resolved")["quests"]
        tea = {r["title"]: r for r in rows if r["chapter"] == "Alcohol is Magic"}
        start = tea["Tea at the Market"]["quest_id"]
        for book, source in [("Food & Cooking", "Find the Seed Market"),
                             ("Tips & Tricks", "AppleSkin: Know When to Eat")]:
            _, text, _, _, guides = self.maps[book]
            self.assertIn(f'linked_quest: "{start}"', text)
            self.assertIn((source, start), [(self.titles[a], b) for a, b in guides])
        _, _, _, _, guides = self.maps["Alcohol is Magic"]
        route = ["Tea at the Market", "The First Green Leaf", "A Block for the Drying Yard",
                 "Nine Leaves to Dry", "An Empty Stove", "Watch the Two Gauges",
                 "Green Tea on the Counter", "A Proper Cup"]
        self.assertTrue(set(pairwise(route)) <= {(self.titles[a], self.titles[b]) for a, b in guides})
        self.assertTrue(all(not self.parents[tea[t]["quest_id"]] for t in route))
        for title, item, count in [("Nine Leaves to Dry", "glass_bottle", 4),
                                   ("Watch the Two Gauges", "blaze_powder", 2)]:
            reward = tea[title]["reward"]
            self.assertEqual((reward["item"], reward["count"]), ("minecraft:" + item, count))
        kettle = tea["An Iron Tea Kettle"]
        self.assertEqual(kettle["quest_id"], "544DE00500270001")
        self.assertEqual(kettle["criterion"]["id"], "herbalbrews:tea_kettle")
        self.assertEqual(tea["Watch the Two Gauges"]["criterion"]["id"],
                         "herbalbrews:main/place_tea_kettle")
        self.assertEqual(tea["Green Tea on the Counter"]["criterion"]["id"], "herbalbrews:green_tea")

    def test_herbalbrews_drinking_is_separate_from_possession(self):
        rows = manifest("quest_content_resolved")["quests"]
        book = {r["title"]: r for r in rows if r["chapter"] == "Alcohol is Magic"}
        for title, item in [("A Proper Cup", "green_tea"), ("Ten Seconds of Rooibos", "rooibos_tea")]:
            goal = "quests/herbalbrews_" + item
            path = ROOT / "kubejs/data/tmm/advancement" / (goal + ".json")
            self.assertEqual(json.loads(path.read_text(encoding="utf-8")), {
                "criteria": {"drink": {"trigger": "minecraft:consume_item",
                                      "conditions": {"item": {"items": ["herbalbrews:" + item]}}}}
            })
            self.assertIn(f'advancement: "tmm:{goal}", criterion: ""', self.blocks[book[title]["quest_id"]])
        for title, goal in [("A Menu of Nine", "craft_everything"), ("Seven at Once", "all_effects"),
                            ("Three Potions in One Pocket", "get_a_flask")]:
            self.assertEqual(book[title]["criterion"]["id"], "herbalbrews:main/" + goal)

    def test_pastel_first_craft_and_focus_reveal_different_things(self):
        _, _, points, native, guides = self.maps["Pastel"]
        ids = {self.titles[q]: q for q in points}
        routes = {(self.titles[a], self.titles[b]) for a, b in guides}
        start = ["The First Three Colors", "Leave the Top Clear", "A Little Weight Behind It",
                 "A Brush Made of Wool", "Yellow Between the Hills", "Three Across the Top",
                 "The Three-Color Stand", "One Tool for the Road"]
        self.assertTrue(set(pairwise(start)) <= routes)
        self.assertTrue({("Leave the Top Clear", "Collect Amethyst"),
                         ("A Little Weight Behind It", "Bring an Anvil"),
                         ("A Brush Made of Wool", "Light in a Familiar Wall"),
                         ("Light in a Familiar Wall", "When Green Lets Go")} <= routes)
        # Shimmerstone and Fading are accessible before a CMY upgrade.
        self.assertIn((ids["A Brush Made of Wool"], ids["When Green Lets Go"]), native)
        self.assertNotIn((ids["The Three-Color Stand"], ids["When Green Lets Go"]), native)
        for title, goal in [("Leave the Top Clear", "place_pedestal"),
                            ("A Brush Made of Wool", "craft_using_pedestal"),
                            ("Yellow Between the Hills", "collect_all_basic_shards"),
                            ("Three Across the Top", "craft_cmy_pedestal"),
                            ("The Three-Color Stand", "build_basic_pedestal_structure"),
                            ("Light in a Familiar Wall", "collect_shimmerstone")]:
            self.assertIn(f'advancement: "pastel:{goal}", criterion: ""', self.blocks[ids[title]])
            self.assertFalse(self.parents[ids[title]])

    def test_pastel_working_focus_requires_a_multitool_craft(self):
        _, _, points, _, _ = self.maps["Pastel"]
        qid = next(q for q in points if self.titles[q] == "One Tool for the Road")
        self.assertIn('advancement: "tmm:quests/pastel_multitool", criterion: ""', self.blocks[qid])
        path = ROOT / "kubejs/data/tmm/advancement/quests/pastel_multitool.json"
        self.assertEqual(json.loads(path.read_text(encoding="utf-8")), {
            "criteria": {"craft": {"trigger": "pastel:crafted_with_pedestal",
                                   "conditions": {"item": {"items": "pastel:multitool"}}}}
        })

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
