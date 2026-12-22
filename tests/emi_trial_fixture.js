// Simulate the two independent native requirement states and EMI indexes, never boot Minecraft.
var hammer = 'primalmagick:earthshatter_hammer', table = 'primalmagick:wand_glamour_table'
var arc = 'primalmagick:arcane_crafting', gem = 'arcanearchives:gemcutting'
var locked = true, duplicate = false, missing = false, grid = false, screen = null
var tick, login, logout, onBake, emi, reloads = 0, reports = [], pages = []
var ClientEvents = {loggedIn: f => login = f, loggedOut: f => logout = f, tick: f => tick = f}
var RecipeViewerEvents = {removeCategories: f => onBake = f}
var Item = {of: x => x}
var loaded = profile === 'stock' ? {} : (profile === 'tmrv'
  ? {jei: '19.70.0.469', toomanyrecipeviewers: '0.9.4+mc.21.1'} : {jei: '19.64.0.455'})
var Platform = {
  isLoaded: id => !!loaded[id],
  getInfo: id => ({getVersion: () => loaded[id]})
}
var console = {info: x => {}}
var JsonIO = {read: path => ({schema: 1, profile: profile}), write: (path, data) => {
  if (data.error) throw Error(data.error)
  reports.push(data)
}}
function check(ok, msg) { if (!ok) throw Error(profile + ' ' + msg) }
function list(a) { a.size = () => a.length; a.contains = x => a.indexOf(x) >= 0; return a }
function Bench() {
  this.equals = x => x === this
  this.getSlot = i => ({getItem: () => ({isEmpty: () => !grid, copy: () => 'wand'})})
}
function Context(screen, inv, kind) { check(kind === 'fill', 'wrong context') }
var classes = {
  AtomicReference: AtomicReference, HashSet: HashSet, EmiRegistryImpl: Registry,
  EmiApi: {getRecipeManager: () => emi, getHandledScreen: () => screen},
  EmiStack: Item, ResourceLocation: {parse: v => v},
  EmiReloadManager: {isLoaded: () => true, reload: () => { reloads++; bake() }},
  RecipeTypesPM: {ARCANE_CRAFTING: {get: () => arc}}, ArcaneArchives: {GEM_TYPE: {get: () => gem}},
  ArcaneWorkbenchMenu: Bench, CraftingInput: {of: (w, h, slots) => slots},
  ItemStack: {matches: (wand, stack) => wand === 'wand'},
  EmiCraftContext: Context, EmiCraftContext$Type: {FILL_BUTTON: 'fill'},
  EmiRecipeFiller: {getFirstValidHandler: () => ({
    supportsRecipe: () => true, getInventory: () => ({}), canCraft: () => !missing,
    craft: () => { throw Error('must not mutate inventory') }
  })}
}
var Java = {loadClass: name => classes[name.substring(name.lastIndexOf('.') + 1)]}
function holder(id) {
  let source = id === hammer ? 'primalmagick:earth' : 'primalmagick:moon'
  return {id: () => id, value: () => ({
    getRequirement: () => ({isEmpty: () => false, get: () => ({isMetBy: player => !player.locked})}),
    getIngredients: () => [ingredient(id === hammer ? 'primalmagick:essence_shard_earth' : 'primalmagick:wood_table')],
    getManaCosts: () => ({getSources: () => [{getId: () => source}], getAmount: () => id === hammer ? 2000 : 4000}),
    matches: (input, level) => id === hammer && input.length === 9
  })}
}
var quartz = 'arcanearchives:shaped_quartz'
var gems = ['arcanearchives:radiant_trove', 'arcanearchives:radiant_tank']
function ingredient(id) {
  return {isEmpty: () => false, getItems: () => [{getItem: () => id}], test: x => x === id}
}
var nativeManager = {byKey: key => ({isEmpty: () => false, get: () => ({value: () => ({
  getSoulCost: () => 1, getDuration: () => 10, getActivationItem: () => ingredient('minecraft:hopper'), getIngredients: () => []
})})}), equals: v => v === nativeManager, getAllRecipesFor: type => type === arc ?
  list([holder(hammer), holder(table)]) : list(gems.map(id => ({value: () => ({recipe: () => ({
    output: () => id, count: () => 4, ingredients: () => [{id: () => quartz, count: () => 2, matches: s => s === quartz}]
  })})})))}
