#!/usr/bin/env python3
"""Read-only, schematic SVG preview of a generated FTB Quests chapter."""
from __future__ import annotations

import argparse
import base64
import html
import json
import math
from pathlib import Path
import re
import zipfile
from functools import lru_cache

ROOT = Path(__file__).resolve().parents[1]
TOKEN = re.compile(r'''\s+|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|[{}\[\]:,;]|[^\s{}\[\]:,;'"]+''')
NUMBER = re.compile(r"[+-]?(?:\d+(?:\.\d*)?|\.\d+)(?:[eE][+-]?\d+)?[bBsSlLfFdD]?")
RESOURCE = re.compile(r"[a-z0-9_.-]+:[a-z0-9_./-]+")
SCALE = 32


def parse(text: str):
    """Read FTB's relaxed, optional-comma SNBT (including nested compounds).

    This is a preview reader, not a general NBT serializer or validator.
    Unsupported syntax raises an error rather than dropping quest fields.
    """
    tokens = [m.group() for m in TOKEN.finditer(text) if not m.group().isspace()]
    if "".join(tokens) != re.sub(r"\s+", "", text):
        # Spaces inside quoted tokens are legitimate; check actual coverage.
        if "".join(m.group() for m in TOKEN.finditer(text)) != text:
            raise ValueError("Unsupported SNBT token")
    pos = 0

    def peek():
        return tokens[pos] if pos < len(tokens) else None

    def pop():
        nonlocal pos
        if pos >= len(tokens):
            raise ValueError("Unexpected end of SNBT")
        result = tokens[pos]
        pos += 1
        return result

    def expect(token):
        if pop() != token:
            raise ValueError(f"Expected {token!r}")

    def string(token):
        if token.startswith('"'):
            return json.loads(token)
        if token.startswith("'"):
            return token[1:-1].replace(r"\'", "'").replace(r"\\", "\\")
        return token

    def value():
        token = pop()
        if token == "{":
            result = {}
            while peek() != "}":
                key = string(pop())
                expect(":")
                if key in result:
                    raise ValueError(f"Duplicate SNBT key: {key}")
                result[key] = value()
                if peek() == ",":
                    pop()
            pop()
            return result
        if token == "[":
            result = []
            # Typed arrays are irrelevant to geometry, but may occur in items.
            if peek() in ("B", "I", "L") and tokens[pos + 1:pos + 2] == [";"]:
                pop()
                pop()
            while peek() != "]":
                result.append(value())
                if peek() == ",":
                    pop()
            pop()
            return result
        if token.startswith(('"', "'")):
            return string(token)
        if token in ("true", "false"):
            return token == "true"
        if NUMBER.fullmatch(token):
            # Keep bare integer tokens as integers, including long NBT values.
            n = token[:-1] if token[-1] in "bBsSlLfFdD" else token
            return float(n) if any(c in n for c in ".eE") else int(n)
        if token in ("}", "]", ":", ",", ";"):
            raise ValueError(f"Unexpected SNBT token {token}")
        return token

    result = value()
    if peek() is not None:
        raise ValueError("Trailing SNBT data")
    return result


def esc(value):
    return html.escape(str(value), quote=True)


def geometry(chapter):
    nodes = {}
    for quest in chapter["quests"]:
        qid = str(quest["id"])
        if qid in nodes:
            raise ValueError(f"Duplicate quest ID {qid}")
        size = float(quest.get("size", chapter.get("default_quest_size", 1)))
        x, y = float(quest["x"]), float(quest["y"])
        if not all(math.isfinite(v) for v in (size, x, y)) or size <= 0:
            raise ValueError(f"Invalid quest geometry: {qid}")
        icon = quest.get("icon", "")
        if isinstance(icon, dict):
            icon = icon.get("id", "")
        nodes[qid] = dict(x=x, y=y, w=size, h=size, icon=icon,
                          shape=quest.get("shape", chapter.get("default_quest_shape", "rsquare")),
                          optional=quest.get("optional", False),
                          hide=quest.get("hide_dependency_lines",
                                         chapter.get("default_hide_dependency_lines", False)),
                          parents=[str(p) for p in quest.get("dependencies", [])])
    images = []
    for item in chapter.get("images", []):
        x, y, w, h, angle = [float(item.get(k, 0))
                              for k in ("x", "y", "width", "height", "rotation")]
        if not all(math.isfinite(v) for v in (x, y, w, h, angle)) or min(w, h) <= 0:
            raise ValueError("Invalid chapter image geometry")
        images.append(dict(x=x, y=y, w=w, h=h, angle=angle, icon=item["image"]))
    return nodes, images


