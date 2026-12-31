# Bountiful contract implementation — #365

## Paired contract review · December 30, 2026 · #365 and #523

The [December ledger](../manifest/bountiful-paired-contracts.json) preserves the JSON data from
Mei's `TMM-Bounty-Ledger.html` against `dcc15ec018b749961a0ff32ee537e38601f2e96a`.
The proposed wages and quantities are offline design inputs. The indexed native v2 pilot at
`a7f0d202b1b2a6ea46699697a798bb4352baf067` still offers 24 physical coins for hunting.
Do not put higher fees into those proximity-based pools. Their independent worth matching
cannot guarantee the correct objective or settle a personal kill.

Run these read-only checks from the pack root with Python 3.12.

```sh
python3 scripts/compile_bountiful_contracts.py --paired report
python3 scripts/compile_bountiful_contracts.py --paired staples
python3 -m unittest discover -s tests -p 'test_bountiful*.py'
python3 scripts/build_bountiful_live_pilot.py --verify
python3 scripts/build_bountiful_live_pilot.py --current-economy --verify
```

The first command reports evidence and holds. The second prints the two-offer schema 1
fixture for Tyr Economy's optional `config/tyr_economy/bounties.json` reader. Both write
only to stdout. The fixture pairs eight zombies or six skeletons with 1,200 coins and
20 minutes. The checked-in Adventuring Gear tab charges 1,073 for the full iron suit,
sword and 64 arrows, leaving 127. No new pool, provider pin, quest, recipe, saved slip,
player balance or board state changes in this slice.

### What the model checks

- [Fixed terms and rotations](../scripts/bountiful_offers.py) use three decree sockets and 21
  visible places. The Inn starts with hunting, culinary and fishing. Reserve seven places
  per installed decree, cap hunting at seven, then fill gaps with distinct shipments. A
  player can always request another staple. The server round advances every 120 loaded
  seconds. Premium identity uses the player's ID, original posting round and offer ID,
  so a different board or a later redemption cannot change the claim. Persist this key
  in the native consumer. The offline model keeps no player state.
- The full simulated roster covers 128 species in 43 rounds. Local, field and dangerous
  lists contain 11, 86 and 29 species. Two distinct field choices appear each round.
  Seeded lists cycle without reshuffling at wraparound. Pass only verified, accessible
  hints to `board`. Empty route data leaves both staples. Prove two accessible local
  field routes for newcomers before enabling rotations. Check each player's access again
  before acceptance. Keep all 78 reserve species out.
- All 206 IDs occur in creature review r6 and the November 29 installed entity index.
  The November 18 census records all candidate egg and delivery item IDs. Egg names,
  capture eligibility and an actual survival route are separate checks. Supply the JSON
  payload from Economy's `TMM_CAPTURING_SNAPSHOT` log via `--capturing-snapshot` with
  `--paired report`. Reconcile the native canonical pair, effective deny list and held
  variants. Verify survival acquisition, hostility, ownership, transformations and a
  functioning spawner before offering that exact species by offhand egg or completed slip.
  Keep the egg. Use the measured repeat cycle without the search premium. A verified
  wild source can stand alone.
- The 59 lots include 55 ordinary candidates and four industrial **benchmarks**.
  Keep the existing repeatable fourth sales and their prerequisites. No duplicate Mining
  orders. Consolidation requires a separate owner decision and atomic removal of the old
  IV payments while retaining quest IDs, directions and the first three bonuses.
  All 228 ledger sale rows match the shop at review. Exclude the 1:1 Coin Exchange.
- For five coin offers and up to two materials per ordinary row, only consider useful,
  distinct approved items worth at least the displaced coin quote at 16 base EMC per coin.
  Show the exact item, count and opportunity cost. Otherwise keep the coins. The 24
  school and 13 form/class drafts remain held, including Occultism's locked rewards
  and signed applications. Paper plus bone conflicts with the werewolf application.
  Paper plus ectoplasm conflicts across Goety and Goety Lich. Resolve those overlaps and
  check loaded recipe conflicts before adding any drafts, including Salvage with rotten
  flesh, Farming with wheat, Mining with cobblestone and Forestry with an oak log.

