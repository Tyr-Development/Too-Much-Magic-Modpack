# Starter equipment · #1137

A personal graduation grants one native blueprint. Read the focus labels in the reward list, then select the actual house by name in Prefab. Custom supplies live in the structure itself. The two stock chest controls are disabled for custom designs. A normal paid placement builds the same house. No second reward, login kit or team-wide grant is involved.

[Starter kits](starter-kits.json) specifies each addition by local XYZ, item ID and quantity. A named barrel uses an empty barrel block. The other entries extend authored chests. The empty list for Castaway’s Retreat preserves its stocked fishing kit byte for byte. Use the [current catalog](../../config/tyr_prefab/houses.json) for the installed names and the [choice manifest](../../manifest/starter_home_choices.json) for the quest labels.

Full-block vanilla windows use unlit, solid clear Crystalix. Plain windows keep the transparent default. For stained windows, [Crystalix 3.0.3 selects the translucent colored texture](https://github.com/SathLabs/Crystalix/blob/83caab31c9336fa2c5a3dd189b16ad0811a72be9/src/generated/resources/assets/crystalix/blockstates/clear_crystalix_glass.json) with `transparent=false`. Each `crystalix:glass_tile` stores the original dye's RGB as an integer in `color`. Thin panes, Neo Vitae blood glass and the Lodge’s illuminated glass keep their original states. The preservation fixture records the original materials in block order. During C04 check the mixed plain and gray windows at Witch’s Manor, tint after relog, visibility, collision, night lighting and the Forge pane joins.

## Coverage and first action

| House | What to try and what to earn |
|---|---|
| Adventurer’s Inn | Dry grain for Brewery, set up Sweet Cakes and retain the three existing kegs. Craft the Book of Skills from the materials in the smithy so Improvable Skills can recognize the craft. |
| Arcane Forge | Take the Forbidden & Arcanus gavel to the forge. Activate the Clibano yourself. Gather mob parts for Reliquary and the Elder Dragon Bone for Dragon Survival. |
| Arcane Sanctum | Take the Totemic knife, staff, flute and drum to the cedar grove. Primal Magick starts with a real shrine, dream and wand. Keep the bookshelf and ritual square clear. |
| Castaway’s Retreat | The rod, fillet knife, tackle box, Palm Bar and Mini Fridge already support Aquaculture and Beachparty. Find Aquamirae’s ship graveyards at sea. |
| Celestial Observatory | Prospect for Astral Sorcery, make the Aurorian gateway around the supplied mirror and build an Aura Cascade drop above the east auxiliary pad (X55 Z54). The furnace needs power. Earn the quartz for nodes. Enigmatic Legacy starts with personal rewards. Aether, BetterEnd and Eternal Starlight need their own travel and materials. |
| Chromatic Manor | Use the Pastel brush with the existing pedestals. Harvest amethyst for Hex Casting and earn the Charged Crystal for a staff. |
| Dark Citadel | Take Goety’s Cursed Infuser to a real spawner. Eidolon needs pewter and Tombstone needs Grave Dust. Dive Into the Abyss requires the Warden encounter before its later equipment. |
| Dwarven Foundry | Prospect with the Embers gauge. Swap Theurgy vessels over the brazier. Map the descent for Alex’s Caves and keep digging for Voidscape. The optional shaft ends above bedrock. |
| Elven Garden | Fill Botania’s Petal Apothecary. Gather petals and earn Livingwood. Extra Botany shares the start. Leave the Feywild patron choice, Twilight Forest catalyst and Bumblezone hive trip to the player. |
| Farmer’s Homestead | Use the Farm & Charm mincer to turn wheat into flour for Bakery. Use the separate Oak’s Delight press. Groom a SWEM horse by the barn. Addendum, Scarlet Springs and Unicorn Academy share the paddocks. Shear wool for the Winter Overhaul and Golem Overhaul projects. No animals supplied. |
| Hearthkeeper | Make Roots Classic preparations with the existing mortar and pestle. Try the Furniture blueprints. The existing lead supports Critters and Companions, Ribbits and Ghosts without granting captured companions. |
| Mage’s Academy | Preserve the complete Iron’s kit, scroll data and stations. Find Scriptor’s writing table and casting lectern in the study and Inkbound tools upstairs. Find tomes, research Ages and collect Apotheosis Gem Dust yourself. |
| Summoner’s Lodge | Make a basic Psi CAD at the assembler and convert the dust. Use the Occultism knife and flint and steel for tallow and Spirit Fire. Earn Third Eye. |
| Sanguine Temple | Use Mahou Tsukai’s hammer and dagger. Neo Vitae begins at the installed Ara Vitae. Mine a Dark Gem and craft EvilCraft’s extractor. Einsargen shares the blood workshop provisionally. |
| Spirit Shrine | Bring Refined Soulstone to the supplied iron and sticks for Malum’s Crude Scythe. Gaze shares the spirit altar. |
| [Thaumaturge’s Cloister](design/thaumaturges-cloister-v1/README.md) | Join the two Wood Tables with Scribing Tools. Keep the spare set for notes. Discover crystals, dream and convert the shelf and workbench yourself. |
| Witch’s Cottage | Collect fumes in fired Enchanted jars. Use the separate HerbalBrews kettle, stove and cauldron for tea and infusion. |
| Witch’s Manor | Take fired Witchery jars to the iron oven and the bone needle to the taglock route. Forbidden Magic shares this start. Set up the east wing’s Hexerei cauldron with heat below it. |
| Wizard’s Tower | Cast from the Ars Nouveau Novice Spell Book. The scribe’s table, imbuement chamber and two source jars support the base mod and its add-ons. |

Draconic Evolution, CC, ProjectE and Replication are exempt. Artifacts, Relics and Reliquified Artifacts start with loot. No display room or free drops. Follow #1087 for the separate Thaumaturge dependency.

## Verification

The conversion command in [Tyr Prefab](../../compat/tyr-prefab/README.md) applies equipment after rebuilding the historical donors. The old Custom Addon QA previews stay historical. With nbtlib 2.0.4 installed, run the following from the pack root.

```sh
python3 -m unittest discover -s compat/tyr-prefab/tools -p test_convert_structure.py
python3 -m unittest tests.test_prefab_catalog_bounds
python3 scripts/validate_quests.py
python3 scripts/validate.py
```

The tests read shipped SNBT, check container positions, slots and adjacent standing space, then strip only the specified additions in memory. All prior content must match the original BUG-059 digests. Each new digest also freezes the equipped version. Check generated versus shipped JSON after decompression because gzip headers can vary by platform.

C04 needs a fresh disposable build. Place each custom design in four directions. Test enabled Generic variants, optional bed and chest settings, the Foundry shaft, full inventory, obstructed retry, a paid blueprint and two teammates claiming independently. Reopen storage after relog and try each first action. Check inventory advancement credit separately from craft or placement credit. Check entrance lighting without disrupting the Citadel farm. These remain manual gameplay checks.

## C04 exterior access · #1137 and #804

The [native conversion](../../compat/tyr-prefab/tools/entrances.py) fills 29 exterior openings in ten designs. The Clibano annex, Sanctum, Observatory, Elven Garden, Temple quarters and Shrine use wooden doors with plank frames. The broader Citadel, Foundry, Academy, Temple and Shrine arches use fence gates. Witch’s Manor uses gates over its cellar stairs, where a door lacks full support. At Spirit Shrine the garden reaches the stairs from the side, so both landings need closures. Leave the open ritual plots, decks and gardens usable.

The [catalog tests](../../tests/test_prefab_catalog_bounds.py) check matching halves across all designs, examine approaches from both sides of each added opening and search for walking-plane exits with the entrances closed in each rotation. The geometry guard strips only the declared states and checks the prior equipped digests. The [conversion report](../../docs/qa/TYR-PREFAB-804-conversion-report.json) covers all 19 native designs. Decoded inventories contain 34 stocked barrels or chests across those designs. Preserve the school supplies and the disabled custom chest controls per [Tyr Prefab #41](https://github.com/Tyr-Development/Tyr-Prefab/issues/41). The pack already pins v0.1.2-dev with the pane and bed color fixes.

### Placement repro for the Christmas report

“Wizard’s School” does not identify a unique catalog entry. Record the exact choice, origin, facing, server message, item count and claim status. Start with a flat, loaded and editable site, click within eight blocks and compare both possible entries. These inclusive offsets are relative to the placement origin for a north-facing build. Rotate the rectangle around the origin for the other directions.

| House | X | Y | Z |
| --- | --- | --- | --- |
| Mage’s Academy | −23 to 23 | −1 to 31 | 1 to 36 |
| Wizard’s Tower | −22 to 22 | −1 to 56 | 1 to 43 |

On a disposable site put a chest just inside the far corner, including an omitted cell if available. [The placement check](https://github.com/Tyr-Development/Tyr-Prefab/blob/05e32470cfe23a0098966cefb26187ac64e8a677/src/main/java/io/github/heatwaveqc/tyr/prefab/NativeCatalogHouse.java) scans the whole rectangle for block entities and unbreakable blocks. Expect rejection before construction with the item retained. Remove the chest, retry and check one consumption. Repeat with a denied claim and with a clear site in each direction. The original failure cause remains unknown.

### Night checks

A conservative screen sampled 315 distinct two-air-block approaches with non-air support beside beds and stocked containers. Propagating through explicit air only, subtracting one per face, left 15 approaches without a light path. Sources were lanterns and lit Crystalix at 15, torches at 14 and soul lanterns at 10. The pinned Crystalix 3.0.3 glass emits 15 only for the `light=light` state, including the Lodge glazing. This screen excludes skylight, terrain and propagation through non-air blocks. It cannot certify spawning or identify every dark floor.

| Live priority | Flagged approaches | First local XYZ |
| --- | ---: | --- |
| Adventurer’s Inn | 7 | 12, 7, 17 |
| Farmer’s Homestead | 6 | 15, 3, 5 |
| Dark Citadel | 2 | 38, 13, 15 |

Check actual block light, door swings, gate clearance, both Shrine steps, cellar access and mob paths on ordinary terrain at night outside sanctuary protection. Keep the Citadel farm separate. The screen leaves lighting and spawning behavior unchanged pending live findings.

### December 30 roster cross-check

The [classification and housing review](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/1137) covers 19 designs. L_Ender's Cataclysm is Substantial and shares the Dark Citadel under the existing build specification. Its eight locator Eyes are branch-specific. Keep their native acquisition and boss progression. The four new gameplay pins have no separate Major or Substantial assignment.

| Addition | Where to start |
| --- | --- |
| Wither Skeleton Tweaks | Dark Citadel. Combine nine earned fragments into a skull. |
| Samurai Dynasty | Mage’s Academy. Blast iron to start making steel. |
| Wizard Samurai | Mage’s Academy. Use the Iron’s staff, copper spell book and stations. The high-tier katana still needs a Nether Star. |
| Flowerary | Elven Garden. Start with the bucket and shears. Use three panes to make the pollen jar. |

Client graphics, resources and provider libraries add no school. This review leaves the 34 stocked containers unchanged. Optional starter chests remain off under Tyr-Prefab #41.
