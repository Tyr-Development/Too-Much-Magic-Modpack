// Offline KubeJS event fixtures. Each phase gets its own Rhino scope.
// The expected handler inventory at the bottom guards against silent omissions.
var fixturePath, fixtureEvent, handlers = [], errors = [], messages = []
var console = {
  info: message => messages.push(String(message)),
  warn: message => messages.push(String(message)),
  error: message => errors.push(fixturePath + ' ' + fixtureEvent + ': ' + message)
}
function capture(type) {
  return (target, callback) => {
    handlers.push({path: fixturePath, type: type, run: callback || target, target: callback ? target : null})
  }
}
var FTBQuestsEvents = {completed: capture('completed')}
var StartupEvents = {registry: capture('registry')}
var ItemEvents = {modification: capture('modification')}
var ServerEvents = {tags: capture('tags'), recipes: capture('recipes'), basicCommand: capture('basicCommand')}
var NativeEvents = {onEvent: capture('onEvent')}
var EntityEvents = {drops: capture('drops'), beforeHurt: capture('beforeHurt'),
                    afterHurt: capture('afterHurt'), spawned: capture('spawned')}
var LootJS = {modifiers: capture('modifiers'), lootTables: capture('lootTables')}
var Platform = {isLoaded: id => true}
var Ingredient = {of: value => value}, Item = Ingredient
var LootType = {CHEST: 'chest'}, LootEntry = {of: id => ({withWeight: weight => id})}
var Registry = {of: id => ({getKeys: () => ['test:z', 'test:a']})}

function expect(condition, message) {
  if (!condition) throw new Error(message)
}

// A representative action for each live event family. Stub only the used API surface.
function sampleEvent() {
  let chain = () => event
  let entry = () => ({isSimple: () => true, isItem: () => true, getItem: () => ({id: 'native'}),
    getWeight: () => 1, getQuality: () => 0, setWeight: chain, setQuality: chain})
  let rabbit = {type: 'minecraft:rabbit', getTags: () => ({contains: tag => true}), kill: chain}
  let level = {registryAccess: () => ({registryOrThrow: () => ({})}), isClientSide: () => false, getBlockState: () => ({
    getBlock: () => 'mahoutsukai:mahoujin', useItemOn: () => ({consumesAction: () => true})})}
  let event = {
    create: chain, displayName: chain, texture: chain, maxStackSize: chain, glow: chain,
    modify: (id, fn) => fn(event), setTier: fn => fn(event), setUses: chain, setSpeed: chain,
    setFood: chain, useAnimation: chain, modifyFood: fn => fn(event), usingConvertsTo: chain,
    alwaysEdible: chain, setFireResistant: chain, setMaxStackSize: chain,
    add: chain, remove: chain, id: chain, replaceInput: chain, custom: chain, stonecutting: chain,
    get: () => ({getObjectIds: () => ['test:apple', 'test:pie', 'test:melon']}),
    getUsePhase: () => 'BLOCK', getLevel: () => level, getHand: chain, getPos: chain,
    getPlayer: () => ({getItemInHand: () => ({shrink: chain}), setItemInHand: chain, isCreative: () => false}),
    getItemStack: () => ({isEmpty: () => false, getItem: () => 'neovitae:iron_dust'}),
    getUseOnContext: () => ({getHitResult: chain}), cancelWithResult: chain,
    level: level, damage: 1, entity: rabbit, source: {actual: rabbit, is: type => type === 'bite'},
    cancel: chain, addTableModifier: chain, name: chain,
    customAction: action => action(event, {iterator: () => ({hasNext: () => false})}),
    getLootTable: () => ({firstPool: () => ({
      getEntries: () => [entry(), entry(), entry(), entry(), entry(), entry()], addEntry: chain})})
  }
  return event
}

