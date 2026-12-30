# Gateway rewards and effort · #1219

**Source review after #1231.** The six caster payouts add substantial supplies. For five of them the final ink count is **1.67 times** the native six-kill average, while the final scroll count is **half** the native count. The three blank runestones and chance of Legendary ink are the main new resources. The other eight ordinary combat routes still give only XP on completion. Of those, Cursed Armor Stand has the weakest table return. The three live-specimen routes and two rabbit challenges have different goals. Preserve those contracts when tuning.

**Scope.** All 19 pack-authored files are under `kubejs/data/tmm/gateways`. Seven additional definitions in Gateways 5.1.0 and five in Apotheosis 8.9.0 are provider content. As reference points the native five-wave Blaze and Slime gates each pay 75 entity rolls, Enderman pays 100, and four-wave Overworldian Nights pays 10 table rolls. Copying those counts into a six-enemy caster fight would expose rare native loot at a markedly different rate.

## Reproduce the comparison

From the pack root, supply the official Minecraft 1.21.1 client and the three unmodified JARs named by the Gateways, Iron’s and Ars Packwiz pins. The [calculator](../../scripts/audit_gateway_rewards.py) verifies hashes, reads each authored encounter and prints one JSON line per route. It never starts Minecraft or changes the pack.

```sh
python scripts/audit_gateway_rewards.py --jars /path/to/mods --client /path/to/1.21.1.jar
python -m unittest discover -s tests -p test_gateway_reward_audit.py
python scripts/validate_b19_gateways.py
python scripts/verify_parchment_acquisition.py
```

**Reading the tables.** Triples are expected whole-run item counts at effective Looting 0 / III / VIII with player credit. VIII is a high sensitivity case, not a cap or a promise of availability. The extra uncredited case removes player credit and Looting on wave kills. Keep completion separate. The model includes native entity loot pools, nested tables and authored rewards. Equipment, global modifiers, XP from kills, pet or reinforcement drops and spell selection failures require separate observations. No common coin value is assumed for a live creature, a scroll and a consumable.

The 17 [B19 routes](../../manifest/gateway_required_mobs.json) have three waves with setup times of 5 / 8 / 8 seconds at 20 TPS. Ordinary waves contain 1 / 2 / 3 enemies with a 50-second limit each unless noted. HP below is the sum of base health before armor, healing, extra spawns, spell damage or AI. Times are limits, not predicted kill times.

## Caster pilot

Five 60 HP variants use Iron’s `magic_items/good_ink` for 1–3 rolls per kill. Each six-kill run averages 12 ink, 6 scroll attempts and 24 / 33 / 48 arcane essence. The Necromancer has a separate table. The following rows cover all `tmm:mob_irons_` caster suffixes.

| Caster | Native distinction | Completion in addition to the bundle |
| --- | --- | --- |
| apothecarist | Nature scrolls | 40 XP |
| archevoker | Evocation scrolls, 3 evocation runes and 0.06 / 0.24 / 0.54 Evoker Spell Books | 40 XP and 2 parchment fragments |
| cryomancer | Ice scrolls | 40 XP and 1 fragment |
| cultist | Blood scrolls | 40 XP and 1 fragment |
| pyromancer | Fire scrolls | 40 XP and 1 fragment |
| necromancer | No ink, 1.5 / 2.4 / 3.9 unrestricted scroll attempts and 12 / 21 / 36 essence | 40 XP and 1 fragment |

**Effort.** The caster timers rise to 50 / 90 / 130 seconds. Against damage reduced normally by Resistance, the three waves require 1, 3.75 and 10 base bodies of damage respectively. That is 14.75 bodies across the run versus 6 without scaling. For a 60 HP caster the total is 885 effective HP, for a 25 HP Necromancer 368.75. The last wave alone requires about 4.62 or 1.92 sustained damage per second across all three targets. Measure real spell pressure, healing, simultaneous attacks and interruption on ordinary gear.

**Completion.** One wrapper rolls the [shared table](../../kubejs/data/tmm/loot_table/gateways/mob_caster_supplies.json) once and adds two school-filtered scroll rolls. Necromancer uses unrestricted rolls throughout. The shared table gives one unrestricted scroll roll, three blank runes and 16–24 ink. All six therefore attempt three scrolls. There is no extra #930 rune. The English tooltip states quantities. Verify the selected school, quality and usable spell components because Iron’s `RandomizeSpellFunction` can return an empty stack for an empty selection or the provider’s `none` sentinel.

| Ink | Common | Uncommon | Rare | Epic | Legendary |
| --- | ---: | ---: | ---: | ---: | ---: |
| Five standard casters, native mean | 3.51 | 5.85 | 1.76 | 0.88 | 0 |
| All six, completion mean | 11 | 5.6 | 2.4 | 0.8 | 0.2 |

Native weights are 12 / 20 / 6 / 3. Final weights are 55 / 28 / 12 / 4 / 1. Averaging `1 − 0.99^n` across the nine possible roll counts gives **18.18%** for at least one Legendary. More total ink does not imply more Epic ink. Before increasing loot, compare spell quality and actual utility, especially against the five native 0.25–0.85 quality ranges. Completion uses 0–1.

## Remaining ordinary routes

