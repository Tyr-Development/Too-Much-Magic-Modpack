# EMC census review · #47 and #523

After the authorized candidate has loaded and ProjectE finishes mapping, use the existing operator command `/tmm_economy audit_emc <integration-sha>`. Check the manifest, artifact hashes and startup multiplier against this build. The operator supplies the SHA label.

```sh
python3 scripts/audit_emc_snapshot.py "$snapshot" \
  --expected-source-sha "$sha" --expected-denomination-multiplier "$scale" \
  --previous "$prior" --previous-denomination-multiplier "$prior_scale" \
  --output review.json --enforce
```

Omit both previous options on a first run. Use an unpacked, complete snapshot for each input. The November 26 archive used unit scale 1 and a 64-EMC coin. A change in a coin's underlying value differs from a change in the denomination multiplier. Compare base values as rational numbers to retain fractional differences.

* `review_flags` includes registered zero and unmapped items, namespace, the category in `manifest/emc-coverage-policy.json` for approved exceptions, and known ordinary crafting routes. Check the protected positive list independently. Unknowns and protected positives fail enforcement. Never assign EMC from this report.
* `food.top_foods` and `food.top_menu` rank the most expensive default foods and eligible daily candidates separately. The price is the ceiling of effective unit EMC times the food multiplier divided by measured coin EMC. A candidate may or may not appear today. Older tagged receipts without per-stack quotes have provisional bare-map rankings. A held component quote never uses a bare fallback.
* [Economy #49](https://github.com/Tyr-Development/Tyr-Economy/pull/49) adds effective stack facts and ordinary crafting details to the existing shop receipt. Until the next verified artifact, expect less evidence. Inspect `food.crafting_by_output` for the result count, resolved alternatives, returned items and net batch value. An empty return means consumption. A tool returned intact costs zero. Unknown prices leave the comparison open. Check high values against ingredient roots and special effects. Cheaper alternatives, custom machines, special recipes and unsupported components require separate verification.
* Follow cheesecake through sugar, cheese and batter. Verify the honey tag, cane, beetroot and any additional sugar recipes, the eight-unit yield, salt and water, two batter portions, reusable tools and bottle/bucket credits. Compare with the mapper result and exclusions. A missing input alone cannot prove a mapping bug.

Historical replay of `20729a369e6f811730cea04cadfd12f265c96424` found 27,125 items, 0 mapped zeros, 15,715 unmapped and 15,695 unresolved under this policy. Its food registry had only honey bottle in `c:honey` and sugar in `c:sugar`. At 48 EMC for honey and 1 for the returned bottle, eight sugar would represent 47/8 before rounding. Sugar was absent and cheesecake mapped to 31. The archived registry had 2,634 default foods. Tear Popsicle mapped to 4,105 and Soft Serve Sniffer Egg to 2,048. Those historical values neither establish current eligibility nor identify a winning recipe.
