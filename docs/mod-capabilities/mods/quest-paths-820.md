# Paths and Transformations · evidence and handoff

The [#820 audit](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/820#issuecomment-8236164834) and `manifest/quest_drafts/paths_transformations.json` supply the 39 lesson topics. The existing Skills & Factions chapter retains its orientation and saved lessons. All 39 topics have a home. Nine further lessons cover the expanded roster, mechanics and Leap of Faith trial, for 49 entries including orientation. Every new lesson is optional reading. The checkmark records understanding and changes no identity, proficiency, rite, rank or native quest. Never require the player to cycle through mutually exclusive bodies.

## Source boundary

The pack’s `manifest/first-party-runtime.json` pins [Tyr Progression v0.1.12-dev](https://github.com/Tyr-Development/Tyr-Progression/tree/1244dfa787a74e84e70724884cce3da3dd52b7a1) with declared artifact SHA-256 `05ceb33b13b28f19b11325ba6042bb8e97f5804b9982f0028ceebbfe528cb39f`. The December 31 review updates the Wizard directory and Unlimited Monk rules. Verify rite behavior on the installed snapshot.

- [Path definitions](https://github.com/Tyr-Development/Tyr-Progression/tree/1244dfa787a74e84e70724884cce3da3dd52b7a1/src/main/resources/config/tyr_progression/paths) and [bundled data](https://github.com/Tyr-Development/Tyr-Progression/tree/1244dfa787a74e84e70724884cce3da3dd52b7a1/src/main/resources/data/tyr_progression/tyr_progression) supply the rite text, tiers and exact identity combinations. Check the shipped server for overrides.
- [Implementation](https://github.com/Tyr-Development/Tyr-Progression/tree/1244dfa787a74e84e70724884cce3da3dd52b7a1/src/main/java/io/github/heatwaveqc/tyr/progression) references below are relative to this package. See also [admission checks](https://github.com/Tyr-Development/Tyr-Progression/blob/1244dfa787a74e84e70724884cce3da3dd52b7a1/docs/PATH-ADMISSION-QA.md), [Hunter brewing](https://github.com/Tyr-Development/Tyr-Progression/blob/1244dfa787a74e84e70724884cce3da3dd52b7a1/docs/HUNTER-BREWING.md) and [Scholar pilot](https://github.com/Tyr-Development/Tyr-Progression/blob/1244dfa787a74e84e70724884cce3da3dd52b7a1/docs/SCHOLAR-PILOT.md).
- Pack overlays checked at `5fc73bc80e5fb5bce46f610380e53af59d87cdf0` include `defaultconfigs/dragonsurvival-server.toml`, `kubejs/server_scripts/dragon_diets.js`, `kubejs/data/tyr_progression/tyr_progression/paths/lich.json` and `kubejs/data/tyr_progression/tags/mob_effect/hunter_mutation_blacklist.json`. The new-world altar rule, pantry examples, shared Lich ranks and Flying exclusion depend on these settings.

## Ten common topics

The first seven reuse Read the Two Skill Systems, Open the Skill Interface, Understand Attributes, Experiment with Improvable Skills, Inspect Cooldown and Casting Perks, Plan for Practical Attribute Caps and Check Path Compatibility. The other three add Newbie and Normie, Earn and Invest MXP and Changing Your Path. Where Your Experience Goes remains the chapter index. Graduation remains in Information.

`client/ClientKeys`, `client/ProgressionScreen`, `client/ProfessionScreen` and `network/ProgressionMenuNetwork.RITES` distinguish joined trees from the read-only Wizard previews. Path Rites lists registered, unjoined specialists. A new graduate can preview 21. Check personal progress for Smith, Scholar, Monk and Rōnin without performing the rite. `core/MxpMath`, `core/ProgressionApi`, `command/ProgressionCommands` and `data/ExperienceEconomyConfig` distinguish earned points, purchases, respec, departure and native cure. The threshold of 1,000 credited MXP per point is the default.

## Twenty-one roster topics and three additional identities

The eight professions and sixteen transformations below match the declared sets in `combinations.json`. Dragon species share the Dragon Path. Both lich providers share the Lich Path. The last three rows extend the old draft. Java subdirectories for the rite handlers are under `runtime/paths/` unless indicated.

| Identity | Lesson and source finding |
|---|---|
| Classic Monk | The Monk Path. `runtime/Enrollment`, `monk.json` and cultivation practice define an unarmored, dry, empty-handed, clear Overworld horizon for 200 ticks. Face west at sunset or east at sunrise. Flurry uses six initially full-health hostiles and fists only. |
| Hunter | The Hunter Path. `hunter.json` requires Monster Hunter and drinking poison during Regeneration. Undead Studies counts 20 personal kills. Team hunts have separate objectives. |
| Bare Zerker | `martial/BareZerker`. Five unarmored, shieldless sword or axe kills in one spell-free night. Crouch and use blue dye in air before dawn. |
| Hearthkeeper | `domestic/Kitchen`. Make bread, mushroom stew and cake. Place the cake beside a lit campfire and crouch-ring a bell within eight blocks. Light a campfire after joining to designate the kitchen. |
| Beastfriend | `martial/Beastfriend`. Heal a bonded companion or travel 500 blocks together. Crouch-offer a poppy to that same animal. |
| Scholar | `domestic/Fieldwork`. Finish 15 personal excavations, earn Local Brewery and Enchanter, then place an original self-signed Thesis on an empty lectern. |
| Rōnin | `martial/Ronin`. Visit Bountiful in full iron or better, redeem ten distinct contracts using swords only and drink between turn-ins. Revisit in trial gear if the last redemption met a conflict. |
| Vampire | Becoming a Vampire links to A Guest Named Elle and Six Ranks by Night in Just Another Witchery Remake. Feeding, sunlight and native initiation stay there. |
| Werewolf | Becoming a Werewolf links to A Different Moon and The Huntsman’s Shape. Native altar and cure remain in the Witchery chapter. |
| Forbidden Magic lich | Lichdom: Forbidden Magic links to A Vessel With a Name. Keep the native phylactery instructions there. |
| Goety lich | Lichdom: Goety links to Your Soul Has an Address and An Agreement With Death for the Arca and transformation. `runtime/Enrollment.nativeChange` observes actual native entry for these four identities and Dragon. |
| Cave Dragon | Raw land meat and charred foods. `dragon.json` gives Mountain Bastion a native stone condition. |
| Forest Dragon | Fruit and vegetables, Green Recovery and fifty breeding events for Shepherd’s Blessing. |
| Sea Dragon | Seafood and sea plants, Sleek Form and the Elder Guardian challenge for Aquatic Communion. |
| Gilded | The Gilded Path. `gilded.json` plus the rite food tag specify full gold armor in the Nether and eating a golden carrot or golden apple. Ore practice excludes Silk Touch. |
| Dryad | `grove/Dryad`. Grow oak, birch and spruce. Offer a flower to a living tree at sunrise. |
| Sexy Demon | `sexy_demon.json`. Drink a Potion of Infestation in the Nether. Plan cover from rain and water. |
| Sapient Slime | `aberration/SlimePowers`. Treat Oozing at a cauldron with offhand slimeball and drink. After 20 common ranks absorb a wild slime with one environmental cue, moss, lava or wire. |
| Spawn | `spawn.toml`, `aberration/AberrationPaths` and `core/ProgressionApi`. Crouch-use echo shard at a Deep Dark catalyst under Darkness. A successful rite replaces Hunter. Anatomy develops through trials. |
| Hearth Fae | `grove/Hearth`. Cake beside a lit campfire with four nearby planted flowers, then use honey on the fire. |
| Pixie | `grove/Pixie`. Nighttime honey on flowering azalea consumes a feather and glowstone dust too. Pollination uses an empty hand. |
| Dwarf | `forge/Dwarf`. Crouch-offer a golden apple directly to the bedrock underfoot in the lowest five layers. Eating it misses the rite. |
| Smith | `forge/Smithing`. Ten personal crafts including hoe and anvil. Personally reforge the other eight pieces to Apotheosis Uncommon or better. Crouch-offer iron to an anvil. |
| Golem | `forge/ForgePaths` and `forge/Plating`. Remove armor and use an Embers Ancient Motive Core. Repair with held iron. Fitting needs 200 uninterrupted ticks and persists through death. |

## Eight advanced topics

- Multiclassing, Hybrid Forms and Greater Forms use exact sets from `combinations.json`, then the directed tests in `core/IdentityRules` and profession limits in `core/DedicatedHuman`. Golem, Monk and Hunter fail together despite their pairs. Dwarf, Golem and Smith pass the set check. Hunter precedes lichdom, Monk precedes Dragon, demon precedes Monk, and Sea precedes Spawn. Tinkerhellion adds Bare Zerker last. Fairy Queen adds Pixie last. A Gilded Archlich adds Scholar last. These examples illustrate order. They promise no extra powers, universal admission or new faction standing.
- Becoming a Dragon keeps the altar and species choice together. True Dragon follows `ascension/AscensionPaths` and `DragonProvider`. Check the original full adult body, native abilities, foundation and existing branches, then use one Elder Dragon Heart for each successful integration. Master the first pair before adding a third species and finish all pairs for True Dragon. A Monk needs 125 ranks before the first dragon form for this route.
- The Archlich and The Dracolich follow the pack Lich overlay. Both active lichdoms without a dragon open 100 more paid ranks in the same tree. A Dracolich keeps one lichdom. Slime Dracolich requires the matching species family. No promise about death priority, art or a free cure.
- Unlimited Monk uses `core/DedicatedHuman`, `monk.json` and cultivation data. A solo human Classic Monk can qualify. With Dedicated Human, the server whitelist defaults to Beastfriend, Hearthkeeper, Hunter, Scholar and Smith. A human can take one companion before or after mastery. To keep a pair, hold both as a Classic Monk before mastery. Turning off Dedicated Human suspends the companions without deleting ranks.

The other five additions are Dedicated Human, Comparative Magic, Hunter Brewing, Fitting and Repairs, and A Second Lineage. They cover decisions that need independent instructions. Comparative Magic counts five different successful providers after Marginalia III and Expanded Catalogue I. Hunter Brewing distinguishes bottling 250 mB from Iron’s cauldron and converting with Bio-Mutagen in the stand.

## Next live pass

1. Compare a returning player’s chapter, old claims and task state with a fresh Newbie. Read every optional branch without transforming. Check that the book opens cleanly at normal and small GUI scales and that route lines do not imply rite prerequisites.
2. After graduation inspect the available Wizard previews, rerun one failed and one successful rite and compare missing Smith work. Test the other player’s personal Hunter counter against a shared hunt. Verify the brew exclusion, diet tooltips and altar behavior on a fresh save.
3. On disposable profiles compare allowed and blocked orders, recover a blocked Rōnin, interrupt a fitting and check the single returned piece. Check native dormancy after a cure, the extra Archlich ranks, original-body evolution and Dedicated Human suspension after a relog. Record mismatches under #431 and #820 before granting live acceptance.
