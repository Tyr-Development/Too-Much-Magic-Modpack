# Registry warehouse and agent indexes

Start with [the current installed-build survey](2026-11-29-2fb5d1cf/README.md), then its `inventory.json` and `indexes/manifest.json`. This is a reusable offline/runtime pipeline, not a replacement for native registries. Static definitions, observed runtime records and unknown values remain separate.

## What is preserved

`scripts/registry_index.py build` inventories installed JARs, embedded JARs/datapacks, vanilla when explicitly supplied, installed KubeJS data/scripts, configs and explicitly selected world datapacks. It records exact artifact SHA-256, declared/resolved mod versions, full BUILD-MANIFEST, build SHA, capture UTC and schema version. Unresolved version placeholders remain null rather than guessed from filenames. A version-matched optional runtime capture adds observed values; both legacy monolithic v1 captures and streaming v2 shard manifests are supported.

SQLite tables:

| Table | Meaning |
| --- | --- |
| metadata | Schema, build, capture time and scope |
| artifacts / mods | Archive hashes and native metadata, including nested container identity |
| sources / blobs | Source path and evidence kind; deduplicated, zlib-compressed **exact original bytes**, SHA-256 and byte count |
| entries | Registry/type, exact ID, namespace, source, evidence, canonical full payload and semantic hash |
| facts | Top-level payload fields as JSON; no field truncation |
| tags / tag_members | Observed tags separately from static tag definitions and nested/optional members |
| capabilities | Explicit observed capabilities and clearly marked lexical search leads |
| class_witnesses | Native Luck-related symbol candidates; not automatic consumer approvals |
| errors | Resource/metadata parse failures needing review |

Raw capture envelopes and every captured field are retained. Native JSON resources are preserved even when their type is unknown. No source layer is silently selected as effective. Static resource IDs are definitions, not proof of registered objects or enabled datapacks. Missing fields are unknown, never zero/false by default. Default stacks do not enumerate every legal component-bearing stack variant.

Full SQLite/payload indexes remain in the owner's external `registry-artifacts/<date>-<build>/` evidence directory and the corresponding **private** pack Drive archive. Git contains compact, asset-free indexes, manifests, scripts and research summaries, not full upstream assets, installed JARs/configs, raw databases or saves. The snapshot records exact build identity, size, hashes and access locators.

## Private Drive evidence continuity (owner directive, November 29)