### Pricing and remaining acceptance

Add `--snapshot DIR --expected-source-sha SHA --expected-denomination-multiplier N`
to `--paired report` for the same-invocation #47 export, including shop facts. Verify the
installed manifest and source label separately. The existing shop reader checks the
export and coin/penny scaling. Prices compare mapped goods to the same mapped coin.
The November 29 shop subset has stack evidence for 16 lots. The report leaves current
capacity and ingredient totals unknown until measured. Require the shipment to fit in
27 main slots, leaving the hotbar free for a slip and equipment. Check exact progress,
consume once on successful redemption and leave partial or remote stock alone.

The four ledger trials use assumed wall times. Apply the higher of 150% of lot EMC,
120% of the best repeatable payout for that lot, or costs plus 120% of outside net
income over the full cycle. Round up to whole coins. Combat fees use shared board
levels 0, 5, 15 and 25 at ×1, ×2, ×4 and ×8. Cover costs plus a 50% lead over the
best comparable delivery or outside rate and round up to tens. Ignore loot in pricing.
Publish fixed terms after measuring full production, handling, active time and competing
routes at comparable equipment stages. The hypothetical 60-emerald/minute order would
require 46,320 per 20-second slip. Measure the farm before considering a fee change.

Before rollout, verify the released Economy provider against Bountiful 8.0.0-beta.2
and Q Shop 1.8.5 on both sides. Keep old slips redeemable on their original terms,
retire old postings only at migration and preserve decree IDs and board reputation.
In a separately approved disposable build, check the following.

- Land the final exact-target hit with melee, bow, Ars or Iron's. Check manual area
  damage and attributed lingering damage. Exclude nearby players, passive farms, fake
  players, pets, autonomous casts and summons. Confirm one active personal combat
  assignment alongside deliveries. Preserve team family milestones and Rōnin redemptions.
- Test both finite Gateways plus an incorrect encounter. Require victory and a personal
  qualifying kill in the same instance. Keep normal loot. Pay the supplying contractor
  a single measured replacement allowance on victory, independent of reputation.
- Exercise expiry, rotation during a job, shared boards, repeat clicks, full inventories,
  wallet failure, reconnect, prior saves and two players. Check balance changes and
  that a failed hand-in preserves the redeemable slip and grants no vow progress.

## Historical owner policy — 2026-11-23 (#365/#523)

Pure material contracts deliberately target payout ≈150% of consumed EMC. Native v2 uses actual reward EMC and multiplies item objective unit worth by 1.5 × (1 + native global filler modifier), canceling that global modifier for the neutral-reputation delivery target without altering native entity/Gateway effort units. Reputation and integer rounding/min/max can vary realized returns; no no-positive-cycle gate. Hunting pays six physical coins in the current pilot; culinary and fishing offer both native coins and thematic items. Physical coins exchange 1:1 with Q Shop, so no custom transaction or command reward is required. Historical native_v1 remains only to reproduce the frozen donor; current review is `manifest/bountiful-current-economy-review.json`. Verify current generated files with `python scripts/build_bountiful_live_pilot.py --current-economy --verify`. Reprice once current same-build EMC census is available. No economic exploit suite; normal source and manual gameplay acceptance. The historical design notes below are superseded wherever they contradict this policy.

Writer: dedicated Bountiful integration workstream. Base dfe2e1625f42976007a7b443e4d2a159c0e2e367. Status: DRAFT, not source-ready for installation. No mod pins, shared runtime config, assembly, boot, or packaging changed.

## First implementation slice

