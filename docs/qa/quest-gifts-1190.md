# Quest gifts · December 26 · #1190

Compare with `4e959c2bd82bdfdfa469793702e2255b8cce7d03`. The [resolved ledger](../../manifest/quest_content_resolved.json) pairs each criterion and prerequisite with its exact item, count and claim ID. The [authoring file](../../manifest/quest_content.json) has the player's instructions. Match by chapter and title. These files remain the source of truth.

## What changed

| Across all 61 chapters | Before | After |
| --- | ---: | ---: |
| Quests | 1,161 | 1,161 |
| Quests with a fixed item | 1,123 | 1,123 |
| Fixed grants including extra stacks | 1,124 | 1,124 |
| Distinct item IDs | 266 | 1,010 |
| Quests with at least one item exclusive to them | 138 | 949 |
| Largest number of quests giving the same item | 70 | 10 |
| Gifts matching a direct or alternate item objective, even in part | 4 | 0 |

805 fixed payouts changed in 55 chapters. 789 changed item and 16 changed quantity alone. 153 descriptions changed. `scripts/validate_quests.py` counts owners of each namespaced item in the shipped rewards. It ignores quantity, counts each owner once and divides by **all** quests. Commands, sales, XP and choices earn no variety credit. A four-in-five regression floor implements the owner's request for a large majority. It is a working threshold for this pass.

Three small lapis gifts and the Market emerald could contribute to later tasks. Even a partial quantity now fails validation. Existing fixed claims, passive and manual criteria, map, XP, personal and team flags, special starter supplies, both skips and all 16 sale contracts retain their IDs and behavior. No new progress gates. Leave existing claims intact.

## Why pay these items

Checkmarks record a player's acknowledgement. The 487 revised checkmark gifts assume no verified mastery. Offer material for a small experiment, a provision or a keepsake there. Prioritize equipment and inputs on demonstrated milestones. Avoid granting task outputs, boss parts, research credit or unearned unlocking machines.

| Lesson or earned capability | Fixed gift | Practical use and evidence |
| --- | --- | --- |
| Any rod, then Aquaculture iron, gold, Neptunium | `aquaculture:tackle_box` ×1, then `iron_hook`, `gold_hook`, `double_hook` ×1 each in that namespace | The box saves a separate iron block, ingots and chest. It is preparation for modded rods. Pinned `TackleBoxContainer` and `api.fishing.Hooks` give the three experiments a 20% wear save, +1 luck and a 10% double catch chance respectively. No free rod or catch. |
| Farming for Blockheads Market | `farmingforblockheads:green_fertilizer` ×2 | Test yield on the seed you buy. Saves dye, wheat and nuggets. Pinned recipe and green fertilizer tooltip. The player supplies the trade. |
| Writing a Scriptor tome | `minecraft:glow_ink_sac` ×1 | Deliberate repeat. The next obfuscation exercise explicitly names this spare. Saves a glow squid hunt. |
| Enchanted and Witchery ovens | `enchanted:soft_clay_jar` ×4 then `enchanted:clay_jar` ×4, separately `witchery:clay_jar` ×4 then `witchery:jar` ×3 | Save clay and one firing run. Smelting recipes `enchanted:clay_jar` and `witchery:jar` take different inputs. Enchanted's Modopedia explains fume collection. |
| Spirit Altar, White Chalk, Ritual Altar | `malum:runewood_item_pedestal` ×2, `occultism:sacrificial_bowl` ×2, `primalmagick:ritual_candle_white` ×4 respectively | Support pieces save a second trip for Runewood slabs, ten Otherstone or a candle run. Pinned pedestal and bowl recipes, captured ritual candle recipe. Players still build the apparatus and supply the offering. |
| Psi bullet and Psimetal | `psi:spell_bullet_projectile` ×1 and `psi:cad_socket_large` ×1 | Try another targeting method and fit eight slots. The socket saves two Psimetal and glowstone. Pinned bullet and socket recipes and `psi/cad_component/cad_socket_large.json`. |
| Reliquary essence | `reliquary:empty_potion_vial` ×3 | Draw a small batch without cutting more panes. Pinned recipe has a potions-enabled condition. Confirm the loaded recipe and resulting vial. |
| Aura drop and weather tests | `aura:aura_crystal_white` ×2 and `aura:aura_crystal_blue` ×2 | Refill once, repeat the test in rain. White crystals are ordinary inputs. Blue adds a dye step. See Aura Basics, Aura Colors and the crystal recipes. |
| Thaumaturge recovery, jars and pipes | `minecraft:quartz` ×2, `thaumaturge:label` ×4, `thaumaturge:tube_valve` ×1 | Make slivers, separate aspects and isolate one branch. Saves another trip for quartz and a set of fittings. Check the Thaumonomicon, research conditions and empty label components in play. |
| Replication original, circuit and tank | `minecraft:glass` ×4, ×12 and ×2 | Deliberate repeats for the next recipes. A no-fuel smelting lesson still has ordinary fuel for the comparison. |
| Aquamirae mount and cargo | `minecraft:saddle` ×1 and `minecraft:shears` ×1 | Fit a mount or detach empty storage. Check saddle timing and both cargo compartments. The player still tames and equips the creature. |

