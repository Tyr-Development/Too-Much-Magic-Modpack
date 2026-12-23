// #1135: one bonus per death, outside EvilCraft's Looting and Scavenger table rolls.
if (Platform.isLoaded('evilcraft') && Platform.isLoaded('apotheosis')) {
  let GenContext = Java.loadClass('dev.shadowsoffire.apotheosis.tiers.GenContext')
  let LootRarity = Java.loadClass('dev.shadowsoffire.apotheosis.loot.LootRarity')
  let ItemStack = Java.loadClass('net.minecraft.world.item.ItemStack')

  EntityEvents.drops('evilcraft:netherfish', event => {
    let fish = event.entity
    if (event.level.isClientSide() || !fish.isDeadOrDying()) return

    // Use the causing entity, including a projectile's owner. Exclude simulated kills.
    let killer = event.source.actual
    if (!killer || !killer.isServerPlayer() || killer.isFake()) return
    let data = fish.getPersistentData()
    if (data.getBoolean('tmm.netherfish_salvage')) return

    let context = GenContext.forPlayerAtPos(fish.getRandom(), killer, fish.blockPosition())
    let bonus = new ItemStack(LootRarity.random(context).getMaterial(), 1)
    // Apotheosis Festive copies unmarked drops. Protect only this stack.
    bonus.setMarked(true)
    event.addDrop(bonus)
    data.putBoolean('tmm.netherfish_salvage', true)
  })
}
