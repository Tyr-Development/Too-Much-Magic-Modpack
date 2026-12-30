# Eternal Candle consumer for #1115

These files stay outside the Packwiz index. Installed Utilities 0.1.4-dev lacks this ritual. Wait for an approved pin change to a verified [Tyr Utilities](https://github.com/Tyr-Development/Tyr-Utilities) release that includes the `CandleRitual` and `EnchantedCandle` adapters. Verify Occultism 1.227.0 and the unchanged filename `hexerei-0.5.0.3.jar` on both sides.

In that change, move the two files under this directory’s `kubejs/` into the matching live paths. Merge the four strings from `en_us.additions.json` into `kubejs/assets/tmm/lang/en_us.json`. Add the recipe and Dictionary entry to Packwiz and refresh the locks. Move the contract test to the live paths and replace its isolation check with a hash check.

The 60-second duration follows the common ink Foliot precedent. The preview shows water breathing. The custom ingredient and native ritual accept enchanted Hexerei candles with valid layers and preserve the real consumed item’s appearance, effect, particles, other multipliers and components. Plain and already eternal candles are excluded. No tick hook, new candle item or economy rule is required.

## Verification

- Run `python tests/test_eternal_candle.py`. The source check covers the three offerings, bound book, result, discovery entry and isolation.
- At the next authorized boot verify the ingredient codec and ritual factory on client and server. Inspect EMI and the Dictionary entry after learning the Foliot pentacle.
- Test potion, growth and sunshine candles with a custom base, tint and reduced height. Check a plain candle, a base alone, an eternal candle and a missing Stella as negative controls. Try two nearby enchanted candles with distinct effects. Check consumption of one matching candle, one Stella, one rod and the book. Compare all components before and after. Only one existing layer’s melting speed should change.
- Test a world drop and an empty overhead bowl. Light the result beside a normal control for a full melt interval. Verify effect refresh, extinguishing, relighting, break and replacement, chunk unload and save reload. Record any component loss through EMC or Replication under #47.
