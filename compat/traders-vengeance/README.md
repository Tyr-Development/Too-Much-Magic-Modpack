# Trader's Vengeance — pinned external release

TMM consumes the published [Trader's Vengeance](https://github.com/Tyr-Development/Traders-Vengeance/releases) JAR selected by [the runtime manifest](../../manifest/first-party-runtime.json). The [QA receipts](../../docs/qa/provider-refresh-20261204.json) record the source, checks, artifact digest and previous pin. No local build or fallback is permitted.

The native ID is `traders_vengeance` (GPL-3.0-only). Both sides require Iron's Spells `[1.21.1-3.16.4]`. The JAR retains all 19 original resource blobs and the original license and notices.

## Prior cutover provenance

TMM first used [v0.1.0-dev](https://github.com/heatwaveqc/Traders-Vengeance/releases/tag/v0.1.0-dev), source [6c1de8f0e8384c12ea5ec516ec6899415bc5dbb9](https://github.com/heatwaveqc/Traders-Vengeance/tree/6c1de8f0e8384c12ea5ec516ec6899415bc5dbb9). Native ID `traders_vengeance`; GPL-3.0-only, original notices retained. Public verification [47022917563](https://github.com/heatwaveqc/Traders-Vengeance/actions/runs/47022917563), SHA-256 `723299805921111aa402765da394275ca52f9ea76a82cece11795e7c4f59418c`, 305585 bytes. The pack manifest controls exact fetch and verification; no local build or fallback. Release-audit hashes preserve reviewed original resources including Caliber Arms and minigun audio. The former TMM source is preserved in [51c8326af08c74f19bee6376f899a6182cd40c28](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/tree/51c8326af08c74f19bee6376f899a6182cd40c28/compat/traders-vengeance), with 83/84 matching files in the released upstream source; only README differs. All behavioral, multiplayer and fresh-world QA remains pending #648/#423/#274. Source/feature changes belong in the standalone repository.
