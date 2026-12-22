// Offline control-flow regression. Node mocks do NOT validate Minecraft/Rhino ABI.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const source = fs.readFileSync(path.resolve(__dirname, '../kubejs/server_scripts/tmm_wandering_trader_magic_stock.js'), 'utf8');
function verify(source) {
  let handler;
  let failAffix = true;
  const messages = [];
  const context = vm.createContext({
    EntityEvents: { spawned(type, callback) { assert.equal(type,'minecraft:wandering_trader'); handler=callback; } },
    Java: { loadClass(name) {
      if (name === 'net.minecraft.core.registries.BuiltInRegistries') return { ITEM: { getKey: x => x } };
      throw Error('Mock unavailable class: ' + name);
    }},
    console: { info: x => messages.push(x), warn: x => messages.push(x), error: x => messages.push(x) }
  });
  vm.runInContext(source, context);
  assert.equal(typeof handler,'function', 'optional Java classes must not block registration');
  assert.ok(messages.some(x=>x.includes('handler registered')));
  const offer = id => ({ getResult: () => ({isEmpty:()=>false,getItem:()=>id}), id });
  context.tmmAffixGear = () => { if (failAffix) throw Error('Affix ABI'); return offer('affix'); };
  context.tmmGlyphForTier = (_, tier) => offer('glyph'+tier);
  context.tmmInkOffer = () => offer('ink');
  context.tmmRandomRelicOrArtifact = () => ({ offer: offer('collectible'), family:'relics',itemId:'collectible' });
  context.tmmPremiumRotation = () => { return [1,2,3,4].map(n=>({id:'premium'+n,offer:offer('premium'+n)})); };
  function trader(initial, prior={}) {
    const list=initial.map(offer);
    const markers={...prior};
    let failAdd=null;
    const offers={size:()=>list.length, get:i=>list[i], add:o=>{if(o.id===failAdd)throw Error('add failed');list.push(o)},remove:i=>list.splice(i,1)};
    return {entity:{getLevel:()=>({isClientSide:()=>false}),getUuid:()=> 'mock',getOffers:()=>offers,getPersistentData:()=>({getInt:k=>markers[k]||0,putInt:(k,v)=>{markers[k]=v}})},list,markers,failOn:id=>{failAdd=id}};
  }
  const t=trader(['native','relics:ring_of_the_seven_deadly_sins']);
  handler(t);
  assert.equal(t.list.length,10,'native plus nine surviving custom offers; forbidden removed: '+messages.join('; '));
  assert.equal(t.markers.tmmGuaranteedMagicStockVersion,undefined);
  assert.ok(messages.some(x=>x.includes('Core Affix FAILED')));
  failAffix=false; handler(t); assert.equal(t.list.length,11);
  assert.equal(t.markers.tmmGuaranteedMagicStockVersion,1);
  handler(t); assert.equal(t.list.length,11,'rejoin must not duplicate offers');
  t.list.push(offer('relics:ring_of_the_seven_deadly_sins'));
  handler(t); assert.equal(t.list.length,11,'blacklist runs even on completed traders');
  const legacy=trader(['native','oldAffix','oldGlyph1','oldGlyph2','oldGlyph3','oldInk'],{tmmGuaranteedMagicStockVersion:1});
  handler(legacy); assert.equal(legacy.list.length,11,'legacy core marker respected');
  const p=trader(['native']); p.failOn('premium3'); handler(p);
  assert.equal(p.list.length,7,'partial premium insertion rolled back');
  assert.equal(p.markers.tmmRotatingMagicStockVersion,undefined);
  p.failOn(null); handler(p); assert.equal(p.list.length,11); handler(p); assert.equal(p.list.length,11);
  const c=trader(['native']); c.entity.getLevel=()=>({isClientSide:()=>true}); handler(c);
  assert.equal(c.list.length,1);
  const blocked=trader(['native']); blocked.entity.getOffers=()=>{throw Error('purge failed')}; handler(blocked);
  assert.equal(blocked.list.length,1); assert.ok(messages.some(x=>x.includes('Spawn setup FAILED')));
  console.log('PASS: B20 handler registration, provider failure isolation, retry, legacy markers, duplicate prevention, blacklist, rollback and client guard (Node mocks only)');
}
verify(source);
