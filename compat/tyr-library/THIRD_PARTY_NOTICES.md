# Attribution and third-party boundary

**By heatwaveqc, ChatGPT, and the Tyr Library contributors.**

The MIT grant applies to original Tyr Library software and associated documentation where its contributors have authority to license them. It does not override third-party rights, notices, or prior grants. AI-assisted contribution credit does not assert legal authorship or copyright ownership or add conditions to MIT.

## Reviewed source provenance

- Original shared module: [Tyr-Development-Standards #9](https://github.com/heatwaveqc/Tyr-Development-Standards/pull/9), initial source commit `fab267cef0167744530c105b99212f3007499efc`; donor snapshot `7a1f038f891c387f261d2ccf3abae81ebbf0fa70`, `libraries/tyr-library`.
- History-preserving import: [Tyr-Library #1](https://github.com/heatwaveqc/Tyr-Library/issues/1) and [#3](https://github.com/heatwaveqc/Tyr-Library/pull/3), with exact donor tree and retained ancestry.
- Review baseline: `523e26f74c6cd90fffbbb4bfca9efc5e7696510d`. Reviewed all eleven production Java files, one test Java file, localization JSON, native metadata and Gradle configuration. The module's own discovery and adapter code uses external APIs; no embedded third-party source notice or third-party asset was identified in this bounded inventory. This is a source/provenance review, not an independent legal determination of ownership.

## Dependencies (not redistributed by this module)

| Dependency | Version / identifier | Boundary |
| --- | --- | --- |
| Minecraft | 1.21.1 | Game/platform; not included in the module JAR |
| NeoForge | 21.1.265 | Platform dependency; not included |
| JEI | Modrinth `iv3KiVkE` (19.64.0.455) | Optional compile-only API; not included |
| EMI | Modrinth `5sIPA1To` (1.1.24) | Optional compile-only API; not included |
| JUnit Jupiter | 5.11.4 | Test dependency; not included |

All upstream software, names and marks remain subject to their own terms. This notice grants no permission to redistribute them. Verify the exact candidate archive contains only intended module classes, resources and notices before any distribution. Incoming migration code requires its own provenance/rights review and applicable retained notices.

Owner's MIT decision: [Standards #28](https://github.com/heatwaveqc/Tyr-Development-Standards/pull/28); attribution convention: [TMM LICENSE.md](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/blob/main/LICENSE.md). This correction does not enable release staging, publication, dependency cutover or runtime testing.

## Shared configuration extraction (Library #4)

ConfigurationPublication.java and ConfigurationPublicationTest.java are package-only relocations from Too-Much-Magic-Modpack `compat/progression` at `e7caf21970fa4b8d0d7df9d9bb219ee4d53aa202`, source blobs `6247ad7f1b4e16b43c3808e5e99600c50fc87591` and `5473ae7e9a337881c5a526bd614d083d48c252f1`. RegistrationCatalog is new original implementation informed by the donor CapabilityRegistry pattern (blob `19d69fcc61554b2bd45d0956c19c01647828230b`), not third-party source. The Progression donor's notices do not identify these classes as imported upstream code. Preserve the original module's MIT grant below; no other donor code/assets are bundled. Review exact source and archive before distribution.

```text
MIT License

Copyright (c) 2026 Too Much Magic contributors

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

```

## Optional provider metadata extraction (Library #4)

Original Tyr loader metadata adapters derive from the Progression and Economy exact-source examples listed in docs/optional-provider-contract.md. No upstream provider classes or assets copied. Existing TMM MIT notice above retained; no new redistributed dependency.

## Live registry evidence and protection extraction (Library #4)

ProtectionGuards is a package-only relocation from Tyr-Progression `f8590e61f10a4c9b484e4daa1c6768209c8e873c` blob `ed01c95aceef6a7d0e6180aa7a516baa8bdf0f22`, under retained TMM MIT notice above. RegistryMembership adapts the live registry membership pattern from PlayerConditions.java (blob `7bf13870f4d632b9badc452f54dc462381e7567b`), itself adapted from HaooooZhang/Epiphany revision `1cbffb31ef4474fec73d66f1a888b4db27c4a71d`, BiomeCondition.java. Original MIT license retained in third_party_licenses/Epiphany.txt, included in the JAR. Original TMM contributors 2026 modifications and Tyr Library credit retained. No provider classes/assets redistributed.

## Cooldown and native invocation extraction (Library #4)

Original Tyr mechanics adapted from Progression fe5aad82ed5b9afabf8a2364dffe5bbe194ba5bc, exact donor blobs 3028961cb7a0d073d6367d90e56ea4bc2e9d556c, b0570091b4839e87899be8668700290c3f69ed1b, 243a08cdb5403f00a3df30aef98747c156fca703, 3ce377d4a941ebce2221b62b7d2feb67858ce222, 3601cd48edeff8140570fb6c84cc778584e2eff8. Source paths and consumer evidence in docs/cooldown-and-native-receipt-contract.md. Retain the original TMM MIT notice above; no additional third-party dependency, code or assets.

## Bounded area scheduling and owned attribute projection (Library #4)

Original Tyr mechanics adapted from Progression `b441e868a4b9a7c37e11df84b9318ff8761d4752`: foundation/AreaScheduler.java (e3deacfdd32491743053426798cea69bab35d319); foundation/AttributeProjectionPolicy.java (9f1701c2c541073965ac48af6e632d8be3fb2e1f); runtime/AttributeRuntime.java (124100a78952253d8d054e7d949ec50094d31238). Source and ownership boundaries documented in docs/attribute-and-area-contract.md. Retain original TMM MIT notice above. No AttributeCap or third-party adapted implementation moved in this pass.

## Condition and comparison extraction (Library #4)

From Tyr-Progression `ba4fa17b98247886db520217aaf61974c1c06da8`: Condition.java (35c43ba869a932abd8acff06be9a8169df21afde); Comparison.java (e41bcc5c6662c178bfa1f273619b29e52ece07f1); PlayerConditions.java (dfe4fb2b59321ef827ddba913c563c9136e149de); ContextConditions.java (0ebe98e9694d381534eb5ec3281d622763608082); ConditionSpec.java (56cf37fdf06eb453b51370456d8e64582609e8a9); EnvironmentalMath.java (1d4b6aa6dcca17d600dcbc727b20e6b5a7cb6bde). Condition, Comparison and PlayerConditions package-only relocations retain upstream Epiphany MIT headers, exact revision 1cbffb31ef4474fec73d66f1a888b4db27c4a71d, and bundled third_party_licenses/Epiphany.txt; original TMM modifications and MIT notice retained. NativeContextConditions and bounds/registry adapt original Tyr mechanics. See docs/condition-contract.md. No new third-party dependency.

## Native observations, state and transaction extraction (Library #4)

Original Tyr mechanics adapted from Progression bfabe2dbf2aead93c84fada49fb9ff672853ac9a; exact paths/blobs in docs/observation-state-transaction-contract.md. Existing TMM MIT grant retained. No native provider classes or assets copied; no new redistributed dependency.

## Damage attribution (Library #53)

By heatwaveqc, ChatGPT, and the Tyr Progression and Tyr Library contributors.
Adapted from [Tyr-Progression 951c3cda45df628a1985a7a5fe466c17fa8d25b9](https://github.com/Tyr-Development/Tyr-Progression/tree/951c3cda45df628a1985a7a5fe466c17fa8d25b9/src/main/java/io/github/heatwaveqc/tyr/progression), under the Too Much Magic MIT notice above.

- foundation/NativeAttackScope.java (blob ea1fc6c22b2629a4a0ccaa0c50954b1ce326ce16)
- mxp/hooks/MahouBoundaryDamage.java (blob dd3e4599b777bcd775b3315f709a7121477a5950)
- mxp/mixin/MahouBoundaryDamageMixin.java (blob 97b6c5411c9df443e9724c4b69299278bf7992df)
- mxp/mixin/MahouTerminalDamageMixin.java (blob 6a0c701ff1e5da22ae0b99eb231f748d64c05b92)
- runtime/OwnedMagicDamage.java (blob faa530d12fd901076dfabfc647ad12bb4dc6ebcc)

No Mahou Tsukai or Ars Nouveau implementation or assets are distributed here.
