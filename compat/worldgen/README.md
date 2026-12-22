# TMM Safe Spawn — #850 / #851

First-party initial Overworld spawn selection for the next authorized TMM
test candidate. Minecraft 1.21.1, NeoForge 21.1.265, Java 21, ModDevGradle
2.0.148. Preserves the original seed, world-generation distribution, existing
worlds, personal respawn behavior and native player spawn-radius gamerule.
No new external runtime dependency.

## Behavior and configuration

`SafeSpawnMod` registers a per-world SERVER config and a LOWEST
`LevelEvent.CreateSpawnPosition` listener. Only an uninitialized Overworld
using a noise-based generator is handled. Respect prior event cancellation;
flat/non-noise and debug worlds keep native start rules. Cancellation replaces
the initial spawn at the verified exact X/Z; the native bonus chest configured
feature is attempted if the world requests one.

`tmm-safe-spawn-server.toml` defaults:
```toml
enabled = true
exclusions = ["minecraft:frozen_ocean=1500", "minecraft:deep_frozen_ocean=1500"]
searchRadius = 10000
candidateStep = 256
maxTileProbes = 8000000
maxNoiseSamples = 60000000
maxCachedColumns = 700000
maxTerrainCandidates = 32
optimizedFrozenOceans = true
strict = false
```

Zero disables an exclusion; an empty list disables the search. Invalid,
duplicate or unknown enabled biome IDs cannot be certified. Candidate
selection is distance-ordered, seed-stable, and bounded; a candidate grid
is not an exhaustive enumeration of every possible spawn. The native
horizontal biome locator is a positive-only rejection accelerator, bounded
to 64 calls of at most 2000 blocks; a miss never certifies safety. The
cached dense scan uses a conservative 3x3 quart-column envelope for
each 4x4 tile, accounting for the horizontal corners of vanilla biome zoom.
It scans the two vertical quart layers covering seaLevel-1 only for the
two frozen ocean IDs when the generator/source type, sea level 63 and build
range -64..319 match the tested shape. Other enabled IDs or disabled
optimization use the full height. This is a scoped empirical optimization,
not a proof for arbitrary modded biome resolvers. The scan does not generate
chunks. Base-height and world-border checks screen candidates before the
dense scan; final generated candidate terrain must have dry sturdy ground,
two clear blocks, known allowed actual starting biome, and valid coordinates.

The default fallback for this **test candidate** is non-strict: if no verified
spawn is found, explicitly log `TMM safe spawn NOT CERTIFIED` and let vanilla
select its spawn. Strict mode instead aborts initial spawn. Do not count
either fallback as a passed exclusion check. Strict behavior, default search
budgets and optimized mode still require real-world acceptance.

## Source checks and provenance

Run from this directory with Java 21 and Gradle 9.2.1:
```sh
gradle --no-daemon clean build
```
Build runs the isolated pure-Java checks and native vanilla JUnit climate
control, not a Minecraft server. Test-only native Tectonic control requires
the exact SHA512-verified Tectonic 3.0.28 and Lithostitched 1.8.1 JARs in a
temporary directory, supplied via `-PtectonicAuditDir=/path/to/test-only-mods`.
See the dedicated PR CI workflow for URLs and hashes. Do not bundle these
JARs. The module's original first-party code uses the repository's MIT
licensing contract; no Nature's Compass or upstream code/assets were copied.

Prior evidence: native vanilla and pinned Tectonic registry controls at
2cfe1da56a66ef753ab2922b8b0f6b359efa62a9, run 46175531785, sampled five seeds
(424242, 42, 0, -1, 8675309), 34,820 column observations, 3,328 positive
detections, zero observed two-layer misses at 64-block stride. Actual Tectonic
noise settings were active, not a vanilla fallback. A synthetic clear disk
used 42,805,728 full-height vs 891,786 band samples (48x reduction); timings
are not native performance evidence. The initial-spawn implementation
compiled and 43 pure-Java regression checks passed in CI 46178874157.
Current exact-head checks are recorded on PR #851. Historical development
checkpoints, failures, pins and evidence are retained in #850/#851.

## Integration handoff (next authorized QA candidate)

The designated integration writer must select the module on the **latest**
integration baseline in `manifest/first-party-runtime.json`:
```json
{"directory": "compat/worldgen", "mod_id": "tmm_safe_spawn"}
```
Expected JAR `compat/worldgen/build/libs/tmm_safe_spawn-0.1.0-dev.jar`.
The standard first-party builder/metadata/license/dependency-closure checks
must include this module; no Packwiz external-mod pin or copied upstream
JAR is needed. Record the reviewed immutable source, PR and merge provenance,
reconcile integration source ownership, then include the exact module in the
next authorized test candidate. Do not confuse standalone module compilation
with its presence in the pack. No shared manifest is edited by this feature
branch; no server smoke, package publication or release is authorized here.

## Next-build acceptance (#850)

A — Verify exact candidate provenance, selected JAR/metadata/notice bytes,
new-world server config, `latest.log` selection (seed, exact coordinates,
mode, probes, terrain checks and elapsed time), absence of uncertified
fallback, and copied level.dat seed/spawn. Capture startup time and generated
chunk count. Run dense independent biome-boundary verification, using actual
generated surface biome palettes/height and the native generator, including
positive controls for both target IDs. `MinecraftBiomeBandAudit` is a test-only
callable probe for a loaded disposable world, not a registered command; wire
it through a separately reviewed runtime audit path when needed. The 64-block
sampled controls are not exhaustive distance proof.

B — In an authorized disposable world as OP, `/seed`, then
`/locate biome minecraft:frozen_ocean` and
`/locate biome minecraft:deep_frozen_ocean` give useful approximate discovery
checks from spawn. Record returned positions and actual horizontal distances
from the saved shared world spawn, not the player's scattered position.
A locate miss/approximate distance is not sufficient to certify the disk.

C — Create fresh worlds with the fixed seeds above (and targeted cold-ocean
controls), record loading time, ensure a safe land start and seed preservation,
verify the bonus chest on/off, reload without relocating the existing spawn,
and test spawn scatter/respawn and multiplayer. Check disabled/empty config,
strict/non-strict exhaustion, custom radii, flat/debug and world border with
disposable worlds. Do not apply test config changes to a player's live world.

Report source and actual gameplay acceptance separately. In-world hook
execution, boundary validation, compatibility with the complete pack,
performance, and fallback behavior remain runtime obligations.

## Infinity Cave / Tectonic compatibility (#864)

Restores native Infinity Cave fluid picker only for exact infinity_cave:overworld
noise holder with minY=-128, after Tectonic's constructor injection. Runtime
provider versions must match Infinity Cave 0.7, Tectonic 3.0.28 and Lithostitched
1.8.1; no new required dependency, upstream JAR modification, audit accessor or
terrain router change. Unverified versions skip with a diagnostic. Re-review
when updating pins. Fresh chunks only; no conversion of existing flooded terrain.
C1 audit run 46222062431: 245768 deep air and 1435 lava, all six gates passed.
Production native test checks transformed picker with exact pins, no server boot.
C3 and Tectonic-only matched surface control remain separate QA obligations.
See #837 and #864. Integrate the same tmm_safe_spawn module, not the audit JAR.
