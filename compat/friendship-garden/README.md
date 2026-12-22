# Garden of Friendship — upstream release consumer

Implementation, tests, and release authority now live in [heatwaveqc/Garden-of-Friendship](https://github.com/heatwaveqc/Garden-of-Friendship). TMM retains only the native module identity/version metadata and byte-identical license/notices for verification. The authoritative release pin is [manifest/first-party-runtime.json](../../manifest/first-party-runtime.json).

- Upstream tag: `v0.1.0-dev`, source `b7d0c665abcd57fa0cf55939b7e15097674e706f`.
- Artifact: `tmm_friendship_garden-0.1.0-dev.jar`, 51145 bytes, SHA-256 `1ef42bd56c4ae1999d410fe179c743ec907dcef7c035fd3393195bdbcddf83fa`.
- Previous TMM source: [immutable integration snapshot](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/tree/18b6b16eefc1aec1e6decf66ececd76c17f5b54b/compat/friendship-garden), original selection #537, acceptance #428.
- All prior local source, resources, tests and build/metadata files except this README matched the upstream tag by Git blob identity. Local executable source/build files are removed; no history/ref deletion.

The first-party runtime build stage downloads the exact release and rejects missing, altered, wrongly identified or unlicensed artifacts. Existing dependency closure, server JAR inventory, smoke byte equality and Prism expected-mod verification still apply. No local compilation or fallback for this module, no additional Packwiz pin, no new full build authorization. Future release upgrades must update the reviewed tag/source/size/hash, consumer version and license notices together. Revert this cutover PR to restore the historical local source if necessary; never silently fall back.
