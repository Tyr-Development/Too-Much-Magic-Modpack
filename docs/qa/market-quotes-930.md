# Market coin quote review · #930

[The pricing correction](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/pull/930#issuecomment-7293099318) requires effective EMC for both default and pack stock. [#523](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/523#issuecomment-8074381426) includes native presets and Malum. [#1093](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/1093#issuecomment-8235977439) protects 13 first acquisitions. The preview prints review data only. It neither enables listings nor writes recipe or price data.

At integration `c51218aed290e18c23da2278344e56264bbb6d56`, checking all 285 JARs against their Packwiz download hashes and filtering JSON by recipe type `farmingforblockheads:market` gives 810 listings from Farming for Blockheads 21.1.14 and two from Malum 1.8.2. The pack adds 64. Those 876 raw outputs are distinct and miss all 13 exclusions. The block's own `recipe/market.json` is shaped crafting. There are 84, one and five preset files respectively, including overrides. Conditions and preset settings determine actual stock. Never treat those counts as live offers.

On an authorized QA build, collect the complete registry survey and [#47 census](emc-census-review.md) from one running server with the same ProjectE mapping and no reload between them. Verify the assembled SHA, provider hashes, preset configuration and startup multiplier separately. SHA labels are operator supplied. Use new scratch paths outside the pack.

```sh
python3 scripts/export_market_capture.py "$manifest" "$sha" "$tmp/market.json"
python3 scripts/preview_market_quotes.py "$snapshot" --market "$tmp/market.json" \
  --expected-source-sha "$sha" --expected-denomination-multiplier "$scale" > "$tmp/market-review.json"
```

Keep the original captures, digests and review together. The inputs must agree on SHA, map generation and registry. The tool verifies the shop receipt digest and both currency anchors. It uses the current positive ProjectE mapping for ordinary unmodified results and requires an effective single-item quote for food. Held foods never fall back to bare mappings.

* Each recipe ID retains its observed payment, output, preset, category and enabled state. Compare these with the proposed lot. `MarketMenu` uses one payment buffer. Limit payment and output to the smaller of 64 and the measured stack limit before running the shop BUY search (80% target, 75–85% bounds). Only physical `tmm:coin` is proposed. No penny substitution or automatic wallet charge.
* Missing, complex or oversized payments, modified or oversized results, missing values, duplicate enabled outputs and unresolved presets hold affected rows. Disabled rows stay visible. Investigate any protected listing, even disabled. A successful command can still report holds.
* Review every gap against loaded stock, resolved seed and sapling tags, the [18 draft identities](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/tree/c6d615ac7c94f621eb064ad91296fa18ea775405/kubejs/data/tmm/recipe/market) and individual controls including Aurum and growing edelwood. Gaps never generate offers. Reconcile provider conditions and untagged starters manually before proposing any stock changes.

Keep #930 pending the same-build captures, full enabled-stock review and in-game payment, output and restock checks. Run fixture checks with `python3 -m unittest discover -s tests -p 'test_market_quotes.py'`.
