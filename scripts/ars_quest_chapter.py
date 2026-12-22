#!/usr/bin/env python3
"""Chapter-scoped Ars v5 compiler/checker. Other chapters are not regenerated."""
from __future__ import annotations

import hashlib
import json
import re
import struct
from pathlib import Path

try:
    from scripts.quest_text import quote_quest_text, validate_quest_locale
except ModuleNotFoundError:
    from quest_text import quote_quest_text, validate_quest_locale

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "manifest/quest_drafts/runtime"
QUESTS = ROOT / "config/ftbquests/quests"
CHAPTER = "Ars Nouveau"
XP_ONLY = {"element_focus", "elemancy-capstone", "utility-jars", "greater-focus"}
ID_KEYS = ("quest_id", "task_id", "xp_reward_id", "item_reward_id", "command_reward_id")
ID_RE = re.compile(r"^[0-7][0-9A-F]{15}$")
LOCALE_KEY = re.compile(r"^\s*quest\.([0-9A-F]{16})\.(?:title|quest_desc):")


def require(ok, reason):
    if not ok:
        raise ValueError(reason)


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


def dump(data):
    return json.dumps(data, indent=2, ensure_ascii=False) + "\n"


def quote(value):
    return json.dumps(value, ensure_ascii=False)


def replace_section(rows, additions):
    old = [q for q in rows if q["chapter"] == CHAPTER]
    require(len(old) in (49, 82), "Unexpected existing Ars section size")
    start = next(i for i, q in enumerate(rows) if q["chapter"] == CHAPTER)
    return rows[:start] + additions + [q for q in rows[start:] if q["chapter"] != CHAPTER]


def source():
    data = read(SOURCE / "ars_nouveau_runtime.json")
    quests = data["quests"]
    design = read(SOURCE.parent / "ars_nouveau.json")
    positions = design["presentation"]["positions"]
    require(len(quests) == len({q["key"] for q in quests}) == 82, "Ars requires 82 unique lessons")
    by_title = {q["title"]: q for q in quests}
    require(len(by_title) == 82, "Ars title collision")
    require(len({tuple(q["position"]) for q in quests}) == 82, "Ars coordinate collision")
    ids = [q[k] for q in quests for k in ID_KEYS if k in q]
    reserved = [x["id"] for x in data["reserved_item_reward_ids"]]
    require(len(set(ids + reserved)) == len(ids + reserved) and
            all(ID_RE.fullmatch(i) and int(i, 16) > 1 for i in ids + reserved),
            "Invalid or duplicate Ars IDs, including reserved receipts")
    require({q["key"] for q in quests if "item" not in q["reward"]} == XP_ONLY,
            "Only the four explicitly deferred item rewards may be XP-only")
    require({q["key"] for q in quests if not q["depends"]} == {"orientation"}, "Disconnected Ars graph")
    task_ids = []
    item_refs = set()
    for q in quests:
        require(q["chapter"] == CHAPTER and q["optional"] and q["reward"]["xp"] > 0 and
                q["description"].strip(), f"Invalid authored lesson {q['key']}")
        require(q["position"] == positions[q["key"]]["position"] and q["icon"] == positions[q["key"]]["icon"],
                f"Presentation drift {q['key']}")
        if q["depends"]:
            p = by_title[q["depends"]]
            require(p["quest_id"] in q["teaching_parents"] and p["position"][0] < q["position"][0],
                    f"Non-forward primary dependency {q['key']}")
        reward, c = q["reward"], q["criterion"]
        item_refs.add(q["icon"])
        if "item" in reward:
            require("item_reward_id" in q and reward["count"] > 0, f"Invalid reward {q['key']}")
            item_refs.add(reward["item"])
        else:
            require("item_reward_id" not in q and set(reward) == {"xp"}, "Deferred reward must not emit an item")
        if c["type"] == "item":
            task_ids.append(c["id"])
            item_refs.add(c["id"])
        elif c["type"] == "item_any":
            require(len(c["ids"]) > 1 and len(c["ids"]) == len(set(c["ids"])) and c["count"] == 1,
                    f"Invalid item choice {q['key']}")
            expression = "ftbfiltersystem:or(" + "".join("ftbfiltersystem:item(" + i + ")" for i in c["ids"]) + ")"
            require(c["expression"] == expression, f"Choice expression drift {q['key']}")
            task_ids.extend(c["ids"])
            item_refs.update(c["ids"])
            item_refs.add("ftbfiltersystem:smart_filter")
        else:
            require(c["type"] in ("advancement", "checkmark"), f"Unknown task {q['key']}")
    require(len(task_ids) == len(set(task_ids)), "Duplicate Ars item objectives")
    require(not any(q["reward"].get("item") in task_ids for q in quests), "Ars reward/task collision")
    require(item_refs == set(data["all_item_references"]), "Ars item reference inventory drift")
    return data, positions


