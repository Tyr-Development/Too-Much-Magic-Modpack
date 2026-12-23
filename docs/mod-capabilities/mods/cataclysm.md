# L_Ender’s Cataclysm 3.33 — native progression and quest map

Tracks #410 and #820. The December 22 synthesis and [evaluation](cataclysm-evaluation.md) below supersede the open questions in the November field notes where evidence is available. The [Goety addon](goety-cataclysm.md) owns its rituals, thralls and Fabricator.

## Provenance and offline evidence
* [Cataclysm 3.33](https://drive.google.com/file/d/1OjX5SiGs7jqA-7N0NxYFGyey-_O0b4p5/view), actual mounted L_Ender's Cataclysm 1.21.1-3.33.jar, 73,375,667 bytes, computed SHA512 289f6e8364a6e432f34803a47cff8381899a1df0fdc675170323b43fd1c09579b1320d8b4e0de5df65c609b738d450c13c89e240d6d79f607888da26b7724947 matches mods/l_enders-cataclysm.pw.toml, Modrinth46KJle7n/PsPYpoCC. Python zipfile.testzip returned None. 4236 entries, 1313 classes. Native metadata Minecraft1.21.1, NeoForge>=21.1.0, Curios>=9.2.2+1.21.1, Lionfish API3.1 required.
* [Lionfish API3.1](https://drive.google.com/file/d/1pHG_WyHkGJgjE7oT5htpcYwI0VD9UlTQ/view), 91,596 bytes, SHA512 fdd90f19d0424c3a837111291d6ac1547d62cbcedd43b74d3a8946912f9c5212a5ea239a6969eccf678289bcb77cbb9a937db01fdaf60e57826f9a99893d19cb matches mods/lionfish-api.pw.toml, Modrinth FoVacERa/fTRMVgyZ. CRC clean; 81 entries,51 classes. Native metadata requires NeoForge>=21.1.219 and Minecraft1.21.1. Manifest NeoForge21.1.265, Curios9.5.1+1.21.1 pin satisfy declared minima. Lionfish binary census/metadata only, no full provider disassembly.
* Actual native data census: 210 recipe JSONs (104 shaped,72 stonecutting,12 shapeless,9 smithing_transform,8 weapon_fusion,2 smelting,2 blasting,1 amethyst_bless),21 advancements all displayed,168 loot tables,15 structures,0 native biome JSONs,0 native enchantment JSONs,79 namespace tags. Six named chest tables. No Patchouli paths found. Native localization/tooltips and JEI recipe integration classes present; EMI/guide presentation and actual loaded recipes separate. Read all21 advancement headers/criteria groups, all15 structure selectors, 8 eye recipes/tags, all8 fusion and9 smithing recipes, six chest table item families, selected entity loot pools and Curios JSONs. 22 successful nonempty javap -c -p listings under /tmp/cm1: twelve named boss/secondary entity classes, four altar block entities, boss respawn spawner, fusion menu/recipe/block entity, CommonConfig/CMCommonConfig. Selected methods inspected, not all combat phase bytecode. No runtime test. Guessed config/cataclysm-common.toml and defaultconfigs/cataclysm-common.toml not found in integration; effective config not asserted.

## Native boss/structure routes — parallel branches
Actual kill_all_bosses requires eight independent minecraft:player_killed_entity criteria, AND. Unlike Bumblezone/Twilight Forest trophy or participation alternatives, this advancement explicitly uses native kill trigger; not proof of a TMM first-kill ledger or exact damage attribution/servant eligibility. The advancement parent chain is display order, not evidence of progression enforcement. Eight crafted locator eyes, each includes Eye of Ender, each dedicated structure tag. Correct biome and dimension before searching; actual eye consumption, search radius, drop/break and behavior next pass. No universal boss sequence enforced in inspected data.

| Principal boss | Compiled raw base HP | Native structure / biome | Locator and native loot route |
|---|---:|---|---|
| Ender Guardian |333|Ruined Citadel, End Highlands/Midlands|Eye of Void (purpur, shulker shells, end stone bricks, eye); Ender Golem150HP drops Void Core; Guardian drops Gauntlet of Guard.|
| Netherite Monstrosity |600|Soul Blacksmith, crimson/warped forest, Nether Wastes, Soul Sand Valley|Eye of Monstrous (4 lava buckets,2 netherite scrap,2 blackstone,eye); Infernal Forge, Monstrous Horn,16–24 Lava Power Cells.|
| Ignis |450|Burning Arena, Nether Wastes|Eye of Flame (blaze powder,2 netherite scrap,soul sand,eye); Revenant80HP drops Burning Ashes, use altar; native Ignis3 ingots.|
| The Harbinger |390|Ancient Factory, #c:is_underground|Eye of Mech (4 redstone blocks,4 iron ingots,eye); one Witherite Block =9 ingots.|
| The Leviathan |400|Sunken City, deep ocean/lukewarm/cold/frozen|Eye of Abyss (4 crying obsidian,4 obsidian,eye); Abyssal Sacrifice ritual; Tidal Claws and Abyssal Egg.|
| Ancient Remnant |450|Cursed Pyramid, desert|Eye of Desert (gold,chiseled sandstone,emerald,dead bush,cactus,rotten flesh,bone,eye); brush suspicious sand for Necklace of the Desert to awaken; Sandstorm in a Bottle, Remnant Skull, Ancient Metal Block (9 ingots).|
| Maledictus |420|Frosted Prison, snowy plains|Eye of Curse (4 gold,2 phantom membrane,bone,rotten flesh,eye);3–4 Cursium Ingots.|
| Scylla |390|Acropolis, warm ocean|Eye of Storm (prismarine shards/crystals,2 diamonds,lightning rod,water bucket,eye); Clawdian225HP gives Chitin Claw and5–8 Lacrima; Scylla8–16 Lacrima and3–4 Essence of Storm.|

Base HP values read createAttributes MAX_HEALTH; no effective pack difficulty/health multiplier claim. Music disc extra pools for all eight; do not assume guaranteed (e.g. Ignis10%). Other notable Amethyst Crab200HP in Lush Caves Amethyst Nest, loot4–10 meat and3–5 shells; not part of all-boss achievement. Structure registry 15: eight principal above + amethyst_nest, abandoned_spire/temple/village (snowy plains), desert_occupied_village/site/temple (desert). No additional dimensions or biomes evidenced. Native locator structure tags exactly one matching principal structure. Native template/structure placement and exact secondary material sources later. Native config includes per-boss health/damage multipliers, damage caps, respawner fields; examine nested CommonConfig definitions and actual handlers in pass2, don't infer raw stats are effective.

### Actual first-pass summons and repeatability
* AltarOfVoid_Block_Entity.tick: nearby alive player in range (getRange returns6), server non-Peaceful, spawns Ender Guardian, destroys altar on successful spawn. No sacrifice required in inspected tick path. Separate Ender Golem encounter in same structure, advancement parent not additional hard gate.
* AltarOfFire_Block_Entity.tick: Burning Ashes in single slot, increments summoningticks while valid; when >121 invokes BlockBreaking(3,3,3) and BasaltBreaking(16,8,16), creates Ignis at altar+3Y and assigns home GlobalPos; clears item only when addFreshEntity succeeds. Approximately6.1 sec (counter threshold, not precise lag-adjusted duration). Do not summon beside valuable blocks; actual break predicates/pass2. AltarOfAbyss_Block_Entity likewise waits >121 ticks with Abyssal Sacrifice, BlockBreaking call then spawn Leviathan, success settlement; see the fluid check in pass 2. Abyssal Sacrifice either shapeless nautilus shell + Athame + crystallized coral OR coral chunk + diamond block + Heart of Sea + emerald block + iron block + amethyst block + gold block (nine total, coral alternative only). Crystallized coral from four fragments. See pass 2 for the Athame and coral sources.
* Boss_Respawn_Spawner_Block_Entity exists, actual tick checks active state and nearby alive player, server non-Peaceful and animation>=19 then spawnMyBoss; successful spawn destroys spawner without drops. Sets home for IHomeEntity, finalizeSpawn SPAWNER. Boss death methods include Respawner routines and native config per-boss switches. **Not yet a claim of universally renewable bosses**, free respawns, repeat interval or consumed input; must trace item/activation/death placement, default flags and boss-specific drops in pass2. Keep TMM first-kill distinct from native rematches.
* Altar of Amethyst distinct from boss summon: only one cataclysm:amethyst_bless recipe Amethyst Crab Meat -> Blessed Amethyst Crab Meat120t. Source handler has IItemHandler and timed cooking. The 90-second blessing clears Darkness, Abyssal Fear and Abyssal Burn. Bloom Stone Pauldrons require eight Crab Shells, thus multiple drops or loot.

## Mechanical fusion and equipment branches
Harbinger reward Witherite Block ->9 ingots; Mechanical Fusion Anvil recipe6 Witherite ingots +2 redstone blocks +vanilla anvil. Two recipe inputs; WeaponfusionRecipe.assemble calls base stack.transmuteCopy(result item,count) then applies result component patch. Distinct from BetterEnd fixed output: native base component transfer attempted; do not infer addition-item enchantments transfer. Menu shrinkStackInSlot debits one; onTake full settlement and exact XP/fusion anvil wear next. All eight exact recipes, not symmetrical:
| Base | Addition | Result |
|---|---|---|
| Infernal Forge | Astrape | Brontes |
| Gauntlet of Guard | Bulwark of the Flame | Gauntlet of Bulwark |
| Gauntlet of Guard | Sandstorm in a Bottle | Gauntlet of Maelstrom |
| Ignitium Chestplate | vanilla Elytra | Ignitium Elytra Chestplate |
| The Annihilator | Ignitium Ingot | The Immolator |
| Wither Assault Shoulder Weapon | Void Core | Void Assault Shoulder Weapon |
| Infernal Forge | Void Core | Void Forge |
| Cursed Bow | Sandstorm in a Bottle | Wrath of the Desert |

Several irreversible recipe choices share rare base/addition items, e.g. Infernal Forge -> Brontes OR Void Forge; Gauntlet -> Bulwark OR Maelstrom; Sandstorm -> Wrath OR Maelstrom. Teach choose or repeat boss route once verified, no assumption free undo. Native recipes establish cross-boss material branches, not linear mechanical lock. Witherite craft routes include Laser Gatling (2 ingots,3 iron,redstone block/redstone), Meat Shredder (2 ingots,iron block,2 redstone), Wither Assault Shoulder Weapon (2 ingots,4 gunpowder,redstone block). Laser Gatling tooltip reload from redstone inventory, Meat Shredder tooltip bypasses i-frames, exact capacity/costs later.
* Ignitium/Cursium each four smithing_transform recipes base corresponding Netherite armor + respective ingot and custom template. Each custom template produced by converting vanilla Netherite Upgrade: Ignitium 4 blaze powder+4 nether bricks; Cursium6 gold+2 black steel ingots. Result1, not duplication. Four pieces need four ingots, thus nominal Ignis3 requires additional acquisition/rematch; Maledictus3–4 not guaranteed full set on one fight. Monstrous Helm Netherite helmet + horn + ordinary Netherite template (not full set).
* Ignitium Incinerator uses Netherite sword+2 Ignitium+4 blaze rods; Bulwark of Flame shield+2 ingots+4 nether bricks+2 blaze rods; Blazing Grips one ingot+8 nether bricks. Cursium Annihilator2 ingots + black steel; Soul Render3 ingots +2 black steel. Scylla Astrape and Ceraunus each3 Lacrima +2 Essence of Storm; Brontes uses Astrape fusion. Ancient Spear four Ancient Metal ingots. Black Steel and Ancient Metal compact block/nugget conversions; native mob loot and chest material routes, not ore generation yet.
* Native tooltip candidates, **not yet code-confirmed numerical effects**: Final Fractal +3% target max HP; Zweiender rear attack200%; Infernal Forge AOE, Void Forge fan runes, Brontes throwable pickaxe; Gauntlet of Guard pulls, Bulwark dash, Maelstrom vortex; Tidal Claws grappling hook and tentacle; Sandstorm Bottle orbiting storms; Cursed Bow triple phantom arrows, Wrath triple sandstorms; Astrape lightning spear, Ceraunus anchor/wave fan; Incinerator charge/flame, Immolator critical vs Brand, Soul Render rush/spiral phantom halberds. Armor Ignitium heat gaze, flame reflex, lava walking; Cursium ghost vision, dodge, fall reduction/backstep and tooltip death rescue to5HP/5s invincible/6min sickness. See pass 3 for actual fatal-hit checks and cooldowns. 15 locale effect IDs include Monstrous, Blazing Brand, Stun, Abyssal Burn/Fear/Curse, Bone Fracture, Blessing of Amethyst, Curse of Desert, Ghost Form/Sickness, Wetness, Lightning Hex, Over Gravity, Dragon Wound. No new enchantment data.

## Curios, companions and ecology
Actual native Curios player slots: head, necklace, rings, waist, talisman, hands, feet. Native definitions feet1, hands2, rings2, talisman0, waist1; head/necklace rely on other declarations. Native item tags:
* head kobolediator_skull, aptrgangr_head, draugr_head; necklace vitality_ankh, berserker_soul_amulet; rings ring_of_grudged; waist belt_of_beginner, belt_of_monstrosity; talisman unbreakable_skull; hands sticky_gloves, blazing_grips, chitin_claw; feet sturdy_boots. TMM canonical slot reconciliation and purchase policy independent; talisman zero native does not prove obtainable slots. Native belt beginner2 leather+iron, ring/amulet abandoned treasure, ankh/skull desert treasure, sturdy boots abandoned. Exact item effects/stats and tag availability next.
* Three named persistent pet classes Modern_Remnant_Entity, Netherite_Ministrosity_Entity, The_Baby_Leviathan_Entity and three matching bucket items. Remnant Skull drops from boss and tooltip says summons Modern Remnant tame using Sniffer Egg; Netherite Effigy craft netherite ingot, totem, redstone block,2 gold and4 nether bricks; tooltip says tame Ministrosity with Lava Power Cell. Abyssal Egg from Leviathan, baby creature and bucket. See pass 3 for owner access, storage and feeding. No free resurrection assumed. Native summoned entity Ignited_Sword_Entity plus summoned AI classes present, acquisition and duration next. No generic Goety servants counted.
* Six chest tables: abandoned/abandoned_treasure (sturdy boots, black steel, ring/amulet optional), acropolis_treasure (Lacrima, vanilla materials/gear), amethyst_nest_chest (crab meat/shell, seeds, shards), desert_treasure (ancient metal, unbreakable skull/vitality ankh optional), frosted_prison_treasure (black steel, equipment). Weighted pools, not guaranteed rare Curio. Native mobs: Koboleton/Kobolediator/Wadjet ancient metal sources; Draugr family black steel; Watcher/Prowler iron/redstone; ocean Deepling family/Coral Golem/Coralssus/Lionfish; Acropolis Cindaria/Hippocamtus/Urchinkin/Drowned Host/Symbiocto etc. Actual spawn modifiers and loot specifics next. Locale Nameless Sorcerer WIP, Old Monstrosity and Ancient Ancient Remnant names not proof survival encounter; distinguish registered, available and legacy variants later.

## 29 native capability axes
| Axis | Evidence / follow-up |
|---|---|
| gear | post-Netherite Ignitium/Cursium, fused weapons, Curios, black steel tools |
| movement | Tidal Claws hook, elytra chest, dash/backstep candidate |
| ore_processing | metal block/nugget conversions, no ore multiplier evidenced |
| storage | three bucketable pets, Ministrosity menu exposes 15 slots |
| crafting | 210 recipe defs, eight fusion and one blessing special |
| logistics | manual pet transport, no routing system established |
| buffs | 15 effects, Curios, armor and blessed meat |
| external_compatibility | Lionfish, Curios, Goety addon separate |
| mob_farming | five consumable eye routes, two repeat offerings and a returning tombstone |
| ore_generation | no renewable ore production established |
| permanent_power | no innate player tree established |
| general_generation | mob loot and repeat boss possibility, verify |
| direct_damage | numerous special weapons and ability damage |
| block_breaking | forge pickaxes, boss/altar terrain changes; player mining behavior next |
| permanent_pets | three native pet classes and summon/tame candidates |
| temporary_pets | summoned sword class, acquisition/duration unresolved |
| defense | armor, shields, dodge, reactive/brand abilities |
| healing_recovery | Monstrous, blessed food, Cursium rescue |
| debuff_control | Brand, Stun, Abyssal effects, pulls, wave |
| energy | charge, durability/ammo/redstone; no FE confirmed |
| automation_control | altar timing, respawner, trap/redstone candidates |
| agriculture | crab meat/lionfish and ordinary seeds in chest; no broad farming yet |
| detection_information | eight locators, ghost vision candidate |
| equipment_augmentation | native fusion and smithing, no new enchantment data |
| world_manipulation | boss arena destruction, traps, decorative blocks; no independent building proved |
| world_content | 15 structures, eight principal branches, many mobs, no new biome/dimension |
| death_respawn | conditional rescue to 5 HP and sickness on normal Ghost Form expiry |
| trade_economy | loot not trades, no independent trade system yet |
| progression_tiers | independent branches and cross-boss fusion, all-eight kill challenge |

## Pass 2 — boss damage gates, activation and repeatability (2026-11-30)

Reopened both mounted exact pinned archives, computed SHA512 matches both pass1 pins, zipfile.testzip returned None for both. Reused the twelve actual boss disassemblies from pass1 (/tmp/cm1), generated 40 additional nonempty javap -c -p listings in /tmp/cm2: DungeonEyeItem, Eye_Of_Dungeon_Entity, Boss_Respawn_Spawner_Block, Necklace_Of_The_Desert, LLibrary_Boss_Monster, IABoss_monster, Animation_Monsters and animation ancestors, altar blocks, Cursed_Tombstone_Block and Cursed_tombstone_Entity, EMP block/entity, CommonConfig cap/respawner and eight boss sections, CMCommonConfig twelve encounter sections and Blocks. Selected methods examined, not all AI timing exhaustive. All21 actual advancement requirement groups, sacrifice/archaeology and relevant mob loot JSONs and native damage tags reread. Native defaults (not effective loaded TMM values).

### Shared boss incoming damage budget and range

Both actual boss base classes implement the same leaky damage bucket. Per normal accepted attack, first clamp incoming amount to DamageCap, then calculate distance to DamageSource.getEntity (squared distance; -1 if no causing entity). At d<=range R full clamped damage; R<d<1.5R multiply by (1.5R-d)/(0.5R); at d>=1.5R reject. Not direct projectile distance. Then damageBucket cap also equals DamageCap; if remaining budget positive use min(remaining, incoming), otherwise pass 0.1F to superclass. On failed superclass damage restore prior bucket. Each tick subtract DpsCap/20 and clamp >=0. This is a replenishing budget, not a strict measured HP/sec cap, not a hard 20-tick reset, not guaranteed damage after armor, i-frames or other encounter gates. All eight config sections have dpsLimitTime20 but the two actual handlers shown refill using fixed divisor20; don't claim changing unused field changes bucket time. BYPASSES_INVULNERABILITY tag skips base clamp/range/bucket after initial invulnerability check; cataclysm:bypasses_hurt_time skips bucket portion only (base clamp/range still apply unless earlier bypass). Native latter tag includes #minecraft:bypasses_invulnerability, cataclysm:shredder, neoforge:poison, minecraft:wither, cataclysm:maledictio_sagitta, cataclysm:abyssal_burn. BLOCK_SELF_REGEN tag includes bypass invulnerability, player_attack, mob_attack; accepted hits with tag reset self-regen counter. No blanket assumption all magic attacks reset regen or skip caps. TMM spell/servant damage types require separate integration evidence.

| Principal boss | Per-hit cap HP | Bucket recovery HP/sec | Full-damage range blocks | Zero at distance | Native health/attack multiplier |
|---|---:|---:|---:|---:|---|
| Ender Guardian |22|13|12|18|1/1|
| Netherite Monstrosity |25|20|18|27|1/1|
| Ignis |20|14|15|22.5|1/1|
| Harbinger |22|14|35|52.5|1/1|
| Leviathan |20|15|38|57|1/1|
| Ancient Remnant |21|14|14|21|1/1|
| Maledictus |20|13|14|21|1/1|
| Scylla |21|13|12|18|1/1|
CMCommonConfig natureHeal defaults25 for bosses exposing that field, but do not read it as 25 HP/sec: actual conditional self-regeneration and home return differ. Both bases maintain home/global position and home timeout. Player instruction: remain in intended arena, use suitable attack type, avoid burst-wasting and excessive range; these are native encounter mechanics, not TMM balance recommendations.

### Eight actual combat gates and encounter actions
| Boss | Compiled evidence and player instruction |
|---|---|
| Ender Guardian | Before helmet break rejects direct AbstractArrow; isHelmetless threshold health<=half (166.5 at base), aiStep sets helmetless and BrokenHelmet. ShulkerBullet and own guardian bullet always rejected in hurt. Direct AbstractGolem damage halved. GUARDIAN_MASS_DESTRUCTION animation rejects ordinary non-bypass damage. Enter altar range, engage close-range, react to gravity/punch and destruction telegraphs; resume attacks after protected animation. |
| Netherite Monstrosity | Successful accepted hit wakes dormant boss; attackState4 rejects ordinary hurt, direct golem damage halved. hurtParts head receives ×1.5 before shared cap; don't assume 1.5 applied after cap. Heal calls in lava-related AI present, exact conditional amount not needed for gate; avoid letting it recover. Teach head targeting, area attack avoidance and lava arena preparation. |
| Ignis | hurt includes guard/counter logic, counter cooldown360t, reflected Ignis_Abyss_Fireball from non-Ignis causing entity with projectile tag increments shield damage up to3. setIsShieldBreak(true) removes shield, sets sword stance and durability3. Phase0 at <=2/3 HP or phase1 at <=1/3 HP and ultimate attack halve ordinary incoming damage; special phase animations further gate. Teach bait attacks, avoid counter stance, return abyss fireballs to damage shield, fight after transition. Do not imply any ordinary arrow breaks shield. |
| Harbinger | Rejects same Harbinger causing entity; EMP damage key triggers stun animation unless already stun or death laser. isPowered when <=half HP (195 base), then direct AbstractArrow rejected. deactivateProgress>0 rejects ordinary damage. Use native EMP in factory (actual block/entity, not FE machine); teach close enough to land attacks, lasers, missiles and powered-phase non-arrow alternatives. See the EMP area test in pass 3. |
| Leviathan | ImmuneOutofWater default true; hurt checks eye fluid/canInFluidType and refuses ordinary damage while out of supported fluid. Emits message to player. LEVIATHAN_PHASE2 transition rejects ordinary damage, isMeltDown <=half HP (200 base), rush damage window can trigger stun. Underwater combat, avoid grabs/tentacles/abyss effects, use intended Sunken City altar. No assumption terrestrial projectile or summon damage always works. |
| Ancient Remnant | mobInteract checks Necklace of the Desert and !getNecklace, consumes one unless creative, records home GlobalPos, sets necklace true and attackState2. isSleep true for states1/2 or missing necklace; rejects non-bypass damage in sleep. Get necklace from archaeology/cursed_pyramid_necklace fixed loot; brush intended suspicious block (marker files in pass 3), awaken via interaction, wait for active state. Avoid charges/stomps/sandstorms; no arbitrary prerequisite boss. |
| Maledictus | hurt attackStates31,32,33 reject ordinary damage, otherwise starts destroyBlocksTick20 then shared base. Fight in tombstone arena and respect protected transitions, ranged phantom attacks and grab sequences; exact optional animation timings not exhaustively enumerated. |
| Scylla | hurt calls canBlockFaceSource, parry state/count/cooldown and attack-state timing checks; successful face-directed parry returns without ordinary damage in relevant states, projectile tag also affects parry counter. Sleep and transition states further gate. Teach attacks from favorable angles outside guard, avoid anchor/lightning/wave combos; not permanent projectile immunity or guaranteed backstab. |
All raw HP and core boss loot routes remain pass1. Combat guide here is source-grounded in state handlers, not a claim of every AI animation frame or a prescribed build. Native individual kill criteria and all-eight challenge use minecraft:player_killed_entity with corresponding entity predicate; see pass 4. Native base Animation_Monsters.die calls dropAllDeathLoot then AfterDefeatBoss (conditional on normal death/killer processing). Ordinary world drops, not a per-participant instanced reward table evidenced here. Do not use loot possession for personal kill credit. TMM first-kill rewards and Goety servant attribution remain separate.

### Locator eyes: reusable search, consumed only for specific respawns
DungeonEyeItem.use calls ServerLevel.findNearestMapStructure with corresponding tag, radius argument100 and skipKnown=false; do not convert argument to 100 blocks or assert a precise absolute generation radius. On found target creates Eye_Of_Dungeon_Entity, sets colored item and target, awards used-eye/stat, 60t (3s) cooldown; no shrink or item damage in use method. Eye signals toward target, if farther than12 horizontal units flies toward a local offset12 and y+8, otherwise target coordinates; life>80 server discards after sound, no recovered item drop because inventory was never debited. On no target no launch/cooldown/debit in branch. Bring one per structure; retain it while exploring. **This is separate from using an eye as a consumable respawn key.**

### Native boss repeatability: eight routes, not one generic spawner
Five explicit per-boss CMCommonConfig respawner flags initialize true and CommonConfig$RespawnerConfig takes that default. Actual AfterDefeatBoss checks flag/server/home GlobalPos, sets BOSS_RESPAWNER at home (Guardian custom placement helper), stores entity type and corresponding item:
| Boss | Rematch activation |
|---|---|
| Ender Guardian | one Eye of Void |
| Netherite Monstrosity | one Eye of Monstrous |
| Harbinger | one Eye of Mech |
| Ancient Remnant | one Eye of Desert |
| Scylla | one Eye of Storm |
Boss_Respawn_Spawner_Block.useItemOn while unlit compares held item type to stored key, consumes exactly one via ItemStack.consume(player) and calls onHit to set LIT. Tick checks nearby alive player within9 blocks, non-Peaceful server, animation>=19; then creates stored mob, finalizeSpawn SPAWNER, sets home if IHomeEntity, destroys spawner on successful addFreshEntity. Not passive boss farming without resources or player presence. Preserve actual home block and prepare more keys; same boss may require several rematches for divergent fusions. No guaranteed spawner for manually spawned/no-home mob or failed native death processing. No claim any particular TMM config enabled it.

Ignis / Leviathan: distinct existing altar route, no respawner flag in their config classes. Insert one Burning Ashes / Abyssal Sacrifice into empty altar; copies one into slot and shrinks one unless creative, occupied altar interaction returns item and clears slot when eligible. After summoning counter>121, spawns boss and clears input only on successful add; no altar removal in successful settlement branch. Repeat by supplying another sacrifice to surviving altar; no free re-spawn. Ignited Revenant table fixed one Burning Ashes; source of repeated Revenants not fully established, do not assume endlessly farmable original altar supplies without new encounters. Abyssal Sacrifice nine ingredients exactly: nautilus shell + Athame + (Crystallized Coral OR Coral Chunk) + diamond block + Heart of Sea + emerald block + iron block + amethyst block + gold block. Deepling Priest and Warlock each native fixed Athame; normal Deepling fixed nautilus shell; Coral Golem one crystallized_coral_fragments (four fragments craft coral), Coralssus one Coral Chunk. Heart of Sea and block costs remain; no broad automatic renewable boss farm. Altar BlockBreaking paths destroy terrain (no explicit player break-event call in examined paths), teach use original arena.

Maledictus: AfterDefeatBoss reconstructs Cursed Tombstone at saved home, facing restored (vertical fallback north), no eye cost/respawner flag. Tombstone BE increments summonCooldownProgress until CursedTombstoneCooldown*1200; native default1 ->1200 loaded ticks (60s). Sets POWERED when ready. Right-click powered unlit tombstone sets LIT, no item debit. Summoning animation increments tickCount, actual creation and home assignment, clear limited 3x3x6 tagged-restricted overhead area, destroys tombstone after success. Restored tombstone can be reused after cooldown. Teach wait until ready, interact, stand clear. Exact animation length not conflated with one-minute cooldown. All routes native and source-backed, effective loaded config and first-kill duplicate handling separate.

## Pass 3 — what the player can actually do

Reopened the pinned Drive archive on 2026-12-22. Verified the SHA-512 above against the Packwiz pin at 390a32e, checked ZIP integrity and compared native advancement criteria, templates, recipes and compiled handlers. These observations are from source data and bytecode. Timing assumes normal ticks. Native defaults still need a loaded pack check.

### Start a fight, keep the arena

* The_Harbinger_Entity.mobInteract takes one Nether Star in survival if the machine is inactive, saves its home and heals it. Prepare the EMP first. EMP_Block checks neighbor power. Its block entity advances to 15 under power while available, marks overload and deals EMP damage to living targets in the box extending five blocks each way. Stand outside it and time the signal for the boss. The death laser and existing stun are exceptions. Do not count on sustained pulses.
* Scylla_Entity.mobInteract starts the dormant encounter, records home and heals her. No matching item debit. Clawdian is a separate hunt. In Cursed_Pyramid_Structure.Piece the necklace marker creates suspicious sand with the necklace archaeology table. The marker occurs in lower1, lower3, upper1 and upper3 template files. Brush intact sand, never mine it. No single absolute coordinate follows from a rotated piece.
* The pack extends the Citadel biome selector with nine BetterEnd entries in kubejs/data/cataclysm/tags/worldgen/biome/has_structure/ruined_citadel_biomes.json. These are eligible search areas. No specific generation rate follows. Preserve altars, home locations and archaeology sites.

### From a boss drop to a working tool

1. Unpack a Witherite Block into nine ingots. Six go across the top and bottom of the Mechanical Fusion Anvil recipe. Flank an ordinary anvil with redstone blocks in the middle. WeaponfusionMenu.onTake shrinks the input slots on collection. Use the ordered pairs above. Reserve spare bases and pick the result before committing. A Gatling plus this workstation fits the nine ingots. Laser_Gatling.use, findAmmo and onUseTick check usability, fire during use and consume one redstone for a survival reload when depleted. The end-of-burst reload stops use and starts a 20-tick cooldown.
2. Gauntlet_of_Guard.onUseTick manipulates nearby living entities in an expanded box. Test the pull away from allies. Tidal_Claws.use launches a hook and Astrape.releaseUsing checks charge before throwing. Test a short grapple above water first. Inspect control bindings for armor abilities. Separate the vanilla smithing recipe for Monstrous Helm from the converted armor templates. Keep spare vanilla templates before converting.
3. Cursium is a limited rescue. ServerEventHandler.DeathEvent excludes invulnerability-bypassing damage. A successful server check of the equipped Cursium Chestplate with neither Ghost Form nor Ghost Sickness cancels death and sets health to 5 HP, grants 200 ticks of fire resistance and 100 of Ghost Form. EffectGhostForm applies 7,200 ticks of sickness at normal expiry. Leave combat immediately. Other mods’ death handlers, effect removal and actual cooldown interaction require playtesting.
4. Sunken City temple2 includes the Altar of Amethyst. Feed ordinary Amethyst Crab Meat from the Lush Caves nest into it. The 120-tick blessing recipe drops prepared meat when done. Eating supplies 1,800 ticks of blessing. EffectBlessing_Of_Amethyst clears Darkness, Abyssal Burn and Abyssal Fear while active. The separate Altar of Abyss takes the expensive summoning offering.
5. Native Curios tags above identify equipment candidates. Sturdy_Boots.canWalkOnPowderedSnow returns true. Test actual slot availability and surface behavior in TMM. Keep cosmetic heads, hand equipment, armor and temporary effects distinct. Incidental stats and precise pack cooldowns should come from live tooltips. No player acquisition path established for a temporary Ignited Sword companion. Do not require it.

### Companions and storage

* Use a Netherite Effigy, then a Lava Power Cell on the Ministrosity. An owner interacting normally without a bucket opens storage and makes it sit. MinistrostiyMenu exposes three rows of five beginning at internal index two. The 17-entry inventory does **not** mean 17 player slots. Sneak to bypass the opener when feeding coal to a hurt pet. Its handler heals five HP. Test one inexpensive stack and retrieve it before moving the animal.
* Use the dropped Remnant Skull to call a Modern Remnant, then feed a Sniffer Egg. Both pet handlers have tame-event and bucket paths. Keep the skull separate from the necklace used to wake the boss.
* Place an Abyssal Egg where the baby can reach water and let its scheduled cracks finish. The egg creates a Baby Leviathan. Bring 31 tropical fish. Feedings 1–10 cannot tame it. On 11–30 the handler rolls one in six each time. The fallback tests a count strictly greater than 30, so feeding 31 attempts the tame even if every roll missed. A canceled tame event can still prevent it. The handler supports bucket pickup. Check owner, health, contents and bucket persistence before trusting valuables. No recovery after permanent loss is assumed.
* In TMM the Ancient Eldritch Miner ritual also **spends** an Abyssal Egg and a Cursium Ingot alongside a Heart of the Deep and Soul Crystal from Deeper and Darker. See kubejs/data/occultism/recipe/ritual/misc_miner_ancient_eldritch.json for the complete bill. Set aside those four before hatching, smithing or spending spares. The miner is optional.

## Pass 4 — walkthrough and detection map

Use the native Advancements tab for personal credit and the recipe viewer for exact ingredients and alternatives. No native manual required. Each row is an independent entry point. The right column names native paths under `cataclysm`. The questbook can demonstrate the craft, feeding and tactical lessons independently. Use small personal XP and supplies. Keep old overview IDs. No eye, star, boss drop, ritual part or automatic kill is a quest prize.

| Route and setup | Practice and next decision | Native advancement paths |
|---|---|---|
| A crafting table and one eye recipe | Read the map, throw a locator, keep it for a rematch | root |
| Void, End | Citadel, Golem for core, Guardian for gauntlet, choose fusion | find_ruined_citadel, kill_ender_golem, kill_ender_guardian |
| Monstrous, Nether | Blacksmith, wake and hit the head, split forge and pet uses | find_soul_black_smith, kill_monstrosity |
| Flame, Nether | Arena, Revenant ashes, altar, counter, budget three ingots | find_burning_arena, kill_revenant, kill_ignis |
| Mech, underground | Factory, EMP setup, star, powered phase, anvil | find_ancient_factory, kill_harbinger |
| Abyss, deep ocean | City, two different altars, flooded fight, egg decision | find_sunken_city, kill_leviathan |
| Desert, brush | Pyramid, dig carefully, necklace, charge, pet and bottle | find_cursed_pyramid, kill_remnant |
| Curse, snowy plains | Prison, tombstone, fight, recovery gear or ritual | find_frosted_prison, kill_maledictus |
| Storm, warm ocean | Acropolis, independent Clawdian and Scylla encounters, storm weapons | find_acropolis, kill_clawdian, kill_scylla |
| Eight principal personal kills | Check missing criteria, repeat only what is useful | kill_all_bosses |

All 21 displayed definitions inspected. Root detects a crafting table in inventory and can precede the book. Use it as background orientation only. The eight-location predicates check structures. Eleven individual kills and the all-eight challenge use player kill criteria. The challenge has eight separate required groups. Loot, assists and story order are poor substitutes. Exercise credited and uncredited co-op players, previously earned advancements, disabled respawns and effective tag, recipe and slot behavior in a disposable authorized candidate. No gameplay, runtime test or build in this research change.