- Candidate catalogue: six general livelihoods, 24 major pinned/target schools (one per school, Botania Revived replaces Botania), explicit held late game/utility and transformation/path candidates. The candidate list is not registry evidence: every item must be verified, and transformation entries must be reconciled against current authoritative provider/Progression code. Hunter, Monk and Gilded are path candidates, not asserted transformations. Dragon Survival is not in the examined packwiz tree; do not enable dragons from the desired roster alone.
- Native source schema inspected at upstream commit 4d8d3c5df7c08abad6b019e8e4c53be38c94faaf (1.21.x, properties beta.1, NOT proven beta.2). Decree objective/reward pool sets, canSpawn/canReveal/canWanderBuy; pool exact item delivery and entity kill, command reward and configurable mixing. Exact binary audit first. Source labels: https://github.com/ejektaflex/Bountiful/tree/4d8d3c5df7c08abad6b019e8e4c53be38c94faaf .
- Read-only targeted CI downloads two exact upstream candidates, verifies provider SHA512/SHA1 against actual bytes, inventories JAR metadata and default pools/decrees, recipes/loot/worldgen paths. No JARs uploaded or committed; report metadata only. Verify license discrepancy, required dependencies, cloth config and Kotlin for Forge 5.12.0 closure from report; pin only after review by integration writer.
- Compiler creates isolated native config files and localization from an audited/reviewed registry and effective EMC input. Requires reviewed thematic material settlement and matching candidate hash. Native pool alternatives select one reward and one objective; all item delivery / reward pairs checked for nonpositive EMC exchange. Entity kills use native attribution and a separately reviewed per-kill reward budget. No command/coin rewards or transformation pools yet; no claim to gameplay safety. No runtime output without reviewed inputs. This avoids inventing a coin-to-EMC exchange or trusting pre-mapping values.

## Outstanding implementation gates