def art_images(positions):
    art=read(SOURCE.parent / "ars_nouveau.json")["presentation"]["art"]
    panels=art["panels"]
    require([p["key"] for p in panels]==["title","workshop","grove","elemental"],"Four original Ars panels required")
    lines=["\timages: ["]
    for panel in panels:
        name=panel["key"]
        resource="tmm:textures/questpics/ars_nouveau/"+name+".png"
        require(panel["resource"]==resource,"Unexpected Ars image resource")
        file=ROOT/"kubejs/assets"/resource.replace(":","/",1)
        raw=file.read_bytes()
        require(hashlib.sha256(raw).hexdigest()==panel["sha256"],"Ars art digest drift "+name)
        require(raw[:8]==b"\x89PNG\r\n\x1a\n" and list(struct.unpack(">II",raw[16:24]))==panel["pixel_dimensions"],"Ars PNG dimensions drift "+name)
        x,y=panel["position"];w,h=panel["width"],panel["height"]
        require(w>0 and h>0,"Invalid Ars panel size")
        for key,node in positions.items():
            nx,ny=node["position"];size=node["size"]
            require(abs(x-nx)>=(w+size)/2 or abs(y-ny)>=(h+size)/2,"Ars panel overlaps quest "+key)
        lines.extend(("\t\t{",f'\t\t\timage: {quote(resource)}',
                      f"\t\t\tx: {x:.2f}d",f"\t\t\ty: {y:.2f}d",
                      f"\t\t\twidth: {w:.4f}d",f"\t\t\theight: {h:.4f}d",
                      "\t\t\trotation: 0.0d","\t\t}," if name!="elemental" else "\t\t}"))
    return "\n".join([*lines,"\t]"])+"\n"