## December 26 playtest directions

- Use the two sandwiches as cargo and lunch. Find the starter gift under Ars Elemental's displayed name, Trinkets Pouch, and its control under Open trinkets pouch. Occultism's pinned `ritual/craft_satchel` and Dictionary point to Eziveus’ Spectral Compulsion, a bound Foliot book, wooden chest, two leather, string and silver. Check the [Satchel and Ender Satchel](../mod-capabilities/mods/occultism.md) separately from [Malum pouches](../mod-capabilities/mods/malum.md) and filtered Haversack delivery.
- The plate earns one `hexerei:dried_sage_bundle`. Its tooltip gives the ignition tool. [Hexerei](../mod-capabilities/mods/hexerei.md) and the pinned spawn handler support the natural monster limit. Compare the [Sanctuary consumption record](../mod-capabilities/inventories/ars-nouveau-ritual-charging.md) with the pinned tablet recipe and DenySpawnRitual. No maximum augment radius promised. Written directions leave all task and graph records alone.

## Remaining review by use

- Information, Vanilla, Tips, Skills and the Road use ordinary supplies to rehearse a control, compare stats, label choices or stock a recovery box. Keep the two sticks on Punch a Tree. Use eight edible slices to test grid balancing. Alcohol, horse care, pets and golems use serving pieces, seed, feed, harness storage and repair materials.
- Astral, Botania, Eidolon, EvilCraft, Forbidden, Goety, Hex Casting, Hexerei, Iron's, Mahou, Neo Vitae, Pastel, Roots, Totemic and Embers favor a short second batch, fitting, specimen, test tool or building material for the apparatus in the lesson. Check mod names on lookalike ingredients. For Psi, Hex Casting and Iron's an item in inventory proves neither a spell nor a learned technique.
- Energy, storage, Draconic, ProjectE and Apotheosis use short runs of wiring, controls, labels, staging blocks and unmodified comparison gear. Inspect protected stages separately, especially the Stone ritual, dust tiers, salvage and reactor controls. Use a disposable world for reactor tests.
- Artifacts, Enigmatic Legacy+, Corail, Feywild and expedition chapters use travel rations, route marks, garden samples and mementos. These are weaker fits than an operating input. Check whether each can actually be placed, eaten or used at that point. Prioritize the late Abyss and Voidscape decorations and the color variants in the Bumblezone. Replace a cosmetic when a more useful safe consumable is verified.
- Keep the existing Ars, Theurgy, Friendship, Gateways, Cataclysm and Deeper and Darker contracts. FTB Quests 2101.1.39 `ItemReward.claim` calls `processItems`, which splits at the maximum stack size. Check delivery of both existing unstackable Books and Quills for the Ars Storage Lectern with two free slots.

## Evidence boundaries

Checked the [November 29 registry capture](../registry/2026-11-29-2fb5d1cf/README.md) for Minecraft 1.21.1 and NeoForge 21.1.265. Verified SQLite SHA-256 `e4567509b4485080d858a6a602334303ec973526b653dab830d6540fe4087798`. Used runtime item entries for IDs, stack sizes and starter tag membership, plus recipe records and the native Atlas. Compared 612 task item IDs, three starter tags and 56 quest advancement definitions including 21 direct inventory references. The 12 Ars criteria matched the pinned archive.

| Evidence for revised grants | Count |
| --- | ---: |
| Minecraft in capture | 318 |
| Provider filename in capture matches pack pin | 318 |
| Capture plus item model in hash-checked JAR | 142 |
| Thaumaturge 1.1.1, absent in capture | 27 |

Matched changed providers against [packwiz metadata](../../mods) and checked their pinned archives. Thaumaturge has registry declarations or generated color and material families in `TTItems` and `TTBlocks` plus models and language entries. The full stack limits, tags, registration, components and progression consequences still need loaded verification. A matching filename, model, recipe or historical snapshot alone cannot establish current gameplay. Run the same-build registry gate and the [live cases](LIVE-TEST-INCLUSION-REGISTER.md) before acceptance. No build, world or server run in this pass.
