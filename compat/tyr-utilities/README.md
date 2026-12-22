# Tyr Utilities — immutable external runtime

TMM #1036 selects [v0.1.1-dev](https://github.com/heatwaveqc/Tyr-Utilities/releases/tag/v0.1.1-dev), source `bd3f3a1fd8d754687d95d75264b70de9f8ada8d1`. Native ID `tmm_safe_spawn` retained, MIT, exact artifact SHA256 `17917331a98dc7af078615974b185a2fa95ffd408fdebde917c6889e5a2cd860`, 97676 bytes. Main CI 47473514703 and release staging 47474144549 passed (25 tests); actual staging artifact 15912809346 matched immutable published asset 835102988. All 16 exact provider locks match staged TMM pins, including cross-algorithm verified Botania 3.0.1 / Neo Vitae 1.1.55 bytes. Original worldgen 18/20 source/test blobs unchanged; changed constructor/metadata adds compatibility registrations. No local build or fallback. Old compat/worldgen is non-selected source/test evidence, pending workflow retirement.

## Coordinated Economy cutover — HOLD

Do not merge/assemble the candidate until overlapping legacy Economy hooks are retired and pack-owned tags/config are accounted for. All eight compatibility flags default false; the release has no consumer data tags. Preserve native capture/replication blacklists, embedded/reference storage tags, localization and native bag bridge, and enable approved existing behavior only alongside donor retirement. Confirm one provider for all 19 transferred mixins and Goety capability, retain existing Safe Spawn configuration and exact Infinity Cave picker behavior. No game acceptance.

## TMM pack-owned defaults

The candidate ships `config/tyr-utilities-compatibility.toml` (all eight previously active features enabled) and `defaultconfigs/tmm-safe-spawn-server.toml` (unchanged reviewed spawn policy). Six additive data tags are now Packwiz-indexed under `kubejs/data/`, five copied byte-for-byte from the frozen Economy donor and one existing identical Ars bridge. The strict QA target gate rejects embedded Economy while these features are enabled. Final release donor/ABI and runtime acceptance remain mandatory.

NeoForge SERVER config: ship the identical `config/tmm-safe-spawn-server.toml` global default and `defaultconfigs/tmm-safe-spawn-server.toml` world template; an existing world-specific override may take precedence. Fresh-world effective settings remain a runtime check.