def projections(data, positions):
    quests = data["quests"]
    by_title = {q["title"]: q for q in quests}
    authored = []
    resolved = []
    loc = []
    blocks = []
    for q in quests:
        authored.append({k: q[k] for k in ("chapter", "title", "description", "criterion", "reward", "depends",
                                            "optional", "key", "position", "icon", "task_truth", "reward_status")})
        resolved.append({k: v for k, v in q.items() if k != "description"})
        qid = q["quest_id"]
        loc.extend((f"\tquest.{qid}.title: {quote_quest_text(q['title'])}",
                    f"\tquest.{qid}.quest_desc: [{quote_quest_text(q['description'])}]"))
        reward, c = q["reward"], q["criterion"]
        lines = ["\t\t{", f'\t\t\tid: {quote(qid)}', f'\t\t\ticon: {{ id: {quote(q["icon"])} }}']
        if q["depends"]:
            lines.append(f'\t\t\tdependencies: [{quote(by_title[q["depends"]]["quest_id"])}]')
        lines.append("\t\t\toptional: true")
        size = positions[q["key"]]["size"]
        if size != 1:
            lines.append(f"\t\t\tsize: {size:g}d")
        lines.extend(("\t\t\trewards: [",
                      f'\t\t\t\t{{ id: {quote(q["xp_reward_id"])}, type: "xp", xp: {reward["xp"]}, team_reward: false }}'))
        if "item" in reward:
            lines.append(f'\t\t\t\t{{ id: {quote(q["item_reward_id"])}, type: "item", item: {{ id: {quote(reward["item"])}, count: 1 }}, count: {reward["count"]}, team_reward: false }}')
        lines.extend(("\t\t\t]", "\t\t\ttasks: ["))
        if c["type"] == "item":
            task = f'type: "item", item: {{ id: {quote(c["id"])}, count: 1 }}, count: {c.get("count", 1)}L, consume_items: false'
        elif c["type"] == "item_any":
            task = f'type: "item", item: {{ id: "ftbfiltersystem:smart_filter", count: 1, components: {{ "ftbfiltersystem:filter": {quote(c["expression"])} }} }}, count: {c["count"]}L, consume_items: false'
        elif c["type"] == "advancement":
            task = f'type: "advancement", advancement: {quote(c["id"])}, criterion: ""'
        else:
            task = 'type: "checkmark"'
        x, y = q["position"]
        lines.extend((f'\t\t\t\t{{ id: {quote(q["task_id"])}, {task} }}', "\t\t\t]",
                      f"\t\t\tx: {x:.2f}d", f"\t\t\ty: {y:.2f}d", "\t\t}"))
        blocks.append("\n".join(lines))
    chapter = next(c for c in read(ROOT / "manifest/quest_chapters.json")["chapters"] if c["name"] == CHAPTER)
    header = ('{\n\tdefault_hide_dependency_lines: false\n\tdefault_quest_shape: "rsquare"\n\tfilename: "ars_nouveau"\n'
              f'\tgroup: {quote(chapter["group_id"])}\n\ticon: {{ id: "ars_nouveau:novice_spell_book" }}\n\tid: {quote(chapter["chapter_id"])}\n'
              f'{art_images(positions)}\torder_index: {chapter["order_index"]}\n\tprogression_mode: "flexible"\n\tquest_links: [ ]\n\tquests: [\n')
    snbt = header + "\n".join(blocks) + "\n\t]\n}\n"
    locale = "{\n" + "\n".join(loc) + "\n}\n"
    layout = [{"quest_id": q["quest_id"], "chapter": CHAPTER, "position": q["position"], "authored": True} for q in quests]
    validate_quest_locale(locale)
    return authored, resolved, layout, snbt, locale


def check_installed():
    data, positions = source()
    authored, resolved, layout, snbt, locale = projections(data, positions)
    for filename, key, expected in (("quest_content.json", "quests", authored),
                                    ("quest_content_resolved.json", "quests", resolved),
                                    ("quest_layouts.json", "positions", layout)):
        actual = read(ROOT / "manifest" / filename)[key]
        require([q for q in actual if q["chapter"] == CHAPTER] == expected, f"Ars projection drift: {filename}")
    for path, expected in ((QUESTS / "chapters/ars_nouveau.snbt", snbt),
                           (SOURCE / "ars_nouveau.snbt", snbt),
                           (SOURCE / "ars_nouveau_locale.snbt", locale)):
        require(path.read_text(encoding="utf-8") == expected, f"Ars generated source drift: {path.name}")
    ids = {q["quest_id"] for q in resolved}
    locale_rows = [l for l in (QUESTS / "lang/en_us.snbt").read_text(encoding="utf-8").splitlines()
                   if (m := LOCALE_KEY.match(l)) and m[1] in ids]
    require(locale_rows == locale.splitlines()[1:-1], "Ars live locale drift")
    print("PASS: 82 authored Ars rows, stable projection, 4 deferred item rewards and connected layout")


