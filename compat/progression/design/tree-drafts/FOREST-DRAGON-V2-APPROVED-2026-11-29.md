# Forest Dragon v2 — owner-approved development targets

**2026-11-29 · Design only.** Successor to closed historical [#536](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/536); independent document from current dev/progression, not a replay of the stale stack. Shared foundation follows [Sea #831](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/831) and [Cave #871](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/871). Role: master of living magic, agricultural yield, nature/Fae sorcery, and owned woodland companions. Actual native Forest form required; Core and eligible single base Lich tree for Dracolich remain separate. Every paid rank costs one point.

## Shared Draconic Foundation — 50 points

| Skill | Ranks | Per rank | Maximum target |
|---|---:|---|---|
| Draconic Reservoir | 10 | +100% base eligible personal mana capacity | +1000%, 11× base |
| Draconic Potency | 10 | +20% base external personal spell potency | +200%, 3× base |
| Ancient Power | 10 | +20% base native offensive ability damage | +200%, 3× base |
| Draconic Vitality | 5 | +92 HP, growth gated | +460 HP; 500 intrinsic maximum adult HP |
| Draconic Scales | 5 | +2 armor | +10 armor |
| Draconic Claws | 5 | +2 natural melee damage | +10 damage |
| Draconic Talons | 5 | +2 native axe-specialty harvesting speed | +10 speed |

Vitality rank I–V growth gates 10/25/40/50/60; effective rank is min(purchased, eligible). Suppress excess ranks when shrinking, reactivate on regrowth; no refund, repurchase or healing exploit. Native maximum growth adult baseline 40 HP per exact-version source, installed binary and caps remain unverified. Talons applies to #minecraft:mineable/axe through native harvesting; no tier bypass.

## Verdant Physiology & Fellowship — 20 points

| Skill | Ranks | Per rank | Maximum target |
|---|---:|---|---|
| Green Recovery | 5 | +0.4 HP/s on #dragonsurvival:is_grassy or direct daylight (sunlight level ≥10) | +2 HP/s, including combat |
| Living Bark | 5 | +5 percentage points physical DR on #dragonsurvival:speeds_up_forest_dragon | 25% remaining eligible physical damage |
| Woodland Accord | 5 | +20% eligible owned companion base max HP | +100% |
| Fae Champion | 5 | +20% eligible owned companion base attack damage | +100% |

Owner expanded companion scope to include critters as well as Fae. Canonical union #tyr_progression:fae OR #tyr_progression:beast, with genuine player ownership and authoritative provider identity. Both tags matching is one bonus. Noncombat companions receive health, no new attacks. Include actual owned critters (e.g. squirrels) through existing taxonomy, audit exact registry membership/owner APIs; no blanket wild or nearby mobs, other players' pets, hostile bosses, machine output, autonomous production, summoning capacity or forced taming. Preserve normal behavior; apply/remove modifiers with eligibility and ownership changes, no free healing loop. Additive against eligible native base; Feywild Atlas Tree Ent default 120 HP/12 damage gives illustrative 240/24 before other modifiers. Not a runtime claim.

## Nature & Fae Sorcery — 20 points

| Skill | Ranks | Per rank | Maximum target |
|---|---:|---|---|
| Verdant Sorcery | 10 | +10% base external Nature-classified personal spell potency | +100% |
| Fey Conduit | 10 | +10% base external Fae-classified personal spell potency | +100% |

Additive with Draconic Potency: 4× specialized base before gear/Core; dual classifications count once. Source-specific effects, not blanket mod namespace, machines or autonomous production. Native Ancient Power separate, no recursive amplification. No additional mana recovery, cost reduction or magic cooldown reduction.

## Nature's Bounty — 10 points

| Skill | Ranks | Per rank | Maximum target |
|---|---:|---|---|
| Nature's Bounty | 10 | +50% harvested agricultural produce AND +1 effective Looting level | +500% produce (6× normal yield), +10 Looting |

Owner explicitly retained the FULL original agricultural yield rather than reduced +10%/rank proposal, alongside universal Looting (not animal-only). Apply crop multiplier to legitimate personally harvested mature crops/fruit-bearing plants after ordinary loot/Fortune computation, including supported right-click harvests. Fractional extra units probabilistically rounded; multiply ordinary produce, not unrelated rare drops, XP or separately dropped seeds; produce that is also planting material (carrot/potato) remains eligible. No repeated processing, machine output or claim bypass. Looting adds to eligible player-attributed kills through normal Looting-sensitive loot evaluation, stacks with compatible existing enchantments; not forced drops, extra kills, boss/quest gate bypass or unconditional multiplication. Exact modded crop classification, loot context and installed cap/provider behavior require verification.

## Free challenge entitlements — zero points

| Skill | Challenge | Effect |
|---|---|---|
| Fae Communion | Personally defeat any one of feywild:oberon, feywild:titania, feywild:ashen_lord, feywild:mab as Forest Dragon | Neutrality with #tyr_progression:fae; shared affinity exceptions |
| Shepherd's Blessing | Personally complete 50 successful animal breeding events as Forest Dragon | Half normal subsequent cooldown of actual parents and half newborn remaining maturation time |
| Bramble Breath | Personally defeat ars_nouveau:wilden_boss as Forest Dragon | Native Forest Breath damage applies Slowness II for 60 ticks; refresh not stack |

Fae Communion uses shared canonical boss/story/forced-encounter and commanded defender exceptions, 600-tick retaliation after attributed attack; no general Beast neutrality or wild taming. Shepherd's Blessing counts one successful breeding event, not two parents; apply once to actual pair and offspring, no additional baby, unchanged food. Bramble Breath requires native ability and true damage attribution; no independent Poison/Drain tick trigger, no extra keybind. Preserve native target rules and Stress blocking.

## Native and shared boundaries

Retain native Forest Breath (damage and chance of Drain), Spike, Hunter, Sun Breath (bonemeal and terrain conversion), Inspiration, Forest Magic, Forest Athletics, Light in Darkness, Cliffhanger, Forest Immunity, Claws and Teeth, Forest Wings, Forest Spin. Preserve native darkness Stress weakness, curse/blessing, native diet #444, native growth/skill unlocks, no new resource wallet or MXP multiplier. Native immunity is cactus/berry bush/native Drain/Forest Breath damage, not generalized fall or poison immunity. Source [Dragon Survival 2.0.74](https://github.com/DragonSurvivalTeam/DragonSurvival/tree/658c63608adc0194c9c9516804ecd66c1fd10112); [Feywild Atlas](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/blob/test/full-integration/docs/mod-capabilities/mods/feywild.md); [Fae taxonomy](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/blob/dev/progression/compat/progression/src/main/resources/data/tyr_progression/tags/entity_type/fae.json); [shared affinity policy](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/blob/dev/progression/docs/hunter/AFFINITY-POLICY-MAP-v0.csv).

## Acceptance and handoff

14 paid skills, 100 ranks (50+20+20+10); three zero-point challenge entitlements. All owner decisions in the enumerated scope settled. Design-only; provider/registry mapping, combat ownership, loot routing, maturity classification, cap and native growth/ability verification remain technical work. Test overlap tags, summoned/tamed critters and Fae, ownership changes, noncombat companions, species changes, legal crop/breeding receipts, separate seed/rare drops, Looting stacks on animal and nonanimal kills, no duplicate loot, neutral retaliation and exclusions, genuine boss kills, native Stress and shrink/regrowth. Shared engine writer owns generic reusable handlers; no bespoke executable code on this branch. No build or gameplay acceptance claimed. Canonical ledger #431.
