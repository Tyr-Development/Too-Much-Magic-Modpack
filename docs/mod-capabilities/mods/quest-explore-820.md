# Atlas · written worlds and field expeditions

By heatwaveqc, ChatGPT, and the Too Much Magic contributors.

Source review for #410, #820, #905 and #1219 at `5fc73bc80e5fb5bce46f610380e53af59d87cdf0`. Minecraft 1.21.1 NeoForge, JDK 21 disassembly, ZIP resource inspection and the existing [November registry capture](../../registry/2026-11-29-2fb5d1cf/README.md). Checked exact Drive bytes against each Packwiz download hash below. Registry observations are historical. This is class A evidence. Fresh client, server, save and team acceptance remain open in #274.

## Inkbound

The working home is a separate Inkbound walkthrough because surveying, grammar, binding, return links and transport all have distinct operations. [Current pin](../../../mods/inkbound.pw.toml) is `Inbound-1.0.2-Neoforge-1.21.1.jar`, CurseForge 9829878. Inspect `assets/inkbound/lang/en_us.json` keys starting `guide.inkbound.`, `data/inkbound/modonomicon/books/field_guide`, `data/inkbound/recipe`, `data/inkbound/advancement` and item models. Named Field Guide entries supply the non-grid instructions. No assumption that EMI exposes every JEI category.

| Route | Exact evidence and recovery |
| --- | --- |
| A World in the Margins through A Bookmark at Home | `start.welcome/ink/quill/link`, bottled ink recipes, `surveyors_quill`, `ink_mixer`, `linking_book`. Budget nine ink including the quill. Inspect the first location before linking. Possession does not prove recording. |
| Five Pages of Summer through The First Round Trip | `start.pages/desk/bind/visit`, `writing.grammar`. All five basic traits, both stations, fresh panel, Bookstand, safe return. A previously bound book reopens its own age. No automatic return portal. |
| If You Lose the Book and The Atlas Stays Here | `travel.home/seal`, `writing.persistence`. Compare interrupted and uninterrupted timers, blocked bookmark, save reload and server age cap. No destructive test needed. |
| A Library in Ruins, The Archivist Next Door, Keep the Original | `explore.ruins/treasure/archivist/lexicon`, `collection.folder/notebook/copy/portfolio/desk/library`. Compare loot, trade, copying, order-sensitive desktop transfer and retrieval. Check modded loot integration separately. |
| What the Margin Costs through Borrow a Landscape | `writing.stability/resin/effects/phrases/gradients/survey_biome/registry_materials/landmarks`. Compare risk before and after resin, sentence validity and missing-provider behavior. No requirement to bind an unsafe age. |
| A Book That Follows and A Door for Two | `travel.mixer/panels/following/arrival/disarming/anchor/frame/network/cargo`. Distinguish Following, same-world permission, cargo and arrival safety. Test a plain panel first, then a second panel and two opposing thresholds. |

The seven non-root native advancement files use `minecraft:impossible`. Without proof of every custom award path, rely on item possession and manual checks for operations. Bottled Ink pays the next survey or copy. Archive Bricks and Archive Bookshelves support the landing, frame and collection. No free travel book, special page, gateway, completed age or bypass of personal dimension restrictions.

## Dungeons & Ruins

[Dungeon Crawl](../../../mods/dungeon-crawl.pw.toml) 2.3.17 has `models/entrance/roguelike` house and tower, `models/default/corridor/secret_room_entrance`, `staircase_layer` and lower catacomb themes. [Lootr](../../../mods/lootr.pw.toml) 1.11.38.127 is taught by the existing Understand Lootr Chests. Use a separate shared supply cache. Verify conversion per container. No unconditional claim that ordinary or modded containers refill.

Matched all eleven YUNG content pins directly. Under `data/<namespace>/worldgen/structure` and `structure`, checked Better Dungeons 5.1.0 skeleton and small dungeons, Better Mineshafts 5.1.1 biome variants, Better Witch Huts 4.1.1 circle and hut, Better Jungle Temples 3.1.0 entrances, Better Desert Temples 4.1.5 crushing corridor and drowning trap, Better Ocean Monuments 4.1.1 shrine, Better Nether Fortresses 3.1.5 entrance and towers, Better Strongholds 5.1.3 grand library and Eye of Ender localization tag, Better End Island 3.1.2 tower templates. Bridges 5.1.0 and Extras 5.1.0 are navigation cues only. Historical `minecraft:nether/find_fortress` and `minecraft:story/follow_ender_eye` YUNG advancement definitions accept both vanilla and replacement IDs. Check winning data layers and new chunks before certifying these in Vanilla. Field notes use signs, lights, route-building supplies, a boat, bottles or a compass to rehearse the next leg. No guaranteed spawn, fixed direction or forced fight.

