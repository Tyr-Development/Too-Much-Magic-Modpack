# Current test status — active QA handoff
## December 7 installed build — A checks

Frozen `29028fcc` / baseline `1b0b51b5`: [build-scoped A results](installed-2026-12-07-29028fcc/README.md). 265 exact client JAR hashes and seven first-party releases PASS; all 330 installed quest IDs preserved. Reactive Rhino chest-filter failure, Curios/Malum/Primal tooltip exception, Safe Spawn uncertified timeout, five zero-byte upstream cleaver JSONs and 14 rejected loot tables observed. Portable regression 305/306 PASS; generated feature Markdown stale, Windows-only limitations separated. Current registry/EMC captures and manual B/C remain pending. No build/reload/world mutation.


## Next authorized QA — Aurorian native port checks (2026-11-28)

Owner-requested [#854](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/854), [comprehensive tracker #274](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/274#issuecomment-7244136071), Atlas [#849](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/849). Exact source pin 1.0.6 SHA512/CRC checked in Atlas, not yet installed-candidate verification. AUR-A01: read back exact candidate JAR/config/tags. AUR-C01 Forge component transfer; C02 Crystalline Pickaxe autosmelt/treasure; C03 chimney fuel vs speed; C04 worn salvage; C05 claim-protected secondary break; optional C06 boss scaling/trophy; C07 chestplate Thorns mutation. All pending next authorized candidate, NOT RUN; no runtime failure or new build implied. Detailed setups/observations in #854; carry into next per-build checklist and results, preserve prior results below.

## November 25 evening — next candidate handoff

Input `cc8bb188f0e0498dbc5007f6c4068bafe1481279`; [worksheet](NEXT-UNSTABLE-QA-2026-11-25.md) and [results](NEXT-UNSTABLE-QA-RESULTS-2026-11-25.md). Prism bridge accepted [receipt](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/291#issuecomment-7182113824); no downstream artifact or gameplay verified in this handoff. Classic Monk #792, Friendship #789, density/pastries/MXP #783 and Thanksgiving repair retests prioritized. Separate new ledger, prior results below untouched.


## November 25 installed Thanksgiving build

Frozen `721ea058294f838b9d7f145af427f5db228d248d`, run 45550879036: [current per-build ledger](THANKSGIVING-QA-RESULTS-2026-11-24.md), [automated execution evidence](thanksgiving-2026-11-25/README.md). Installed 255/255 hashes pass, 543 Java tests pass; client log reveals Reactive scope failure, missing Perpetual Life recipe, two EMI plugin API failures and other decoder/key errors. B commands not run; no world/client launch or package by this QA chat. [Follow-up collection](thanksgiving-2026-11-25/collection/README.md): food/EMC reports, 27,947 effective recipes (2,571 stonecutting / 242 Replication-related), native configs, sanitized logs/Progression diagnostics collected; helper cleanup and final reload verified. B04/B05 now PARTIAL capture evidence; remaining acceptance retained. Older handoffs below remain historical.

### Trader's Vengeance #648/#423 (2026-11-24)

Rocket source merged `1f03761a3c32485543b6d63453cf15d096bd690a`; rename #653 pending final quick CI/merge. B/C awaiting authorized build; see [inclusion register](LIVE-TEST-INCLUSION-REGISTER.md) for acceptance cases. No server, Prism or gameplay test performed.


> **Current build handoff (2026-11-17):** use [run 44108614695 checklist](UNSTABLE-QA-2026-11-17.md) and [per-build results](UNSTABLE-QA-RESULTS-2026-11-17.md), frozen SHA `322cf3f9`. The older rows below are retained as historical, not current results.

**Created:** 2026-11-16 (America/Phoenix)  
**Branch:** `test/full-integration`  
**Source inspection:** repository files inspected in the November 16 readiness/recovery session; checklist initially committed at `45daad21634d6d59860b199da7cf7df9dc8c0557`. **This is not a tested build SHA.**  
**Last actual test run from this checklist:** **NONE**. No server smoke, new Prism build, or in-game test was run while setting up these documents.  
**Next instruction to Codex:** read [the executable checklist](NEXT-TEST-CODEX-CHECKLIST.md), run only its quick/source tests when authorized to work, and append evidence here. Read `AGENTS.md` before any action.

## Next build correction — 2026-11-19

Dragon Survival and Bountiful are owner-required. The current integration lock lacks both; a pin-only PR restores exact Dragon Survival 2.0.74 and stages Bountiful/Kambrik 8.0.0-beta.2. See [inclusion register](LIVE-TEST-INCLUSION-REGISTER.md). Existing Dracolich model/skin test must not be marked runnable until Dragon Survival and current Transformations JAR are actually present. Bountiful custom data (#365/#366), dependency runtime compatibility and all gameplay tests pending. No server/client test or package run.

## New inclusion requirement (owner correction, 2026-11-16)

For the **next comprehensive live test**, every feature that any development chat/PR reported **"Ready for a live test"** must be **attempted for integration**. Historical `deferred_pending_runtime` is **not sufficient** to exclude a ready feature. The working inventory is [LIVE-TEST-INCLUSION-REGISTER.md](LIVE-TEST-INCLUSION-REGISTER.md), which explicitly reopens all 13 previously deferred runtime branches for re-review and tracks exact INCLUDED/BLOCKED/OWNER-DEFERRED outcomes.

**Do not reinterpret the old R08 "Known deferred" row below as permission to omit the same features again.** It records a prior narrowed retirement build's scope and now represents a **next-test inclusion-reconciliation task**. For a fresh comprehensive QA build, first collect readiness handoffs from every chat and PR, attempt each ready import, and give the owner a matrix of included and blocked work. A blocked import does not become an automatic owner deferral; a smaller/partial test requires the owner's scope decision.

The user has reported that some recent tests were completed and others could not be run; **no individual test result is inferred or marked PASS/FAIL from that statement alone**. Add exact run-specific evidence below when supplied. This policy documentation change itself does not start a new test.

## What is known from repository inspection (not runtime acceptance)

- PR [#165](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/165) retired TeamLapen Vampirism/Werewolves/Vampire's Delight from the integration manifest and pin index. Later repairs [#167](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/167) and [#168](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/168) were merged.
- The latest source examined includes **two** selected first-party modules: `tmm_progression` and repaired JAWR-only `tmm_transformations`. This does not prove that the next published ZIP has both.
- Integrated Monk JSON has 30 skills, rank-20 cumulative XP 14,300, 16 milestone entries and `bedrock_rest`; integrated Hunter JSON has 31 skills, potion enrollment and mutation policy. No gameplay results are implied.
- **Known command defect:** integrated `ProgressionCommands.java` still uses `StringArgumentType.word()` for namespaced command inputs and lacks the `admin xp` subcommand from the earlier core branch. R04/B01/B02/B04 command-driven progression requires a repair first. It is not appropriate to tell testers that the documented commands already work.
- `manifest/integration-sources.json` currently defers **13 runtime feature branches**, including B16 BetterEnd, B17/B18 YUNG, B19 Gateways, B20 trader, Thermalily/energy, and MXP configurable growth. They are **not built** in this targeted retirement QA unless a later final build manifest explicitly includes them.
- The full integration workflow has a default **quick** path and an opt-in `full_smoke` input. Per `AGENTS.md`, only the owner can authorize a specific full smoke and publication; do not schedule/trigger it from documentation work.

## R — Readiness evidence

| Case | Current assessment | Evidence | Next action |
| --- | --- | --- | --- |
| R01 | Source staged | Source inspection only | TeamLapen retirement recorded; static re-run not performed in this QA turn |
| R02 | Source staged | Source inspection only | Integration registry lists two first-party modules; dedicated-server verification not performed |
| R03 | Source inspected | Source inspection only | Monk 30 skills/14,300 terminal XP/Bedrock Rest; Hunter 31 skills/potion enrollment/mutations |
| R04 | BLOCKED | Source inspection only | Namespaced ID parser uses StringArgumentType.word(); merged command file lacks admin xp |
| R05 | Source staged | Source inspection only | JAWR-native transformation module restored; no in-world anchor or mob AI acceptance |
| R06 | Source staged | Source inspection only | Eidolon silver and silver_hunter intended; no in-world combat check |
| R07 | Conditional | Source inspection only | Tyz and MXP source/runtime boundary must be verified on exact assembled build |
| R08 | Known deferred | Source inspection only | 13 newer runtime feature branches are classified deferred_pending_runtime |
| R09 | Needs test | Source inspection only | Quest/Alcohol/retirement reconciliation and live registry still require checks |
| R10 | Conditional | Source inspection only | Ring blacklist static tests and later B20 merchant check |
| R11 | Needs test | Source inspection only | Final immutable build SHA/hashes and world safety not assessed |
| R12 | Guarded | Source inspection only | Default quick-check only; full_smoke requires separate owner authorization |

## A — Codex quick/static/save test results

All cases below are **NOT RUN in this QA handoff**. When executing, replace only the matching case row with the tested SHA, command, status and evidence; keep historical results in `docs/TESTING.md` rather than erasing them.

| Case | Result | Exact SHA | Command / evidence | Notes |
| --- | --- | --- | --- | --- |
| A01 | NOT RUN | — | — | Follow linked case in checklist |
| A02 | NOT RUN | — | — | Follow linked case in checklist |
| A03 | NOT RUN | — | — | Follow linked case in checklist |
| A04 | NOT RUN | — | — | Follow linked case in checklist |
| A05 | NOT RUN | — | — | Follow linked case in checklist |
| A06 | NOT RUN | — | — | Follow linked case in checklist |
| A07 | NOT RUN | — | — | Follow linked case in checklist |
| A08 | NOT RUN | — | — | Follow linked case in checklist |
| A09 | NOT RUN | — | — | Follow linked case in checklist |
| A10 | NOT RUN | — | — | Follow linked case in checklist |
| A11 | NOT RUN | — | — | Follow linked case in checklist |
| A12 | NOT RUN | — | — | Follow linked case in checklist |
| A13 | NOT RUN | — | — | Follow linked case in checklist |
| A14 | NOT RUN | — | — | Follow linked case in checklist |
| A15 | NOT RUN | — | — | Follow linked case in checklist |
| A16 | NOT RUN | — | — | Follow linked case in checklist |
| A17 | NOT RUN | — | — | Follow linked case in checklist |
| A18 | NOT RUN | — | — | Follow linked case in checklist |

## B — Short command-driven player tests

Do not start B tests until there is an authorized test build and the exact command parser is verified. Missing features on the build are `NOT BUILT`; uncorrected parser is `BLOCKED`.

| Case | Result | Exact SHA | Player/command evidence | Notes |
| --- | --- | --- | --- | --- |
| B00 | NOT RUN | — | — | Follow linked case in checklist |
| B01 | NOT RUN | — | — | Follow linked case in checklist |
| B02 | NOT RUN | — | — | Follow linked case in checklist |
| B03 | NOT RUN | — | — | Follow linked case in checklist |
| B04 | NOT RUN | — | — | Follow linked case in checklist |
| B05 | NOT RUN | — | — | Follow linked case in checklist |
| B06 | NOT RUN | — | — | Follow linked case in checklist |
| B07 | NOT RUN | — | — | Follow linked case in checklist |
| B08 | NOT RUN | — | — | Follow linked case in checklist |
| B09 | NOT RUN | — | — | Follow linked case in checklist |
| B10 | NOT RUN | — | — | Follow linked case in checklist |

## C — Actual setup/client tests

These require a real installed QA build and the smallest necessary disposable world/setup. Results must specify whether the exercise was singleplayer, multiplayer, or server-only.

| Case | Result | Exact SHA | Screenshot/log/test evidence | Notes |
| --- | --- | --- | --- | --- |
| C01 | NOT RUN | — | — | Follow linked case in checklist |
| C02 | NOT RUN | — | — | Follow linked case in checklist |
| C03 | NOT RUN | — | — | Follow linked case in checklist |
| C04 | NOT RUN | — | — | Follow linked case in checklist |
| C05 | NOT RUN | — | — | Follow linked case in checklist |
| C06 | NOT RUN | — | — | Follow linked case in checklist |
| C07 | NOT RUN | — | — | Follow linked case in checklist |
| C08 | NOT RUN | — | — | Follow linked case in checklist |
| C09 | NOT RUN | — | — | Follow linked case in checklist |
| C13 | **PARTIAL — owner-accepted observed behavior** | **Unknown; friend-tested environment** | Owner reports friend crafted `dragonsurvival:hot_dragon_rod` from **1 Elder Dragon Dust + 1 Blaze Rod**; source JSON puts `count: 8` on one shapeless ingredient. No independent pack test SHA. | **Likely upstream source-code quirk, NOT a modpack failure.** Assume shipped one-dust behavior is intended. No override/retest required. |
| C14 | NOT RUN — **waived by owner** | — | — | Likely upstream `count: 3` single-ingredient source quirk; runtime not tested. Treat author's shipped recipe as intended; no override or mandatory test. |
| C15 | NOT RUN | — | — | Dragon Survival Forest/Sea/Cave Source of Magic native crafting; ore form comparisons; no recipe change |
| C16 | NOT RUN | — | — | Bottle Caps Treasure conditional: `desert_monster_ds` absent in current pack roster; verify final build then NOT BUILT/NOT APPLICABLE if absent |

## Session log (append one row per actual execution)

| Timestamp | Source/test SHA | Case ID(s) | Level | Status | Exact evidence / URL | Next action |
| --- | --- | --- | --- | --- | --- | --- |
| 2026-11-16 (initialization) | `45daad21634d6d59860b199da7cf7df9dc8c0557` | Documentation only | Repo inspection | NOT RUN | QA hub and checklist added; no new CI or game tests executed | Codex to run authorized quick preflight |
| 2026-11-16 (friend playtest reported by owner; later reclassified) | **Unknown / external test** | C13 | User-reported live crafting | **PARTIAL — OWNER-ACCEPTED BEHAVIOR** | Hot Dragon Rod crafted from one dust + blaze rod; upstream ingredient JSON has ineffective-looking `count: 8`; exact build SHA not reported | Owner treats it as likely upstream source-code quirk, accepts current crafting behavior; no modpack bug/override; C14 similar source quirk remains untested and waived |

### Evidence format

Use `PASS`, `PARTIAL`, `FAIL`, `BLOCKED`, `NOT BUILT`, or `NOT RUN`. Always supply exact commit, executed command, meaningful output and limited interpretation. For a failing test, record expected vs actual, a reproducible fixture, and the smallest proposed repair.

If an agent has only inspected documentation or committed source, **do not upgrade any case to server-smoked or player-pass**. Canonical feature acceptance remains `manifest/feature-checklist.json`; the repository's full test history remains `docs/TESTING.md`.

## Dragon Survival native recipes — accepted upstream quirks and remaining tests (2026-11-16)

**Owner's latest decision:** Hot Dragon Rod (`C13`) and Spearman Promotion (`C14`) should be marked as **likely bugs in Dragon Survival's own recipe JSON**. They are **not modpack bugs to repair**. Hot Dragon Rod's one-dust + blaze rod behavior was observed by a friend and reported by owner; this is now **accepted as the mod author's intended shipped behavior**, despite the source `count: 8` field. Spearman Promotion contains the analogous `count: 3` field, but no in-game behavior is established; assume the shipped behavior is intended. **Do not build KubeJS overrides and do not require further tests for C13/C14.** `C15` the three Sources of Magic remains queued for normal next live test. `C16` Bottle Caps Treasure remains conditional on `desert_monster_ds`; if absent record NOT BUILT/NOT APPLICABLE and do not add the addon.

## Unified Progression runtime cutover — owner 2026-11-19

Exact reviewed dev/progression donor `1063355f7ba920e113baae38ce4a6f03ba2c8e44` (#347/#344/#375) staged in isolated integration PR. Tyz 6.4.2 runtime pin, 27 configuration files and old KubeJS Thrift script excluded; standalone tmm_mxp JAR excluded, historical source kept inert. Retain Pufferfish Attributes. Independent target 219 third-party pins, four first-party runtime modules. Single award authority and Newbie gating require source checks and later fresh-world live acceptance. Core presently has zero authored nodes; individual native class/form trees and replacement of legacy purchased skills remain development scope. Legacy save migration is not required in pre-alpha QA. No rate or balance change and no assembly, boot or publication authorized.

## 2026-11-21 Tyr Progression namespace promotion (source-only)

Reviewed immutable `dev/progression` donor `bae3599dc9bb1520fd1fd0d16b7338b3fbb8e107` (merged #424 plus #432) replaces the identical #376-era `compat/progression` subtree in the next integration PR. The selected first-party runtime and QA target now identify `tyr_progression` exclusively; Tyz and standalone MXP stay retired. Source/metadata quick CI and preflight are required; no assembly, server/client boot, or gameplay PASS is claimed. See the live-test inclusion register for B/C acceptance.

## 2026-11-21 owner-authorized modded server smoke — FAIL (before world initialization)

- **Exact tested branch:** `test/full-integration@82b747dbd0ab6bb9fbf38f73a7804167ccd41d59`; **222** selected hash-pinned third-party NeoForge 1.21.1 mods and four selected first-party compiled modules, *before* five newly discovered optional upstream updates. [Workflow #44976454994](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/actions/runs/44976454994).
- **PASS:** owner-only QA bridge CHECK-PASS, immutable source preflight, authorized assembly, strict mod/JAR hash and first-party roster verification, material/recipe/dragon-diet/retired-mod/ProjectE/native-XP guards, Gradle compilation/unit tests, HexCast contract and offline Prism packaging regression. No Prism ZIP requested or published.
- **FAIL:** server aborts during ItemStack Mixin apply, **before `Done`**, at `tyr_progression.mixins.json:OwnedWearMixin`: the `@ModifyVariable` handler `tmm$ownedUnbreaking` omitted the original damage `int` parameter preceding `ServerLevel`. Log reports `InvalidInjectionException`: expected `(int replacement, int originalDamage, ServerLevel, ServerPlayer, Consumer<Item>) -> int`. Server smoke exit 1; dropped-item tick and downstream gameplay **NOT RUN**.
- **Repair status:** Progression source PR [#459](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/459) merged to `dev/progression@dffd83decb2c4e0aab817ba84549df80855b69ba` after four quick checks; focused callback signature and static validator only. This integration source promotion **does not** establish corrected Minecraft loading. **Another full server smoke requires fresh owner instruction; do not auto-retry**. No immutable server-tested tag created, no player/client PASS.
- **Upstream update review:** newer Neo Vitae 1.1.54, Iron's Spells 3.16.4, Botania Revived 2.0.4, EvilCraft 1.2.102, Replication 1.2.8; all held out of this test. These were not implicated by the abort. Promote only after exact new-JAR hash/dependency/native mixin/API audits and later gameplay checks.

## 2026-11-21 corrected Tyr Progression full server smoke — PASS (source snapshot, not gameplay)

- **Authorized exact source head:** `2373d50732866e460dc9e9454f7187f9045e1cdc`, containing [OwnedWear Mixin startup fix #460](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/460). One-shot smoke-only (no Prism) [GitHub run #44980284571](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/actions/runs/44980284571), completed **SUCCESS** 2026-11-22 UTC.
- **A / Integration Assembly PASS:** frozen source preflight; 222 hash-locked selected third-party artifacts and four first-party built JARs verified against required next-QA inventory; no version updates applied. Progression compile/unit, retired runtime and material/recipe/dragon/ProjectE/HexCast checks passed.
- **Server Boot Smoke PASS:** full modded dedicated server reached `Done`, ticked summoned dropped Stone without KubeJS errors, and shut down cleanly (`exit=0`). Earlier `OwnedWearMixin` fatal `InvalidInjectionException` in run #44976454994 **did not recur**. First attempt's FAIL remains a historical result, not erased.
- **Frozen tested snapshot:** `integration-qa/44980284571-1` -> `c78479f52f9592ca1f139a6b874d630422c34042`, annotated tag verified. `Full-Integration-Test-Evidence` artifact ID `14738095397`; no Prism ZIP produced. The rolling branch remains an editable source integration branch; only the tag identifies the immutable assembled server-tested snapshot.
- **B/C not run:** no client start, in-game player, GUI, inventory conservation, WorldWeaver generation, NPC ecology, Newbie/Normie XP rates, dragon diets or real gameplay mechanics tested. Feature acceptance status is unchanged. Five optional upstream mod updates are **not** part of this tested build; no claim about their compatibility.

| Timestamp | Source/test SHA | Case ID(s) | Level | Status | Exact evidence / URL | Next action |
| --- | --- | --- | --- | --- | --- | --- |
| 2026-11-22 UTC | `82b747dbd0ab6bb9fbf38f73a7804167ccd41d59` | First full server attempt | Server Boot Smoke | **FAIL** | [Run #44976454994](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/actions/runs/44976454994), `OwnedWearMixin` invalid handler signature | Fixed in PR #460; compare second attempt |
| 2026-11-22 UTC | `2373d50732866e460dc9e9454f7187f9045e1cdc`, frozen `c78479f52f9592ca1f139a6b874d630422c34042` | Corrected full server and dropped-item regression | Integration Assembly / Server Boot Smoke | **PASS** | [Run #44980284571](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/actions/runs/44980284571); `Done`, dropped Stone tick, no KubeJS errors, clean stop | Proceed to separately authorized B/C gameplay QA; do not treat uninstalled updates as tested |
# Registry indexing checkpoint — 2026-11-29

Owner-requested pipeline/research workstream: [PR #904](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/904). Installed SHA `2fb5d1cf11fb7c6e2ccaec5824c36698888ef956`; [canonical survey ledger and three inventories](../registry/2026-11-29-2fb5d1cf/README.md), [agent consumption guide](../registry/README.md).

Type B command acceptance **FAILED / CHECKPOINT RECOVERED**, not PASS: three command attempts errored; the third saved valid 120,067-row JSON (27,125 items, 28,437 recipes, 17,564 loot tables). Type A ingestion/index integrity, six regression fixtures, Node/Rhino parsing and repository metadata checks pass. Raw capture and 522 MB SQLite are retained outside Git; 572 deterministic compact namespace/capability shards and research outputs are committed. EQUIP-A01 material review and LUCK-A01 native consumer review remain partial, with exact per-field/per-provider unknowns preserved. Helpers/enable files removed; owner `/reload` unloads in-memory command. Future streaming source not live-tested or reinstalled. No new game process, assembly, smoke or build was initiated. No further survey run requested for this snapshot.

## Registry follow-up completed — 2026-11-29

[PR #904](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/904), same installed SHA `2fb5d1cf11fb7c6e2ccaec5824c36698888ef956`: the owner-authorized tick-stream export **completed**, 120,067 entries / 949 verified native shards / 110.087 seconds / zero top-level export errors. The prior failed-command checkpoint remains preserved. [Current survey and limitations](../registry/2026-11-29-2fb5d1cf/README.md) supersede the earlier capture-pending state. Helper/config files removed; owner only `/reload` unloads the command. Notification showed ArrowFunction text, but data completion is confirmed; source Component-overload correction is fixture-verified only. Eight Python regressions, three Node scheduler tests and actual pinned Rhino fixture execution pass. Native-material and custom Luck code review remain partial; IDs/observed properties/unknowns are indexed, not gameplay acceptance. No further capture, game launch or build requested.

### Later manual resource reload — OOM follow-up

Owner reported a subsequent crash in the same session. Offline report/log analysis confirms **Java heap space OOM at the 8 GiB cap**, manual reload unfinished; root retained-memory ownership is unresolved. The failing reload excluded the previously loaded 64x candidate, whose archive CRC/format checks pass. Rendering wrappers are failure context, not attribution. [Sanitized analysis](../registry/2026-11-29-2fb5d1cf/resource-reload-oom.md) preserves source hashes and next isolation case; prior exports cannot be blamed or ruled out without profiling. Registry capture remains complete, memory follow-up **needs research**. No reproduction, client launch or settings/gameplay change performed.