Follow the [owner's registry evidence handoff](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/904#issuecomment-7268246375) for every Type A **installed-pack** QA cycle. The corresponding private pack folder for TMM is [Minecraft/TMM](https://drive.google.com/drive/folders/10R9AFGMtPV0A1U5FlbE4Fs4_d2oXH5SP).

1. Identify the exact installed BUILD-MANIFEST and inventory all installed JARs with byte sizes and hashes. Reconcile against the pack's private Drive folder using the connector or authorized local access; upload changed/missing artifacts only, verify size/hash and preserve older snapshots. Retain build-specific file locators in the inventory and record stale, inaccessible or failed entries explicitly. Do not substitute a newer download for an installed pin.
2. For each authorized registry capture/refresh, create a lossless compressed ZIP of the full SQLite database outside Git. Verify database integrity, exact build identity and uncompressed SHA-256; upload to the private pack folder, verify the uploaded archive's size/hash and record the Drive locator and verification evidence. Reuse an unchanged verified snapshot; split losslessly and record part/reassembly hashes if the connector's per-file limit requires it.
3. Keep ordinary upstream resources private; exclude secrets and unrelated personal data. Do not start a game, rerun a completed capture, download a full roster, or widen access just to refresh evidence. Source-only PR CI is not an installed-pack capture. If local installed evidence or upload access is unavailable, record the precise blocker and do not claim reconciliation or upload PASS.

Remote agents should use the documented private Drive locators and exact hashes when available, or compact indexes for bounded queries. They must not assume that a local path is accessible or that a historical archive represents a newer build.

## Commands

Python 3.11+; standard library only. Never starts Minecraft or downloads the roster. Use a fresh database/output path for each capture.

```text
python scripts/registry_index.py build --minecraft <instance/minecraft> --database <external/survey.sqlite> --vanilla-jar <minecraft-client.jar>
python scripts/registry_index.py build --minecraft <instance/minecraft> --database <external/runtime.sqlite> --vanilla-jar <minecraft-client.jar> --capture <tmm-registry-capture.json>
python scripts/registry_index.py export --database <survey.sqlite> --output <empty/full-index-directory>
python scripts/registry_index.py catalog --database <survey.sqlite> --output <empty/compact-index-directory>
python scripts/registry_index.py diff --before <previous.sqlite> --after <current.sqlite> --output <comparison.json>
python scripts/registry_audits.py --database <survey.sqlite> --mods <instance/minecraft/mods> --output <external/audits>
python scripts/registry_report.py --database <survey.sqlite> --audits <external/audits> --output <compact-report-directory>
```

`--datapack <directory-or-zip>` can be repeated for explicitly selected world datapacks; no saves are traversed automatically. Enabled/disabled state and pack order require runtime evidence. `registry_audits.py` additionally accepts `--java-bin`, `--vanilla-jar` and `--bytecode-dir` for native disassembly outside Git. Its exact-hash evidence rules are in `scripts/registry-audit-rules.json`: an artifact update invalidates prior approvals rather than reusing stale conclusions.

Existing JSON food/runtime survey exports can be adapted without losing their envelopes:

```text
python scripts/registry_index.py import-legacy --capture <existing.json-or-json.gz> --metadata <metadata.json> --database <historical.sqlite>
```

Metadata must explicitly supply `build_sha` and `captured_utc`; include provenance and known limitations. This creates a **separate historical warehouse**. Legacy booleans/tags do not become full components, native tiers or current-build observations. The new capture importer rejects a wrong build/schema. Reports from two collection times remain separate.

## Locate and query

Compact `indexes/namespace/<namespace>/NNNN.json` and `indexes/capability/<capability>/NNNN.json` list exact IDs, registry/type and evidence kind. Shards are sorted and listed with checksums in the manifest. Full `export` shards contain payloads/source references, bounded by 128 rows and 256 KiB by default; an oversized payload stays in SQLite with an explicit lookup marker. Catalog shards contain at most 1,024 rows. For one registry ID, use the database rather than reading every shard:

```sql
SELECT e.registry_id,e.evidence,s.artifact,s.path,e.payload_json
FROM entries e JOIN sources s ON e.source=s.id
WHERE e.registry='item' AND e.registry_id='aquaculture:gold_fishing_rod';

SELECT e.registry_id,f.field,f.value_json FROM entries e JOIN facts f ON f.entry=e.id
WHERE e.evidence='runtime' AND f.field IN ('default_components','durability','tier','armor_material','attributes','food');

SELECT e.registry_id,s.artifact,s.path FROM entries e JOIN sources s ON s.id=e.source
WHERE e.registry='loot_table' AND e.payload_json LIKE '%"quality":%';
```

Decode a raw source with `zlib.decompress(blob)` and verify its SHA-256. `json_extract(payload_json, '$.field')` supports deeper queries on normal SQLite builds. A lack of query rows can mean missing capture coverage, not absence of a capability.

Diffs compare semantic JSON, ignoring whitespace/key order, and report added/removed/changed definitions independently by evidence kind, registry, ID and source resource path. Duplicate layers are retained as a multiset of hashes. Archive filenames/version changes alone do not create recipe changes. Static diffs are not effective registry diffs; compare like-for-like complete runtime captures before claiming registered entries were removed.

## Optional capture in an existing authorized world

Reuse the QA suite's opt-in/build-copy conventions with `scripts/qa-surveys/prepare_registry_capture.py --minecraft <instance/minecraft>`. It refuses existing helper/config overwrites and writes a hash-guarded cleanup receipt. It stages a server-only observer, never launches the client or runs commands. As OP, run vanilla `/reload`, then `/tmm_registry_capture`. Collect `kubejs/export/tmm-registry-capture.json`; inspect **errors, registry coverage and per-field unknown statuses**. Codec/getter interoperability is unaccepted until a real capture succeeds.

The helper enumerates built-in and dynamic registry IDs/tags; attempts complete default component serialization, names, durability, armor material, tiers/repair ingredients, equipment slots, food, attributes, enchantments, entities, fluids, damage types, structures, effective recipes and reloadable loot tables. Selected resource JSON remains an offline source layer; optional live ResourceManager traversal was removed after the recovered checkpoint. Unsupported native/custom getters are explicit unknowns. The initial whole-dataset collector caused excessive stalls. Future-source captures write 128-row shards and a small manifest instead of repeatedly serializing the full dataset. The first streaming revision had fixture/parser checks only at that checkpoint. The subsequent owner-authorized tick-stream capture completed as documented below; later source-only corrections are not another live run. No further capture is requested for the completed November 29 snapshot.

After collection run the preparer with `--cleanup`, then `/reload` to unload the in-memory command. Cleanup removes only the staged files when their hashes match the receipt; it retains the export. Do not put enabled helpers in releases.

**Owner-authorized second capture (November 29):** the collector is now iterator-driven across ticks rather than synchronous. The command queues work and returns immediately. Each tick processes at most 64 entries and cooperatively yields after a 5 ms target; a single native getter/codec or file write can exceed that target. Shards flush at 128 rows or a 256 Ki-character target, with oversized individual records explicitly identified rather than truncated. A small manifest/checkpoint is saved periodically. Keep the existing world open until the completion message; do not reload again mid-export. Opt-in removal stops further work. The original recovered export stays archived separately.

The new capture also records native tier identity without `getClass`, separate repair-ingredient probe failures, native effective attribute modifiers plus their raw component, and exact native codec JSON text alongside parsed values. Use `raw_json` when integer precision beyond JavaScript's safe-number range matters. Schema v2 manifests and shards must be kept together for ingestion. Three Node fixtures exercise bounded ticks/shards, duplicate-job rejection, opt-in/permission gating, partial-stop preservation, precise native text and the attribute getter distinction. They are not a claim of live native interoperability.

## Validation

```text
python -m unittest discover -s tests -p 'test_registry_*.py' -v
python -m py_compile scripts/registry_index.py scripts/registry_audits.py scripts/registry_report.py scripts/qa-surveys/prepare_registry_capture.py
node --check scripts/qa-surveys/server_scripts/tmm_registry_capture.js
node --test tests/test_registry_capture.cjs
```

Execute the collector fixture in the **actual pinned Rhino engine**, not only Node or a syntax parser:

```text
java -cp <rhino-2101.2.7-build.85.jar> tests/RegistryCaptureRhino.java tests/registry_capture_rhino_host.js scripts/qa-surveys/server_scripts/tmm_registry_capture.js tests/registry_capture_rhino_assert.js
```

This regression reproduces Rhino's undefined function declaration inside a `try` block and verifies the production collector's explicit function-value fix through startup and tick-batch completion. Minecraft APIs are mocked: this establishes engine execution/scoping, not native game interoperability.

Tests cover lossless bytes, source-layer preservation, nested archive provenance, tag relationships, wrong-build rejection, unknown retention, deterministic bounded shards and semantic build differences. QA A evidence does not claim gameplay acceptance. See [QA hub](../qa/README.md).

## Completed November 29 streamed snapshot

The full follow-up finished with 120,067 rows in 949 native shards (~110 seconds). The indexed SQLite is under the owner's external `registry-artifacts/2026-11-29-2fb5d1cf/stream-v1/` directory; old checkpoints are retained. Helpers are removed; no additional capture is needed for the completed snapshot. Per-field/private-registry gaps remain documented.

Use `equipment.json.candidates_index.shards` to locate equipment by namespace; `equipment.json.provider_reviews_index` covers all provider containers. `luck.json.providers_index` and `loot_formulas_index` locate native-code findings and exact loot formulas separately. The research manifest lists every research/source-checksum shard. Raw observed tier probes/repair ingredients and effective attribute results accompany the equipment rows; native tier matches without material context remain candidates rather than approved equipment selectors.

`registry_index.py refresh-derived --database <warehouse.sqlite>` refreshes only derived fingerprints and capability links, preserving source blobs and payloads. Native tier and armor-material capability indexes are explicitly distinct. `diff` recalculates canonical fingerprints for old/new warehouses, ignores runtime shard layout, and normalizes embedded native JSON key order without losing exact integers. Same-build richer recaptures are distinguished from successive-build comparisons; an observed-field change is not automatically a gameplay change. Both source snapshots and exact native text remain available for review.

Chat notifications use KubeJS's Component overload directly; passing a function can render its ArrowFunction representation even when the export succeeds. Completion should always be checked against `command_completed`, `running`, manifest errors and shard integrity, then per-field unknowns. The November 29 export is complete despite that cosmetic notification issue. Native tier identity is indexed as a tier capability, distinct from material-supported equipment classification; reuse of vanilla stats alone does not approve a Gilded selector.
