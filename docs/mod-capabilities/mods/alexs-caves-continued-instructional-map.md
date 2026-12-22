# Alex's Caves Continued — instructional crosswalk

2026-11-30. Source: exact pinned Alex's Caves Continued 1.1.2 archive, SHA512 in [dossier](alexs-caves-continued.md), data/alexscaves/advancement/alexscaves/*.json. 146 JSON files parsed, parent tree traversed from root, criterion triggers and multi-criterion requirements reviewed. All IDs below have actual prefix alexscaves:alexscaves/. 65 proposed instructional nodes, 146 native IDs exactly once; grouped lessons are NOT 146 separately required FTB quests. Native parent ancestry is a teaching order, not proof a recipe is locked. Native alternative criteria must remain alternatives. Where one lesson lists multiple native advancements, each may be detected separately rather than making unnecessary prerequisites. I/O means inventory or operation with truthful manual/observable proxy; no invented trigger. Optional destructive or dangerous native achievements must not be mandatory for chapter completion; pack policy decides availability.

## Native criterion distinctions

Root is location in underground_cabin, not merely inventory. Six discovery IDs use location; individual structure discoveries likewise. abyssal_bucket accepts any one of lanternfish, sea pig, tripodfish or gossamer worm bucket. neodymium needs both raw colors; neodymium_ingot and magnet each accept either color. discover_dinosaur OR across 15 alternatives (kill, hurt, interact for five creature types); discover_underzealot OR kill/hurt/interact. defeat_big_dinosaur OR five types (Grottoceratops, Tremorsaurus, Relicheirus, Luxtructosaurus, Atlatitan). deep_one_items requires Magic Conch, Gazing Pearl, Sea Staff and Ortholance; diving, gingerbread, hazmat and primordial armor all their respective listed pieces, shadow_armor both. gummy_rings all five red/green/yellow/blue/pink; eat_radiation_foods all three. Other criteria include ordinary inventory, player_killed_entity, consume_item, started_riding, item_used_on_block, player_interacted_with_entity, tame_animal, bred_animals, effects_changed, enter_block; actual custom advancement criteria for e.g. finished_quarry, kill_mob_with_galena_gauntlet, deep_one_trade/neutral/helpful, convert_biome, cave_painting, underzealot_sacrifice, summon_luxtructosaurus and hatch_tremorzilla_egg. Do not substitute possession for actual operation where native trigger exists. Preserve actual JSON predicates rather than paraphrase as exact FTB implementation. Some optional encounters and criteria have source-specific timing not quantified.