function stack(id, n) {
  return {isEmpty: () => false, getId: () => id, getAmount: () => n, getItemStack: () => id, getEmiStacks: () => list([stack(id, n)])}
}
function page(cat, out, ingredient, n) {
  return {recipe: holder(out), getCategory: () => ({getId: () => cat}), getId: () => 'jei:/' + out.replace(':', '/'),
    getOutputs: () => [stack(out, n)], getInputs: () => [stack(ingredient, cat === gem ? 2 : 1)], supportsRecipeTree: () => true}
}
function bake() {
  if (onBake) onBake({})
  let iron = 'irons_spellbooks:arcane_anvil'
  let all = [page(iron, 'test:output', 'test:input', 1)]
  if (profile !== 'stock') {
    all.push(page(arc, hammer, 'primalmagick:essence_shard_earth', 1), page(arc, table, 'primalmagick:wood_table', 1))
    gems.forEach(id => all.push(page(gem, id, quartz, 4)))
    all.push(page('goety:ritual', 'goety:soul_absorber', 'minecraft:hopper', 1),
      page('goety:ritual_forge', 'goety:soul_absorber', 'minecraft:hopper', 1))
    if (duplicate) all.push(page(arc, hammer, 'primalmagick:essence_shard_earth', 1))
  }
  pages = all.filter(r => !Registry.filter || !Registry.filter.test(r))
  let stations = {}
  stations[arc] = 'primalmagick:arcane_workbench'
  stations[gem] = 'arcanearchives:gemcutters_table'
  stations['goety:ritual'] = 'goety:dark_altar'
  let categories = [arc, gem, iron, 'goety:ritual', 'goety:ritual_forge']
  let thisEmi = {
    equals: x => x === thisEmi, getCategories: () => categories.map(k => ({getId: () => k})),
    getRecipes: c => list(pages.filter(r => r.getCategory().getId() === c.getId())),
    getWorkstations: c => [stack(stations[c.getId()], 1)],
    getRecipesByOutput: x => list(pages.filter(r => r.getOutputs()[0].getId() === x)),
    getRecipesByInput: x => list(pages.filter(r => r.getInputs()[0].getId() === (x.getId ? x.getId() : x))),
    getRecipe: x => pages.filter(r => r.getId() === x)[0]
  }
  emi = thisEmi
}
function run() {
  let client = {level: {getRecipeManager: () => nativeManager}, player: {locked: locked}}
  for (let i = 0; i < 80; i++) tick({client: client})
  return reports[reports.length - 1]
}
function exercise() {
  login()
  bake()
  let before = run()
  check(before.arcane === 0, 'initial state')
  if (profile === 'stock') {
    check(before.problems.some(x => x.indexOf('Gemcutting coverage') === 0), 'missed missing station')
    logout()
    loaded.jei = '19.64.0.455'
    login()
    let rejected = false
    try { run() } catch (e) { rejected = String(e).indexOf('Wrong loaded bridge') >= 0 }
    check(rejected, 'accepted stock with JEI restored by launcher')
    return
  }
  let guard = profile === 'guarded'
  check(before.problems.some(x => x.indexOf('Locked lookup') === 0) === !guard, 'locked Recipes/Uses')
  check(guard || !onBake, 'changed raw trial')
  locked = false
  let after = run()
  check(after.arcane === 2 && !after.problems.length, 'unlock: ' + after.problems.join(','))
  let stable = reloads
  run()
  check(stable === reloads && (guard ? stable > 0 : stable === 0), 'unexpected reload')
  let menu = new Bench()
  screen = {getMenu: () => menu}
  check(run().result[hammer] === 'can fill', 'missing handler')
  grid = true
  let result = run()
  check(result.wandUnchanged && result.matches[0] === hammer, 'grid and wand')
  missing = true
  grid = false
  menu = new Bench()
  check(run().result[table] === 'cannot fill', 'missing ingredient')
  screen = null
  duplicate = true
  bake()
  check(run().problems.some(x => x.indexOf('Duplicate Arcane page') === 0), 'missed duplicate')
  logout()
  locked = true
  duplicate = false
  login()
  bake()
  let other = run()
  check(other.arcane === 0 && (other.problems.length === 0) === guard, 'another player inherited unlock')
}
