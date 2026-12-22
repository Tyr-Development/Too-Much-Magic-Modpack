# Cave Dragon v2 — owner-approved development targets

**2026-11-28 · Design only; not executable configuration.** Successor to closed historical [#530](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/530); do not replay its stale stack. Reuses the approved 50-point Draconic Foundation from [Sea Dragon #831](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/831). Role: physically formidable mining specialist and fire/infernal caster. All ranks cost one point. Native Cave form is authoritative; benefits cease outside eligible form. Shared Core and one legitimate base Lich tree for Cave Dracolich remain separate.

## Draconic Foundation — 50 points

| Skill | Ranks | Per rank | Full target |
|---|---:|---|---|
| Draconic Reservoir | 10 | +100% base eligible personal mana capacity | +1,000% (11× base) |
| Draconic Potency | 10 | +20% base external personal spell potency | +200% (3× base) |
| Ancient Power | 10 | +20% base native offensive ability damage | +200% (3× base) |
| Draconic Vitality | 5 | +92 HP, growth-gated | +460 HP; 500 total intrinsic at native max adult |
| Draconic Scales | 5 | +2 armor | +10 |
| Draconic Claws | 5 | +2 natural melee damage | +10 |
| Draconic Talons | 5 | +2 native pickaxe-specialty harvesting speed | +10 |

Vitality growth purchase gates 10/25/40/50/60 for ranks I–V; effective rank is min(purchased, currently growth-eligible). Shrink suppresses excess benefit, paid ranks persist and reactivate automatically on regrowth. No refunds, repurchase or healing exploit; normal Path departure policy unchanged. Native baseline 40 HP at growth 60 based on Dragon Survival 2.0.74 source; exact binary and loaded caps not independently verified. No additional harvest tiers.

## Mountain Physiology — 20 points

| Skill | Ranks | Per rank | Full target |
|---|---:|---|---|
| Stonehide | 5 | +6 armor toughness in Cave form | +30 toughness |
| Mountain Bastion | 5 | +5 percentage points physical DR while standing on #dragonsurvival:speeds_up_cave_dragon or immersed in lava | 25% of remaining eligible physical damage |
| Magma Heart | 5 | +0.4 HP/s while immersed in lava | +2 HP/s, including combat |
| Crushing Bite | 5 | +4 flat armor pierce on native natural melee | +20 armor pierce |

Mountain Bastion uses native block tag and lava predicate, not dimension-wide protection. Conditions are OR, not double-applied when both true. Stonehide is unconditional in active form. Crushing Bite does not amplify spells, projectiles or unrelated held weapons. No changes to native water/cold vulnerabilities.

## Infernal Sorcery — 20 points

| Skill | Ranks | Per rank | Full target |
|---|---:|---|---|
| Pyromancy | 10 | +10% base external fire/magma-classified personal spell potency | +100% |
| Infernal Dominion | 10 | +10% base external demon/infernal-classified personal spell potency | +100% |

Provider-defined eligible personal spell classification, not blanket Goety/Occultism mod namespace or automatic minion/machine bonus. Additive to Draconic Potency; external specialized spells reach 4× base before gear/Core. One specialization bonus even if both classifications match. Native Ancient Power separate, no recursive amplification. No additional magic cooldown reduction, discount or magic recovery beyond native DS and Core.

## Earth's Bounty — 10 points

| Skill | Ranks | Per rank | Full target |
|---|---:|---|---|
| Earth's Bounty | 10 | +1 effective Fortune level on eligible ore breaks with native pickaxe claws | +10 Fortune |

Use canonical #c:ores and normal legal harvest/loot resolution, only Fortune-sensitive drops. Stack with compatible actual equipment Fortune, preserve Silk Touch precedence, held-tool precedence, harvest tier, claims and ore/progression gates; never duplicate or force a drop. Exact-JAR Apotheosis audit [#754](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/754) found +10 incremental Fortune from eligible Earth/Endersurge/Prosperous modifiers; source-derived benchmark, not loaded-game cap or necessarily Dragon-legal gear. Mining yield illustrative only, no custom multiplier.

## Free challenge entitlements — zero points

| Skill | Challenge | Effect |
|---|---|---|
| Infernal Communion | Personally defeat minecraft:wither as Cave Dragon | Canonical #tyr_progression:demon neutrality, shared affinity exceptions |
| Understone Sight | Personally defeat minecraft:warden as Cave Dragon | Complete immunity to minecraft:darkness |
| Lava Lung | Successfully harvest minecraft:ancient_debris as Cave Dragon | Unlimited native lava oxygen AND direct-to-inventory mining while eyes submerged in lava |

Lava Lung combines the previous Magma Lung and Magma Harvest proposals into one approved entitlement. Keep native Lava Swimming unlocks and movement behavior; the oxygen override applies to lava only and does not confer general water breathing, fire immunity or native swim ranks. Ancient Debris is the agreed challenge; the breathing benefit operates with native Lava Swimming when applicable. No new keybind. 

- Infernal Communion uses singular canonical Demon tag, not legacy plural demons. Preserve shared policy: no unprovoked target acquisition, retaliation for 600 ticks after attributed attack; exclude bosses/story/forced encounters and owner/commanded defense. Use authoritative species and unlocked entitlement, not global player entity tag. Piglin, Elemental and Undead tags alone do not qualify; overlapping Demon membership does. No dimension-wide Nether neutrality. See [taxonomy](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/blob/dev/progression/docs/hunter/CREATURE-TAXONOMY.md), [affinity contract](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/blob/dev/progression/docs/hunter/AFFINITY-AND-ENCHANTMENT-DEVELOPMENT-TARGET.md), and [Demon tag](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/blob/dev/progression/compat/progression/src/main/resources/data/tyr_progression/tags/entity_type/demon.json).
- Understone Sight blocks/removes Darkness only while eligible; no other debuff immunity, permanent Night Vision or through-wall vision added. Native Lava Vision unchanged. Exact-version species registry does not establish ordinary Night Vision as a native Cave skill.
- Lava Lung: use existing native lava fluid/oxygen API where supported; Dragon Survival 2.0.74 Lava Swimming II defines 4800 ticks oxygen and native mixin overrides drowning behavior. Set lava oxygen unlimited for eligible player without overriding unrelated fluid oxygen. For mining, only a successful player-attributed legal block break while eyes in lava; resolve normal loot (including effective Fortune/Silk Touch) once, before item entities burn; insert actual resulting stacks into inventory, ordinary overflow drops normally at source. Preserve XP spawn, claim denial, harvest restrictions, tool wear, placement/loot rules; no unrelated item magnet or duplicate drop. No separate storage. No automatic block breaking.

## Native abilities and exclusions

Preserve all 15 native abilities, unlocked and paid through native systems only: Nether Breath, Fireball, Furnace Heat, Lava Vision, Sturdy Skin, Friendly Fire, Cave Magic, Cave Athletics, Contrast Shower, Burn, Fire Immunity, Lava Swimming, Claws and Teeth, Cave Wings, Cave Spin. Ancient Power covers offensive damage rather than buying breath/fireball upgrades again. Retain native curse/blessing/flight, water/rain/snow weaknesses, raw terrestrial meat diet #444, no separate mana/XP wallet, no new active button or terrain grief.

Source: [Dragon Survival 2.0.74 at 658c63608adc0194c9c9516804ecd66c1fd10112](https://github.com/DragonSurvivalTeam/DragonSurvival/tree/658c63608adc0194c9c9516804ecd66c1fd10112); [native lava swimming](https://github.com/DragonSurvivalTeam/DragonSurvival/blob/658c63608adc0194c9c9516804ecd66c1fd10112/src/generated/resources/data/dragonsurvival/dragonsurvival/dragon_ability/lava_swimming.json), [native oxygen mixin](https://github.com/DragonSurvivalTeam/DragonSurvival/blob/658c63608adc0194c9c9516804ecd66c1fd10112/src/main/java/by/dragonsurvivalteam/dragonsurvival/mixins/ILivingEntityExtensionMixin.java), [stone tag](https://github.com/DragonSurvivalTeam/DragonSurvival/blob/658c63608adc0194c9c9516804ecd66c1fd10112/src/generated/resources/data/dragonsurvival/tags/block/speeds_up_cave_dragon.json). Native source and exact pinned version inspected, installed binary/effective runtime not tested.

## Acceptance and handoff

14 paid skills, 100 ranks (50+20+20+10), three free challenges. No outstanding owner decisions within this enumeration. Verify provider classification, caps, natural melee attribution, harvest/loot and native oxygen APIs; reusable tag affinity, conditional stat, status immunity and drop-routing capabilities belong to shared engine writer, not bespoke Cave runtime code. Validate positive/negative challenges, shrink/regrowth, land vs lava and full inventory/partial insertion, Fortune/Silk Touch, boss and retaliation exceptions, Darkness removal/reapplication, unchanged other forms and native weakness. Existing shared affinity prototype uses incomplete legacy plural tag and does not verify player Dragon form; this is a technical integration gap. No runtime config, code, full assembly, boot, package or gameplay acceptance in this design PR. Canonical ledger #431.
