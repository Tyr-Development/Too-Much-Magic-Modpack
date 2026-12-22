// Physical denominations of the same personal Q Shop wallet; deliberately transmutable.
StartupEvents.registry('item', event => {
  event.create('tmm:coin').displayName('Coin').texture('minecraft:item/gold_nugget').maxStackSize(64)
  event.create('tmm:penny').displayName('Penny').texture('minecraft:item/copper_ingot').maxStackSize(64)
})
