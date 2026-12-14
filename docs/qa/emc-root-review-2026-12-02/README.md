# EMC root review — 2026-12-02 (incremental)

Parent #326 / #47. Research and owner-approved decision consolidation only; no executable data, recipe, mod pin, Packwiz, or module changes. Earlier integrated historical audit #585 remains immutable. New isolated PR is needed because #405 was closed as superseded; this is a new evidence snapshot and pack-only decision scope, not the frozen #965 engine donor. Existing Economy #4/#8 writer owns provider mechanics. CI outage reported by owner: draft, not source-ready, no manual review/build dispatch.

## Inputs and limits

- TMM governance main 4125be329b5b9d5d5cd666e5fd53d15bd355aed9; shared main dee2d5a8214ae1cb92a7f90cf635801be538b9e5; integration baseline 4f92b2aea943acc9c28678764eb65595e7530a34.
- Minecraft 1.21.1 NeoForge / Java 21; exact historical registry capture build 2fb5d1cf11fb7c6e2ccaec5824c36698888ef956, 2026-11-30T01:42:35.707962300Z, Drive registry.zip ID 1dVa8RUdnOX3LYhPeKoDD2ZaARGunlcPt; SQLite SHA256 e4567509b4485080d858a6a602334303ec973526b653dab830d6540fe4087798. Read-only SQL; no new game launch. Latest matching final EMC map not available. Historical Nov25 missing IDs from docs/qa/thanksgiving-2026-11-25/collection/emc-validation.json at f6d0b7cdc63058304a201b43d495e3fc6c5706be, build 721ea058294f838b9d7f145af427f5db228d248d, not same-build.
- Approved anchors and denomination in [approved-decisions.json](approved-decisions.json); source issues #326 and #47. Only newly reviewed Pastel/ES decisions and previously approved three ES anchors, not exhaustive TMM prices. Base versus runtime distinction mandatory. Existing native anchors not redefined.
- Rechiseled: 44 native families and 3627 decorative IDs, full/stair worth 1, slab 1/2. Native graph adapter, NOT 3627 fixed values; exact loaded graph, reload ordering, reciprocal integer conservation and mapper integration still pending (#47 comment 7333081224).

## Goety pilot (next namespace)

Registry artifact goety-3.2.3.jar as indexed in the snapshot; no claim of direct binary method inspection in this pass. 1381 registered item IDs, 1631 runtime RecipeManager records in namespace: 802 crafting, 342 ritual, 326 stonecutting, 82 pulverize, 29 cursed infuser, 15 smelting, 14 brewing, 7 soul absorber, 6 cauldron, 5 brazier, 1 each smoking/campfire/blasting. Historical missing: 541. Runtime records expose type and default output, not codec ingredients. Static recipe matches are candidate evidence, not effective recipe input proof.

| Historical missing ID (goety:) | Actual observed acquisition or recipe evidence | Candidate class / next |
|---|---|---|
| grave_dust | entities/reaper 0–1 plus Looting; entities/necromancer -1–1 raw count, clamp/actual distribution requires review; crypt/graveyard loot tables | Root candidate; proposed 128 base / 12800 runtime, owner pending |
| venomous_fang | entities/brood_mother 1 plus Looting; inject/entities/cave_spider 0–1 plus Looting; crone bartering table | Root candidate; proposed 32 base / 3200 runtime, verify effective injection; owner pending |
| henbane_seeds, nightshade_seeds | blocks/henbane, blocks/deadly_nightshade age 3 yield respective flower/blossom and separate Fortune seed roll | Renewable crop roots; propose vanilla seed parity, owner pending |
| blazing_horn | ordinary crafting; static recipe blaze powder, goat horn, gold, netherite scrap | Derivative |
| cryptic_eye | ordinary crafting; static recipe 4 shadow essence + ender eye | Derivative |
| gale_fabric | ordinary crafting; static recipe 2 string + lapis + jade; also vault loot | Derivative; inspect tag membership |
| heart_of_the_night | ritual; static activation soul emerald, phantom membrane, ectoplasm, grave dust, slimeball, pearl, clock, daylight detector, bed, soulCost 1, duration 10, forbidden research | Adapter/inputs; verify actual ritual settlement |
| unholy_fabric | ritual; static pure unholy blood activation, 4 dark fabric + 4 forbidden piece, output 4, soulCost 5, duration 10 | Adapter/inputs/component gate |
| void_eye | ordinary crafting; static 8 void bottles + ender eye | Derivative, inspect container remainders |
| poison_quill_seed | ordinary crafting; static quick-growing seed + 2 corpse blossom + 2 venomous fang -> 4 | Derivative |
| bone_shard, howling_soul, magic_thorn, ominous_shard, soul_ruby, void_shard | No default recipe output or matching Goety runtime loot-table reference in scoped query | Unknown, NOT proven roots; investigate native drops, global modifiers, other providers, component and quest routes |

No new prices approved for Goety. This is only a bounded first pass, not 541 classifications; remaining Goety and other namespaces unresolved. Existing approved environmental analogue and ore-frequency policies apply only after evidence. Do not treat spawn eggs, trophies, magic artifacts, or functional blocks as common environmental materials.

Reproduce using downloaded verified SQLite, opened read-only:
```sql
SELECT json_extract(payload_json,'$.type.value'),count(*) FROM entries
 WHERE namespace='goety' AND registry='recipe' AND evidence='runtime' GROUP BY 1;
SELECT registry_id,payload_json FROM entries WHERE registry='recipe' AND evidence='runtime'
 AND json_extract(payload_json,'$.output.value.id')='goety:grave_dust';
SELECT registry_id,payload_json FROM entries WHERE namespace='goety' AND registry='loot_table'
 AND evidence='runtime' AND instr(payload_json,'goety:grave_dust')>0;
```
Repeat exact-ID output and loot queries for the named items; compare static recipe rows by registry_id and evidence='static'. Historical missing IDs selected from cited JSON; confirm current EMC before activation.

## QA and handoff

Type A: read-only query and decision register; numeric values checked as base*100 and references verified against historical runtime item registry. No CI pass claimed. Impacted eventual runtime acceptance end.emc_every_item, end.emc_balancing, end.emc_abuse; no runtime behavior changed by this docs-only slice. Type B/C NOT RUN — OWNER APPROVAL REQUIRED for new build. Require actual runtime denomination census, conversion cycle tests, generation/storage/exchange ratios, and migration acceptance before activating these values. Next: resolve native Goety acquisition and actual magic recipe cost evidence, then BetterEnd. Existing #47, #326, #431 remain canonical work tracking.

## 2026-12-02 exact binary follow-up: fixed boss drops and seeds

See #326 comment [7366112117](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/326#issuecomment-7366112117). Goety 3.2.3 Drive artifact SHA-256 aac7ab93f540d0c2994e90abdda9da71c652d110adae527bccfb7ea61142cb79 matches historical registry artifact. `javap -p -c` confirms Vizier `dropCustomDeathLoot` calls `spawnAtLocation(SOUL_RUBY)` once; no Looting. Default 300 HP, 5 attack damage, invulnerable 40 ticks on Dark Scroll summon. Dark Scroll consumed outside creative inside eligible mansion structure; one totem, magic fabric, black dye. HealGoal consumes Irk/Vex health. Native PE default Nether Star 139264 base / 13926400 runtime. Proposal: Soul Ruby Nether Star parity, not yet approved; supersedes old 32768 proposal. Default values are not actual effective TMM stats/map. Minister: one Orb if staff survives or one Shard if not, fixed native drop; four shards craft orb. VoidKeyItem sets Endersent DropShard true; direct one shard with doMobLoot. Howling Soul stores serialized servant and owner on Black Beast death; guard required. Magic Thorn generated by brew effect; Bone Shard projectile; verify survival access. Seeds: exact ModEvents break handler SickleItem, grass/ferns, noncreative, nonclient, doBlockDrops, no Silk Touch; independent 12.5% henbane and 10% nightshade, Fortune affects count. Approved 16 base / 1600 runtime for each. Ordinary grass seed parity policy approved; code-generated drops must be included in evidence, not only loot tables. Grave Dust 1024 and Venomous Fang 128 supersede pilot proposals. No runtime config/implementation, no build. Shared governance 9c3ed832d0e4e1dc6bbeeed6b81a24c718dbcf8b, TMM 2ea188be36d11181958b6835f21bcebfc60a1c7f.

## Minister, Thorn Trap and owner decisions

Owner approved Soul Ruby at final Nether Star parity (native reference 139264 base /13926400 runtime), Howling Soul all variants excluded from EMC. Preserve exclusion in coverage policy at cutover; not active yet. See [decision/evidence](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/326#issuecomment-7366574651). Exact Goety 3.2.3 bytecode and bundled data: Minister 128 HP, 5 attack damage, default one on seventh raid wave, separate assault spawns. Staff accumulates damage; threshold 64 checked on next eligible attempt, casting or qualifying bypass damage can avoid block. One Orb if staff intact, otherwise one Shard; no Looting. Four shards craft Orb. Proposed 8192 base per Shard, 32768 derived Orb (not approved). Totem omitted by native PE defaults and in ignore_missing_emc; TMM runtime price unverified. Thorn Trap harmful instantaneous brew effect places nonpersistent blocks on four sides of target, height up to amplifier+1; random tick removes without drops. No native or captured runtime loot table for Magic Thorn, manually placed state persistent. Registered item exists, survival acquisition unknown; no approved exception yet. Governance TMM 2ea188be36d11181958b6835f21bcebfc60a1c7f/shared a9bc0c3964e2560493c2d8fdd066dc743d418057. Research only; no build or active change.

### Owner approval — Minister reward and Magic Thorn

[Decision](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/326#issuecomment-7366662948): Ominous Shard fixed at 8192 base EMC / 819200 runtime. Ominous Orb derives from four shards: 32768 base / 3276800 runtime, no independent fixed anchor. Magic Thorn excluded from EMC valuation and transmutation; explicit coverage exception pending runtime implementation. Prior evidence and survival-acquisition caveat retained. Void Shard and Bone Shard still unresolved. Governance TMM d22d16ae41b2053c30381bc27abd6fa3383c6c88, shared a9bc0c3964e2560493c2d8fdd066dc743d418057. No active config, engine or build changes.

### Owner approval — Void Shard and Bone Shard

[Decision](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/issues/326#issuecomment-7366879101): Void Shard 65536 base / 6553600 runtime, Bone Shard explicitly unavailable for EMC. Native evidence: Endersent default 200 HP/14 damage (eye bonus to 230 HP), one shard when DropShard flag set and doMobLoot true, not Looting-dependent. Void Key consumed to unlock one frame; four shards charge shrine. Final Terminal placement parameters spacing 60/separation 40 chunks; actual world frequency and repeatability in BetterEnd unmeasured. Bone Shard tryPickup false and both pickup-item methods empty; no ordinary survival acquisition evidenced. Scoped material decisions complete, not full Goety coverage. Void Key gates, adapters and post-map census remain. Next BetterEnd. No runtime config, engine, or build changes.
