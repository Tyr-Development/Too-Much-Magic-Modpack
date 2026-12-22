# Atlas mod research intake — live magic roster and new approvals

**Updated 2026-11-24 from the current `test/full-integration` manifest and Packwiz index.** This is a **resumable Atlas research queue**, not a release plan, implementation task, ratings table or gameplay-test list. It closes the intake gap after the new mod selections: **Arcane Archives: Reborn** and **Aura Cascade Reimagined** were indexed in the modpack but missing from Atlas; **Aquamirae & Nouveau** and **Unicorn Academy: Bonded Magic** likewise lacked standalone Atlas entries. The older [Mod Comprehension INDEX](../mod-comprehension/INDEX.md) still represents an older 2026-11-15 roster snapshot. Consult the [Atlas index](README.md) and [Atlas issue #410](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/410) before starting work.

**Current progress:** Arcane Archives 1.0.2 has completed its [binary/source-backed 29-axis capability dossier](mods/arcane-archives-reborn.md) and [exact release JAR census](inventories/arcane-archives-reborn-1.0.2-pinned-jar-census.md): all 34 recipes, 40 guide entries, 24 advancements, registered items/blocks and core source behavior. **Arcane Archives, Aura Cascade Reimagined, Astral Sorcery, JAWR, Goety, Mahou Tsukai, Forbidden & Arcanus, Hexerei, Hexcasting, Psi + PsiTweaks, Eidolon: Repraised, Embers Re-Ignited, Enchanted: Witchcraft, Feywild, Pastel, Scriptor Magicae, Totemic, Reliquary Reincarnations, ProjectE and Apotheosis family are research COMPLETE, not QA tested. Summoning Rituals excluded by owner decision (#748); proposed next Goety Cataclysm (focused addon).**

**Evidence and status:** [`manifest/mods.json`](../../manifest/mods.json) records the exact named selections, versions, `enabled_in_pack` and release status. [`index.toml`](../../index.toml) plus the respective `mods/<packwiz_slug>.pw.toml` file confirm every entry **in the four sections below** has an indexed Packwiz source at this snapshot. **Indexed means selected/source-pinned, not gameplay-verified.** Queued entries may lack their own `docs/mod-capabilities/mods/<manifest-id>.md` dossier; some have coverage in parent family dossiers or Mod Comprehension—reuse it. Refresh the current live roster and profile paths before beginning any research. "Priority" here means **work intake order**, not mod quality or importance.

**Owner-defined boundary:** The Atlas researches released third-party mod capabilities from exact JAR/source/data/guide evidence. Normal released-mod behavior is presumed to function. No automatic game testing, redesign, recipe changes, FTB quest implementation or pack integration is authorized. Escalate only a genuine source ambiguity that cannot be resolved through further inspection or an actual pack-specific cross-mod operation with unresolved input/output semantics.

## 1. New major magic systems — first Atlas research targets

| Manifest ID | Mod | Manifest version | Release designation | Atlas research scope |
| --- | --- | --- | --- | --- |
| `arcane-archives-reborn` | [Arcane Archives: Reborn](mods/arcane-archives-reborn.md) | `1.0.2` | **Atlas source/binary COMPLETE** | **DONE** — exact 1.0.2 published JAR hash, [34 recipes/40 Tome pages](inventories/arcane-archives-reborn-1.0.2-pinned-jar-census.md), 29 axes, 27 research-only source nodes, concrete 32,768-item Trove/16-bucket Tank capacities and upgrade tiers, code-backed search/routing/ownership. **No gameplay validation required for Atlas completion.** |
| `aura-cascade-reimagined` | [Aura Cascade Reimagined](mods/aura-cascade-reimagined.md) | `0.2.1+1.21.1` | **Atlas research COMPLETE** (experimental release) | **DONE** — exact JAR hash, 29 axes, 36 instructional nodes; Miner tag interaction belongs to integration. |

## 2. New magic addons and newly selected player-facing magic — deferred behind major systems

| Manifest ID | Mod | Manifest version | Release designation | Atlas research scope |
| --- | --- | --- | --- | --- |
| `aquamirae-nouveau` | Aquamirae & Nouveau | `0.1.3` | Exact JAR verified | **COMPLETE** — [family dossier](mods/aquamirae.md), [evaluation](mods/aquamirae-evaluation.md), #869. Native bridge and practical steps; downstream TMM interactions separate. |
| `unicorn-academy-bonded-magic-unofficial` | Unicorn Academy: Bonded Magic (unofficial) | `1.21.1-1.0.0` | Experimental | Source-grounded bonding, magic abilities/flight, gates and world content. Experimental release; do not infer whole-game behavior from inclusion metadata. |
| `occult-cooking` | Occult Cooking | `1.0.1` | Verified release pin | Native Occultism cooking recipe/effect interface. Treat as focused addon unless its source has a substantial independent progression. |

## 3. Major standalone magic systems — active priority queue

| Manifest ID | Mod | Manifest version | Release designation | Atlas research scope |
| --- | --- | --- | --- | --- |
| `astral-sorcery` | [Astral Sorcery](mods/astral-sorcery.md) | `AstralSorcery-2.0.3.59` | **Atlas research COMPLETE** (experimental release) | **DONE** — version-matched source + prior exact JAR resource audit, 29 axes, 47 lessons. |
| `witchery-remake` | [Just Another Witchery Remake](mods/witchery-remake.md) | `witchery-0.5.39+mc1.21.1` | **Atlas research COMPLETE** | **DONE** — exact JAR SHA512 and bytecode, 29 axes, 68 lessons, both independent 10-level how-tos, guide unlock conditions. TMM overrides separate. |
| `goety` | Goety — The Dark Arts | `goety-3.2.3` | Research COMPLETE — [dossier](mods/goety.md), #668 | Soul energy, servants, rituals, spells, gear, bosses and native unlock sequence. |
| `mahou-tsukai` | Mahou Tsukai | `mahoutsukai-1.21.1-v1.36.31` | Research COMPLETE — [dossier](mods/mahou-tsukai.md), #671 | Mana, circles, rituals, spell effects, material costs and actual utility/resource loops. |
| `forbidden-arcanus` | Forbidden & Arcanus | `forbidden_arcanus-2.6.1` | Research COMPLETE — [exact-JAR dossier](mods/forbidden-arcanus.md) | Native magical materials, ritual workstations, unlocks, resource costs and effects. |
| `hexerei` | Hexerei | `hexerei-0.5.0.3` | Research COMPLETE — [exact-JAR dossier](mods/hexerei.md) | Brooms, cauldrons, ingredients, mixing, witchcraft and magical utilities. |
| `hexcast-neoforged` | HexCast NEOFORGED | `hexcast-neoforged-1.21.1-0.11.1-19+neoforge.1.21.1` | Research COMPLETE — [exact-JAR dossier](mods/hexcast-neoforged.md) | Patterns, media sources, spell programming/casting, costs and tiers. |
| `psi` | Psi | `Psi-neoforge-1.21.1-110` | Research COMPLETE — [exact two-JAR family dossier](mods/psi.md) | Spell programming, resources, casting devices, costs and capabilities; includes PsiTweaks. |
| `eidolon-repraised` | Eidolon: Repraised | `eidolon_repraised-1.21.1-0.5.0.8` | Research COMPLETE — [exact-JAR dossier](mods/eidolon-repraised.md) | Rituals, resource collection, crafting workstations, patron/spell progression and tiers. |
| `embers-re-ignited` | Embers Re-Ignited | `embers-reignited-1.21.1-1.5.9` | Research COMPLETE — [exact-JAR dossier](mods/embers-re-ignited.md) | Ember power, machines, logistics, augmentation and advanced processing. |
| `enchanted-witchcraft` | Enchanted: Witchcraft | `enchanted-neoforge-1.21.1-4.2.7` | Research COMPLETE — [exact-JAR dossier](mods/enchanted-witchcraft.md) | Traditional witchcraft, environmental mutation, poppets, familiars and 47 rite records; retain alongside JAWR. |
| `feywild` | Feywild | `feywild-1.21.1-5.6.4` | Research COMPLETE — [exact-JAR dossier](mods/feywild.md) | 29 axes, 35 lessons, 179 native recipes and 61 Quest Giver records; seasonal companions, automation, courts, trade and wings. |
| `pastel` | Pastel | `Pastel-1.1.5.5` | Research COMPLETE — [exact-JAR dossier](mods/pastel.md) | 29 axes, 60 teaching slices; color tiers, Ink, industry, life, alchemy and Deeper Down finale. WIP gates excluded. |
| `scriptor-magicae` | Scriptor Magicae | `scriptor-neoforge-2.0.14-1.21.1-sgd` | Research COMPLETE — [exact-JAR dossier](mods/scriptor-magicae.md) | 29 axes, 27 lessons; generated vocabulary, authorship, casting modes, reagents and automation. |
| `summoning-rituals` | Summoning Rituals | `summoningrituals-neoforge-1.21.1-3.14.2` | Owner-approved exclusion [#748](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/748) | Excluded from active standalone research; historical framework profile retained. |
| `totemic` | Totemic | `Totemic-neoforge-1.21.1-0.12.18` | Research COMPLETE — [exact-JAR dossier](mods/totemic.md) | 29 axes, 24 lessons, all 14 ceremonies; Extended Totems research #749 separate. |
| `reliquary-reincarnations` | Reliquary Reincarnations | `reliquary-1.21.1-2.0.85.1599` | Research COMPLETE — [exact-JAR dossier](mods/reliquary-reincarnations.md) | 29 axes, 35 lessons; artifact toolbox, alchemy, pedestals and 19 TMM seed recipes. |
| `projecte` | ProjectE + Project Expansion + Energy Converters | `PE1.1.0 / 1.0.6 / 0.1.4` | Research COMPLETE — [three-JAR dossier](mods/projecte.md) | 29 axes, 45 lessons; native EMC industry, exact TMM ritual/gate/converter context. |
| `apotheosis` | Apotheosis + Apothic Attributes, Enchanting, Spawners | `8.9.0 / 2.11.0 / 1.6.4 / 1.4.0` | Research COMPLETE — [four-JAR dossier](mods/apotheosis.md) | 29 axes, 51 lessons, 99 affixes/23 gems and 222 optimized numerical objectives, exact Monk R2 handoff; effective caps separate. |

## 4. Additional addons and encounter-adjacent research

| Manifest ID | Mod | Manifest version | Release designation | Atlas research scope |
| --- | --- | --- | --- | --- |
| `goety-cataclysm` | Goety Cataclysm | `goety_cataclysm-1.21.1-1.8.4` | Verified release pin | Exact addon-specific abilities, rituals/mobs, recipes and parent/child distinction. |
| `psi-tweaks` | Psi: Tweaks and Additions | `psitweaks-1.21.1-0.10.10-hotfix` | Research COMPLETE — [family dossier](mods/psi.md) (experimental release) | Added/changed Psi mechanics including non-Mek fallback research, storage, casting and time. |
| `ars-conflux` | Ars Conflux | `0.1.56` | Exact JAR verified | Library/interface evidence in [Aquamirae family dossier](mods/aquamirae.md), #869; no independent player progression invented. |
| `aquamirae` | Aquamirae | `7.2.13` | Exact JAR verified | **COMPLETE** — [family dossier](mods/aquamirae.md), #869. Native adventure research, not runtime QA. |
| `mowzies-mobs` | Mowzie's Mobs | `1.8.2` | Verified release pin | Native bosses/mobs/abilities, items, encounters and magic-like drops; adjacent, not assumed full magic school. |
| `sons-of-sins` | Sons of Sins | `2.2.1d` | Verified release pin | Source-based encounters and magic-relevant native loot/abilities; no hypothetical ritual content. |
| `the-graveyard` | The Graveyard | `4.0.1` | Verified release pin | Native encounters, world content and any genuine necromancy/magic items. |
| `born-in-chaos` | Born in Chaos | `1.7.6` | Verified release pin | Native mobs/encounters, drops and any source-confirmed magical tools. Hunter taxonomy is downstream. |


## 5. Approved or discussed separately, but not currently Packwiz-indexed

**Doctor Who: Weeping Angels** was selected in [#387](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/387), but no matching record or Packwiz source file appears in the current selected manifest/index as of this snapshot. Its native teleport/dimension behavior may merit a **separate adjacent Atlas research slice after identity/pin reconciliation**; inclusion configuration belongs to the owner/integration workstream, not Atlas. **Runes of Wizardry**, **Thavma** and **Primeva** remain research-only/unresolved candidates according to [#431](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/431); they should not be represented as installed magic mods without a selected, version-compatible release.

## 6. Already covered — avoid redundant Atlas re-research

Existing major Atlas dossiers represent **Eidolon: Repraised, Psi + PsiTweaks, HexCast NEOFORGED, Hexerei, Forbidden & Arcanus, Goety, Mahou Tsukai, JAWR, Astral Sorcery, Arcane Archives, Aura Cascade, Ars Nouveau and its seven already surveyed addons, Botania Revived + Extra Botany Revived, EvilCraft, Iron's Spells 'n Spellbooks, Malum + Gaze, Neo Vitae, Occultism, Primal Magick, Roots Classic and Theurgy**. Some family addons have no individual standalone filename by design; check the parent dossier before assigning new work. Example: Aquamirae & Nouveau needs **new addon-specific** research but no new study of the entire Ars Nouveau spell system.

For the new storage mod, preserve the owner-approved **Arcane Archives early storage → Occultism personal/remote storage → ProjectE endgame transmutation** as a *teaching comparison*, not a mechanical prerequisite or suggested feature trim.

## 7. Research status and next action

Entries are **queued, research-in-progress, or completed with direct source/JAR evidence**, never complete just because they have a manifest entry and never blocked because nobody ran gameplay. **Arcane Archives, Aura Cascade, Astral Sorcery, JAWR, Goety, Mahou Tsukai, Forbidden & Arcanus, Hexerei, Hexcasting, Psi + PsiTweaks, Eidolon: Repraised, Embers Re-Ignited, Enchanted: Witchcraft, Feywild, Pastel, Scriptor Magicae, Totemic, Reliquary Reincarnations, ProjectE and Apotheosis family have completed their native surveys**; proposed next **Goety Cataclysm** (focused addon). Owner priority: standalone magic systems with substantial quest lines first; focused addons/bridges/libraries and encounter-adjacent research deferred, regardless of earlier section order. Evaluate independent systems such as Unicorn Academy on actual chapter scope. Ordinary JEI recipes and nonessential numerical details do not block completion; research progression gates and meaningful operating conditions. No ordinary native gameplay-validation prerequisite remains for completed modules. Section 3 major systems surveyed; proceed to focused addons and encounter-adjacent sections without duplicating active equestrian work. When a profile is complete, link it from [Atlas README](README.md) and record its exact pinned version, research conclusions, source confidence and any truly unresolved mechanics here. Reconcile after every roster promotion/change; do not quietly drop newer modules.

## December 1 integration checkpoint

Aquamirae family #869, Aether #883 and Alex's Caves Continued #912 completed native research; exact versions, evidence and scope limitations in the [Atlas README](README.md) and linked dossiers. These are research-complete, not gameplay-tested. No repeat survey unless pin or material evidence changes.

Bumblezone #937, Twilight Forest family #957 and BetterEnd: New Dawn #958 also completed native research; see the [December 1 Atlas entries](README.md#december-1--completed-adventure-surveys-source-only) for exact versions, linked source dossiers and bounded limitations. All six adventure survey entries are now accounted for; no implied gameplay acceptance or new implementation scope.