def box(node):
    w, h = node["w"], node["h"]
    angle = math.radians(node.get("angle", 0))
    dx = (abs(w * math.cos(angle)) + abs(h * math.sin(angle))) / 2
    dy = (abs(w * math.sin(angle)) + abs(h * math.cos(angle))) / 2
    return node["x"] - dx, node["y"] - dy, node["x"] + dx, node["y"] + dy


def overlap(a, b):
    return max(a[0], b[0]) < min(a[2], b[2]) and max(a[1], b[1]) < min(a[3], b[3])


def section_bounds(nodes, groups):
    """Review-only envelopes around explicit semantic groups, not gameplay gates."""
    sections = {}
    for qid, label in groups.items():
        if qid not in nodes or not isinstance(label, str) or not label.strip():
            raise ValueError(f"Invalid section assignment: {qid}")
        sections.setdefault(label, []).append(qid)
    result = {}
    for label, members in sections.items():
        bounds = [box(nodes[qid]) for qid in members]
        rect = [min(b[0] for b in bounds), min(b[1] for b in bounds),
                max(b[2] for b in bounds), max(b[3] for b in bounds)]
        result[label] = {
            "members": members,
            "bounds": rect,
            "intruding_nodes": [qid for qid, node in nodes.items()
                                if qid not in members and overlap(rect, box(node))],
        }
    return result


def line_hits(a, b, rect):
    """Open-interior segment/rectangle intersection (boundary touches excluded)."""
    lo, hi = 0., 1.
    for start, end, low, high in zip(a, b, rect[:2], rect[2:]):
        delta = end - start
        if delta == 0:
            if not low < start < high:
                return False
            continue
        enter, leave = sorted(((low - start) / delta, (high - start) / delta))
        lo, hi = max(lo, enter), min(hi, leave)
        if lo >= hi:
            return False
    return lo < hi


def visible_edges(nodes):
    return [(p, q) for q, n in nodes.items() if not n["hide"]
            for p in n["parents"] if p in nodes]


def diagnostics(nodes, images):
    ids = list(nodes)
    boxes = {q: box(n) for q, n in nodes.items()}
    edges = visible_edges(nodes)
    return {
        "quest_count": len(nodes), "image_count": len(images),
        "visible_local_edges": len(edges),
        "unresolved_or_external_dependencies": [[p, q] for q, n in nodes.items()
                                               for p in n["parents"] if p not in nodes],
        "node_overlaps": [[a, b] for i, a in enumerate(ids) for b in ids[i+1:]
                          if overlap(boxes[a], boxes[b])],
        "image_node_bounds_overlaps": [[i, q] for i, image in enumerate(images)
                                       for q in ids if overlap(box(image), boxes[q])],
        "edge_through_node_bounds": [[p, q, other] for p, q in edges for other in ids
                                     if other not in (p, q)
                                     and line_hits((nodes[p]["x"], nodes[p]["y"]),
                                                   (nodes[q]["x"], nodes[q]["y"]), boxes[other])],
    }


