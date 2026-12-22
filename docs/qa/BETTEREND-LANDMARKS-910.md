# BetterEnd landmark compatibility — #910 / BUG-028

## Scoped first repair

Integration ancestry: a9ccb9783ba0c2677f9b68cff414aebcff5bccec; Minecraft 1.21.1, NeoForge 21.1.265, Java 21. BetterEnd New Dawn 21.0.39; Dragon Survival 2.0.74; Cataclysm 3.33; Goety 3.2.3; Ars Additions 21.3.0. All existing pack pins unchanged.

Owner observed vanilla End cities/ships working, vanilla end_highlands locate failing, Dragon Survival treasure locate failing; Cataclysm and Ars landmarks not encountered. Failed locate alone does not establish worldwide absence.

- [BetterEnd exact-version source](https://github.com/Reijin2312/BetterEnd-New-Dawn/blob/db760cdbb1b44d0eb59a339a3fcfd596a45f581e/src/main/generated/data/minecraft/tags/worldgen/biome/has_structure/end_city.json) supplies these nine land biomes for native End City generation: betterend:amber_land, betterend:chorus_forest, betterend:dry_shrubland, betterend:foggy_mushroomland, betterend:glowing_grasslands, betterend:lantern_woods, betterend:neon_oasis, betterend:shadow_forest, betterend:umbrella_jungle.
- [Dragon Survival 2.0.74 native tag](https://github.com/DragonSurvivalTeam/DragonSurvival/blob/0ae15725a4c50cfdbda6ebe711081fdfb99a81a4/src/main/resources/data/dragonsurvival/tags/worldgen/biome/is_treasure_end_spawn.json) restricts treasure to highlands/midlands. Preserve both pool variants and native height/placement.
- [Cataclysm exact-pin prior structure audit](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/actions/runs/45687381341/job/139463450203) gives cataclysm:ruined_citadel, tag #cataclysm:has_structure/ruined_citadel_biomes, spacing 50 separation 25. Exact native tag to be checked by CI.
- [Goety 3.2.3 native tag](https://github.com/Vivideru/Goety-3/blob/10e104de5c99ca37d5f6b0f2d93b48fc9a1532d2/src/main/resources/data/goety/tags/worldgen/biome/has_structure/final_terminal.json) contains only highlands/midlands. Preserve custom placement and exclusions.
- [Ars Additions Nexus Tower](https://github.com/Jarva/Ars-Additions/blob/1.21.0/src/main/resources/data/ars_additions/tags/worldgen/biome/has_structure/nexus_tower.json) already references #minecraft:has_structure/end_city; exact binary check pending. Other inspected Ars Additions structures use Overworld tags; no change. Prior exact-pin core Ars audit shows three forest/taiga Wilden dens, no End structures.

Add only three biome tag contributions with replace=false, in KubeJS data. Explicit nine verified BetterEnd IDs rather than a global is_end tag (which can include void or cave terrain), or a broad shared tag that another mod may expand. Existing vanilla and other compatible tag contributions remain. No biome, dimension, terrain, structure/set frequency, spacing, loot, boss, YUNG or BetterEnd change. This is a conservative initial land selection, not proof of ground support for every fixed-height structure.

## Verification / residual work

A: python scripts/validate_betterend_landmarks.py; optional --verify-jars downloads five pinned archives only and checks hashes, exact native tags, structure references and both DS pool variants. No binary committed or executed. This is not a roster-wide effective registry audit. Exact local CDN DNS blocked; CI handles bounded artifact inspection. Other installed End-capable mods (including Ars addons) and code-driven placements remain #910 research; no claim of exhaustive coverage. If a native tag is absent or different, fail the scoped check and reassess instead of inventing a replacement.

B/C on separately owner-authorized fresh world or ungenerated End chunks: verify /locate structure dragonsurvival:treasure_end, /locate structure cataclysm:ruined_citadel, /locate structure goety:final_terminal, /locate structure ars_additions:nexus_tower and native End Cities; inspect actual starts rather than only coordinates. Sample multiple seeds/locations and physically verify support, accessibility, boss and reward functionality, both DS variants including return path, no void/cave/central island spawning, and YUNG central island unchanged. Do not mutate existing player worlds or count a successful locate as gameplay PASS. No #909 boss-exemption behavior implemented here.
