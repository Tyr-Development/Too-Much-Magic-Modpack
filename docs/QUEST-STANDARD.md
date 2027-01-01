# Too Much Magic quest standard

**Someone new to modded Minecraft can choose a goal, reach it, recognize success and recover from a mistake using only the questbook, EMI and the in-game help the quests point to.** A returning player can find the same lesson again. The player should know what they earned and why it matters.

Apply this standard to every chapter, including existing content under review. Use it for writing, revision, review and acceptance alongside the [quest author’s technical references](roles/quest-author.md). A small correction can ship on its own. Describe its scope and leave the rest of the chapter unrated or partial until reviewed. Use the [review table](#6-review-the-route-and-preserve-existing-players) to record what a beginner could actually finish. Passing validation or finishing an Atlas profile establishes only part of that evidence.

## 1. Start with the player's goal

List the things a player can **do** with the installed content before looking at the quest list. Compare that inventory with the chapter, the other chapters it relies on, the current pack changes and the native guide. Starting from existing nodes alone hides missing branches.

| Chapter purpose | What a player must be able to do |
| --- | --- |
| Welcome, reference, controls | Find the feature, try it from the stated starting state, tell whether it worked, and undo or change it where relevant. Show how to switch guides and find a rebound key. Preserve independent tutorial skips and explain their consequences. |
| Magic, industry, crafting, activities | Go from first materials through a working example, all substantive tiers, specialist uses, operation, upgrades and the defining endpoint. Include automation, maintenance, installed add-ons and real pack integrations where applicable. |
| Paths, professions, choices | Check eligibility, understand costs, exclusions and reversibility **before** committing, perform the initiation, verify it and find the next unlock. Distinguish a preview from enrollment. |
| Travel, encounters, dimensions | Locate and reach the first destination solo where supported, prepare, activate, survive, recognize the result, recover and get home. Explain first access before relying on a return portal or a trophy from that destination. |
| Collections, bounties, sales and challenges | Define qualifying variants, exclusions, totals, team scope, consumption, repeatability, claim rights and the actual finish. Explain a representative way to get each kind of target. Keep approved parallel thresholds and alternate routes intact. |

Use all applicable rows in a mixed chapter. Give each distinct capability a route, a precise link to its existing lesson, or an explicit gap. Cite evidence for exclusions such as disabled, absent or unfinished content. Teach a representative choice and how to find the others when the procedure is shared. No quota of quests, items or advancements substitutes for coverage.

## 2. Trace the first usable route

- **Check the pack first.** Record the source revision or installed build, relevant mod pins, and the recipes, tags, config, scripts, guide entries or code that establish behavior. Reconcile the Atlas with overrides, add-ons, recipe visibility and actual defaults. Distinguish packaged data from observed behavior. Track a broken mechanic separately. Never change gameplay to make the prose true.
- **Trace backwards from each result.** Find the first obtainable input, tool, location, permission and personal discovery. Then walk forward with only what the player has so far. Check every intermediate conversion, consumed component, upgrade and replacement. For rare drops or random processing, say where and when to try, how to get another attempt and which results are guaranteed. A later shortcut that needs the target material belongs after the first route.
- **Draw truthful connections.** Show a recognizable start, a main route and branches at the earliest usable stage. Give each branch a useful finish. Connect lessons to a hub or chain. Use navigable links for suggestions, alternatives and cross-chapter handoffs. Name the destination chapter and lesson, what to bring and when to return. Check both ends after an edit. Reserve prerequisites for genuine dependencies. Preserve browsing and avoid forcing an unrelated specialty. Never duplicate a claim to make a link.
- **Separate jobs.** Keep one useful result per lesson. Split when the needed setup, operation, failure mode or proof changes. A machine, a weather service and a travel ritual deserve separate instructions. Keep short steps together when the player can perform and verify them in one sitting.
- **Make the map readable.** Use short recognizable titles, objective-specific icons, visible branch and endpoint cues, and chapter-specific landmarks. Check connections, clipping, contrast and tooltips at ordinary and reduced zoom. Provide a text route for instructions shown in diagrams or colors.

## 3. Write the lesson the player actually needs

Answer these questions in the player's order. Use only the detail the action needs. Keep author notes, raw IDs, release checks and QA language out of the questbook.

1. **Why now?** Give the player a reason to care, what this enables and who benefits. Carry the guardian goddess’s voice through a small story with a payoff. Leave room for players who took another route. Her wit belongs beside useful advice. Give costly choices their proper weight.
2. **What do I need?** Use the names visible on tooltips, in EMI and in the current guide. Translate tags into at least one obtainable example. Distinguish similar items, tools, input forms and outputs. State quantities where miscounting wastes a trip, and what gets spent, kept or returned.
3. **Where do I look?** Teach how to obtain, open and navigate the guide early. Name the page or EMI recipe/category for complex work. Explain what reveals a hidden entry, whose discovery counts and where to check it. Give the missing procedure when the viewer lacks it. Flag a missing or broken recipe separately. A locked page cannot be the only explanation of its own unlock.
4. **What do I do?** Give the order, hand, click or sneak action, facing, distance, layer, timing, environmental condition and starting settings that affect this result. Separate a preview's floor from placed components. For automation, trace one input through filters, power or fuel, endpoints and output space before scaling up.
5. **How do I know?** Name the visible change, expected output and any normal wait. Show the likeliest failure, how to distinguish it from progress and the smallest safe correction. Warn before a sacrifice, irreversible choice, lost overflow or hazardous experiment. Explain how to stop or reset it.
6. **What next?** State exactly what earns credit when it differs from the exercise. Point to the next useful action, including where to use the gift or save a scarce component. Explain tradeoffs before the player picks a reward.

## 4. Match credit to the achievement

For each objective, ask what would give a false positive. Check the exact task types supported by the pinned FTB Quests version. Prefer the strongest faithful evidence, especially at first successes, tier changes and branch endings.

| Intended achievement | Evidence and boundary |
| --- | --- |
| Craft, discover, enter, defeat, upgrade or complete | Prefer a matching native advancement, event or supported task. Inspect the actual criteria, required combinations, parent conditions, alternatives and trigger timing. Use the advancement ID where an advancement is required. Confirm that it can be earned in this pack. |
| Acquire or submit | Check the correct item, count and relevant components. Possession proves acquisition only. Keep items unless an approved transaction explicitly spends them. A named, bound, filled or linked state needs evidence for that state. |
| Read, choose or demonstrate behavior with no faithful detector | A manual acknowledgment is valid for a real decision, useful reference or explicit experiment. Give a concrete observation or question and say when to tick. For an operation, record the best available detector and what it misses. Split a detectable milestone from a manual test when both matter. |

Review every run of checkmarks and every manual branch ending individually. Reject a checkmark used for convenience where a faithful check exists. Reject an automatic task that can pass before the promised result. Never turn an optional route into the only accepted one to simplify detection. If a task can only prove a prerequisite, label that honestly and still teach the operation. Check both sides of a team boundary. A shared quest can finish while a teammate still needs a personal discovery.

## 5. Give the player something worth claiming

Apply **both** tests to each grant and choice, including secondary stacks.

- **Eligibility.** Follow the [current gift rules](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/blob/test/full-integration/docs/QUEST-DESIGN-RULES.md) and [recorded allowances](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/blob/test/full-integration/manifest/quest_gifts.json). Preserve positive XP, useful fixed gifts by default, approved exceptions, claim rights and protected gates. For fixed items, show the exact provider family, a verified ingredient of this objective or a direct dependency successor, or an approved allowance. Check the actual recipe and tag where relevant. Use the actual dependency graph to find the next objective. Check count, earliest claim and repeatability. Check all item tasks, alternatives, tags and discovery criteria across the book, including combinations a team can pool. Prevent accidental unlocks, duplicate payouts and shortcuts.
- **Usefulness.** Finish the sentence “With this gift I can now …” Prefer a newly useful operating supply, a costly step saved at the right time, a meaningful choice or a keepsake with a specific payoff. Check whether the player has already mass-produced it. Review the sequence with names and quantities visible, including neighboring branches. Different colors of the same filler count as repetition. Repeated supplies need real recurring demand. A major achievement deserves a proportionate gift even when the gift is inexpensive.

A valid provider alone cannot pass the second test. Look across the installed family and approved inputs. If no safe meaningful gift fits, record the gap and proposed resolution without inventing an exception or making a useful lesson depend on filler.

## 6. Review the route and preserve existing players

Use the existing Atlas, authoring records and PR or issue for evidence. Link existing work instead of copying it. For a chapter review, include the actual counts of manual, item and other tasks, branch endings and their proof, and repeated gift families. Use the counts to find weak spots. Inspect the individual lessons even when the totals look good.

**Record one row per goal or distinct branch** when equivalent evidence is missing. Include the revision, reviewer and scope once above the table. This example shows a route that fails review.

| Goal and quest IDs | First access and dependencies | Action, source and reference | Success, failure and recovery | Credit and false positive | Gift and use now | Evidence, gap and owner |
| --- | --- | --- | --- | --- | --- | --- |
| First spirit delivery · `544D7C0E0300000D` and `544D8C1803000010` | Foliot, two linked chests | Set the whitelist using the Transporter entry in the Dictionary of Spirits | Two ingots arrive. If idle, check filters and chest faces | A summon alone fails. Observe delivery, then test a full chest | One comparator for the next fullness test in Storage & Logistics | [#1190](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/1190#issuecomment-8289165549) · quest writer to add the missing filter step and verify both lessons |

1. **Offline review (A).** Walk each route with no author knowledge. Record the first unanswered question. Inspect the actual player text, arrows, links, tasks and gifts against the evidence. Test a near miss as well as the intended success. Check that claiming every available reward cannot solve the next milestone for free. Preserve prior accepted exceptions.
2. **Source verification (A).** For implementation, edit the owning sources. Follow the [current authoring and validation procedure](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/blob/test/full-integration/docs/QUEST-RECOVERY-820.md) and dedicated generators. Compare regenerated SNBT, localization, layout, links, identities and packaged inputs. Run applicable validators and regression tests. Verify repeatable generation. Keep quest, task and reward IDs and earned claims stable. Document and test intentional migrations. Reusing an ID alone cannot guarantee correct progress after a task changes type.
3. **In-game evidence.** Follow [TMM QA policy](QA-POLICY.md). Use verified command checks (B) where useful. On an authorized build, have a fresh player follow the route without coaching (C), including a failure and recovery. Check the rendered map and referenced pages. For changes to progress or rewards, also check a copied progressed save, prior completion and prior claims, out-of-order discovery, and teammates with different personal unlocks. Check that a prior native unlock counts where intended. An old tick must neither confer a native unlock nor pay again. Verify claim limits for each eligible player under the intended sharing rules. Preserve valid evidence for unchanged behavior.

**Report the actual boundary.** A missing route, misleading instruction, unearned completion, unjustified manual milestone, unsafe or filler gift, or unusable map fails the affected goal. Record the quest, expected result, evidence, owner and next action in the existing ledger. Report gaps as partial. Distinguish reviewed source, integrated content, the installed build and client acceptance. Only mark a whole chapter accepted when every supported goal is accounted for and the applicable checks pass. A narrow fix can proceed independently. This standard grants no build, release or gameplay authority.

## Worked review cases

Use these cases to check a review. Recheck the mechanics against the selected pack when revising a chapter.

### [Occultism](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/1190#issuecomment-8289165549)

- A new player who can summon a Crusher still needs the distinction between summoning, possession and binding. Show the light gray and lime chalk pages that unlock the Djinni diagram. Teach Nether Iesnium with Otherworld Goggles, netherrack attunement and an Infused Pickaxe before offering the True Sight Staff, which already costs an Iesnium Pickaxe.
- **Example lesson after linking two chests.** “My courier has been standing there all morning. I forgot to tell him what he could carry. Put the book away and sneak-right-click your Transporter with an empty hand. Add iron ingots and sand to the whitelist. Put two iron ingots in Mine. When both arrive in Works, open Storage & Logistics → One Stack, One Destination to try eight blocks of sand. If nothing moves, check the filter first, then the chest faces and space in Works.” Use the summon advancement for summoning. Keep the delivery test separate.
- Require a real capacity increase from the first working storage upgrade. Tier 0 adds none. Point Tier 1 at the matrix within five blocks with clear sight. Teach each miner upgrade. Tell players to obtain the rare Mining Dimension Core Piece from the Marid before spending the miner in the Eldritch ritual. Distinguish that piece from the later random Eldritch Logic Core. Link its use in other chapters. Two more starter seeds fail the gift test at this stage. They could fuel a Dimensional Battlefield lesson.

### [Pastel](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/1190#issuecomment-8288944027)

- Pick a first recipe the player can see and use before earning the first-craft advancement. Show the player how to place the pedestal, supply powder, activate the craft and check the result. In [Pastel 1.1.5.5](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/1190#issuecomment-8289039545), `pastel:craft_using_pedestal` is the advancement and `pastel:crafted_with_pedestal` is its trigger. Owning a brush and pedestal must fail a first-craft test. Follow the Shimmerstone reveal and show how a teammate can earn it.
- Trace the three shard discoveries, CMY structure, shrine conditions for Onyx, first safe Deeper Down trip and return, Moonstone upgrades, clues, locket and compass through arrival at the Forsaken Cathedral. Give a usable route to each clue. The Forgotten City is required and counts toward five of eight. Preserve the player's choice of the other four. Check `pastel:endgame/finish_progression` for arrival after opening the compass. The compass alone fails.
- Review the rewards together. Ten pigment grants can pass a provider check while failing to support ten different lessons. Two lamps to mark the landing and the way home have a clear use. Apply that same test to each new station, discovery and finale.

### Tutorial skips and hunting bounties

- A player deliberately ending the tutorial may tick that choice after reading the warning. Keep both immediate skips independent. Requiring an earlier craft would defeat the choice.
- For a cumulative zombie bounty, let two teammates supply four kills and one kill. At five, the first threshold should complete for the team. Each eligible player gets one claim. The next threshold should already show five of ten. A second claim, a reset to zero or credit from an unrelated mob fails the test.
