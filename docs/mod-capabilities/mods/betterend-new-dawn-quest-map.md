# BetterEnd: New Dawn — instructional source map

Tracks #410 / #958. Exact pinned BetterEnd21.0.39, BCLib21.0.26, WorldWeaver21.0.25; [native dossier](betterend-new-dawn.md). All 29 displayed native advancement paths from actual JAR, exactly once. 36 proposed lessons, not implemented FTB quests. Prior IDs are suggested instructional dependencies, not additional mechanical gates; optional parallel ritual/metal/ecology branches accessible when materials permit. Native advancement parent is display topology; inventory criteria are possession proxies, not proof of forging, armor equip or a kill. Use manual/observable proxy when custom trigger not supported. Avoid awarding rare gear or materials that bypass intended steps. Use JEI/EMI and native Patchouli ritual guide for ordinary recipes and unusual placements. TMM End access/flight/claim/ore rules separate.

| Lesson BE- | Prior | Route | Native advancement IDs (betterend namespace) | Player instruction | Detection candidate |
|---|---|---|---|---|---|
| 01 | — | core | `betterend:root`, `betterend:enter_end` | Read native advancements and Patchouli ritual guide; enter End under TMM rules. | location + changed_dimension |
| 02 | 01 | core | — | Collect Thallasium raw, Ender Shards, Amber in Amber Land; smelt first ingots, preserve crystal blocks/shards. | possession/manual |
| 03 | 02 | core | — | Build End Stone Smelter; use high-burn fuel, two ore inputs for 3 ingots; ordinary single-input fallback. | craft/possession + output proxy |
| 04 | 02 | core | `betterend:hammer` | Craft initial iron hammer if needed, then obtain Thallasium, Terminite or diamond hammer (iron alone does not satisfy native criterion). | inventory OR 3 |
| 05 | 04 | core | `betterend:thallasium_anvil` | Craft/place Thallasium anvil; input metal and eligible hammer, select matching forge recipe. | inventory; manual use |
| 06 | 05 | core | `betterend:thallasium_plate`, `betterend:thallasium_tool_head` | Forge plate and one head, or sword blade AND handle in sword criterion. Respect material counts and hammer damage. | inventory plate AND separate OR 5 |
| 07 | 01 | core | `betterend:village` | Find End Village in Dust Wastelands/Glowing Grasslands or explore biome ruins for templates. Village display parent all biomes is not visit gate. | native structure location |
| 08 | 07 | optional | `betterend:all_the_templates` | Collect/duplicate eight different template types; retain a copy before smithing. | inventory AND 8; no artificial gate |
| 09 | 06,07 | core | `betterend:thallasium_tool`, `betterend:thallasium_armor` | Assemble a tool and armor piece using appropriate template and materials. Native only requires any one per family. | two inventory OR groups |
| 10 | 05,03 | core | — | Forge Ender Dust from shard or pearl, alloy with iron or Thallasium to obtain Terminite. | item possession/output |
| 11 | 10 | core | `betterend:terminite_anvil` | Craft Terminite anvil, acquire eligible diamond-tier hammer. | inventory + guide |
| 12 | 11 | core | `betterend:terminite_plate`, `betterend:terminite_tool_head` | Forge plate and one head (or sword blade+handle). | inventory plate + OR 5 |
| 13 | 12,07 | core | `betterend:terminite_tool`, `betterend:terminite_armor` | Assemble Terminite tool/armor or upgrade with template; one of each native. | two inventory OR groups |
| 14 | 10,03 | core | — | Alloy Terminite with Netherite ingot for Aeternium; alternate native loot does not prove alloying. | output/possession proxy |
| 15 | 11,14,07 | core | `betterend:aeternium_anvil` | Upgrade Terminite Anvil with Aeternium and template. | inventory |
| 16 | 15 | core | `betterend:aeternium_hammer_head`, `betterend:aeternium_hammer` | Use qualifying Netherite-tier hammer to forge one ingot head; assemble with leather-wrapped stick and template. | two inventory criteria |
| 17 | 16 | core | `betterend:aeternium_plate`, `betterend:aeternium_tool_head` | Forge plate and all five head criteria (sword blade plus handle); each Aeternium forged component uses one ingot. | inventory plate + AND 5 |
| 18 | 17,07 | core | `betterend:aeternium_tool`, `betterend:aeternium_armor` | Assemble all five tools and all four armor pieces for actual native criteria. Teach use of individual gear without forcing full collection for other branches. | AND 5 and AND 4 inventories |
| 19 | 01 | optional | — | Find Hydralux in Sulphur Springs, plant on sulphuric substrate under water, harvest petals and roots; obtain Aurora Crystal shards in Aurora caves. | possession/manual |
| 20 | 01 | branch | `betterend:infusion` | Craft center and eight pedestals, place same-level cardinal offsets 3/diagonal offsets 2, insert single items. | inventory; setup manual |
| 21 | 19,20 | branch | `betterend:infusion_finished` | Infuse petal or membrane with four crystal shards, collect result; all ingredients consumed, nearby credit not ownership. | native completion |
| 22 | 21 | optional | — | Fixed enchant books: Enchanted Petal plus lapis and named catalysts; teach Mending, Fortune, Resonance, Swift Sneak alternative pattern. | output proxy |
| 23 | 22,04 | optional | — | Apply Resonance I/II to actual BetterEnd hammer, use safe area 27/125 attempts and sneak single block; claim integration separate. | enchantment predicate/manual |
| 24 | 21,13 | optional | — | Infuse four Crystalite armor pieces; fixed output not component-preserving, compare individual effects and full set. | inventory/guide |
| 25 | 21 | branch | — | Craft six Eternal Crystals and required Runed Flavolite to restore generated frame. | possession/guide |
| 26 | 01 | branch | `betterend:portal` | Locate eternal_portal structure in eligible End biome; actual visit, no mandatory metallurgy gate. | native location |
| 27 | 25,26 | branch | `betterend:portal_on` | Repair six-pedestal frame, insert keys, wait 60 ticks for active portal. Native trigger occurs at request, not confirmed creation. | native activation + manual visible result |
| 28 | 27 | branch | `betterend:portal_travel` | Dismount, enter active portal, return End/Overworld. Proximity-based POI selection. | native travel |
| 29 | 21 | optional | — | Obtain vanilla Elytra from End City or village rare loot; craft Crystalite variant with enchanted membranes and amber/shards; Aeternium variant smithing separate. | inventory/guide |
| 30 | 29,14,07 | optional | `betterend:all_elytras` | Collect vanilla, Aeternium-armored and Crystalite Elytra (three separate acquisitions); compare durability/armor and full-set tradeoff. | inventory AND 3 |
| 31 | 21 | optional | — | Build Respawn Obelisk, use six Amber Gems to set spawn; no claim of death prevention or required intentional death. | possession/manual |
| 32 | 01 | optional | — | Shear mature wild Silk Moth Nest; craft Hive with matrix and Tenanea; allow moth returns, shear for silk and make string. | possession/manual |
| 33 | 01 | optional | — | Cultivate berry crops, End Lily, Hydralux, lotus and mushrooms on native substrates; fish/cubozoa and food/jelly. | possession/manual |
| 34 | 10 | optional | — | Brew End Veil from Awkward + Ender Dust, extend with redstone; Murkweed Night Vision. Compare helmet enchant. | potion possession/manual |
| 35 | 01 | optional | — | Explore Smaragdant caves, cultivate budding crystal shards, use four shards for block; native construction materials. | possession/manual |
| 36 | 01 | optional | `betterend:all_the_biomes` | Visit all 27 actual biome IDs (including cave biomes); optional completion, not village or smithing prerequisite. | native 27 AND locations |

Coverage: exact 29 distinct displayed IDs; no missing/extra or duplicate IDs; all dependency references earlier existing lessons. 862 nondisplay records deliberately not represented as native achievements. Actual early armor/head/tool groups OR, Aeternium groups AND; sword criterion two items. Native portal_on early request and infusion nearby completion are not proof of exclusive player ownership. No quest/runtime changes.