## Gateways to Eternity

[Gateways 5.1.0](../../../mods/gateways-to-eternity.pw.toml) uses a single `gateways:gate_pearl` with a gateway component. `GatePearlItem.useOn` checks clearance and consumes a pearl on successful survival placement. `GatewayEntity.completeGateway` visits players in the gate bounding box expanded by leash range plus ten and its callback fires `FINISH_GATEWAY` for server players there. An observer can qualify. These are manual encounters, separate from FTB team kills and repeatable Bountiful work. Never award a boss substitute for standing near a gate.

| JAR pair under data/gateways/recipe and data/gateways/gateways | Field exercise |
| --- | --- |
| basic/slime | Keep the existing two-way Basic link. Wave limits are 800, 800, 1200, 1800 and 2600 ticks. Use the pauses and clear splits. |
| basic/blaze and endless/blaze | Five waves of 3–7 versus an upgraded component-specific pearl with a three-blaze base and escalating modifiers. No endless completion claim. |
| basic/enderman | Flaming finale. A hundred entity loot rolls differ from a guaranteed pearl count. |
| emerald_grove, overworldian_nights, hellish_fortress | Penned animal rescue, timed ranged defense and the Butcher. Check fire and blast hazards, blindness and summons before choosing a site. |
| TMM recipe and encounter pairs in kubejs/data/tmm for mob_ars_drygmy and mob_irons_cryomancer | Drygmy appears after the hunters. Compare Source Gem and hay against Arcane Essence and packed ice. Recheck Iron’s payout and timing after #1219. |

Preparations include fence and gate for animals, ranged ammunition, cover, food and rally colors. In a disposable world compare summoner, observer, distant teammate and timeout. Verify wave preview, native finish, failure behavior and drops separately.

## Monster Hunting and tools

| Evidence | Detection and purpose |
| --- | --- |
| Creature Feature 1.3.0 `advancement/sinister`, `advancement/gas`, `neoforge/biome_modifier/sinister`, English advancement descriptions | Trigger for back hit. Rehearse a gas escape without requiring injury. |
| Mowzie’s Mobs 1.8.2 `worldgen/structure/wrought_chamber`, `EntityWroughtnaut.hurt`, `AnimationFWNVerticalAttackAI`, `kill_ferrous_wroughtnaut`, `kill_grottol_fortune` | Vulnerable window after vertical strike and rear approach. Actual kill predicate versus a specialized Fortune trigger. |
| The Graveyard 4.0.1 `worldgen/structure/crypt`, `advancement/graveyard/{crypt,lich_prison}`, `recipe/bone_dagger`, native blood and staff descriptions | Two distinct location predicates. Starting height −10 is a search hint. No summoning or villager harm required. |
| Born in Chaos 1.7.6 `neoforge/biome_modifier/{nightmare_stalker,dire_hound_leader}_biome_modifier`, `recipe/mint_candy_k` | The two kill advancements use custom award logic. Teach retreat and detection by actual candy possession. Verify regional and age restrictions before assigning spawn guarantees. |
| TreeChop 0.19.3 English overlay keys and Leaves Be Gone 21.1.1 `LeavesBlockMixin` and random tick hooks | Separate optional trunk and canopy experiments. Preserve the original TreeChop receipt. Compare isolated and joined canopies with player-placed leaves. |
| CobbleGen Galore 0.2.9 `recipe/crafting/block_gen_stone`, `recipe/blockgen/cobblestone`, `BlockGenBlockEntity` | Opposing horizontal sources and upward insertion. Glass for a second unit. Check full destination and fluid behavior before scaling. |

Test native advancement sync with a new player and an existing team, including credit earned before opening the page. Confirm the four named advancement triggers in the received book, practical supplies and no repeated claim after rejoining.
