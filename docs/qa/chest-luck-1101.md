# Luck and chest crowding · #1101

Source review for [#431](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/431) and [#274](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/274), December 30, 2026. The player reported Extra Botany bottles filling roughly half of two Cataclysm End dungeon chests at Luck 37. [#1100](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/1100) limits those injections separately. The other risks below have source evidence. Live frequency, slot loss and balance decisions remain open.

## Where to look first

Values are **expected extra draws**, before the base rolls, entry conditions, count functions, empty results, caps, filling or slot limits. At Luck 0 every value is zero. An ordinary single chest holds 27 slots. A draw may yield zero or several stacks. The ratio to 27 measures pressure before filling.

| Priority and witness | +5 | +37 | +100 | +150.65 | Why it matters |
| --- | ---: | ---: | ---: | ---: | --- |
| 1 · Pastel `chests/wireless_redstone_small` | 20 | 148 | 400 | 600 | Four pools. Three call tiered resources, gems and pigments. The enchanted-book pool alone draws 37 or 38 times at +37. |
| 1 · Graveyard `chests/large_graveyard_loot` | 20 | 148 | 400 | 600 | Four unconditional pools including blocks, metals, pearls and name tags. At +37, 152 draws including base rolls compete with the separate chronicle pool. Desert, medium and swamp also have four scaling pools. |
| 1 · Sons of Sins `chests/sinful_church` | 12 | 92 | 249.5 | 376.12 | The first pool alone averages 93 draws against six single draws for weapons, organs and other rewards. That is about 94% of nominal draws. |
| 1 · Born in Chaos `minecraft:chests/chest_level_3` | 12 | 92 | 249.5 | 376.13 | One pool with valuable gear and enchanted golden apples. Inspect all seven Minecraft-namespace tables from this JAR. |
| 1 · Astral Sorcery `gameplay/shrine_chest` | 12 | 92 | 249.5 | 376.12 | Includes constellation papers, aquamarine and gems. The smaller shrine adds 55 draws at +37. |
| 1 · The Aurorian `chests/runestone/epic` | 10 | 74 | 200 | 300 | Food and enchanted-book draws compete with non-scaling equipment and ingots. Check all four runestone grades. |
| 2 · The Bumblezone `structures/bee_dungeon` | 10 | 74 | 200 | 300 | Nine relevant structure tables. Four have two scaling pools, five have one. |
| 2 · Enigmatic Legacy Plus `chests/spellstone_hut/treasure` | 5 | 37 | 100 | 150 | The common materials pool competes with three other pools including Spellstone rewards. |
| 2 · Goety `chests/shack_potion` | 5 | 37 | 100 | 150 | A count function can roll zero. Measure realized stacks first. |
| 2 · Botania Revived, one injection pool | 2 | 18 | 49.5 | 74.83 | Simple dungeon draws average 11.78 nonempty Botania rewards at +37, about 44% of a single chest before filling. |
| 3 · Apotheosis `chests/chest_valuable` | 0 | 0.92 | 4 | 6.57 | Two uniform 0–0.05 coefficients. Keep rarity selection separate. |

The control values come from the [installed Progression source](https://github.com/Tyr-Development/Tyr-Progression/tree/7f2d32453a20edd0068710f358a48425a092cdf7/src/main/resources/data/tyr_progression/tyr_progression/paths), selected in `manifest/first-party-runtime.json`. Sea Dragon Abyssal Fortune grants 10 × 10. Unarmored Monk Worldly Fortune grants 30 × 5.0216666666666665 after the unlimited milestone. These are independent path controls before gear or other modifiers. Core Luck tops out at two, Gilded Glittering Luck at four. No claim that all paths stack.

## How the chest receives Luck

- The [retained registry research](../registry/2026-11-29-2fb5d1cf/README.md) documents `LootPool.addRandomItems`. Each eligible pool adds `floor(bonus_rolls.getFloat(context) × context_luck)`. For a uniform provider integrate the floor over the scaled interval. At +37 a uniform 0–1 adds 18 draws on average. Multiplying the mean coefficient first would overestimate the result.
- Lootr 1.11.38.127 `DefaultLootFiller` and Pastel 1.1.5.5 `TreasureChestBlockEntity` both pass `Player.getLuck()` to `LootParams.Builder.withLuck` before `LootTable.fill`. Compare fresh, player-generated loot. Reopening a filled inventory and automation without that player context are separate cases.
- Botania Revived 3.0.1 `velrondevs.botania.common.loot.LootHandler.getInjectPool` adds a uniform 0–1 bonus to the outer pool. The six ordinary target paths are abandoned mineshaft, desert pyramid, jungle temple, simple dungeon, spawn bonus chest and stronghold corridor. The remaining three are village temple, toolsmith and weaponsmith. The nested `data/botania/loot_table/inject/simple_dungeon.json` has one roll, no bonus and empty weight 38/100. At +37 the mean is (1 + 18) × 0.62. Changing the inner bonus would do nothing.
- Extra Botany Revived 1.0.4 `ExtraBotanyLootHandler` injects independently into seven of those nine targets. The old simple dungeon snapshot therefore has two scaling pools, totaling 36 extra draws at +37. The #1100 callback limits only Extra Botany units across repeated nested draws. Check both mods in the same run. Keep the SWEM #895/#903 positive control, including the 7.5% dungeon chance in `kubejs/data/swem/loot_modifiers/dungeon.json`.
- The captured Improvable Skills parchment fragment occurs in 590 candidate tables. Its weight is 1 + 60 × Luck against empty weight 10 in a one-roll pool. At +37 the selection probability is 2221/2231, about 99.55%. It cannot fill a chest by multiplying that roll count. Apotheosis tier quality similarly needs review as a selection mechanism.

## Reproduce the inventory

From the pack root run `python tests/test_chest_luck.py` and `python scripts/audit_chest_luck.py --mods /path/to/pinned-jars`. Repeat the directory option for separate caches. Without JARs the command still evaluates historical evidence and lists uninspected pins. It performs no downloads. Use Java 21 `javap -p -c -classpath <provider.jar> <class>` for the methods above. Keep JARs and disassembly outside Git.

The script reads the [Luck shards](../registry/2026-11-29-2fb5d1cf/research/luck-tables) from the 2fb5d1cf capture. Of 615 effective-table witness rows selected by chest path or Bumblezone structure prefix, 72 have 120 positive bonus pools. This includes nested tables and excludes fishing, entities, archaeology and excavation. These rows represent the historical run. The snapshot omitted three tables with serialization failures.

At integration f20dff5f the script checked the Packwiz hashes of 54 of 284 indexed mod files. The ten static source families cover 63 tables and 104 matching bonus pools, all without pool-level conditions. Fifteen reference nested tables. None of those references directly targets another positive pool in this set. Nine additional vanilla targets account for 16 injected pools. No direct changes to these counts appeared in the 14 pack loot tables. Of 206 provider modifier declarations and 20 pack declarations, the keyword screen found only Primal Magick’s `lucky_strike`, a tool enchantment check. Code-defined behavior may still consume Luck. This initial sample flagged 41 classes containing `getLuck`. The expanded sample below supersedes its coverage totals.

<details>
<summary>Verified Packwiz metadata stems for this sample</summary>

apotheosis, apothic-enchanting, aquamirae, ars-nouveau, astral-sorcery, born-in-chaos, botania-revived, bountiful, cataclysm-spellbooks, cloth-config, corail-tombstone, crystalix, curios, discerning-the-eldritch, enigmaticlegacy-plus, evilcraft, extra-botany-revived, farming-for-blockheads, fenns_totemic, forbidden-arcanus, ftb-quests-forge, gateways-to-eternity, geckolib, gleam, goety, hexerei, improvable-skills, irons-spells-n-spellbooks, kubejs, l_enders-cataclysm, lithosphere, lithostitched, lootjs, lootr, mahou-tsukai, neovitae, occultism, pastel, placebo, prefab, primal-magick, q-shop, replication, rhino, scriptor-magicae, sodium, sons-of-sins, swem, thaumaturge, the-aurorian-unofficial-port, the-bumblezone, the-graveyard, twilight-forest, villagerstradingplus.

</details>

## Full pinned inventory at d4ca241a

The final scan verified the Packwiz digests of **285 out of 285 indexed mod files**. This includes the new equipment and graphics providers, Flowerary and all active dependencies. All 63 static tables with positive container bonus rolls match the historical coefficients. The remaining nine historical targets have code-injected pools. No new positive static chest multiplier appeared. The earlier ranking stands.

| Full inventory | Count | Interpretation |
| --- | ---: | --- |
| Static container candidates | 917 | Chest path, chest type or Bumblezone structure prefix. Includes sub-tables and variants. |
| Container definitions with entry quality | 57 | Three new examples are the two Dragon Survival hunter chest definitions and Dungeon’s Delight rotten dungeon. Weight changes alone cannot multiply rolls. |
| Other tables with nonzero bonus candidates | 11 | Includes Aquamirae’s three maze enemies, Goety’s Crone and Heresiarch, Born in Chaos Lifestealer and Apotheosis Treasure Goblin. Test the actual damage source and killer Luck separately. |
| Provider modifier declarations | 488 | One keyword match, the tool enchantment above. A `loot_table/loot_modifiers` subdirectory contains loot tables and must be counted separately. |
| Classes with `getLuck` / `setBonusRolls` | 56 / 11 | Candidate methods, including data generation. Inspect the caller and context before assigning gameplay impact. |
| Unreadable provider loot JSON | 0 | The scan does not descend into nested JARs or establish registry winners. |

The last three bonus-roll class hits are GottschCore's pool wrapper, Puzzles Lib's forwarding builder and Winter Overhaul's entity loot data generator. The last assigns a constant zero. None establishes an additional player chest multiplier. The extra Luck lookups include fishing, attacks and loot bags. Treat code matches as inspection leads, not observed live injections.

**Roster controls**

- Samurai Dynasty 0.1.10 has seven container definitions and fourteen registered modifier entries. In the simple dungeon its mask modifier references `samurai_dynasty:chests/inject/masks_dungeon`. The table draws once with empty weight 60 and 16 unit-weight masks, so about 21.05% of those draws select a mask independent of Luck. The spirit template uses a separate single-item modifier. Its JSON specifies 0.2 random chance. NeoForge 21.1.265 `LootModifier.apply` tests conditions, then `net.veroxuniverse.samurai_dynasty.datagen.loot.ModLootModifier.doApply` tests them again. With independent draws this gives approximately 4% on the matching table. Compare actual template frequency during #1221 QA before considering changes.
- Wizard Samurai 1.5.4.11 has an empty Forge modifier list. Wither Skeleton Tweaks 10.1.1 `WSTLootModifier.doApply` handles skulls by damage source and samples its configured shard chance for eligible kills. No chest multiplier appears there. Flowerary, TerraBlender, AzureLib and Oh The Trees You’ll Grow contribute no container definitions in this sweep.
- Twilight Lootr `TFLootFiller` builds an entity context with server player Luck. Alex’s Caves Hullbreaker and Luxtructosaurus, and Mowzie’s Sculptor pass-test ability, also forward player Luck to a loot context. Check generated rewards separately from ordinary unopened structure chests.
- The pack now has 21 loot tables. The seven caster Gateway additions reference supplies and themed rewards. `irons_spellbooks:randomize_spell` takes a quality **range** inside a function. That field does not enter the numeric entry-weight calculation.

<details>
<summary>Additional metadata stems in the second pass</summary>

aether, alexs-caves-continued, apothic-spawners, ars-additions, artifacts, azurelib, betterend-new-dawn, creature-feature, creeper-overhaul, critters-and-companions, deeperdarker, draconic-evolution, dragon-survival, dungeon-crawl, dungeons-delight, eidolon-repraised, enchanted-witchcraft, enderman-overhaul, enemy-echelons, eternal-starlight, feywild, flowerary, goety-cataclysm, golem-overhaul, infinity-cave, just-another-witchery-remake, lootr-liaison, malum, mowzies-mobs, oh-the-trees-youll-grow, quest-giver, relics, reliquary-reincarnations, reliquified-ars-nouveau, reliquified-artifacts, ribbits, samurai-dynasty, stronger-mobs-below, terrablender, twilight-forest-final-boss-remake, twilight-lootr, voidscape, wither-skeleton-tweaks, wizard-samurai, yungs-better-desert-temples, yungs-better-dungeons, yungs-better-end-island, yungs-better-jungle-temples, yungs-better-mineshafts, yungs-better-nether-fortresses, yungs-better-ocean-monuments, yungs-better-strongholds, yungs-better-witch-huts, yungs-bridges, yungs-extras

</details>

## Proposed follow-ups under #1101

1. For Pastel, Graveyard and The Aurorian, compare a targeted data override retaining base rolls and reducing the identified pool coefficients against the matched controls. Prioritize enchanted books and repetitive common drops. Confirm rare items remain obtainable.
2. For Sons of Sins, Born in Chaos and Astral Sorcery, isolate each high-slope pool. Test lower coefficients with the original weights and conditions. Keep the six independent church rewards intact. Separate vendor changes if balance goals differ.
3. For Botania, capture the seven shared and two independent targets with #1100 enabled. If crowding persists, adjust the outer bonus or bound only the offending nested output using the existing LootJS hook. Select a limit from measured yields. Leave global Luck and unrelated injections alone.
4. During the next approved #274 run, sample unopened matched seeds at each control, once per player and with two Lootr players. Record table, source, effective Luck, rolled units, occupied slots by provider, overflow warning, displaced rare drops and first discovery versus reopen. Check the original Cataclysm report separately. Keep unresolved custom paths and current runtime drift in #1101.
