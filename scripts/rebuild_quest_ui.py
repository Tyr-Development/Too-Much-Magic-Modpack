#!/usr/bin/env python3
"""Normalize the 1.21.1 FTB Quests book: translations, descriptions and readable layouts.

FTB Quests 2101.x reads user-visible quest text from:
  config/ftbquests/quests/lang/en_us.snbt
NOT the 'title'/'description' fields embedded in chapter data.
This script is intentionally idempotent and never changes any quest, task or reward ID.
"""
from __future__ import annotations

import hashlib
import json
import re
from pathlib import Path

# Direct CLI and importlib-based test loading both use the same serializer.
try:
    from scripts.quest_text import dump_quest_text_list, quote_quest_text, validate_quest_locale
except ModuleNotFoundError as exc:
    if exc.name != "scripts":
        raise
    from quest_text import dump_quest_text_list, quote_quest_text, validate_quest_locale

try:
    from scripts.build_friendship_quest import load as load_friendship, render as render_friendship
except ModuleNotFoundError as exc:
    if exc.name != "scripts":
        raise
    from build_friendship_quest import load as load_friendship, render as render_friendship

ROOT = Path(__file__).resolve().parents[1]
QUESTDIR = ROOT / "config/ftbquests/quests"
SPEC = json.loads((ROOT / "manifest/quest_chapters.json").read_text(encoding="utf-8"))
AUTHOR = json.loads((ROOT / "manifest/quest_content.json").read_text(encoding="utf-8"))
RESOLVED = json.loads((ROOT / "manifest/quest_content_resolved.json").read_text(encoding="utf-8"))
BY_AUTHOR = {(q["chapter"], q["title"]): q for q in AUTHOR["quests"]}
MAGIC = json.loads((ROOT / "manifest/magic_walkthroughs.json").read_text(encoding="utf-8"))
BY_ID = {q["quest_id"]: q for q in RESOLVED["quests"]}
BLOCK = re.compile(r'\n\t\t\{\n\t\t\tid: "[0-9A-F]{16}".*?\n\t\t\}', flags=re.S)
INLINE_TITLE = re.compile(r'\n\t\t\ttitle: "(?:\\.|[^"\\])*"')
ROOT_TITLE = re.compile(r'\n\ttitle: "(?:\\.|[^"\\])*"')
ROOT_SUBTITLE = re.compile(r'\n\tsubtitle: "(?:\\.|[^"\\])*"')


def q(s: str) -> str:
    return quote_quest_text(s)


