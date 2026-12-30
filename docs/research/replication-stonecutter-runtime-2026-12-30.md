# Replication stonecutter review

[Donor #565](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/tree/b91e9bc27a563a2337d35c651ea6cd3548e19500) is staged offline only. [#448](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/448) covers every effective stonecutting result, even with alternate recipes. Each native tag retains its 21 Curious Scrolls and the Pardon Scroll from [#523](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/523), plus one reference to `#tmm:replication/stonecutter_outputs`. No runtime files or Packwiz entries change.

## Frozen reproduction

Run from the pack root. Supply the exact [Replication 1.2.8 file](https://www.curseforge.com/minecraft/mc-mods/replication/files/9629335) in `REPLICATION_JAR`.

```sh
python3 scripts/build_replication_stonecutter_runtime.py \
  --capture docs/qa/surveys-2026-11-18/runtime-capture.json.gz \
  --catalog-dir docs/research/replication-stonecutter-catalog-2026-11-23 \
  --replication-jar "$REPLICATION_JAR" --output-root "$(mktemp -d)"
python3 -m unittest discover -s tests -p 'test_replication_stonecutter*.py'
```

The November 18 capture reproduced 2,503 recipes, 1,720 distinct outputs and four explicit overlaps. The canonical tag and difference recipe match the donor byte for byte. The JAR matched the [Packwiz SHA-512](../../mods/replication.pw.toml). All 223 native matter recipe IDs were present. The native `data/replication/recipe/matter_values/c/tags/stones.json` has SHA-256 `9976fa07b498d8c980bf5050b9283af1f189373f2980ae47e570a76f2497d8a3` and still gives two earth. The staged difference preserves that value for remaining stones.

## Current input still required

Only the digest-locked November 18 capture can replay without matter payloads. The [November 25 census](../qa/thanksgiving-2026-11-25/collection/README.md) recorded 1,775 outputs but cannot establish effective anchor inputs. Keep [#565](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/pull/565) pending the [queued live capture](../qa/LIVE-TEST-INCLUSION-REGISTER.md).

On the next authorized test, record build and provider hashes and export a single error-free schema 1 survey with RecipeManager result IDs and counts, resolved item tags and every live matter recipe. Each matter row needs its serialized `payload` object with `type`, `input` and `matter`. The [operator-gated registry helper](../../scripts/qa-surveys/server_scripts/tmm_registry_capture.js) now records result summaries including empty stacks. It invokes the pinned `MatterValueRecipe.CODEC` only for this provider’s matter type. The generic recipe codec stays disabled. The helper stays outside Packwiz.

With the authorized export and its adjacent shards, run the following from the repository root using unused output paths. Supply the actual manifest path in `CAPTURE` and the full verified integration SHA in `BUILD`.

```sh
python3 scripts/export_replication_capture.py "$CAPTURE" "$BUILD" observed.json
python3 scripts/build_replication_stonecutter_catalog.py --capture observed.json --output catalog
python3 scripts/build_replication_stonecutter_runtime.py --capture observed.json --catalog-dir catalog \
  --replication-jar "$REPLICATION_JAR" --output-root "$(mktemp -d)"
```

Missing tags, missing native payloads and partial exports remain blockers. A build label alone cannot prove installed-file identity. Regenerate the #561 catalog from those same bytes and run the staging command with the matching JAR. Review recipe, output and anchor deltas before any integration. Test native difference decoding, scanning, disintegration, learned and infinite printing, in-flight reloads, ordinary stone, Nether Stars and Totems on an authorized candidate.
