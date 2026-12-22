# Roster removal dependency audit — 2026-12-01 (Phoenix)

Owner-approved #748/#812/#830, reconciliation of #828. Current base `8eb36228cc57c76e8c99be1286d2eb3e02a5a43f`, exact donor `71ef9906b7d58647d50587a7b9c2413463310f81`. No full build, installed gameplay, or existing-world upgrade performed.

## Historical installed native metadata

- Private warehouse `registry.zip`, installed build `2fb5d1cf11fb7c6e2ccaec5824c36698888ef956`, packaged baseline `a77d300d96a42ab229f41544c9c120e7cc2e0f38`. Retrieved from the documented owner-private Drive evidence location. Archive 137,673,782 bytes; extracted SQLite 573,648,896 bytes and SHA256 `e4567509b4485080d858a6a602334303ec973526b653dab830d6540fe4087798` verified.
- Read-only SQL: join sources and blobs for path exactly META-INF/neoforge.mods.toml or META-INF/mods.toml; zlib-decompress, independently verify each native source SHA256, parse TOML, examine every dependencies table for modId summoningrituals or multiplayerspawners (including spelling variants). 314 metadata files from 304 archive containers, 0 parse/hash errors, **0 declared dependencies** on either. Actual removed IDs resolved: summoningrituals (1.21.1-3.14.2), multiplayerspawners (2.0.2). This is a declaration audit, not proof of all optional dynamic code paths or saved-world safety.
- Complete untruncated Git tree comparison: all 254 current third-party pin blobs/modes identical to installed snapshot pack baseline. Newer first-party modules must be checked separately; current Garden release source commit b7d0c665abcd57fa0cf55939b7e15097674e706f native metadata template declares only Minecraft/NeoForge. Exact release binary verification remains normal first-party CI.
- Stronger Mobs Below 1.0.0, Enemy Echelons API 1.0.0 and GottschCore 2.5.0 previously verified by exact binary audit run 46099818625; candidate preserves those exact pin blobs. Infinity Cave incompatible original binaries not activated; preserve later separately integrated production fluid-picker correction and owner-held other worldgen providers.

## Remaining acceptance

Review exact active indexed text and first-party source references on reconciled candidate; current ordinary + exact combined checks. Fresh disposable world only: boot/no missing providers, ordinary spawner texture/activation (including Stray), Occultism Perpetual Life and Apothic Spawners, Lootr personal loot. Existing-world save migration not approved. No runtime PASS inferred.

## Reconciled source verification

[Run 46809664920](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/actions/runs/46809664920), job 143216396002 PASS on exact draft 321c31c83cd4b4720c27ba99495434f341f358ab. Trusted pinned helper verified ancestor, donor and base complete lock chains; three approved pins added, two old pins and one old config removed, 873 final index entries. Text scan of all indexed files and selected first-party source/build metadata returned zero matches for removed IDs/spelling variants. Garden exact release source template separately reviewed above. This does not prove optional reflection or save migration; disposable-world acceptance still required. Generated index SHA256 4baff72f845438041c2a1942a751da210b23c02f7e4815319c10671ed7529588, pack SHA256 c5a457caa2e974eaa8f055d7a155557aeb44c157d1ee62d5a74e234836357850. Exact Git blobs matched native report. No full build.
