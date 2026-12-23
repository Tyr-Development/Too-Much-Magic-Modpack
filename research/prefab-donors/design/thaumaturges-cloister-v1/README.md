# Thaumaturge’s Cloister

Original TMM design for #1137. By heatwaveqc, ChatGPT, and the TMM contributors.

**Activation dependency** — Include this catalog change only alongside the verified base mod from [#1087](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/1087#issuecomment-7925959097). The design uses Thaumaturge 1.1.1 for NeoForge 1.21.1, SHA-1 `4709549ec4f0dc3b185095a8f4f7d30bd8108675`. No Additions or Lazy Cat dependency. An ordinary catalog references every house unconditionally.

## First visit

* Enter at the north arch. The west study has a shelf, two Wood Tables and a bed behind the partition. Use the tools in the Research Table barrel on the adjacent pair. That set stays in the desk. Take the second set and paper from Research Notes.
* Bring your own Vis Crystals. Sleep, then follow First Steps. Use the bowls, flint and redstone in the east wing for Salis Mundus. Convert the shelf and one crafting table. Leave the other table available. Craft and use the Thaumometer yourself.
* In the stone laboratory, the empty cauldron rests on a removable support. Put heat below the crucible when you learn alchemy. There is a separate filled cauldron, a bucket and eight glass phials.
* The 15 by 15 courtyard centers on X18 Z13. The two rings and inlaid diamond mark the axes for a future infusion setup. No pedestals, matrix, crystals or research flags supplied.

## Source and checks

The generator writes a vanilla structure with local grade Y0, size 37 by 13 by 29, front north. Rebuild via the pack's [native catalog converter](../../../../compat/tyr-prefab/tools/convert_tmm_catalog.py) with nbtlib 2.0.4. It runs the generator in temporary storage and applies the [equipment list](../../starter-kits.json). The original eighteen Custom Addon previews are separate. The catalog guard uses a synthetic inverted corner for this new design.

Progression [0.1.5-dev](https://github.com/Tyr-Development/Tyr-Progression/blob/b7d224603e40b4b91f6a1e3c9cfd0d64753156dc/src/main/java/io/github/heatwaveqc/tyr/progression/runtime/RegularHomePower.java) accepts the unnamed personal reward. Its legacy named aliases cover only the original designs. The installed Tyr Prefab catalog owns the actual choice.

C04 manual QA needs the same provider and catalog on both sides. Check each rotation, doors and bed colour, table conversion, retained tools, the first research note, dream and first scan, crucible clearance, night lighting and two players' independent claims. Test paid placement, obstructed retry, relog and the unchanged Generic options. Geometry tests do not establish in-game multiblock behavior.
