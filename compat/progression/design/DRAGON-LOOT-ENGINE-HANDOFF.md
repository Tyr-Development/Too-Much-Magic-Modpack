# Dragon loot engine slice — #831 #871 #888

Approved by owner for implementation before playtest, 2026-11-29. Engine-only review boundary from dev/progression 34ab79e76852f02be0ff6f878161862eaf999542; no runtime Path data or balance edits. Reuse existing native enchantment formula, native break scope, crop drops event and form mining provider. No parallel magic receipt or companion framework. Coordinate additive MechanicalSpec case/validation with #836/#875/#876/#880/#882/#884/#889 and NativeHarvest single read-only method with #798; do not replace their files at integration.

## Config consumers (examples, not shipping Path files)

- Cave Earth's Bounty: {"type":"virtual_fortune","target":"#c:ores","per_rank":1,"params":{"native_mining":"dragon_claw","max_total":10}}. Actual native player break scope + provider's existing legal claw predicate, no Monk empty-fist requirement or synthetic representative. Existing native loot enchantment formula and Silk precedence remain. Verify exact DS swap timing and enchant formula in runtime; does not grant harvest permission.
- Forest Nature's Bounty: {"type":"virtual_looting","target":"*","weapon":"*","per_rank":1,"params":{"all_living":true,"max_total":10}}. Explicit opt-in only, real player source, no player victim. Only original native Looting-sensitive formula, no simulated kill or extra loot pass. Existing scoped weapon behavior retained; magic/summon source attribution beyond actual player source is separate.
- Forest Nature's Bounty: {"type":"harvest_yield","target":"minecraft:wheat","per_rank":0.5,"params":{"produce":"minecraft:wheat","max_bonus":5}}. Explicit crop and produce ID/tag, mature CropBlock only, snapshot existing drops before multiplying, extra units stochastically rounded, split at max stack size; preserve existing crop_bonus and nonparticipating player random stream. At ten ranks base+5× base = 6×. Additional crop families need audited data selectors; non-CropBlock fruit and right-click harvesting are not yet supported by this slice. Do not claim complete Nature's Bounty.

## Verification and dependency

11/11 isolated Java 21 arithmetic cases executed using exact read-back LootBonusMath source copied locally. Added JUnit parser rejection and arithmetic tests. Full module compile/test and integration preflight pending exact-head quick CI, not asserted. No server or client launched. B/C: real native claw vs held tool, ores vs stone, ordinary/virtual Silk Touch, canceled/failed harvest, native Fortune stacking; melee/projectile/spell kill with actual source vs other actor/simulated/PvP, native Looting levels and gated drops; mature/immature crops, edible seed overlap vs separate seed loot, modded CropBlock maturity, canceled drop event, multi-stack bounds, unowned paths and Newbie. Confirm no duplicate item entities. Preserve existing Monk/Hunter semantics.

## Remaining engine slices

- Generic native growth rank gating, active-rank clamp and #853 persistent-health interaction; native DS mana, native projectile/breath damage, scoped armor pierce, environment predicates and recoveries.
- Magic provider capacity/potency and typed affinities reuse #836/#884 and taxonomy #868; coordinate rather than duplicate.
- Communion uses existing faction_neutrality/retaliation but requires canonical boss/story/commanded-owner safeguards and authoritative form.
- Ocean Leap physics and native blessing signal, Lava Lung oxygen + direct-to-inventory receipt, Darkness immunity reconciliation, successful breeding challenge signal, Forest Breath status, Fae/Beast companion bridge to #876, crop right-click/fruit receipt and final tag classifications. Existing status_immunity, breeding_cooldown/baby_growth, native attack and kill hooks are reusable but not automatically complete.
- Config-only three trees after capabilities proven; then authorized integrated build and playtest; other minimum-level restrictions deferred per owner. No full build in this PR. Canonical ledger #431.
