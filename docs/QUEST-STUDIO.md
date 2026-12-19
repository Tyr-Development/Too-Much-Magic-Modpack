# Quest Studio: offline chapter preview

First slice of the owner-approved Dec 14 quest tooling work, tracked in #310 / #820 / #431. This tool reads the **generated** FTB Quests chapter, not the potentially stale layout ledger, and never regenerates quest data. No game launch, mod download, extra Python dependency, or layout rewrite is required.

From the repository root:

```sh
python scripts/render_quest_chapter.py config/ftbquests/quests/chapters/ars_nouveau.snbt --output /tmp/ars-preview.svg --report /tmp/ars-preview.json --labels
python -m unittest discover -s tests -p 'test_quest_preview.py'
```

Open the standalone SVG in a browser; hover a node to see its localized title, ID and icon. For visual inspection in an environment without SVG display, rasterize the SVG with an available SVG renderer (e.g. Inkscape or CairoSVG); those tools are optional and not installed/downloaded by this script. Omit `--labels` for an icon-focused map. Use `--jar-dir /path/to/installed/mods` to embed matching simple item/block PNGs from locally available pinned mod JARs. Local KubeJS quest artwork takes precedence. Unresolved textures use visibly schematic letter icons or dashed image rectangles, listed in the JSON report. If the locale file is absent, quest IDs serve as labels; `--locale` can select an alternative generated locale.

The SVG draws actual source coordinates, declared sizes/shapes (circle/diamond/rounded square, square fallback), optional nodes, visible same-chapter dependencies and image rectangles/rotation. It is **not pixel-identical FTB rendering**: Minecraft model overrides, block models, tint, texture atlases, animation, hidden/reveal state, exact hitboxes/edge routing and draw-layer semantics are not implemented. The report describes overlaps between axis-aligned bounds (conservative for non-square shapes and rotated images), straight dependency lines passing through unrelated quest bounds, external or unresolved dependency IDs, asset fallbacks and overall chapter extents. Hidden dependency lines are not drawn. Image/quest overlap and external dependency references can be intentional: these are review cues, not validation failures.

Use output paths outside the source tree. Results are reproducible from the same chapter, locale and local assets. The tool has no runtime source writers, no CI/build or Packwiz adoption changes, and no permission to mutate quests. Source-only preview tests do not replace the Ars client acceptance case.

Next independently reviewed slices: layout grouping/optimization (evaluate ELK/Graphviz using the real preview and FTB line rendering), authored position proposals with explicit ID-preserving compiler adoption, and richer progression Atlas/quest maps. Do not use automatic layout output as game data without review.

## Automatic proposal baseline (Graphviz)

With a locally installed Graphviz `dot` executable (no automatic download or CI dependency):

```sh
python scripts/propose_quest_layout.py config/ftbquests/quests/chapters/ars_nouveau.snbt --output /tmp/ars-proposal.json --svg /tmp/ars-proposal.svg --labels
python -m unittest discover -s tests -p 'test_quest_layout_proposal.py'
```

The tool uses a left-to-right layered Graphviz graph and converts node centers from plain-output inches to FTB layout units. It deliberately discards Graphviz's routed spline edges: FTB renders its own lines. Report includes exact source SHA-256, observed engine version, ID-keyed positions, before/after node bounds, overlaps, proper straight-line crossings, edge/node intersections, backward edges and total/max straight-line length. All local prerequisites inform ranking, including hidden dependency lines; scores consider only visible local arrows. External dependencies are not added as fictitious nodes. The candidate is an in-memory copy, not an SNBT writer; original tasks, rewards, dependencies, art and IDs remain untouched.

Optional `--hints` accepts a JSON object:

- `groups`: persistent quest ID → human-readable section name. Groups become Graphviz clusters; both preview SVGs draw dashed section envelopes with labels. The report identifies unrelated nodes intruding into each rectangle. These are author-supplied semantic groups, not inferred gameplay lanes or new dependencies.
- `pins`: quest ID → exact center `[x,y]` in FTB units. These override automatic positions and are never moved by collision repair.
- `reserve_images`: zero-based chapter image indices to keep clear of quest nodes. Select illustrations, headers and section art; omit intentional backdrop images. Rotated images reserve their conservative axis-aligned bounds.
- `image_pins`: string image index → exact proposed center `[x,y]` (optional). Other image fields never change. Indices refer to the exact source chapter hash recorded in the report, not a persistent artwork identity. If omitted, all image centers stay unchanged.
- `ranksep` and `nodesep`: positive Graphviz spacing in inches (default 1.25 and 0.65); use these to experiment with aspect ratio and density without changing quest sizes.