class Assets:
    """Resolve only simple PNG textures; no fake claim of Minecraft model rendering."""
    def __init__(self, root, jar_dir=None):
        self.root = root
        self.jars = sorted(jar_dir.glob("*.jar")) if jar_dir else []

    @lru_cache(maxsize=None)
    def png(self, resource, direct=False):
        if not isinstance(resource, str) or not RESOURCE.fullmatch(resource):
            return None
        ns, path = resource.split(":", 1)
        if any(p in ("", ".", "..") for p in path.split("/")):
            return None
        candidates = [path] if direct or path.startswith("textures/") else [
            f"textures/item/{path}.png", f"textures/block/{path}.png"]
        for name in candidates:
            if not name.endswith(".png"):
                continue
            relative = Path(ns) / name
            local = self.root / "kubejs" / "assets" / relative
            if local.is_file():
                return local.read_bytes()
            member = "assets/" + relative.as_posix()
            for jar in self.jars:
                with zipfile.ZipFile(jar) as archive:
                    try:
                        return archive.read(member)
                    except KeyError:
                        pass
        return None


def texture(data, x, y, w, h):
    uri = base64.b64encode(data).decode("ascii")
    return (f'<image x="{x}" y="{y}" width="{w}" height="{h}" '
            f'href="data:image/png;base64,{uri}" style="image-rendering:pixelated"/>')


