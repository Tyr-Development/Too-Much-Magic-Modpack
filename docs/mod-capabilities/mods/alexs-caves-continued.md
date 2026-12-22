# Alex's Caves Continued — complete exact-binary family dossier

**Status: quest-source-ready / needs-review, 2026-11-30.** [Atlas #410](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/410). Independent six-biome adventure and native equipment/utility survey; four research passes complete. Docs only.

## 1. Exact evidence and pack boundary

Drive original alexscaves-1.1.2-neoforge+1.21.1.jar (75,288,961 bytes), SHA512 5682a99122d65df204d76e56795b5d11940fb4a387fe3b605f69086ce9bd7f94887d5b1f7bc3d7aeb709f644360edfc9f29c4cb7d7d016731f92e8bf931e21bc matches current mods/alexs-caves-continued.pw.toml (Modrinth cO2CvXug/wSeCJMlI). Python hashlib and zipfile.testzip None, 8919 entries,1564 classes. Metadata ID alexscaves, version1.1.2, Minecraft1.21.1, LGPL-3.0, mandatory CodxLib>=1.3.6. Parent pin mods/codxlib.pw.toml 1.5.1 SHA512 d3b71224c1514c9b055c3a73e07cc7c4c240b02a99f1e05f8a9d67b1007a56f3b87b2e4a2b3df55760202896b8f550602af8b7bd4cf691a8c73672d28826fc70; subsequently hash/CRC verified in §13. Do not substitute older upstream Alex's Caves 1.20.1/Citadel behavior.
467 recipe JSONs =301 shaped,41 shapeless,71 stonecutting,23 smelting,7 blasting,11 campfire,11 smoking,1 cave_map serializer,1 smithing trim. 146 advancement JSONs (all in alexscaves/ campaign subfolder, no separate recipe unlock folder), 51 enchantment JSONs,73 item tag JSONs,6 biome definitions,14 structure definitions and14 sets. 68 native English guide text entries (root plus six chapters and their resources, utilities, creatures); not Patchouli. Parsed full recipe census, advancement ID/trigger census, enchant IDs, guide resource/utility and selected creature text, selected loot and recipes. Generated26 javap -p -c listings in /tmp/acfirst, all exit0, selected handlers inspected, not every method in each class; javap -constants -p for six core classes. No game launched.
TMM existing integration index includes config/alexscaves_biome_generation/magnetic_caves.json and forlorn_hollows.json. Read both actual files:
| Biome | distance_from_spawn | rarity_offset | continentalness | depth | dimensions |
|---|---:|---:|---|---|---|
|Magnetic Caves|400|0|.4..1|.2..1.5|overworld|
|Forlorn Hollows|650|4|.4..1|.3..1.5|overworld|
Both disabled_completely=false. These are configured fields not measured nearest biome edge. Native ACServerConfig cave_biome_mean_width300 (comment average radius), mean separation900; cave map search attempts128000, search width64. Exact rare-biome placement distance algorithm and config precedence next; don't equate radius, continentalness or distance field to guaranteed safe spawn boundary. No other direct Alex-named config path in checked index; actual broad overrides not exhaustively audited.

## 2. First access — spelunkery and six independent branches

All six native rare biomes in Overworld; no portal dimension: magnetic_caves, primordial_caves, toxic_caves, abyssal_chasm, forlorn_hollows, candy_cavity. Native guide root: seek underground cabins (cartographers sometimes offer maps, mineshaft chests can contain maps), obtain Cave Tablets and Spelunkery Table. Craft Cave Book = book+Cave Tablet+gold nugget tag. Teach retaining spare tablet for translation. Tablet + paper in Spelunkery Table, reveal runes, compare lens translation to targeted word, solve three rounds; guide five guesses before failure. Actual SpelunkeryTableMenu.onMessageFromScreen consumes one tablet before result boolean check; on success consumes paper if in slot and copies tablet biome key to result, setupResultSlot and tutorial complete. On failure paper not consumed in this method, particle branch. No claim exact client puzzle counter server validated; do not teach packet manipulation. Codex unlocks biome guide and can be crafted with paper into biome-bound Cave Map via native special serializer. Actual search task/range, consumed codex, locator restrictions and progression persistence second pass.
Structure definitions and sets: abyssal_ruins, acid_pit, cake_cave, dino_bowl, donut_arch, ferrocave, forlorn_bridge, forlorn_canyon, gingerbread_town, licowitch_tower, ocean_trench, soda_bottle, underground_cabin, volcano. All14 sets identified; exact spacing and density not yet reviewed. Separate TMM surface-structure audit not changed.

## 3. Magnetic Caves

Native resource guide: Galena plentiful, Packed Galena -> iron nugget by smelting/blasting; Galena Ore -> iron ingot. Scarlet/Azure raw neodymium from nodes and pillars -> ingots, nodes/blocks. Ferrouslimeballs -> Metal Swarf -> Scrap Metal; can brew Magnetizing, target becomes magnet-responsive without metal armor. 
| Family | Acquisition and operation | Evidence boundary |
|---|---|---|
| Azure/Scarlet Magnets | neodymium crafts; repel/attract metal blocks, adjacent blocks linked by slime; same ingot increases range/opposite decreases | guide and compiled MagnetBlockEntity cap constant27; exact magnetic tag and range limits/clearance/redstone next |
| Magnetic Levitation Rail | Azure ingot recipe, carts levitate and move faster | guide; acceleration next |
| Galena Gauntlet | Teletor Telecore, ferrouslime materials; offhand controls mainhand magnetic tool/weapon, mining matching blocks or damaging mobs, repair Telecore | guide ~20 blocks; actual range, durability and ownership/claim interactions next |
| Seeking Arrows | Scarlet ingot route, homing arrows | guide |
| Hologram Projector/Holocoder | Notor Gizmo, Telecore, Azure; bind entity, insert Holocoder to display entity | guide, not actual remote transport |
| Tesla Bulb | Telecore and energized galena | guide; exact charge/damage next |
| Resistor Shield | Magnetron Heart of Iron; switch polarity by crouch-use, magnetic pulse while blocking | guide; actual damage/radius next |
| Magnetic Quarry | craft from4 scrap plates,2 diamonds,2 Azure Ingots, Heart of Iron; four Magnetic Lights at corners; Quarry Smasher (3 Azure+3 chains+2 Scarlet+Heavyweight from Boundroid) | exact recipes; QuarryBlockEntity FURTHEST_TORCH_DISTANCE=20, actual area search/mineable depth/claim/throughput next |

Quarry is genuine automated mining: guide rectangle behind block, lightning links all four lights, place Smasher in bounds; drops ejected from top, stops when no breakable blocks left. Not generation from nothing, not yet proof arbitrary 40x40 footprint or unrestricted bedrock mining. Need direct destroy/drop filters, loaded range, protection interaction and item pickup. Magnetic systems contain industrial capability despite pack magic-first policy; research does not remove/nerf them.

## 4. Primordial Caves

Limestone -> stackable spears, smooth limestone + charcoal cave painting. Pewen pine nuts, Ancient Jungle Tree Stars. Native Amber Monolith guide repopulates wildlife according to local fauna and species rarity. ACServerConfig amberMonolithMeanTime32000 ticks; actual eligibility and population cap/reload next. Not generic unrestricted mob spawner. Serene Salad removes Stun and tames selected dinosaurs; Seething Stew Rage scales damage with missing HP; Primordial Soup Haste and Relicheirus tree-felling behavior; cooked dinosaur chop ->12 nuggets; exact food effects/values next.
Native Primitive Club heavy bone recipe, guide stun up to15s; Primordial 3-piece armor enhances raw meat nutrition/healing/saturation (relevant TMM dragon food system; actual hook next). 
Tremorsaurus guide150HP/14 attack/8 armor; tame by repeated club stun followed by Serene Salad, commands follow/stay/wander, ride, attack, roar fear, breed with chops, egg imprint. Other actual tame achievements Vallumraptor, Subterranodon; Grottoceratops breeding, Relicheirus feeding, Atlatitan stomp, dinosaur minecart. Need exact taming probabilities and saddle/controls/caps. 
Luxtructosaurus actual createAttributes 600HP,20 armor,12 attack, .325 speed,256 follow; volcano encounter via Ominous Catalyst (8 Heavy Bones+Amber Curiosity), guide toss into volcano. Native loot table Tectonic Shard (quantity/conditions next). Guide molten power phases, stomps, rifts, ash and terrain mutations; no ordinary structure destruction guarantee under loaded claims. Defeat unlocks previously extinct species via Monoliths per guide, actual progression storage next. Extinction Spear channels spirits: attack bonus Tremorsaurus, hold-use defensive Grottoceratops spirits, thrown Subterranodon lifts/drops and spear returns; exact costs and damage next.

## 5. Toxic Caves

Native uranium ore/shard/ingot/block/rod loop, sulfur clusters and radon bottling near geothermal vents, polymer plates -> four Hazmat pieces, radiation-resistant foods. IrradiatedEffect compiled class present, exact armor protection, damage cadence and healing suppression next. Raygun guide rapid beam and irradiation, rods used for fuel; actual per-hit cost and charge next. Native siren detects dangerous events. Nuclear bomb/remote detonator are in-game large-scale destructive mechanics; actual configuration and claim behavior need targeted source audit, no owner-approved change. 
Nuclear Furnace component exact recipe4 raw uranium tag+4 Charred Remnants (Brainiac)+blast furnace ->2 components, assemble2x2x2 eight components. Native default nuclear_furnace_blasting_only=true, nuclear_furnace_custom_type=false. getSpeedReduction=.2 default, custom recipe branch .2, all-smelting branch .1. getMaxFissionTime ceil(6400*speedReduction) ->1280 ticks default (64s at20TPS); 640t if all-smelting. Guide one Uranium Rod smelts64 items when ordinary blasting time100t scales to20t. Actual recipe duration/burn idle/waste accounting and sided slot eligibility next, not blanket guarantee all recipes64 outputs. Five slots, static UP[0], DOWN[3,4], LEFT[2], RIGHT[1] arrays; exact item labels and relative facing checks next. MAX_WASTE=1000, MAX_BARRELING_TIME=100t (5s), getWastePerBarrel=100. getCriticality thresholds .35/.6/.8 of capacity, compare actual branch next. Native empty Metal Barrel -> Waste Drum via waste removal; stop meltdown advancement; do not assume standard furnace-safe operation or infinite waste. 
Tremorzilla actual 500HP/10 armor/30 attack/.3 speed/128 follow. Egg recipe5 Tectonic Shards + Immortal Embryo + Tremorsaurus Egg, requiring Primordial and Abyssal progression. Hullbreaker native loot includes Embryo and Enigmatic Engine. Guide egg needs tremendous explosion to hatch; taming radioactive waste, command/follow/stay/wander and ride/breath, breeding special explosive item described; exact hatching, food costs, ownership and destructive-beam restrictions next. Not a hostile boss kill requirement; endgame tamed mount. No generic tech/radiation unification decision.

## 6. Abyssal Chasm

Mussels grow/spread, guide faster on logs, pearls from harvest. Muck sea glass shards -> glass/Depth Glass. Abyssal Altar recipe4 abyssmarine+pearl; offer Pearl near Deep Ones to barter and raise reputation. Guide initially wary/stalking, negative opinion from harming them, neutral/helpful tiers and ally support. Gazing Pearl displays opinion. Exact reputation deltas/thresholds and barter tables next. Native Deep One guide30HP/3 damage; Knights and Mages additional roles. 
Marine Snow (Sea Pig) revives coral/grows sponges and sea life, Bioluminessence from Gossamer Worms -> glowing potions, underwater torch or Floater (rapid ascent). Dive suit from Abyssal Drowned and ruin chests; guide helmet refreshes40s water breathing out of water, chest toughness, leggings swim speed, boots muck movement. Exact effects/armor next. 
Submarine found damaged in ruins, copper repair/axe oxidation removal, air and floodlight; native construction uses Enigmatic Engine+copper cube+6 front Depth Glass. Exact multiblock validation/health/passengers/piloting and repairs next. Drain uses redstone to move fluid from above to below where space; exact volume/filter/claims next. 
Hullbreaker loot candidate Enigmatic Engine, Immortal Embryo, Sea Glass, copper, scrap. Deep One barter magic: Ink Bomb/Glow Ink Bomb, Ortholance charged waves, Magic Conch temporary allies anywhere, Sea Staff water projectiles; guide not exact mana (no independent magic energy account proven). Verify actual costs, cap and life. No generic water teleport, no broad independent trade system beyond reputation bartering.

## 7. Forlorn Hollows

Moth Dust scent-marks target; Moth Balls keep Gloomoths away from lights. Underzealot drops Desolate Dagger delayed follow-up blade; Corrodent teeth -> Haste brewing or Burrowing Arrow (guide mines up to5 blocks/penetrates targets). Vesper Stew food. Occult Gem -> Totem of Possession bound by hitting mob, hold-use while visible to control; contact triggers attacks, finite durability. Beholder + bound Occult Gem allows remote view same dimension, not teleport or cross-dimension camera. Actual distance/ownership/target filters and consumption next. 
Forsaken Idol exact recipe2 Thornwood Branches+6 Thornwood Logs+Occult Gem; underzealot sacrifice advancement and Forsaken progression, exact conditions next. Forsaken actual250HP,10 attack, .25 speed,.6 KB resist,64 follow. Native loot Pure Darkness -> Shadow Silk -> Dreadbow, Hood/Cloak. Dreadbow delayed volley from above, converts ordinary arrows into shadow variant. Hood+Cloak charge meter in darkness, guide10s flight in darkness, Darkened Apple extends; actual light threshold/charge/cooldown/flight integration next. Distinct darkness-powered flight, relevant pack earned flight; not arbitrary permanent creative flight.

## 8. Candy Cavity

Hot Chocolate staves off insomnia/phantoms; thrown ice cream removes potion effects; sugary food chance Sugar Rush, guide slows time for consumer/increases movement/attack, Sundae most effective; actual effect scope and global tick behavior next. Frostmint Spear freeze+area impact; Frostmint/Purple Soda reactive mechanic, Purple Soda rocket Elytra propulsion; Rainbounce Boots negate fall damage by bouncing; Candy Cane Hook grappling, dual wield; exact timings next. 
Shot Gum guide two ricocheting gumballs, five shots per Gumball Pile. Gobthumper attracts Gum Worm (actual150HP/10 armor/9 attack, follow128), Sweet Tooth native loot -> Sack of Sating. 
Sack actual calculateWholeStackHungerValue: nutrition*stack count if food property exists and item not in RESTRICTED_FROM_SACK_OF_SATING. Stores integer hunger, not saturation/effects. inventoryTick server player with stored hunger>0, not invulnerable, tickCount%100==0, canEat(false), timestamp absent or gameTime−last>40, calls FoodData.eat(1,.05), decrements stored hunger1 and writes feed timestamp. **One hunger point each five seconds per eligible sack**, not ordinary eating of original food. No confirmed unbounded capacity (integer representation, overflow and excluded/explosive tag next). This direct feeding is a material cross-mod integration question for TMM unified diet and hunger mechanics; ordinary food rewrite alone may not enforce dietary restrictions when consuming via sack. No config/recipe change.
Gingerbarrel stores collected items. Confection Oven recipe4 crumbs+Radiant Essence+2 candy canes+smoker+redstone. Compiled constants cooking100t(5s), cooldown300t(15s), army size5; tick sets gingerbreadSpawns5 and spawnIteratesBy20, makeGingerbreadMen creates them during cycle. Redstone activation, frosting color from Rock Candy beneath, attack opposing teams, pick up drops/deposit Gingerbarrel per guide. Not player-owned ordinary tameables by assumption; exact cooldown/team target/limited life and item collection next. 
Conversion Crucible recipe7 gold blocks+cauldron+Radiant Essence (Licowitch loot candidate). Biome Treat recipe4 rock candies+2 Radiant Essence+candy cane; guide bind by eating in desired biome when fully starving, drop bound treat into crucible, supply requested biome blocks, then final rare sacrifice. Compiled MAX_FILL_AMOUNT10, MAX_CONVERSION_TIME100t, getConversionAreaWidth10. Actual convertBiome invokes chunk biome resolver and converts terrain; shape/height/range, forbidden biome tags and final sacrifice matrix next. Not mere cosmetic tint. TMM claims, worldgen distance gates and cross-dimensional biome progression are specific integration review points, no evidence bypass or policy change. Licowitch drops Radiant Essence and candidate Sugar Staff, exact staff hex/peppermint effects next.

## 9. Enchantment and advancement census

51 enchantment JSONs, group by exact supported_items, level caps and actual item behavior next; do not assign names based only on theme. IDs: arrow_inducting, astral_transferring, bonking, bouncing_bolt, bouncy_ball, charting_call, chomping_spirit, crystallization, dark_nock, dazing_sweep, detonating_death, double_stab, energy_efficiency, enveloping_bubble, explosive_flavor, far_flung, ferrous_haste, field_extension, flinging, gamma_ray, heavy_slam, herd_phalanx, humungous_hex, impending_stab, lasting_morale, multiple_mint, peppermint_punting, plummeting_flight, precise_volley, rapid_possession, relentless_darkness, sated_blade, sea_swing, seapairing, second_wave, seekcandy, shaded_respite, sharp_cane, sightless, soak_seeking, solar, spell_lasting, straight_hook, swiftwood, targeted_ricochet, taxing_bellow, triple_splash, triple_split, tsunami, twilight_perfection, x_ray.
146 native advancement IDs, initial census from all campaign JSONs; final parent/criteria and teaching map not completed. Trigger counts across criteria: inventory98, killed25, interacted11, location11, hurt6, tame6, consume5, riding3, effects2, bred1 and 23 other custom/vanilla criterion families. Counts are criteria, not unique advancement count. Native IDs:
abyssal_bucket, acid_create_rust, atlatitan_stomp, beholder_far_away, bioluminescent_torch, bioluminesscence, breed_grottoceratops, burrowing_arrow, candy_cane_hook, caramel, caramel_apple, cave_book, cave_codex, cave_map, cave_painting, cave_tablet, confection_oven, conversion_crucible, convert_biome, convert_nether_biome, cooked_dinosaur_chop, cooked_mussel, deep_one_items, deep_ones_become_helpful, deep_ones_become_neutral, deep_sea_sushi_roll, deepsight, defeat_big_dinosaur, defeat_boundroid, defeat_brainiac, defeat_caniac, defeat_corrodent, defeat_forsaken, defeat_gloomoth, defeat_gum_worm, defeat_gumbeeper, defeat_luxtructosaurus, defeat_magnetron, defeat_mine_guardian, defeat_notor, defeat_nucleeper, defeat_watcher, defuse_nuclear_bomb, desolate_dagger, dinosaur_nugget, dinosaurs_minecart, discover_abyssal_chasm, discover_abyssal_ruins, discover_candy_cavity, discover_dinosaur, discover_forlorn_hollows, discover_magnetic_caves, discover_primordial_caves, discover_toxic_caves, discover_underzealot, diving_armor, dreadbow, eat_block_of_chocolate, eat_candy_cane, eat_darkened_apple, eat_radiation_foods, enter_acid_with_armor, enter_purple_soda, extinction_spear, feed_gammaroach, feed_gummy_bear, feed_relicheirus, fiddlehead, finished_quarry, floater, frostmint_explosion, frostmint_spear, galena_gauntlet_challenge, gelatin, gingerbread_armor, gingerbread_crumbs, gingerbread_town, gobthumper, guano, gummy_rings, hatch_tremorzilla_egg, hazmat_armor, hologram_projector, jelly_bean, licowitch_tower, limestone, magnet, magnetic_levitation_rail, marine_snow, moth_ball, mussel, mystery_cave_painting, neodymium, neodymium_ingot, nuclear_bomb, nuclear_furnace_component, ominous_catalyst, pearl, pearl_on_abyssal_altar, polymer_plate, primitive_club, primordial_armor, quarry, radgill_bucket, radiant_essence, radon_bottle, rainbounce_boots, raygun, remote_detonation, repair_submarine, resistor_shield, ride_gum_worm, ride_nuclear_bomb, ride_submarine, root, sack_of_sating, seeking_arrow, serene_salad, shadow_armor, shadow_silk, shot_gum, stalked_by_deep_one, stop_nuclear_furnace_meltdown, sugar_rush, sulfur_dust, summon_luxtructosaurus, sundae, sweetish_fish_bucket, tame_candicorn, tame_raycat, tame_subterranodon, tame_tremorsaurus, tame_tremorzilla, tame_vallumraptor, telecore, totem_of_possession, toxic_paste, trade_with_deep_one, tree_star, tremorzilla_egg, tremorzilla_kill_beam, trilocaris_bucket, underzealot_sacrifice, uranium, uranium_rod, walk_on_rock_candy.

## 10. Preliminary all29 axes

| Axis | Significant native evidence |
|---|---|
| gear | primordial/hazmat/diving/darkness/gingerbread, weapons, hooks and boots |
| movement | rails, mounts, submarine, darkness flight, floater, grappling, rockets |
| ore_processing | galena and uranium processing, Nuclear Furnace |
| storage | Gingerbarrel, Metal Barrel, Sack nutrition, chest boats |
| crafting | native recipes, Spelunkery, special multiblocks, Crucible |
| logistics | magnets, magnetic rails, gingerbread item retrieval |
| buffs | Rage/Haste/Sugar Rush, food and armor |
| external_compatibility | CodxLib, common tags/vanilla recipe types; pack food/worldgen |
| mob_farming | Amber Monolith repopulation, mussels, oven automata |
| ore_generation | quarry consumes terrain, no independent ore-from-nothing established |
| permanent_power | learned cave information and equipment, no innate skill tree established |
| general_generation | fauna repopulation, mussel/sea resources, food growth |
| direct_damage | wide weapon families, mounts, bosses |
| block_breaking | quarry, gauntlet, burrowing arrow, specialized terrain effects |
| permanent_pets | tameable dinosaurs/Raycat/Candicorn and Tremorzilla |
| temporary_pets | Magic Conch allies, oven automata (lifetime/ownership pending) |
| defense | armor, Resistor Shield, spirits, Rainbounce |
| healing_recovery | radiation-food exceptions, sack nutrition, ally support |
| debuff_control | radiation, Stun, scent, freeze, cleansing and magnetic effects |
| energy | uranium fuel, darkness charge, weapon ammo, no generic FE established |
| automation_control | quarry, furnace, magnets, oven, drain |
| agriculture | native trees, plants, mussels, livestock, sea life |
| detection_information | tablet/codex/maps, Beholder, hologram, reputation |
| equipment_augmentation | 51 native enchantments across 14 item families, exact caps §12.5; trim |
| world_manipulation | actual biome conversion, magnets, drain, hazardous terrain effects |
| world_content | six Overworld caves,14 structures, multiple encounter chains |
| death_respawn | no independent player revival established; temporary movement protection not resurrection |
| trade_economy | Deep One reputation-based pearl barter |
| progression_tiers | six resource chains, boss loot, cross-biome Tremorzilla gate |

## 11. Remaining research

Second pass prioritize mechanical numerical depth across Magnetic/Toxic/Candy automation and food, cave locator/placement, radiation and Hazmat, Crucible target restrictions, Darkness flight, native enchantment max-level and supported-item ledger. Then creatures/taming/reputation/weapon/armor/transport and final all146 native advancement instructional map, separate editorial domain evaluation. Because of size may need more than two remaining passes, preserve coherent checkpoints. No rating yet. Actual pack config readback only two biome files, no inferred effective spawn safety or runtime failure. No gameplay, config, balance, worldgen, quest or build changes.

## 12. Second pass — machinery, radiation, food, enchanting (2026-11-29)

Reopened exact mounted 75,288,961-byte JAR; SHA512 matches §1 and zipfile.testzip None. Re-read compiled pass1 machinery/effect listings, generated16 supplementary javap -p -c listings in /tmp/ac2 including ACFoods, PlayerMixin, RaygunItem, HazmatArmorItem, PrimordialArmorItem, CaveBiomeMapWorldWorker, DrainBlock, ACServerConfig and ACEnchantmentRegistry. One duplicate basename LivingEntityMixin output may be overwritten by Citadel mixin; do not assert ordinary LivingEntity hook conclusively inspected. Parsed all51 enchantment JSON max_level/supported_items/effects, exact tags, food static initializer. Selected methods inspected, not every listing in full. CodxLib subsequently hash/CRC verified in §13. Native defaults, not effective measured loaded pack.

### 12.1 Quarry and Nuclear Furnace

QuarryBlockEntity.findMinableBlock scans interior columns (minX+1..maxX exclusive, likewise Z), descends from current scan Y until eligible block or minBuildHeight+1, picks highest eligible position across columns. isMinable rejects #alexscaves:unmovable (native #minecraft:wither_immune), air, replaceable blocks and defaultDestroyTime<0. Not ordinary tool harvest-tier predicate. QuarrySmasherEntity.tick uses Level.destroyBlock(pos,true), sets blockBreakCooldown35t and item pulling20t afterward. At best one target per35 ticks (1.75s nominal floor between breaks; movement/target search adds delay). Not all drops guaranteed, direct world mutation not proof claim bypass. Four lights and search distance20 from §3, exact footprint bounds not completely resolved. No chunkloader or new ore generation inferred.
Nuclear Furnace actual five slots: 0 cooking input,1 fuel rod,2 empty barrel,3 recipe output,4 Waste Drum output. Relative to FACING: clockwise side slot2, counterclockwise slot1, DOWN[3,4], remaining faces[0]. canPlaceItem checks recipe for slot0, rejects outputs3/4; fuel/barrel valid tags enforced during tick rather than sided insert validation. canTakeItemThroughFace returns true, exposed slots still matter. Native throughput: default blasting duration scaled .2, custom recipe mode .2, all smelting .1; fuel starts1280t default, decrements every ticking update even when input absent/output blocked, each consumed rod adds100 waste instantly. Actual cook completion after progress threshold may add one tick overhead, no guarantee64 output for arbitrary recipes. 
Waste capacity1000, criticality0 below350,1 at350..599,2 at600..799,3 at>=800. At2 attempts spreadFire with probability.05 each server tick, at3 .2; not merely aesthetic warning. When waste>=100 and valid barrel and output space, barrelTime increments to100 then on subsequent tick consumes1 barrel, generates1 Waste Drum and removes100 waste. Interrupted conditions reset timer. At end of tick waste>=1000 invokes destroyWhileCritical(true); do not deliberately trigger meltdown for required lesson. Stop-meltdown criterion fires for last interacting player when barrel extraction reduces criticality3 to<=2. Rod/waste balance allows steady automation if barrel supply and output remain available; no proven claim protection on hazardous operations. Guide 64 items/rod is nominal example for100t blasting recipes, not universal yield. 
No industrial recipe/config changes. Actual magnetic gauntlet, rail, bulb, magnet range and Drain throughput remain partially guide-backed; close significant missing coefficients in next pass as needed.

### 12.2 Radiation and food-system interactions

IrradiatedEffect.shouldTick returns false for amplifier0, otherwise interval floor(200/amplifier) ticks, tick when remainingDuration modulo interval equals floor(interval/2); interval<=1 always. Native effect level II (amp1) ~10s, III ~5s, IV ~3.3s between qualifying ticks, not fixed per-second damage. Raycat excluded explicitly in tick. Damage magnitude d=1−.25*N worn Hazmat pieces; damage attempt if randomFloat<d+.1. N0/1/2/3/4 gives d1/.75/.5/.25/0 and chance100/85/60/35/10%; zero magnitude with full set, not absolute removal of effect. Unarmored Player also causeFoodExhaustion(.4) on qualifying effect tick. Curative items empty; no ordinary milk cure assumed. Native #alexscaves:resists_radiation includes nucleeper,radgill,brainiac,gammaroach,raycat,tremorzilla. Exact effect application and healing suppression handlers, raygun and armor acquisition remaining pass3; do not generalize tag immunity to all incoming damage.
Sack of Sating §8 verified direct FoodData.eat(1,.05), once100 ticks subject to shared timestamp>40 and food deficit. Native restricted_from_sack_of_sating tag empty. Native explodes_sack_of_sating optional IDs artifacts:eternal_steak, artifacts:everlasting_beef, foodexpansion:forbidden_fruit, foodexpansion:golden_feast; presence in tag alone not proof all four installed or actual explosion branch validated. Specific compatibility with our artifact food and diet rules, not confirmed bypass. 
PlayerMixin.ac_eat intercepts ordinary FoodData.eat(FoodProperties) for #alexscaves:raw_meats; reads PrimordialArmorItem.getExtraSaturationFromArmor, if nonzero and food properties exist invokes FoodData.eat(original nutrition+bonus, original saturationModifier+.125*bonus). This is an independent direct nutrition/saturation route beyond food components; exact per-piece bonus and healing handler next pass. Unified diet/dragon/Monk food policy must account for this, not assume rewriting nutrition alone covers every path. No changed food tags or values.

Native ACFoods static initializer all food initializer entries inspected (nutrition/saturation modifier, NOT actual saturation points). Relevant dishes:
| Food | Nutrition | Sat modifier | Confirmed special effects/notes |
|---|---:|---:|---|
|Trilocaris Tail / cooked|2 /5|.3 /.5|meat|
|Pine Nuts|2|.175|ordinary|
|Dinosaur Nuggets|3|.3|fast meat|
|Serene Salad|5|.35|bowl, separate Stun-removal item path guide|
|Seething Stew|6|.6|Rage I2200t (110s), guaranteed|
|Primordial Soup|6|.6|Haste I800t (40s), guaranteed|
|Radgill / cooked|2 /5|.2 /.3|native irradiation effect path, exact probability next|
|Spelunkie|2|.1|native food|
|Slam|4|.5|native food|
|Soylent Green|3|.35|native food|
|Lanternfish / cooked|1 /2|.175 /.3|fish|
|Tripodfish / cooked|2 /5|.2 /.34|fish|
|Sea Pig|1|.2|native food|
|Cooked Mussel|4|.3|native food|
|Deep Sea Sushi Roll|7|.4|native food|
|Stinky Fish|1|.1|native food|
|Vesper Wing / Soup|3 /5|.2 /.3|native food|
|Darkened Apple|4|.35|darkness utility, actual extension next|
|Sundae|12|.35|Sugar Rush family; exact effect chance/duration next|
|Hot Chocolate Bottle|4|.25|insomnia utility, exact handler next|
|Alex Meal|40|5|native food definition, survival acquisition not established|
|Biome Treat / bound|20 /1|.1 /.1|special biome binding|
Other candy native food definitions: Block of Chocolate2/.1, Block of Frosting1/.1, Sweet Puff1/.1, Cake Layer1/.1, Cookie2/.1, Cookie Half1/.05, Dough2/.1, Licoroot3/.1, Licoroot Vine1/.1, Small Peppermint3/.15, Large Peppermint5/.15, Vanilla/Chocolate/Sweetberry Ice Cream each4/.2, Sprinkles1/.1, Giant Sweetberry5/.2, Candy Cane2/.1, Candy Cane Pole1/.1, Lollipop Bunch1/.1, Frostmint3/.1, Sugar Glass1/.1, Sundrop5/.2, Gummy Ring3/.15, Rock Candy2/.1, Jelly Bean1/.05, Gingerbread4/.1, Gingerbread Half2/.1, Gingerbread Crumbs1/.1, Purple Soda Bottle2/.1, Sweetish Fish2/.2, Gelatin3/.25, Peppermint Powder1/.1, Caramel2/.3, Caramel Apple6/.2, Gumball Pile3/.2. These values native only; actual effective food rewrite separate.

SugarRushEffect.enterSlowMotion creates LocalEntityTickRateModifier keyed to consumer entity ID/dimension, numeric argument10.0, duration and scale; if matching modifier exists refreshes max duration. leaveSlowMotion removes matching modifier. Not an unconditional global server tick-rate change. Need inspect embedded tracker applicability and actual food effect probabilities before claiming exact other-player/mob speed. Darkness cloak native config charge1000t (50s), flight200t (10s); canChargeUp calls DarknessIncarnateEffect.isInLight(entity,11), actual activation/termination and key semantics next.

### 12.3 Conversion Crucible

Compiled convertBiome resolves target registry holder; if missing returns. getConversionAreaWidth=10; bounding box extends ceil(width*.5)+1=6 blocks each axis from crucible (13x13x13 inclusive search bounds). Actual biome writes through quart-coordinate resolver and already available FULL chunks (getChunk create=false); not exactly 1,000 blocks or entire chunk, no forced generation inferred. Terrain replacement separate recursive spread. Nearby non-spectator players in ±32 AABB get conversion advancement (not only owner); Nether biome advancement when target IS_NETHER and current dimension bedWorks. Actual target material and dimension gates from BiomeTreat/Crucible start need final verification; cannot claim arbitrary registry biome accessible. 
Final sacrifice exact getFinalSacrificeForBiome:
| Target | Item consumed for final sacrifice |
|---|---|
|Magnetic Caves|Heart of Iron|
|Primordial Caves|Tectonic Shard|
|Toxic Caves|Nuclear Bomb|
|Abyssal Chasm|Enigmatic Engine|
|Forlorn Hollows|Pure Darkness|
|Candy Cavity|Sweet Tooth|
|Nether-tagged biome|Netherite Ingot|
|End-tagged biome|Dragon's Breath|
|Other biome|Diamond|
Ten fill stages and100t nominal conversion as §8. This is a legitimate costly biome-editing system, material cross-biome progression and claim/distance gate interaction; no proof bypass or proposal to disable. Exact requested block reroll and conversion shape/terrain count not yet quantified. Confection Oven five soldiers/100t cook/300t cooldown and team item collection §8; actual redstone trigger and lifetime next.

### 12.4 Cave mapping and spawn controls

Pack exact two biome overrides §1 remain unchanged. Native cave map search attempts128000, search width64, special serializer; CaveBiomeMapWorldWorker compiled listing generated but actual search coordinate/distance algorithm not yet fully reviewed. Do not infer guaranteed spawn radius or synchronous search. Spelunkery puzzle §2. 
Native all six cave types independent; map travel and geometry are distinct from biome conversion. No gameplay/claim/worldgen changes.

### 12.5 All51 enchantments: exact native item-family and max-level ledger

All data/alexscaves/enchantment/*.json read, max_level and supported_items exact (each tag #alexscaves:enchantable/<family>). All51 effects JSON objects empty: behavior is in item/entity code rather than ordinary declarative enchantment effect components. Max levels below are native, not Apotheosis-adjusted effective levels. No claim overcap safe or guaranteed scaling. Actual behavioral descriptions beyond already traced families remain pass3, use item handlers/localization rather than infer by name.
| Supported family | Enchantment IDs (native max level) |
|---|---|
|resistor_shield|arrow_inducting1, heavy_slam3|
|totem_of_possession|astral_transferring1, detonating_death1, rapid_possession3, sightless1|
|primitive_club|bonking1, dazing_sweep2, swiftwood3|
|sea_staff|bouncing_bolt1, enveloping_bubble1, seapairing1, soak_seeking3, triple_splash1|
|shot_gum|bouncy_ball3, explosive_flavor1, targeted_ricochet1, triple_split1|
|magic_conch|charting_call4, lasting_morale3, taxing_bellow1|
|extinction_spear|chomping_spirit2, herd_phalanx3, plummeting_flight3|
|galena_gauntlet|crystallization1, ferrous_haste1, field_extension4|
|dreadbow|dark_nock3, precise_volley1, relentless_darkness1, shaded_respite1, twilight_perfection3|
|desolate_dagger|double_stab1, impending_stab3, sated_blade2|
|raygun|energy_efficiency3, gamma_ray1, solar1, x_ray1|
|candy_cane_hook|far_flung3, sharp_cane2, straight_hook1|
|ortholance|flinging3, sea_swing1, second_wave1, tsunami1|
|sugar_staff|humungous_hex2, multiple_mint2, peppermint_punting1, seekcandy1, spell_lasting3|
Total51,14 families. Actual exclusive_set, cost/rarity and effects per handler next; no unsupported effects or broad enchantability assumed.

### 12.6 Checkpoint and next pass

Pass2 records actual waste accounting/automation and criticality, quarry target restrictions/cadence, radiation formulas, direct food paths, native food nutrition, actual Crucible final sacrifice/bounds, all51 enchantment item/max-level mappings. Detailed native magnet/oven/Drain controls, actual spawn/cave-map search, individual enchant behavior, food-effect probabilities, radiation application/healing, armor and creature mechanics remain incompletely reviewed. Continue agreed pass3 creatures, combat, mobility, equipment/enchant effects and remaining substantial operations; fourth instructional map all146 native IDs/evaluation. No rating yet, no gameplay/config/balance/quest/build changes.

## 13. Third pass — companions, diplomacy, magic and equipment (2026-11-30)

Reopened actual mounted Alex's Caves1.1.2 JAR; SHA512 matches §1, CRC None. Fetched exact CodxLib1.5.1 from Drive ID 1p4mPo7oiEyr7KDY2L2NB0-l62bhRG0q6, 191680 bytes; SHA512 d3b71224c1514c9b055c3a73e07cc7c4c240b02a99f1e05f8a9d67b1007a56f3b87b2e4a2b3df55760202896b8f550602af8b7bd4cf691a8c73672d28826fc70 matches current pin, zipfile.testzip None. CodxLib class inventory inspected; no claim comprehensive dependency implementation review. Generated 40 selected javap -p -c listings and 9 supplemental listings, separate full class paths for two LivingEntityMixin classes. Read relevant methods, not every listing in entirety. Actual pinned English enchant descriptions and selected creature guides/three barter loot JSONs inspected. No gameplay.

### 13.1 Taming and ownership

| Creature | Actual taming gate and probability | Operation |
|---|---|---|
| Tremorsaurus | Serene Salad on untamed stunned creature removes Stunned and increments tameAttempts; attempts1–3 cannot succeed, attempts4–8 each 1/2, attempt9 guaranteed (attempts>8) | stun with club then feed, repeat when necessary; native guide commands and rider attacks/roar, chop breeding |
| Vallumraptor | Serene Salad while relaxedFor>0 and untamed; heals5, clears relaxed timer, tames immediately and sets command1/sit | guide: steal and eat Dinosaur Nugget from chest to potentially relax; owner commands, nugget breeding, egg imprint |
| Subterranodon | raw or cooked Trilocaris Tail while untamed, consumes1, 1/3 chance | ride/flight controls; native onKeyPacket requires passenger of same vehicle |
| Raycat | raw Radgill, consumes1, 1/3 chance | owner non-food/non-sneak interaction cycles three commands, guide breeding with Radgill, radiation absorption below |
| Candicorn | Caramel Apple, consumes1, 1/3 chance | saddle consumed once if saddleable and not saddled; owner command cycle and ride |
| Tremorzilla | Waste Drum while untamed, idle animation; consume1, chew; at animation tick34 increments attempts; from attempt4 onward 1/3 chance | mature owner can mount; sneak owner command; no guaranteed attempt9 observed in this branch |

Attempts are creature-local, not universal fixed number of food items; interrupted animations, persistence and effective loaded TMM restrictions can change actual outcomes. No additional taming assumptions for unrelated animals. Native guide tame dinosaur offspring imprint, not automatic ownership of every wild egg. Precise egg hatching trigger/beam and saddle-independent passenger checks, other native animal breeding and control coefficients remain scoped final questions, not fabricated.

Raycat absorption: server chooses irradiated owner or eligible nearby entity; starts absorption amount1, reduces .05 per entity tick; on reaching zero, removes target Irradiated then reapplies same remaining duration with amplifier−1 if old amplifier>0, otherwise removes entirely. Nominal ~1s channel, resets cooldown300+nextInt(300) ticks (15–29.95s); selection and actual channel may delay. Raycat itself is excluded from radiation damage tick, heals from absorbed radiation; guide repels Nucleepers. This is level reduction, not unconditional instant full cleanse.

### 13.2 Deep One diplomacy and Magic Conch

DeepOneReaction.fromReputation thresholds exact: <=−10 aggressive, −9..10 stalking,11..30 neutral,>=31 helpful. ACWorldData.getDeepOneReputation default0, set clamps−100..100. UUID keyed; all three species use shared world data, not separate per-mob affection. DeepOneBaseEntity.hurt after successful player-attributed damage except DEEP_ONE_IGNORES subtracts5 if alive,15 if killed (instead of5). Corner escape ink branch subtracts1. AbyssalAltarBlockEntity trade interaction awards placingPlayer UUID +5 then clears attribution. Thus from0 nominal3 qualifying trades reach neutral,7 reach helpful, if no intervening losses. Pearl on altar and nearby Deep One, guide approach without attacking. Actual barter candidate weights, not guaranteed output rates:
- Ordinary deep_one_barter: Gazing Pearl26, sponge20, mussel25, Ink Bomb35, sea glass10, kelp70 and other seafood/materials.
- Knight deep_one_knight_barter: Trident5, Ortholance10, Magic Conch10, prismarine crystals80, shards70, other armor/materials.
- Mage deep_one_mage_barter: Sea Staff12, diamond6, experience bottle20, prismarine60, glow ink bomb24, other ocean and enchanting goods.
These are weighted loot entries not percentages; full rolls/conditions govern realized results. Teach bartering with each species, not killing for those items. Guide base HP/attack Deep One30/3, Knight60/5 before weapon, Mage80/4; not final weapon damage.

MagicConchItem.releaseUsing needs held>25t (1.25s threshold strictly greater). Default requested3 Deep Ones,2 Knights,1 Mage (nextInt(1) always0), each species retries up to99 placement attempts, successful entities setSummonedBy(caster,duration). Base duration1200t=60s; Lasting Morale adds400t=20s per level, same cooldown as duration (at native maxIII120s). Ordinary cast uses1 durability. Taxing Bellow alternative marks reputation cost−2 once if at least one successful summon; uses setDamageValue(min(0,oldDamage−1)), not ordinary durability damage. This is an odd reset expression; do not promise normal preservation of partial wear. 
**Specific code discrepancy**: Charting Call>0 branch invokes nextInt(max(level−2,0)) and nextInt(max(level−3,0)); bounds zero at native levels I–II (knight) or I–III (mage). Standard RandomSource.nextInt(0) invalid; likely exception at these enchant levels if path reached. Level IV has positive bounds. Do not require this enchant or deliberately reproduce on live server; targeted source/isolated observation or patch decision downstream. No gameplay failure observed. Base six requested summons independently placement-dependent, not guaranteed six per cast.

### 13.3 Food, radiation, and flight

PrimordialArmorItem.getExtraSaturationFromArmor counts matching helmet/tunic/pants, one each, max3. PlayerMixin raw_meats route adds count to original nutrition and .125*count to saturation modifier. Full set +3 nutrition and+.375 saturation modifier; not +.375 absolute saturation points. Distinct food pipeline path §12.2.
ACItemRegistry instantiates RadiationRemovingFoodItem for Spelunkie, Slam and Soylent Green. finishUsingItem while Irradiated and food property present directly sets health=min(maxHP,HP+ceil(1.5*nutrition+1)); native food values give4/7/6HP respectively. Does not itself remove radiation; item class name misleading. Direct setHealth rather than heal method, important when ordinary healing suppressed. Effective TMM rewritten nutrition may affect amount. Actual healing-event cancellation verified in §14. 
Raygun actual charge consumption uses spent charge0..1000; after spin-up full intensity increments by1 every 2+floor(1.5*EnergyEfficiencyLevel) ticks outside creative, native levelIII interval6 rather than2. Nominal full uninterrupted discharge100s base/300s at III after spin-up, not damage-per-hit cost. Range literal25 in beam calculation; X-Ray modifies trace branch, Gamma Ray changes radiation branch, Solar recharge branch present. Full damage and radiation application cadence still final.
DarknessArmorItem.canChargeUp checks matching Hood, no active Darkness Incarnate, block light<11 (root vehicle position), direct sunlight treated as15; native charge1000t. Keybind consumes meter and applies Darkness Incarnate200t, as §12.2. DarknessIncarnateEffect.tick calls toggleFlight(true): sets mayfly=true and flying=true on ServerPlayer, flight speed.05*4=.2, resets fall distance. Effect end restores speed.05, disables flying and mayfly for noncreative nonspectator, sets slow-falling flag. This is actual temporary creative-style flight, unlike Aether burst. Effect tick itself does not check light; charging/activation checks separate; do not promise exact light termination without external listener review. DarkenedAppleItem adds600t (30s) to remaining duration if already affected and valid food property; no standalone flight on ordinary apple use. This directly modifies vanilla ability flags and can collide with Progression/other flight providers on effect end. No pack change proposed.
DivingArmorItem leggings add +.5 swim-speed attribute, chestplate alone receives material toughness; do not multiply material toughness by four. Helmet/boots guide utilities §6. SubmarineEntity copper ingot repair consumes1, lowers damage level by1 (clamped0), resets accumulated damage; honeycomb wax interaction and axe oxidation removal guide, actual wax flag set on use. Native construction/piloting route §6, exact passenger/cube bounds final. 
GalenaGauntletItem.onUseTick accepts opposite hand stack with native magnetic_items tag, or galena_gauntlet_crystallization_items when enchant present; finds existing MagneticWeaponEntity controlled by same entity in inflated64 AABB before creating another. 64 is entity lookup, not proven maximum manipulation range. Remote mining handler still final; actual claim interaction not demonstrated.

### 13.4 Native enchantment operation ledger — all51

Exact supported tags/caps in §12.5. All English .desc entries inspected and paraphrased here; source distinguishes advertised behavior from numerical bytecode verification. Main item code confirmed references to most relevant enchant keys; projectile/listener implementations not exhaustively traced. Do not infer scaling beyond native caps or all combinations valid.
| Family | Native enchant effects (guide/localization unless explicitly quantified above) |
|---|---|
| Galena Gauntlet | Field Extension extends manipulation reach; Crystallization permits crystal tools (actual tag branch); Ferrous Haste accelerates remote attacks/mining. |
| Resistor Shield | Arrow Inducting changes reflected arrows into seeking arrows; Heavy Slam increases initial slam damage. |
| Primitive Club | Bonking chance at mob heads; Dazing Sweep expands stun area; Swiftwood faster swings. |
| Extinction Spear | Chomping Spirit enhances biting spirit damage; Herd Phalanx more defensive heads; Plummeting Flight carries enemies higher/longer. |
| Raygun | Energy Efficiency discharge interval above; Solar sunlight recharge; X-Ray beam through walls; Gamma Ray blue radiation. |
| Ortholance | Flinging launch range; Tsunami single larger wave; Second Wave delayed follow-up; Sea Swing forward wave on swing. |
| Magic Conch | Charting Call extra allies (specific invalid-bound concern above); Lasting Morale +20s/level; Taxing Bellow reputation instead of ordinary durability. |
| Sea Staff | Soak Seeking improves homing; Triple Splash +2 bolts; Enveloping Bubble traps target; Bouncing Bolt redirects to second target; Seapairing occasional submerged repair. |
| Totem of Possession | Rapid Possession faster controlled mob; Sightless removes direct line-of-sight requirement; Detonating Death explosion on possessed mob death; Astral Transferring switches possession to healthier enemy in combat. |
| Desolate Dagger | Impending Stab delays and increases follow-up damage; Double Stab two spectral blades; Sated Blade grants attacker food saturation (specific food-system interaction). |
| Dreadbow | Dark Nock faster fire; Precise Volley tighter area; Relentless Darkness continuous forward fire; Twilight Perfection double damage at precise charge; Shaded Respite no ordinary arrow/durability use in darkness. |
| Shot Gum | Targeted Ricochet bounces toward nearby target; Triple Split spawns three extra gumballs on first hit; Bouncy Ball +2 bounces/level; Explosive Flavor switches to single slow exploding projectile. |
| Candy Cane Hook | Far Flung extends launch; Sharp Cane 3 damage/level on attach; Straight Hook direct gravity-free launch. |
| Sugar Staff | Spell Lasting +3s hex/level; Humungous Hex +1 block width/level; Multiple Mint +1 peppermint/level; Peppermint Punting forward bouncing instead of orbit; Seekcandy homing toward looked-at target. |

No undocumented enchantment families added. The 51 data maxima and descriptions covered, not a claim all51 actual numerical code paths independently verified. Next final pass should prioritize significant uncertain effects (possession limits, radiation heal/application, native mobility and destruction, oven/magnets/map/Crucible gates, Tremorzilla, native guide and advancement crosswalk). No requirement to exhaust every minor coefficient for instructional completeness.

### 13.5 Checkpoint

Pass3 substantive taming/reputation/temporary allies, radiation relief, armor and flight, submarine repair, gauntlet eligibility, all51 native enchant descriptions plus selected actual formulas. Pass4 close remaining significant operations and all146 actual advancements/criteria and instructional map, separate breadth evaluation. Charting Call invalid random bounds, Taxing Bellow durability oddity, direct flight flags, food direct writes and claim interactions are specific integration review findings, not proven runtime failures. Both pinned binaries now hash and CRC verified. No gameplay, config, balance, worldgen, quest or build changes.

## 14. Final pass — high-impact operation closure (2026-11-30)

Reopened both exact binaries, computed SHA512 and zipfile.testzip None for each; hashes match current Packwiz pins in §§1/13. Generated43 full-class-name javap -p -c listings, exit0 for all, under /tmp/acfinal, selected significant methods inspected. Reparsed all146 native advancement JSONs, traversed parent tree and read trigger/requirements, selected exact predicates. No runtime execution or modification of binaries.

### 14.1 Possession, remote observation and radiation

TotemOfPossessionItem base durability1000. hurtEnemy binds living target UUID and serializes target tag, except #alexscaves:resists_totem_of_possession or player if player config disabled. Native resistance tag #c:bosses, warden, armor_stand, hullbreaker, forsaken, atlatitan, tremorzilla. Default totem_of_possession_works_on_players=true. Use refreshes bound entity ID on server and only starts when live resolved target and actual isEntityLookingAt check (or Sightless). onUseTick rechecks validity, look and player configuration. Every second server tick outside creative increments damage1 directly; nominal 100s on fresh item at20TPS. Stops/reset bound when durability exhausted or target invalid/dead; release clears possession. The 5.0 argument to look helper is not a five-block range; do not claim exact maximal distance. Detonating Death branch calls TotemExplosion with KEEP block interaction; not ordinary world destruction. Native PvP control is explicit, flag for separate owner policy before permitting unrestricted player possession. Not evidence of an ownership/permission bypass.
BeholderBlockEntity startObserving links current user, tracks eye orientation; guide uses bound Occult Gem in same dimension, no actual player teleport. Teach remote observation not cross-dimensional viewing or an unlimited loaded-chunk guarantee.
CommonEvents.livingHeal calls acLivingHeal; if entity has IRRADIATED and entity type not in RESISTS_RADIATION, cancels LivingHealEvent. Thus ordinary regeneration/healing subject to that event is blocked regardless of Hazmat piece count. Direct setHealth foods and Raycat absorption §13 are real alternate paths; no general guarantee other mods bypass or respect this event. Radiation application from relevant weapons/environment guide, precise per-source cadence not all quantified.

### 14.2 Machinery and biome editing

MagnetBlockEntity.getEffectiveRange = clamp(5+extenderIngots−retracterIngots,1,64) for Azure, +1 for Scarlet. Native starting effective range5/6 blocks, maximum64/65. gatherAttachedBlocks checks current list size against27 (movement/attachment filters still apply); not a guarantee every 27-block contraption moves. Native redstone control, matching/opposite ingots and magnetic block tags §§3/12. Teach test small assemblies in permitted area. Galena Gauntlet uses opposite hand eligible stack and creates controller-UUID MagneticWeaponEntity, returns/plops stack on losing controller, distinct getDigSpeed and hurtEntity handlers; no claim remote mining automatically bypasses protection or can harvest everything. Exact maximum reach and all special weapon combinations not quantified. 
Confection Oven activates while POWERED and cooldown=0, starts −100t cooking, sets five spawns, interval20t, chooses Rock Candy dye color or random color. Spawns one oven-marked Gingerbread Man per eligible interval with100t initial despawn timer; at cooking end resets tracked spawned soldiers to300t (15s), clears list and enters300t oven cooldown. GingerbreadManEntity.tick decrements oven despawn timer, kills when previous timer<0, drops held item. **Temporary timed workers/soldiers, not permanent army or tameables**. Continuous redstone may repeat when cooldown reaches0, no fuel item consumed by examined cycle; ordinary guide collection/deposit and opposing teams. Do not promise exact uninterrupted collection throughput. 
Amber Monolith.generateSpawnData calls local depopulated species selection with population threshold random4..11 and range64; uses biome spawn min/max (random upper-exclusive when diff>0). Actual spawn checks summonability, spawnPositionOk, no collision, SpawnPlacements.checkSpawnRules with SPAWNER reason. Delay = max(1000,config)/2+nextInt(max(1000,config)); default32000 yields16000..47999 ticks (~13m20s..39m59.95s), mean ~26m40s, contingent on loaded ticking, valid locations, species selection. Migration branch references Atlatitan and hasDonePostBossSpawn; teach post-Luxtructosaurus fauna discovery, not arbitrary species choice or guaranteed immediate spawn. 
CaveBiomeMapWorldWorker.hasWork stops when complete, sample count reaches config128000 or server stopped. doWork increments sample, uses biome source climate sampler, searches Y out from player Y in64-block steps and moves sample direction; on completion passes last found biome to map update. Native map is bounded search, not guaranteed immediate result or fixed travel radius. Existing worldgen fields §1 remain unchanged.
BiomeTreatItem.finishUsingItem returns a new biome-bound treat for unbound item when Player foodLevel==0 or creative; ordinary hungry nonzero uses ordinary consumption path, so teach completely empty hunger bar for binding (do not force damage). Crucible tick accepts dropped bound treat when no target set, stores target key, fills level1, rerolls wanted item, shrinks treat1. Further matching items call consumeItem; exact final sacrifice and biome edit bounds §12.3. No arbitrary forced registry ID or unrestricted cross-dimension acquisition; teach legitimately visited biome. Drain guide moves fluid top to bottom; compiled logic has breadth-first removal, 64-block cap branch and 20t reschedule; do not equate these to measured throughput, claim interactions remain separate.

### 14.3 Native encounter and mobility boundaries

TremorzillaEggBlock.canHatchAt returns false (ordinary egg incubation not the route). NuclearExplosionEntity recognizes Tremorzilla Egg in affected block path and invokes its native spawnDinosaurs; use only permitted native gameplay event in designated area. Actual newborn/owner and Waste Drum taming §13.1; not an automatic tame at hatch or guarantee a particular explosion safely preserves all terrain. Rideable adult and radioactive beam guide and actual native beamTime/maxBeamTime, rider control/beam target handlers exist; exact beam charge/range and terrain damage coefficients not fully quantified, do not invent them. Submarine repair §13, copper/Depth Glass/Engine construction guide §6; ride, floodlight, air, oxidation and damage levels, no unconditional invulnerability. Exact passenger capacity and geometry not asserted. 
Native Rainbounce Boots, Candy Cane Hook, Purple Soda propulsion, Floater, Subterranodon flight and Darkness Incarnate remain distinct transportation branches, with confirmed Darkness flags and apple extension §13. Native guide and enchant descriptions give functional steps, not every movement coefficient. Weapons Sea Staff, Ortholance, Sugar Staff, Extinction Spear, Primitive Club, Shot Gum, Dreadbow and Dagger retain source/guide acquisition and advertised modes §§4–8/13; individual enchant handlers not all numerically traced. No promise Apotheosis overlevel behavior. No additional hard gate invented.

## 15. Instructional map and final capability evaluation

[Complete grouped instructional map](alexs-caves-continued-instructional-map.md) — 65 proposed nodes, all146 actual native IDs exactly once, branch common + six biomes and optional additional operations. Checked map ID set against §9 exact archive-derived census (146, no duplicates, missing or extra). Actual prefix alexscaves:alexscaves/. Root location in underground cabin; preserved alternative vs conjunctive native criteria. Quest proposal not implementation. [Separate evaluation](alexs-caves-continued-evaluation.md):39/55, nine independent domains, Major by breadth. Coverage all29 Atlas axes,467 recipe records,51 native enchantments and max-level/item-family ledger,68 native guide entries. No rating is substituted for instruction.
Specific downstream review findings: Charting Call nextInt(0) source discrepancy, Taxing Bellow durability reset expression, direct dietary writes (Sack, Primordial armor, radiation foods, Sated Blade), Darkness flight flags, default player possession, direct terrain/biome mutation and pack claims/distance gates, actual compatible radiation/energy policies. These are targeted source/integration questions, not confirmed runtime failures; no new blanket QA prerequisite. Remaining precision: individual attack/flight coefficients, actual cross-mod loaded behavior, some loot rolls, individual enchant code paths, map search geometry, exact submarine layout/passenger cap and native beam damage not completely quantified. Significant functionality, access and player operation documented at instructional depth; do not present unverified details as confirmed. No gameplay, config, balance, worldgen, quest or build changes.
