# The seven-group questbook

By heatwaveqc, ChatGPT, and the Too Much Magic contributors.

December 30, 2026 · [Audit and decisions](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/820#issuecomment-8236164834) · [Owner contract](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/820#issuecomment-8236781874) · [Reward review](qa/quest-gifts-1190.md) · [Next run](qa/LIVE-TEST-INCLUSION-REGISTER.md)

D reassigned both chapters and the #1190 validator to this writer, including authoring and rollout past the Quest Studio hold. The source starts with the current integrated book. #821 supplies design history only. The standalone split and names for the home, food and fishing routes are editorial choices. The seven collection names retain their working titles.

## Where to start

| Group | Maps | Routes and scope |
|---|---:|---|
| Welcome! | 3 | Information covers darker nights, controls and starter claims. Tips separates TreeChop and Leaves Be Gone, adds CobbleGen, enchanting, brewing and Samurai equipment. [Paths and Transformations](mod-capabilities/mods/quest-paths-820.md) covers the 39 proposed topics in 49 lessons, including Core-only screens and the Monk trial. Reading grants no identity. |
| Progression | 3 | Vanilla goes through Netherite and the dragon, with a place to decline before entering the End. Graduation stays personal and independent. Basic retains all 16 sales. Advanced links infrastructure to actual workshops. |
| So Much Room For Activities! | 7 | Storage, Comfy Living, Farming & Gardening, Food & Cooking, Alcohol is Magic, Gone Fishing and Monster Hunting. [Field and kitchen research](mod-capabilities/mods/quest-lifestyle-820.md) covers the five Crispy lessons, Farm & Charm, Brewery, HerbalBrews, Friendship Garden and Crystalix. |
| Major Magic Mods | 23 | Includes the [Inkbound writing and return journey](mod-capabilities/mods/quest-explore-820.md). The CC computer practice remains in A Sufficiently Advanced Magic, distinct from the Draconic workshop. |
| Substantial Magic | 18 | Existing schools and companion guides keep their progress. Companion map expansions remain design references, with Newbie access still due in live review. |
| Dimensions and Exploration | 14 | Dungeons & Ruins, ten Gateway lessons and existing dimension and encounter maps. Creature Feature, Born in Chaos, Graveyard and Mowzie encounters also appear on the hunting board. |
| Challenges | 7 | Six scoped starters and a journal. The checkmarks record the stated exercise. They award no full-pack completion. |

Commerce remains held. Travel and mining stay in Tips, Nether instruction in Vanilla and ruins, enchanting and alchemy in Tips with specialist references. No independent monster farm, Seven Curses, Newbie Draconium, Against All Odds, Nether or duplicate transformation guides. Do not restore the old roadmap as an additional claim. The floating starter cake and portal direction in #1226 still depend on that separate writer’s provider work. Reconcile its Information prose on this source.

The Samurai comparison follows the installed provider decisions in #1221 and the [QA roster](../manifest/next-qa-target.json). The Flowerary trial follows [the verified 1.1.1 intake](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/774#issuecomment-8236464421). These are optional comparative exercises without guessed registry targets, specific mutation ratios or enrollment promises. The TMM Drive folder contained neither Samurai JAR nor Flowerary at review. Verify their exact recipes, eligibility, growth and equipment in the next candidate.

## Migration and source review

Starting book at `5fc73bc80e5fb5bce46f610380e53af59d87cdf0` had 61 maps, 1,161 lessons and five groups. The revised book has 75 maps and 1,356 lessons. Of 195 added pages, 52 detect an item, 21 use native advancements, 25 use kill tasks and 97 are manual. A player may follow blue lines in any order. Native prerequisites still use arrows.

The saved Road chapter becomes Basic and retains its filename. Advanced inherits nine of the original 43 quests. Gone Fishing inherits the rod, catch and Aquaculture chain from Food & Fishing. The new quest namespace starts with `544DE`. The migration fixture compares the original 1,161 task payloads, prerequisite IDs and all receipt IDs by quest key across chapter moves. Existing folder names may differ from localized titles. Recheck a copy of a spent save before counting delivery as accepted.

Edit [the chapter manifest](../manifest/quest_chapters.json), [instructions](../manifest/quest_content.json), [resolved identities](../manifest/quest_content_resolved.json) and corresponding native chapter data together. Preserve the dedicated Ars, Friendship and Theurgy sources. Regenerate the localization, guide lines and layouts with `python scripts/rebuild_quest_ui.py`. Run `python scripts/validate_quests.py` and `python -m unittest discover -s tests -p 'test_quest*.py'` plus the getting-started and Tips tests. Review the Packwiz lock after regeneration.

## Hunting and claims

[Family research and open survival checks](mod-capabilities/mods/quest-families-820.md) · [Native tasks](../config/ftbquests/quests/chapters/monster_hunting.snbt) · [Entity tags](../kubejs/data/tmm/tags/entity_type/hunts)

FTB Quests 2101.1.39 reads `entityTypeTag` and a long `value`. Its kill task tests the tag first, then advances TeamData. Each family has five parallel thresholds. Sharing a team pools the kills. The existing Q Shop coins command targets the claiming player with `team_reward: false`. Native Bountiful boards are independent.

| Team result in each family | 5 | 10 | 20 | 50 | 100 | Every listed kind |
|---|---:|---:|---:|---:|---:|---:|
| Coins per member once | 10 | 20 | 40 | 100 | 200 | 250 |

Each family pays 620, up to 2,480 per player. Zombies, skeletons, spiders and creepers have 27, 19, 16 and 24 independent coverage boxes respectively. The three persistent Born in Chaos aliases share boxes with their ordinary forms. Twilight's Lich Minion is included. The follow-up survey confirmed natural spawns for Zombified Ratlin, Gumbeeper, Nucleeper and Botania’s default-enabled Manaseal Creeper. Test the exact server module settings before live acceptance. Two Goety hostile conversions add to tallies pending independent survival checks. Keep technical splits, pets and friendly summons out. Reconcile every eligible kind with the current registry and survival survey before claiming exhaustiveness. A hostile variant with an unknown route is a QA question. An unreachable mandatory box is a defect.

## Reward evidence

The [baseline by chapter](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/1190#issuecomment-8236473952) flagged 473 of 1,124 fixed stacks for proof or change. The final comparison changes 476 existing reward rows, including follow-up usefulness corrections. The 80 percent exclusivity target is retired. The [policy](../manifest/quest_gifts.json) names exact provider families, individual mixed-lesson allowances, reviewed item IDs and recipe witnesses. The report counts every fixed stack including the second Welcome gift and each authored bag option. Command entitlements, sales and purses keep independent checks.

- The provider map documents chapter ownership. Ars includes the named elemental, spell, control and glyph add-ons. ProjectE includes Expansion and Energy. Apotheosis includes Apothic Enchanting and Spawners. Artifacts teaches Relics too. The SWEM chapter includes its equestrian decor. Thaumaturge includes Additions. Botania includes ExtraBotany. No prefix matching.
- The historical [registry](registry/2026-11-29-2fb5d1cf/README.md) supports item and tag membership. Later Inkbound and Thaumaturge items use pinned model and provider evidence from #905 and #1130. Recipe proofs record Packwiz digests, original data paths and inspected inputs. Only native dependencies establish the next objective. Recheck after a provider, recipe, tag or script override. No lookup of every possible pack recipe at validation time is implied.
- Replication has seven owner-approved lesson gifts tied to exact quest IDs. Deepslate feeds the Orechid, slimeballs demonstrate two types of matter, sand supplies a second pattern, a lever tests redstone control, glow frames label tanks, hoppers feed separate collection chests and sea lanterns finish the street. Purple panes are a verified enclosure ingredient. Keep Replica Nuggets craftable and out of rewards. The filled tank shares an objective ID and remains ineligible.
- Iron Bands recur where manual ProjectE lessons cannot prove access to protected dust. Keep the #44 dust changes intact. The limited non-progression pools for Artifacts and Friendship leave recurring cooking and island materials. Do not substitute equipment, a bond or research unlocks. Scriptor's unobtainable Scrap and unused crystal were removed from gifts.
- Change allowances explicitly after review. Run `python scripts/validate_quests.py --write-gifts` to regenerate the chapter summary. A normal validation run rejects a stale report. Item existence, actual enabled ingredients, consumed effects, trade value and claim behavior still require the matched build.

## A-list survey for the next authorized run

Use a read-only copy of the next build’s registry warehouse. The command checks the full installed source against both capture and database metadata. Run from the root of that source and keep raw QA data in the evidence workspace.

```sh
python scripts/quest_survey.py "$REGISTRY_SQLITE" --build "$FULL_INSTALLED_SHA" > survey.json
```

Record build SHA, SQLite digest, capture timestamp, unknowns, changes and acceptance decisions in #274 and #820. Preserve each provider ID, qualifying event, survival route, variants counted together, exclusion reason, personal vs team credit and evidence. Inspect missing, extra and unregistered hunt entries. Diff the winning loot, tag, recipe and script layers. Resolve unknown payloads and unlisted providers. A candidate list alone cannot establish survival availability.

| Map | Starter evidence | Review before expanding |
|---|---|---|
| Master Angler | Fishy Business | Fishing loot, bait, rods, fluid and biome, catches vs purchases, species aliases |
| The Grand Feast | A Balanced Diet | Food components, drinks, placed servings, transformations, dietary locks and actual consumption |
| The Menagerie | Monster Hunter and Monsters Hunted | Living hostiles, conversion forms, friendly and technical exclusions, player credit |
| Boss Hunter | Wither kill | Tags, encounters, summons, phases, final blows and group witnesses |
| World Traveller | Adventuring Time | Reachable biomes, dimensions and duplicate or generated worlds |
| Treasure Hunter | Artifacts’ Amateur Archaeologist | Artifact and relic variants, acquisition vs discovery, loot and disabled gear |
| Too Much Magic | Voluntary journal and farewell | Reconcile six finite lists and personal receipts. Exclude exceptional feats and incompatible paths. |

Historical rehearsal only on `2fb5d1cf11fb7c6e2ccaec5824c36698888ef956`, SQLite SHA-256 `e4567509b4485080d858a6a602334303ec973526b653dab830d6540fe4087798`. The tool scanned 27,125 items and 2,129 entity IDs. It identified 2,683 food leads, 129 fish leads, 68 fishing tables, 87 boss tag leads, 217 biomes, 19 dimensions and 75 treasure leads. Review 85 unknown item component records and three loot codec gaps. These figures are historical search results, never player completion requirements.
