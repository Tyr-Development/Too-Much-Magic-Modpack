# Diamond equipment for #523

The [December 30 direction](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/523#issuecomment-8236365002) keeps seven visible offers and eight named alternatives per slot. The first four in each list preserve the November roster, including the [four Reactive replacements](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/523#issuecomment-7087204604). Use ordinary supported levels even if an optional configuration could raise the cap. The fifth through eighth choices add new combinations. One item per slot is vanilla-only. Only two have ordinary Mending.

## Activation with the next provider pin

The current 0.1.5-dev binary ignores this format. Keep these files outside the index until a verified Economy release contains [#51](https://github.com/Tyr-Development/Tyr-Economy/pull/51). In the same pin change move only `diamond_stock.json` to `config/tyr_economy/diamond_stock.json`, index it, and update the index digest. In `manifest/adventurer-shop-policy.json` retire the vanilla-only `allowed_enchant_namespace` field in favor of the catalog path. Keep the empty managed tab, ordinary iron, existing IDs and seven-day schedule. Removing the catalog restores standalone generation, so pair any rollback with the previous pin and policy.

Prices use the existing 2× standard and 4× premium appraisals. The standard band covers focused builds and significant drawbacks. Premium rewards combinations of sustained attack, salvage, defense or casting. Check the real preview and debit even on cursed items. There are no rolled affixes, spell components or Pastel unlocks here.

## Armor checks

The supported item tags include ordinary diamond pieces. Mana Boost and Mana Regen are passive Ars effects. Apothic Rebounding accepts chest and legs. Icy Thorns is chest-only and excludes ordinary Thorns. Life Mending spends healing and excludes Mending. Stable Footing helps airborne mining. Corail's four effects here use victim post-attack events with a chance per hit, including wolves only on head armor, reflection on chest armor and area attacks on boots. All four occur in the Tombstone enchantment table tag. Avoid Twilight Forest's special armor effects without ordinary acquisition evidence. No Primal Magick rune-only entries.

| Slot | Look for on the new alternatives |
| --- | --- |
| Helmet | Call of the Pack can summon wolves and retaliate. The Open Circuit combines capacity and refill. Lucky Break can grant a buff in a blast. The Bell Diver combines breath, reserve mana and summons. |
| Chest | The Bone Mirror couples reflection and Thorns with a durability cost. Last Rites trades healing for repairs with a chance of a buff. Furnace Heir supports sustained casting in fire. Countercharge pushes attackers away while enraging the wearer. |
| Legs | The Quiet Spell supports casting while sneaking. Duck and Cover pairs quiet movement with blast survival. Briar Patch punishes and pushes attackers. Field Medic alternates healing costs, beneficial effects and mana recovery. |
| Feet | Ankle Biters can damage nearby mobs. The Flying Quarry supports airborne mining and safe landings. Brimstone Courier protects soul-speed travel. Skipper's Luck helps a swimmer survive falls and ambushes. |

From the root run `python3 tests/test_diamond_presets.py` and `python3 scripts/audit_diamond_presets.py PATH_TO_1.21.1_CLIENT DIRECTORY_OF_PINNED_JARS`. The second command checks the original Mojang archive and five Packwiz digests, then checks 205 assignments and 558 directed pairs. Static checks and the historical registry cannot account for all live tag changes. Verify the provider preflight, preview, debit, purchased name and exact levels, all eight rotations, the empty-tab grace period, reconnect, restart, existing saves, negative controls and activation of each mechanic. Confirm a missing enchantment rejects only the managed equipment stock and logs the offending entry. Keep the existing #47 and #939 price follow-ups.

## Diamond swords, axes and pickaxes · #523

[Owner expansion](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/523#issuecomment-8236365002) builds on the [November names and effects](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/523#issuecomment-7087145061) and [Reactive exclusion](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/523#issuecomment-7087204604). The first four entries of each slot retain the earlier names and combinations. Vanilla levels now stop at ordinary registry maxima. Each of the 24 choices has three or four fixed enchantments. One choice per slot uses exclusively vanilla enchantments. Only Eternal Experience and Timber Dividend have ordinary Mending. Standard 2× favors specialized, reduced-level or risky tools. Premium 4× favors high-yield, defensive or sustained utility.

### Source checks

Matched 28 distinct enchantment IDs to the 273 runtime IDs in the [historical registry snapshot](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/blob/5fc73bc80e5fb5bce46f610380e53af59d87cdf0/docs/registry/2026-11-29-2fb5d1cf/indexes/capability/enchantment/0000.json). Checked 89 positive levels, supported item tags and active slots, and 246 ordered same-stack exclusivity checks against the definitions below. This is source evidence. Verify the loaded registry and actual purchases on the approved QA build.

* [Minecraft 1.21.1 data](https://github.com/misode/mcmeta/tree/1.21.1-data/data/minecraft) supplies vanilla enchantments and the item and exclusivity tags. Diamond swords and axes are sharp weapons and weapons. Axes and pickaxes support mining and mining loot. All three are durable. Use supported items for the finished stack. The primary item set for enchanting-table generation is narrower for some axe effects. Never combine damage families, Silk Touch and Fortune, Efficiency and Miner’s Fervor, Life Mending and Mending, or Frostbite and Fire Aspect.
* Checked installed Packwiz hashes for Apothic Enchanting 1.6.4, EvilCraft 1.2.103, Primal Magick 6.0.7 and Corail Tombstone 9.5.6. Read each JAR’s `data/<namespace>/enchantment` and corresponding item and enchantment tags. No pack-side override disabling these effects was found. Both Tombstone’s `enchantable/any_weapon` and Primal Magick’s `enchantable/melee` include `#minecraft:enchantable/weapon`. Enderlock belongs to the ordinary non-treasure set. Exclude Primal Magick’s rune-exclusive effects, Pastel’s advancement-bound recipes and unconfigured Reactive. No boss gear, affix rolls or additional stage flags are granted.
* Apothic’s `ApothEnchEvents` converts non-player drops to XP for Knowledge, rolls extra loot for Scavenger, spends incoming healing on Life Mending and caps Miner’s Fervor below instant break on appropriate blocks. `ChainsawTask` checks a real survival player and log column with nearby leaves. Boon specifically targets stone and deepslate ore replaceables.
* EvilCraft attacks can heal the wielder through Life Stealing. Breaking increases wear. `EnchantmentEffectComponentStopDamage.stopDamage` uses a threshold of maximum damage minus five for Unusing. Its attack and break handlers interrupt use near that threshold. Vengeance has post-attack and hit-block triggers. Test the spirit risk in combat and check ordinary chopping separately. A hit-block definition alone does not prove a proc on every block broken.
* Corail’s `SharedConfigTombstone.Enchantments` passes true defaults to its builder for the selected effects despite stale comments. The combat choices use native post-attack effects. `Helper.isSoulbound` and `DeathHandler` accept the actual Soulbound enchantment as well as the separate book-applied component. Return Ticket requires no extra component. Check a real death under normal grave rules. Keep-inventory or a death-prevention effect can mask it.

### Purchases to exercise

| Sword | Distinguishing behavior |
| --- | --- |
| Eternal Experience | XP replaces the drop haul and can pay for repairs. |
| Blood Price | Life Stealing and sweeping melee trade durability for health. |
| Spiteful Bargain | Scavenger and Looting increase harvest opportunities at the risk of spirits. |
| No Rest for the Wicked | Smite, ignition, pushback and loot for undead hunts. |
| First Frost | Cold crowd control and sweeping hits against arthropods. |
| Stillpoint | Enderlock suppresses teleportation during a looting hunt. |
| Salt in the Wound | Suppress healing, ignite the target and push it away. |
| Dawn Procession | Sanctified grants regeneration and targets inverted-healing enemies. Life Mending diverts healing into repairs. |

| Axe | Distinguishing behavior |
| --- | --- |
| Forester’s Folly | Fell a leafy tree and pay repair costs from healing. |
| Gore Collector | Scavenge and recover health on a weapon that wears faster. |
| Haunted Lumberjack | Fast Fortune harvesting with a Vengeance risk when used as a weapon. |
| Timber Dividend | Sustained Fortune harvesting with XP-funded repairs. |
| Rime Splitter | Frostbite controls targets between heavy axe strikes. |
| The Pale Tithe | Trade undead drops for XP through Smite and Knowledge. |
| Chopping Block | Apply Decrepitude for attrition against high-health enemies. |
| Boundary Stone | Clear timber and stop teleporting enemies with a melee hit. |

| Pickaxe | Distinguishing behavior |
| --- | --- |
| Less Vengeful Pickaxe | Conventional high-yield mining with Efficiency and Fortune. |
| Impatient Geologist | Fast sustained Fortune mining that spends healing instead of granting instant breaks. |
| Earth’s Rebate | Bonus ore chances on stone and deepslate with normal Efficiency and Fortune. |
| Safety Third | Silk harvesting wears the tool quickly. Unusing interrupts near breakage. |
| The Conservator | Miner’s Fervor with Silk Touch keeps samples intact without instant mining. |
| Borrowed Time | Near-break interruption and healing-funded recovery keep the tool in service. |
| Deep Shift | Combine Fervor with Boon to prospect while clearing stone, without Fortune or Efficiency. |
| Return Ticket | Soulbound protects the tool on death during deep Fortune runs. It does not protect the ore haul. |
