// #1100. The outer pool rolls these tables repeatedly with the same LootContext.
// Count actual rewards, including repeats, without touching other chest pools.
LootJS.lootTables(event => {
  for (const name of ['abandoned_mineshaft', 'desert_pyramid', 'jungle_temple',
      'simple_dungeon', 'spawn_bonus_chest', 'stronghold_corridor', 'village_blacksmith']) {
    let table = event.getLootTable('extrabotany:inject/' + name)
    if (table == null) {
      console.warn('[TMM Extra Botany] Missing injection table ' + name)
      continue
    }
    table.onDrop((context, loot) => {
      const data = context.getData()
      const key = 'tmm:extra_botany_chest_count'
      let used = Number(data[key] || 0)
      const items = loot.iterator()
      while (items.hasNext()) {
        let stack = items.next()
        if (used >= 3) {
          items.remove()
          continue
        }
        let keep = Math.min(stack.getCount(), 3 - used)
        if (keep < stack.getCount()) stack.setCount(keep)
        used += keep
      }
      data[key] = used
    })
  }
})
