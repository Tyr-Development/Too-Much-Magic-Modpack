"""Type-A contract for the Information and Vanilla onboarding (no Minecraft boot)."""
from __future__ import annotations

import hashlib
import importlib.util
import json
import math
from pathlib import Path
import re
import tomllib
import unittest

from scripts.quest_text import dump_quest_text_list, quote_quest_text

ROOT = Path(__file__).resolve().parents[1]
CHAPTER = ROOT / "config/ftbquests/quests/chapters/intro.snbt"
LANG = ROOT / "config/ftbquests/quests/lang/en_us.snbt"
FIRST_MAGIC = "Pick Your First Magic"
SKIPS = {"Put me in Coach!": "coach", "I'm ready to play!": "ready"}
CHAPTERS = {"Information": CHAPTER, "Vanilla": CHAPTER.with_name("vanilla.snbt")}

def load(path: str) -> dict:
    return json.loads((ROOT / path).read_text(encoding="utf-8"))

def orient(a, b, c):
    return ((b[0]-a[0])*(c[1]-a[1])-(b[1]-a[1])*(c[0]-a[0]))

def crosses(a,b,c,d):
    return orient(a,b,c)*orient(a,b,d)<-1e-7 and orient(c,d,a)*orient(c,d,b)<-1e-7

def distance_to_segment(p, a, b):
    dx,dy=b[0]-a[0],b[1]-a[1]
    k=max(0.,min(1.,((p[0]-a[0])*dx+(p[1]-a[1])*dy)/(dx*dx+dy*dy)))
    return math.hypot(p[0]-a[0]-k*dx,p[1]-a[1]-k*dy)

def segment_hits_rect(a,b,x,y,w,h):
    """Liang-Barsky clipping detects art-panel/arrow overlaps."""
    dx,dy=b[0]-a[0],b[1]-a[1]
    lo,hi=0.,1.
    for p,q in ((-dx,a[0]-(x-w/2)), (dx,(x+w/2)-a[0]),
                (-dy,a[1]-(y-h/2)), (dy,(y+h/2)-a[1])):
        if abs(p)<1e-12:
            if q<0: return False
            continue
        z=q/p
        if p<0: lo=max(lo,z)
        else: hi=min(hi,z)
        if lo>hi: return False
    return True