def layout() -> dict[str, dict[str, tuple[int, int]]]:
    result: dict[str, dict[str, tuple[int, int]]] = {}

    def put(ch: str, title: str, x: int, y: int) -> None:
        if title in result.setdefault(ch, {}):
            raise ValueError(f"Duplicate layout title {ch} / {title}")
        result[ch][title] = (x, y)

    # Both skips are roots. Lines show access to the shared reward page only.
    # The lower magic branch and the Vanilla material milestones are independent.
    put("Information", "Welcome to Too Much Magic", -12, -6)
    put("Information", "Magic Instead \u2022 EMI", -8, -6)
    put("Information", "Being a Newbie", -4, -6)
    put("Information", "Choose Your Destiny", 0, -6)
    put("Information", "Making Money", -12, -2)
    put("Information", "The Magic Market", -8, -2)
    put("Information", "Bounty Boards", -4, -2)
    put("Information", "Curious Purchases", 0, -2)
    put("Information", "Your First Bag", -12, 2)
    put("Information", "Playing Together", -8, 2)
    put("Information", "A Dangerous World", -4, 2)
    put("Information", "Food and Physiology", 0, 2)
    put("Information", "Put me in Coach!", 6, -4)
    put("Information", "I'm ready to play!", 6, 0)
    put("Information", "Graduation", 11, -2)
    put("Information", "Claim Your Starter Supplies", -12, -11)
    put("Information", "Rest Easy", -8, -11)
    put("Information", "Choose Your Magic Controls", -4, -11)
    put("Information", "Pick Your First Magic", -12, 7)
    put("Information", "Find an Everyday Magical Shortcut", -8, 7)
    put("Information", "Try a First Spell or Ritual", -4, 7)
    put("Information", "The Rest of the Pack Is Yours", 0, 7)
    put("Information", "Take Your Magic Into the World", -8, 11)
    put("Vanilla", "Punch a Tree", -12, 0)
    put("Vanilla", "Make a Crafting Table", -8, 0)
    put("Vanilla", "Wooden Materials", -12, -5)
    put("Vanilla", "Gather Stone", -4, 0)
    put("Vanilla", "Stone Materials", -8, -5)
    put("Vanilla", "A Place for Your Things", -8, 5)
    put("Vanilla", "Light the Furnace", 0, 5)
    put("Vanilla", "Find Your First Iron", 0, 0)
    put("Vanilla", "Iron Materials", 0, -5)
    put("Vanilla", "A Little Protection", 4, 0)
    put("Vanilla", "Begin a Library", -4, 5)
    put("Vanilla", "Build a Bookshelf", -4, 9)
    put("Vanilla", "Diamond", 5, -5)

    # The remaining tips are independent references.
    tips = [
        ("Tips & Tricks Index", 0, 0),
        ("Identify Blocks with Jade", -16, -10),
        ("Sort Your Inventory", -20, 6),
        ("Use Crafting Tweaks", -16, 6),
        ("Search the Controls Screen", 12, -10),
        ("Gather Your Guidebooks", -12, -10),
        ("Claim Your Base", 12, 6),
        ("Understand Lootr Chests", 16, 6),
        ("Plan for Death", 20, 6),
        ("Search Biomes", 24, 6),
        ("Resolve Recipe Conflicts", -12, 6),
        ("Understand Character Growth", -12, 19),
        ("Zoom and Overlay Controls", 16, -10),
        ("Smelt Without Fuel: Scriptor Lectern", -4, 19),
        ("Double Raw Ore: Occultism or Mahou?", 0, 19),
        ("Need Early Flight? Compare Brooms", 4, 19),
        ("Vengeance Pickaxe: Fortune with a Price", 8, 19),
        ("Comforts: Sleep Away from Home", 12, 10),
        ("AppleSkin: Know When to Eat", -20, -6),
        ("Where Do Ores and Villager Trades Come From?", -16, -6),
        ("Read Enchantments and Detailed Tooltips", -12, -6),
        ("Quiet the World with Extreme Sound Muffler", 20, -10),
        ("Use KeySets and KeyBind Bundles", 12, -6),
        ("TrashSlot: Delete Only What You Mean To", -16, 10),
        ("Harvest with Ease", 16, 10),
        ("TreeChop and Leaves Be Gone", 20, 10),
        ("What Does Smart Keep Inventory Protect?", 24, 10),
        ("Prefab: A Head Start on Housing", 28, 10),
        ("Browse Better Advancements", -8, -6),
        ("Keep Controls Across Updates", 16, -6),
    ]
    for title, x, y in tips:
        put("Tips & Tricks", title, x, y)

    food = [
        ("Food & Fishing Index", 0, 0),
        ("Start with Seeds", 0, 4),
        ("Prepare a Field", 3, 4),
        ("Bring in the Wheat", 6, 4),
        ("A Patch of Sugar Cane", 0, 8),
        ("Pam's HarvestCraft: Starfruit", 3, 8),
        ("Find the Seed Market", 6, 8),
        ("Raise a Chicken Dinner", 0, 12),
        ("Gather Eggs", 3, 12),
        ("Fresh Milk", 6, 12),
        ("Light a Campfire", 9, 12),
        ("Pam's HarvestCraft: Fried Chicken", 12, 12),
        ("Farmer's Delight: Cutting Board", 9, 4),
        ("Farmer's Delight: Cooking Pot", 12, 4),
        ("Cooking for Blockheads: Cooking Table", 15, 4),
        ("Cooking for Blockheads: Oven", 18, 4),
        ("Ready Your Fishing Rod", 0, 17),
        ("Catch a Cod", 3, 17),
        ("Catch a Salmon", 3, 21),
        ("Aquaculture: Iron Rod", 6, 17),
        ("Aquaculture: Gold Rod", 9, 17),
        ("Aquaculture: Neptunium Rod", 12, 17),
    ]
    for title, x, y in food:
        put("Food & Fishing", title, x, y)

    alcohol = [
        ("Welcome to the Magic of Alcohol", 0, 0),
        ("Read the Brewer's In-Game Reference", 3, 0),
        ("Build a Keg", 6, 0),
        ("Make Your Serving Tankards", 9, 0),
        ("Prime the Keg and Read Its Temperature", 12, 0),
        ("First Brew: Beer", 15, 0),
        ("A Honey Mead Batch", 15, 4),
        ("A Keg Makes Food, Too", 15, 8),
        ("Transfer a Full Keg", 18, 4),
        ("Cocktails Delight: Learn the Two Workflows", 3, 6),
        ("Ferment White Rum", 6, 6),
        ("Mix a Drink and Check Its Side Effects", 9, 6),
        ("The Piña Colada Ingredient Puzzle", 12, 6),
        ("Find Coconuts and Palm Wood", 3, 12),
        ("Construct a Palm Bar", 6, 12),
        ("Build a Mini Fridge for Ice", 9, 12),
        ("Serve a Coconut Cocktail", 12, 12),
        ("Place, Sip, and Compare Effects", 15, 12),
        ("Open the Beach Bungalow", 18, 12),
    ]
    for title, x, y in alcohol:
        put("Alcohol is Magic", title, x, y)

    basic = [
        ("Chapter Overview", 0, 0),
        ("Choose a Magical Tradition", 3, 0),
        ("Secure Some Copper", 0, 4),
        ("Prospect for Gold", 3, 4),
        ("Learn to Recognize Lapis", 6, 4),
        ("Collect Amethyst", 9, 4),
        ("Bring a Water Bucket", 12, 4),
        ("Defend Yourself", 0, 8),
        ("Reach the Nether for Ingredients", 6, 8),
        ("Gather Ender Pearls", 9, 8),
    ]
    for title, x, y in basic:
        put("Basic Progression", title, x, y)
    suffix = ["I — First Trade", "II — Regular Buyer", "III — Packed Shipment", "IV — Industrial Exchange"]
    for row, commodity in enumerate(("Copper", "Emeralds", "Diamonds", "Iron")):
        for col, tier in enumerate(suffix):
            put("Basic Progression", f"Sell {commodity} {tier}", 3 * col, 14 + row * 4)

    advanced = [
        "Chapter Overview", "Map Out Your Infrastructure", "Install an Enchanting Table",
        "Bring an Anvil", "Build a Brewing Stand", "Build a Portal Reserve",
        "Keep an Ender Chest", "Recover Ancient Debris Products", "Construct a Lodestone",
        "Prepare a Protected Ritual Chamber",
    ]
    adv_coords = [
        (0, 0), (3, 0), (0, 4), (3, 4), (6, 4), (9, 4),
        (0, 8), (3, 8), (6, 8), (9, 12),
    ]
    for title, xy in zip(advanced, adv_coords, strict=True):
        put("Advanced Progression", title, *xy)

    road = [
        "Roadmap: Read Before the Endgame", "Roadmap: The End and Draconic Materials",
        "Roadmap: Cataclysm Boss Resources", "Roadmap: Occultism's Final Miner",
        "Roadmap: Chaos Guardian as the Gate", "Roadmap: What Unlocks Afterwards",
    ]
    put("Endgame Roadmap", "Chapter Overview", 0, 0)
    for i, title in enumerate(road):
        put("Endgame Roadmap", title, (i % 3) * 4, 4 + (i // 3) * 4)

    skills = [
        "Read the Two Skill Systems", "Open the Skill Interface", "Understand Attributes",
        "Experiment with Improvable Skills", "Inspect Cooldown and Casting Perks",
        "Plan for Practical Attribute Caps", "Choose One Specialization",
    ]
    put("Skills & Factions", "Chapter Overview", 0, 0)
    for i, title in enumerate(skills):
        put("Skills & Factions", title, *((6, 12) if title == "Choose One Specialization" else ((i % 3) * 4, 4 + (i // 3) * 4)))

    # Ownership and compact positions for the consolidated orientation guides.
    put("Skills & Factions", "The Monk Path", 0, 16)
    put("Skills & Factions", "The Hunter Path", 8, 16)
    put("Skills & Factions", "The Gilded Path", 8, 20)
    put("Skills & Factions", "Becoming a Vampire", 4, 16)
    put("Skills & Factions", "Becoming a Werewolf", 0, 20)
    put("Skills & Factions", "Becoming a Dragon", 12, 16)
    put("Skills & Factions", "Lichdom: Forbidden Magic", 4, 20)
    put("Skills & Factions", "Lichdom: Goety", 12, 20)
    put("Skills & Factions", "The Archlich", 4, 24)
    put("Skills & Factions", "The Dracolich", 8, 24)
    put("Artifacts", "Relics: Learn Your Relic", 4, 0)
    put("Artifacts", "Reliquified Artifacts", 8, 0)
    put("ProjectE", "ProjectE Energy Converters", 4, 0)
    put("Artifacts", "Chapter Overview", 0, 0)
    put("ProjectE", "Chapter Overview", 0, 0)

    tech = "A Sufficiently Advanced Magic"
    put(tech, "Chapter Overview", 0, 0)
    put(tech, "Tech Overview: Energy Without a Tech Pack", 4, 0)
    energy = [
        "Craft a Draconic Generator", "Craft the Draconic Energy Core",
        "Prepare Energy Core Stabilizers", "Build Input and Output Pylons",
        "Activate the Draconic Power Bank", "Route FE with a Crystal",
    ]
    for title, xy in zip(energy, [(0, 4), (3, 4), (6, 4), (9, 4), (9, 8), (6, 8)], strict=True):
        put(tech, title, *xy)
    reactor = [
        "Regulate Power with a Flux Gate", "Acquire the Draconic Reactor Core",
        "Four Reactor Stabilizers", "Build the Reactor Energy Injector",
        "Plan Safe Reactor Containment", "Operate a Draconic Reactor Safely",
    ]
    for title, xy in zip(reactor, [(0, 14), (3, 14), (6, 14), (9, 14), (9, 18), (6, 18)], strict=True):
        put(tech, title, *xy)
    # The Ars pilot owns its full layout and keeps the current Alcohol chapter intact.
    ars_rows = [row for row in RESOLVED["quests"] if row["chapter"] == "Ars Nouveau"]
    ars_source = (ROOT / "manifest/quest_drafts/runtime/ars_nouveau_runtime.json" if len(ars_rows) == 82 else ROOT / "manifest/ars_quest_pilot.json")
    for row in json.loads(ars_source.read_text(encoding="utf-8"))["quests"]:
        put("Ars Nouveau", row["title"], *row["position"])
    # Theurgy pilot positions are first-class source; never flatten its branching graph.
    for node in json.loads((ROOT / "manifest/theurgy_quest_pilot.json").read_text(encoding="utf-8"))["quests"]:
        put("Theurgy", node["title"], *node["position"])
    companion, _, _ = load_friendship()
    for node in companion["quests"]:
        put(companion["chapter"], node["title"], *node["position"])
    for row in AUTHOR["quests"]:
        if row["chapter"] in MAGIC or row["chapter"] == "Scriptor Magicae":
            put(row["chapter"], row["title"], *row["position"])
    return result


SUBTITLE = {
    "Scriptor Magicae": "Recover a language, write a spell and put it to work.",
    "Friendship is Magic": "Unicorn Academy - a guide to bonded magic",
    "Theurgy": "Hermetica, alchemical vessels, Niter, Reformation, and mercurial logistics.",
    **{name: spec["subtitle"] for name, spec in MAGIC.items()},
    "ProjectE": "EMC, Project Expansion and ProjectE Energy Converters.",
    "Artifacts": "Artifacts, Relics and Reliquified Artifacts: equipment, abilities and progression.",
    "Information": "Getting Started • Supplies above, first magic below. Two optional checkmarks on the right end Newbie mode.",
    "Vanilla": "Optional survival tutorial • Find one diamond to qualify for Graduation in Information.",
    "Tips & Tricks": "Guides, controls, crafting, survival comfort and useful magical shortcuts.",
    "Food & Fishing": "Farming, fishing, food preparation and modular kitchens.",
    "Alcohol is Magic": "Fermentation, cocktails, tropical bars and beverage effects.",
    "Basic Progression": "Shared resources and tools, plus separate player commodity-selling contracts.",
    "Advanced Progression": "Enchanting, brewing, storage, ritual space and exploration supplies.",
    "Endgame Roadmap": "Read-only late-game map; actual boss objectives live in other chapters.",
    "Skills & Factions": "Universal Core Magic and Improvable Skills; choose one specialization, with explicit combination exceptions.",
    "A Sufficiently Advanced Magic": "Draconic generation, energy storage, FE crystals, reactor safety and future approved technology.",
}


def find_array_end(s: str, start: int) -> int:
    depth = 0
    quote = False
    escaped = False
    for i in range(start, len(s)):
        char = s[i]
        if quote:
            if escaped:
                escaped = False
            elif char == "\\":
                escaped = True
            elif char == '"':
                quote = False
            continue
        if char == '"':
            quote = True
        elif char == "[":
            depth += 1
        elif char == "]":
            depth -= 1
            if depth == 0:
                return i
    raise ValueError("Unclosed description array")


def rewrite_quest_block(block: str, id_to_chapter: dict, positions: dict) -> tuple[str, str, tuple[int, int], bool]:
    m = re.search(r'\n\t\t\tid: "([0-9A-F]{16})"', block)
    if m is None:
        raise ValueError(f"Quest has no valid ID: {block[:120]!r}")
    qid = m.group(1)
    chapter = id_to_chapter[qid]
    ledger = BY_ID.get(qid)
    if ledger is not None:
        title = ledger["title"]
        item = BY_AUTHOR.get((chapter, title))
        if item is None or not isinstance(item.get("description"), str):
            raise ValueError(f"Missing authored quest description: {chapter} / {title}")
        description = item["description"].split("\n\n") if chapter in MAGIC or chapter in {"Information", "Vanilla", "Friendship is Magic", "Scriptor Magicae"} else [item["description"]]
    else:
        title = "Chapter Overview"
        description = [
            f"An introduction to {chapter} in Too Much Magic.",
            "This chapter's full questline is still being written. This optional overview does not unlock or gate any other chapter.",
        ]
    if any(not x or x.strip() == "undefined" for x in description):
        raise ValueError(f"Broken localized description: {chapter} / {title}")
    if ledger is not None and "coin" in ledger.get("reward", {}):
        expected = f'command: "qshop currency give {{p}} coins {ledger["reward"]["coin"]}", permission_level: 2, team_reward: false'
        if expected not in block or 'type: "qshop:money"' in block or 'type: "questshop:coins"' in block:
            raise ValueError(f"Unsupported coin reward ABI on {chapter} / {title}: use native command reward")
    start = block.find("\n\t\t\tdescription:")
    if start >= 0:
        open_bracket = block.find("[", start)
        if open_bracket < 0:
            raise ValueError(f"Unbracketed description {qid}")
        end_bracket = find_array_end(block, open_bracket)
        block = block[:start] + block[end_bracket + 1:]
    block = INLINE_TITLE.sub("", block)
    if "\n\t\t\tdescription:" in block or "\n\t\t\ttitle:" in block:
        raise ValueError(f"Old inline translation survived for {qid}")
    if chapter in positions:
        if title not in positions[chapter]:
            raise ValueError(f"No tested layout entry for {chapter} / {title}")
        xy = positions[chapter][title]
    else:
        xy = (0, 0)
    precision = 2 if chapter == "Ars Nouveau" and len([q for q in RESOLVED["quests"] if q["chapter"] == chapter]) == 82 else 1
    block, nx = re.subn(r"\n\t\t\tx: -?[\d.]+d", f"\n\t\t\tx: {xy[0]:.{precision}f}d", block, count=1)
    block, ny = re.subn(r"\n\t\t\ty: -?[\d.]+d", f"\n\t\t\ty: {xy[1]:.{precision}f}d", block, count=1)
    if nx != 1 or ny != 1:
        raise ValueError(f"Missing FTB quest position for {qid}")
    if title in {"Chapter Overview", "Welcome to Too Much Magic", "The Rest of the Pack Is Yours"} and "\n\t\t\tsize:" not in block:
        block = block.replace("\n\t\t\ttasks:", "\n\t\t\tsize: 1.5d\n\t\t\ttasks:", 1)
    loc = f"\tquest.{qid}.title: {q(title)}\n\tquest.{qid}.quest_desc: {dump_quest_text_list(description)}"
    return block, loc, xy, ledger is not None


def update_packwiz(changed: dict[Path, str]) -> None:
    index_path = ROOT / "index.toml"
    index = index_path.read_text(encoding="utf-8")
    for path in sorted(changed):
        key = path.relative_to(ROOT).as_posix()
        value = hashlib.sha256(changed[path].encode("utf-8")).hexdigest()
        regex = re.compile(r'(file = "' + re.escape(key) + r'"\nhash = ")[0-9a-f]+(")')
        if regex.search(index):
            index = regex.sub(lambda m: m.group(1) + value + m.group(2), index, count=1)
        elif key.endswith("/lang/en_us.snbt") or key in {"config/ftbquests/quests/chapters/alcohol_is_magic.snbt", "config/ftbquests/quests/chapters/friendship_is_magic.snbt"}:
            index += f'\n[[files]]\nfile = "{key}"\nhash = "{value}"\n'
        else:
            raise ValueError(f"Packwiz omitted existing config file: {key}")
    index_path.write_text(index, encoding="utf-8")
    pack_path = ROOT / "pack.toml"
    pack = pack_path.read_text(encoding="utf-8")
    # Preserve the caller's pack version; rebuilding quest translations must not downgrade it.
    new_hash = hashlib.sha256(index.encode("utf-8")).hexdigest()
    pack, n = re.subn(
        r'(\[index\]\nfile = "index.toml"\nhash-format = "sha256"\nhash = ")[0-9a-f]+(")',
        lambda m: m.group(1) + new_hash + m.group(2), pack, count=1)
    if n != 1:
        raise ValueError("pack.toml index pointer not found")
    pack_path.write_text(pack, encoding="utf-8")


def main() -> None:
    companion, companion_ids, companion_meta = load_friendship()
    positions = layout()
    changes: dict[Path, str] = {}
    all_quest_translations: list[str] = []
    contents = []
    seen = set()
    locs = {}
    intro_count = 0
    for chapter in SPEC["chapters"]:
        chapter_path = QUESTDIR / "chapters" / chapter["filename"]
        original = (render_friendship(companion, companion_ids, companion_meta)
                    if chapter["name"] == companion["chapter"] else chapter_path.read_text(encoding="utf-8"))
        # Positioned images can have IDs too. Only quest blocks have localized lessons.
        matches = list(BLOCK.finditer(original, original.index("\n\tquests: [")))
        if not matches:
            raise ValueError(f"No quest objects in {chapter['name']}")
        translations = []
        replacements = []
        occupied = {}
        for match in matches:
            old = match.group()
            m = re.search(r'\n\t\t\tid: "([0-9A-F]{16})"', old)
            if m is None or m.group(1) in seen:
                raise ValueError(f"Duplicate/broken quest ID in {chapter['name']}")
            qid = m.group(1)
            seen.add(qid)
            locs[qid] = chapter["name"]
            new, loc, xy, is_authored = rewrite_quest_block(
                old, {qid: chapter["name"]}, positions)
            key = tuple(xy)
            if key in occupied:
                raise ValueError(f"Overlapping quest layout in {chapter['name']}: {occupied[key]} and {qid}")
            occupied[key] = qid
            translations.append(loc)
            replacements.append((old, new))
            contents.append({"quest_id": qid, "chapter": chapter["name"],
                             "position": [xy[0], xy[1]], "authored": is_authored})
            intro_count += is_authored
        for old, new in replacements:
            if old not in original:
                raise ValueError(f"Cannot replace quest in {chapter['name']}")
            original = original.replace(old, new, 1)
        original = ROOT_TITLE.sub("", ROOT_SUBTITLE.sub("", original))
        if re.search(r'\n\t\t\t(?:description|title):|\n\t(?:title|subtitle):', original):
            raise ValueError(f"Old ignored title field left in {chapter_path.name}")
        if "undefined" in original:
            raise ValueError(f"Invalid undefined value left in {chapter_path.name}")
        changes[chapter_path] = original
        all_quest_translations.extend(translations)

    ars_count = sum(q["chapter"] == "Ars Nouveau" for q in RESOLVED["quests"])
    if ars_count not in (49, 82):
        raise ValueError(f"Unexpected Ars chapter count {ars_count}")
    # Each unauthored chapter contributes one overview. The validator pins roster counts.
    expected_authored = len(RESOLVED["quests"])
    expected = expected_authored + sum(c["overview_quest_id"] not in BY_ID for c in SPEC["chapters"])
    if len(seen) != expected or intro_count != expected_authored:
        raise ValueError(f"Expected {expected} objects / {expected_authored} authored, got {len(seen)} / {intro_count}")
    chapter_translations = []
    group_translations = []
    for chapter in SPEC["chapters"]:
        chapter_translations.append(f'\tchapter.{chapter["chapter_id"]}.title: {q(chapter["name"])}')
        subtitle = SUBTITLE.get(chapter["name"], f"Explore {chapter['name']}; more quests are being authored.")
        chapter_translations.append(
            f'\tchapter.{chapter["chapter_id"]}.chapter_subtitle: {dump_quest_text_list([subtitle])}')
    for group in SPEC["groups"]:
        group_translations.append(f'\tchapter_group.{group["id"]}.title: {q(group["name"])}')
    # Custom task titles must be emitted into the FTB localization table.
    task_translations = ['\ttask.544D4D1200000001.title: "Any Log or Stem"']
    task_translations += [f'\ttask.{companion_ids["quests"][n["key"]]["task_id"]}.title: {q(n["task_label"])}' for n in companion["quests"]]
    task_translations += [
        '\ttask.544D801000400000.title: "Any Plank"',
        '\ttask.544D801000600000.title: "One Stone Tool Material"',
        '\treward.544D709000100001.title: "Graduate to Normie"',
        '\treward.544D702001500002.title: "Akashic Tome and Two Steaks"',
        '\treward.544D820500000005.title: "16 Coins for a Bundle Scroll"',
        '\treward.544D820600000001.title: "Choose a Sleeping Bag"',
        '\treward_table.544D820600000002.title: "Choose a Sleeping Bag"',
    ]
    for label_id in ("544D820500000009", "544D82050000000A"):
        task_translations.append(f'\treward.{label_id}.title: {q("Confirm for Myself")}')
    for i, color in enumerate("white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black".split(), 1):
        label = color.replace("_", " ").title() + " Sleeping Bag"
        task_translations.append(f'\treward.544D8207{i:08X}.title: {q(label)}')
    housing = json.loads((ROOT / "manifest/starter_home_choices.json").read_text(encoding="utf-8"))
    # The reward is a native selector. Keep the short in-world names intact.
    def house_title(entry):
        return entry["title"] + (" · " + entry["focus"] if entry.get("focus") else "")

    housing_translations = [
        f'\treward_table.{housing["table_id"]}.title: {q(housing["title"])}',
        f'\treward.{housing["reward_id"]}.title: {q(housing["title"])}',
        *[f'\treward.{entry["id"]}.title: {q(house_title(entry))}' for entry in housing["choices"]],
    ]
    changes[QUESTDIR / "lang/en_us.snbt"] = "{\n" + "\n".join(group_translations + chapter_translations + all_quest_translations + task_translations + housing_translations) + "\n}\n"

    validate_quest_locale(changes[QUESTDIR / "lang/en_us.snbt"])

    for path, content in changes.items():
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content, encoding="utf-8")
    update_packwiz({path: value for path, value in changes.items() if path.is_relative_to(QUESTDIR)})

    ledger = {
        "schema_version": 1,
        "source": "scripts/rebuild_quest_ui.py",
        "source_of_titles": "manifest/quest_content.json and manifest/quest_content_resolved.json",
        "notes": "Stable signed IDs and authored quest positions. Client rendering pending.",
        "quest_count": len(contents),
        "chapters": len(SPEC["chapters"]),
        "positions": contents,
    }
    (ROOT / "manifest/quest_layouts.json").write_text(
        json.dumps(ledger, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"PASS: generated one FTB Quests en_us.snbt for {len(SPEC['chapters'])} chapters; {len(seen)} named quests, {intro_count} authored")
    print("PASS: quest, task and reward IDs preserved; inline title/description/undefined removed")
    print("PASS: new chapter layouts, five labeled groups, packwiz hash chain updated")


if __name__ == "__main__":
    main()
