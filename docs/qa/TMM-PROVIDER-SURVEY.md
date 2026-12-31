# TMM standalone provider survey — bounded pilot

Owner-directed scope: #431 / #975, related Standards #94 and its separate draft #105. This is an isolated TMM metadata/consumer impact pilot, not adoption of the unfinished generic framework. Keep the existing embedded Economy donor and compile-classpath helpers unchanged until the standalone product and pack integrator reconcile removal. This script imports only an existing TMM pack-lock validator, not Economy.

Run in a clean exact checkout of the candidate pack:

```sh
python3 -m unittest discover -s tests -p test_survey_third_party_versions.py -v
python3 scripts/survey_third_party_versions.py --output /tmp/tmm-provider-survey.json
```

Use the locally configured CURSEFORGE_API_KEY environment variable only on trusted reviewed source, never on unreviewed PR code. Missing credentials, unresolved identity, unknown side or dependency and malformed provider data are visible holds. Use --require-complete for a nonzero incomplete-survey exit. The PR public metadata workflow deliberately has no credentials. Its success means the report was generated, not that the roster is complete. The report accounts for all indexed mod metafiles (not manifest intent), has exact source/index/roster identities, provider current/new stable publication-order candidates, exact filenames/file IDs and advertised hashes, declared dependency edges/holds, and local first-party filename/native-ID evidence. No automatic upgrades, provider switches or new dependencies.

Provider API dates do not prove semantic version ordering. CurseForge SHA1 and Modrinth SHA1/SHA512 are advertised metadata only; independently download and verify approved selected artifacts against official hashes, native metadata, real dependency constraints, exact side and ABI before editing pins. The script does not download JARs or compute new artifact digests, does not resolve cross-provider aliases or Maven ranges, and does not claim standalone consumers have been rebuilt. Unknown cases must stay held, including custom source and any prerelease baseline. Verify first-party Gradle/mixin/provider contracts against exact standalone commits and coordinate with integration writer. Review coupled upgrades together, preserve pack roster and rollback, then relock under existing procedure. No full assembly, server boot, Prism package or release authorized by this survey.

Baseline at claim: 3b624a852564d814e68fdba3bd0a052eebba7885; Minecraft 1.21.1, NeoForge 21.1.265, Java 21; historical partial update evidence in #431 comment 7420741265. Full live survey and exact verified target pins are pending provider execution/independent binary checks. No changes to mods, manifest, pack/index locks or Economy donor in this PR checkpoint.
