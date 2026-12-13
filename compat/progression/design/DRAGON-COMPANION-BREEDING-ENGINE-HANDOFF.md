# Forest Dragon companion and breeding engine

Owner-approved Forest Dragon #888, canonical ledger #431. Child engine PR on #876 exact head 18ada00084f9c8fc2ed5258d0c3cd24f1a0f4eb1, itself stacked on #875. Necessary shared companion handler dependency: review child diff only, integrate prerequisites first, retarget to dev/progression. Do not replay the parent or replace shared MechanicalSpec/PathJson/ProgressionMath. Coordinate taxonomy change with #868 and ownership/affinity #925. No shipping Path data, new companion AI, extra taming, or build.

## Declarative consumers

| Skill | Ranks | Effect |
|---|---:|---|
| Woodland Accord | 5 | companion_health +0.2 native base max HP per rank |
| Fae Champion | 5 | companion_damage +0.2 native base attack damage per rank |
| Shepherd's Blessing | free | 50 distinct animal_bred receipts, then breeding_cooldown and baby_growth rate +1 (half original timer) |

Examples (native Forest form/Path gate and free achievement configuration belong in later data PR):
- {"type":"companion_health","target":"#tyr_progression:woodland_companions","per_rank":0.2,"params":{"ownership":"native_or_progression"}}
- {"type":"companion_damage","target":"#tyr_progression:woodland_companions","per_rank":0.2,"params":{"ownership":"native_or_progression","basis":"native_base"}}
- {"event":"animal_bred","target":"*","count":50}
- {"type":"breeding_cooldown","target":"*","per_rank":1,"params":{"all_animals":true}}
- {"type":"baby_growth","target":"*","per_rank":1,"params":{"all_animals":true}}

## Companion bridge

Extend #876 TamingRuntime's single bonus refresh and damage hook. Opt-in native_or_progression ownership leaves existing progression-only effects unchanged. Native owner must be genuine UUID from OwnableEntity (tamed if TamableAnimal), or verified pinned optional interface; resolve connected, alive same-level player, no fake/creative/spectator/Newbie. Feywild 5.6.4 IOwnable#getOwner returns UUID, source package spelling intereface, not guessed from following/nearby entity. Goety 3.2.2 IOwned#getTrueOwner/getOwnerId plus nonhostile state mirrors existing Lich provider evidence; actual loaded version and optional ABI need verification. Invalid Progression receipt never falls through into native grants; conflicting proven UUIDs fail closed. Bosses/minibosses and legacy exempt tag excluded. No proximity/trust/leash inference, owner assignment, AI control or spawning. Native pets retain their own behavior. Existing transient companion modifier IDs reused; refresh every 20 ticks, remove on loss of eligibility/owner and clamp current health, no heal merely for gaining max health; unload/save ordering remains QA.

Canonical woodland_companions entity type tag references Beast OR Fae, so a creature in both gets one contribution per configured effect. Beast taxonomy adds seven missing native tameable-class Critters and Companions 2.4.0 entities (dragonfly, jumping_spider, ladybug, roly_poly, stag_beetle, stick_bug, weevil); source Atlas documents exact installed JAR and tameability caveat for dragonfly. This intentionally affects the canonical Beast classification used by other systems, review with taxonomy owner. Twilight Forest squirrel and redcap already have Beast/Fae tags respectively, but no native ownership/acquisition route was established for them in this pass. No blanket taming or new attacks on noncombat pets. Other native Fae providers (e.g. Ars/Primal familiar/summon variants not implementing verified ownership contract) need provider-specific verification/adapters. No claim all tagged creatures are already obtainable as companions.

Damage basis defaults to legacy actual-hit multiplier. Opt-in native_base adds flat native ATTACK_DAMAGE base times configured rate on genuine direct mob melee, without multiplying gear contribution. Native projectile owner match supports actual incoming native hit as baseline where there is no attack-attribute base; exact provider projectile base and event priority interactions remain QA. No new attacks or automation/production multiplier. Native opt-in excludes PvP, owner/allied/same-owned targets, non-melee/nonprojectile carriers; preserves normal native combat. Example Ent 120 HP / 12 base attack => 240 max HP / 24 naked melee damage at rank5; if ordinary melee hit is 17 with gear, +12 =>29 rather than34. Not observed gameplay.

## Breeding proof

Reuse existing GrowthEffects BabyEntitySpawnEvent receipt and server-tick completion: actual caused-by connected player, two distinct Animal parents, same level and positive postbreed cooldown, child Animal with negative age and present exact entity UUID, noncanceled final event, within existing 0..1 tick window; bounded pending queue and per-tick child UUID dedup. Capture joined/eligible Path IDs at initial receipt and recheck eligibility through recordFiltered at settlement. New animal_bred signal carries child UUID and tags, persistent distinct-subject criterion counts one birth rather than two parents or interactions. No requirement to already have the bonus; compute and apply preexisting effects before recording milestone, so the 50th birth cannot retroactively receive the new blessing. Explicit all_animals true enables wildcard only in the existing actual Animal timer handlers; default scoped consumers unchanged. Native 6000/24000 ticks -> 3000/12000 at rate1, rounding up and minimum 1 for positive timers. No extra offspring, altered food, automated ownerless births, or unconditional XP award.

## Evidence and QA

Exact source: Forest design #888, Feywild Atlas docs/mod-capabilities/mods/feywild.md and upstream revision 2a339f98a5a2ea0d5620801538095a7b013b6de2 src/main/java/com/saphienyako/feywild/entity/base/intereface/IOwnable.java and FeyBase.java. Critters Atlas docs/mod-capabilities/mods/critters-and-companions.md exact 2.4.0 jar evidence. Existing TamingRuntime and GrowthEffects from #876 exact parent; actual installed artifacts not independently run.

A: copied exact remote CompanionBonusPolicy blob 1cec11bcc4e7fc0bd4cb835070dfc04929f3f8ec, git hash-object matched, javac/java 21.0.12.1 ran 30/30 assertions (scope, all ranks, base versus gear, existing hit multiplier and cap/invalid inputs). JUnit schema/timer/milestone distinct-child tests written, NOT run in module. Remote source and tag readback. Full module CI and exact installed provider bindings pending. No server/client boot or full pack assembly.

B/C: owned wolf, tamed jumping spider/stag beetle/weevil, noncombat critter, Feywild Tree Ent and native Pixie, supported Goety Beast, actual Progression companion; wild/other-player/no-owner/corrupt receipt, boss/overlap tag, former owner, cure/species departure, logout/dimension/rejoin/death/save/load/maximum health; rank0/1/5, native direct/ranged/gear baseline and normal attacks/targeting, no autonomous loot/production boost. 49 then 50 distinct successful births, canceled/no offspring, non-Animal/villager, ownerless automation, duplicate UUID, disconnect/transform, actual timers for parents and child, no retroactive effect and no additional babies/food changes. Verify all native modded breeding carriers as needed. Remaining technical work: Ars/Primal and other unverified ownership APIs, squirrel/redcap acquisition proof, exact spell classifications and provider mana/potency, physical damage taxonomy, remaining crop and native attack carriers, declarative Path config and authorized QA. No new balance decisions.
