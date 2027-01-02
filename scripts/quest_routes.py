"""Optional FTB map routes. Only a real prerequisite belongs in dependencies."""
from __future__ import annotations

import math
import re
from itertools import pairwise

try:
    from scripts.quest_text import dump_quest_text_list
except ModuleNotFoundError as exc:
    if exc.name != "scripts":
        raise
    from quest_text import dump_quest_text_list


# Stock 2101.1.39 uses zoom * 1.5 for icons and zoom * 0.25 for the gutter.
# ChapterImage widths are in icon units. Centers are in grid units.
PITCH = 7 / 6
GUIDE = re.compile(r'(?m)^\t\t\{ id: "5[68][0-9A-F]{14}", image: "#62C4F0", .+\},?\n')
LINK = re.compile(r'linked_quest: "([0-9A-F]{16})", x: ([-.\d]+)d, y: ([-.\d]+)d')
LINK_WITH_ID = re.compile(r'id: "(57[0-9A-F]{14})", ' + LINK.pattern)
POINT = re.compile(r'\n\t\t\tid: "([0-9A-F]{16})"(.*?)\n\t\t\tx: ([-.\d]+)d\n\t\t\ty: ([-.\d]+)d', re.S)


def without_guides(text: str) -> str:
    """Preserve existing chapter art and stable IDs on every rebuild."""
    return GUIDE.sub("", text).replace("\timages: [\n\t]", "\timages: [ ]")


def segment(start, end) -> tuple[float, float, float, float]:
    """Trim the clickable line at both icon boundaries, including large hubs."""
    x, y, size = start
    u, v, other = end
    dx, dy = u - x, v - y
    distance = math.hypot(dx, dy)
    if not distance:
        raise ValueError("Map route has coincident endpoints")
    # Keep the highlighted strip just clear of the icons even on a diagonal.
    scale = distance / (2 * max(abs(dx), abs(dy)))
    offset = (size - other) * scale / (2 * distance * PITCH)
    width = distance * PITCH - (size + other) * scale - 0.12
    if width < 0.25:
        raise ValueError("Insufficient space for map route")
    return ((x + u) / 2 + dx * offset, (y + v) / 2 + dy * offset,
            width, math.degrees(math.atan2(dy, dx)))


def project_guides(text: str, chapter: dict, titles: dict[str, str]) -> str:
    """Resolve named routes against this map, including real FTB Quest Links."""
    text = without_guides(text)
    if not chapter.get("guide_paths"):
        return text
    header, quests = text.split("\n\tquests: [", 1)
    points = {}
    for qid, body, x, y in POINT.findall(quests):
        if titles[qid] in points:
            raise ValueError(f"Repeated title in {chapter['name']}: {titles[qid]}")
        size = re.search(r'\n\t\t\tsize: ([.\d]+)d', body)
        points[titles[qid]] = (qid, (float(x), float(y), float(size[1]) if size else 1), "56" + qid[2:])
    for link_id, qid, x, y in LINK_WITH_ID.findall(header):
        if titles[qid] in points:
            raise ValueError(f"Repeated map destination {qid}")
        points[titles[qid]] = (qid, (float(x), float(y), 1), "58" + link_id[2:])

    # Each map can link to the same quest. Key its image to the local link
    # and keep the click target on the original quest, with its one receipt.
    lines = []
    destinations = set()
    for path in chapter["guide_paths"]:
        if len(path) < 2 or any(title not in points for title in path):
            raise ValueError(f"Invalid path in {chapter['name']}: {path}")
        for start, end in pairwise(path):
            _, a, _ = points[start]
            qid, b, image_id = points[end]
            if qid in destinations:
                raise ValueError(f"Repeated guide to {end} in {chapter['name']}")
            destinations.add(qid)
            x, y, width, angle = segment(a, b)
            hover = dump_quest_text_list(["Open " + end])
            lines.append(
                f'\t\t{{ id: "{image_id}", image: "#62C4F0", order: 1, '
                f'x: {x:.4f}d, y: {y:.4f}d, width: {width:.4f}d, height: 0.15d, '
                f'rotation: {angle:.4f}d, position_locked: true, '
                f'click_action: "open_quest:{qid}", hover: {hover} }}'
            )
    # Keep the chapter's one background/illustration layer separate from navigation.
    before, marker, rest = text.partition("\timages: [")
    if not marker:
        raise ValueError(f"Missing images in {chapter['name']}")
    tail = "\n\t]" + rest[2:] if rest.startswith(" ]") else "," + rest
    return before + marker + "\n" + ",\n".join(lines) + tail

