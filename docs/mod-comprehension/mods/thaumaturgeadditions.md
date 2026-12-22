# Thaumaturge Additions · optional workshop extensions

**NeoForge 1.21.1 · 1.2.4 · December 22, 2026 · #1130**
[Parent walkthrough](thaumaturge.md) · [Research index](../handoffs/thaumaturge-research.tsv) · [Acceptance](../handoffs/thaumaturge.md)

The base chapter stands on its own. [#1087](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/1087#issuecomment-7925959097) proposes Additions and Lazy Cat together. Neither is present in the reviewed 931be3bf9 pack. These are candidate features only. Start with the parent’s dream, bookshelf, Thaumonomicon and normal research table. When the add-on is loaded, look for the new research category in the same book. There is no second starter book.

## What to try

The five most useful branches are a pickup signal, compressed ore processing, flexible ink, aura-fed lava and mobile equipment. Start with the first three as their parent pages become available. Keep the old tools and one ordinary ore batch for comparison.

| Research route | Setup and result | Test before relying on it |
|---|---|---|
| Hungry Chest → trapped version | At the Arcane Workbench combine a Hungry Chest and tripwire hook for 10 vis. Alternatively use seven Greatwood planks, a wooden trapdoor at top middle and hook in the center for 25 vis. Drop items beside it. | Watch a redstone indicator for a four-tick pickup pulse. Compare one item and a full stack with the sustained open-container signal. Check adjacent hoppers and the actual book link below. |
| Metal Purification → Compression Purification | Dissolve 40 Metallum and 40 Ordo for an iron batch, then use one raw iron storage block as catalyst for nine iron clusters. The archive has seven batch recipes covering iron, copper, gold, lead, silver, tin and cinnabar. | Confirm each material tag resolves and compare the final smelting yield to nine singles. The iron batch saves five units of each aspect against nine native single operations. |
| Research and Basic Infusion → Rainbow Scribing Tools | Infuse normal tools with the listed dyes, 25 Fabrico and 25 Ordo. The alternate grid recipe accepts the rainbow tool and a dye. | Check tool durability and the research table ink debit before and after refilling. Do not assume infinite ink. |
| Everfull Urn → Everburning Urn | Infuse the water urn with two nether bricks, two lava buckets, an Ignis crystal and obsidian, paying 40 Ignis, 20 Terra, 10 Potentia and 10 Fabrico. Place somewhere safe and test extraction. | The block stores 1,000 mB and has a five-tick work interval. Aura availability limits refill. The automatic filling setting defaults off. Verify fluid handler sides and the optional 25 mB push separately. |
| Void armor and Boots of the Traveler → Void Traveller Boots | Put Void Boots at the center, the previous travel boots, two void plates, Salis Mundus, fabric and leather outside. Supply the seven listed aspects. | Walk, step, jump and swim with and without the boots. Check repair, dye retention, fall behavior and Path equipment restrictions. |
| Warded Jars → Void Brain in a Jar | Use a Brain in a Jar with a Perditio crystal and 50 vis at the bench, or infuse a Void Jar with a brain, two spider eyes, a water bucket and 25 each of Cognitio, Sensus and Exanimis. | Drop experience orbs, not bottles in a hopper. Native pull range constant is eight blocks. It clamps storage to 2,000 XP and stops attracting when full. Verify near-cap losses before using it near a farm. |
| Elemental Effects → Salis Mundus focus | The proposed spell part supplies a dust action with complexity three and one occurrence per spell. Try it only after completing the book page. | Verify the part actually appears. Use physical Salis Mundus as the base route. |

### Two specific data mismatches

- The research record is `thaumaturgeadditions:salis_mundus_focus`. The spell part in `thaumaturge/spell_part/salis_mundus.json` requires `thaumaturgeadditions:focus_salis_mundus`. The inspected data contains no research entry at the latter key. Check whether registration supplies an alias before calling the focus usable.
- The trapped chest page references `arcane_workbench/hungry_trapped_chest`. The actual recipe paths end with `hungry_trapped_chest_shapd` and `hungry_trapped_chest_shapless`. A blank page would not by itself show the recipes are disabled. Test the 10-vis upgrade and the 25-vis direct craft independently.

Do not add either as a required task or patch them speculatively. Four additional entries require Traveler’s Backpack or Sophisticated Backpacks, each with its own bench and charger pair. Neither provider is selected. Leave those entries and optional JEI support out of the base route.

## Evidence and pack implications

| File inspected | Provider | SHA-1 |
|---|---|---|
| thaumaturgeadditions-1.2.4-NeoForge-1.21.1.jar | [1748112 / 10092608](https://www.curseforge.com/minecraft/mc-mods/thaumaturge-additions/files/10092608) | `42aa1d382595cd5f57a6844633fe9b4e38c8a0ff` |
| lazycat-1.4.5-NeoForge-1.21.1.jar | [1806291 / 9881805](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/1087#issuecomment-7925959097) | `35595e6ea99604271dd9cdcbc31d7178f7ede930` |

The two ZIPs passed CRC tests and match the owner intake. Additions declares NeoForge ≥21.1.265, Thaumaturge ≥1.1.1 and Lazy Cat ≥1.4.5. Lazy Cat is a library. Check `META-INF/neoforge.mods.toml` in both. For Additions see the 20 recipes, ten research entries, one spell part and English keys under the `thaumaturgeadditions` namespace. Bytecode anchors are EverburningUrnBlockEntity, HungryTrappedChestBlockEntity, VoidBrainJarBlockEntity, VoidTravellerBootsItem, SalisMundusEffect, HungryChestCapability and ThaumaturgeAdditionsServerConfig. The two apparent mismatches are static findings pending actual runtime testing.

**Pack tests.** Compare trapped chest insertion with Occultism extraction, confirm the XP jar cannot duplicate experience across chunk reloads and compare cluster returns including furnace bonuses, shop and EMC. Test the urn with normal fluid extraction before suggesting a free fuel loop. No optional providers, custom prices, integration hooks or new rewards have been selected. Re-evaluate on either hash change.