// Deterministic registry and item providers for the actual trader factories.
function FixtureStack(item, count) {
  this.count = count
  this.setMarked = value => { this.marked = value }
  this.isEmpty = () => false
  this.getItem = () => item
}
function FixtureRelic() { this.getDefaultInstance = () => new FixtureStack(this) }
var fixtureRelic = new FixtureRelic()
function fixtureGlyph(tier) {
  return {get: () => ({id: 'glyph' + tier, spellPart: {
    isEnabled: () => true, getRegistryName: () => 'glyph' + tier, getConfigTier: () => ({value: tier})}})}
}
var fixtureClasses = {
  'ClaimRewardEvent$Pre': {EVENT: {register: capture('claim')}},
  EventResult: {pass: () => true, interruptFalse: () => false},
  NewbieMode: {isNewbie: p => p.newbie},
  BuiltInRegistries: {
    ITEM: {get: id => id, getKey: item => item.id || item,
           entrySet: () => ({toArray: () => [{getValue: () => fixtureRelic}]})},
    BLOCK: {getKey: id => id}, DATA_COMPONENT_TYPE: {get: id => id}
  },
  DamageTypes: {GENERIC_KILL: 'kill', PLAYER_ATTACK: 'melee', MOB_ATTACK: 'bite'},
  ResourceLocation: {parse: id => id}, TagKey: {create: (type, id) => id},
  Registries: {ENCHANTMENT: 'enchantment'}, DataComponents: {}, Enchantment: {}, 'ItemEnchantments$Mutable': {},
  ItemStack: FixtureStack, RelicItem: FixtureRelic, ArtifactItem: function() {},
  Items: {EMERALD: 'emerald', LAPIS_LAZULI: 'lapis', DIAMOND: 'diamond'},
  Optional: {empty: () => null, of: x => x}, ItemCost: function(item, n) { this.count = n },
  MerchantOffer: function(cost, other, stack) { this.getResult = () => stack },
  GenContext: {standalone: () => ({tier: () => ({getSerializedName: () => 'haven'})})},
  WorldTier: {HAVEN: 'haven'}, LootRarity: {}, AffixHelper: {hasAffixes: () => true},
  LootController: {createRandomLootItem: () => new FixtureStack('affix')},
  GlyphRegistry: {
    getGlyphItemMap: () => ({values: () => ({toArray: () => [1, 2, 3].map(fixtureGlyph)})}),
    getDefaultStartingSpells: () => ({contains: () => false})
  },
  Config: {isGlyphEnabled: () => true}, ItemRegistry: {INK_UNCOMMON: {get: () => 'ink'}}
}
var Java = {cast: (type, fn) => fn, loadClass: name => {
  let value = fixtureClasses[name.split('.').pop()]
  if (!value) throw new Error('Missing fixture for ' + name)
  return value
}}

function checkTrader(handler) {
  expect(handler.target === 'minecraft:wandering_trader', 'wrong entity')
  let nativeOffer = {getResult: () => new FixtureStack('native')}
  let banned = {getResult: () => new FixtureStack('relics:ring_of_the_seven_deadly_sins')}
  let list = [nativeOffer, banned], markers = {}
  let offers = {size: () => list.length, get: i => list[i], add: offer => list.push(offer), remove: i => list.splice(i, 1)}
  let event = {entity: {
    getLevel: () => ({isClientSide: () => false, getNearestPlayer: () => null}),
    getUuid: () => 'fixture', blockPosition: () => 0, getOffers: () => offers,
    getPersistentData: () => ({getInt: key => markers[key] || 0, putInt: (key, value) => { markers[key] = value }}),
    getRandom: () => ({nextInt: bound => 0})
  }}
  handler.run(event)
  let ids = list.map(offer => offer.getResult().getItem())
  expect(list.length === 11 && list[0] === nativeOffer && !list.includes(banned), 'expected native + ten valid offers')
  expect(ids.slice(1, 6).map(item => item.id || item).join() === 'affix,glyph1,glyph2,glyph3,ink'
    && ids[6] === fixtureRelic && new Set(ids.slice(7)).size === 4, 'wrong trader stock')
  let original = list.slice()
  list.push(banned)
  handler.run(event)
  expect(list.length === 11 && original.every((offer, i) => offer === list[i]), 'rejoin changed stock or missed blacklist')
}

function checkNetherfish(handler) {
  expect(handler.target === 'evilcraft:netherfish', 'wrong Netherfish target')
  let rolls = 0, pos = {}, rng = {}
  fixtureClasses.GenContext.forPlayerAtPos = (random, player, at) => {
    expect(random === rng && at === pos, 'wrong death context')
    return {tier: player.tier}
  }
  fixtureClasses.LootRarity.random = context => {
    rolls++
    return {getMaterial: () => 'material-' + context.tier}
  }
  let player = {isServerPlayer: () => true, isFake: () => false}
  let run = (killer, client, dead, looting, expected) => {
    let tags = {}, before = rolls
    let powder = {id: 'minecraft:gunpowder', count: 1 + looting}, drops = [powder]
    let event = {
      level: {isClientSide: () => client}, source: {actual: killer, immediate: {}},
      entity: {isDeadOrDying: () => dead, blockPosition: () => pos, getRandom: () => rng,
        getPersistentData: () => ({getBoolean: k => tags[k], putBoolean: (k, v) => { tags[k] = v }})},
      addDrop: stack => drops.push(stack)
    }
    handler.run(event)
    handler.run(event) // replay the same death
    expect(drops[0] === powder && powder.count === 1 + looting && !powder.marked, 'native loot changed')
    expect(drops.length === 1 + expected && rolls === before + expected, 'wrong number of salvage rolls')
    if (expected) expect(drops[1].getItem() === 'material-' + killer.tier &&
      drops[1].count === 1 && drops[1].marked, 'wrong tier, count or Festive protection')
  }
  for (let tier of ['haven', 'pinnacle']) {
    player.tier = tier
    for (let looting of [0, 10]) run(player, false, true, looting, 1)
  }
  run(null, false, true, 0, 0)
  run({isServerPlayer: () => false}, false, true, 0, 0)
  run({isServerPlayer: () => true, isFake: () => true}, false, true, 0, 0)
  run(player, true, true, 0, 0)
  run(player, false, false, 0, 0)
  delete fixtureClasses.GenContext.forPlayerAtPos
  delete fixtureClasses.LootRarity.random
}

