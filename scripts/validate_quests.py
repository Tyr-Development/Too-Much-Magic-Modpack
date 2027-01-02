#!/usr/bin/env python3
"""Static validation for TMM FTB Quests, including reward and objective contracts."""
from __future__ import annotations

import json
import re
import sys
from pathlib import Path

# Direct CLI and importlib-based test loading both use the same serializer.
try:
    from scripts import quest_gifts
    from scripts.quest_routes import project_guides, without_guides
    from scripts.quest_text import quote_quest_text, validate_quest_locale, self_test as check_quest_text_escaping
except ModuleNotFoundError as exc:
    if exc.name != "scripts":
        raise
    import quest_gifts
    from quest_routes import project_guides, without_guides
    from quest_text import quote_quest_text, validate_quest_locale, self_test as check_quest_text_escaping

try:
    from scripts.build_friendship_quest import check as check_friendship
except ModuleNotFoundError as exc:
    if exc.name != "scripts":
        raise
    from build_friendship_quest import check as check_friendship

try:
    from scripts.verify_ftb_filter_pin import validate_ftb_filter_pin
except ModuleNotFoundError as exc:
    if exc.name != "scripts":
        raise
    from verify_ftb_filter_pin import validate_ftb_filter_pin

ROOT = Path(__file__).resolve().parents[1]
QUESTS = ROOT / "config" / "ftbquests" / "quests"
EXPECTED = {
    "Welcome!": 3, "Progression": 3, "So Much Room For Activities!": 7,
    "Major Magic Mods": 23, "Substantial Magic": 18,
    "Dimensions and Exploration": 14, "Challenges": 7,
}
ID_RE = re.compile(r"^[0-9A-F]{16}$")


def ensure(ok: bool, message: str) -> None:
    if not ok:
        raise ValueError(message)


def scan_snbt(text: str, filename: str) -> None:
    """Basic balanced-string/brace scan. Game runtime is still authoritative."""
    pairs = {"]": "[", "}": "{"}
    stack: list[str] = []
    in_string = False
    escaped = False
    for char in text:
        if in_string:
            if escaped:
                escaped = False
            elif char == "\\":
                escaped = True
            elif char == '"':
                in_string = False
            continue
        if char == '"':
            in_string = True
        elif char in "[{":
            stack.append(char)
        elif char in "]}":
            ensure(bool(stack) and stack.pop() == pairs[char], f"Malformed delimiters in {filename}")
    ensure(not in_string and not stack, f"Unclosed quote/delimiter in {filename}")


def quest_blocks(text: str, filename: str) -> list[str]:
    """Extract top-level quest compounds from the quests array, ignoring nested NBT."""
    m = re.search(r'\bquests:\s*\[', text)
    ensure(m is not None, f"Missing quests list in {filename}")
    i = m.end()
    nesting = 1
    braces = 0
    quoted = False
    escaped = False
    current = None
    out: list[str] = []
    while i < len(text):
        ch = text[i]
        if quoted:
            if escaped:
                escaped = False
            elif ch == "\\":
                escaped = True
            elif ch == '"':
                quoted = False
            i += 1
            continue
        if ch == '"':
            quoted = True
        elif ch == "[":
            nesting += 1
        elif ch == "]":
            nesting -= 1
            if nesting == 0:
                ensure(braces == 0, f"Unfinished quest compound in {filename}")
                return out
        elif ch == "{":
            if nesting == 1 and braces == 0:
                current = i
            braces += 1
        elif ch == "}":
            braces -= 1
            ensure(braces >= 0, f"Unbalanced quest compounds in {filename}")
            if nesting == 1 and braces == 0 and current is not None:
                out.append(text[current:i + 1])
                current = None
        i += 1
    raise ValueError(f"Unterminated quests array: {filename}")


def exclusive_gift_quests(reward_items: list[tuple[str, str, int]]) -> set[str]:
    """Count a quest once if any of its fixed items belongs to it alone."""
    owners: dict[str, set[str]] = {}
    for qid, item_id, _ in reward_items:
        owners.setdefault(item_id, set()).add(qid)
    return {qid for quests in owners.values() if len(quests) == 1 for qid in quests}


def is_starter_material(item_id: str) -> bool:
    """Common vanilla members of the three starter tags. Modded tags need loaded checks."""
    if not item_id.startswith("minecraft:"):
        return False
    name = item_id.removeprefix("minecraft:")
    return (name in {"cobblestone", "cobbled_deepslate", "blackstone", "bamboo_block",
                     "stripped_bamboo_block", "crimson_stem", "warped_stem",
                     "stripped_crimson_stem", "stripped_warped_stem"}
            or name.endswith(("_planks", "_log", "_wood", "_hyphae")))


def check_kill(row, block, payouts):
    c, key = row["criterion"], row["quest_id"]
    folder = ROOT / "kubejs/data/tmm/tags/entity_type/hunts"
    expected = []
    if c["type"] == "kill":
        ensure(key not in payouts and row["chapter"] == "Boss Hunter"
               and c == {"type": "kill", "id": "minecraft:wither", "count": 1}, "Unknown hunt")
        expected.append((row["task_id"], c["id"], "", 1))
    else:
        coverage = c["type"] == "coverage"
        family = c["family"] if coverage else c["id"]
        ensure(family in {"zombies", "skeletons", "spiders", "creepers"}, "Unknown hunt family")
        members = json.loads((folder / (family + ".json")).read_text())["values"]
        # Conversion-only Goety hostiles tally, pending survival evidence for mandatory coverage.
        members = [m for m in members if m not in {"goety:hostile_zombie_vindicator", "goety:hostile_skeleton_pillager"}]
        coins = 250 if coverage else {5: 10, 10: 20, 20: 40, 50: 100, 100: 200}[c["count"]]
        ensure(key in payouts and row["reward"]["coin"] == coins, f"Hunt pay drift: {key}")
        if coverage:
            ensure(len(members) == len(set(members)) and members, "Empty or duplicate family list")
            for task_id, member in zip(row["task_ids"], members, strict=True):
                if member.startswith("#"):
                    alias = member.removeprefix("#tmm:hunts/")
                    primary = json.loads((folder / (alias + ".json")).read_text())["values"][0]
                    expected.append((task_id, primary, member[1:], 1))
                else:
                    expected.append((task_id, member, "", 1))
            ensure(c["entities"] == [e[1] for e in expected], f"Incomplete family: {family}")
        else:
            expected.append((row["task_id"], members[0], f"tmm:hunts/{family}", c["count"]))
    tasks = block.split("tasks: [", 1)[1].split("]", 1)[0]
    ensure(tasks.count("type:") == len(expected) and "min_required_tasks" not in block,
           f"All listed types must count on {key}")
    for tid, entity, tag, count in expected:
        selector = f'entityTypeTag: "{tag}", ' if tag else ""
        ensure(f'{{ id: "{tid}", type: "kill", entity: "{entity}", {selector}value: {count}L }}' in tasks,
               f"Wrong kill selector on {key}")


