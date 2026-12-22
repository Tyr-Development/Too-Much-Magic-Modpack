# First Lithosphere trial and companion pin handoff

These are inactive Packwiz inputs for [#837](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/837#issuecomment-7673467654), #1086 and #507. No copied world data or JARs. Keep December 20's Tectonic package unchanged. All world tests require separate authorization and disposable new worlds.

## Activation prerequisites

1. Confirm a published immutable Tyr Utilities release containing [the tooltip repair](https://github.com/Tyr-Development/Tyr-Utilities/pull/46), [the pearl hook](https://github.com/Tyr-Development/Tyr-Utilities/pull/48) and [the terrain repair](https://github.com/Tyr-Development/Tyr-Utilities/pull/49). Verify actual release manifest, commit ancestry, asset name, SHA256, size and public verification. Refresh the first-party pin and receipt together. Do not use a CI JAR. Verify the actual release's native Lithosphere audit on its commit. The audit must name Lithosphere and Lithostitched, include the Infinity Cave pin, confirm the semantic router digest in the trial contract and report dimension min_y -128, height 640, logical_height 640. A Tectonic audit alone cannot certify this.
2. For the terrain comparison replace Tectonic with Lithosphere 1.9 (Modrinth iv9jp2k9 / U5WCfdKO, native mr_lithosphere). Use this directory's infinity-compat.json for both manifest and indexed config/tyr-infinity-compat.json. Keep the existing four other providers unchanged. Check the old provider is absent. Keep Streams as a separate variable. Reconcile scope with #431 before launch.
3. For #1086 take VanillaBackport 1.2.2 (CF file 9318571) with Platform 1.4.2 (9318519) on both sides. In config/tyr-utilities-compatibility.toml preserve all existing flags and set disableBackportPearlTickets = true. For #507 set inventoryBookFix = true with Improvable Skills 21.0.2. Remove the standalone tooltip test JARs and diagnostic packs from the test instance.
4. Record exact pins in manifest/mods.json, mods/ and required_mod_ids. Reconcile the scheduled entries under #1132 with the linked acceptance evidence and the new Utilities release. Relock index.toml and pack.toml. Re-run receipt, installer, source and inventory checks. Unresolved selections still hold dispatch.

## Offline reproduction

From the repository root, put only the five exact local provider archives listed in this trial's JSON in an isolated directory. Run `python3 scripts/generate_infinity_compat.py --mods /path/to/trial --contract docs/qa/trials/lithosphere/infinity-compat.json`. The expected SHA256 is `018c885f7354b8262f4a0bf594d166622cb3435e4f3c7138e5273341f64349ed`. The in-memory Utilities pack supplies the private deep-climate graph and dimension at runtime. A standalone router would be incomplete, so output to disk is disabled for this profile.

## Gameplay checks after authorized installation

- **QA431-terrain** · Compare identical seeds and locations in fresh worlds. Record surface and cave biomes, entrances, bedrock, aquifers near -123, ore and structure continuity, terrain across -64 through -48, Alex's caves, spawn timing, chunk generation cost and reload. The December 20 baseline is historical. Use a matched tall Tectonic control before attributing differences solely to the terrain mod.
- **VB-A02 / VB-C01** · With ticket suppression on, verify pearls still fly and teleport. Monitor pearl tickets during chunk crossing, dimension transfer, logout, login and restart. Confirm an ordinary unloaded chunk does not stay loaded from the pearl. Verify an FTB forced chunk stays loaded. Retest bundle nesting and copper chest protections. Compare the disabled switch in a disposable control only.
- **BUG-021 / C02** · Check Night, Rain, Claim Manager, Shift, ordinary items, book hover and clicks, and reopening inventory. Record exact installed hashes and evidence on #431.
