// #1121. Disposable client only. Capture EMI's baked indexes, never change server recipes.
var TmmEmiTrial = (function () {
  const config = JsonIO.read('kubejs/config/tmm-emi-trial.json')
  if (!config || Number(config.schema) !== 1) return
  const ResourceLocation = Java.loadClass('net.minecraft.resources.ResourceLocation')
  const Api = Java.loadClass('dev.emi.emi.api.EmiApi')
  const Stack = Java.loadClass('dev.emi.emi.api.stack.EmiStack')
  const Reload = Java.loadClass('dev.emi.emi.runtime.EmiReloadManager')
  const Types = Java.loadClass('com.verdantartifice.primalmagick.common.crafting.RecipeTypesPM')
  const Archives = Java.loadClass('com.arcanearchives.reborn.ArcaneArchives')
  const HashSet = Java.loadClass('java.util.HashSet')
  const Atomic = Java.loadClass('java.util.concurrent.atomic.AtomicReference')
  const allowed = new Atomic()
  const baked = new Atomic()
  const guarded = String(config.profile) === 'guarded'
  // A launcher can restore the default provider between staging and joining a world.
  function verifyBridge() {
    let profile = String(config.profile)
    let tmrv = Platform.isLoaded('toomanyrecipeviewers')
    let jei = Platform.isLoaded('jei') ? String(Platform.getInfo('jei').getVersion()) : null
    let expected = profile === 'stock' ? null : (profile === 'tmrv' ? '19.70.0.469' : '19.64.0.455')
    if (tmrv !== (profile === 'tmrv') || jei !== expected) {
      throw Error('Wrong loaded bridge for ' + profile + ' (JEI ' + jei + ', TMRV ' + tmrv + ')')
    }
  }
  const ARC = 'primalmagick:arcane_crafting'
  const GEM = 'arcanearchives:gemcutting'
  const TABLE = 'arcanearchives:gemcutters_table'
  const BENCH = 'primalmagick:arcane_workbench'
  const samples = {
    'primalmagick:earthshatter_hammer': ['primalmagick:essence_shard_earth', 'primalmagick:earth', 2000],
    'primalmagick:wand_glamour_table': ['primalmagick:wood_table', 'primalmagick:moon', 4000]
  }
  const directory = 'kubejs/export/tmm-emi/'
  let session, sample, ticks, lastManager, lastAllowed, lastMenu, failed, pending, current

  function reset() {
    allowed.set(null)
    baked.set(null)
    lastManager = lastAllowed = lastMenu = current = pending = null
    session = String(Date.now())
    ticks = sample = 0
    failed = false
  }

  function category(r) { return String(r.getCategory().getId()) }

  // 1.1.24 JEMI keeps the original holder, even if the display has a synthetic jei:/... ID.
  function original(r) {
    let holder = r.recipe
    if (!holder || typeof holder.id !== 'function') holder = r.getBackingRecipe()
    return holder ? String(holder.id()) : null
  }

  // Only the extra guarded JEMI trial installs a filter. KubeJS posts this during EMI
  // registration. The pinned registry's removeRecipes predicates run before ALL indexes.
  // Freeze the client's decisions for the worker. Never consult a Player off-thread.
  if (guarded) {
    let TrialRegistry = Java.loadClass('dev.emi.emi.registry.EmiRegistryImpl')
    RecipeViewerEvents.removeCategories(event => {
      let visible = allowed.get()
      baked.set(visible)
      new TrialRegistry()['removeRecipes(java.util.function.Predicate)'](r => {
        if (category(r) !== ARC) return false
        if (visible == null) return true
        try { return !visible.contains(original(r)) }
        catch (e) { return true }
      })
    })
  }

  function research(manager, player) {
    let visible = new HashSet()
    let examples = {}
    let holders = manager.getAllRecipesFor(Types.ARCANE_CRAFTING.get())
    holders.forEach(holder => {
      let id = String(holder.id())
      let recipe = holder.value()
      let requirement = recipe.getRequirement()
      if (requirement.isEmpty() || requirement.get().isMetBy(player)) visible.add(id)
      if (samples[id]) examples[id] = recipe
    })
    return {visible: visible, total: holders.size(), examples: examples}
  }

  function stacks(ingredients) {
    let ids = []
    ingredients.forEach(i => i.getEmiStacks().forEach(s => ids.push(String(s.getId()))))
    return ids
  }

  function lookup(emi, output, cat) {
    let results = []
    emi.getRecipesByOutput(Stack.of(Item.of(output))).forEach(r => {
      if (category(r) === cat) results.push(r)
    })
    return results
  }

  function produces(r, output, count) {
    let found = false
    r.getOutputs().forEach(s => {
      if (String(s.getId()) === output && Number(s.getAmount()) === count) found = true
    })
    return found
  }

  function usedBy(emi, input, r) {
    return emi.getRecipesByInput(Stack.of(Item.of(input))).contains(r)
  }

  function capture(emi, native, state) {
    let problems = [], categories = {}, stations = {}, shown = {}, checks = {}
    // Inputs can contain alternatives. Count slots once, even when several items match.
    function verifyInputs(r, expected, label) {
      if (!r) return
      let remaining = []
      r.getInputs().forEach(i => {
        if (!i.isEmpty()) remaining.push(i)
      })
      expected.forEach(cost => {
        let amount = 0
        remaining = remaining.filter(i => {
          let matched = false
          i.getEmiStacks().forEach(s => {
            if (cost.matches(s.getItemStack()) && emi.getRecipesByInput(s).contains(r)) matched = true
          })
          if (matched) amount += Number(i.getAmount())
          return !matched
        })
        if (amount !== Number(cost.count())) problems.push('Input/Uses ' + label + ' ' + cost.id())
      })
      if (remaining.length) problems.push('Extra ingredients ' + label)
    }
    emi.getCategories().forEach(c => {
      let id = String(c.getId())
      if (categories[id] !== undefined) problems.push('Duplicate category ' + id)
      let pages = emi.getRecipes(c)
      categories[id] = pages.size()
      if (id === ARC || id === GEM || id.indexOf('goety:ritual') === 0)
        stations[id] = stacks(emi.getWorkstations(c))
      if (id === ARC) pages.forEach(r => {
        let key = original(r)
        if (!key || !state.visible.contains(key)) problems.push('Unexpected Arcane page ' + key)
        else if (shown[key]) problems.push('Duplicate Arcane page ' + key)
        else shown[key] = true
      })
    })
    state.visible.forEach(key => {
      if (!shown[String(key)]) problems.push('Missing Arcane page ' + key)
    })
    function page(output, cat, count, input, station) {
      let pages = lookup(emi, output, cat)
      let key = cat + '/' + output
      let r = pages[0]
      let uses = !!r && usedBy(emi, input, r)
      let amount = !!r && produces(r, output, count)
      let catalyst = (stations[cat] || []).indexOf(station) !== -1
      checks[key] = {pages: pages.length, uses: uses, amount: amount, station: catalyst,
        tree: !!r && r.supportsRecipeTree(), id: r ? String(r.getId()) : null}
      if (pages.length !== 1 || !uses || !amount || !catalyst) problems.push('Check ' + key)
      return r
    }
    Object.keys(samples).forEach(id => {
      let target = samples[id], recipe = state.examples[id]
      if (!recipe) { problems.push('Missing native ' + id); return }
      if (!state.visible.contains(id)) {
        let leak = lookup(emi, id, ARC).length > 0
        emi.getRecipesByInput(Stack.of(Item.of(target[0]))).forEach(r => {
          if (category(r) === ARC && produces(r, id, 1)) leak = true
        })
        let synthetic = ResourceLocation.parse('jei:/' + id.replace(':', '/'))
        let byId = emi.getRecipe(synthetic) || emi.getRecipe(ResourceLocation.parse(id))
        if (leak || (byId && category(byId) === ARC)) problems.push('Locked lookup leak ' + id)
        checks[id] = {unlocked: false}
        return
      }
      let r = page(id, ARC, 1, target[0], BENCH)
      let expected = []
      // Group equivalent occupied slots for these two fixed native examples.
      recipe.getIngredients().forEach(i => {
        if (i.isEmpty()) return
        let first = i.getItems()[0]
        if (!first) { problems.push('Unresolved ingredient ' + id); return }
        let same = expected.filter(x => x.matches(first))[0]
        if (same) same.n++
        else expected.push({n: 1, matches: s => i.test(s), count: function () { return this.n },
          id: () => String(first.getItem())})
      })
      verifyInputs(r, expected, id)
      let mana = {}, costs = recipe.getManaCosts()
      costs.getSources().forEach(s => { mana[String(s.getId())] = costs.getAmount(s) })
      checks[id] = {unlocked: true, mana: mana}
      if (!r || !r.supportsRecipeTree() || original(r) !== id || mana[target[1]] !== target[2])
        problems.push('Check tree, identity or native mana ' + id)
    })
    let gems = native.getAllRecipesFor(Archives.GEM_TYPE.get())
    if (!gems.size()) problems.push('No native Gemcutting recipes')
    let gemOutputs = {}
    gems.forEach(h => {
      let gem = h.value().recipe(), out = String(gem.output())
      gemOutputs[out] = true
      let pages = lookup(emi, out, GEM)
      if (pages.length !== 1 || !produces(pages[0], out, gem.count())) {
        problems.push('Gemcutting coverage ' + out)
        return
      }
      verifyInputs(pages[0], gem.ingredients(), out)
    })
    ;['arcanearchives:radiant_trove', 'arcanearchives:radiant_tank'].forEach(id => {
      if (!gemOutputs[id]) problems.push('Missing native ' + id)
      page(id, GEM, 4, 'arcanearchives:shaped_quartz', TABLE)
    })
    let ritual = page('goety:soul_absorber', 'goety:ritual', 1, 'minecraft:hopper', 'goety:dark_altar')
    let nativeRitual = native.byKey(ResourceLocation.parse('goety:soul_absorber'))
    if (nativeRitual.isEmpty()) problems.push('Missing native Soul Absorber')
    else {
      let data = nativeRitual.get().value()
      checks['goety:soul_absorber'] = {cost: data.getSoulCost(), duration: data.getDuration()}
      if (data.getSoulCost() !== 1 || data.getDuration() !== 10) problems.push('Check native ritual cost and duration')
      let expected = [data.getActivationItem()]
      data.getIngredients().forEach(i => expected.push(i))
      verifyInputs(ritual, expected.map(i => ({count: () => 1, id: () => String(i),
        matches: stack => i.test(stack)})), 'goety:soul_absorber')
    }
    let forge = lookup(emi, 'goety:soul_absorber', 'goety:ritual_forge')
    if (forge.length !== 1 || !usedBy(emi, 'minecraft:hopper', forge[0]))
      problems.push('Check Goety Forge ritual')
    if (!categories['irons_spellbooks:arcane_anvil'])
      problems.push('Iron\'s Arcane Anvil control missing')
    return {categories: categories, stations: stations, checks: checks, problems: problems,
      arcane: state.visible.size(), loadedArcane: state.total, gems: gems.size()}
  }

  function save(kind, result) {
    result.trial = config
    result.session = session
    result.sample = ++sample
    let file = directory + kind + '-' + session + '-' + sample + '.json'
    JsonIO.write(file, result)
    console.info('TMM_EMI ' + file)
  }

  // Observe the actual open screen. canCraft is the FILL_BUTTON simulation, never craft().
  function workbench(client, emi, state) {
    let screen = Api.getHandledScreen()
    if (!screen) { lastMenu = null; return }
    let Bench = Java.loadClass('com.verdantartifice.primalmagick.common.menus.ArcaneWorkbenchMenu')
    if (!(screen.getMenu() instanceof Bench)) { lastMenu = null; return }
    let menu = screen.getMenu()
    if (lastMenu && lastMenu.menu.equals(menu)) {
      if (!lastMenu.done) {
        let grid = []
        for (let i = 1; i <= 9; i++) grid.push(menu.getSlot(i).getItem())
        if (!grid.some(s => !s.isEmpty())) return
        let Input = Java.loadClass('net.minecraft.world.item.crafting.CraftingInput')
        let ItemStack = Java.loadClass('net.minecraft.world.item.ItemStack')
        let input = Input.of(3, 3, grid)
        let matches = Object.keys(samples).filter(id => state.visible.contains(id) &&
          state.examples[id] && state.examples[id].matches(input, client.level))
        save('grid', {matches: matches, wandUnchanged: ItemStack.matches(lastMenu.wand, menu.getSlot(10).getItem()),
          initial: lastMenu.result})
        lastMenu.done = true
      }
      return
    }
    let Filler = Java.loadClass('dev.emi.emi.registry.EmiRecipeFiller')
    let Context = Java.loadClass('dev.emi.emi.api.recipe.handler.EmiCraftContext')
    let Type = Java.loadClass('dev.emi.emi.api.recipe.handler.EmiCraftContext$Type')
    let result = {}, empty = true
    for (let i = 1; i <= 9; i++) if (!menu.getSlot(i).getItem().isEmpty()) empty = false
    Object.keys(samples).forEach(id => {
      if (!state.visible.contains(id)) { result[id] = 'locked'; return }
      let pages = lookup(emi, id, ARC)
      if (pages.length !== 1) { result[id] = 'missing or duplicate'; return }
      let r = pages[0], handler = Filler.getFirstValidHandler(r, screen)
      if (!handler || !handler.supportsRecipe(r)) { result[id] = 'unsupported'; return }
      let ctx = new Context(screen, handler.getInventory(screen), Type.FILL_BUTTON)
      result[id] = handler.canCraft(r, ctx) ? 'can fill' : 'cannot fill'
    })
    lastMenu = {menu: menu, result: result, done: !empty, wand: menu.getSlot(10).getItem().copy()}
    save('handler', {result: result, empty: empty})
  }

  function tick(client) {
    if (failed || !client.player || !client.level || ++ticks % 10 !== 0) return
    try {
      if (current == null) verifyBridge()
      let native = client.level.getRecipeManager()
      // Poll only on this temporary client. Keep per-tick UI observations cheap.
      if (current == null || ticks % 40 === 0 || !current.manager.equals(native)) {
        current = research(native, client.player)
        current.manager = native
        allowed.set(current.visible)
      }
      let state = current
      if (!Reload.isLoaded()) return
      let emi = Api.getRecipeManager()
      if (lastManager && !lastManager.equals(emi)) {
        state = current = research(native, client.player)
        current.manager = native
        allowed.set(state.visible)
      }
      if (guarded && !state.visible.equals(baked.get())) {
        if (pending && pending.equals(state.visible)) throw Error('Research filter did not register')
        pending = state.visible
        Reload.reload()
        return
      }
      pending = null
      if (lastManager == null || !lastManager.equals(emi) || !state.visible.equals(lastAllowed)) {
        save('index', capture(emi, native, state))
        lastManager = emi
        lastAllowed = state.visible
        lastMenu = null
      }
      workbench(client, emi, state)
    } catch (e) {
      failed = true
      save('error', {error: String(e).slice(0, 360)})
    }
  }
  reset()
  ClientEvents.loggedIn(event => reset())
  ClientEvents.loggedOut(event => reset())
  ClientEvents.tick(event => tick(event.client))
})()