def main() -> None:
    chapters_spec = json.loads((ROOT / "manifest" / "quest_chapters.json").read_text(encoding="utf-8"))
    authored = json.loads((ROOT / "manifest" / "quest_content.json").read_text(encoding="utf-8"))
    resolved = json.loads((ROOT / "manifest" / "quest_content_resolved.json").read_text(encoding="utf-8"))
    authored_by_key = {(q["chapter"], q["title"]): q for q in authored["quests"]}
    resolved_by_id = {q["quest_id"]: q for q in resolved["quests"]}
    route_titles = {qid: row["title"] for qid, row in resolved_by_id.items()}
    ars_rows = [q for q in resolved["quests"] if q["chapter"] == "Ars Nouveau"]
    ensure(len(ars_rows) in (49, 82), "Unexpected Ars chapter size")
    ars_v5 = len(ars_rows) == 82
    ars_delta = len(ars_rows) - 49
    magic = json.loads((ROOT / "manifest/magic_walkthroughs.json").read_text(encoding="utf-8"))
    ensure(set(magic) == {
        "Astral Sorcery", "Botania Revived", "Eidolon: Repraised", "Enchanted: Witchcraft",
        "EvilCraft", "Forbidden & Arcanus", "Goety", "Hex Casting", "Hexerei",
        "Iron's Spells 'n Spellbooks", "Mahou Tsukai", "Malum", "Neo Vitae", "Occultism",
        "Pastel", "Primal Magick", "Psi", "Roots Classic", "Totemic", "Just Another Witchery Remake",
        "Embers Re-Ignited", "Reliquary Reincarnations", "Aura Cascade", "Corail Tombstone", "Thaumaturge",
    }, "Missing Magic walkthrough")
    additional = chapters_spec["walkthroughs"]
    ensure(set(additional) == {
        "Basic", "Advanced",
        "Replication",
        "Draconic Evolution",
        "ProjectE",
        "Feywild",
        "Apotheosis",
        "Artifacts",
        "Enigmatic Legacy+",
        "But I Want to Be a Horse Girl",
        "Disney Princess",
        "Friends Like These",
        "Alex's Caves",
        "The End",
        "The Twilight Forest",
        "The Bumblezone",
        "The Aether",
        "Aquamirae",
        "The Aurorian",
        "Eternal Starlight",
        "Dive Into the Abyss",
        "Voidscape",
        "Storage & Logistics",
        "L_Ender's Cataclysm",
        "Deeper and Darker",
    }, "Walkthrough inventory drift")
    walkthroughs = {**magic, **additional}
    walkthrough_counts = {name: spec["count"] for name, spec in walkthroughs.items()}
    image = "textures/questpics/magic/background.png"
    ensure((ROOT / "kubejs/assets/tmm" / image).read_bytes().startswith(b"\x89PNG\r\n\x1a\n"),
           "Missing walkthrough map artwork")
    scriptor_count = 35
    ars_xp_only = ({"544DB13000230000", "544DB13000410000", "544DB13000490000", "544DB130004E0000"}
                   if ars_v5 else {"544D303000100001"})
    if ars_v5:
        from ars_quest_chapter import check_installed
        check_installed()
    groups = chapters_spec["groups"]
    chapters = chapters_spec["chapters"]
    ensure({g["name"]: g["count"] for g in groups} == EXPECTED, "Wrong group counts")
    ensure([g["name"] for g in groups] == list(EXPECTED) and len(chapters) == sum(EXPECTED.values()), "Chapter inventory mismatch")
    for group in groups:
        members = [c for c in chapters if c["group_id"] == group["id"]]
        ensure(sorted(c["order_index"] for c in members) == list(range(group["count"]))
               and all(c["category"] == group["name"] for c in members), "Group membership drift")
    chapter_counts = {
        **walkthrough_counts, "Information": 25, "Vanilla": 32, "Tips & Tricks": 35,
        "Food & Cooking": 32, "Alcohol is Magic": 47, "Ars Nouveau": 49 + ars_delta,
        "Paths and Transformations": 49, "Scriptor Magicae": scriptor_count, "Theurgy": 20,
        "Friendship is Magic": 21, "A Sufficiently Advanced Magic": 14, "Gateways to Eternity": 10,
        "Monster Hunting": 33, "Dungeons & Ruins": 10, "Inkbound": 18, "Comfy Living": 8,
        "Farming & Gardening": 14, "Gone Fishing": 12,
        **dict.fromkeys(["Master Angler", "The Grand Feast", "The Menagerie", "Boss Hunter",
                         "World Traveller", "Treasure Hunter", "Too Much Magic"], 2),
    }
    ensure(chapter_counts.keys() == {c["name"] for c in chapters}, "Missing authored chapter")
    quest_count = sum(chapter_counts.values())
    from build_theurgy_quest_pilot import check_spec as check_theurgy_spec, render as render_theurgy
    pilot = json.loads((ROOT / "manifest/theurgy_quest_pilot.json").read_text(encoding="utf-8"))
    check_theurgy_spec(pilot)
    expected_theurgy = render_theurgy(pilot)["theurgy.snbt"]
    actual_theurgy = (QUESTS / "chapters" / "theurgy.snbt").read_text(encoding="utf-8")
    ensure(actual_theurgy == expected_theurgy, "Theurgy live chapter differs from reviewed pilot source")
    art_dir = ROOT / "kubejs/assets/tmm/textures/questpics/theurgy"
    if art_dir.exists():
        expected_art = {"title.png", "vessels.png", "niter.png", "reformation.png", "wires.png"}
        actual_art = {f.name for f in art_dir.iterdir() if f.is_file()}
        ensure(actual_art == expected_art, "Incomplete Theurgy client quest art")
        ensure(all((art_dir / name).read_bytes().startswith(b"\x89PNG\r\n\x1a\n") for name in expected_art), "Invalid Theurgy PNG")

    check_friendship()
    scriptor = (QUESTS / "chapters/scriptor_magicae.snbt").read_text(encoding="utf-8")
    background = "textures/questpics/scriptor_magicae/background.png"
    # Clickable route lines are solid fills. Keep the single illustrated background.
    images = re.findall(r'image: "([^"]+)"', scriptor)
    ensure([image for image in images if image != "#62C4F0"] == [f"tmm:{background}"]
           and (ROOT / "kubejs/assets/tmm" / background).read_bytes().startswith(b"\x89PNG\r\n\x1a\n"),
           "Scriptor requires one installed chapter illustration")
    authored_count = sum(chapter_counts.values())
    ensure(len(authored["quests"]) == len(resolved["quests"]) == authored_count, "Unexpected authored quest count")
    ensure([q["title"] for q in authored["quests"]] == [q["title"] for q in resolved["quests"]], "Authored/resolved quest order differs")
    names = {c["name"] for c in chapters}
    ensure({"Information", "Vanilla", "Tips & Tricks", "Food & Cooking"} <= names, "Intro chapter missing")

    grptext = (QUESTS / "chapter_groups.snbt").read_text(encoding="utf-8")
    scan_snbt(grptext, "chapter_groups")
    ensure(re.findall(r'\bid: "([0-9A-F]{16})"', grptext) == [g["id"] for g in groups], "Group order mismatch")
    language_path = QUESTS / "lang" / "en_us.snbt"
    ensure(language_path.is_file(), "FTB Quests 2101.x requires lang/en_us.snbt")
    ensure(not (QUESTS / "lang" / "en_us").exists(), "Legacy split lang/en_us directory is invalid")
    lang_text = language_path.read_text(encoding="utf-8")
    scan_snbt(lang_text, str(language_path))
    check_quest_text_escaping()
    validate_quest_locale(lang_text)
    ensure("undefined" not in lang_text, "Broken English quest translations")
    grouploc = lang_text
    chapterloc = lang_text
    translated_titles = re.findall(r'quest\.([0-9A-F]{16})\.title: ', lang_text)
    translated_desc = re.findall(r'quest\.([0-9A-F]{16})\.quest_desc: \[', lang_text)
    ensure(len(translated_titles) == len(translated_desc) == quest_count,
           f"Expected {quest_count} localized quests, got {len(translated_titles)} titles and {len(translated_desc)} descriptions")
    lang_ids = set(translated_titles)
    ensure(len(lang_ids) == quest_count and lang_ids == set(translated_desc),
           "Missing/duplicate quest locale keys in lang/en_us.snbt")
    for g in groups:
        ensure(f'chapter_group.{g["id"]}.title: {quote_quest_text(g["name"])}' in grouploc, f"Missing group label {g['name']}")
    wanted = {c["filename"] for c in chapters}
    existing = {x.name for x in (QUESTS / "chapters").glob("*.snbt")}
    ensure(wanted == existing, f"Wrong chapter files: extra={existing-wanted} missing={wanted-existing}")

    global_ids: set[str] = {g["id"] for g in groups}
    all_blocks: dict[str, str] = {}
    item_tasks: dict[str, list[tuple[str, int]]] = {}
    advancement_tasks: dict[str, str] = {}
    reward_items: list[tuple[str, str, int]] = []
    hunt_payouts: set[str] = set()
    coin_quests: set[str] = set()
    intentional_sale_ids = {"minecraft:copper_ingot", "minecraft:copper_block", "minecraft:iron_ingot", "minecraft:iron_block", "minecraft:emerald", "minecraft:emerald_block", "minecraft:diamond", "minecraft:diamond_block"}
    skip_commands = {
        "544D820100000009": "advancement grant @s only tmm:tutorial_skip coach",
        "544D82010000000A": "advancement grant @s only tmm:tutorial_skip ready",
    }
    material_tags = {"544D4D1100000001": "minecraft:logs", "544D501000400000": "minecraft:planks",
                     "544D501000600000": "minecraft:stone_tool_materials"}
    for c in chapters:
        path = QUESTS / "chapters" / c["filename"]
        text = path.read_text(encoding="utf-8")
        scan_snbt(text, c["filename"])
        ensure("undefined" not in text, f"Unrendered quest descriptions in {path.name}")
        ensure(not re.search(r'(?m)^\t{3}(?:title|description):', text),
               f"Quest title/description wrongly embedded in data instead of English locale: {path.name}")
        ensure(not re.search(r'(?m)^\t(?:title|subtitle):', text),
               f"Chapter title/subtitle must be localized: {path.name}")
        ensure(f'group: "{c["group_id"]}"' in text, f"Wrong group on {path.name}")
        ensure(f'id: "{c["chapter_id"]}"' in text, f"Wrong chapter ID on {path.name}")
        ensure(f'filename: "{path.stem}"' in text, f"Wrong filename on {path.name}")
        ensure(f'order_index: {c["order_index"]}' in text, f"Wrong chapter index on {path.name}")
        ensure(f'\n\ticon: {{ id: "{c["icon"]}" }}\n' in text, f"Chapter icon drift in {path.name}")
        # Chapter title lives in lang/en_us.snbt, not in the chapter data.
        ensure(f'chapter.{c["chapter_id"]}.title: {quote_quest_text(c["name"])}' in chapterloc,
               f"Wrong English chapter name for {path.name}")
        ensure(f'chapter.{c["chapter_id"]}.chapter_subtitle: [' in chapterloc,
               f"Missing localized chapter subtitle for {path.name}")
        ensure("re-avaritia" not in text and "extended-crafting" not in text, f"Excluded mod referenced: {path.name}")
        for ident in re.findall(r'\bid: "([0-9A-F]{16})"', text):
            ensure(ident not in global_ids, f"Duplicate global chapter/quest/task/reward ID: {ident} in {path.name}")
            global_ids.add(ident)
        ensure(project_guides(text, c, route_titles) == text, f"Guide routes differ on {path.name}")
        blocks = quest_blocks(text, path.name)
        ensure(blocks, f"Empty quest chapter: {path.name}")
        if c["name"] in walkthroughs:
            art = ("textures/questpics/friendship_is_magic/background.png"
                   if c["name"] in {"But I Want to Be a Horse Girl", "Disney Princess", "Friends Like These"}
                   else image)
            ensure(without_guides(text).count("image: ") == 1 and f'image: "tmm:{art}"' in text,
                   f"Expected one walkthrough map in {path.name}")
            subtitle = quote_quest_text(walkthroughs[c["name"]]["subtitle"])
            ensure(f'chapter.{c["chapter_id"]}.chapter_subtitle: [{subtitle}]' in lang_text,
                   f"Walkthrough subtitle drift in {path.name}")
        expected = chapter_counts.get(c["name"], 1)
        ensure(len(blocks) == expected, f"Wrong quest count in {path.name}: got {len(blocks)} expected {expected}")
        coords = set()
        for block in blocks:
            coord = re.search(r'\bx: (-?[0-9.]+)d\s+y: (-?[0-9.]+)d', block)
            ensure(coord is not None, f"Missing quest coordinates in {path.name}")
            point = (float(coord.group(1)), float(coord.group(2)))
            ensure(point not in coords, f"Overlapping quest icons at {point} in {path.name}")
            coords.add(point)
            head = re.match(r'\{\s*id: "([0-9A-F]{16})"', block)
            ensure(head is not None, f"Quest has no primary ID in {path.name}")
            qid = head.group(1)
            ensure(qid in lang_ids, f"Quest missing a locale entry: {qid} in {path.name}")
            record = resolved_by_id.get(qid)
            expected_title = record["title"] if record is not None else "Chapter Overview"
            ensure(f'quest.{qid}.title: {quote_quest_text(expected_title)}' in lang_text,
                   f"Wrong English quest title: {qid} ({expected_title})")
            if record is not None:
                authored_record = authored_by_key.get((c["name"], expected_title))
                ensure(authored_record is not None, f"Missing canonical source text for {qid}")
                icon = authored_record["icon"]
                ensure(f'\n\t\t\ticon: {{ id: "{icon}" }}\n' in block, f"Quest icon drift on {qid}")
                if record["criterion"]["type"] == "item":
                    ensure(icon == record["criterion"]["id"], f"Item task icon differs on {qid}")
                desc = authored_record["description"]
                ensure(isinstance(desc, str) and bool(desc.strip()), f"Empty authoring description for {qid}")
                wanted_desc = f'quest.{qid}.quest_desc: [{quote_quest_text(desc)}]'
                if c["name"] not in {"Theurgy", "Ars Nouveau"}:
                    wanted_desc = f'quest.{qid}.quest_desc: [' + ", ".join(quote_quest_text(x) for x in desc.split("\n\n")) + "]"
                ensure(wanted_desc in lang_text, f"Quest description differs from its authoring source: {qid}")
            ensure(qid not in all_blocks, f"Duplicate quest ID: {qid}")
            all_blocks[qid] = block
            reward_start = block.find("rewards: [")
            task_start = block.find("tasks: [")
            ensure(0 <= reward_start < task_start, f"Missing ordered rewards/tasks on {qid}")
            rewards = block[reward_start:task_start]
            tasks = block[task_start:]
            xp = re.search(r'type: "xp", xp: (\d+)', rewards)
            item_matches = re.findall(r'type: "item", item: \{ id: "([^"]+)", count: 1 \}, count: (\d+)', rewards)
            ensure(len(item_matches) == rewards.count('type: "item"'), f"Unrecognized item reward on {qid}")
            ensure(all(item != "minecraft:experience_bottle" for item, _ in item_matches),
                   f"Use direct XP instead of Bottle o’ Enchanting on {qid}")
            ensure(xp is not None and int(xp.group(1)) > 0, f"Missing positive XP on {qid}")
            # Q Shop's published 1.21.1 FTB reward still risks the void/boolean ABI mismatch.
            # FTB Quests 2101.1.38 expects boolean; use its native command reward
            # to invoke Q Shop's personal-wallet command until the native reward is verified.
            coins = re.search(r'type: "command", command: "qshop currency give \{p\} coins (\d+)", permission_level: 2, team_reward: false', rewards)
            ensure('type: "questshop:coins"' not in rewards and 'type: "qshop:money"' not in rewards, f"Unsafe native shop reward ABI on {qid}")
            ensure(re.search(r'\bteam: true\b', rewards) is None, f"Legacy team key on {qid}; expected team_reward")
            newbie_graduation = qid == "544D309000100001" and (
                'type: "command", command: "tmmnewbie admin graduate {p}", permission_level: 2, team_reward: false' in rewards
                and 'type: "checkmark"' in tasks and c["name"] == "Information"
            )
            starter_kit_claim = (
                qid == "544D502001500000" and c["name"] == "Information"
                and 'type: "command", command: "execute as {p} run function tmm:rewards/starter_kit", permission_level: 2, team_reward: false' in rewards
                and 'type: "checkmark"' in tasks
            )
            skip = qid in skip_commands
            sleep = qid == "544D82010000000B"
            bag = qid == "544D820100000005"
            if skip:
                ensure(c["name"] == "Information" and 'type: "checkmark"' in tasks
                       and "dependencies:" not in block and "dependency_requirement:" not in block
                       and f'command: "{skip_commands[qid]}", permission_level: 2, team_reward: false, exclude_from_claim_all: true' in rewards
                       and 'tags: ["tmm_skip"]' in rewards, f"Invalid personal skip: {qid}")
            if newbie_graduation:
                ensure('dependencies: ["544D820100000009", "544D82010000000A", "544D504001400000"]' in block
                       and 'dependency_requirement: "one_completed"' in block
                       and 'team_reward: false, exclude_from_claim_all: true' in rewards, "Graduation requires an explicit personal action")
            if sleep:
                ensure(f'type: "choice", table_id: {int("544D820600000002", 16)}L, team_reward: false' in rewards,
                       "Sleeping bag choice must be personal")
            info_rewardless = (
                c["name"] == "Tips & Tricks" and qid.startswith("544D50200")
                and int(qid[9:11], 16) in range(0x16, 0x23)
                and 'type: "checkmark"' in tasks and not item_matches and coins is None
            )
            ensure((item_matches and all(int(count) > 0 for _, count in item_matches)) or (coins is not None and int(coins.group(1)) > 0)
                   or qid in ars_xp_only or newbie_graduation or starter_kit_claim or info_rewardless or sleep or skip,
                   f"Missing fixed item or approved command reward on {qid}")
            # Only the pouch also includes a Bundle slot budget.
            expected_reward_count = (0 if qid in ars_xp_only or info_rewardless or sleep else (2 if bag else 1))
            ensure(rewards.count('type: "choice"') == int(newbie_graduation or sleep),
                   f"Unexpected choice reward: {qid}")
            ensure(rewards.count('type: "xp"') == 1 and
                   rewards.count('type: "item"') + rewards.count('type: "command"') == expected_reward_count,
                   f"Unexpected rewards on {qid}")
            if qid == "544D301000100001":
                ensure(item_matches == [("enigmaticlegacyplus:unwitnessed_amulet", "1")],
                       "Welcome must keep only the amulet alongside XP")
            if qid == "544DE11900000001":
                ensure(c["name"] == "Information" and "optional: true" in block
                       and 'type: "checkmark"' in tasks and "dependencies:" not in block
                       and 'id: "544D701000100003", type: "item"' in rewards
                       and rewards.count("team_reward: false, exclude_from_claim_all: true") == 2,
                       "Hard Mode needs the original ring receipt and personal opt-in")
            if item_matches:
                reward_items.extend((qid, item_id, int(count)) for item_id, count in item_matches)
            elif coins is not None and c["name"] == "Monster Hunting":
                ensure(rewards.count("team_reward: false") == 2 and "can_repeat:" not in block
                       and "dependencies:" not in block, f"Contracts must run together and pay once per player: {qid}")
                hunt_payouts.add(qid)
            elif coins is not None:
                coin_quests.add(qid)
                ensure(rewards.count("team_reward: true") == 1 and rewards.count("team_reward: false") == 1,
                       f"Sale XP remains team-shared but coin claims must be personal on {qid}")
                ensure("consume_items: true" in tasks, f"Sale input must be consumed on {qid}")
                ensure("can_repeat: true" not in block or "repeat_cooldown: 2" in block, f"Sale cooldown missing on {qid}")
            else:
                ensure((qid in ars_xp_only and c["name"] == "Ars Nouveau")
                       or newbie_graduation or starter_kit_claim or info_rewardless or sleep or skip, "Unapproved no-item quest reward")
            task_items = re.findall(r'item: \{ id: "([^"]+)", count: 1 \}(?:, count: (\d+)L)?', tasks)
            if record is not None and record["criterion"]["type"] == "item_any":
                criterion = record["criterion"]
                members = criterion["ids"]
                expression = "ftbfiltersystem:or(" + "".join("ftbfiltersystem:item(" + ident + ")" for ident in members) + ")"
                ensure(c["name"] == "Ars Nouveau" and ars_v5 and len(members) > 1 and len(set(members)) == len(members),
                       f"Invalid choice task on {qid}")
                ensure(criterion["expression"] == expression and
                       '"ftbfiltersystem:filter": ' + json.dumps(expression) in tasks and
                       'id: "ftbfiltersystem:smart_filter"' in tasks and 'consume_items: false' in tasks and
                       tasks.count('type: "item"') == 1 and f'count: {criterion["count"]}L' in tasks,
                       f"Choice task payload drift on {qid}")
                ensure(not task_items, f"Unexpected second item task on {qid}")
                task_items = [(ident, str(criterion["count"])) for ident in members]
            for item_id, required in task_items:
                count = int(required) if required else 1
                existing = item_tasks.get(item_id, [])
                if existing:
                    ensure(item_id in intentional_sale_ids, f"Accidental repeated item criterion {item_id} in {qid} and {existing}")
                    ensure(qid in coin_quests and all(x[0] in coin_quests for x in existing), f"Repeated criterion {item_id} must be limited to deliberate sales")
                    ensure(all(x[1] != count for x in existing), f"Identical submission quantities for {item_id}")
                item_tasks.setdefault(item_id, []).append((qid, count))
            for advance in re.findall(r'advancement: "([^"]+)"', tasks):
                ensure(advance not in advancement_tasks, f"Accidental repeated advancement criterion {advance}")
                advancement_tasks[advance] = qid
            if c["name"] not in chapter_counts:
                ensure(qid == c["overview_quest_id"], f"Unexpected nonintro quest in {path.name}")
                ensure("optional: true" in block and 'type: "checkmark"' in tasks, f"Unapproved placeholder objective in {path.name}")
            if qid == c["overview_quest_id"]:
                ensure(f'id: "{c["overview_task_id"]}"' in tasks, f"Changed stable overview task ID {path.name}")

    ensure(len(all_blocks) == quest_count, f"Expected {quest_count} quests, found {len(all_blocks)}")
    ensure([(qid, n) for qid, item, n in reward_items if item == "enigmaticlegacyplus:cursed_ring"]
           == [("544DE11900000001", 1)], "Offer one cursed ring only on Hard Mode")
    for q in resolved["quests"]:
        qid = q["quest_id"]
        ensure(qid in all_blocks, f"Authored quest missing {q['title']}")
        block = all_blocks[qid]
        for key in ("task_id", "xp_reward_id") + (("item_reward_id",) if "item_reward_id" in q else ()) + (("command_reward_id",) if "command_reward_id" in q else ()):
            ensure(f'id: "{q[key]}"' in block, f"Lost stable {key} in {q['title']}")
        ensure(f'xp: {q["reward"]["xp"]}' in block, f"Wrong XP in {q['title']}")
        if "item" in q["reward"]:
            ensure((qid, q["reward"]["item"], q["reward"]["count"]) in reward_items,
                   f"Wrong item reward or count in {q['title']}")
        elif "coin" in q["reward"]:
            ensure(qid in coin_quests | hunt_payouts and f'command: "qshop currency give {{p}} coins {q["reward"]["coin"]}"' in block, f"Wrong coin command reward in {q['title']}")
        elif "command" in q["reward"]:
            good_command = (
                (qid == "544D309000100001"
                 and q["reward"]["command"] == "tmmnewbie admin graduate {p}")
                or (qid in skip_commands and q["reward"]["command"] == skip_commands[qid])
                or (qid == "544D502001500000"
                    and q["reward"]["command"] == "execute as {p} run function tmm:rewards/starter_kit")
            )
            ensure(good_command and 'team_reward: false' in block,
                   "Unexpected/nonpersonal quest command reward")
        elif qid == "544D82010000000B":
            ensure(q["reward"]["sleep_choice"] == "544D820600000002" and q["choice_reward_id"] in block,
                   "Wrong sleeping bag receipt")
        else:
            info_xp_only = q["chapter"] == "Tips & Tricks" and qid.startswith("544D50200") and int(qid[9:11], 16) in range(0x16, 0x23)
            ensure((qid in ars_xp_only and q["chapter"] == "Ars Nouveau" and set(q["reward"]) == {"xp"}) or info_xp_only,
                   "Unexpected XP-only quest reward")
        if q["chapter"] in walkthroughs and qid not in coin_quests:
            titles = q.get("prerequisites", [q["depends"]] if q.get("depends") else [])
            deps = [x["quest_id"] for title in titles for x in resolved["quests"]
                    if x["chapter"] == q["chapter"] and x["title"] == title]
            ensure(len(deps) == len(titles) and len(set(deps)) == len(titles),
                   f"Ambiguous walkthrough prerequisite for {qid}")
            ensure((f"dependencies: {json.dumps(deps)}" in block if deps else "dependencies:" not in block),
                   f"walkthrough prerequisites changed for {qid}")
            ensure(q["criterion"]["type"] != "item" or "consume_items: false" in block,
                   f"Consuming lesson in walkthrough for {qid}")
            ensure('icon: { id: "' + authored_by_key[q["chapter"], q["title"]]["icon"] + '" }' in block,
                   f"Walkthrough icon drift for {qid}")
        if q.get("depends"):
            match = next((x for x in resolved["quests"] if x["chapter"] == q["chapter"] and x["title"] == q["depends"]), None)
            ensure(match is not None and f'dependencies: ["{match["quest_id"]}"]' in block, f"Broken prerequisite {q['title']}")
        if q["chapter"] in {"Theurgy", "Friendship is Magic"}:
            predecessors = q.get("prerequisites", [])
            ids = []
            for predecessor in predecessors:
                match = next((x for x in resolved["quests"] if x["chapter"] == q["chapter"] and x["title"] == predecessor), None)
                ensure(match is not None, f"Theurgy unknown prerequisite: {predecessor}")
                ids.append(match["quest_id"])
            if ids:
                expected_deps = "dependencies: [" + ", ".join(json.dumps(x) for x in ids) + "]"
                ensure(expected_deps in block, f"Theurgy dropped/changed prerequisites: {q['title']}")
            else:
                ensure("dependencies:" not in block, "Unexpected Theurgy root quest dependency")

        if q["criterion"]["type"] == "item":
            ensure(q["criterion"]["id"] in item_tasks and (qid, q["criterion"].get("count", 1)) in item_tasks[q["criterion"]["id"]], f"Wrong task for {q['title']}")
            if q.get("consume_items"):
                ensure("consume_items: true" in block, f"Unconsumed sale input in {q['title']}")
            if q.get("repeatable"):
                ensure("can_repeat: true" in block, f"Missing repeatability in {q['title']}")
        if q["criterion"]["type"] == "item_tag":
            ensure(qid in material_tags and q["criterion"] == {"type": "item_tag", "id": material_tags[qid], "filter": "ftbfiltersystem"},
                   f"Unexpected tag-filter quest: {q['title']}")
            native_filter = 'item: { components: { "ftbfiltersystem:filter": "ftbfiltersystem:item_tag(' + material_tags[qid] + ')" }, count: 1, id: "ftbfiltersystem:smart_filter" }'
            ensure(native_filter in block and 'type: "item"' in block and "consume_items: true" not in block,
                   "Material milestone must detect a non-consuming native item-tag filter")
            ensure("advancement:" not in block, "Legacy first-log advancement task survived")
        if q["criterion"]["type"] == "advancement":
            ensure(advancement_tasks.get(q["criterion"]["id"]) == qid, f"Wrong advancement for {q['title']}")
        if q["criterion"]["type"] in {"kill", "killtag", "coverage"}:
            check_kill(q, block, hunt_payouts)
        if q["criterion"]["type"] == "checkmark":
            ensure('type: "checkmark"' in block, f"Missing manual checkmark {q['title']}")

    starter_gifts = [(qid, item_id) for qid, item_id, _ in reward_items if is_starter_material(item_id)]
    ensure(not starter_gifts, f"Rewards would satisfy a starter material filter: {starter_gifts}")
    # Rule 2 applies even to a single ingredient toward a larger sale or an OR task.
    shortcuts = [(qid, item_id) for qid, item_id, _ in reward_items if item_id in item_tasks]
    ensure(not shortcuts, f"Fixed gifts overlap item objectives: {shortcuts}")
    exclusive = len(exclusive_gift_quests(reward_items))
    print(f"INFO: {exclusive}/{len(all_blocks)} quests offer an item unique to that quest")
    board = [resolved_by_id[key]["criterion"] for key in hunt_payouts]
    expected_board = {(group, goal) for group in ("zombies", "skeletons", "spiders", "creepers")
                      for goal in (5, 10, 20, 50, 100, "coverage")}
    ensure(len(board) == 24 and all(c["type"] in {"killtag", "coverage"} for c in board)
           and {(c.get("family", c.get("id")), c.get("count", "coverage")) for c in board} == expected_board,
           "Lost or duplicate personal hunt contract")
    bags = (QUESTS / "reward_tables/sleeping_bags.snbt").read_text(encoding="utf-8")
    options = re.findall(r'run give @s (\S+) (\d+)"', bags)
    ensure(len(options) == len(set(options)) == bags.count('type: "command"') == 16,
           "Sleeping bag candidate drift")
    choices = [(q["quest_id"], item, int(n)) for q in resolved["quests"] if "sleep_choice" in q["reward"]
               for item, n in options]
    ensure(len(choices) == 16, "Missing personal sleeping bag options")
    quest_gifts.validate(resolved_by_id, all_blocks, reward_items, choices, "--write-gifts" in sys.argv)
    expected_advancement_tasks = {q["criterion"]["id"]: q["quest_id"] for q in resolved["quests"] if q["criterion"]["type"] == "advancement"}
    ensure(advancement_tasks == expected_advancement_tasks, "Unexpected advancement objective overlap")
    if ars_v5:
        expected_targets = {ident for q in resolved["quests"] for ident in ([q["criterion"]["id"]] if q["criterion"]["type"] == "item" else q["criterion"].get("ids", []) if q["criterion"]["type"] == "item_any" else [])}
        ensure(set(item_tasks) == expected_targets, "Resolved item/choice objectives differ from runtime tasks")
    else:
        ensure(len(item_tasks) == 121, f"Unexpected unique item-task count: {len(item_tasks)}")
    ensure([q["quest_id"] for q in resolved["quests"] if q["criterion"]["type"] == "item_tag"] == list(material_tags),
           "Wrong native material tag filters")
    progression = json.loads((ROOT / "manifest" / "progression_quest_content.json").read_text(encoding="utf-8"))
    planned = {"Vanilla": 1, "Basic": 16, "Advanced": 8,
               "Paths and Transformations": 17, "A Sufficiently Advanced Magic": 13}
    ensure(len(progression["quests"]) == 55 and progression["counts"] == planned,
           "Full Progression source count or chapter distribution drift")
    guides = [q for q in progression["quests"] if q["chapter"] in {"Basic", "Advanced"}
              and q["role"] == "guide"]
    ensure(len(guides) == 9 and all(q["criterion"]["type"] == "checkmark" for q in guides),
           "Roadmap must not duplicate boss/material progression tasks")
    tech_items = {x["criterion"].get("id") for x in progression["quests"]
                  if x["chapter"] == "A Sufficiently Advanced Magic"}
    for core in ("draconicevolution:energy_core",
                 "draconicevolution:energy_pylon", "draconicevolution:reactor_core",
                 "draconicevolution:reactor_stabilizer", "draconicevolution:reactor_injector"):
        ensure(core in tech_items, f"Tech chapter lost verified milestone {core}")
    ensure(not any(x["reward"].get("item") == "draconicevolution:reactor_core" for x in progression["quests"]),
           "Never grant the Draconic Reactor Core as a quest reward")
    ensure(len(coin_quests) == 16, f"Expected exactly 16 intentional resource sales, found {len(coin_quests)}")
    for commodity in intentional_sale_ids:
        ensure(len(item_tasks.get(commodity, [])) == 2, f"Commodity {commodity} must appear in exactly two documented tiers")
    shop = json.loads((ROOT / "manifest/quest_shop_catalog.json").read_text(encoding="utf-8"))
    qshop = json.loads((ROOT / "config/qshop/shops/tmm.json").read_text(encoding="utf-8"))
    currencies = json.loads((ROOT / "config/qshop/currencies.json").read_text(encoding="utf-8"))
    ensure(shop["currency"] == "coins" and shop["team_shared"] is False, "Q Shop wallet must be personal")
    ensure([x["id"] for x in currencies["currencies"]] == ["coins"], "No second shop currency")
    ensure(qshop["id"] == "tmm" and qshop["currency"] == "coins", "Wrong Q Shop id/currency")
    receipt = shop.get("provisional_receipt")
    if shop["schema_version"] == 3:
        import hashlib
        ensure(receipt is not None, "Missing reviewed provisional shop receipt")
        shop_bytes = (ROOT / "config/qshop/shops/tmm.json").read_bytes()
        ensure(hashlib.sha256(shop_bytes).hexdigest() == receipt["shop_sha256"],
               "Active shop differs from reviewed provisional stock")
        ensure(receipt["base_coin_emc"] == shop["coin_exchange"]["emc"] == 16,
               "Provisional shop denomination drift")
        ordinary = shop["categories"] + shop["sale_categories"]
        ensure(len(qshop["tabs"]) == len(ordinary) + len(shop["managed_tabs"]) + 2,
               "Expected merchandise, sale, managed, entitlement and exchange tabs")
        tabs = {t["uuid"]: t for t in qshop["tabs"]}
        ensure(len(tabs) == len(qshop["tabs"]), "Duplicate shop tab ID")
        for direction, categories in (("BUY", shop["categories"]), ("SELL", shop["sale_categories"])):
            for category in categories:
                tab = tabs["tmm-" + category["id"]]
                ensure(tab["name"] == category["display"], "Wrong Q Shop tab")
                ensure(all(e["type"] == direction and e["currency"] == "coins" for e in tab["entries"]),
                       "Wrong trade direction or currency")
                ensure([[e["item"]["item"], e["item"]["count"], e["price"]] for e in tab["entries"]]
                       == category["entries"], "Shop drift in " + category["id"])
        for managed in shop["managed_tabs"]:
            tab = tabs["tmm-" + managed["id"]]
            ensure(tab["name"] == managed["display"] and tab["entries"] == []
                   and tab.get("hideWhenEmpty") is True, "Managed stock must start empty")
        all_entries = [e for tab in qshop["tabs"] for e in tab["entries"]]
        ensure(len(all_entries) == receipt["offer_count"], "Provisional offer count drift")
        ensure(len({e["uuid"] for e in all_entries}) == len(all_entries), "Duplicate offer UUID")
        ensure(len({(e["type"], e["item"]["item"]) for e in all_entries}) == len(all_entries),
               "Duplicate ordinary trade direction/item")
        ensure(all(type(e["price"]) is int and e["price"] > 0 and e["currency"] == "coins"
                   and type(e["item"]["count"]) is int and 1 <= e["item"]["count"] <= 64
                   for e in all_entries), "Invalid price/count/currency")
        shop_policy = json.loads((ROOT / "manifest/adventurer-shop-policy.json").read_text())
        for entry in all_entries:
            item = entry["item"]["item"]
            ensure(not item.startswith(("artifacts:", "relics:", "reliquified_artifacts:")),
                   "Exploration equipment must stay out of the commodity shop: " + item)
            if entry["type"] == "BUY":
                ns, path = item.split(":", 1)
                ensure(not ns in ("projecte", "projectexpansion", "reavaritia", "extendedcrafting")
                       and not any(token in path for token in shop_policy["buy_protected_material_tokens"].get(ns, [])),
                       "Shop progression bypass: " + item)
    else:
        ensure(shop["schema_version"] == 2, "Unknown shop catalogue schema")
        ensure(len(qshop["tabs"]) == len(shop["categories"]) + 2,
               "Expected matching merchandise tabs and currency exchange")
        offers = []
        for category, tab in zip(shop["categories"], qshop["tabs"]):
            ensure(tab["uuid"] == "tmm-" + category["id"] and tab["name"] == category["display"], "Wrong Q Shop tab")
            rows = []
            for entry in tab["entries"]:
                ensure(entry["type"] == "BUY" and entry["currency"] == "coins", "Unexpected shop trade")
                rows.append([entry["item"]["item"], entry["item"]["count"], entry["price"]])
            ensure(rows == category["entries"], f"Shop drift in {category['id']}")
            offers.extend(rows)
        ensure(len(offers) == 48 and len({item for item, _, _ in offers}) == 48, "48 original offers must survive")
        ensure(not any(i.startswith(("projecte:", "projectexpansion:", "reavaritia:", "extendedcrafting:"))
                       for i, _, _ in offers), "Shop progression bypass")
    exchange = qshop["tabs"][-1]
    ensure(exchange["uuid"] == "tmm-currency", "Missing coin exchange")
    ensure({(e["type"], e["item"]["item"], e["item"]["count"], e["price"], e["currency"]) for e in exchange["entries"]} == {("BUY", "tmm:coin", 1, 1, "coins"), ("SELL", "tmm:coin", 1, 1, "coins"), ("BUY", "tmm:penny", 16, 1, "coins"), ("SELL", "tmm:penny", 16, 1, "coins")}, "Coin exchange must match physical currency parity")
    scroll_tab = next(tab for tab in qshop["tabs"] if tab["uuid"] == "tmm-curious-scrolls")
    policy=json.loads((ROOT/"manifest/emc-coverage-policy.json").read_text())
    expected_scrolls=set(policy["non_transmutable_entitlement_exceptions"])
    ensure(scroll_tab["uuid"]=="tmm-curious-scrolls" and len(scroll_tab["entries"])==21,"Missing exact entitlement tab")
    ensure({e["item"]["item"] for e in scroll_tab["entries"]}==expected_scrolls,"Entitlement IDs drift")
    ensure(all(e["type"]=="BUY" and e["currency"]=="coins" and e["item"]["count"]==1 and 16<=e["price"]<=1024 for e in scroll_tab["entries"]),"Invalid entitlement trade")
    ensure(not (ROOT / "mods/quest-shop.pw.toml").exists() and (ROOT / "mods/q-shop.pw.toml").exists(),
           "Old shop pin or missing Q Shop")
    ensure(not (ROOT / "config/questshop-common.toml").exists()
           and not (ROOT / "kubejs/data/tmm/questshop").exists(), "Old shop config remains")
    ensure(not (ROOT / "kubejs/data/tmm/function/rewards/first_log.mcfunction").exists(),
           "Obsolete empty first-log reward function must not be shipped")
    pouch = all_blocks["544D820100000005"]
    slot = next(e for e in scroll_tab["entries"] if e["item"]["item"] == "tyr_progression:curious_scroll_bundle")
    ensure(f'command: "qshop currency give {{p}} coins {slot["price"]}", permission_level: 2, team_reward: false' in pouch
           and resolved_by_id["544D820100000005"]["reward"]["slot_coins"] == slot["price"],
           "Starter allowance must equal one Bundle scroll")
    ensure("ars_elemental:curio_bag" not in all_blocks["544D4D1100000001"], "Duplicated pouch")
    ensure(pouch.count('id: "ars_elemental:curio_bag"') == 2 and 'id: "544D701000200003"' in pouch,
           "Your First Bag must grant the original once-claimable Curio Bag reward")

    ensure(not (ROOT / "kubejs/data/tmm/advancement/first_log.json").exists(),
           "Obsolete first-log advancement must be absent")
    ensure("tmm:first_log" not in "\n".join(all_blocks.values()),
           "No FTB quest may reference the removed hidden advancement")
    pin = (ROOT / "mods/ftb-filter-system.pw.toml").read_text(encoding="utf-8")
    validate_ftb_filter_pin(pin)
    ars = json.loads((ROOT / "kubejs/data/ars_elemental/tags/item/blacklist_bag_item.json").read_text(encoding="utf-8"))
    # #16 supersedes the blanket portable-bag ban: only embedded recursion risks
    # belong in this additive native blacklist; reference-backed handles stay usable.
    # Released Economy has no local build sources; its matching archive tags
    # are independently verified by verify_extracted_products. Check the actual
    # indexed pack copies here instead of reviving retired source directories.
    from verify_extracted_products import mode
    module_data = ROOT / ("kubejs/data" if mode() == "release" else "compat/economy/src/main/resources/data")
    native_ars = json.loads((module_data / "ars_elemental/tags/item/blacklist_bag_item.json").read_text(encoding="utf-8"))
    risk = "#tmm:non_nestable_embedded_containers"
    for bridge in (ars, native_ars):
        ensure(bridge.get("replace") is False and set(bridge["values"]) == {risk},
               "Ars bag blacklist must extend only the approved embedded-risk tag")
    def storage_tag_ids(name):
        tag = json.loads((module_data / f"tmm/tags/item/{name}.json").read_text(encoding="utf-8"))
        ensure(tag.get("replace") is False, f"Storage tag must be additive: {name}")
        return {entry if isinstance(entry, str) else entry["id"] for entry in tag["values"]}
    embedded = storage_tag_ids("non_nestable_embedded_containers")
    external = storage_tag_ids("reference_backed_storage")
    ensure({"ars_elemental:curio_bag", "ars_elemental:caster_bag", "minecraft:bundle",
            "minecraft:shulker_box"} <= embedded, "Missing native embedded-risk guards")
    ensure({"occultism:ender_satchel", "projecte:white_alchemical_bag",
            "projecte:black_alchemical_bag"} <= external and embedded.isdisjoint(external),
           "Reference-backed bags must not be blacklisted as embedded recursion risks")
    # FTB 2101.1.38 BaseQuestFile.readID(StringTag) uses signed Long.parseLong(hex, 16).
    # Out-of-range IDs are silently replaced at runtime, breaking translations and links.
    for path in QUESTS.rglob("*.snbt"):
        raw = path.read_text(encoding="utf-8")
        scan_snbt(raw, str(path))
        for ident in re.findall(r'(?<![0-9A-Za-z_])[0-9A-F]{16}(?![0-9A-Za-z_])', raw):
            ensure(1 < int(ident, 16) <= (1 << 63) - 1,
                   f"FTB signed-long ID out of range or reserved: {ident} in {path}")
    chapter_titles = re.findall(r'(?m)^\s*chapter\.([0-9A-F]{16})\.title:', lang_text)
    ensure(len(chapter_titles) == len(set(chapter_titles)) == len(chapters)
           and set(chapter_titles) == {c["chapter_id"] for c in chapters},
           "Chapter translation IDs must match all runtime chapters exactly")
    housing = json.loads((ROOT / "manifest/starter_home_choices.json").read_text(encoding="utf-8"))
    ensure(housing["quest_id"] == "544D309000100001", "Wrong housing quest")
    entries = housing["choices"]
    legacy_houses = ["generic","adventurers_inn","arcane_forge","arcane_sanctum","castaways_retreat","celestial_observatory","chromatic_manor","dark_citadel","dwarven_foundry","elven_garden","farmers_homestead","hearthkeeper","mages_academy","summoners_lodge","sanguine_temple","spirit_shrine","witch_cottage","witchs_manor","wizards_tower"]
    catalog = json.loads((ROOT / "config/tyr_prefab/houses.json").read_text())["houses"]
    expected_houses = ["generic"] + [row["id"].removeprefix("tmm:") for row in catalog]
    ensure(expected_houses[:len(legacy_houses)] == legacy_houses, "Legacy housing order changed")
    ensure([x["house"] for x in entries] == expected_houses, "Wrong housing choices or order")
    table_id = housing["table_id"]
    reward_id = housing["reward_id"]
    table_numeric = str(int(table_id, 16)) + "L"
    housing_quest = (ROOT / "config/ftbquests/quests/chapters/intro.snbt").read_text(encoding="utf-8")
    choice = f'{{ id: "{reward_id}", type: "choice", table_id: {table_numeric}, team_reward: false }}'
    ensure(housing_quest.count(choice) == 1, "Missing personal housing choice")
    table = (ROOT / "config/ftbquests/quests/reward_tables/starter_homes.snbt").read_text(encoding="utf-8")
    table_ids = [table_id] + [x["id"] for x in entries]
    ensure(len(set(table_ids)) == len(entries) + 1 and not set(table_ids) & global_ids, "Housing table ID collision")
    ensure(all(re.fullmatch(r"[0-7][0-9A-F]{15}", ident) for ident in table_ids), "Invalid housing IDs")
    ensure(f'id: "{table_id}"' in table and "loot_size: 1" in table, "Housing table format")
    ensure(table.count('type: "command"') == len(entries), "Wrong housing command count")
    for entry in entries:
        # Progression accepts only legacy names. New houses use the native selector.
        suffix = " " + entry["house"] if entry["house"] in legacy_houses else ""
        line = (f'{{ id: "{entry["id"]}", type: "command", command: "tmmhome reward{suffix}", '
                f'permission_level: 2, team_reward: false, icon: {{ id: "{entry["icon"]}" }} }}')
        ensure(table.count(line) == 1, f"Invalid housing entry: {entry['house']}")
        ensure(f'reward.{entry["id"]}.title:' in lang_text, "Missing housing choice translation")
    ensure(f'reward.{reward_id}.title:' in lang_text and f'reward_table.{table_id}.title:' in lang_text,
           "Missing housing reward/table title")
    print(f"PASS: {len(entries)} personal graduation choices with stable IDs and trusted reward commands")
    print("PASS: Theurgy 20-node/5-panel layout and stable dependency/reward IDs validated")
    print(f"PASS: seven groups, {len(chapters)} chapters, {len(all_blocks)} quests; all give XP; explicit XP-only exceptions; others grant fixed items or justified coin")
    print("PASS: shared item criteria restricted to intentional copper/iron/emerald/diamond sales; no item reward completes a task")
    print("NOT A GAME TEST: item registries, FTB GUI, reward claims, teams and server progression remain unverified")


if __name__ == "__main__":
    main()