1. Inspect exact beta.2 binary metadata and bundled resources, dependency closure and license, especially villager trade experience/board redemption regressions (#335/#336/#339 upstream). Verify config exclusion regex on exact code; migration must reject or remove stale local bounty pools/decrees via approved procedure, not silently leave them active.
2. Decide settlement after current economy review: the Quest Shop uses shared team accounts; command rewards must verify placeholder parsing, actual permission and exactly-once claim, not use arbitrary selectors. Thematic material rewards are primary (owner direction 2026-11-19); currency optional, not obligatory. Final quantities, kill budgets, access to school Decrees and board recipe remain to review. No progression-critical rewards. No direct payout from speculative EMC mapping.
3. Replace vanilla stand-in school objectives with verified mod-specific safe materials. Review every candidate against live registry, actual acquisition gates, canonical transformation and prey registry, and full final EMC export. Do not add unavailable schools or duplicate addon decrees.
4. Verify native kill attribution: upstream source increments all carried matching bounties, not necessarily canonical Hunter kills or ownership. Do not enable entity objectives before testing personal attribution, duplicate carried slips, summons, trap/pet handling, PvP and expired slips. Native decree selection is board-wide rather than a proven personal transformation gate; canSpawn/canReveal do not independently check player identity. Owner direction: gate decree acquisition, not every bounty. Do not link Hunter XP or build a custom tracker. See revised policy below.
5. After approved data/settlement and artifact audit, generate the runtime candidate, reconcile packwiz pins/index/manifest with designated integration writer; decide village board and player craft access independent of Inn; coordinate #236 position and localization collisions. Register live-test readiness only when all coherent.

## Quick versus gameplay checks

A/offline: targeted artifact CI and compiler fixture tests; verify all generated IDs, no default resources, reward allowlist, no positive-EMC barter, no held forms, source/packwiz hashes, dependency closure. B/in-game: verify exact debug commands against the pinned JAR before publishing command checklist; inspect loaded decree/pool registry on fresh and upgraded saves. C/gameplay: real item consumption, inventory overflow, simultaneous claim, dropped/copied/expired bounty, relog/death, two boards, multiple carried slips, team swap, villager interaction, village generation, craft and Inn board; pay only once per contract; no boss drop, initiation or ProjectE bypass. Full smoke NOT RUN — requires separate owner approval.

## Evidence

Release candidate https://modrinth.com/mod/bountiful/version/swTb6NU9 ; matching Kambrik candidate https://modrinth.com/mod/kambrik/version/rCSmCZpX . Upstream reports https://github.com/ejektaflex/Bountiful/issues/335 , https://github.com/ejektaflex/Bountiful/issues/336 , https://github.com/ejektaflex/Bountiful/issues/339 . Source-era docs https://kambrik.ejekta.io/mods/bountiful/latest/FileStructure . No binary equivalence assumed.

## Owner-directed refinement — 2026-11-19

- Native redemption remains at the board. BoardBlockEntity source queues objectives for nearby villagers to collect after completion, simulates trade XP and restocks their trades. The Villager Retaliation compatibility report concerns this secondary mechanic; Villager Retaliation is not present in the examined Tyr mod manifest. Keep native visits unless exact-pack testing finds a problem.
- Thematic reward pools first: Iron's ink/arcane essence, Ars essences, etc. Currency may be appropriate but is not mandatory. Candidate IDs drawn from the existing quest/economy files where identified; descriptive themes are not registry IDs. All tiers and exact quantities remain subject to normal gate and value review. Repeatable jobs are allowed to produce useful value through time/effort; a pure item hand-in should not create a material arbitrage by itself.
- Native entity kill objectives instead of a Hunter hook. The source counts matching entities for carried bounties. Test normal native behavior, including multiple carried slips; no attempt to impose the Hunter attribution mechanics or suppress intended parallel Hunter skill progression. Explicit allowlist, no PvP or boss kill pool by default. Per-kill EMC-equivalent payout budget is a balancing review input, not a new exchange rate.
- Transformation decree acquisition: disable canSpawn/canReveal/canWanderBuy; craft a specific decree as the eligible form. Source registers bountiful:decree_data with fields ids (set of strings) and rank (integer), and default decree recipe returns bountiful:decree. Candidate output component is {"bountiful:decree_data":{"ids":["tmm_vampire"],"rank":1}}; confirm exact beta.2 codec before generating recipes. Prefer a genuinely form-exclusive acquisition recipe; if normal ingredients can be traded, a player-aware acquisition check is needed for literal form-only creation. Do not add claim-time gates. A crafted decree can be placed on a shared board and other players can accept its contracts; transferability is an explicit implication of acquisition-only policy, not a verified bound-item restriction. No form activation or gated item reward. Keep forms ungenerated until exact acquisition method and roster verified; any executable state check belongs to designated Progression/transformations owner.
- Targeted audit run 44600177870 and Verify bootstrap, branch report and Newbie source/module checks passed at prior checkpoint 15a13888758d81a2c87433d3597c664a0734d3df. Exact metadata artifact exists; contents still need review before pins. No full boot or gameplay test.

## Reward corrections — owner 2026-11-19

- Botania: runes, plus Black Lotus for valuable contracts. No petals/fertilizer. Source-backed registry candidates from Botania Revived 2.0.2 commit 5f803227d484598da1f1093a91d5d7cf5cf9600d (generated item models); verify exact tiers/counts. No Gaia rewards.
- EvilCraft: replace dark gems with coagulated blood. EvilCraft 1.2.100 source aa8122019d5888381d40f30e6e4be5503abdd542 en_us distinguishes Condensed Blood (evilcraft:condensed_blood, chest-loot modifier) from Hardened Blood and Hardened Blood Shards; provisionally prefer Condensed Blood as the valuable loot item, confirm intended product before staging. Do not assume fluid equivalence.
- Astral Sorcery: blank constellation paper (astralsorcery:constellation_paper, verified in B20.1 trader evidence), **high-end only**, not aquamarine. Blank paper follows ordinary native canDiscover progression as documented in B20.1. Keep midgame rewards open. Need an explicit premium payout difficulty/rarity/reputation policy and exact native generator behavior before runtime generation; no assumed numeric settings.
- Hexerei: uncooked/unprocessed herbs and saplings only; exact candidates taken from a91395c0a933eb3bf6fbeecd89f30a0ea98248b2 item models, source is not byte-equivalent to 0.5.0.3. No wax, dried ingredients, finished potions or broom upgrades. Verify registry.
- No Theurgy decree. This does NOT remove Theurgy or alter its other integrations.

### Occultism review checkpoint

Current pinned-version profile (Occultism 1.227.0, source 990303ea95ba057791b7d407d6cac5151f66d799) identifies Foliot, Djinni, Afrit, Marid and eldritch tiers. Matching recipe sources show every ordinary binding-book tier uses purified ink + awakened feather + taboo book + color dye; purified ink is merely spirit-fire black dye, spirit-attuned gems are spirit-fire diamonds, and Otherworld Essence is spirit-fire Demon's Dream Essence. These are routine prep, not premium rewards. Red/Black chalk and Afrit Essence participate in Afrit access, and Afrit Essence also enters advanced storage stabilizers; higher Marid/eldritch materials and workers risk bypassing gated miner/Replication and ritual progression. Iesnium ingot is already an approved one-off premium trader item (B20.1), but repeatable bounty supply is a separate balance decision. Candidate low/mid reward: Spirit Attuned Gem; premium candidate: Iesnium Ingot, with repeatable output and gate audit. This checkpoint is superseded by the owner's locked reward selection below. No bound books, spirit workers or miners. Source: https://github.com/klikli-dev/occultism/tree/990303ea95ba057791b7d407d6cac5151f66d799/src/generated/resources/data/occultism/recipe ; see docs/mod-comprehension/mods/occultism.md and docs/B20-WANDERING-TRADER-MAGIC-STOCK.md.

### Occultism reward lock — owner 2026-11-19

The complete approved reward roster is skeleton skull (`minecraft:skeleton_skull`), wither skeleton skull (`minecraft:wither_skeleton_skull`), spirit attuned gem (`occultism:spirit_attuned_gem`), Afrit essence (`occultism:afrit_essence`), and Marid essence (`occultism:marid_essence`). All three mod item IDs are corroborated by generated item models in the pinned-version source 990303ea95ba057791b7d407d6cac5151f66d799. No chalk, Iesnium, additional rewards, workers or finished rituals. The owner explicitly approved the two essences despite their role in native tier progression; treat this as intentional alternative acquisition, not a reason to hold the decree. Quantities, relative difficulty, live registry and economy checks remain pending. Compiler now allows the Occultism family and rejects payout IDs outside its locked list even if a global review allowlist contains them. No runtime files generated yet.

## Balance first pass — DRAFT, not owner-approved final values

Native source at 4d8d3c5df7c08abad6b019e8e4c53be38c94faaf: BountyCreator chooses initial rewards, samples their amount, filters filler by forbids, selects a filler within 25% variance or closest fallback, rounds its amount UP and clamps to its configured range. Its target is reward worth × (1 + filler difficulty %) × getDiscount(rep). BoardBlockEntity clamps board reputation to -30..30; getDiscount for this interval = 1 - rep/75. Source is not a verified exact beta.2 binary; confirm before enabling. Native expiry is around 749 seconds plus filler worth × 0.35 × timeMult, and a board update defaults to 45 seconds. Do not infer cadence or timer based on rarity alone.

Proposed: one reward, one objective preferred (no decree mixing); use +75% filler difficulty so target delivery cost is 2.45× underlying reward worth at rep -30, 1.75× at 0, 1.05× at 30. Existing pure-item arbitrage guard remains; leveling a board makes trading materially more attractive. Reward worth = max(effective unit EMC, tier minimum effort budget / minimum payout count) / 16; delivery worth = effective item EMC / 16. The /16 is only Bountiful matching scale, not an EMC exchange rate; reduces oversized expiry durations. Kill worth = reviewed effort budget /16; native kill tracker and explicit kill allowlist, 3× time multiplier. Set proposed minimum effort by increasing rarity: 64/256/1024/4096/8192 EMC-equivalent per minimum reward bundle; native rarity weights retained, proposed initial reward rep thresholds -30/0/5/15/25. The lowest enabled tier always available at -30; a single-output premium decree has premium effort cost at all reputation and does not claim rarity alone makes that output infrequent. No empty rep-only board. Gold ingots and diamonds are proposed high-value delivery candidates for expensive schools, not new payout routes. General payment may use emerald items, not a new currency or direct Quest Shop credits; amounts are provisional.

Compiler optional profile native_v1 generates native variable quantity ranges from reviewed inputs, validates all reward/objective pairs at the worst eligible board reputation and excludes unaffordable pairs with native forbids. It rejects any reward without at least one eligible objective. Proof: maximum allowed objective count covers the largest payout × target ratio at its minimum eligible rep (at most 2.45); ceil rounding then covers the real target at each reputation and target ≥ reward EMC at the best reputation. No claim that this prevents every gameplay exploit (native generator/add-on compatibility, unknown final EMC, kill farms, component-bearing items, dropped/copied slips remain tests). The fixed compiler path remains for backwards fixture support. Tests enumerate every rep in -30..30 for synthetic inputs; test outcomes not yet observed. No actual balance review input, runtime config or packs generated. Bountiful final config must use the native profile only after review.

Candidate catalogue now includes per-decree balance_reward_draft and balance_objective_draft. Exact-ID candidates have proposed output quantities and rarity; missing reward IDs remain visibly empty rather than invented. All IDs and amounts must be reviewed; no separate new form/recipe/loot engineering in this balance pass. Source of proposed iron ink IDs: B20 trader integration. Occultism roster preserved exactly; Afrit and Marid are premium single-item rewards, with native material and kill objectives proposed. Black lotus and blank constellation paper epic. No Theurgy.

First test run on a6be11f found a syntax typo in the emitted config dictionary; corrected. Premium pair capacity uses the lowest reputation eligible for each reward rather than requiring rare rewards to be affordable at reputations where they cannot appear. New test run pending.

### Iron's ink completeness — owner direction

All five ink tiers are required potential rewards, including Common Ink. Upstream 1.21 ItemRegistry.java confirms common_ink, uncommon_ink, rare_ink, epic_ink and legendary_ink. Draft quantities respectively 2–4, 1–3, 1–2, 1 and 1, with matching native bounty rarity. Retain Arcane Essence (4–12) as an alternative. Final exact registry/effective EMC and obtainable objective coverage remain to verify.

## Board distribution and repeatable Gateways — owner 2026-11-19

Owner accepts earlier reward suggestions for first-pass design: remaining ten school and ten transformation reward themes are now in the catalogue. Exact IDs, quantities, charged-component schemas, final runtime allowlists and crafting remain open; no assertion that these themes are installed. Keep Hunter/Monk/Gilded class decisions distinct from transformation recipes.

- No natural Bountiful village boards: set board.villageGenFrequency=0 (source slider supports 0–32; jigsaw insertion passes this weight to Kambrik). Verify actual zero-weight suppression on fresh villages; existing boards are not automatically removed. Keep native recipe (oak planks ×4, oak logs ×2, paper ×2, diamond ×1). Inn starts with exactly one board and the ordinary general hunting decree tmm_hunting, display Hunter's Decree; this is an implementation assumption distinguishing it from a future class-locked Hunter decree. Coordinate the housing workstream for physical board placement and exact supported block entity/default decree component serialization. General board auto-seeding of ordinary decrees is left unchanged, as the owner forbids natural board generation, not native first-use decree assignment. Quest Shop board proposal: one bountiful:bountyboard for 5 existing team coins, subject to economy owner review; no shared shop file edit from this feature branch.
- Pinned Gateways 5.1.0; inspect upstream 1.21 commit 9f36319a0b8d003e4b9a14c8c2e971ac8f863a2f. GatewayEntity.completeGateway invokes FINISH_GATEWAY on nearby ServerPlayers (completion AABB inflated by 10 + leash range); NormalGatewayEntity.isCompleted requires last wave and undropped wave loot empty. FinishGatewayTrigger.Instance matches one gateway registry holder via field gateway. WaveEnd, Opened and Failed are separate; no credit from these. Native trigger supports repeats independent of advancement award. Bountiful 1.21.x source 4d8d3c5df7c08abad6b019e8e4c53be38c94faaf BountifulSharedApi.registerCriterionStuff subscribes to Kambrik criterion interception, parses Criterion.CODEC with trigger/content and conditions, tests predicate, advances carried bounty server-side and syncs client. NeoForge mod registers this. No separate permanent advancement or custom tracker required in source. Exact beta.2/Kambrik binary interception (including no advancement listener registered) remains to prove. Multiplayer native completion proximity, not strict hit/kill contribution; all nearby players with matching carried slips can credit; one clear may advance multiple slips as native behavior. Test nearby nonparticipant and spectators and decide if stricter personal combat gating is needed. Deliberate failure, wrong gate, incomplete waves, repeated same gate, carried/expired slips, relog/server restart test. Do not credit via spawned mob kills or trophy hand-in. 
- Compiler native_v1 supports reviewed finite gateway IDs as a fixed amount 1 native criteria objective, content gateways:finish_gateway, conditions {gateway: <exact ID>}, display name, timeMult 4. Candidate first batch from integration ce771cae0dc9853076bd468677267f7f88c58ae4: tmm:mob_ars_wilden_hunter, tmm:mob_irons_cultist, tmm:mob_irons_pyromancer (all gateways:normal, three waves). Hunting plus thematic Ars/Iron's schools. No Caerbannog/Chaos Bunny, endless gateways or special trophy/event gates until individual review. Proposed effort budgets 1024/1024/2048 are not native prices; final cost/loot/time analysis needed. All entries share trigger type/content, so native forbids cannot distinguish per-gateway conditions: conservatively exclude entire criterion group for any reward that cannot be afforded by even one member. No duplicate tracker. No actual runtime pool/config yet; new tests pending.

## Reward and objective census pass — 2026-11-19

Baseline for research `ce771cae0dc9853076bd468677267f7f88c58ae4`, installed-world November 18 historical census (not final next-build EMC). Source-backed item model IDs filled for six previously empty schools: Eidolon, Enchanted, Feywild, Hexcasting, Psi and Totemic. Ars base essence roster expanded to all seven. Exact-ID first pass for vampire ordinary bottles, werewolf raw meat, three dragon food pools and tentative Hunter/Monk/Gilded rewards; class-specific themes/quantities remain proposals, no change to class gates. All form families remain held from generation until acquisition policy and recipe implementation. The Hunter class-specific candidate is separate from the general Inn hunting decree. Goety actual charged state, Forbidden Magic Soul in a Bottle, composite form inheritance, Eternal Beef ingredients and extra forest preserves remain open. Source evidence recorded per family. No Eldritch spirit or boss loot selected.

Expanded thematic item deliveries and exact registered MONSTER entity candidate lists for all families, using `docs/hunter/runtime-entity-census.csv` at updated baseline. Explicit conservative selections; registry category is not actual spawn-source or boss proof. No automatic possesseds, servants, friendly mobs or unique bosses. Source identities and budget values remain draft, shared current mob registry reconciliation and runtime entity tests required. Expanded finite gateway candidate set to thirteen nonboss combat Gateways from B19 (three Ars Wilden, ten Iron's combat encounters); exclude three friendly-reward gates, elite Citadel Keeper and special bunny gates. Fixed one completion; keep native completion predicate. Native grouped criterion forbids may narrow eligible rewards until exact matching/live tests. Reward/objective ID overlap removed from draft delivery lists. Proposed mob effort values with 4–32 ordinary mob kills (upper bounds; drop/summon exploit review needed), material delivery range 4–256. Actual objective count depends on native generator.

The 7.4 MB item census is too large for direct connector read; added bounded historical extraction via `scripts/audit_bountiful_catalog.py` in targeted CI, with missing IDs and related candidate rows. No current EMC certified or gameplay boot. Use the report to finish remaining IDs and verify historical item coverage instead of guessing. New test result pending.

### Historical census reconciliation result

Targeted audit run [44629716563](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/actions/runs/44629716563) passed; all 198 distinct selected exact item IDs appeared in the November 18 census, with zero missing. Related-row extraction resolved Mahou's seven powdered catalysts, Roots old root/barks/uncharged Runic Focus, Scriptor `tome_tier1`–`tome_tier4`, JAWR `mutandis`, `mutandis_extremis`, `drop_of_luck`, ordinary Malum spirits, Totemic Buffalo Tooth, Forbidden Magic `soul_in_a_bottle`. All 24 schools now have exact-ID drafts. Spirit candidates omit Umbral and Eldritch pending gate review. Latest candidate set awaits a fresh targeted audit. Historical zero values are not permission to assign fabricated EMC or generate payouts until actual effective-map reconciliation; the current compiler requires positive reviewed EMC. Class-specific rewards remain proposals, not explicitly owner-approved quantities. No recipe/loot change.

Goety pinned-version source commit 7fdffc0b4f07aaa79d333ac1791444506b7d037f: `SoulJar.java` extends ReviveServantItem and can summon a Necromancer Servant; NOT a Soul Energy vessel. `TotemOfSouls.java` getFilledTotem uses ITotem.setSoulsamount/setMaxSoulAmount, custom data; Arca uses SEHelper player capability. Do not grant default empty totems, captured servants, or pretend charge is present. Proposed premium charged totem/direct native refill remains held until schema, capacity and legitimate Arca transfer/credit validated. Forbidden Magic Soul in a Bottle is a direct healing item; draft it for Forbidden Magic Lich, Archlich and Abomination; latter also has ordinary blood. Dracolich needs a provider/species-specific inheritance decision (hold rather than award arbitrary diet). Form acquisition proof still required for all form and class drafts. No change to runtime. Premium-only draft high-value delivery additions keep expected feasibility subject to effective EMC and bounded quantity check.

## Temporary easy decree crafting — owner direction 2026-11-19

All 6 general + 24 magic decree candidates have a unique two-ingredient shapeless recipe: 1 paper + 1 iconic reagent gives 1 named native Bountiful decree, rank 1. Ars uses Source Gem; Iron's uses Arcane Essence (the Arcane Cloth reagent). Scriptor uses ordinary ink sac rather than sacrificing a discovery tome or a whole Dictionary. All other school reagents are low/mid-tier mod items; no boss drop or late-tier key chosen. User approved simple temporary recipes; exact selections are author choices. Source DecreeData.kt (1.21.x 4d8d3c5...) uses ids Set<String>, rank Int; BountifulContent registers bountiful:decree_data. Candidate native 1.21.1 recipe result component is {"bountiful:decree_data":{"ids":["tmm_<family>"],"rank":1}}. Exact beta.2 codec, real crafting and tooltip still need test. Compiler opt-in review `decree_recipe_profile: test_paper_reagent_v1` emits a per-decree datapack recipe under kubejs/data/tmm/recipe/bountiful only when the corresponding reviewed pools/decree compile successfully; verifies registry membership, rejects duplicate reagents and unrecognized profile. No recipes for held transformations/classes because a public paper+tradeable ingredient would bypass the previously approved form-specific crafting gate. No new runtime files installed or pack build. Historical ingredient audit expanded; Bountiful output absent in older census expected because newly pinned. Final effective-map review and generated runtime config still required. Later replace this recipe pattern rather than expand it into final progression gates now.

## Form and class-specific test applications (2026-11-19)

PR [#382](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/382) adds an owner-requested server-authoritative **Progression-owned** signer. Direct vanilla shaped/shapeless recipes for fully signed form/class decrees are unsafe: crafting recipes have no player-form context and work in autocrafters. Instead each supported class/form has a distinctive cheap *unsigned* `bountiful:decree` application, produced by 1 paper + iconic reagent and tagged only with `minecraft:custom_data.tmm_bountiful_decree_application="tmm_<family>"`. Right-click on server checks native Transformations five-probe snapshot or joined Progression path, then signs native `bountiful:decree_data`. Both unsigned and signed documents have zero EMC under #378.

First implementation target: Vampire + glass bottle, Werewolf + bone, Goety Lich + ectoplasm, Forbidden Magic Lich + soul sand, Archlich + lapis, Abomination + spider eye, Hunter + arrow, Monk + stick. This is a cheap *testing* recipe matrix, not final acquisition costs. No Gilded path currently registered in Progression and Dragon Survival species/Dracolich subtype gate unresolved; do not create recipe overrides for them. Nonmember attempts leave the application unsigned; signed documents can be transferred and redeemed at normal boards as approved previously. No claim-time restriction and no random specialist unlock.

The compiler now optionally accepts `specialist_seal_engine="tmm_progression:signed_form_decree_v1"`, `approved_form_decrees=[...]`, and explicit reviewed family pools; refuses the form without a reviewed reward roster, signer, or corresponding pool. The generated application recipe is emitted **only alongside the matched approved bounty decree**. No held transformation activated by default. Source/runtime compilation, actual form/class detection, real 1.21.1 Bountiful component encoding, party/player ownership, and relog/crafting gameplay require tests. Keep all specialist recipes blocked until #382 merges through the designated Progression writer and approval evidence is recorded.