After applying pins, this pass shifts only colliding unpinned nodes to the nearest clear axis-aligned alternative, preferring to preserve the left-to-right rank on tied distances. It is deterministic, but not a globally optimal layout. Conflicting exact pins remain visible in diagnostics rather than being overridden. Reserved image/node and straight-line/image intersections are reported by index and quest ID; lines through art are **not** automatically rerouted, and labels, group envelopes and actual FTB hitboxes still require review. Proposal schema version 2 includes the explicit image position overrides, before/after section bounds and intrusions, unresolved reserved-art contacts and remaining node overlaps. Version 1 is the original position-only proposal.

Supply `--before-svg /tmp/ars-before.svg --svg /tmp/ars-after.svg` for original and proposed views with the same group and reservation annotations. No image or quest positions are written to runtime source; previews and JSON are the entire deliverable. Grouping remains experimental; no ELK or center-out engine yet. The engine executable is user-supplied and version-reported, not a new repository dependency or CI pin. Ordinary tests mock the engine; a real-Ars test runs where Graphviz is installed and explicitly skips otherwise.

**Initial comparison (Dec 14, integrated chapter blob `057f3a26371cd85180890f99362dfeacef5a4b0d`, Graphviz 2.42.4):** independent local geometry experiment using the actual 82 quest positions, sizes, 81 local edges and four image rectangles, and the same DOT/score parameters. Original versus unconstrained proposal: 96 → 0 proper edge crossings, 72 → 18 edge-through-node bounds intersections, 1622.434 → 672.231 total visible edge length, 102.6 × 45 → 33.878 × 88.194 node extent; zero node overlaps in both; unchanged image rectangles intersect 12 proposed nodes. Schematic raster inspection shows the graph becomes too tall, with large unstructured fan-outs from high-degree hubs. This is an algorithmic baseline, **not** an accepted layout or an exact execution of the repo CLI. Need semantic groups and deliberate artwork placement, better aspect ratio and a comparison with ELK layered before choosing a production layout. No runtime chapter edits.

## QS-03 author-assisted layout experiment (Dec 19)

Reproduced the baseline using the actual proposal code and the same Ars chapter blob and Graphviz 2.42.4. The following is **experimental guidance, not an approved Ars layout**. Save as an external hints JSON file:

```json
{
  "groups": {
    "544DB13000040000": "Source",
    "544DB13000050000": "Source",
    "544DB13000320000": "Source"
  },
  "pins": {"544D303000100001": [0, 0]},
  "reserve_images": [0, 1, 2, 3],
  "image_pins": {"0": [20, -40], "1": [50, -15], "2": [50, 0], "3": [50, 15]},
  "ranksep": 1.8,
  "nodesep": 0.3
}
```

```sh
python scripts/propose_quest_layout.py config/ftbquests/quests/chapters/ars_nouveau.snbt --hints /tmp/ars-hints.json --output /tmp/ars-proposal.json --before-svg /tmp/ars-before.svg --svg /tmp/ars-after.svg
```

| Geometry metric (82 nodes, 81 visible edges) | Original | Unconstrained dot | Group, reserved art, tighter spacing, explicit art centers |
| --- | ---: | ---: | ---: |
| Node overlaps | 0 | 0 | 0 |
| Image/node overlaps | 0 | 12 | 0 |
| Proper straight-line crossings | 96 | 0 | 0 |
| Edge-through-node intersections | 72 | 18 | 8 |
| Total edge length (FTB units) | 1622.434 | 672.231 | 604.598 |
| Node extent (FTB units) | 102.6 × 45 | 33.878 × 88.194 | 42.766 × 62.166 |

