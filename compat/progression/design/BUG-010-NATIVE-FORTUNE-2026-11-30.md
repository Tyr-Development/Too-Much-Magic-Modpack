# BUG-010 — native Fortune loot context

Owner implementation request, Nov 30 Phoenix. #966 / #911 / #271 W2-M12; writer: Progression bug fixer. MC 1.21.1, NeoForge 21.1.265, Java 21, Mojang mappings. Base 46f042361bc784fd157515bc38a13c0ecfc3558b. Independent repair from #961–963; no path data or balance change.

## Evidence

Integration pins EvilCraft 1.21.1-1.2.102. Matching upstream tag:
- https://github.com/CyclopsMC/EvilCraft/blob/1.21.1-1.2.102/src/main/resources/data/evilcraft/loot_table/blocks/dark_ore.json (blob db49745a1a812561396ee3e0f4003af9370098bc).
- https://github.com/CyclopsMC/EvilCraft/blob/1.21.1-1.2.102/src/main/resources/data/evilcraft/loot_table/blocks/dark_ore_deepslate.json (blob 5fde007a45ae872bb629c96869b804e5922060a7).

Both have a separate crushed gem pool with native match_tool predicates requiring Fortune >=1 and no Silk Touch, then uniform_bonus_count. The old formula-only hook cannot satisfy that condition. Owner observed 0/11 dust on fist vs 15/15 on native enchanted Manasteel. Exact pinned JAR was not inspected (network unavailable in local environment); upstream tagged source inspected. Standard vanilla Fortune control remains necessary.

## Implementation

Reuse NativeHarvest's existing actor/level/position scope and Block.getDrops wrapper. Evaluate the existing legacy and configured Fortune levels against the real empty hand and legal barehand harvest; attach the level to an ephemeral earned material representative, or an untyped stick carrier if no material representative exists. Do not mutate inventory, event tool, permissions, XP or world, reroll or add items. Silk and shears take precedence; new context excludes block entities and requires a live authoritative player. Exact stack identity and origin suppress the existing ApplyBonusCount fallback when Fortune is already materialized. Restrict legacy fallback to the actual Fortune enchantment (Mojang 1.21.1 ApplyBonusCount.enchantment field); other enchantment formulas remain native. Existing non-materialized contexts retain their formula-only behavior; expanding native held-tool/Gilded or native claw contexts is out of this repair's scope. A neutral nonempty carrier is visible to arbitrary mod item predicates; no pickaxe/shears identity is fabricated without an earned material representative. No guarantees for mods that inspect actual equipment outside native loot parameters.

## Review / QA

A: exact upstream loot predicates and source inspection; three JUnit formula guard cases; exact-head quick CI required. Tests do not boot loader or execute EvilCraft loot tables.
C: on next authorized integrated candidate, 15 natural ordinary and deepslate Dark Ore each at barehand Fortune III, zero Fortune, real vanilla Fortune III pickaxe and Silk Touch (separate controls), confirm positive Fortune produces at least one crushed gem per ore and at most four absent other modifiers; zero Fortune yields no crushed gems; Silk yields ore only. Compare native vs barehand vanilla diamond/coal and other mod ores at same Fortune level over enough rolls, inspect empty hand and no added item, no extra XP or second roll. Check shears mode, actual held tools, insufficient harvest tier, unauthorized/newbie player, canceled breaks, relog and vein mining secondary breaks. Record exact candidate and actual counts. No build authorized.

Coordination: #913 overlaps NativeLootBonuses configuredFortune and NativeHarvest. Reconcile its native_mining capability without losing the shared barehand selection calculation or double-adding materialized Fortune; native claw materialization is a separate scope. #931 may overlap NativeHarvest receipt changes; retain both. #961–963 remain independently reviewable. Designated progression writer handles integration.
