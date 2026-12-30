# Atlas | Field, kitchen, fishing, drinks and home

By heatwaveqc, ChatGPT, and the Too Much Magic contributors.

Questbook handoff for #820, #410, #782 and #1190. This is source evidence for Minecraft 1.21.1 NeoForge. Compared Drive binaries to the Packwiz download digests or the first-party release manifest. Inspected ZIP resources, English interaction hints and relevant classes with JDK disassembly. Reviewed the Cozy Atlas branch at `985ce78e6d1b52f48926e9bcca497d8aebd60efc` and the [Crispy dossier](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/blob/85039640ef432b2a23c9a24bde620f0ef0081973/docs/mod-capabilities/mods/crispy.md). Current pins take precedence. The November 29 registry snapshot corroborates item names. Its static data cannot establish that a running server accepted a recipe, advancement or loot override.

The five routes add 54 lessons and revise four existing descriptions. Item tasks observe possession, including trade or gifts from other players. The checkmarks teach actions that possession cannot establish. This pass keeps the old rod, market, field, kitchen and tavern milestones. No second Prefab grant, free station upgrade, compelled alcohol use, duplicate native banner or required multiplayer partner.

## Farming & Gardening

The player takes one field from seed to maintenance, then chooses livestock, an orchard or a friend's flower. Food & Cooking owns the original Market, grain, egg and milk milestones. Seeds and small supplies support adjacent plots without paying the next objective.

| Route | Evidence and decisions |
| --- | --- |
| A Plot by the Door to Four Corners of an Orchard | Farm & Charm 1.1.30. Inspect the pack recipes under `kubejs/data/tmm/recipe/market/farm_and_charm`, including barley seeds. Compare crop maturity before and after one harvest. No assumption that every crop replants. |
| Two Lives of Soil to A Cart That Sows | Farm & Charm silo fertilizer and soil recipes, English tooltip entries for the pitchfork, well, sprinkler, scarecrow, plow and seeder. Tilling and spending soil are separate choices. No forced giant crop or unsupported mount. |
| Visitors at the Trough to A Place for Each Pet | Follow feeding, water, coop, nest and bowl tooltips. Trough instruction is manual because an existing reward supplies the item. Mounted progression stays in the horse and unicorn guides. |
| A Flower with Your Name to Send a Little Spring | Friendship Garden 0.1.0-dev. See `data/tmm_friendship_garden/recipe/friendship_flower.json`, `FriendshipRecipe`, `FriendshipRuntime`, `FriendshipBlockEntity` and `FriendshipConfig`. Craft manually to establish the maker. Planting by a friend does not transfer ownership. Use a benign splash away from the online maker to separate direct splash from transmission. Respect opt-in and PvP settings. |

## Food & Cooking

The campfire teaches a first meal. The shared pantry lesson tests what the table actually sees. The next cook can choose a river supper, a bakery or five cookie experiments. A spare bowl, jar or ingredient supports another serving. Food and Physiology remains authoritative for diets.

| Route | Pinned recipe or operation |
| --- | --- |
| Supper from the River and The Pantry Test | Aquaculture Delight 1.2.0 `recipe/cooking/bass_stew.json` uses a raw bass, cabbage, mushroom and bowl. Farmer's Delight 1.3.4 owns the hot pot. The pantry experiment leaves native specialist costs intact. |
| The Other Cutting Board to The Drying Hatch | Farm & Charm `recipe/cutting_board/chicken_parts`, `mincer/flour`, `pot_cooking/yeast`, `crafting_bowl/{dough,butter}`, `stove/grandmothers_strawberry_cake`, `roaster/bacon_with_eggs`. Distinguish tool cutting and empty-hand assembly. Brewery contributes grain drying to the silo. |
| The Baker’s Bench to A Table for the Road | Bakery 2.1.12 adds Farm & Charm bowl dough and board sandwiches. Bakery `recipe/jam_cooking/apple_jam.json` uses two apples and sugar for three jars at 600 heated ticks. Verify prompts, misses, quality and serving behavior in play. |
| Cookie Monster, That's an Ore-o?, The Fortunate Son, A Sweet Rush, Sweethearts | Crispy! 1.1. Compare dough smelting, the cocoa ring substitutions, village chest overrides, cinnamon roll and PB&J effects, and cutter consumption. Distinguish Bakery's sweet effect. Do not infer a magical diet exemption from a buff. |