function checkIntroClaim(handler) {
  let player = {newbie: true, isAdvancementDone: id => false, tell: msg => messages.push(msg),
    isCreative: () => false, isSpectator: () => false, getInventory: () => ({getFreeSlot: () => 0})}
  let claim = id => handler.run({getCodeString: () => id}, player)
  expect(claim('other') && !claim('544D709000100001') && !claim('544D7A0000000001'), 'newbie claim gate')
  player.isAdvancementDone = id => id === 'minecraft:story/mine_diamond'
  expect(claim('544D709000100001') && !claim('544D7A1000000001'), 'diamond graduation')
  player.newbie = false
  expect(claim('544D7A1000000001'), 'graduated house claim')
  player.getInventory = () => ({getFreeSlot: () => -1})
  expect(!claim('544D7A1000000001'), 'full inventory')
}

function checkIntroSkip(handler) {
  let player = {}, calls = 0
  let skip = {hasTag: t => t === 'tmm_skip'}
  handler.run({getPlayer: () => player, getObject: () => ({getRewards: () => [skip, {hasTag: t => false}]}),
    event: {getData: () => ({claimReward: (p, r, bulk) => {
      expect(p === player && r === skip && bulk === false, 'wrong personal reward')
      calls++
    }})}})
  expect(calls === 1, 'personal skip confirmation')
}

function exerciseHandlers() {
  // Check the complete registration inventory so a silently skipped listener fails.
  let expected = {
    startup_scripts: {
      intro_graduation: 'claim', adventurer_coin: 'registry', caerbannog_trophy: 'registry', eldritch_logic_core: 'registry',
      replica_nugget: 'registry', drinkable_blood_vial: 'modification',
      silver_equipment_stats: 'modification', vanilla_item_qol: 'modification'
    },
    server_scripts: {
      intro_skip: 'completed,completed', ban_seven_sins_ring: 'tags', bootstrap: 'tags', caerbannog_boss: 'drops,beforeHurt,afterHurt',
      dragon_diets: 'tags', dragon_seasoned_fish: 'recipes', mahou_neo_vitae_circle_bridge: 'onEvent',
      material_processing_cleanup: 'recipes', material_unification: 'tags,recipes',
      parchment_fishing: 'lootTables', silver_equipment_unification: 'recipes',
      tmm_netherfish_salvage: 'drops', tmm_structure_registry_export: 'basicCommand', tmm_wandering_trader_magic_stock: 'spawned',
      zz_reactive_loot_books: 'modifiers'
    }
  }
  let phase = fixturePath.split('/')[0]
  let required = expected[phase] || {}
  let actual = {}
  handlers.forEach(h => {
    fixturePath = h.path
    fixtureEvent = h.type
    let file = h.path.slice(phase.length + 1, -3)
    actual[file] = (actual[file] || []).concat(h.type)
    messages = []
    try {
      if (file === 'tmm_wandering_trader_magic_stock') checkTrader(h)
      else if (file === 'tmm_netherfish_salvage') checkNetherfish(h)
      else if (file === 'intro_graduation') checkIntroClaim(h)
      else if (file === 'intro_skip') checkIntroSkip(h)
      else h.run(sampleEvent())
      if (file === 'tmm_structure_registry_export') {
        expect(h.target === 'tmm_structure_registry', 'wrong command')
        expect(messages.includes('TMM_STRUCTURE_REGISTRY_JSON={"structures":["test:a","test:z"]}'), 'missing sorted export')
      }
    } catch (e) {
      errors.push(h.path + ' ' + h.type + ': ' + e)
    }
  })
  Object.keys(required).forEach(file => {
    if ((actual[file] || []).join() !== required[file])
      errors.push(file + ': expected ' + required[file] + ', got ' + actual[file])
  })
  Object.keys(actual).forEach(file => {
    if (!required[file]) errors.push(file + ': add registered events to the fixture inventory')
  })
  if (errors.length) throw new Error(errors.join('\n'))
  return handlers.length
}
