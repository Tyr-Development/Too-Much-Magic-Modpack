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

Optional `--hints` accepts JSON such as `{"groups":{"544D303000100001":"orientation"},"pins":{"544D303000100001":[0,0]}}`. Groups become Graphviz clusters; exact pins override centers after automatic arrangement and can introduce collisions or backwards edges. Treat the report as review feedback, not automatic acceptance. Existing artwork is deliberately left in place, so art may need rearrangement. Grouping is experimental; no cluster panel artwork or ELK engine integration yet. The engine executable is user-supplied and version-reported, not a new repository dependency or CI pin. Ordinary tests mock the engine; a real-Ars test runs where Graphviz is installed and explicitly skips otherwise.

**Initial comparison (Dec 14, integrated chapter blob `057f3a26371cd85180890f99362dfeacef5a4b0d`, Graphviz 2.42.4):** independent local geometry experiment using the actual 82 quest positions, sizes, 81 local edges and four image rectangles, and the same DOT/score parameters. Original versus unconstrained proposal: 96 → 0 proper edge crossings, 72 → 18 edge-through-node bounds intersections, 1622.434 → 672.231 total visible edge length, 102.6 × 45 → 33.878 × 88.194 node extent; zero node overlaps in both; unchanged image rectangles intersect 12 proposed nodes. Schematic raster inspection shows the graph becomes too tall, with large unstructured fan-outs from high-degree hubs. This is an algorithmic baseline, **not** an accepted layout or an exact execution of the repo CLI. Need semantic groups and deliberate artwork placement, better aspect ratio and a comparison with ELK layered before choosing a production layout. No runtime chapter edits.
