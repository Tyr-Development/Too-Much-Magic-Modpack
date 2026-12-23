# Tyr Library — immutable external runtime

The [runtime manifest](../../manifest/first-party-runtime.json) selects [Tyr Library v0.3.0](https://github.com/Tyr-Development/Tyr-Library/releases/tag/v0.3.0) for both client and server. The [release receipts](../../docs/qa/provider-refresh-20261204.json) record the source, archive, asset and CI identities for Library, Progression and Economy.

Progression and Economy compile against 0.2.1. Each declares one required `tyr_library` dependency with range `[0.2.1,)`, ordering `AFTER` and side `BOTH`. Keep the three selections and their receipts together. Check the actual JARs for dependency closure, duplicate classes, the MIT license and the Epiphany notice before assembly. Gameplay QA remains pending.
