// #1218. Keep legacy shared powders useful without putting Mahou's two
// gemstone catalysts in a furnace tag that would turn one gem into two.
ServerEvents.tags('item', event => {
  for (const material of ['iron', 'gold', 'quartz']) {
    event.add('c:dusts/' + material, 'mahoutsukai:powdered_' + material)
  }
  event.add('tmm:mahou_gold_catalysts', 'mahoutsukai:powdered_gold')
  event.add('tmm:mahou_gold_catalysts', 'neovitae:gold_dust')
})

ServerEvents.recipes(event => {
  // Keep the native tool item and shapeless crafting remainder. Write exact
  // inputs and counts after AU instead of matching a possibly rewritten ingot.
  for (const material of ['iron', 'gold', 'copper', 'lead', 'silver', 'quartz']) {
    let nativeRecipe = ['iron', 'gold', 'quartz'].includes(material)
    for (const count of [1, 2]) {
      let id = (nativeRecipe ? 'mahoutsukai:powdered_' : 'tmm:mahou/') + material + (count === 2 ? '_2' : '')
      let input = {tag: 'c:raw_materials/' + material}
      if (material === 'quartz') {
        input = count === 1 ? {item: 'minecraft:quartz'} : {tag: 'c:ores/quartz'}
      }
      if (nativeRecipe) event.remove({id: id})
      event.custom({
        type: 'minecraft:crafting_shapeless',
        ingredients: [input, {item: count === 1 ? 'mahoutsukai:hammer' : 'mahoutsukai:mortar_and_pestle'}],
        result: {id: 'neovitae:' + material + '_dust', count: count}
      }).id(id)
    }
  }

  // Only these two native recipes consume a shared powder. Mana Circuit and
  // First Sorcery still use the distinct native emerald and diamond catalysts.
  for (const recipe of ['mahoujin_projector', 'mystic_code']) {
    event.replaceInput({id: 'mahoutsukai:' + recipe}, 'mahoutsukai:powdered_gold',
      Ingredient.of('#tmm:mahou_gold_catalysts'))
  }

  // Do NOT add extra furnace recipes here: the already-loaded, AU-unified
  // Primal Magick iron-grit furnace recipes and Neo Vitae gold-dust recipes
  // each accept the *full* c:dusts/iron or c:dusts/gold tag, including
  // Mahou powders and Occultism dusts. Adding tmm:* tag-wide furnace
  // recipes created four overlapping Polymorph groups, with no new inputs.

  // Remove the obvious ingot -> dust shortcuts from the two smeltable metals.
  // Audit all other crushing routes against the exact jar before release.
  event.remove({ id: 'occultism:crushing/iron_dust_from_ingot' })
  event.remove({ id: 'occultism:crushing/gold_dust_from_ingot' })
})
