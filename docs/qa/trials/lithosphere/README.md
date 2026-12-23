# Lithosphere QA trial and companion checks

[Terrain trial #837](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/837) selects Lithosphere 1.9 in place of Tectonic on both sides. The December 20 Tectonic package remains the historical baseline. Use disposable new worlds. Streams is a separate variable.

## Selected inputs

- [Utilities v0.1.4-dev](https://github.com/Tyr-Development/Tyr-Utilities/releases/tag/v0.1.4-dev) supplies the in-memory climate graph, dimension and inventory hook. [Release verification](https://github.com/Tyr-Development/Tyr-Utilities/actions/runs/51374594955) and [TMM native terrain test](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/actions/runs/51374954713/job/158729358804) passed on the same source. The upstream registry control uses Tectonic. Only the separate Lithosphere test demonstrates native loading for this selection.
- The indexed pin and both Infinity Cave contracts match the terrain fixtures here. Keep the four companion worldgen pins unchanged. The effective floor is −128 and both heights are 640. Retest #507 with `inventoryBookFix = true` and Improvable Skills 21.0.2. Remove temporary test JARs and diagnostic packs.
- **Inactive #1086** — The separate seven-provider test adds VanillaBackport 1.2.2 (CF 9318571) and Platform 1.4.2 (9318519). For their own approved activation, install both on both sides, update the roster and target, set `disableBackportPearlTickets = true` alongside existing flags, regenerate locks, then rerun receipt, installer, source and inventory checks.

## Offline reproduction

From the repository root, put only the five exact local provider archives listed in this trial's JSON in an isolated directory. Run `python3 scripts/generate_infinity_compat.py --mods /path/to/trial --contract docs/qa/trials/lithosphere/infinity-compat.json`. The expected SHA256 is `018c885f7354b8262f4a0bf594d166622cb3435e4f3c7138e5273341f64349ed`. The in-memory Utilities pack supplies the private deep-climate graph and dimension at runtime. A standalone router would be incomplete, so output to disk is disabled for this profile.

## Gameplay checks after authorized installation

- **QA431-terrain** · Compare identical seeds and locations in fresh worlds. Record surface and cave biomes, entrances, bedrock, aquifers near -123, ore and structure continuity, terrain across -64 through -48, Alex's caves, spawn timing, chunk generation cost and reload. The December 20 baseline is historical. Use a matched tall Tectonic control before attributing differences solely to the terrain mod.
- **VB-A02 / VB-C01** · With ticket suppression on, verify pearls still fly and teleport. Monitor pearl tickets during chunk crossing, dimension transfer, logout, login and restart. Confirm an ordinary unloaded chunk does not stay loaded from the pearl. Verify an FTB forced chunk stays loaded. Retest bundle nesting and copper chest protections. Compare the disabled switch in a disposable control only.
- **BUG-021 / C02** · Check Night, Rain, Claim Manager, Shift, ordinary items, book hover and clicks, and reopening inventory. Record exact installed hashes and evidence on #431.