class GettingStartedA(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.authored=[x for x in load("manifest/quest_content.json")["quests"]
                      if x["chapter"] in CHAPTERS]
        cls.resolved=[x for x in load("manifest/quest_content_resolved.json")["quests"]
                      if x["chapter"] in CHAPTERS]
        cls.by_title={x["title"]:x for x in cls.resolved}
        cls.authored_by_title={x["title"]:x for x in cls.authored}
        cls.text="\n".join(path.read_text(encoding="utf-8") for path in CHAPTERS.values())
        cls.blocks={}
        for match in re.finditer(r'\n\t\t\{\n\t\t\tid: "([0-9A-F]{16})"[\s\S]*?\n\t\t\}',cls.text):
            cls.blocks[match.group(1)]=match.group(0)
        cls.layout=load("manifest/quest_layouts.json")
        cls.positions={x["quest_id"]:tuple(x["position"]) for x in cls.layout["positions"]
                       if x["chapter"] in CHAPTERS}

    def test_stable_quest_ids_tasks_rewards_and_no_duplicate_starter_items(self):
        self.assertEqual(len(self.authored),len(self.resolved))
        self.assertEqual(len(self.resolved),len(self.blocks))
        self.assertEqual(len(self.resolved),len(self.positions))
        self.assertEqual(len(self.resolved),57)
        self.assertEqual(len({x["quest_id"] for x in self.resolved}),57)
        self.assertEqual(len({x["task_id"] for x in self.resolved}),57)
        self.assertEqual(self.by_title["Welcome to Too Much Magic"]["quest_id"],
                         "544D301000100001")
        self.assertEqual(self.by_title[FIRST_MAGIC]["quest_id"],
                         "544D501000D00000")
        self.assertEqual(self.by_title["Graduation"]["quest_id"],
                         "544D309000100001")
        for q in self.resolved:
            b=self.blocks[q["quest_id"]]
            for key in ("task_id","xp_reward_id"):
                self.assertIn(q[key],b)
            if "item_reward_id" in q:self.assertIn(q["item_reward_id"],b)
            self.assertIn(f'xp: {q["reward"]["xp"]}',b)
            self.assertEqual(q["optional"],self.authored_by_title[q["title"]]["optional"])
        welcome=self.blocks[self.by_title["Welcome to Too Much Magic"]["quest_id"]]
        self.assertIn("enigmaticlegacyplus:unwitnessed_amulet",welcome)
        self.assertNotIn("enigmaticlegacyplus:cursed_ring",welcome)
        self.assertNotIn('item: { id: "akashictome:tome"',self.text)
        self.assertNotIn("minecraft:cooked_beef",self.text)
        self.assertNotIn("comforts:sleeping_bag_white",self.text)
        self.assertIn('team_reward: false',self.blocks[self.by_title["Graduation"]["quest_id"]])

    def test_end_entry_carries_the_original_bottle_receipt(self):
        # The player UUID and reward ID survive a move between quests. The
        # former bricks now fund tactics, never an early stack of End blocks.
        entry = self.by_title["The Far Side of the Pool"]
        tactics = self.by_title["When She Lands"]
        self.assertEqual(entry["criterion"], {"type": "advancement", "id": "minecraft:story/enter_the_end"})
        self.assertIsNone(entry["depends"])
        self.assertEqual(tactics["criterion"], {"type": "checkmark"})
        for row, receipt, item, count in (
                (entry, "544DE001000E0004", "minecraft:glass_bottle", 4),
                (tactics, "544DE001000D0004", "minecraft:carved_pumpkin", 1)):
            self.assertEqual(row["item_reward_id"], receipt)
            self.assertEqual((row["reward"]["item"], row["reward"]["count"]), (item, count))
            self.assertEqual(self.text.count(f'id: "{receipt}"'), 1)
            self.assertIn(f'{{ id: "{receipt}", type: "item", item: {{ id: "{item}", count: 1 }}, '
                          f'count: {count}, team_reward: false }}', self.blocks[row["quest_id"]])
        self.assertNotIn('item: { id: "minecraft:dragon_breath"', self.text)

    def test_first_login_points_to_a_personal_claim_and_keeps_receipts(self):
        login = (ROOT/"kubejs/data/tmm/function/rewards/starter_first_login.mcfunction").read_text()
        [message] = [json.loads(line.removeprefix("tellraw @s ")) for line in login.splitlines()
                     if line.startswith("tellraw @s ")]
        self.assertIn("key.inventory", [part.get("keybind") for part in message])
        self.assertIn("Quests → Welcome! → Information → Claim Your Starter Supplies",
                      "".join(part.get("text", "") for part in message))
        self.assertIn('autofocus_id: "544D301000100001"', CHAPTER.read_text())
        for title, receipt, item, count in (
                ("Welcome to Too Much Magic", "544D701000100002", "enigmaticlegacyplus:unwitnessed_amulet", 1),
                ("Choose Your Magic Controls", "544D701000110001", "minecraft:ladder", 3),
                ("Magic Instead • EMI", "544D702000200002", "minecraft:charcoal", 2),
                ("Hard Mode • Seven Curses", "544D701000100003", "enigmaticlegacyplus:cursed_ring", 1)):
            row = self.by_title[title]
            self.assertEqual(row["item_reward_id"], receipt)
            self.assertEqual(row["reward"], {"xp": 5, "item": item, "count": count})
            self.assertEqual(self.text.count(f'id: "{receipt}"'), 1)
            reward = next(line for line in self.blocks[row["quest_id"]].splitlines() if receipt in line)
            self.assertIn(f'id: "{item}", count: 1 }}, count: {count}, team_reward: false', reward)

    def test_readable_warning_personal_offer_and_no_required_curse(self):
        title = "Hard Mode • Seven Curses"
        hard = self.by_title[title]
        self.assertEqual(hard["quest_id"], "544DE11900000001")
        self.assertEqual(hard["xp_reward_id"], "544DE11900000003")
        block = self.blocks[hard["quest_id"]]
        self.assertIn('type: "checkmark"', block)
        self.assertNotIn("dependencies:", block)
        self.assertEqual(block.count("team_reward: false, exclude_from_claim_all: true"), 2)
        self.assertFalse(any(q.get("depends") == title for q in self.resolved))
        for page in ("Welcome to Too Much Magic", title):
            warning = self.authored_by_title[page]["description"]
            for word in ("Worthy", "Newbie", "15 minutes", "45 hours", "Proof of Dimness"):
                self.assertIn(word, warning)
        self.assertIn("Soul Crystal", self.authored_by_title[title]["description"])

    def test_start_anywhere_and_keep_diamond_independent(self):
        for title in [FIRST_MAGIC, "Claim Your Starter Supplies", "Rest Easy", "Your First Bag",
                      "Wooden Materials", "Stone Materials", "Iron Materials", "Diamond"]:
            self.assertIsNone(self.by_title[title]["depends"],title)
        self.assertEqual(self.by_title["Diamond"]["quest_id"],"544D504001400000")
        self.assertTrue(all(q["optional"] for q in self.resolved))
        result = "Try a First Spell or Ritual"
        self.assertEqual(self.by_title[result]["depends"], FIRST_MAGIC)
        for title in ("Find an Everyday Magical Shortcut", "Take Your Magic Into the World",
                      "The Rest of the Pack Is Yours"):
            self.assertEqual(self.by_title[title]["depends"], result, title)
        for title,criterion in [("Wooden Materials","item_tag(minecraft:planks)"),
                                ("Stone Materials","item_tag(minecraft:stone_tool_materials)"),
                                ("Iron Materials","minecraft:story/smelt_iron"),
                                ("Diamond","minecraft:story/mine_diamond")]:
            block=self.blocks[self.by_title[title]["quest_id"]]
            self.assertIn(criterion,block)
            if "item_tag" in criterion:
                self.assertIn("consume_items: false",block)
        bag=self.blocks[self.by_title["Your First Bag"]["quest_id"]]
        self.assertIn('544D701000200003', bag)
        self.assertIn('ars_elemental:curio_bag', bag)
        self.assertIn('qshop currency give {p} coins 16', bag)
        self.assertEqual(self.text.count('item: { id: "ars_elemental:curio_bag"'),1)

    def test_two_personal_confirmations_neither_gated_nor_bulk_claimed(self):
        script=(ROOT/"kubejs/server_scripts/intro_skip.js").read_text()
        for title,criterion in SKIPS.items():
            quest=self.by_title[title]
            self.assertIsNone(quest["depends"])
            block=self.blocks[quest["quest_id"]]
            self.assertIn('type: "checkmark"',block)
            self.assertIn('skip',self.authored_by_title[title]["description"].lower())
            self.assertIn("FTBQuestsEvents.completed('" + quest["quest_id"] + "', tmmConfirmSkip)",script)
            command=next(line for line in block.splitlines() if 'type: "command"' in line)
            self.assertIn("advancement grant @s only tmm:tutorial_skip "+criterion,command)
            self.assertIn('team_reward: false, exclude_from_claim_all: true',command)
            self.assertIn('tags: ["tmm_skip"]',command)
        skip=load("kubejs/data/tmm/advancement/tutorial_skip.json")
        self.assertEqual(skip["requirements"],[["coach"],["ready"]])
        self.assertEqual(skip["criteria"],{key:{"trigger":"minecraft:impossible"} for key in SKIPS.values()})
        self.assertEqual(skip["rewards"],{"function":"tmm:rewards/tutorial_skip"})
        cmd=(ROOT/"kubejs/data/tmm/function/rewards/tutorial_skip.mcfunction").read_text()
        self.assertEqual([l for l in cmd.splitlines() if l and not l.startswith("#")],
                         ["tmmnewbie admin graduate @s"])
        grad=self.blocks[self.by_title["Graduation"]["quest_id"]]
        self.assertIn('dependency_requirement: "one_completed"',grad)
        self.assertIn('dependencies: ["544D820100000009", "544D82010000000A", "544D504001400000"]',grad)
        self.assertIn('tmmnewbie admin graduate {p}", permission_level: 2, team_reward: false, exclude_from_claim_all: true',grad)

    def test_ftb_dependencies_icons_positions_and_localizations(self):
        loc=LANG.read_text(encoding="utf-8")
        for q in self.resolved:
            b=self.blocks[q["quest_id"]]
            p=q["depends"]
            if p:
                pid=self.by_title[p]["quest_id"]
                self.assertIn('dependencies: ["'+pid+'"]',b)
            elif q["title"]!="Graduation":
                self.assertNotIn("dependencies:",b)
            xy=self.positions[q["quest_id"]]
            self.assertIn(f"x: {xy[0]:.1f}d",b)
            self.assertIn(f"y: {xy[1]:.1f}d",b)
            a=self.authored_by_title[q["title"]]
            self.assertIn('quest.'+q["quest_id"]+'.title: '+quote_quest_text(q["title"]),loc)
            self.assertIn('quest.'+q["quest_id"]+'.quest_desc: '+
                          dump_quest_text_list(a["description"].split("\n\n")),loc)
        self.assertIn('shape: "hexagon"',self.blocks[self.by_title[FIRST_MAGIC]["quest_id"]])
        self.assertIn('shape: "octagon"',self.blocks[self.by_title["Graduation"]["quest_id"]])
        src=importlib.util.spec_from_file_location("build_quest_ui",ROOT/"scripts/rebuild_quest_ui.py")
        self.assertIsNotNone(src)
        gen=importlib.util.module_from_spec(src)
        src.loader.exec_module(gen)
        for chapter in CHAPTERS:
            wanted=gen.layout()[chapter]
            self.assertEqual({q["title"]:self.positions[q["quest_id"]] for q in self.resolved
                              if q["chapter"]==chapter},{k:tuple(v) for k,v in wanted.items()})

    def test_no_visual_crossings_node_strikes_or_decorative_overlaps(self):
        for chapter,path in CHAPTERS.items():
            with self.subTest(chapter=chapter):
                self.check_geometry(chapter,path.read_text())

    def check_geometry(self,chapter,text):
        quests=[q for q in self.resolved if q["chapter"]==chapter]
        p={q["title"]:self.positions[q["quest_id"]] for q in quests}
        edges=[(q["depends"],q["title"]) for q in quests if q["depends"]]
        if chapter=="Information":
            edges.extend((skip,"Graduation") for skip in SKIPS)
        # Straight connector lines must not cross or run through unrelated icons.
        for i,(a,b) in enumerate(edges):
            start,end=p[a],p[b]
            self.assertLessEqual(math.dist(start,end),13.0,(a,b))
            for k,xy in p.items():
                if k not in (a,b):
                    self.assertGreaterEqual(distance_to_segment(xy,start,end),1.6,(a,b,k))
            for c,d in edges[i+1:]:
                if len({a,b,c,d})==4:
                    self.assertFalse(crosses(start,end,p[c],p[d]),(a,b,c,d))
        for i,(k,xy) in enumerate(p.items()):
            for k2,xy2 in list(p.items())[i+1:]:
                self.assertGreaterEqual(math.dist(xy,xy2),3.2,(k,k2))
        artwork=re.findall(r'image: "([^"]+)", x: (-?[\d.]+)d, y: (-?[\d.]+)d, width: ([\d.]+)d, height: ([\d.]+)d',text)
        self.assertEqual(len(artwork),4 if chapter=="Information" else 3)
        for img,x,y,w,h in artwork:
            self.assertTrue(img.startswith("minecraft:textures/item/"))
            x,y,w,h=map(float,(x,y,w,h))
            for k,(nx,ny) in p.items():
                self.assertFalse(abs(nx-x)<(w+1.7)/2+0.2 and abs(ny-y)<(h+1.7)/2+0.2,(img,k))
            for a,b in edges:
                self.assertFalse(segment_hits_rect(p[a],p[b],x,y,w,h),(img,a,b))

    def test_packwiz_exact_hashes(self):
        pack=tomllib.loads((ROOT/"pack.toml").read_text(encoding="utf-8"))
        index_bytes=(ROOT/"index.toml").read_bytes()
        self.assertEqual(pack["index"]["hash"],hashlib.sha256(index_bytes).hexdigest())
        ix=tomllib.loads(index_bytes.decode("utf-8"))
        selected={row["file"]:row["hash"] for row in ix["files"]}
        for path in ("config/ftbquests/quests/chapters/intro.snbt",
                     "config/ftbquests/quests/chapters/vanilla.snbt",
                     "kubejs/data/tmm/advancement/tutorial_skip.json",
                     "kubejs/data/tmm/function/rewards/tutorial_skip.mcfunction",
                     "kubejs/server_scripts/intro_skip.js",
                     "kubejs/startup_scripts/intro_graduation.js",
                     "config/ftbquests/quests/lang/en_us.snbt"):
            self.assertEqual(selected[path],hashlib.sha256((ROOT/path).read_bytes()).hexdigest())

if __name__=="__main__":
    unittest.main()
