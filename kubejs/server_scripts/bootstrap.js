// Too Much Magic: pack-wide acquisition guards; no progression overrides.
// Replication 1.21-1.2.7 (upstream 8482d3e995c6185ea760251f0140ceab0b3e8328)
// consumes these exact native tags in IdentificationChamberBlockEntity and
// DisintegratorBlockEntity. This does not create matter mappings or recipes.
// Keep this explicit roster synchronized with manifest/emc-coverage-policy.json
// and the approved Curious Scroll catalogue; no prefix or spellbook exclusion.
ServerEvents.tags('item', event => {
  if (!Platform.isLoaded('replication') || !Platform.isLoaded('tyr_progression')) return;
  const scrolls = [
    'tyr_progression:curious_scroll_curio',
    'tyr_progression:curious_scroll_ring',
    'tyr_progression:curious_scroll_body',
    'tyr_progression:curious_scroll_necklace',
    'tyr_progression:curious_scroll_charm',
    'tyr_progression:curious_scroll_head',
    'tyr_progression:curious_scroll_hands',
    'tyr_progression:curious_scroll_belt',
    'tyr_progression:curious_scroll_back',
    'tyr_progression:curious_scroll_feet',
    'tyr_progression:curious_scroll_bracelet',
    'tyr_progression:curious_scroll_an_focus',
    'tyr_progression:curious_scroll_brooch',
    'tyr_progression:curious_scroll_klein_star',
    'tyr_progression:curious_scroll_transmutation_tablet',
    'tyr_progression:curious_scroll_pin',
    'tyr_progression:curious_scroll_mount',
    'tyr_progression:curious_scroll_poppet',
    'tyr_progression:curious_scroll_face',
    'tyr_progression:curious_scroll_pigment_palette',
    'tyr_progression:curious_scroll_bundle'
  ];
  for (const id of scrolls) {
    event.add('replication:cant_be_scanned', id);
    event.add('replication:cant_be_disintegrated', id);
  }
});