**CR03 exception.** The requested consumption trigger exists in `data/crispy/advancement/husbandry/fortunate.json`. The November snapshot has the exact `crispy:husbandry/fortunate` entry with origin `static` and zero rows in its errors table. Its display icon uses the old `item` key. This is an unresolved load risk. The Fortunate Son asks the player to eat the cookie and self-report. Verify server reload logs and check the native advancement before and after eating, including Luck II and named paper. Once proven, use the original trigger in place of the checkmark. No substitute inventory credit or gameplay patch.

## Gone Fishing

Retain the existing six milestones from Ready Your Fishing Rod through Aquaculture's Neptunium Rod. The first two descriptions explain casting and why the cod item task also accepts a gift. New branches teach tackle, habitat, treasure and two lava providers. The optional treasure lesson has no rare item gate.

* Aquaculture 2.7.22. Inspect `TackleBoxContainer`, `Hooks`, `WormFarmBlock`, fish biome selection, `loot_table/box/neptunes_bounty.json` and the diamond and neptunium rod recipes. The box can yield equipment instead of ingots. Keep one bass whole for the pot.
* Lava Fishing 1.2.13. Compare `recipe/obsidian_fishing_rod.json`, `recipe/netherite_fishing_rod_smithing.json` and `EventFishingHook` with Nether Depths Upgrade 3.3's distinct blaze rod, scrap and chain recipe. Test both providers from one ledge. Do not infer identical eligibility or odds. Check #318 parchment treasure routing and #817 catch credit separately before documenting rates.

## Alcohol is Magic

Brewery 2.1.14 supersedes the older survey for this implementation. Check the pack Market hops recipe, `data/brewery/recipe/brewing/{wheat_beer,whiskey_ak,dark_brew}.json`, `BrewstationBlockEntity`, the timer and whistle entities and `BigBarrelBlockEntity`. The first batch uses hops, dried wheat and yeast. Copper uses dried oat, dried corn and yeast for AK Reserve. Netherite handles events. Dark Brew needs three specific whiskeys. Keep special encounters optional. Check barrel quality across a loaded week and a reload. Compare mug and bottle extraction before assuming placed drinks preserve components.

HerbalBrews 1.1.4 has an independent route from the welcome page. Check the Market tea blossom recipe, `TeaLeafBlockEntity`, `recipe/kettle_brewing`, `TeaKettleBlockEntity`, `JugBlockEntity`, `recipe/herbal_infusion.json` and `CauldronBlockEntity`. The two similarly named green tea blocks represent different drying stages. Try green, black, oolong and milk coffee in order, then compare jug serving with a three-potion flask. Verify heating, water loss, flask effects and recipe visibility before claiming runtime parity.

## Comfy Living

Choose a room, test a sample wall and furnish it for a purpose. A second path turns the fish display into a bath. The hammock and telescope finish a day outdoors.

* Rechiseled 1.2.5 and Crystalix 3.0.3. The one wand lesson follows `data/crystalix/recipe/crystalix_wand.json`, `CrystalixWand` and the controls translation. Try a single block before bulk editing. Check traversal from each side with Ghost Player on and off.
* Furniture 1.1.11. Compare `CofferBlockEntity`, `FishTankBlock`, `FishTankBlockEntity`, `TelescopeBlockEntity` and tooltips with the Cozy Atlas furniture survey. Pells is a practice target only. Keep the #475 interaction test separate. Steam is decorative.
* Comforts 9.0.5 and Beachparty 2.1.5. Check hook spacing, daytime sleep rules and placement beside a beach chair. Keep drinks in the existing palm bar chain.

## Next run

Test old-save continuity and fresh discovery, in particular the six moved fishing milestones, renamed index and split branches. Verify task detection and gift claims with a second teammate. Exercise the Market, heat sources, drinks, drying, native effect restrictions and solo garden route. Compare catch providers and village loot against effective server data. Record actual steps, outcomes and logs in #274. Include regional food add-ons, Sweet Cakes, Oaks Delight and the other culinary providers in the A-list food and creature survey. Flowerary remains dependent on intake. These are outstanding coverage checks, not proof of a complete food census.
