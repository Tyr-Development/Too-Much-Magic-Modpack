# BetterEnd: New Dawn — exact-release Atlas, passes 1–4 (native research complete)

Tracks #410. Independent single-mod native research boundary following Twilight Forest family #957; no dependency on that PR's unmerged files. Writer: Atlas continuation, 2026-11-30. Target test/full-integration. Documentation only, no shared-index edits. Scope BetterEnd native progression, with libraries treated as providers, not independent quest chapters. YUNG's Better End Island is installed and relevant to main-island integration, not a BetterEnd addon progression system; Ender's Delight is food-workstream scope.

## Provenance and offline evidence

[Maintained Drive artifact](https://drive.google.com/file/d/1kaj09tmcFghT67l9bv2UJgB9QIVMYwB8/view), BetterEnd-21.0.39.jar, 97,734,709 bytes. Actually opened mounted /mnt/data/BetterEnd-21.0.39.jar with Python zipfile; computed SHA512 41cbcc3e104269ac9330747018a4e6a130647d4df598d59307f33520764f22146dfafdfcd3971cefb344d610e71f832f345c01370658374a553568af53a32257 matches current mods/betterend-new-dawn.pw.toml (CF1422294/9306604). zipfile.testzip() returned None. Metadata: mod ID betterend, Minecraft exactly1.21.1, NeoForge>=21.1.176, BCLib>=21.0.14, WorldWeaver (wover)>=21.0.16, WunderLib>=21.0.9. Manifest selected NeoForge21.1.265; actual pins BCLib21.0.26, WorldWeaver21.0.25, WunderLib21.0.10 meet declared minimums. Library bytes not opened this pass; their pins recorded for provider-dependent operations. YUNG Better End Island3.1.2 pinned and enabled; existing owner-directed fresh-End compatibility QA is separate, no worldgen or dragon fight acceptance claimed. No full roster build or game boot.

Actual archive census: 10,469 entries, 685 class files; 869 betterend namespace recipe JSONs: 482 shaped,127 shapeless,97 stonecutting,48 infusion,29 vanilla smithing_transform,29 smelting,21 bclib:smithing,20 blasting,8 bclib:alloying,8 campfire cooking. 891 advancement JSONs, 29 with display field, remaining 862 nondisplay (do not assume all are quests); 671 loot tables, 253 worldgen JSONs including27 biome and14 registered structure definitions,160 wover data JSONs,55 native tag JSONs,6 jukebox song definitions,2 enchantments. 25 Patchouli guide JSONs include locales, guidebook metadata; English has four categories and **two actual entries**, Eternal Ritual and Infusion Ritual. Native guide explicitly tells player how to use rituals, ordinary recipes via recipe viewer; installed Patchouli availability to reconcile, actual EMI/JEI integration classes present. No claim of loaded optional records or all entries active.

17 nonempty javap -c -p listings under /tmp/be1, org.betterx.betterend: rituals.InfusionRitual, rituals.EternalRitual, blocks.entities.EndStoneSmelterBlockEntity, blocks.basis.EndAnvilBlock, blocks.RespawnObeliskBlock, item.tool.EndHammerItem, item.material.EndArmorMaterial, item.material.EndArmorTier, item.CrystaliteArmor, item.CrystaliteElytra, item.ArmoredElytra, blocks.SilkMothHiveBlock, blocks.SilkMothNestBlock, entity.SilkMothEntity, registry.EndPortals, blocks.EndPortalBlock, mixin.common.EnderManMixin (selected methods inspected, not every line of every class). Relevant data paths below relative to data/betterend; namespace BE = betterend.

## First progression map: End entry, smithing and alloying

* Native root and enter_end advancement; actual portal to End is vanilla access unless TMM overrides. BetterEnd adds no new dimension in this census. Teach End survival and find resources in outer biomes; do not introduce a new TMM dragon gate. Existing Ender Dragon loot policy separate.
* Thallasium ore drops1–3 thallasium_raw before Fortune, Silk Touch yields ore. Standard furnace200t/blast100t ->1 ingot. Ender Ore drops Ender Shard; Amber Ore1–2 raw amber before Fortune; four raw amber ->1 amber gem. Locate native veins and crystal shards from aurora crystals (exact feature/harvest details next pass). Thallasium anvil recipe three blocks OR tile units +4 ingots; iron hammer can be crafted using4 iron ingots and2 sticks, no circular need for first BE hammer. 
* End Stone Smelter recipe uses4 thallasium ingots,2 end stone bricks,2 #wover:furnaces. Native block entity inventory exactly4 slots, two inputs (top slots0,1), fuel slot2 (side), bottom slots2,3. Actual WorldlyContainer capability interface; automation is process I/O, not independent general storage/routing. findRecipe checks AlloyingRecipeInput and ordinary cooking fallback; detailed priority, fuel and throughput need provider inspection. All eight alloying definitions:
| Recipe | Inputs | Output | Time field / XP |
|---|---|---|---|
| additional_iron |2 #betterend:alloying_iron (raw or ore/deepslate)|3 iron ingots| default omitted /2.1 |
| additional_gold |2 corresponding raw/ore tag|3 gold ingots| default /3 |
| additional_copper |2 corresponding raw/ore tag|3 copper ingots| default /3 |
| additional_netherite |2 ancient debris|3 netherite scrap|1000t /6 |
| thallasium_ingot_alloy |2 #betterend:thallasium_alloying (ore/raw)|3 thallasium ingots|default /2.1 |
| terminite_ingot |iron ingot + ender dust|1 terminite ingot|450t /2.5 |
| terminite_ingot_thallasium |thallasium ingot + ender dust|1 terminite ingot|450t /2.5 |
| aeternium_ingot |terminite ingot + netherite ingot|1 aeternium ingot|850t /4.5 |
Native 1.5x yield (not 2x), including ancient debris; actual elapsed time and fuel default not established until BCLib serializer/smelter code follow-up. Tags and live recipes may be affected by TMM. 
* Ender Dust: bclib:smithing ender_shard_to_dust, anvilLevel2, allowedTools #betterend:anvil_tool/iron, damage3, one shard -> dust. Terminite alloy has two valid routes, not required to spend Thallasium for all ingots. 21 bclib:smithing records. Thallasium level2 tools #iron (iron/gold/thallasium and higher nested), damage2 for plates/typical pickaxe head; Terminite level3 #diamond (diamond/terminite and higher), damage3 for plate/pickaxe; Aeternium level5 #netherite for most heads and plate, #diamond for sword blade, damage6. Thallasium/Terminite pickaxe heads explicitly inputCount3; Aeternium pickaxe head omits inputCount (do NOT infer one or three until BCLib codec inspected). Exact allowed tag nesting: iron -> diamond -> netherite -> aeternium. Other recipe damage/count variations to map next.
* Thallasium and Terminite anvil ordinary recipes (3 blocks/tile +4 ingots); Aeternium Anvil via smithing_transform of Terminite Anvil +Aeternium ingot and template. Native smithing assembly now uses templates, not old guide shapeless recipes. E.g. Thallasium/Terminite hammers base metal block + stick + handle_attachment template; Aeternium hammer head + leather-wrapped stick + leather_handle_attachment template. Aeternium armor upgrades use Terminite armor + forged Aeternium plate + plate_upgrade template; inspect per-piece quantities, vanilla smithing component preservation and stats in pass3.
* End Village chests/end_village_template_loot contains eight templates: handle_attachment, leather_handle_attachment, tool_assembly, thallasium_upgrade, terminite_upgrade, aeternium_upgrade, netherite_upgrade, plate_upgrade (all _smithing_template). Weighted entries, not guaranteed all per village. All eight have explicit copy recipes output2, consuming template+7 sticks or diamonds and central material. Handle copy7 sticks+diamond; tool_assembly7 sticks+iron block; Thallasium/Terminite upgrades7 sticks+respective ingot; Aeternium7 diamonds+lapis block; Netherite7 diamonds+netherrack; plate7 diamonds+iron ingot; leather handle7 diamonds+leather. Teach search village then duplicate before use; native progression parent edges not hard gates. Confirm other loot sources next.

## Infusion: nine pedestals, explicit directions, fixed enchantments

Native English Patchouli entries rituals/infusion_ritual and rituals/eternal_ritual and actual compiled InfusionRitual PEDESTALS_MAP. Craft center Infusion Pedestal (2 obsidian,2 ender pearls,1 Eye of Ender), eight ordinary pedestals (e.g. polished andesite +2 slabs ->2). Place center at(0,0), cardinal offsets(0,±3),(±3,0), diagonals(±2,±2), all same Y. Source map in world x/z order: (0,3),(2,2),(3,0),(2,-2),(0,-3),(-2,-2),(-3,0),(-2,2). Compass directions follow world coordinates; avoid rotating asymmetric recipes. Place catalysts according to native recipe (leave unused sockets empty), central input last or right click center to start (native guide). InfusionRitual.tick increments progress on valid recipe; at time clears contents of center and all eight pedestal inventories, places recipe.assemble result on center, resets. This is consumed material processing, not reusable catalyst or mana pool. Nearby players within strictly <16 blocks Euclidean distance from center position credited by native completion trigger; not necessarily performer or ownership. Teach collect result, not just possession of pedestal. Check item insertion and exact handling of extra/stacked input, cancellation, recipe matching and persistence next pass.

48 native infusion JSONs = 39 named book recipes (37 vanilla enchantment recipes +2 Resonance levels) and nine nonbook recipes:
| Recipe | Main ingredient | Catalysts | Native time |
|---|---|---|---:|
| enchanted_petal | Hydralux Petal |4 crystal shards, cardinals |75t|
| enchanted_membrane | Phantom Membrane |4 shards, cardinals |75t|
| runed_flavolite | polished Flavolite |4 shards, cardinals |100t|
| eternal_crystal | End Crystal |4 shards cardinal +4 Ender Shards diagonals|250t|
| crystalite_helmet | Terminite helmet |amber gem north,2 crystal shards east/west|150t|
| crystalite_boots | Terminite boots |same as helmet|150t|
| crystalite_leggings | Terminite leggings |amber north,3 shards east/south/west|225t|
| crystalite_chestplate | Terminite chestplate |amber north,4 shards diagonal|300t|
| crystalite_elytra | vanilla Elytra |amber north,4 diagonal shards,3 enchanted membranes E/S/W|500t|

All book IDs: aqua_affinity, bane_of_arthropods, blast_protection, channeling, depth_strider, efficiency, feather_falling, fire_aspect, fire_protection, flame, fortune, frost_walker, impaling, infinity, knockback, looting, loyalty, luck_of_sea, lure, mending, multishot, piercing, power, projectile_protection, protection, punch, quick_charge, resonance_1, resonance_2, respiration, riptide, sharpness, silk_touch, smite, soul_speed, sweeping, swift_sneak, thorns, unbreaking (suffix _book). All main input ordinary book; most have enchanted petal north and4 lapis diagonals, 3 remaining specific catalysts; exact component levels/times and input-count audit next pass. Mending I concrete recipe: petal north,4 lapis diagonals, experience bottles east/west, anvil south;375t. Resonance I: same frame and3 echo shards E/S/W,300t; Resonance II replaces south echo shard with Eternal Crystal,450t. Swift Sneak time500t, native fixed recipes not random enchanting. No claims about current loaded TMM recipe overrides or universal enchantment selection. Two native enchantments: End Veil I, supported head armor, min cost5/max41, anvil4, weight8, effect registered; description prevents anger from eye contact. Resonance II hammer tag #wover:tools/hammers, min20+15/lvl, max70+15/lvl, anvil4, weight2; native tooltip adjacent-block break, sneak single-block; actual area and permissions next pass. No vanilla Wind Burst recipe in 39. Compare targeted enchant recipes to Bumblezone and Apotheosis without treating all mods interchangeable.

## Eternal travel, recovery and armor

Native English Eternal Ritual entry: find ruined/intact End frame of Runed Flavolite with six pedestals; restore missing frame, place six Eternal Crystals, activate and travel End <-> Overworld. Last crystal triggers activation per guide. Compiled EternalRitual contains checkStructure/checkFrame/hasValidStructureFor, activatePortal, delayed finishActivation, disablePortal and targetWorldId, persisted tag state. New Dawn has explicit pending activation path; exact delay, retained crystals, destination pairing/safety and configurable keys require trace rather than assume legacy instantaneous portal. Six crystals cost 6 End Crystals+24 crystal shards+24 Ender Shards in native recipes, plus any repairs. No arbitrary interdimensional Waystone-style network inferred. Preserve pack-owned entry restrictions.
* Respawn Obelisk (native recipe4 Aurora Crystals +2 Eternal Crystals +3 Amber Blocks). Triple-block placement; useItemOn main hand held >=6 Amber Gems, sets server player's respawn position to current dimension/block, shrinks6 unless creative, displays confirmation; removal clears relevant spawn points via clearRespawnPoints. This is a real paid respawn setter, **not death prevention/inventory retention**. Verify respawn search mixins and dimensions allowed before stronger claim.
* Crystalite Armor and Crystalite Elytra infusion recipes include explicit attribute components. Crystalite helmet includes betterend:generic.blindness_resistance amount1, Crystalite Elytra chest armor amount6.6666665, toughness .96, knockback resistance .5. These are raw recipe components not necessarily added to material default; decode actual assemble/armor hooks before totals. Aeternium armored Elytra via smithing_transform Aeternium ingot +vanilla Elytra+template; actual durability, flight and attributes later. Native all_elytras advancement checks three variants; does not grant flight itself. 
* Six native creature locale IDs: cubozoa, dragonfly, end_fish, end_slime, shadow_walker, silk_moth; separate boats/chest boats. No native new boss established by this census. EnderManMixin/EndVeilEffect and armor interactions need code verification; no player shapeshift. 
* Silk Moth Hive recipe Tenanea planks/leaves +silk_moth_matrix. Hive randomTick code and moth return goal exist. Shear main hand at fullness3 -> resets0, emits 8–16 silk fibers and 1/4 chance of one silk moth matrix (actual useItemOn offsets0–223); renewable production and hive expansion, not owned companion or general logistics. Trace native nest acquisition, moth spawn/return/refill and silk recipes next. Foods include Blossom Berry, berry jellies, Shadow Berry, End Fish, cooked Bolux/Chorus Mushrooms. Crop classes, loot and placed features require habitat/growth/food values; no generic all-biome farming credit yet. 

## Native exploration registry
27 biome IDs: amber_land, blossoming_spires, chorus_forest, crystal_mountains, dragon_graveyards, dry_shrubland, dust_wastelands, empty_aurora_cave, empty_end_cave, empty_smaragdant_cave, flower_islets, foggy_mushroomland, glowing_grasslands, ice_starfield, jade_cave, lantern_woods, lush_aurora_cave, lush_smaragdant_cave, megalake, megalake_grove, neon_oasis, painted_mountains, shadow_forest, sulphur_springs, umbra_valley, umbrella_jungle, waterfall_ponds.
14 structures: end_bridge, end_lake, end_lake_normal, end_lake_rare, end_village, eternal_portal, giant_ice_star, giant_mossy_glowshroom, megalake, megalake_small, mountain, painted_mountain, small_island, sulphuric_cave. Seven structure JSON records in separate structure category are not additional worldgen registry structures. 10 named chest loot JSONs (biome, common, chorus_forest, end_village_bonus_loot, end_village_loot, end_village_template_loot, foggy_mushroomland, lantern_woods, shadow_forest, umbrella_jungle). Resource-to-biome and actual acquisition mapping next pass; no claim each landform has a dungeon boss. End Village native visit advancement UI parent all_the_biomes, not proof of physical visit gate.

## Displayed advancement coverage preview (29 IDs, not final instructional map)
root, enter_end, hammer, thallasium_anvil, thallasium_plate, thallasium_tool_head, thallasium_tool, thallasium_armor, terminite_anvil, terminite_plate, terminite_tool_head, terminite_tool, terminite_armor, aeternium_anvil, aeternium_hammer_head, aeternium_hammer, aeternium_plate, aeternium_tool_head, aeternium_tool, aeternium_armor, infusion, infusion_finished, portal, portal_on, portal_travel, all_elytras, all_the_biomes, all_the_templates, village. Native JSON requirements count: Thallasium/Terminite tool/head 5 criteria in one OR group, armor4 criteria one OR group. Aeternium tool/head5 criteria in5 separate AND groups, armor4 criteria4 AND groups despite description saying 'any'. Check exact trigger predicates and teach real conditions in final pass. All biomes27, all templates8, all Elytras3; preserve optional collection route rather than force as tech gate. 
   
## 29 factual axes — preliminary navigation
| Axis | Native evidence / further work |
|---|---|
| gear | Thallasium, Terminite, Aeternium, Crystalite, armored/Crystalite Elytra; stats next |
| movement | Elytra and Eternal Portals; boats/rafts; other mobility source check |
| ore_processing | 8 alloy recipes, hammer anvil 21 recipes, 1.5x native ore yield |
| storage | chests/barrels/chest boats, process slots; no meaningful generalized special storage established |
| crafting | 869 recipes; metallurgy and nine-pedestal infusion |
| logistics | smelter sided process I/O; no routing system evidenced |
| buffs | End Veil, armor blind resistance, food effects to inspect |
| external_compatibility | BCLib/Wover/WunderLib; EMI/JEI; YUNG actual island issue separate |
| mob_farming | Silk Moth nest/hive and renewable harvest, fish and other mobs to inspect |
| ore_generation | three ore resources in worldgen, not renewable ore generation yet |
| permanent_power | no innate personal rank system established |
| general_generation | renewable silk, plants, cultivation; exact sources next |
| direct_damage | weapon/tool families, hammer combat and effects to inspect |
| block_breaking | Resonance II and hammer; permissions and exact area next |
| permanent_pets | no owned persistent companion established |
| temporary_pets | no summons evidenced |
| defense | armor materials, crystalite modifiers, End Veil and blindness resistance |
| healing_recovery | food and respawn utility, no active death save established |
| debuff_control | End Veil prevents Enderman eye-contact aggression, other effects next |
| energy | fuel smelter, durability and ritual materials/time; no FE evidenced |
| automation_control | sided furnace, moth fullness, crop growth; no general control network evidenced |
| agriculture | native saplings, food crops, aquatic plants, silk; biome/growth details next |
| detection_information | world exploration and native advancements; no ore scanner established |
| equipment_augmentation | smithing templates, armor upgrade, fixed enchanted books |
| world_manipulation | portal frame/infusion; decorative materials, Resonance; no arbitrary building spell |
| world_content |27 biomes,14 structures,6 native creature IDs |
| death_respawn | paid Respawn Obelisk, no item retention established |
| trade_economy | village loot not proof of villager trading; actual trades to check |
| progression_tiers | metal anvils, tool assembly/templates, infusion, portal and equipment branches |

## Handoff
Status needs-research. Pass 1 exact binary census, native advancement inventory, first resource and tier graph, infusion geometry and 48 recipe IDs, actual paid obelisk and renewable silk. Pass 2 inspect BCLib exact smithing/alloy provider defaults and material economics, actual Eternal Ritual/frame/activation/linking and infusion matching/consumption/recipe components, guide availability. Pass 3 gear/armor/enchant/Resonance, creatures, crops and biome-resource/world loot, remaining significant mechanics; pass4 all29 displayed IDs and instructional DAG, separate eleven-domain evaluation (no premature classification). Native integration caveats: ore/EMC and smithing templates, End island compatibility already tracked, flight and death policy, optional library recipe behavior. No full game boot, gameplay modifications, or new owner design decisions.


## Pass 2 — exact provider recipe economics, infusion and Eternal Portal operation (2026-11-30)

Evidence: reopened mounted BetterEnd21.0.39 and [BCLib21.0.26](https://drive.google.com/file/d/1VD13lyywx1yiz2FDoq7xfoYWCJBDKPS1/view), 2,159,176 bytes. SHA512 for BE matches pass1; BCLib SHA512 0724010228a724c77b021676310e96e6d428a5df1f66890ee11b74ea1c2592bdaf9be250bcdbd0eb8bf4a1d4d0c5bddde06fca5ab5d6d700be19d0c86fe67bf2 matches mods/bclib-new-dawn.pw.toml. Both zipfile.testzip returned None. 37 successful nonempty javap -c -p listings under /tmp/be2 (33 initial plus PortalBuilder, AnvilBlockMixin, AeterniumAnvil, AnvilMenuMixin). Selected relevant methods reviewed. Actual 21 anvil, 8 alloy and 39 book JSON records read; recipe levels/times/costs resolved using exact provider codecs, not legacy Fabric wiki. Patchouli93 and EMI1.1.24 pinned on integration, no JEI pin at guessed mods/jei.pw.toml; native guide available as packaged assets plus EMI integration, do not claim observed client book UI. config/betterend/portals.json missing at exact integration path; default code below, not proof loaded server config.

### Smelter: operation, timing, fuel and output

* BCLib AlloyingRecipe.Serializer uses smelttime optional default350 ticks, experience default0. AlloyingRecipe.matches checks either ordering of the two input slots. EndStoneSmelterBlockEntity.findRecipe prioritizes valid alloying first; if none, exactly one occupied input (either slot) permits BLASTING first, SMELTING second. Both occupied with no alloy recipe -> no normal smelt; teach empty second slot for ordinary cooking. getSmeltTime uses exact alloy time; ordinary blasting time divided by1.5 and truncated, ordinary smelting time unchanged. Thus 100t blast nominal66t, not multiplied alloy yield for arbitrary recipes. Successful alloy output calls shrinkBoth, one of each input; ordinary cooking shrinks single input. Normal fuel and output capacity apply.
* All eight recipes: iron/gold/copper/thallasium 350t (17.5s), ancient debris1000t (50s), both Terminite450t (22.5s), Aeternium850t (42.5s). First five yield 3 from 2; latter three one from one of each. XP per recipe remains pass1 ledger, collected via output experience handler. No FE. 
* canUseAsFuel accepts explicitly registered fuel OR NeoForge ItemStack.getBurnTime(BLASTING)>=2000 ticks; getFuelTime uses registered override or BLASTING burn time. Native AVAILABLE_FUELS initialized empty, registerFuel API exists, no other BetterEnd class references that method found in class constant search. Recommend a high-burn-time fuel (coal block or other eligible item), not promise individual coal/charcoal qualifies. Fuel with low burn time is a real restriction. Actual loaded modded burn times/explicit external registrations are separate. Sided inputs top0,1; fuel side2; bottom2,3 subject to extraction checks; not a routing network.
* Ore/EMC implication: 1.5x native ore yield includes Ancient Debris and iron/gold/copper tags, not hypothetical auto-generated ore. TMM canonical ore gates/EMC valuations must preserve approved intent; no balance change authorized.

### Anvil and templates: exact recipe economics

BCLib AnvilRecipe.Serializer inputCount defaults1, damage defaults1, anvilLevel defaults1; allowedTools optional. AnvilMenuMixin filters matching recipes by actual anvil level >= required, chooses current/first, provides previous/next recipe buttons; ordinary anvil fallback remains if no special recipe. Put metal/ingredient and eligible hammer into the two anvil slots; pick desired matching output via arrows if multiple. Taking result shrinks input by exact inputCount and calls AnvilRecipe.craft, which debits hammer damage with hurtAndBreak unless creative. checkHammerDurability rejects current damage + required damage > max; exact equality allowed (may break). No XP debit in special onTake path (cancels ordinary onTake). Native anvil wear also applies: bcl_onTakeAnvilOutput lambda for BaseAnvilBlock has .1 chance branch; ordinary afterOnTake custom-anvil path .12 chance; no assumption two apply to same operation. BaseAnvilBlock max durability5 per destruction stage, AeterniumAnvil override12, stage0–2 then breaks; actual wear not deterministic fixed uses.

| Component | Thallasium input count | Terminite input count | Aeternium input count |
|---|---:|---:|---:|
| axe_head |3|3|1|
| pickaxe_head |3|3|1|
| hoe_head |2|2|1|
| shovel_head |1|1|1|
| sword_blade |1|1|1|
| forged_plate |1|1|1|
| hammer_head |none|none|1|
Thallasium six recipes level2/#iron/damage2 each; Terminite six level3/#diamond/damage3; Aeternium seven level5/#netherite/damage6 except sword_blade allowed #diamond. Every Aeternium forging output consumes exactly one ingot, not an omitted unknown or 3 ingots; higher material/tier requirements compensate. 19 component recipes plus ender_shard_to_dust and ender_pearl_to_dust =21. Both dust recipes level2/#iron, one input ->one dust, shard costs3 hammer durability, pearl costs5. Pearl is genuine alternate renewable input, not requirement to mine all Ender Ore. Special forging distinct from 29 vanilla smithing_transform recipes used for template assemblies and upgrades; no XP charge claim for ordinary repair/anvil actions. Teach actual forge UI and select desired output then use template/smithing table for gear; see pass1 eight template copy recipes. Ordinary recipe viewer suffices for full assembly shapes. No pack recipe modification.

### Infusion: matching, consumption, persistence and precise enchantments

InfusionRitual.isValid requires valid input entity and all eight catalyst entities; unused sockets need pedestal but empty item. PedestalBlockEntity.setItem splits exactly one item from supplied stack (not entire stack). InfusionRecipe.matches tests center ingredient and all eight catalysts independently in fixed array order, no rotation/permutation matching; unused slots use empty ingredient. checkRecipe each tick and resets if valid recipe no longer found; recipe/time/progress serialized, active holder recovered from live recipe manager. On completion clearContent clears center and catalysts, then assemble returns **copy of fixed recipe output**, setItem at center; not a smithing-style input component transfer. Do not promise preservation of existing enchantments, names or damage on Terminite gear/Elytra through Crystalite infusion. For valuable enchanted equipment teach use unenchanted base, enchant after infusion. Same-duration replacement edge in checkRecipe compares time (not recipe ID) while active; do not encourage swapping mid-ritual; no observed defect. Credit players <16 blocks at completion per earlier pass, not personal cast/kill receipt.

All 39 book definitions have fixed level I except Resonance II recipe. No Wind Burst. Common frame: all 38 book recipes other than swift_sneak share center ordinary book, north enchanted petal, four diagonal lapis; east/south/west additions below, '-' empty. Swift Sneak entire layout differs. Values are exact source recipe data, all catalyst items consumed. Output levels verified stored_enchantments components, no inferred max-level enchanting.
| Book recipe (suffix _book) | East | South | West | ticks |
|---|---|---|---|---:|
| aqua_affinity |prismarine crystals|prismarine crystals|prismarine crystals|300|
| bane_of_arthropods |fermented spider eye|iron ingot|fermented spider eye|300|
| blast_protection |obsidian|obsidian|obsidian|300|
| channeling |chain|heart of sea|chain|375|
| depth_strider |lily pad|End Lily seed|lily pad|300|
| efficiency |amber gem|amber gem|amber gem|300|
| feather_falling |feather|feather|feather|300|
| fire_aspect |blaze powder|magma cream|blaze powder|300|
| fire_protection |blaze rod|blaze rod|blaze rod|300|
| flame |blaze powder|spectral arrow|blaze powder|300|
| fortune |emerald|rabbit foot|emerald|300|
| frost_walker |-|ancient emerald ice|-|300|
| impaling |prismarine shard|iron sword|prismarine shard|300|
| infinity |spectral arrow|eternal crystal|spectral arrow|375|
| knockback |redstone|piston|redstone|300|
| looting |emerald|gold ingot|emerald|300|
| loyalty |eye of ender|heart of sea|eye of ender|375|
| luck_of_sea |emerald|fishing rod|emerald|300|
| lure |gold nugget|fishing rod|gold nugget|300|
| mending |XP bottle|anvil|XP bottle|375|
| multishot |arrow|spectral arrow|arrow|300|
| piercing |glowstone dust|spectral arrow|glowstone dust|300|
| power |amber gem|diamond sword|amber gem|300|
| projectile_protection |turtle scute|shield|turtle scute|300|
| protection |-|turtle helmet|-|300|
| punch |popped chorus fruit|spectral arrow|popped chorus fruit|300|
| quick_charge |quartz|glowstone dust|quartz|300|
| resonance_1 |echo shard|echo shard|echo shard|300|
| resonance_2 |echo shard|eternal crystal|echo shard|450|
| respiration |nautilus shell|nautilus shell|nautilus shell|300|
| riptide |lead|heart of sea|lead|375|
| sharpness |-|netherite scrap|-|300|
| silk_touch |cobweb|eternal crystal|cobweb|375|
| smite |sunflower|gold ingot|sunflower|300|
| soul_speed |soul sand or soil|soul sand or soil|soul sand or soil|300|
| sweeping |golden sword|iron sword|golden sword|300|
| thorns |cactus|cactus|cactus|300|
| unbreaking |diamond|diamond|diamond|300|
Swift Sneak I 500t: center book, N eternal crystal, NE/NW sculk vein, E/W sculk sensor, S sculk catalyst, SE/SW enchanted petal. No lapis in this recipe. These recipes are fixed named enchantments, not a generic selectable enchantment registry, so no inferred access to external enchantments or higher tiers. Mending/Soul Speed/Swift Sneak are real alternative treasure routes; check existing pack gating and EMC, not unauthorized blacklist. Nine nonbook recipes already in pass1, 48 total.

### Eternal Ritual: activation, travel and limits

* EternalRitual.PEDESTAL_POSITIONS in local frame axes: (-4,-5),(-4,+5),(-6,0),(+4,-5),(+4,+5),(+6,0); same elevation relative to configured center. This is a different six-pedestal shape from nine-pedestal infusion. Frame check uses PortalBuilder.FRAME_POSITIONS and Runed Flavolite. Repair generated ruin to actual shape; all six Eternal Pedestals must hold same valid key item, default Eternal Crystal. EndPortals.loadPortals config betterend/portals.json defaults one entry dimension minecraft:overworld, key betterend:eternal_crystal, color white. No evidence TMM adds extra entries. Six key crystals remain in pedestal inventories as active keys; unlike infusion no clearContent/debit in finishActivation. Removing a key/deactivating structure removes portal blocks via disablePortal on both ends. Remote pedestal client-item representation is not a second set of free collectible crystals.
* activatePortal records pending key and starting position derived from initiating entity's dimension scale/world border; schedules activation pedestal tick60 (3s at20TPS). finishActivation revalidates current key and full structure, cancels pending on mismatch; initializes destination, generates missing counterpart if needed, activates both ends, marks active, persists target/exit and pending state fields. Error branch logs creation error and removes affected portals. Native portal_on criterion fired in checkStructure after activation request, **before delayed completion**; not proof successful travel. Teach wait for visible active portal and actual travel criterion.
* **Important code boundary:** EndPortalBlock.getPortalDestination chooses End->Overworld, any other source->End in exact version, rather than reading arbitrary configured dimension from ritual. It computes coordinate-scaled world-border-clamped destination, invokes PortalBuilder.findPortalAround using Wover POI, native SPIRAL_SEARCH_RADIUS128. Portal generation search radius16; actual terrain suitability checks. Travel uses nearby active exit search, not guaranteed stored exclusive pair. If no exit found, returns null and logs error; no free emergency portal created by this travel method. Generation via activation separate. Configurable registry is not proof arbitrary destination travel works in this version. Multiple close portals may resolve via nearby search; exact Wover POI ordering not inspected. Do not promise nearest Euclidean choice, one-to-one routing or arbitrary dimension access.
* validate rejects passenger/vehicle entities and checks canUsePortal(false), so dismount before travel. Do not claim universal mob/vehicle transit. Existing Newbie gate, End island/respawn and claims interactions remain pack-owned. Potential source concern initPortal only assigns exit via createPortal Optional consumer when no nearby portal found; existing nearby POI branch warrants targeted source follow-up if reactivation fails, not established runtime error. No game boot.

### Pass 2 handoff
Core industry and ritual costs resolved with exact provider; 37 class listings and 21+8+39 data records, infusion fixed output vs input gear transfer, portal delayed activation and travel search documented. Remaining pass3: all material gear/armor and Elytra durability/stats, Resonance and End Veil exact hooks, creature/crop/silk/food loops, biome and world resource/loot routes; pass4 final 29 displayed advancement coverage and separate evaluation. WorldWeaver/WunderLib pins satisfy metadata; actual POI provider ordering and non-core worldgen mechanisms not inspected. No gameplay, quest/config/balance or build changes. Status needs-research.


## Pass 3 — equipment, Resonance, ecology and acquisition (2026-11-30)

Evidence: reopened BetterEnd21.0.39 and BCLib21.0.26; SHA512 equal to Pass1/2 pins, ZIP CRC clean. Retrieved and opened [WorldWeaver21.0.25](https://drive.google.com/file/d/1Ft3RyS5qqWK-NxUCm4cwiOvCygnogF0J/view), 2,215,098 bytes, SHA512 23926e6f737f9d73797ea7e5dfac2e6611a6cecdb768f236465c05e5750108100b6dbeb911e5f55b987f81a30f786e30a5910904dec6751e5c56bc8bf78eb2a7 matches Packwiz; CRC clean. 49 nonempty targeted javap -c -p listings in /tmp/be3 (45 BetterEnd,4 WorldWeaver), including material/armor registration, ServerPlayerGameModeMixin, LivingEntityMixin, EnderManMixin, SilkMothHive/Nest/ReturnToHiveGoal, crops and mobs. Selected methods reviewed, not full decompilation. Parsed all 27 biome feature/spawn lists, four ore placed-feature records, six entity and ten chest loot tables, selected crop loot and recipes, all five Crystalite attribute components. Native source values, no loaded TMM measurements. WunderLib pin satisfies metadata but bytes not inspected.

### Gear and equipment

EndToolMaterial exact registered tiers:
| Material | Uses | Mining speed | Attack damage bonus (tier) | Enchantability | Harvest tier |
|---|---:|---:|---:|---:|---|
| Thallasium |320|7|1.5|12|2 / iron incorrect-block tag|
| Terminite |1230|8.5|3|14|3 / diamond incorrect-block tag|
| Aeternium |2196|10|4.5|18|5 / native incorrect_for_aeternium_tool tag|
Tier damage bonus is not total equipped sword/hammer damage; individual tool registrations add modifiers. Repair with respective ingot. Actual weapon-specific modifiers and hammer materials can be inventoried in pass4 where meaningful. Aeternium item registrations fireResistant means item survives fire, not wearer fire immunity.

EndArmorMaterial builder defense argument order boots/legs/chest/head/body verified against exact WorldWeaver CustomArmorMaterial.Builder. ArmorTier uses durability multiplier iron15, diamond33, netherite37 with native offset +0/+0/+1/+3 respectively. Material raw values (player slots only; actual Crystalite components below):
| Material | H/C/L/B | Raw armor | Toughness per piece | Material KB resistance per piece | Enchantability | Durability multiplier |
|---|---|---:|---:|---:|---:|---:|
| Thallasium |2/5/4/1|12|0|0|17|15|
| Terminite |3/7/6/3|19|1|.05|26|33|
| Aeternium |4/9/7/4|24|3.5|.2|40|40|
| Crystalite material |3/8/6/3|20|1.2|.1|30|38|
Thallasium/Terminite EndArmorItem ordinary settings use material; Aeternium BaseArmorItem registrations use material with fireResistant properties. Crystalite does NOT deliver raw material defense: EndArmorItem.startAttributeBuilder divides defense and toughness by1.25, supplies zero knockback resistance for normal Crystalite pieces. Five infusion JSONs explicitly carry the resulting attribute component, not bonus on top of default. Helmet2.4 armor/.96 toughness/blindness_resistance1; chest6.4/.96; leggings4.8/.96/+4 maxHP; boots2.4/.96. Total16 armor/3.84 toughness and +4 HP (two hearts), zero explicit KB modifier; separate armor-set effect. Do not substitute 20 raw material defense for actual infusion output.

Crystalite individual effects: helmet attribute >0 causes LivingEntityMixin.be_canBeAffected to reject new Blindness; not Darkness or general debuff immunity. Chestplate applies Haste I (80t duration, refreshed in armor effect tick), boots Speed I (80t refreshed every64 entity ticks), leggings +4 HP. CrystaliteArmor.hasFullSet checks every armor slot item instanceof CrystaliteArmor; then refreshes Regeneration I for80t every64 ticks. CrystaliteElytra extends ArmoredElytra instead, so replacing chestplate forfeits full set regeneration and chestplate effect. Gear choice, not all simultaneous benefits. Native effects have no mana debit. End Veil I helmet enchant or native effect causes EnderManMixin.isLookingAtMe return false; not immunity to attack provocation. Actual End Veil potion acquisition route still to check (effect registration alone not proof potion recipe).

Armored Elytra: Aeternium variant registered900 durability, movementFactor .97, defense9/1.15 ~7.826, toughness3.5/1.15 ~3.043, KB modifier .5, repair Phantom Membrane and superclass eligible ingredient, fire-resistant item. Crystalite variant650 durability, movementFactor1, defense8/1.2 ~6.667, toughness1.2/1.25=.96, KB modifier .5, repair Enchanted Membrane and superclass eligible ingredient. Native Crystalite recipe agrees with those values. Movement factor is stored field, not measured flight speed; actual glide provider hook and repair nuances can be narrowed next pass. Neither creative flight; pack flight gate separate. Fixed Crystalite infusion output does not preserve old components (Pass2). Aeternium native smithing path separate.

### Resonance and area mining

ServerPlayerGameModeMixin.be_resonanceDestroyBlock requires mainhand instanceof EndHammerItem, player not sneaking, enchant level >0, original canAttackBlock and be_breakOne success. Uses nearest view direction, each perpendicular axis ranges [-level,+level]; forward axis [0,2*level] or [-2*level,0]. Inclusive loops skip original (already processed); at native level1 attempts 3x3x3=27 blocks including original; level2 attempts 5x5x5=125. NOT planar 3x3/5x5. Additional positions skip air, unbreakable (negative destroy speed), server spawn protection, and item canAttackBlock failure; all check restricted game mode and GameMasterBlock permission. Removes accepted blocks directly, calls destroy and, if noncreative and correct tool, playerDestroy using copy of original stack. Correct-tool predicate controls drops, not all removal. Calls real held stack.mineBlock only ONCE for original after loop in noncreative. No per-extra-block durability debit, no same-block-type requirement seen. Native max2 not forced cap on externally overleveled enchant values; do not promise every block breaks/drops. This is substantial native gathering ability and important Monk benchmark. Extra-block helper does NOT explicitly post NeoForge BlockEvent.BreakEvent or call ordinary game-mode destroyBlock recursively. This is a concrete claims/progression integration concern, not observed bypass or proposed balance nerf. Teach sneak for precise mining, controlled unclaimed area, avoid valuable blocks. No TMM runtime changes.

### Ecology and resource acquisition — verified feature references

All 27 biome JSONs explicitly list Thallasium and Ender Ore features. Ore config target minecraft:end_stone, discard_chance_on_air_exposure0, uniform height from8 above bottom to8 below top. Thallasium size8/count24, Ender size4/count12. Amber Land alone lists Amber Ore size6/count60; Dragon Graveyards alone lists Dragon Bone Ore size8/count24. These are configured vein-size/placement attempt parameters, not guaranteed ores per chunk. Ore is generated in terrain, not renewable ore farm. Ender pearls can be forged into Ender Dust (Pass2) instead of mining Ender Shards. Aurora Crystal block loot has Silk Touch branch or 1–4 crystal shards before applicable modifiers; retain some blocks for obelisk. Exact crystal cave generation associations via WorldWeaver/feature tags to finish next pass (no direct reference to the two *_placed IDs found in the 27 biome feature arrays, so do not equate cave name with proven placement).

| Native biome route | Resources (actual placed feature references) | Player instruction |
|---|---|---|
| Blossoming Spires | blossom_berry, silk_moth_nest, tenanea | Collect berry seeds, locate active moth nests, Tenanea for hive recipe. |
| Amber Land | amber_ore, amber_root | Mine raw amber, four per gem, roots for food. |
| Dragon Graveyards | dragon_bone_ore | Bone-bearing stone features; no dragon boss or automatic respawn. |
| Sulphur Springs | hydralux, aquatic mobs | Obtain Hydralux petals/saplings on sulphuric substrate; ingredient for Enchanted Petal. |
| Foggy Mushroomland, Waterfall Ponds | end_lily | Grow water plant and collect leaf/seed. |
| Megalake, Megalake Grove | end_lily_rare, end_lotus | Aquatic crops/lotus, fish and Cubozoa. |
| Shadow Forest | shadow_berry | Harvest on Shadow Grass, beware Shadow Walkers. |
| Lantern Woods | bolux_mushroom | Collect and cook Bolux mushrooms. |
| Glowing Grasslands | lumecorn | Grow luminous plant; native seed class. |
| Chorus Forest | chorus_mushroom | Harvest and cook mushroom. |
| Umbrella Jungle | umbrella_tree | Collect tree resources and Umbrella Cluster Juice ingredient. |

PottableCropBlock extends BCLib BaseCropBlock with supplied terrain list and potted age3; Shadow Berry terrain SHADOW_GRASS; Blossom Berry and Shadow Berry mature age3 loot 1–2 fruits and seed pool, immature seed. Grow on native compatible soil rather than assume all vanilla farmland. HydraluxSaplingBlock underwater seed, SurvivesOnSulphuricRock; grows root/vine and two-part flower, requires water column; HydraluxBlock.getDrops custom method (native generic JSON is not whole story), actual petal/sapling branches. End Lily seed grows up through water on End Stone tag, plant getDrops native leaf/seed branch; generic block loot JSON may return air, don't conclude unharvestable. Preserve propagation materials. Exact part-specific quantities and plant growth rates remaining minor precision for pass4. No generic universal bonemeal claim.

### Silk farming — full operating cycle

Wild active Silk Moth Nest is two-block structure; active half drops nest item when broken, inactive half no drops in getDrops. Shear active fullness3 with main hand: reset to0, drops1–4 Silk Fiber plus **guaranteed1–3 Silk Moth Matrices**; shears damage+1 outside creative. Craft one matrix with four Tenanea Planks and four Tenanea Leaves into a Hive. Leave entrance unobstructed. Hive randomTick spawns moth if facing-adjacent block air and count in AABB inflated16 <=6; active wild nest same but random half chance before spawn. That is local spawn guard (can spawn seventh), not exact global cap or fixed interval. Moth ReturnToHiveGoal on arrival (sum absolute deltas <1) checks matching hive/nest: if fullness<3, hive increments1–2, nest has 50% chance increment1; clamp3. Moth discarded after return. No need to supply flowers in examined return logic; not tamed pet or inventory storage. Shear mature artificial hive for8–16 fibers,25% chance matrix; wild nests better for starting/expanding matrix stock, artificial hives better for silk. Three Silk Fiber craft six vanilla String. Repeat renewable production; actual random tick intervals/loaded entity caps affect throughput, not deterministic clock.

### Creatures, food and settlement

Six native entity loot JSONs and biome spawn lists:
| Entity | Actual habitat / behavior / loot |
|---|---|
| Cubozoa | Foggy Mushroomland, Megalake/Grove, Sulphur Springs water_ambient; groups3–8. Player contact accepted mob attack .5 HP then 50% Poison I20t; native 0–2 Gelatine; bucket capture item registered. |
| End Fish | Same four water biomes, groups2–5 or3–8; raw fish drop1 with burning/smelts_loot condition; bucket item registered. |
| Dragonfly | Foggy Mushroomland, Megalake/Grove ambient; no native loot entries. |
| End Slime | Amber Land, Chorus Forest, Foggy Mushroomland, Megalake/Grove monster; groups1–2; size-conditioned slime-ball loot, not generic tamed animal. |
| Shadow Walker | Shadow Forest monster, weight80/groups2–4; successful melee inflicts Blindness60t if absent, empty native loot. Crystalite helmet is appropriate counter. |
| Silk Moth | Blossoming Spires ambient plus nest/hive spawn; native 0–1 silk plus Looting, capped2. Prefer renewable shearing. |
No native boss progression or tameable combat companions established. Do not award summoning or broad mob-farm score for ordinary spawns or bucket transport.

EndItems.registerEndFood calls Wover food builder; direct nutrition and saturation modifier parameters (not actual restored saturation units; provider semantics if needed):
raw Shadow Berry4/.5, cooked6/.7; Sweet Berry Jelly8/.7, Blossom Berry Jelly8/.7, Shadow Berry Jelly6/.8 plus Night Vision I400t (20s); Amber Root2/.8, raw Chorus Mushroom3/.5, Umbrella Cluster Juice5/.7. End Fish uses vanilla salmon/cooked salmon food properties; Blossom Berry apple; cooked Chorus and Bolux mushrooms mushroom stew; Cave Pumpkin Pie pumpkin pie. Berry jelly recipe berry+sugar+water bottle tag+Gelatine (separate normal potion ingredient recipe exists, does not infer effect transfer). Native diets and TMM food policy separate. No independent trade system inferred from village name.

Read all ten chest loot tables: common/biome and five biome-specific tables contain same broad weighted item family (six discs, Thallasium ingots/raw/tools, Ender Pearls/Shards, Terminite and Aeternium ingots, Aurora Crystal, Eye of Ender, obsidian, Runed Flavolite, Amber Gems, End Crystals, Ghast Tears), biome-specific planks. These are alternate acquisition candidates, not guaranteed per chest or proof every biome spawns them. End Village normal table includes food, wrapped stick, shovel head, pearls, Ender Chest and plate template. Template table explicitly all eight templates. Bonus table includes rare Aeternium, Eternal Crystal/Runed Flavolite, Shulker Shell, vanilla Elytra and rockets. **Vanilla Elytra alternative acquisition from village bonus loot is real native data**, not guaranteed, not authenticated dragon kill. Teach actual native loot and TMM separate gates. Need verify exact generated chest/template association and structure placements in pass4; ordinary landform structures not invented as dungeons.

### Handoff
Pass3 completes core equipment/attributes, exact Resonance volume/debit/restriction, renewable silk, resource-biome and native loot/food mapping. Preliminary expectation Substantial: strong industry, gathering and equipment, no meaningful specialized general logistics/storage, no new death prevention or summoning. Pass4 close actual 29 displayed advancement criteria and instructional DAG, structure/remaining significant acquisition and any meaningful gear/guide/provider questions, independent 11-domain assessment. Remaining specific integration questions: Resonance per-block claims/progression events, Aeternium and 1.5x ore/EMC costs, Elytra gates and End Veil potion availability, portal POI/End island behavior. No gameplay/config/quest/build changes, no runtime defect asserted. Status needs-research.


## Pass 4 — final acquisition, provider behavior and instructional coverage (2026-11-30)

Offline evidence: all three mounted JARs reopened; SHA512 matched exact BetterEnd, BCLib and WorldWeaver pins listed above; zipfile.testzip returned None for all three. 17 nonempty javap -c -p listings in /tmp/be4 (15 initial BetterEnd classes plus WorldWeaver WoverPoiType and BetterEnd PlayerMixin). Read all 29 displayed advancement JSONs including exact conditions/requirements, all 14 structure JSONs and biome selectors, relevant Wover cave biome_data files, selected equipment and crop recipes/loot. All 128 NBT files read (gzip-decompressed where applicable), zero errors; literal chest loot references recorded below, not exhaustive interpretation of every room or actual spawn rate. No game launch. WunderLib version metadata satisfies minimum, not separately binary-audited.

### Remaining ecology and magical tools

* EndPotions.bootstrap exact registered mixes: Awkward + Ender Dust -> End Veil; End Veil + redstone -> Long End Veil; Awkward + Murkweed block item -> vanilla Night Vision. Registration duration 3600t/9600t (3/8min) respectively. EnderManMixin effect or helmet enchant prevents looking-at-me recognition, not immunity to damage/provocation. Teach renewable pearl-to-dust forge alternate (5 hammer durability) and brew protection before exploring. Native potion provider is Wover bootstrap event, not invented JSON recipe.
* Earlier uncertainty of crystal cave feature placement resolved by data/betterend/wover/worldgen/biome_data/{empty,lush}_aurora_cave.json floor_features references big_aurora_crystal (weight1); both Smaragdant cave files floor_features reference smaragdant_crystal weight1 and smaragdant_crystal_shard weight21. These are native cave decoration feature weights, not guaranteed count/chunk. Empty End Cave uses stalagmites, Jade Cave floor/ceiling feature arrays empty. Lush Aurora Cave also cave bush, pumpkin, Rubinea, Magnula and moss/grass decorations. Find Aurora caves for ritual crystal shards (1–4 from crystal block before modifiers or preserve block with Silk Touch). 
* SmaragdantCrystalFeature uses normal, budding and shard blocks. BuddingSmaragdantCrystalBlock.randomTick chooses random direction, nextInt(20)==0 then checks adjacent air or source water amount8; places waterlogged/facing shard. 5% attempt per random tick, not 5% per face or per game tick. Budding block native loot drops itself, shard loot one shard (survives_explosion condition); four shards -> one Smaragdant Crystal block. Renewable construction/crystal material, **not renewable Aurora crystal shards or ore/metal generation**. Leave growth space and harvest shards, no exact rate claim. 
* HydraluxBlock.getDrops lower big/small flower ->1–4 petals, roots ->1–2 saplings, others empty; grow underwater on sulphuric rock, collect both propagation and petal. EndLilyBlock.getDrops TOP yields1–2 leaves AND1–2 seeds, other parts empty. Mature block bonemeal checks false; seed growing procedure distinct. Dry leaf recipe 200t, zero XP. Preserve seeds. This closes significant native crop resource steps; no need to measure stochastic growth time.
* EndItems Aeternium sword constructor tier bonus4.5 +3 attack modifier and -2.4 speed modifier; axe tier+5/-3, pickaxe tier+1/-2.8, shovel tier+1.5/-3, hoe tier-3/0; raw native modifier values not player total DPS. Aeternium EndHammerItem.createAttributes adds6+tier4.5=10.5 attack damage modifier, -3 attack speed modifier and +0.3 attack knockback (raw additive). Native stone/pickaxe digger tag; native hammer also in mining/durability enchant tags. Material stats and Crystalite effects as pass3; no assumed simultaneous best gear. Sword handle recipes separate: Thallasium/Terminite stick + corresponding ingot with respective template; Aeternium handle uses leather-wrapped stick + Terminite ingot + Terminite upgrade template; assemble blade and handle with tool_assembly template. Exact advancement sword condition requires both components, not only blade. 
* Armored Elytra vanilla smithing uses Aeternium upgrade template + vanilla Elytra + ingot; Crystalite infusion recipe previously verified, fixed output. ArmoredElytra.isValidRepairItem accepts superclass OR designated repair item (Phantom Membrane vs Enchanted Membrane); movementFactor stored .97/1 but search for getMovementFactor references in native classes finds declaration only, do not assert effective glide speed change. No creative flight. 
* Respawn Obelisk recipe four Aurora Crystal blocks + two Eternal Crystals + three Amber Blocks (each block four gems). Six gems to set spawn, not recurring six per death; PlayerMixin intercepts respawn lookup, normalizes top/middle to base, shuffles four horizontal adjacent directions, returns first state that does not block motion and has empty collision shape, otherwise empty Optional. Teach flat safe foundation and keep adjacent space clear. No extra life/keep inventory grant, no guaranteed safe spawn if surrounded by dangerous terrain, and no claim a runtime pack policy permits all dimension spawns.

### World structure and loot closure

14 exact worldgen structure IDs, all biome selectors read from tags/worldgen/biome/has_structure. Grouped by practical lesson, no fabricated boss or gated dungeon.
| Structure IDs | Native biome selector / instruction |
|---|---|
| end_bridge | Flower Islets, Waterfall Ponds, vanilla small End islands; traversal |
| end_lake | Foggy Mushroomland, Umbrella Jungle; aquatic resources |
| end_lake_normal | Lantern Woods; lake |
| end_lake_rare | Amber Land, Chorus Forest, Glowing Grasslands, Shadow Forest; lake |
| end_village | Dust Wastelands and Glowing Grasslands, minecraft:jigsaw start_pool betterend:village/center_piece; explore for gear/templates/bonus loot |
| eternal_portal | Chorus Forest, Dragon Graveyards, Dry Shrubland, Dust Wastelands, Foggy Mushroomland, Lantern Woods, Neon Oasis, Shadow Forest, Sulphur Springs, Umbrella Jungle and vanilla End Barrens/Highlands/Midlands; find restoreable frame |
| giant_ice_star | Ice Starfield; landmark |
| giant_mossy_glowshroom | Foggy Mushroomland; landmark |
| megalake | Megalake; aquatic resource habitat |
| megalake_small | Megalake Grove; aquatic habitat |
| mountain | Crystal Mountains; large terrain feature |
| painted_mountain | Painted Mountains; terrain feature |
| small_island | Flower Islets, Waterfall Ponds; terrain feature |
| sulphuric_cave | Sulphur Springs; cave/substrate |
All 128 native NBT templates read without errors. Actual literal chest reference association: end_village_template_loot occurs in village/decoration/stable_01 and houses/small_house_05,_14, plus biome/umbrella_jungle/house_1; end_village_bonus_loot occurs in houses/small_house_04,_08,_09,_13 and biome/blossoming_spires/house. Normal end_village_loot occurs in 12 templates; biome table in10 templates. Overlaps exist; counts not unique structures. Thus native templates AND rare vanilla Elytra bonus loot are concretely associated with village houses and some biome ruins, not merely unused data. No guaranteed Elytra chance per village or mandatory all-biomes prerequisite. Ten table contents in pass3. No independent village trade system evidenced (no native trade/villager classes in exact archive class-name inventory); village looting is not trading. Avoid claiming no external vanilla villagers can be present.

### Eternal Portal provider closure
WorldWeaver21.0.25 WoverPoiType.findPoiAround exact method: ensureLoadedAndValid, getInSquare with matching POI and Occupancy.ANY, filter within world border, sort ascending BlockPos.distSqr(target) then ascending Y, filter block state HORIZONTAL_AXIS, select first. Thus **nearest eligible POI by squared distance, lower Y breaks ties**, within native square query radius128. No guaranteed exclusive stored pair, actual search after coordinate scaling; tie beyond Y unspecified. Existing portal activation/reuse path concern from pass2 remains specific source-level uncertainty, not proven failure. Other library bytes not required to assert this provider behavior. YUNG main-island terrain/dragon/portal compatibility remains separately tracked integration.

### Exact advancement coverage and evaluation
[36 instructional lessons](betterend-new-dawn-quest-map.md) match 29 displayed advancement IDs exactly once; set difference empty in both directions, no duplicate IDs, every dependency exists and points backward. 862 nondisplay recipe/other records excluded from displayed-achievement count. Native hammer advancement only diamond/Thallasium/Terminite hammer OR; iron hammer valid bootstrap but not native credit. Thallasium and Terminite head/tool/armor criteria OR groups, sword criteria blade AND handle; Aeternium all five tool/head criteria and all four armor pieces AND despite description. All templates8, all Elytras3, all biomes27 AND. Village location criterion is real separate from all-biome display parent; visit as soon as accessible. Root location, enter_end dimension change, infusion nearby settlement, portal activation request before delay and actual travel distinguished. No FTB implementation. 29 factual axes covered across four passes; [separate eleven-domain evaluation](betterend-new-dawn-evaluation.md) 31/55, eight independent, Substantial. Industry and gathering superior, logistics/storage0, construction1, death/recovery2. 

Research COMPLETE at native quest-source depth. Actual effective loaded ore/EMC/recipe overrides, claims/extra-block events for Resonance, TMM player attribution, flight gates, End portal/newbie restrictions, main-island worldgen compatibility, other external mod config and specific reactivation concern remain downstream. Minor coefficients, each decoration feature and actual stochastic throughput not exhaustively quantified; no missing core progression step established. No runtime QA required for native research, no gameplay/config/quest/balance modifications, build or smoke. Integration writer reconcile shared index on merge; no shared writes here.