| Gateway suffix under `tmm:mob_` | Bodies and base HP | Native run means | Completion |
| --- | --- | --- | --- |
| irons_catacombs_zombie | 6 × 20 | Flesh 6 / 15 / 30 plus shared iron, carrot or potato pool 0.15 / 0.33 / 0.63 | 40 XP |
| irons_magehunter_vindicator | 6 × 24 | Emeralds 3 / 12 / 27. Sharpness V Magehunter is equipped, with no guaranteed weapon drop. | 40 XP |
| irons_cursed_armor_stand | 6 × 60 | No dedicated native table found. Its constructor also sets kill XP to zero. Verify equipment separately. | 40 XP |
| irons_ice_spider | 6 × 50 | Essence 60 / 78 / 108, string 21 / 30 / 45, icy fangs 2.4 / 3.6 / 5.1 | 40 XP |
| irons_citadel_keeper | 1 / 1 / 1 × 60, 70 s each | 3 cinder essence and 0.375 / 0.75 / 1.5 netherite scrap with player credit. Its own summoned flag suppresses loot when set. | 100 XP |
| ars_wilden_guardian | 6 × 25 | Spikes 6 / 15 / 30 | 40 XP |
| ars_wilden_hunter | 6 × 20 | Horns 6 / 15 / 30 | 40 XP |
| ars_wilden_stalker | 6 × 15 | Wings 6 / 15 / 30 | 40 XP |
| ars_drygmy | 6 Wilden Hunters × 20 | Horns 6 / 15 / 30 | 40 XP and 1 live Drygmy |
| ars_starbuncle | 6 zombies × 20 | Same base pools as Catacombs Zombie | 40 XP and 1 live Starbuncle |
| ars_whirlisprig | 6 skeletons × 20 | Arrows and bones each 6 / 15 / 30 | 40 XP and 1 live Whirlisprig |

Iron’s 3.16.4 `CatacombsZombie` and `MagehunterVindicator` pass vanilla zombie and vindicator types to the superclass. Record the actual spawned entity IDs and equipment. Ars Nouveau 5.14.0 Wilden tables give one material plus a 0–1 uniform draw multiplied by Looting and rounded. Thus one extra ordinary drop roll is small beside 30 materials at VIII. Keep the live wild rewards nonlethal and preserve the Chimera ritual. Avoid duplicating rare scrap, boss loot or spellbooks. The Keeper has no wave escalation beyond the existing single elite encounter.

## Protected rabbit runs

* **Caerbannog.** One `RabbitType:99` rabbit, 60 seconds. Native foot expectation is 0.10 / 0.19 / 0.34. Completion guarantees one foot and rolls 12 rabbit tables. With player credit on the simulated kills this gives **2.20 / 3.28 / 5.08** feet including the guarantee, plus 12 / 30 / 60 meat and 6 / 24 / 54 hides. Gateways uses the summoner’s attack context for these extra rolls and marks the synthetic entity `apoth.no_pinata`. Verify actual player credit, equipped Looting and curse bonuses independently.
* **Chaos Bunny.** Five waves of 5 / 10 / 20 / 40 / 80 at nominal 40 HP with Resistance II, then one nominal 1,000 HP boss. Wave limits are 120 / 150 / 180 / 240 / 360 / 360 seconds. The [boss script](../../kubejs/server_scripts/caerbannog_boss.js) attempts a 10% melee hit chance and 10% lethal retaliation after damaging bites. All six waves use the empty death table and tagged drop cancellation. **Only one trophy on completion.** Check XP and modded leakage separately. No new recipe or ordinary reward schedule for this challenge.

## Interaction checks for an authorized playtest

1. Gateways 5.1.0 `NormalGatewayEntity` separates wave rewards from final rewards. All 19 definitions have empty wave and failure rewards. Record loot on individual kills, then time out, abandon and finish separate attempts. Expect no final payout on failure and one payout per repeat success. Verify hover text and school filters, and keep #523 prices and advancement gates unchanged.
2. `Wave.spawnWaveEntity` writes `gateways.owner`, applies modifiers, fills HP, adds five ticks of strong spawn resistance and finalizes B19 mobs as `SPAWNER`. Check Resistance I and II after those five ticks. Gateways targets a real summoner and retries targeting. Test neutral caster variants, allied gear, the Cultist’s Blood spell power threshold and non-Gateway merchants independently. Priest stays excluded.
3. The proximity flag alone does not prevent automation. GateRules defaults `player_damage_only` to false. Compare a player, a helper or environmental kill, and an absent player. Check actual distance and the 200-tick absence timer. Player-required drops such as Keeper scrap and Necromancer scrolls can disappear without player credit. The custom chest bundle contains no Looting-dependent counts. Record effective level and exclude Scavenger, Knowledge of the Ages and loadout-specific bonuses from baseline runs.
4. Gateways substitutes zero for ordinary 8.5% equipment chances. Necromancer’s explicit 15% Tarnished Crown chance survives this substitution. Apotheosis 8.9.0 invaders require natural or chunk generation spawns. Its three skeleton-compatible elite definitions reject spawner spawns. A Keeper labelled elite in B19 is distinct from Apotheosis elite affixes.
5. Verify conditional global modifiers as separate cohorts. With Reliquary 2.0.87.1606 entity loot enabled, the zombie heart and skeleton rib pools each add 0.12 / 0.66 / 1.56 per relevant six credited kills. Enigmatic Legacy+ 1.1.2 checks the cursed attacker and special drops before adding rabbit feet, skeleton arrows, zombie slime balls or illager emeralds. Witchery 0.5.42 has Arthana-specific head rolls. These are outside the base means.
