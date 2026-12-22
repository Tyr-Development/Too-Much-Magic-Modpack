# Thaumaturge · from a cave crystal to the Outer Lands

**1.21.1 NeoForge · 1.1.1 · December 22, 2026 · #1130**
[Research and recipe index](../handoffs/thaumaturge-research.tsv) · [Quest map](../handoffs/thaumaturge.md) · [Optional Additions](thaumaturgeadditions.md)

**Start here.** Pick up a loose Vis Crystal, sleep and wake, then use Salis Mundus on a bookshelf. Your first practical experiment is a light that can heat your next batch of alchemy. You can stop there, learn to cast, automate the workshop or follow a much more dangerous trail into the Outer Lands.

**Evidence status.** Checked the exact candidate archive. The [integration snapshot](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/tree/931be3bf9e51f0383a59e8bf46765bc4239ad36c) has no selected provider in the active manifest, Packwiz index or integration sources. No Thaumaturge-specific pack override appeared in config or KubeJS. The older registry snapshot has static references only. [#1087](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/1087) owns selection. All instructions below describe native behavior pending a matching game test.

## What pays off

| Goal | First useful result | Where it leads |
|---|---|---|
| Understand an unfamiliar ingredient | Scan a new object and see its aspects | Plan crucible batches and earn research points |
| Keep a workshop lit | Make Yellow Nitor | Reuse it as a heat source |
| Move items without a pipe network | Open Hungry Chest under Artifice | Put a golem on collection duty and filter the destination |
| Change what a wand does | Make a simple contact focus | Switch to ranged, mining, mobility or support designs |
| Upgrade equipment | Infuse a blank focus or travel boots | Improve the altar, add shielding or pursue the optional eldritch tiers |

The first three make good small projects. Three pack tests have especially high value. Compare actual ingredient aspects after the pack merges tags, try inserting into an ordinary chest beside an Occultism storage access point, and check a native accessory in the pack’s limited Curios slots. These are experiments. None requires changing recipes or allowing additional slots.

## 1 · First Steps and the personal research gate

1. Look on exposed stone in caves for colored crystal clusters. Break one and collect the drop. Either a native crystal block break or picking up the actual `essentia_crystal` item records discovery. Sleep in a bed and wake up. A written dream journal goes to inventory or drops at your feet if full. Default `noSleep=false`. When enabled the option grants the dream at discovery. A quest completion shared by the team cannot grant this flag. Try a dropped crystal rather than a direct transfer if helping another player.
2. In a crafting grid put one bowl, one flint, one redstone dust and three Vis Crystals with **three different aspects** in separate slots. The result is one Salis Mundus. Retrieve the bowl and flint. Three crystals of the same aspect fail. Budget two batches for the book and bench, another for the crucible and one per later structure. Keep one of each of the six primal crystals for the instrument.
3. Use dust on a bookshelf after the dream. Open the resulting **Thaumonomicon** with Use. Read **Basics → First Steps** and dust a crafting table. Work through the book as the recipe pages appear. The book carries your research interface. Personal knowledge resides on the player. Using a borrowed book can set the book flag, but the bench separately checks the dream.
4. At the Arcane Workbench surround one glass pane with four gold ingots in a plus. Load the six crystal positions with Aer, Ignis, Terra, Aqua, Ordo and Perditio. The Thaumometer costs 20 local vis. If the grid looks correct, check the First Steps page, sockets and available aura. Wait for recovery or try another location. Carry the instrument, hold Use on a new block, dropped item or creature until the scan resolves. Record a successful discovery and revisit the book.

### A repeatable way through the first research check

Open **Research** and **Aspects of Magic**. Make two Wood Tables, each with three wooden slabs above two outside planks. Three glass blocks in a U with clay above the center make eight Glass Phials. Combine one phial with black dye and a feather. Place both tables side by side and use the Scribing Tools on one. Do this early if the scanner reports an unknown component. A future starter house may supply materials. The ordinary recipe route works independently of that house.

The First Steps data says one Basics Observation. In this build the actual debit is **two Praecantatio and two Cognitio**. Combine these pairs at the table in order. Repeat intermediate pairs as needed. Keep enough points for the final debit.

| Route | Combine |
|---|---|
| Magic | Ordo + Ignis → Potentia. Potentia + Aer → Praecantatio. |
| Knowledge | Terra + Aqua → Victus. Victus + Perditio → Mortuus. Victus + Mortuus → Spiritus. Ignis + Spiritus → Cognitio. |
| First alchemy page | Praecantatio + Aqua → Alkimia. Keep two Alkimia and two Aqua. |
| Later scans | Praecantatio + Aer → Auram. Aer + Spiritus → Sensus. Terra + Ordo → Metallum. Metallum + Potentia → Instrumentum. Aer + Ordo → Motus. Motus + Instrumentum → Machina. |

A fresh pool seeds the six primals. Discover parents first, then try paper, books, Salis Mundus, an amethyst block, lapis and a clock. Scanning can refuse a compound before its ingredients are known. Discovering it by combination can resolve the refusal. Use new targets for more points. The same finished scan is a poor farm. Neither the sum of color icons on a stack nor the local aura meter is your research balance.

**Read a locked page.** A craft row accepts the recorded craft or a matching carried stack. An obtain row takes the specified items when advancing, including any required components. For observation rows the largest observation amount on that stage multiplies the entry’s aspect list once. Pay from your personal pool. A theory row uses a learned note. With paper and ink in your inventory click the theory on the requirements page, put its note in the research table and connect the perimeter symbols into one network. Each neighboring pair must be a compound and one of its components. A wrong tile can be erased at a cost. Right-click the finished note and return to the entry. Check the next requirement before spending more paper.

## 2 · Alchemy with a measurable result

Open **Discovering Alchemy** after First Steps, supply its aspects and apply dust to an empty vanilla cauldron. Heat the Crucible from below with fire or lava, fill it with water and wait for bubbling. Drop individual ingredients or use the top face. The final catalyst selects a matching recipe. If conditions fail, an item with aspects can dissolve instead. A successful operation drains 50 mB of water and ejects the result. Refill before running dry.

| Goal and book entry | Dissolve first | Last item → output |
|---|---|---|
| Discovering Alchemy | 1 coal or charcoal gives 10 Potentia and 10 Ignis. 2 torches give 10 Lux. | 1 glowstone dust → 1 Yellow Nitor |
| Basic Alchemy | 2 units of one aspect, for example 2 Aer | 1 Quartz Sliver → 1 Vis Crystal bearing that aspect. One quartz crafts 9 slivers. |
| Alumentum | 10 Ignis, 10 Potentia, 5 Perditio | 1 coal-tag item → 1 Alumentum |
| Alchemical Metallurgy | 5 Instrumentum, for example from flint | 1 copper ingot → 1 Alchemical Brass Ingot |
| Next Metallurgy page | 5 Praecantatio and 5 Terra | 1 iron ingot → 1 Thaumium Ingot |
| Metal Purification | 5 Metallum and 5 Ordo for iron | 1 raw iron → 1 iron cluster. Check its smelting output before scaling up. |
| Basic Auromancy | 20 Vitreus, 10 Praecantatio, 5 Auram | 1 Ordo Vis Crystal → 1 Blank Lesser Focus |
| Void Seeds | 10 Metallum and 5 Vitium | 1 Void Seed → 1 Void Metal Ingot |

Nitor is a clean first batch under the native item data. Verify the displayed costs with the actual pack. Use it under the Crucible for a second run. Harvest useful leftovers with slivers after Basic Alchemy. Empty-hand sneak-use dumps the contents and can spill pollution. Keep trial batches small and away from crops. **Hedge Alchemy** walks through tallow and leather, then gunpowder, slime, ink and glowstone, then clay, string, cobweb and a lava bucket. Keep the items or their craft records. This line also feeds Golemancy.

### Separate aspects before automating

After **Alumentum** and the brass stage of **Alchemical Metallurgy**, open **Essentia Smelting**. The first hand-in wants a crystal of each primal. The next wants Vacuos, Lux, Motus, Gelum, Vitreus, Metallum, Victus, Mortuus, Potentia and Permutatio. Prepare spare crystals. Matching the item ID alone misses the aspect component. Complete the smeltery, pool and note requirements. Burn fuel and an aspect-bearing sample in the Essentia Smeltery. Put an Arcane Alembic directly above it. Each alembic separates one kind. Allow for losses to flux.

**Warded Jars** teaches transfer. Use an empty jar on the alembic or draw ten units into a phial. Label one jar per aspect. Test a single source and one matching destination before adding **Essentia Tubes**. The tube lesson takes ten-unit phials of Vitium, Vinculum, Alienis and Alkimia. Check suction with an Essentia Resonator. Isolate opposing demands with valves, filtered lines or buffers. Brass braces prevent non-tube access, a common reason an infusion stalls. An ordinary item hopper cannot substitute for essentia transport.

For **Alchemical Automation** progress through the upgraded smeltery and centrifuge. Above a heated Crucible place two Alchemical Constructs vertically and apply dust. Feed the Thaumatorium a catalyst, select the matching researched formula, supply the typed essentia via tubes and collect at the front. It still needs heat. It dispenses with water. One formula by default, two more per Mnemonic Matrix. For larger scale compare the advanced and void smelteries, crystallizer, reservoir and advanced transport pages. The **Advanced Alchemical Furnace** diagram uses a basic smeltery surrounded by eight Advanced Alchemical Constructs below four corner alembics and four edge constructs with the upper center clear.

## 3 · Wand, nodes and a first spell

Open **Discovering Auromancy** after alchemy. The height triggers run while its opening stage is active. Visit below minimum build height + 10 and above 40% of maximum build height. With ordinary Overworld bounds these are strictly below Y −54 and above Y 128. Wait for each discovery. Visiting before opening the page can miss both. Each Iron Cap takes five iron nuggets, three over two outside. Craft two caps diagonally across a wooden stick. The starter rod stores 25 of each primal. With no focus attached, hold Use away from a node to refine aura slowly. Target a safe node for direct tapping.

**Basic Auromancy** begins with the blank focus in the table above. After that stage the fire discovery checks actual fire-tagged damage. Protect your escape route and have water available. A prevented hit may give no credit. At the bench the Focal Manipulator uses a Stone Table, Vis Resonator, iron plates, gold, arcane stone and slab, Terra and Aqua crystals and 100 vis. Insert the blank. Start with **Root → Touch → Fire**, supply the displayed crystals, aura and player XP, then finish the imprint. Bind **Change Wand Focus** in Controls, hold it with the wand to select the focus, then use the wand on a safe close target. Sneak with the binding to remove it. Check charge, complexity and cooldown before blaming the recipe.

Continue through elemental effects, projectile and other media, modifiers and the utility branches in the [index](../handoffs/thaumaturge-research.tsv). Projectile studies check particular incoming attacks while that research is active. **Greatwood Wand Core** and gold caps improve the starter combination. Compare the specialist cores, silverwood, higher caps, staves and sceptre before spending rare material. Recharge Pedestal leads to Workbench Charger. Follow the ore and crystal scans into Crystal Farmer, then the battery and relay options. Focus tiers continue in Infusion.

**Auras and Nodes** is a field guide. Stop drawing before a pool empties. Advanced Node Tapping leads to Node Preserver. Iron and plain wood cannot reliably leave the last point. Crouching can override preservation. A stabilizer precedes jarring or transduction. For **Node in a Jar**, surround the node with a hollow 3×3×3 glass shell and cap with nine wooden slabs. The diagram costs 70 of each primal. Use the wand on glass and expect possible damage to the node. Study Harnessing Vis before transducing a stabilized node for a relay network. Hungry nodes can eat blocks, items and entities, pull players and damage them at the center. Back away and reroute construction. A wall of ordinary blocks is unsafe protection.

## 4 · Artifice and Infusion

**Discovering Artifice** follows alchemy and brass. Discover Sensus and Machina and pay the page cost. Goggles of Revealing are useful near the lab. For a first sorting trial take a wooden chest and hopper to **Hungry Chest**, craft it at the bench, place it beside a drop point and toss a single spare item. Confirm it lands inside. Subsequent branches include lamps, redstone controls, Pattern Crafter, mirrors, SPA and furnace processing. The **Infernal Furnace** blueprint uses a three-cube with nether brick corners, obsidian faces, lava at the center, iron bars at the front and the top center open. Transform with dust. Check the outlet before feeding a stack.

**Discovering Infusion** follows alchemy and requires Auram and Praecantatio. **Infusion** itself asks for stone, a feather and a phial of ten Aer, an aspect payment and theory. Have the jar workshop working first. Craft a Runic Matrix from four Arcane Stone Bricks at the corners and Nitor in the center with all six primal crystals and 150 vis. Advance the book before using the diagram.

1. Put an Arcane Pedestal at the center of a three-by-three footprint. At each corner stack two Arcane Stone blocks. Leave one air block above the pedestal and suspend the matrix above that. Match **Infusion** and use Salis Mundus to form the pillars. Activate the matrix with a casting tool.
2. Put the target on the center pedestal, components on surrounding pedestals in opposing pairs and jars nearby with enough of every required aspect. Balance the outer pedestals and stabilizers such as candles. Keep spare components. Instability can remove ingredients and injure bystanders.
3. For **Advanced Foci** after Basic Auromancy and Infusion, put a spare blank lesser focus in the center. Use two quicksilver gems, a diamond and an ender pearl outside, plus 25 Praecantatio and 50 Ordo. Start with the wand. Collect the advanced blank and program it separately. Keep your working spell until this succeeds.
4. The travel boots branch also needs Recharge Pedestal and movement milestones. It feeds elemental tools, infusion enchanting and runic shielding. Check the book for new scans and upgrade materials before replacing pillars. Ancient and eldritch versions use their own matching tile sets and pedestals. Greater Foci additionally require Primordial Pearls research. This is an optional return trip.

## 5 · Give a construct a useful job

Unlock **Artifice, Auromancy and Infusion** and scan an iron or snow golem. Open **Discovering Golemancy**. **Clockwork Minds** also needs Basic Golemancy, Essentia Smelting, Hedge Alchemy, Cognitio and Victus, then Artifice and Golemancy notes. Do not buy the press materials until you see its diagram.

- Face a 2×2 floor. Put a cauldron and anvil in the back row, upward piston and Stone Table in front. Add iron bars directly over the piston. Use dust on the arrangement. In the Golem Press select parts and carry the components listed on the right. Start the job and supply Machina through the lower ports. The press computes two units per trait. Check the output and place the golem near the job.
- Follow **Control Seals → Collect → Store**. Craft Blank Seals. Use 10 Desiderium with one blank for Collect and 10 Aversio with another for Store. Put Collect by the drop point and Store against a container. Holding the Golemancer’s Bell reveals the seals and gives access to area, priority and filters. Drop one stick. Check both pickup and delivery. A Store seal on a wall drops items there. Check reach, filters, color and required traits when a task sits idle.
- Expand to Empty, Use and Harvest or the provision and stocking chain. Match each seal’s required capabilities to materials, minds and limbs. Compare the mobility, guard and accessory options before rebuilding a worker. **Arcane Bore** needs Infusion, Basic Turret and Break. Aim into expendable terrain, install a pickaxe, provide output space, then toggle redstone. Check durability, drops and claim behavior before leaving it active.

## 6 · Base safety and optional endgame

| Symptom | Response | Native boundary |
|---|---|---|
| Rising local flux | Stop losses, inspect the area with the Thaumometer and move sensitive work. Scan a rift at a distance when available. | A Flux Condenser takes non-Vitium essentia through its sides, uses a connected lattice above and needs output handling. Replace clogged filters. Use Flux Cleanup for the current cost. |
| Flux goo, gas or spreading taint | Contain the source, locate seeds, clear physical waste and use Ethereal Bloom where appropriate. | A Flux Scrubber consumes Aer vis for physical goo and gas within 16 blocks. Taint can draw on neighboring flux. Air cleanup, physical cleanup and killing a growth source are separate jobs. |
| Whispers and other personal events | Read warp markings before accepting forbidden pages. Use Purifying Bath Salts and Sanity Soap where available. | Temporary warp fades. Soap can reduce normal warp. Permanent warp persists. The native default permits all three. |
| Unstable rift | Keep storage and workers away. Study Closing Flux Rifts before deploying a Causality Collapser. | Collapse can be destructive. Void Seed outcomes depend on the rift. A Void Siphon is a later option once Void Seeds and Infusion are already available. |

**The Crimson Rites and Void Seeds.** Scan a Crimson Knight or Cleric, recover the cult’s rites and take the book to the research page. Scan a Void Seed from a rift. Delving into the Eldritch also needs Auromancy. Complete Metallurgy and pay the Void Seeds theories before making void metal. Do not make this a mandatory route. The native warp-event check uses normal plus permanent warp, with strict thresholds above 10 for bath research, 25 for the minor flag and 50 for the major flag. Temporary warp alone does not count. A check occurs during event processing, so the signal can lag.

**The Oculus.** The major flag and Void Seeds lead to the Oculus theory. For each Eldritch Eye infuse an Eye of Ender with a Void Seed and gold ingot using 64 Alienis, 16 Vacuos, 16 Tenebrae and 16 Motus. Bring four. Find a cult altar with its node still above it. Seat the eyes and use the wand on the altar. Stay within eight blocks. Defaults draw 100 local vis over 60 ticks. A broken channel, missing node, active instance or exhausted aura can prevent entry.

**The Outer Lands.** Take food, blocks, light, spare equipment and a charged wand. Mark the entrance. Scan unfamiliar stone and glowing crust for Outer Revelations and the altar upgrades. Search the labyrinth for the key reliquary, defeat its guardians and take the Runed Tablet bound to that maze. Use it on the matching boss lock outside Peaceful. Stay in the hall and resolve the encounter. The boss reliquary tracks individual eligibility. Native defaults use 200 ticks of presence or a 2% damage contribution and one pearl per eligible player. Claim before leaving through the victory rift. Recheck server settings, team behavior and the pack’s dimension restrictions before treating this as a repeatable source. Revisit Greater Foci and the Primordial Pearl branches after the return.

## Integration and evidence

- **Runtime candidate.** [CurseForge 1628024 / 9815157](https://www.curseforge.com/minecraft/mc-mods/thaumaturge/files/9815157), `thaumaturge-1.21.1-NeoForge-1.1.1.jar`, 34,016,795 bytes, SHA-1 `4709549ec4f0dc3b185095a8f4f7d30bd8108675`. Drive ZIP CRC and SHA-512 matched [#1087](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/1087). Java 21, TMM NeoForge 21.1.265. Base needs Curios ≥9 and Lithostitched ≥1.8. The target has 9.6.1 and 1.8.1, Jade 15.10.6 and EMI 1.1.24. Use the book for research gates and diagrams. EMI coverage of custom categories remains unverified.
- **Data.** Inside that JAR use `data/thaumaturge/thaumaturge/{research_entry,aspect,blueprint,scan,spell_part}`, `data/thaumaturge/recipe/{dust_trigger,arcane_workbench,crucible,infusion,wand}`, `data/thaumaturge/data_maps/item/base_aspects.json` and `assets/thaumaturge/lang/en_us.json`. The [indexed records](../handoffs/thaumaturge-research.tsv) cover 213 base entries including twelve scanned discoveries, 391 stages and 17 addenda. Also inspected 37 aspect definitions, matching crystal conversions, seven blueprints and the spell and scan registries. No player-state export or live registry is implied.
- **Mechanics.** [Upstream 1.21.1 reference](https://github.com/Leclowndu93150/Thaumaturge/tree/e97ec1e7282d97191749438f6c9f0febcf6152bb/src/main/java/com/leclowndu93150/thaumaturge) declares 1.1.1 after [the version bump](https://github.com/Leclowndu93150/Thaumaturge/commit/67a4552b7deef568bfe0a5f4a6130de398dc4ace). It is a comparison source, with no claim of build identity. Checked archive bytecode for ResearchProgressionEvents, ResearchManager, ResearchNotes, ScanGeneric, SalisMundusRecipe, BlockEntityCrucible, BlockEntityInfusionMatrix, WarpEvents, AltarRituals and both common and labyrinth config. Additional code anchors under that tree are `content/research/pool/AspectPools`, `content/wands/ItemWand`, `client/casters/CasterKeyHandler`, `content/golem/press/BlockEntityGolemBuilder` and `content/eldritch/{lock,encounter,reliquary}`.
- **Pack review.** Keep the book, dream, XP, scans and warp personal. Compare the native Curios tags and occupied slots before granting a band or amulet. Check EMC separately for crystal aspects, filled phials and jars, charged wands, programmed foci, accessories, void seeds and pearl damage states. A shared base ID cannot price those variants safely by itself. Audit cluster smelting, golem loops and shop resale before assigning any source or sink. No price, slot, reward-hook or progression override is proposed here.
- **Acceptance.** [Tests and coverage](../handoffs/thaumaturge.md) distinguish archive findings from gameplay. Recheck after any hash or config change. The outstanding risks are actual scan refusals, pack ingredient values, lowered or raised terrain limits, team credit, multiblock placement, custom recipe visibility and reliable return from the dimension.
