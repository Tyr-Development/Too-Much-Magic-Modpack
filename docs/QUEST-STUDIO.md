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
