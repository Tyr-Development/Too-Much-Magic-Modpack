# Environmental conditions and post-armor defense — Dragon engine slice

Owner authorized implementation before playtest. Design sources #831 (Sea), #871 (Cave), #888 (Forest), ledger #431. Independent engine review boundary from #913 loot and #914 live rank/health stack; base dev/progression 34ab79e76852f02be0ff6f878161862eaf999542. Existing #875 environment passives adds burning/wet and saturation/self-damage; coordinate additive ContextConditions, MechanicalSpec and event registration hunks, do not replace files. No shipping Path data.

## Capabilities and config consumers

- standing_on: explicit block ID/tag; native onGround + getOnPos supporting block; unloaded chunk/unbound selector fail closed. No broad scans or chunk loads.
- sunlight: comparison and value 0..15; requires dimension skylight, loaded eye position and native sky visibility; effective daylight = sky light minus sky darkening, not artificial light. Clear day vs night/weather/opaque roof requires runtime verification.
- player_state gains swimming and submerged_lava (eyes in lava). Existing underwater, in_lava (body contact), and native swimming state are distinct. Approved Cave environmental recovery/defense uses in_lava; Lava Lung inventory and oxygen use submerged_lava later.
- post_armor_damage_reduction: explicit damage type ID/tag required, bounded fraction per rank, optional source entity selector, live effect when predicate; uses NeoForge LivingDamageEvent.Pre after armor and other ordinary reductions but before absorption. One effect at .05/rank reaches 25% at rank5; separate active effects multiply, no negative damage; excludes bypass-invulnerability sources. Existing damage_multiplier remains unchanged (pre-armor). No extra damage or HP restoration.
- Existing delayed_regeneration supports interval_ticks 20, after_damage_ticks 0, per_rank .4. This gives +.4 HP per rank each second while current predicate passes, including combat. No banked healing, no mana recovery, no separate regeneration event or potion. Existing safety and Feign Death exclusions unchanged.
- Existing direct_dodge at .02/rank uses verified direct attacks (including supported arrows/tridents), conditional underwater; excludes area and bypass-invulnerability damage. Treat this as the conservative Slipstream delivery scope, pending gameplay validation.

| Skill | Existing/new handler | Effect when |
|---|---|---|
| Deepwater Refuge | delayed_regeneration .4, interval 20, delay 0 | player_state underwater |
| Magma Heart | delayed_regeneration .4, interval 20, delay 0 | player_state in_lava |
| Green Recovery | delayed_regeneration .4, interval 20, delay 0 | OR standing_on #dragonsurvival:is_grassy / sunlight >=10 |
| Brine Scales | post_armor_damage_reduction .05 | player_state underwater |
| Mountain Bastion | post_armor_damage_reduction .05 | OR standing_on #dragonsurvival:speeds_up_cave_dragon / player_state in_lava |
| Living Bark | post_armor_damage_reduction .05 | standing_on #dragonsurvival:speeds_up_forest_dragon |
| Slipstream | direct_dodge .02 | player_state underwater |

All seven are five ranks in approved designs. Example engine-consumer shape (not activated): {"type":"delayed_regeneration","per_rank":0.4,"params":{"interval_ticks":20,"after_damage_ticks":0},"when":{"type":"or","conditions":[{"type":"standing_on","target":"#dragonsurvival:is_grassy"},{"type":"sunlight","comparison":">=","value":10}]}}. For defense supply explicit audited physical damage selector as damage_tag; no wildcard. There is no existing canonical physical damage tag on inspected dev/progression; do not silently classify all magic, drowning, cold or fire as physical. Final physical damage ID/tag membership, modded damage sources and Slipstream breadth remain mapping/acceptance work in data phase. OR is one effect, never doubled when both branches pass.

## Source evidence and tests

Native DS 2.0.74 upstream 658c63608adc0194c9c9516804ecd66c1fd10112 generated block tags is_grassy, speeds_up_forest_dragon, speeds_up_cave_dragon confirmed. NeoForge 1.21.1 LivingDamageEvent.Pre source and 1.21.1 Javadoc confirm mutable getNewDamage/setNewDamage after armor/potions and before absorption: https://lexxie.dev/neoforge/1.21.1/net/neoforged/neoforge/event/entity/living/LivingDamageEvent.Pre.html . Minecraft 1.21.1 LevelReader/BlockAndTintGetter mappings confirm light APIs. Full module targets Minecraft 1.21.1, NeoForge 21.1.265, Java 21 per existing project.

A: copied exact EnvironmentalMath source to isolated local Java 21.0.12.1 compilation (javac/java); 15/15 checks passed, SHA256 bf575ca36922e8cac5787c30f77f28efbc762e72a97b2100956931616be93ca6. Source remote readback matched. JUnit schema/arithmetic regression cases authored, not executed; full module compile and quick CI pending. No game launch.

B/C after integrated authorized build: test all three species and unrelated paths; daylight threshold/night/roof/torch and skylight-less dimension, actual supporting tagged block vs adjacent/airborne, water vs lava/body vs head, entering/exiting conditions, OR both true, 0/1/5 ranks and injury during combat, max health/death/logout and ordinary healing event interaction, physical vs excluded damage before/after armor, absorption and other reductions, 0/5-rank 10% evasion statistical test on supported direct attacks, native weak points unaffected. No minimum-level additions, no balance changes. Pending integration #875 collision review, #913/#914 independent. Next remaining Dragon-specific slices: Communion, Lava Lung, Ocean Leap, companion bridge, direct native attack/harvest mapping and magic classifications. No full build until authorized integrated candidate.