Holding original art centers fixed instead produced zero art/node overlaps but three visible edges crossing reserved art with the tighter spacing and Source group. Explicit art relocation eliminates those intersections in this experiment. The rerendered schematic SVG is clearer, but the graph still has a tall apparatus fan-out and only one trial semantic group; real assets were not loaded in this experiment. Additional authored sections, archetypes, ELK comparison and actual FTB client calibration remain outstanding. Do not promote any of these coordinates as production artwork/layout without that review and separate compiler adoption.

## Eight lanes in Ars Nouveau and convergent paths in Theurgy

Run these from the repository root. Both recipes read the generated chapter and write proposals outside the source tree. The Ars recipe works with Python alone. The Theurgy comparison also uses a local Graphviz installation.

```sh
python scripts/propose_quest_layout.py config/ftbquests/quests/chapters/ars_nouveau.snbt --hints docs/examples/ars-nouveau-lanes.json --output /tmp/ars-lanes.json --svg /tmp/ars-lanes.svg
python scripts/propose_quest_layout.py config/ftbquests/quests/chapters/theurgy.snbt --hints docs/examples/theurgy-groups.json --output /tmp/theurgy-groups.json --svg /tmp/theurgy-groups.svg
```

### Authoring a lane

Use [the Ars example](examples/ars-nouveau-lanes.json) when the author already knows where branches should sit. Each named lane has one or more columns. Each column has a `center` in FTB units and a top-to-bottom list of stable quest `ids`. The optional positive `step` is center spacing in FTB units and defaults to 2. A column centered at [4, 0] with two quests and a step of 4 places them at [4, -2] and [4, 2].

List shared quests separately under `pins`. Every quest must occur exactly once across columns and pins. Adding or removing a quest requires revisiting the example. Keep each image index aligned with the input chapter and review the recorded source hash before using a proposal. Authored coordinates stay fixed even when they conflict with reserved artwork. Inspect the report for overlaps, outside quests inside a section, reserved image contacts, backward edges and `crossing_pairs`. Each crossing identifies two [parent ID, child ID] pairs. Shared endpoints and collinear lines are excluded. The tool does not route lines or calculate the space taken by text labels.

Use `groups`, `ranksep` and `nodesep` only for automatic placement. In that mode Graphviz chooses positions before the existing pin and collision pass. A complete `lanes` recipe bypasses Graphviz, including its version check.

### Measured results

Trial inputs came from TMM integration commit `11047879ac8c4af10214d4b4269ad88026382ba3`. Automatic comparisons used Graphviz 2.42.4. Width and height cover quest bounds only.

| Ars layout | Proper crossings | Lines through unrelated quests | Total line length | Width × height |
| --- | ---: | ---: | ---: | ---: |
| Chapter as shipped in source | 96 | 72 | 1622.434 | 102.6 × 45 |
| Previous one-group experiment | 0 | 8 | 604.598 | 42.766 × 62.166 |
| Eight Graphviz groups | 0 | 6 | 647.153 | 42.766 × 71.89 |
| Eight authored lanes | 0 | 0 | 587.421 | 44.3 × 45.425 |

For the eight-group baseline, use the previous one-group hints and replace only `groups` with the ID-to-lane mapping from the Ars example, in the order Spellcraft, Source & control, Elements, Storage & logistics, Equipment & travel, Spell gear, Helpers & spirits, Rituals. The six shared quests stay outside groups. The authored version also moves the four images to frame the new layout. All 82 quest IDs and 81 edges survive. Zero quests overlap or intrude into another section, and zero nodes or visible edges touch the interiors of reserved image bounds. The Enchanting Apparatus still has 19 direct successors. Check this fan of lines at normal and reduced zoom in a future authorized client test.

Every non-root Ars quest in this snapshot has a single recorded parent. [Theurgy](examples/theurgy-groups.json) exercises four joins with 20 quests and 24 edges. The incubator has three incoming lines. Grouping shortens total line length from 138.394 to 87.645 with no node collisions or lines through unrelated nodes. One crossing remains between sulfur → incubator and salt → digestion. Review that pair before accepting a layout. Theurgy image positions stayed fixed. Neither experiment changes prerequisites, unlock logic, task or reward data. The runtime compiler has not adopted either proposal.