def apply():
    data, positions = source()
    author_rows, resolved_rows, layout_rows, snbt, locale = projections(data, positions)
    ap, rp, lp = [ROOT / "manifest" / f for f in ("quest_content.json", "quest_content_resolved.json", "quest_layouts.json")]
    author, resolved, layout = map(read, (ap, rp, lp))
    old = [q for q in resolved["quests"] if q["chapter"] == CHAPTER]
    new_by_id = {q["quest_id"]: q for q in resolved_rows}
    reserved = {x["id"] for x in data["reserved_item_reward_ids"]}
    require(len(old) in (49, 82), "Unexpected old Ars roster")
    for q in old:
        n = new_by_id.get(q["quest_id"])
        require(n is not None and n["task_id"] == q["task_id"] and n["xp_reward_id"] == q["xp_reward_id"],
                f"Lost legacy identity {q['quest_id']}")
        require(not q.get("item_reward_id") or q["item_reward_id"] == n.get("item_reward_id") or q["item_reward_id"] in reserved,
                f"Lost legacy item receipt {q['quest_id']}")
    other = [q for q in resolved["quests"] if q["chapter"] != CHAPTER]
    occupied = {q[k] for q in other for k in ID_KEYS if k in q}
    require(not occupied.intersection({q[k] for q in resolved_rows for k in ID_KEYS if k in q} | reserved),
            "Ars IDs collide with another chapter")
    def items(q):
        c = q["criterion"]
        return [c["id"]] if c["type"] == "item" else c["ids"] if c["type"] == "item_any" else []
    ars_tasks = {i for q in resolved_rows for i in items(q)}
    other_tasks = {i for q in other for i in items(q)}
    require(not ars_tasks.intersection(other_tasks), "Ars duplicates another chapter's item objective")
    require(not any(q["reward"].get("item") in ars_tasks for q in other) and
            not any(q["reward"].get("item") in other_tasks for q in resolved_rows), "Cross-chapter reward shortcut")
    author["quests"] = replace_section(author["quests"], author_rows)
    author["rules"]["ars_pilot"] = "82-node Ars v5 runtime source: manifest/quest_drafts/runtime/ars_nouveau_runtime.json. Four owner-approved XP-only exceptions; all other fixed item rewards personal. Historical 49-node pilot retained as evidence."
    resolved["quests"] = replace_section(resolved["quests"], resolved_rows)
    layout["positions"] = replace_section(layout["positions"], layout_rows)
    layout["quest_count"] = len(layout["positions"])
    loc_path = QUESTS / "lang/en_us.snbt"
    prior = loc_path.read_text(encoding="utf-8").splitlines()
    old_ids = {q["quest_id"] for q in old}
    def is_old(line):
        m = LOCALE_KEY.match(line)
        return bool(m and m[1] in old_ids)
    require(sum(map(is_old, prior)) == 2 * len(old), "Existing Ars locale entries missing")
    start = next(i for i, l in enumerate(prior) if is_old(l))
    merged_locale = "\n".join(prior[:start] + locale.splitlines()[1:-1] + [l for l in prior[start:] if not is_old(l)]) + "\n"
    validate_quest_locale(merged_locale)
    runtime = {QUESTS / "chapters/ars_nouveau.snbt": snbt, loc_path: merged_locale}
    outputs = {ap: dump(author), rp: dump(resolved), lp: dump(layout),
               SOURCE / "ars_nouveau.snbt": snbt, SOURCE / "ars_nouveau_locale.snbt": locale, **runtime}
    before = {path: path.read_bytes() for path in [*outputs, ROOT / "index.toml", ROOT / "pack.toml"]}
    try:
        for path, content in outputs.items():
            path.write_text(content, encoding="utf-8")
        # Existing reviewed source-authoring lock updater; no new pack membership or pins.
        from rebuild_quest_ui import update_packwiz
        update_packwiz(runtime)
        check_installed()
    except Exception:
        for path, old_bytes in before.items():
            path.write_bytes(old_bytes)
        raise


if __name__ == "__main__":
    import argparse
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    check_installed() if args.check else apply()
