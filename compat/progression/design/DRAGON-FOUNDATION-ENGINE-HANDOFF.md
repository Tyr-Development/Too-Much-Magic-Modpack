# Dragon foundation engine — live rank gates and native damage

Owner authorized implementation before playtest, #831/#871/#888 and #431. Stack on #853 exact head 6f9e14fa04cf493f4a3837b659530b4835f56cb8 to preserve persistent max health, no refill, final absolute HP clamp. Review only the child diff; merge #853 first then retarget dev/progression. Other minimum levels remain deferred.

## Reusable live rank schedule

Opt-in passive attribute skill field live_rank_when: one existing typed Eligibility condition per purchased rank. A contiguous prefix of PASS conditions determines both purchase eligibility (next rank) and effective rank (bounded by owned rank); missing/failing/error conditions stop the prefix. Never edit the paid ledger, costs, XP or refunds on growth change. No auto-granted ranks, activation, trial or non-attribute effects for this initial bounded implementation, to prevent other effect consumers bypassing the clamp. Existing skills without field unchanged. UI retains paid rank; existing purchase gate rejects unavailable next rank. Effective rank display is future UI enhancement, not part of this engine slice.

Example Vitality skill (apply separately to each native species-gated Path in later config PR):
```json
{
  "id":"tyr_progression:draconic_vitality",
  "max_rank":5,
  "base_cost":1,
  "live_rank_when":[
    {"type":"dragon_growth","comparison":">=","value":10},
    {"type":"dragon_growth","comparison":">=","value":25},
    {"type":"dragon_growth","comparison":">=","value":40},
    {"type":"dragon_growth","comparison":">=","value":50},
    {"type":"dragon_growth","comparison":">=","value":60}
  ],
  "effects":[{"type":"attribute","attribute":"minecraft:generic.max_health","operation":"add_value","per_rank":92}]
}
```
Existing NativeFormConditions.growth reads authoritative DragonStateProvider.getGrowth only after native form confirmation. Native max adult baseline 40 HP per 2.0.74 source; +460 = 500 target. On shrink with 5 paid ranks to growth25, effective2 (+184); restore to growth60 effective5 (+460), no new purchase, no free refill. #853 owns permanent max-health reconciliation. Loaded cap, login/native ordering, respec, shrink/regrow, clone and multiplayer require actual module/runtime checks.

## Native damage: existing attribute rather than a second damage interceptor

Exact Dragon Survival 2.0.74 source at 658c63608adc0194c9c9516804ecd66c1fd10112:
- registry/DSAttributes.java registers dragonsurvival:dragon_ability_damage, base1 range0–10, on players. registry/dragon/ability/entity_effects/DamageEffect.java uses this as default scale in amount * scale; registry/projectile/entity_effects/ProjectileDamageEffect.java multiplies native projectile damage by it. For Ancient Power use existing attribute handler add_value 0.2/rank, ten ranks = +2 on base1. Native breath and direct projectile damage already consume it; do not add an overlapping generic damage hook. Direct Fireball uses minecraft:fireball but native projectile ownership/attribute already ensures proper scaling; no blanket vanilla fireball bonus.
- ProjectileExplosionEffect.java uses native explosionPower independently of this attribute. Native explosion portions, Burn/Drain secondary ticks, spin and other special damage carriers need source-specific verification; no increased terrain damage or blanket matching on vanilla fireball. Do not claim all native attacks are covered.
- dragonsurvival:mana is base1 range0–1024; native species Magic ranks add flat mana. Native capacity stacking with Core/gear and provider caps needs a specific policy/adapter audit; no recovery change.
- Existing FormCombatContext already supports native direct empty claw and equipped native claw-sword distinct contexts; native breath exact damage IDs. Draconic Claws/Talons and Crushing Bite need final flat-speed/armor penetration provider mapping rather than arbitrary generic multiplier; no duplicate attack classification.

Source: https://github.com/DragonSurvivalTeam/DragonSurvival/tree/658c63608adc0194c9c9516804ecd66c1fd10112/src/main/java/by/dragonsurvivalteam/dragonsurvival

## Evidence and next

25/25 isolated checks using Java 21 with a local copy of LiveRankGate and minimal Condition interface stub (no game dependencies); boundary/owned cap/shrink/regrow/noncontiguous/unavailable/error. JUnit tests added for policy and parser; module compile/parser execution/quick CI not yet verified. Source readback checked. Coordinate additive PathJson parser changes with #836 and EffectRuntime active-rank hunk with #798/#853; no full game build. This is engine source only, no shipping Path config or gameplay claim. #913 separate loot scope; #876 companion and #836/#884 magic shared workstreams. Canonical ledger #431.
