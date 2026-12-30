# Tyr Library — immutable external runtime

The [runtime manifest](../../manifest/first-party-runtime.json) selects [Tyr Library v0.4.0](https://github.com/Tyr-Development/Tyr-Library/releases/tag/v0.4.0) for both client and server. The [release receipts](../../docs/qa/provider-refresh-20261204.json) record the source, archive, asset and CI identities for Library, Progression, Trader’s Vengeance and Economy.

Progression 0.1.11-dev and Trader’s Vengeance 0.1.3-dev use Library `[0.4.0,)` for damage attribution. Economy 0.1.5-dev retains its 0.2.1 compile lock and `[0.2.1,)` range. Each dependency is required with ordering `AFTER` and side `BOTH`. Verify dependency closure, duplicate classes, the MIT license and bundled notices before assembly. Gameplay QA remains pending.
