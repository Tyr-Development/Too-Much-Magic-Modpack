# Aquamirae + Aquamirae & Nouveau — complete exact-binary family dossier

**Status: quest-source-ready / needs-review, 2026-11-28 (Phoenix).** [Atlas #410](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/410). Combined adventure + bridge boundary; parent Ars Nouveau chapter not duplicated. No runtime, configuration, balance, quest or shared index changes.

## 1. Evidence and scope

Drive originals inspected with Python zipfile.testzip (None on each) and hashlib.sha1, matching current Packwiz locks:
| Artifact | Bytes | SHA1 |
|---|---:|---|
| aquamirae-neoforge-1.21.1-7.2.13.jar |26105694|9ecfe49fcdc9266d4e2d3c6a05b7374ebc5f6f45|
| aquamirae-nouveau-0.1.3-mc1.21.1-neoforge.jar |110796|932c37b798a04d13ca231d141d86590153e99fa3|
| ars_nouveau-1.21.1-5.13.5.jar |19874860|cdc946c63e1eb676f0e29e4640335c0ce68d7de3|

Pins mods/aquamirae.pw.toml (CF536254/9228645), aquamirae-nouveau.pw.toml (1767657/9470029), ars-nouveau.pw.toml (401955/9521184). Aquamirae ID aquamirae, OML, Minecraft[1.21.1,1.22), NeoForge>=21.1.150, Fragmentum>=5.3.0, GeckoLib>=4.8.0. Addon ID aquamirae_nouveau, MIT, Minecraft1.21.1, NeoForge[21.1.250,21.2), Ars Nouveau[5.13.1,6), Aquamirae[7.2.11,7.3), mandatory Ars Conflux[0.1.47,0.2). Current Conflux pin0.1.56 SHA1 97f3c31c624df19209db648e4fe6dd2e67e08d80 subsequently verified in pass2. 
Base archive1157 entries/421 classes;38 recipe JSONs,29 advancement JSONs (18 adventure,11 recipe unlocks),25 loot tables,6 structure definitions/5 sets, no actual custom biome definitions or new dimension, no enchantment JSONs. Addon97 entries/47 classes,12 glyph recipes, no native advancements or worldgen. Parsed exact recipes, all18 adventure criteria, loot entries, English localization, metadata and tags. Generated151 targeted javap -p -c listings of ability/item/entity/config/registry, Shipbreaker and addon classes (one basename collision for Ability disambiguated with separate full class-name invocation). Relevant excerpts inspected; not all methods exhaustively reviewed. Native defaults, not measured effective loaded TMM values. 

## 2. Adventure progression and native acquisition

Ice Maze is configured Overworld biome content, default minecraft:deep_frozen_ocean AND minecraft:deep_cold_ocean. Four biome tag files dynamically populated from CommonConfig (empty static ice_maze/has_blizzard values not evidence absent): blizzard targets #aquamirae:ice_maze, shipbreaker and water-freezing exemption likewise. No portal entry. Structures pirate_outpost,pirate_shelter,pirate_ship,shipwreck,surface/arch,surface/spiral. Configurable placement: pirate ship spacing35 separation10; other placements and feature counts next pass. Logbook narrative entries from pirate ships and shelters; frozen key and underground cargo progression. Native world features/creatures not global mob replacements inferred.
Shell Horn from maze_captain loot, not ordinary crafted recipe. CommonConfig use mode ICE_MAZE, search radius12, spawn offset−4, summon delay3s, cooldown5s. ShellHornItem.use server plays sound, imposes cooldown even when no valid pos, consumes one horn outside creative only if valid pos, schedules SummonEvent. Teach valid open Ice Maze area; exact spawn position predicates and delayed failure behavior next. Captain Cornelia config raw300HP,16 armor, attack base1 (weapon loadout matters), speed.2, .75 KB resistance, follow128, depths_fury/resilience2. Eel raw160–200HP,20 armor,8 attack; Maze Mother100HP/10 armor/5 attack; suspicious native movement_speed set(64) string for Maze Mother (do not assume effective value before attribute loader); Shellback30–50HP/10–20 armor. Actual attacks and phase/loadout next. Cornelia native loot includes Frozen Key, enchanted Salvager Helmet, Treasure Pouch and rare disc roll; Tidepiercer advancement says loot weapon from fallen Captain, not in ordinary table—trace equipment drop next. Frozen chest table includes Rune of Storm, Dagger of Greed, Treasure Pouches, Totem and ordinary treasure (candidate entries, not all guaranteed). Exact frozen lock and rune smithing serializer next pass.
Pirate/Treasure Pouch table single candidate weights Pirate keepsake_armor70/fin20/Terrible template10; Treasure nested golden_moth loot30 and seven weight10 entries (emerald, abyssal amethyst, void squid, cracked record, esca skewer, sea casserole, terrible template). Nested pool roll counts and stash use next; no unconditional per-pouch odds until full table and StashItem. Maze Mother drops Abyssal Amethyst candidate2–6, sharp bones6–24, prismarine crystals4–24; Eel loot includes fins8–16, bones12–24, spinefish8–16, dead sea scroll2–6, treasure pouches2–6 (weighted, not all guaranteed). Anglerfish Esca/Fins/Fang and echo candidates. Scyphoid jelly, Scuttler string/echo; check exact conditions. Do not require players to intentionally take lethal Shipbreaker hit.
Shipbreaker actual TickableEvent (not ordinary killable registered boss entity). Default spawning true, griefing false, cooldown30 and variance10/retry1 config fields (units verified next via scheduler). ShipbreakerEvent.killEntitiesNear uses custom damage source and Float.MAX_VALUE (3.4028235e38) damage attempt; surviving noncreative nonspectator ServerPlayer is recorded in event invulnerable UUID set and playerSurvived called. Not proof any ordinary armor can survive, nor proof no modded protection applies; damage source tags/actual defensive mechanism next. Separate encounter/survival advancements. Echo Compass = compass+4 Ship Graveyard Echo. inventoryTick client branch once20 ticks scans own expanded128 AABB, takes first matching entity, tracks dimension+position data component, removes when none. Matching entities dropped Echo items and Scuttlers carrying Echo; not general structure locator nor necessarily nearest. 
Dreadwake requires Maelstrom Vestige+4 Abyssal Amethyst+2 Echo+stick (pattern 322/212/023), source of Vestige and Shipbreaker rewards next pass. Native item component awakening thresholds250/500/1000 Abyssal Charges; exact earning and upper bound next.

## 3. Equipment branches and meaningful numerical mechanics

- Salvager: craft suit, waders, boots from leather, iron, Echo; Helmet from Cornelia loot. Full set supplies underwater air and prevents freezing in icy Ice Maze water (ability implementation present; actual event/conditions next).
- Terrible: upgrade iron armor with Terrible template + Fin at smithing table. Duplicate template using original+4 Angler Fang+4 Fin ->2. Terrible half-set attackers poisoned (4s base), full set damage in water grants Dolphin's Grace. Terrible Blade/Fang/Cleaver ordinary weapon crafts, Remnant Saber, Terrible Chakram (4 Angler Fang+4 Echo). Native set tier resolver conditions next.
- Abyssal: original Terrible template+4 Abyssal Amethyst+4 Echo ->1 Abyssal template, not free template duplication. Diamond armor+template+Amethyst smithing; alternate helmet Tiara = Totem+4 Abyssal Amethyst. Full set with Heaume provokes nearby monsters to target wielder; with Tiara fatal damage defers death for300s and reduces damage/attack speed by80% according to compiled variables; precise death effect/renewal/cleanup next, not immortality or revival. Half set negative effect grants stacking Strength for30s; cap and trigger next. Armor attribute values and set piece thresholds next.
| Weapon | Native ability data |
|---|---|
| Remnant Saber | damage versus Ice Maze creatures, base +10%, +0.1 percentage point per lifetime qualifying kill, cap +200%; default max after1900 kills if formula base+increment (inner variable and statistic next) |
| Terrible Blade | Poison I6s native config; killing poisoned enemies grants Regen II6s full ability |
| Terrible Fang | increased damage per missing heart, full ability doubles vs full health target; numeric caps next |
| Terrible Cleaver | injured bonus vs Ice Maze creatures, configured minimum25%; full critical chance/bonus next |
| Shatterblade | reduce maximum health5% per stack,12s,10 stack cap; full-stack weapon bonus4 damage |
| Shatterspike | armor−10% per stack,12s,5 cap; full-stack weapon bonus6 damage |
| Tidepiercer | underwater damage bonus2% per block below sea level, cap+200%; check exact depth clamp |
| Dagger of Greed | attacks villagers/pillagers can drop emerald, weapon break chance; precise rates next, TMM villager policy |
| Tempest Trident | tooltip promises Superconductor; compiled underwater multiplier conflicts, see final pass |
| Jawbreaker | usable as food by spending durability, exact food and cost next |
| Dreadwake |250 charges +50% damage to enemies below half HP;500 charges tooltip promises execution below20% HP; compiled ability confirms three shards on qualifying kills; execution not established. Full-scale native shards already split at break, no separate 1000-charge gate in examined projectile |
| Terrible Chakram / Maze Rose | thrown returning native projectiles, Maze Rose monster homing; exact cooldown/durability/return next |

No generic mining tier or permanent player skill tree inferred. Raw reduction/bonus variables do not establish event order or guarantee effect on every target; code-level effect modifiers and actual ability resolution next pass.

## 4. Shellback, food and exploration utilities

Scuttler actual food Jellyfish Jelly, acquires stolen items; eating routine after>100 ticks calls finishUsingItem and increases base scale .25. Checks scale>3.5 every10 ticks and collision-free Shellback bounding box, evolves when possible. Exact initial scale distribution, theft and feed interaction next. Shellback addPassenger tames to first player if not already tame and sets persistence. Adult mobInteract supports up to2 saddles, shears remove saddle cost1 durability, actual passenger limits/control and owner gate next. Four chest part enum positions (front/back left/right) and dedicated attach/detach/inventory, precise slots and permissions next; portable mount storage rather than network. 
Seafood native recipes include raw Spinefish cooked via campfire/smelt/smoke, Esca Skewer, Poseidon Breakfast, Sea Stew; other food items Sea Casserole, Void Squid, Jellyfish Jelly, cooked/raw fish. Wisteria Niveis green dye, Oxyhelium ->2 sticks, Fin/Esca/Angler Fang/Sharp Bones materials, luminescent bubble/lamp. Actual effects (Fury/Resilience, freezing, air tank, food stats), renewable loops and TMM unified food interactions next. No broad crop, ore multiplier, FE system or trade loop established; Dagger of Greed specialized emerald acquisition distinct from shop.

## 5. Aquamirae & Nouveau: all12 native glyph recipes and configuration

Every glyph recipe type ars_nouveau:glyph, exp27 (raw parent recipe field, not asserted 27 levels), source gem + one named Aquamirae item -> glyph. Parent Scribe's Table operation consumes ingredients/XP per exact parent implementation next. Config Ability enum has13 entries but HEALTH_SHATTER has no recipe/localization and NativeAbilities.supports filters it; don't teach an unavailable Health Shatter glyph. Health Burst requires native Shatterblade debuff. 12 recipe-backed glyphs listed below; actual glyph tier/school and augment/cooldown rules next. Base mana charged via Conflux trigger quote (not total spell recipe mana). Base duration raw ticks converted20TPS, cooldownSeconds fields; aura recovery/active gate modifies effective recast. Default +10 mana per written Amplify (quote uses equivalence sum cast to long); Extend Time adds200 ticks per augment (subject to clamps). 
| Glyph suffix | Aquamirae ingredient | Mana | Base duration | Cooldown field | Native operation |
|---|---|---:|---:|---:|---|
| armor_shatter |shatterspike|40|12s|2s|10% armor reduction per stack, max5; stacking |
| armor_burst |shatterspike|20|—|3s|native full-stack damage6+bridge extra2=8 qualified damage |
| health_burst |shatterblade|15|—|3s|native full-stack damage4+bridge extra2=6 qualified damage |
| fury_of_the_depths |esca|60|30s|5s|buff against Ice Maze creatures, max5 |
| resilience_of_the_depths |cooked_spinefish|60|30s|5s|protection against Ice Maze creatures, max5 |
| abyssal_shard |dreadwake|80|—|2s|projectile replacement, Weakness, splits3; amplify |
| scyphoid_sting |jellyfish_jelly|40|3s|5s|Poison III+Blindness, Amplify up to Poison V |
| terrible_chakram |terrible_chakram|40|—|3s|returning poison projectile; Accelerate |
| maze_rose |maze_rose|50|—|5s|returning homing monster projectile; levitation; Accelerate |
| eel_roar |dead_sea_scroll|80|5s|30s|ally frontal repulsion, Slowness/Darkness |
| eel_bite |sharp_bones|140|5s|5s|Siphoning Bite: damage+poison, heals owner twice actual HP lost |
| cornelia_vortex |frozen_key|120|10s|45s|ally swirl/repel targets up to100 maxHP; +50 HP limit/Amplify |

NativeShatterBursts invokes actual parent full ability on zero-base DamageContext, adds config extra2 only when finite positive qualifying native result; no unconditional damage or ability to apply Health Shatter by spell. EelBiteGlyph actual pre/post getHealth and heal(2*positive loss), configurable base8 damage, Amplify bonus based on loaded parent Harm AMP_VALUE (fallback2). Base healing not guaranteed16 if damage mitigated or rejected. Eel Roar and Vortex actual CreatureAuraGlyph TriggerPaidGlyph, grant aura, config recurring upkeep12/16 mana, max duration300/400 ticks (15/20s), minimum post-end recovery20/15s. Actual ongoing one-second debit verified in §9.5, not whole-duration prepayment. Vortex base HP100 and Amplify50 actual CreatureAuraGlyph constants; targeting, geometry and ally filters next. Projectile form handlers and mixins use native entities and Conflux carrier system, not independent vanilla item duplication; exact projectile payload validation and school/tiers next. Acquisition tradeoff: Dreadwake and other expensive weapons are glyph ingredients; don't require destructive use of only copy without explaining alternative.
 
## 6. All18 native adventure advancement criteria

Prefix aquamirae:adventure/. Eleven recipe unlock advancements not campaign.
| ID | Criteria | Parent |
|---|---|---|
| root | inventory_changed (empty conditions despite criterion name crafting_table) | none |
| find_ice_maze | location #aquamirae:ice_maze | root |
| tame_shellback | tame_animal aquamirae:shellback | find_ice_maze |
| obtain_shell_horn | inventory horn | find_ice_maze |
| obtain_frozen_key | inventory key | obtain_shell_horn |
| obtain_pirate_pouch | inventory pouch | find_ice_maze |
| obtain_all_salvager_armor | inventory all four | obtain_frozen_key |
| obtain_rune_of_the_storm | inventory rune | obtain_all_salvager_armor |
| obtain_tidepiercer | inventory weapon | obtain_frozen_key |
| obtain_terrible_upgrade_smithing_template | inventory template | obtain_pirate_pouch |
| obtain_all_terrible_armor | inventory all four | obtain_terrible_upgrade_smithing_template |
| obtain_all_terrible_weapons | separate AND criteria Remnant Saber, Cleaver, Blade, Fang, Chakram | obtain_terrible_upgrade_smithing_template |
| obtain_abyssal_upgrade_smithing_template | inventory template | obtain_terrible_upgrade_smithing_template |
| obtain_all_abyssal_armor | inventory Heaume OR Tiara plus three other pieces | obtain_abyssal_upgrade_smithing_template |
| obtain_all_abyssal_weapons | separate AND Shatterblade, Shatterspike, Maze Rose | obtain_abyssal_upgrade_smithing_template |
| encounter_the_shipbreaker | aquamirae:shipbreaker_encounter | find_ice_maze |
| obtain_ship_graveyard_echo | inventory Echo | encounter_the_shipbreaker |
| survive_the_shipbreaker | aquamirae:shipbreaker_survival | encounter_the_shipbreaker |

Ancestry is instructional, not proof hard-coded material gating. Echo obtainable via other creature loot. Addon has zero native advancements; glyph learning and meaningful spell use teach via proposed lessons.

## 7. Preliminary all29 axes (combined family)

| Axis | Evidence |
|---|---|
| gear | Salvager/Terrible/Abyssal, alternate helmets, weapons/Dreadwake |
| movement | Shellback mount, aquatic armor/buffs |
| ore_processing | absent verified |
| storage | Shellback four independent 27-slot chest slices, 108 total |
| crafting | smithing templates, rune serializer, weapons, glyphs |
| logistics | mobile chest mount, no general network |
| buffs | armor sets, Fury/Resilience, food and aura glyphs |
| external_compatibility | actual Ars/Conflux glyph bridge |
| mob_farming | natural sea creatures, no independent general farm |
| ore_generation | absent verified |
| permanent_power | player kill statistic saber bonus, item charge awakening |
| general_generation | native loot and materials; renewable loops next |
| direct_damage | multiple weapon effects and12-glyph bridge (not all damage glyphs) |
| block_breaking | Shipbreaker optional griefing false; no general player mining |
| permanent_pets | evolved and tamed Shellback |
| temporary_pets | absent established |
| defense | three armor sets, shatter and control, Resilience |
| healing_recovery | Siphoning Bite, poison kill regeneration, fatal deferral |
| debuff_control | Poison, Weakness, shatter, blindness, roar and vortex |
| energy | parent Ars mana and Dreadwake charges, no independent FE |
| automation_control | no native general automation |
| agriculture | local Wisteria and Oxyhelium, exact renewable loop next |
| detection_information | Echo Compass, logbooks |
| equipment_augmentation | smithing upgrades, native sets, glyph augment synergy |
| world_manipulation | regional ice, blizzard and optional Shipbreaker destruction |
| world_content | Ice Maze, six structures, Cornelia/Eel/Maze Mother and event |
| death_respawn | Tiara delays death, fatal event on removal; not permanent revival |
| trade_economy | Dagger emerald proc, no dedicated trading system |
| progression_tiers | actual gear, templates and charge tiers, 18 advancements |

## 8. Next pass

Exact armor attributes/piece resolver, Tiara death deferral and Shipbreaker source tags/loot/trigger/scheduler; native boss loadout and frozen key/rune smithing; full weapon/damage and Dreadwake charge gates; Shellback storage and ownership, Scuttler feed; food/stat/effect details; rehash Ars Conflux and trace addon actual glyph tiers/schools/costs, payload validation, mana prepayment/cooldown and compatible augments. Then final lesson map all18 native advancement IDs plus12 glyphs and separate capability breadth evaluation (avoid double counting parent Ars). Specific cross-mod concerns: player execution/death effect, direct data mutation/claim interactions and food system, no observed failures. No rating assigned or gameplay/build/config/quest changes.

## 9. Second pass — spawn investigation and compiled operating mechanics

2026-11-28, owner explicitly asked about unexpectedly common Anglerfish while continuing Atlas. Reopened actual Aquamirae7.2.13, addon0.1.3 and Ars5.13.5 SHA1/CRC verified against §1; additionally fetched ars-conflux-0.1.56-mc1.21.1-neoforge.jar (552542 bytes, SHA1 97f3c31c624df19209db648e4fe6dd2e67e08d80, ZIP CRC clean). Generated 124 targeted javap -p -c listings plus spawn classes, HookLivingEntity, CrystallizationEvent, ExecutionSession. Selected handlers reviewed; not every method in every class. Current integration index inspected for Aquamirae/spawn-specific paths: direct two mod pins, no named Aquamirae config/spawn override indexed. This is not an exhaustive effective datapack/other mod/config audit. No runtime, quest, balance or config changes.

### 9.1 Anglerfish: actual location and density explanation

Exact CommonConfig ICE_MAZE_BIOMES = minecraft:deep_frozen_ocean, minecraft:deep_cold_ocean. IceMazePatcher.isPatchTarget checks #aquamirae:ice_maze; patch applies carver, surface features, temperature−1 and biome effects. Native biome modifier data/aquamirae/neoforge/biome_modifier/ice_maze.json type aquamirae:ice_maze. Default biome_spawner_mode OVERRIDE calls clearSpawns then adds baked configured entries by category. MERGE adds without clearing, NONE skips Aquamirae spawn insertion (other worldgen changes still happen).
| Species | Category | Default enabled | Weight | Group min/max |
|---|---|---|---:|---|
| Maw | MONSTER | true |600|2/4|
| Anglerfish | MONSTER | true |10|1/1|
| Scuttler | CREATURE | true |100|1/2|
| Spinefish | WATER_AMBIENT | true |100|4/8|
| Abyssal Scyphoid | WATER_AMBIENT | true |50|2/4|

Weights relative within category only. In unmodified override monster list, Anglerfish draw weight10/(600+10)=1/61 (~1.64%) of weighted species selections, NOT 1.64% of successful spawns or population. Different placement eligibility, repeated spawn attempts, despawn/AI and other mods matter. Anglerfish.checkSpawnRules exact: seaLevel−posY <32, fluid at pos is #minecraft:water, difficulty != PEACEFUL. With sea level63, integer Y>=32. **Not a minimum depth requirement**; code excludes deeper water. No light/darkness, time, structure, biome or explicit dimension check in this predicate; biome list injection determines ordinary natural spawn locations. EntityTypes registers IN_WATER placement, MOTION_BLOCKING_NO_LEAVES heightmap; checkSpawnObstruction uses isUnobstructed. No additional local cap identified in these methods. Raw attributes randomized30–40HP/2–4armor, movement.35, attack5, attack knockback1, follow64. 
Anglerfish.finalizeSpawn checks enable_maze_mother_spawning, server level, MobSpawnType.NATURAL, random.nextDouble < maze_mother_spawn_chance default .005 (0.5%, one in200 eligible natural Anglerfish finalizations on average), constructs MazeMother same position, finalizes, attempts spawn. This is a secondary spawn route, not independent ordinary weighted Maze Mother spawn or replacement of Anglerfish. 
Likely density explanation: override removes native competitors, aquatic predicate not light-limited nor deep-only, regular monster spawn budget + differing Maw placement. Actual field counts not derived from weights. If owner sees fish outside the two default biomes, capture actual F3 biome, dimension, Y and effective installed Aquamirae common config; compare active biome tags and spawn modifiers from other mods. No evidence of a specific bug or owner-approved spawn nerf. Candidate config controls enable_anglerfish_spawning, anglerfish_spawn_weight (1–1000), min/max count1–10, biome_spawner_mode and ice_maze_biomes; adjust only with owner approval after verifying cause. Lower weight alone may not strongly reduce actual eligible-water population. No modification.

### 9.2 Shipbreaker survival, schedule and frozen loot

ShipbreakerSpawner.pickCooldown reads minutesToTicks(round(minutes*1200)); default30min, triangular jitter centered0 with variance parameter10min (approx20–40min range), clamp min600t. Failed attempt retry1min; initial and actual successful scheduling depend on eligible players/ticks. Not 30s. ShipbreakerEvent playerSurvived triggers actual survival advancement and grants one Maelstrom Vestige directly via addItem, drops if full. UUID set prevents repeated reward for same player during same event. No ordinary boss kill required. Damage type aquamirae:shipbreaker and aquamirae:crystallization are in minecraft:bypasses_armor; no bypasses_invulnerability tag in packaged data for them. Shipbreaker head hit attempts Float.MAX_VALUE, player-survival branch checks noncreative/nonspectator and still alive; no guarantee a Totem or other specific protection works under loaded TMM. Native Tiara death interception is a plausible route supported by its generic fatal handler, not proof of successful actual survival; do not teach deliberate direct hit as safe.
Abyssal full-set Tiara cancelDeath rejects Crystallization damage and already affected wearer, applies Crystallization6000t (300s), sets health to maximum and cancels death. Effect applies −.8 ADD_MULTIPLIED_TOTAL attack damage and speed. **When effect is removed (not only natural expiry), HookLivingEntity.onEffectRemoved schedules CrystallizationEvent, which attempts 999999 damage with armor-bypassing crystallization source.** Cannot cancel that damage via same Tiara ability. Milk/other cleanse is not a safe escape, no claim other mod protection can never interfere. Pack keep-inventory/death/Path effects are actual integration considerations. 
FrozenChestBlock.useItemOn accepts Frozen Key, shrinks1, replaces block with vanilla chest retaining facing, assigns aquamirae:chests/frozen_chest loot table with randomized seed. Opens progression loot, consumes key. No reusable key. Claim/world mutation interaction separate. Rune and Tidepiercer acquisition/loadout see final pass.

### 9.3 Shellback transport and armor

ShellbackInventory internal108 slots, four 27-slot ChestSlice containers indexed by front left/right/back left/right. Each attached vanilla chest provides27 slots; attach through corresponding multipart interaction with chest in hand, shears detach and chest inventory path handles contents; ordinary right-click attached part opens slice. No general FE/item routing. Shellback.addPassenger first player tames, persists; getControllingPassenger returns first player. Adult supports two saddle items per mobInteract. Actual canAddPassenger returns passengers.size()<=2 (not strictly<2); potential third passenger permitted by method, don't claim proven third ride because other gates apply. Chest interact/attach path no obvious global private inventory guarantee; don't advertise theft-proof storage. Scuttler Jellyfish Jelly growth/evolution as §4. Final narrow pass ownership, chest detach drops/feeding and ride controls. 
AquamiraeArmorMaterials clones vanilla armor material defense, enchantability, equip sound, repair ingredient, layers, toughness and knockback resistance: Terrible=IRON, Salvager ancient= NETHERITE helmet, modern=GOLD other pieces, Abyssal light/heavy=DIAMOND. Raw vanilla-derived full armor values Terrible15/toughness0, Salvager12/toughness3/KB.1 (gold chest5,legs3,boots1, netherite helm3), Abyssal20/toughness8. Item registry adds native attributes via AttributeBuilder. Terrible each piece Depths Resilience+.15 ADD_MULTIPLIED_BASE (sum+.6); Salvager Helmet+.5, other pieces+.1 each and two .33 native underwater attributes per piece; Abyssal main pieces+.2, alternate helmet+.3 where registry branch specified; precise item mapping/meaning of native attributes next. Avoid summing raw attribute modifiers as guaranteed effective damage reduction; native Depths Fury/Resilience handler and base attributes matter.
EquipmentAbilitySetResolver checks actual ABILITY_SET component in allowed armor slots. Terrible/Abyssal 2-piece and 4-piece, Salvager4. Abyssal half on harmful category effect added gives Strength for base30s (DepthsFuryVariable may extend); selectAmplifier min(2,old amplifier+1) yields up to amplifier2=Strength III (variable formatter raw potency2), not Strength II. Heaume/Tiara full separate actual helmet predicates. Salvager full marker no direct handler in ability class; downstream freeze/air hook final pass.

### 9.4 Weapon evidence and tooltip discrepancies

DreadwakeBaseAbility.onDamageDealt checks victim.isDeadOrDying then increments mainhand stack ABYSSAL_CHARGES by1; no clamp in increment; thresholds250/500/1000 are item-local, not all player kills. Tier1 modifyOutgoingDamage multiplies by1.5 if target health strictly below half maxHP. Tier2 **onDamageDealt only**: if direct entity exists and victim dead/dying, creates three AbyssalShard at victim eye position with randomized direction, scale1. Its threshold .2 variable is present in tooltip, but no actual execution implementation in this class; no other class references Tier2 beyond registration located in initial raw-class search. Do not promise <20% execution until final hook/projectile sweep; source vs tooltip discrepancy. Tier3 class defines absorption, regeneration, duration8 and shards3 variables but no own damage callback; splitting expected in projectile path, verify final. No confirmed unrestricted boss execution. 
RemnantSaber BonusVariable actual base config+PlayerHelper.getRemnantSaberBonus(player), clamp max2; nonplayer base only. Kill statistic calculation final pass; first-pass1900 is conditional on .001 increment. Fang missing hearts counts floor((maxHP−HP)/2) on passed entity; multiply variable and cap. Shatterblade and Shatterspike onDamageDealt apply/refresh native effect stack via max−1 and old amplifier+1; actual effect armor/max health ADD_MULTIPLIED_TOTAL/BASE operations inspect final before treating raw levels as effective percentage. Native burst bridge uses full-set damage handler eligibility; no free flat burst. 
TempestTridentAbility.modifyOutgoingDamage actually checks wielder isUnderWater and multiplies by1+computed bonus, BonusVariable uses min(max(0,seaLevel−Y)*perBlock,maxBonus). First-pass description of Tempest vs Tidepiercer chain lightning potentially swapped; do not assign chain lightning to Tempest until both actual handlers and smithing serializer checked. Dagger, Jawbreaker and full exact weapons/food final narrow pass.

### 9.5 Actual Ars Conflux trigger and aura economics

Exact Conflux0.1.56 SHA1/CRC above. All seven implementing glyph classes (AquamiraeGlyph, CreatureAuraGlyph, EelBiteGlyph, ScyphoidStingGlyph, ShatterBurstGlyph, AbyssalShardGlyph, ChakramGlyph) return SpellTier.ONE and getDefaultManaCost/getCastingCost 0. The actual glyph charges are not free: AquamiraeCosts.quote via CastContext/account or ArsManaAccount, creates ResourceCharge base config +10*long-truncated Amplify equivalence sum. Spell may separately incur parent form/augment costs; actual activation routed through trigger transaction; no unsupported total spell cost. 
Aura start checks caster/host alive, same server level, loaded host chunk, nonspectator and Conflux Allies.areAllies; one active session per host UUID+ability. CreatureAuraGlyph computes duration clamp [1,maxAuraTicks], raw base+SpellStats.durationMultiplier*200; range min32, base sqrt150 (~12.247) for Eel Roar,10 for Vortex, plus2*bounded AoE multiplier (0..16); Vortex maxHP limit max(1,100+50*clamp(floor(amp),−18,18)), so default100 and max1000. Compatible Roar Extend/AOE, Vortex Amplify/Extend/AOE, Conflux reduction equivalents added. 
**Correction:** CreatureAuras.start constructs ExecutionSession with repeat billing true at cost12/16 per trigger. Initial ResourceCharge triggers start; on each subsequent elapsed20t boundary CreatureAuras driver calls session.activate, whose compiled Conflux lambda uses repeatPayments -> TriggerPayment.trigger; if unsuccessful ends session. Other ticks pulse without extra payment. Therefore upkeep is recurring for each extra second, not all prepaid at start. Base uninterrupted duration nominal Eel Roar5s, Vortex10s; approximate cost base80+4*12=128, 120+9*16=264 before other spell parts (boundary details and start billing transaction final verify). Do not require exact aggregate in quest; initial cost and recurring payment are source-verified. Session closes/remove aura and calls cooldown ended; caster/host death, dimension mismatch, disabled glyph, effect removed or payment failure stops it. Aura lifetime capped15/20s, post-end recovery min20/15s; final exact cooldown ledger and hostile-target pulse geometry. 
Final pass: weapon/food exact meaningful missing mechanics, Dreadwake actual projectile and tooltip discrepancy, Tempest/Tidepiercer correction, native attribute and freezing hooks, Cornelia loadout/frozen loot/rune, Shellback permission/drop/evolution, Conflux projectile payload and final all12 glyph augments/tiers/cooldowns, instructional map and separate 11-domain evaluation. No blanket QA requirement; specifically flag unresolved actual execution and ownership/death integration only. Anglerfish answer complete at native-default level, effective installed population not measured. 

## 10. Final pass — exact operating mechanics and owner spawn decision

2026-11-28 Phoenix. Reopened four mounted exact pinned JARs with hashlib.sha1 and zipfile.testzip; all four match §1/§9, CRC None. Generated 65 targeted javap -p -c listings plus 14 selected supplementary classes, verbose AquamiraeItems bootstrap mapping, raw class-reference sweep for rune/ability components and exact JSON/localization readback. No runtime execution. Some minor coefficients remain bounded rather than fabricated. User confirmed Anglerfish sightings consistent with intended Ice Maze biomes and accepts native spawn behavior; plans a Deep Cold Ocean distance-from-spawn restriction in a separate worldgen workstream. No spawn adjustment, no radius invented and no assertion restriction implemented. Deep Frozen Ocean also remains an Ice Maze biome; if worldgen intent is to keep entire Ice Maze away from spawn, account for that other biome separately.

### 10.1 Adventure, seasonal rewards and storage

Native structure_set JSONs/config: pirate ship spacing35/separation10, outpost18/10, shelter30/20; shipwreck6/1; surface4/0 with arch weight66 and spiral33. Chunk placement settings, not guaranteed surface structures per grid cell. Owner worldgen investigation distinct. 
CaptainCorneliaBoss.dropEquipment server random <=.2 produces getSeasonalWeapon default Tidepiercer, winter-event Jawbreaker instead. Exact ordinary loot table one Frozen Key, enchanted Salvager Helmet level10–30 treasure allowed,6–10 Treasure Pouches,10% Forsaken Drownage disc. Actual player attribution and loot overrides separate. Frozen Key single-use chest unlock §9.2. Frozen chest has multiple weighted pools, including valuables8–12 rolls and gear1–3 rolls, other named rewards per §2. Stash table correction: pirate pouch one roll keepsake_armor custom entry70, fin20, template10; treasure pouch one roll nested entities/golden_moth table30, seven individual item entries each10 (emerald, amethyst, void squid, cracked record, skewer, casserole, template). Not literal empty70/30; custom keepsake result and nested loot vary. Use ordinary pouch interaction and JEI/loot sources; template duplication provides reliable later route. 
Shellback 108 slots/4x27, saddle slots2, initial taming by riding, growth from Jellyfish Jelly Scuttler as §§4/9.3. Do not promise more than two independently equipped saddle positions or ownership-protected storage; exact edge cases not essential to teaching. 
Salvager full set HookPlayer.tickSalvagerArmor refills air to280 when <=0, plays air sound. Without full set, survival nonspectator noncreative player in Ice Maze water/bubble, not riding, frozen ticks<=3*required ticks, increases freeze4/tick. Full set skips this custom freezing path; not general immunity to every freezing source. User can use native exploration armor and Shellback as alternate travel without adding generic backpacks.

### 10.2 Weapon corrections and progression

Remnant Saber global HookLivingEntity.onDamageDealt calls RemnantSaberAbility.onDamageDealtCallback before ability dispatch, for living attacker and dead/dying target. Callback checks Player and target #aquamirae:ice_maze_creatures, adds config .001 to PlayerHelper stored bonus. **Does not require saber held** for accumulating qualifying kills. Actual damage bonus on wielding min(2,.1+stored bonus); nominal +200% after1900 qualifying callbacks (float accumulation may shift threshold slightly), multiplier3. Not proof every indirect kill counts or death/respawn persistence across all pack states. 
Dreadwake base +1 item charge per qualifying kill; tier1 +50% against below-half target; tier2 onDamageDealt after victim dead/dying spawns3 scale1 AbyssalShard. Tier2 tooltip execution threshold .2 not implemented in examined handler; raw class reference search and relevant damage hooks did not establish separate execution. Tier3 class only variable map (absorption, regeneration, duration8, shards3), no damage handler. AbyssalShard.getDamage=10*scale, homing radius16, successful entity hit Weakness I50t(2.5s). AbstractShard invokes doBreak on entity or block hit; AbyssalShard.onBreak if scale>.75 spawns3 scale.5 shards, each damage5, cannot recursively split by same threshold. No Dreadwake tier check in onBreak; full-size tier2 shards already eligible. Do NOT promise 1000-only split or tooltip below20% execution; specific source mismatch for later focused observation. 
Tidepiercer actual ability underwater wielder multiplies by1+min(max(0,seaLevel-Y)*.02,2). TempestTridentAbility separate **tooltip/code discrepancy**: tooltip says Superconductor20s and chain shock1s, compiled modifyOutgoingDamage checks wielder isUnderWater and multiplies by 1+computeVariable("duration",wielder), constant duration20 =>21x damage attempt if this ability actually active in equipment resolver. No chain-lightning handler evidenced here; no claim survival acquisition (no ordinary recipe) or proven 21x effective damage. Exclude from required quest until actual availability/registration and behavior resolved. 
Dagger of Greed exact onDamageDealt Emerald roll .5 on AbstractVillager,1 on Pillager, then separate break roll .01 and shrink mainhand stack after onEquippedItemBroken. Not kill-only, not trade system; TMM villager protection and economy separate. Teach hostile target or describe, not require attacking villagers. JawbreakerItem.finishUsingItem uses copy for LivingEntity.eat then hurts original10 durability; seasonal drop above. Shatter effects exact ADD_MULTIPLIED_TOTAL armor−.1 per level, maxHP−.05 per level; base stacks caps5/10 and 12s, so fully stacked each −50% corresponding attribute before other effects. Native burst conditions §5. Terrible weapons and returning projectiles as §§3/9; minor exact cooldown/damage coefficient not necessary to duplicate. 
RuneSmithingRecipe: empty template slot; base TieredItem or ArmorItem without either rune component, addition Rune of Storm. assemble copies base and sets protection for armor else damage. Actual AquamiraeCombatRules mainhand rune multiplies outgoing damage1.4 in biome base temperature<=0. Armor checks four equipment slots, sums .1 per protection rune, multiplier1−sum; four gives.6. Not limited to Aquamirae gear or Ice Maze, no multiple runes on one item. Actual Fury/Resilience effect modifiers +.1 ADD_MULTIPLIED_BASE per level to respective custom attribute; HookLivingEntity delegates only when AquamiraeHelper target predicates qualify. Native combat rules depend on difficulty (default BALANCED), clamped attributes mapped from1–2; not universal flat10% damage/resistance per level.

### 10.3 Food and resource interactions

Exact AquamiraeItems bootstrap IDs map to supplier lambdas57–64. FoodProperties nutrition/saturationModifier (not actual saturation points), native before pack food overrides:
| Food | Nutrition | Sat modifier | Native effects |
|---|---:|---:|---|
| Esca Skewer |8|1.2|Fury III 8min|
| Spinefish |3|0|none|
| Cooked Spinefish |8|.8|Resilience II 3min|
| Jellyfish Jelly |1|2|10% Poison III 3s|
| Sea Casserole |6|.4|Resilience III 8min|
| Sea Stew |12|1.2|Resilience III and Strength I 5min|
| Poseidon Breakfast |20|1.6|Fury IV, Resilience IV, Strength II 10min|
| Void Squid |20|2|Devouring Curse I 10min|

Effects guaranteed except jelly. Bowl-return stew/breakfast. Void Squid curse actual DevouringCurseEffect attempts2 starvation damage every effect tick at food<=0; separate AquamiraeCombatRules.applyDevouringCurse handles starvation while cursed by reducing food level2 clamped0 and multiplying damage0, counterintuitive source behavior. Do not claim ordinary starvation damage reliably occurs while curse handler cancels it; specific interaction with TMM food rewrite and damage ordering. Native recipes, food component effects and Jawbreaker direct durability route should be considered in unified food policy. Wisteria/Oxyhelium materials, no independent agricultural automation. 

### 10.4 Ars Nouveau bridge closure

All12 recipe-backed glyphs in §5, tier1 and actual trigger/recurring mana §9.5. Compatible augment methods: AquamiraeGlyph (armor_shatter/fury/resilience) Amplify+Extend Time+Conflux reductions; Scyphoid Sting and Eel Bite same; ShatterBurstGlyph empty compatible augment set; Cornelia Vortex Amplify+Extend+AOE and reductions, Eel Roar Extend+AOE and reductions; ChakramGlyph Accelerate. AbyssalShardGlyph and ChakramGlyph implement Conflux ProjectileForm as AbstractAugment rather than normal free-standing cast form; GlyphCatalog configures eligible carrier profiles with form augments and Amplify on carriers when shard available. Teach valid carrier spell + projectile-form augment, not generic standalone projectile method; native spell validator registers aquamirae_nouveau:payload_rules. No blanket guarantee all parent/addon forms or arbitrary combinations. Native shard mixins modify damage/split behavior for bridge payload, not proof base weapon shard tier gating; no standalone Health Shatter glyph. Spell glyph recipes have Source Gem + native item, raw exp27; actual parent Scribe Table consumes item and XP, follow JEI. Avoid using only rare key/weapon copy, explain tradeoff. Aura target and mana limits §9.5; actual cumulative cost approximate, not fixed regardless of interruption. Exact native cooldown fields §5 and aura post-end minimum §9.5. Parent spellbook, mana, glyph learning and spell carriers not double-counted. 

## 11. Proposed instructional map (38 nodes)

A = native advancement prefix aquamirae:adventure/, I = craft/possession, O = actual operation/manual lesson. All18 native adventure IDs represented exactly once, plus all12 glyph recipes. Group related glyphs under adventure cross-link from Ars, not re-teach parent book. No new FTB quest implementation. Do not require lethal encounter or consume only copy of rare gear.
| ID | Instruction | Evidence |
|---|---|---|
| AQ01 | Start Aquamirae adventure, explain cold ocean search and gear preparation | A root |
| AQ02 | Locate Ice Maze, identify cold/frozen deep ocean and blizzard | A find_ice_maze |
| AQ03 | Explore pirate structures, logs and loot | O |
| AQ04 | Obtain Pirate Pouch, open and understand weighted loot | A obtain_pirate_pouch |
| AQ05 | Collect local fins, fangs, bones, Esca, jelly and echo; identify Anglerfish/Maze Mother | O |
| AQ06 | Obtain Terrible Template, duplicate before upgrading | A obtain_terrible_upgrade_smithing_template |
| AQ07 | Craft/upgrade all four Terrible armor pieces; two/four set effects | A obtain_all_terrible_armor |
| AQ08 | Obtain five Terrible weapons; native poison, missing-health and saber kill progression | A obtain_all_terrible_weapons |
| AQ09 | Throw Terrible Chakram safely and recover/return | O |
| AQ10 | Feed Scuttler Jellyfish Jelly, evolve, tame Shellback | A tame_shellback |
| AQ11 | Saddle, ride, attach chests and access four independent inventories | O |
| AQ12 | Obtain Shell Horn from Maze Captain; choose valid Ice Maze summon area | A obtain_shell_horn |
| AQ13 | Summon/fight Cornelia, obtain Frozen Key | A obtain_frozen_key |
| AQ14 | Find frozen chest; unlock with key and explore loot | O |
| AQ15 | Obtain Salvager Helmet, craft three remaining parts; air/freezing demonstration | A obtain_all_salvager_armor |
| AQ16 | Obtain Rune of Storm; apply to eligible armor/weapon | A obtain_rune_of_the_storm |
| AQ17 | Obtain Tidepiercer from Cornelia seasonal drop (optional repeat boss, seasonal caveat) | A obtain_tidepiercer |
| AQ18 | Hunt eel and Maze Mother, obtain abyssal materials and scrolls | O |
| AQ19 | Upgrade Terrible template into Abyssal template | A obtain_abyssal_upgrade_smithing_template |
| AQ20 | Craft Abyssal armor, choose Heaume or Tiara; explain Crystallization fatal removal | A obtain_all_abyssal_armor |
| AQ21 | Craft Shatterblade, Shatterspike, Maze Rose; demonstrate native debuff/return | A obtain_all_abyssal_weapons |
| AQ22 | Encounter Shipbreaker at safe distance, learn scheduled event | A encounter_the_shipbreaker |
| AQ23 | Obtain Echo; make Echo Compass and locate matching entities | A obtain_ship_graveyard_echo |
| AQ24 | Optional Shipbreaker survival achievement, warn lethal risk and no guaranteed protection | A survive_the_shipbreaker |
| AQ25 | Obtain Maelstrom Vestige by actual survival reward; craft Dreadwake | I/O |
| AQ26 | Learn item-local charges250/500/1000; proven shards, note tooltip discrepancy | O |
| AQ27 | Cook Spinefish and Esca Skewer, compare native buffs | I/O |
| AQ28 | Sea Stew, Poseidon Breakfast, other loot foods; note curse and TMM rules | I/O |
| AQ29 | Ars cross-link, scribe Aquamirae glyph using native item+Source Gem | O |
| AQ30 | Armor Shatter and Armor Burst, five stacks and burst eligibility | I/O |
| AQ31 | Health Burst requires native Shatterblade stacks, no Health Shatter glyph | I/O |
| AQ32 | Fury and Resilience glyphs, duration/Amplify | I/O |
| AQ33 | Scyphoid Sting poison/blindness and augments | I/O |
| AQ34 | Abyssal Shard valid carrier augmentation and split | I/O |
| AQ35 | Terrible Chakram and Maze Rose carrier augmentations/Accelerate | I/O |
| AQ36 | Eel Roar on eligible ally, area/duration, recurring mana | I/O |
| AQ37 | Eel Bite/Siphoning Bite damage and heal based on actual HP lost | I/O |
| AQ38 | Cornelia Vortex allied aura, target health/Amplify limits and mana upkeep | I/O |

## 12. Source closure and integration boundary

[Separate family evaluation](aquamirae-evaluation.md):30/55, six independent domains, Substantial. Verified29 axes,38 instructional nodes,18 adventure advancements,12 glyphs,38+12 recipes and four exact relevant binaries. Instruction-ready, ordinary JEI recipes not duplicated. Actual source mismatches: Dreadwake execution/1000-tier split, Tempest Trident tooltip vs compiled method and acquisition uncertain, Devouring Curse damage/food handler and exact loaded behavior. These are narrow later observational/integration questions, not verified runtime defects. Owner accepts Anglerfish settings; planned Deep Cold Ocean distance restriction belongs to existing worldgen scope. No gameplay, config, quest, balance, build or worldgen changes.