def svg_preview(chapter, titles, assets, labels=False, groups=None, reserve_images=()):
    nodes, images = geometry(chapter)
    if not nodes and not images:
        raise ValueError("Empty chapter")
    all_boxes = [box(n) for n in nodes.values()] + [box(i) for i in images]
    left = (min(b[0] for b in all_boxes) - 2) * SCALE
    top = (min(b[1] for b in all_boxes) - 2) * SCALE
    width = (max(b[2] for b in all_boxes) + 2) * SCALE - left
    height = (max(b[3] for b in all_boxes) + 2) * SCALE - top
    report = diagnostics(nodes, images)
    report["fallback_icons"] = []
    report["missing_images"] = []
    report["bounds_units"] = [left/SCALE, top/SCALE, width/SCALE, height/SCALE]
    parts = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{left} {top} {width} {height}" '
             f'width="{math.ceil(width)}" height="{math.ceil(height)}">',
             f'<rect x="{left}" y="{top}" width="{width}" height="{height}" fill="#191a22"/>',
             '<g font-family="sans-serif" text-anchor="middle">']
    for label, section in section_bounds(nodes, groups or {}).items():
        x1, y1, x2, y2 = [v*SCALE for v in section["bounds"]]
        parts.append(f'<g><title>{esc(label)}</title>'
                     f'<rect x="{x1-8}" y="{y1-8}" width="{x2-x1+16}" height="{y2-y1+16}" '
                     'rx="8" fill="none" stroke="#809ac5" stroke-dasharray="5 4"/>'
                     f'<text x="{x1}" y="{y1-12}" text-anchor="start" font-size="12" fill="#b5c9eb">'
                     f'{esc(label)}</text></g>')
    for i, image in enumerate(images):
        x, y, w, h = (image[k]*SCALE for k in ("x", "y", "w", "h"))
        parts.append(f'<g transform="rotate({image["angle"]} {x} {y})"><title>{esc(image["icon"])}</title>')
        data = assets.png(image["icon"], direct=True)
        if data:
            parts.append(texture(data, x-w/2, y-h/2, w, h))
        else:
            report["missing_images"].append(image["icon"])
            parts.append(f'<rect x="{x-w/2}" y="{y-h/2}" width="{w}" height="{h}" fill="#332d42" stroke="#ab8ed0" stroke-dasharray="5 4"/>')
            parts.append(f'<text x="{x}" y="{y}" font-size="12" fill="#e3d8ff">{esc(image["icon"].split("/")[-1])}</text>')
        parts.append("</g>")
        if i in reserve_images:
            x1, y1, x2, y2 = [v*SCALE for v in box(image)]
            parts.append(f'<g><title>Reserved artwork: {esc(image["icon"])}</title>'
                         f'<rect x="{x1}" y="{y1}" width="{x2-x1}" height="{y2-y1}" '
                         'fill="none" stroke="#e2ab78" stroke-dasharray="8 4"/></g>')
    for p, q in visible_edges(nodes):
        a, b = nodes[p], nodes[q]
        parts.append(f'<line x1="{a["x"]*SCALE}" y1="{a["y"]*SCALE}" x2="{b["x"]*SCALE}" y2="{b["y"]*SCALE}" stroke="#a8a1be" stroke-width="2"/>')
    for q, n in nodes.items():
        x, y, size = n["x"]*SCALE, n["y"]*SCALE, n["w"]*SCALE
        title = titles.get(q, q)
        icon = n["icon"]
        parts.append(f'<g><title>{esc(title)} | {esc(q)} | {esc(icon)}</title>')
        color = "#bca4f6" if n["optional"] else "#f4c16c"
        shape = n["shape"]
        if shape == "circle":
            parts.append(f'<circle cx="{x}" cy="{y}" r="{size/2}" fill="#363144" stroke="{color}" stroke-width="2"/>')
        elif shape == "diamond":
            points = f'{x},{y-size/2} {x+size/2},{y} {x},{y+size/2} {x-size/2},{y}'
            parts.append(f'<polygon points="{points}" fill="#363144" stroke="{color}" stroke-width="2"/>')
        else:
            radius = size/6 if shape == "rsquare" else 0
            parts.append(f'<rect x="{x-size/2}" y="{y-size/2}" width="{size}" height="{size}" rx="{radius}" fill="#363144" stroke="{color}" stroke-width="2"/>')
        data = assets.png(icon)
        if data:
            parts.append(texture(data, x-size*.35, y-size*.35, size*.7, size*.7))
        else:
            report["fallback_icons"].append(q)
            short = str(icon).split(":")[-1].split("/")[-1] or title
            letters = "".join(word[0] for word in re.split(r"[_ -]+", short) if word)[:3].upper()
            parts.append(f'<text x="{x}" y="{y+size*.11}" font-size="{size*.29}" fill="#f4edff">{esc(letters)}</text>')
        if labels:
            short = title if len(title) <= 38 else title[:35] + "..."
            parts.append(f'<text x="{x}" y="{y+size/2+14}" font-size="12" fill="#e6e2f1">{esc(short)}</text>')
        parts.append("</g>")
    parts.extend(["</g>", "</svg>"])
    return "\n".join(parts) + "\n", report


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("chapter", type=Path, help="Generated chapter SNBT")
    parser.add_argument("--root", type=Path, default=ROOT)
    parser.add_argument("--jar-dir", type=Path, help="Optional directory of locally available pinned mod JARs")
    parser.add_argument("--locale", type=Path, help="Override the generated English SNBT locale")
    parser.add_argument("--output", type=Path, required=True, help="Standalone SVG output")
    parser.add_argument("--report", type=Path, help="Optional geometry report JSON")
    parser.add_argument("--labels", action="store_true")
    args = parser.parse_args()
    if args.output.suffix.lower() != ".svg" or (args.report and args.report.suffix.lower() != ".json"):
        parser.error("Output must be .svg; report must be .json")
    locale = args.locale or args.root / "config/ftbquests/quests/lang/en_us.snbt"
    titles = {}
    if locale.is_file():
        # Locale is a generated line-oriented mapping, not a chapter compound.
        for match in re.finditer(r'^\s*quest\.([0-9A-Fa-f]+)\.title:\s*("(?:\\.|[^"\\])*")\s*$', locale.read_text(encoding="utf-8"), re.M):
            titles[match[1]] = json.loads(match[2]).replace(r"\&", "&")
    if args.jar_dir and not args.jar_dir.is_dir():
        parser.error("--jar-dir must exist")
    chapter = parse(args.chapter.read_text(encoding="utf-8"))
    svg, report = svg_preview(chapter, titles, Assets(args.root, args.jar_dir), args.labels)
    for path, content in ((args.output, svg), (args.report, json.dumps(report, indent=2) + "\n")):
        if path:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(content, encoding="utf-8")
    print(f'{report["quest_count"]} quests, {report["image_count"]} images, '
          f'{report["visible_local_edges"]} local edges; '
          f'{len(report["node_overlaps"])} node overlaps, '
          f'{len(report["edge_through_node_bounds"])} edge/node intersections; '
          f'{len(report["fallback_icons"])} fallback icons. Preview only, not client rendering.')


if __name__ == "__main__":
    main()
