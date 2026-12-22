# EMI recipe bridge trial

Tracks [#1121](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/1121), #1120, #1090 and #823. All additions stay outside the installed pack. This is an opt-in comparison for Minecraft 1.21.1, NeoForge 21.1.265, Java 21 and EMI 1.1.24. No server scripts, unlocks, extra crafting recipes or production dependency edits.

## Prepare the comparison

Use Python 3.11+ from the repository root. Start with separately imported disposable copies of the **same** Prism build, closed and with their original BUILD-MANIFEST.json beside the minecraft directory. Keep independent copies of the same test world. Never aim the installer at a live instance or a shared mods directory. Each command writes to the indicated copy only. Nothing starts a game.

```sh
python scripts/qa-surveys/emi_trial.py stage stock  "<stock>/minecraft"
python scripts/qa-surveys/emi_trial.py stage jemi   "<jemi>/minecraft"
python scripts/qa-surveys/emi_trial.py stage tmrv   "<tmrv>/minecraft"
```

| Profile | What changes |
| --- | --- |
| stock | Add the client observer only. Preserve EMI, EMIsemble and the Extra Mod Integrations overrides. |
| jemi | Add [NeoForge JEI 19.57.0.451](https://www.curseforge.com/minecraft/mc-mods/jei/files/9068136) to activate EMI’s bundled JEMI path. JEI supplies native categories and transfer handlers. EMI remains the visible UI. |
| tmrv | Add [TMRV Updated 0.9.4](https://www.curseforge.com/minecraft/mc-mods/tmrv-updated/files/9600357) alone. This file declares both toomanyrecipeviewers and a JEI 19.70.0.469 stub. Do not install actual JEI beside it. |
| guarded | Use the same JEMI candidate with the optional Primal research filter described below. |

The stager checks the Packwiz index chain, nine relevant JARs, ExMI settings and existing viewer providers. It downloads only the selected trial JAR, checks its SHA-512 and NeoForge IDs and refuses to overwrite existing trial files. Use `--jar PATH` for a local copy of the same binary. JEI's digest matches Modrinth RI8WCow6 and CurseForge file 9068136. The TMRV digest was computed from the official CurseForge file and reproduced via both ForgeCDN hosts. No JAR is redistributed. JEI uses MIT and TMRV uses OSL-3.0. Both bundle mezz_config 0.5.12. FML 4.0.45's VersionSupportMatrix accepts 1.21 constraints on 1.21.1, relevant to JEI's upper bound. Verify actual loader behavior during the trial.

## Collect evidence

On an authorized client launch, join the disposable world and wait for EMI to finish indexing. The observer writes JSON locally in `minecraft/kubejs/export/tmm-emi/`. Look for `TMM_EMI` in the client log. A missing report or an error file means the capture is incomplete. The observer makes no inventory moves and exports no player ID or inventory list.

1. Use a character without the specific research. Check the Earthshatter Hammer and Wand Glamour Table via Recipes, Uses and recipe tree. Learn each normally in the same session. Wait for a new index capture after each change. Confirm the second client stays locked, then reconnect and switch worlds. Pair reports by session inside each profile.
2. For each unlocked recipe open a fresh Arcane Workbench with an empty grid, a wand and the ingredients. Wait for a handler capture. Click EMI `+` once and leave the filled grid alone until the grid capture appears. The client tests the actual grid against the native recipe and compares slot 10 to the original wand. Repeat with an ingredient missing. Check the disabled button and unchanged inventory by hand. A grid match alone cannot distinguish manual placement from a click. Verify insufficient mana blocks actual crafting, then craft with sufficient mana. Confirm displayed 20 Earth and 40 Moon respectively.
3. Check both Radiant outputs ×4, all Gemcutting costs and the table, Soul Absorber in both general and Forge rituals, and Iron’s Arcane Anvil. Confirm native crafts, costs, rendering, duplicate pages, load/search responsiveness, reconnect and the remaining [family matrix](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/1121#issuecomment-7966336415). The observer inventories every EMI category and checks selected cases in depth. Counts alone cannot establish discovery intent or complete station support.

```sh
python scripts/qa-surveys/emi_trial.py compare "<stock>/minecraft/kubejs/export/tmm-emi" "<jemi>/minecraft/kubejs/export/tmm-emi" "<tmrv>/minecraft/kubejs/export/tmm-emi"
```

Comparison accepts directories or individual JSON files. Exit 1 indicates candidate findings or invalid input, 2 indicates incomplete automated evidence, and 0 means the selected automated checks found no candidate problems. Stock findings establish a baseline. A negative handler simulation needs the missing-ingredient setup above. A visual check of the button, player isolation, crafting and performance remain separate. Keep exports private until reviewed. Remove the trial by discarding the disposable copies.

## If raw JEMI exposes locked Workbench recipes

Run the additional trial on a fresh copy and include its export directory in the comparison. Keep the raw findings.

```sh
python scripts/qa-surveys/emi_trial.py stage guarded "<guarded>/minecraft"
```

This profile reads the loaded Arcane Crafting holders on the client thread and applies the same optional requirement and player check as the Workbench. It publishes a snapshot for the EMI registration worker, hides unresolved Workbench entries and requests an EMI reload when the allowed set changes. No result depends on the player having enough mana. Crafting remains native. The guard targets the pinned KubeJS registration event, EMI registry implementation, JEMI holder and reload manager. Recheck these hooks on updates. Watch the cost of reindexing after research. Do not infer acceptance from the offline simulation or deploy this filter without raw and guarded evidence.

## Repeat the offline checks

```sh
python tests/test_emi_trial.py
java -cp "<rhino-2101.2.7-build.85.jar>" tests/EmiTrialRhino.java
java --add-modules jdk.jdeps --add-exports jdk.jdeps/com.sun.tools.classfile=ALL-UNNAMED scripts/qa-surveys/EmiApiReferences.java "<provider.jar>" "<emi.jar>" "<primal.jar>" "<other-consumer.jar>"
```

The Java 21 reference check reads class files from trusted local consumer JARs including nested JARs. Pass each consumer once. It counts distinct direct JEI API field and method signatures per top-level JAR. It does not execute plugins, prove call reachability, validate mixins or guarantee registration. The Rhino test exercises the actual script with simulated client APIs and Java collection and predicate interop. Keep the first-party recipe display contract in Tyr Library separate from these third-party viewer trials.