| ID | Branch | Instruction | Native advancement suffix(es) |
|---|---|---|---|
| AC01 | Common | Find underground cabin, recover Cave Tablet and craft Cave Book | root, cave_tablet, cave_book |
| AC02 | Common | Translate tablet at Spelunkery Table using paper; obtain biome codex, craft map and wait for survey | cave_codex, cave_map |
| AC03 | Magnetic | Find Magnetic Caves, collect both raw neodymium colors, smelt ingots | discover_magnetic_caves, neodymium, neodymium_ingot |
| AC04 | Magnetic | Defeat Notor; assemble Holocoder and projector, bind/display entity | defeat_notor, hologram_projector |
| AC05 | Magnetic | Defeat Boundroid, collect Heavyweight for Smasher | defeat_boundroid |
| AC06 | Magnetic | Defeat Magnetron, obtain Heart of Iron; construct Resistor Shield and test magnetic block/deflection | defeat_magnetron, resistor_shield |
| AC07 | Magnetic | Craft Quarry, define rectangle with four lights, position Smasher, finish excavation in permitted area | quarry, finished_quarry |
| AC08 | Magnetic | Craft and power one magnet, tune range with neodymium, compare polarity and magnetic rails | magnet, magnetic_levitation_rail |
| AC09 | Magnetic | Craft seeking arrows; demonstrate homing | seeking_arrow |
| AC10 | Magnetic | Obtain Telecore, craft Galena Gauntlet, operate opposite-hand magnetic tool; kill eligible mob with gauntlet | telecore, galena_gauntlet_challenge |
| AC11 | Primordial | Locate cave and encounter any qualifying dinosaur; learn wildlife safety | discover_primordial_caves, discover_dinosaur |
| AC12 | Primordial | Transport dinosaur by minecart | dinosaurs_minecart |
| AC13 | Primordial | Harvest Tree Star, breed Grottoceratops | tree_star, breed_grottoceratops |
| AC14 | Primordial | Defeat one eligible large dinosaur, cook chop, craft nuggets | defeat_big_dinosaur, cooked_dinosaur_chop, dinosaur_nugget |
| AC15 | Primordial | Allow Vallumraptor to become relaxed with nugget, offer Serene Salad | tame_vallumraptor |
| AC16 | Primordial | Make Primitive Club and stun Tremorsaurus; feed Salad until tame | primitive_club, tame_tremorsaurus |
| AC17 | Primordial | Craft three Primordial armor pieces; explain raw meat bonuses and pack diet | primordial_armor |
| AC18 | Primordial | Harvest Fiddlehead and make Serene Salad | fiddlehead, serene_salad |
| AC19 | Primordial | Collect Trilocaris in bucket, feed Relicheirus, tame Subterranodon with tail | trilocaris_bucket, feed_relicheirus, tame_subterranodon |
| AC20 | Primordial | Gather Limestone, create cave paintings and discover mystery painting | limestone, cave_painting, mystery_cave_painting |
| AC21 | Primordial | Craft Ominous Catalyst, summon and defeat Luxtructosaurus at volcano | ominous_catalyst, summon_luxtructosaurus, defeat_luxtructosaurus |
| AC22 | Primordial | Experience Atlatitan stomp and obtain Extinction Spear; learn spirit modes | atlatitan_stomp, extinction_spear |
| AC23 | Toxic | Discover Toxic Caves; prepare Hazmat protection before optional acid/rust demonstration | discover_toxic_caves, enter_acid_with_armor, acid_create_rust |
| AC24 | Toxic | Capture Radgill, tame Raycat, demonstrate radiation absorption | radgill_bucket, tame_raycat |
| AC25 | Toxic | Collect Radon in bottle | radon_bottle |
| AC26 | Toxic | Mine uranium, defeat Nucleeper, make rod | uranium, defeat_nucleeper, uranium_rod |
| AC27 | Toxic | Defeat Brainiac, craft furnace components and assemble eight; automate input/fuel/waste; stop criticality safely if already critical | defeat_brainiac, nuclear_furnace_component, stop_nuclear_furnace_meltdown |
| AC28 | Toxic | Native nuclear bomb achievements: optional controlled-area content, defuse and ride only if permitted; no forced explosion near builds | nuclear_bomb, defuse_nuclear_bomb, ride_nuclear_bomb |
| AC29 | Toxic | Cross-link Luxtructosaurus and Hullbreaker; craft Tremorzilla Egg, hatch via native nuclear-event route, tame with Waste Drums and demonstrate beam against approved target | tremorzilla_egg, hatch_tremorzilla_egg, tame_tremorzilla, tremorzilla_kill_beam |
| AC30 | Toxic | Craft Raygun; learn uranium charge and energy efficiency | raygun |
| AC31 | Toxic | Gather sulfur and consume all three native radiation foods; explain direct healing | sulfur_dust, eat_radiation_foods |
| AC32 | Toxic | Feed Gammaroach, collect Toxic Paste, produce Polymer Plates and all four Hazmat pieces | feed_gammaroach, toxic_paste, polymer_plate, hazmat_armor |
| AC33 | Toxic | Optional native remote-detonation achievement, only within permitted destructive-content policy | remote_detonation |
| AC34 | Abyssal | Discover Abyssal Chasm; collect one accepted aquatic bucket | discover_abyssal_chasm, abyssal_bucket |
| AC35 | Abyssal | Collect Bioluminesscence, craft torch and Floater | bioluminesscence, bioluminescent_torch, floater |
| AC36 | Abyssal | Prepare Deep Sea Sushi Roll and demonstrate Deepsight effect | deep_sea_sushi_roll, deepsight |
| AC37 | Abyssal | Acquire Marine Snow and use on eligible marine life | marine_snow |
| AC38 | Abyssal | Explore ruins; defeat Mine Guardian, obtain complete diving set | discover_abyssal_ruins, defeat_mine_guardian, diving_armor |
| AC39 | Abyssal | Pilot submarine and repair with copper; use air/lights | ride_submarine, repair_submarine |
| AC40 | Abyssal | Harvest and cook mussel, recover pearl | mussel, cooked_mussel, pearl |
| AC41 | Abyssal | Encounter stalking Deep One; place pearl on altar and perform first barter | stalked_by_deep_one, pearl_on_abyssal_altar, trade_with_deep_one |
| AC42 | Abyssal | Reach Neutral then Helpful by positive reputation; collect all four diplomacy tools, demonstrate conch/staff/lance/pearl | deep_ones_become_neutral, deep_ones_become_helpful, deep_one_items |
| AC43 | Forlorn | Discover Forlorn Hollows, defeat Corrodent; craft Burrowing Arrow, use in permitted terrain | discover_forlorn_hollows, defeat_corrodent, burrowing_arrow |
| AC44 | Forlorn | Obtain guano, defeat Gloomoth, craft Moth Ball | guano, defeat_gloomoth, moth_ball |
| AC45 | Forlorn | Encounter Underzealot; acquire Desolate Dagger and demonstrate delayed blade | discover_underzealot, desolate_dagger |
| AC46 | Forlorn | Use Forsaken Idol and complete native sacrifice encounter, defeat Forsaken | underzealot_sacrifice, defeat_forsaken |
| AC47 | Forlorn | Obtain Shadow Silk, Dreadbow and both shadow pieces; charge and activate flight, extend with Darkened Apple | shadow_silk, dreadbow, shadow_armor, eat_darkened_apple |
| AC48 | Forlorn | Defeat Watcher, bind Beholder and view remotely; craft and use Totem on eligible non-player mob | defeat_watcher, beholder_far_away, totem_of_possession |
| AC49 | Candy | Locate Candy Cavity, walk on Rock Candy, eat chocolate and cane; experience Sugar Rush | discover_candy_cavity, walk_on_rock_candy, eat_block_of_chocolate, eat_candy_cane, sugar_rush |
| AC50 | Candy | Defeat Caniac; craft Candy Cane Hook and learn grappling | defeat_caniac, candy_cane_hook |
| AC51 | Candy | Make Gobthumper, encounter Gum Worm; optional ride; defeat for Sweet Tooth and craft Sack | gobthumper, ride_gum_worm, defeat_gum_worm, sack_of_sating |
| AC52 | Candy | Defeat Gumbeeper and craft Shot Gum | defeat_gumbeeper, shot_gum |
| AC53 | Candy | Enter Purple Soda; native Frostmint interaction and spear craft in safe area | enter_purple_soda, frostmint_explosion, frostmint_spear |
| AC54 | Candy | Capture Sweetish Fish, obtain gelatin and caramel, craft apple and tame Candicorn | sweetish_fish_bucket, gelatin, caramel, caramel_apple, tame_candicorn |
| AC55 | Candy | Make Sundae; feed Gummy Bear and collect jelly bean | sundae, feed_gummy_bear, jelly_bean |
| AC56 | Candy | Collect all five Gummy Ring colors and craft Rainbounce Boots | gummy_rings, rainbounce_boots |
| AC57 | Candy | Explore Gingerbread Town; acquire four armor pieces and crumbs; craft Oven | gingerbread_town, gingerbread_armor, gingerbread_crumbs, confection_oven |
| AC58 | Candy | Explore Licowitch Tower and obtain Radiant Essence; craft Conversion Crucible; bind treat and complete approved biome conversion (Nether target optional) | licowitch_tower, radiant_essence, conversion_crucible, convert_biome, convert_nether_biome |
| AC59 | Extra | Amber Monolith repopulation, native plants and dinosaur breeding; compare growth vs taming | I/O (no native advancement) |
| AC60 | Extra | Drain, submarine construction and Hullbreaker reward routes; marine resources and Depth Glass | I/O (no native advancement) |
| AC61 | Extra | Confection Oven team colors, temporary soldiers and Gingerbarrel collection; no permanent pet assumption | I/O (no native advancement) |
| AC62 | Extra | Tesla Bulb, magnetic rail and Redstone magnet controls; no generic FE network | I/O (no native advancement) |
| AC63 | Extra | All 14 enchantable gear families; learn meaningful enchant combinations and native level limits, cross-link Apotheosis | I/O (no native advancement) |
| AC64 | Extra | All remaining food utility and special effects (Hot Chocolate, ice cream, radiation food, Sack); consult unified food policy | I/O (no native advancement) |
| AC65 | Extra | Sugar Staff hex/peppermint modes and spell enchantments; learn guide and JEI acquisition | I/O (no native advancement) |

See dossier sections 2–8 and 12–14 for operation/acquisition details, exact costs and constraints. For safe lessons use permitted areas and non-player targets. No runtime or quest changes.
