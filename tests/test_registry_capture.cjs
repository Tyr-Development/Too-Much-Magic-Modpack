const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const code = fs.readFileSync(path.join(__dirname, '../scripts/qa-surveys/server_scripts/tmm_registry_capture.js'), 'utf8');

function harness(count=300, enabled=true, recipes=[]) {
  let ticks, command, permission=true, gets=0, now=1000;
  const files=new Map(), messages=[];
  const list = array => ({forEach:fn=>array.forEach(fn),iterator:()=>{
    let n=0;return {hasNext:()=>n<array.length,next:()=>array[n++]};
  }});
  const entry=(id,value)=>({getKey:()=>({location:()=>id}),getValue:()=>value});
  const codec={encodeStart:(ops,value)=>({getOrThrow:()=>value.raw || JSON.stringify(value.json || {})})};
  const ingredient={json:{items:['minecraft:gold_ingot']}};
  const gold={toString:()=> 'GOLD',equals:v=>v===gold,getUses:()=>32,getSpeed:()=>12,
    getAttackDamageBonus:()=>0,getEnchantmentValue:()=>22,getRepairIngredient:()=>ingredient};
  const componentMap={raw:'{"test:long":9223372036854775807}'};
  const attributes={json:{modifiers:[{id:'test:armor',amount:4}]}};
  const stack={json:{id:'test:gold_tool',count:1},getHoverName:()=>({getString:()=> 'Gold Tool'}),
    getComponents:()=>componentMap,getMaxDamage:()=>32,getEquipmentSlot:()=>null,
    get:key=>key==='food'?null:{json:{modifiers:[]}},getAttributeModifiers:()=>attributes};
  const value={getDefaultInstance:()=>{gets++;return stack;},getTier:()=>gold,
    getEquipmentSlot:()=>{throw Error('Use stack extension');},getMaterial:()=>{throw Error('Not armor');}};
  const registry={entrySet:()=>list(Array.from({length:count},(_,i)=>entry('test:gold_tool_'+i,value))),
    wrapAsHolder:()=>({tags:()=>list([{location:()=> 'minecraft:enchantable/durability'}])})};
  const R={RECIPE_TYPE:{getKey:x=>x},ITEM:{getKey:x=>x},REGISTRY:{entrySet:()=>list([entry('minecraft:item',registry)])}};
  const server={registryAccess:()=>({registries:()=>list([])}),
    reloadableRegistries:()=>({getKeys:()=>list([])}),getRecipeManager:()=>({getRecipes:()=>list(recipes)})};
  const source={getServer:()=>server,hasPermission:()=>permission,
    sendSuccess:text=>{assert.notEqual(typeof text,'function');messages.push(text);},sendFailure:text=>messages.push(text)};
  const types={
    'moze_intel.projecte.emc.EMCMappingHandler':{getLoadIndex:()=>4},
    'net.blay09.mods.farmingforblockheads.registry.MarketPresetRegistry':{isRecipeEnabled:r=>r.approved},
    'net.minecraft.world.item.ItemStack':{CODEC:codec,isSameItemSameComponents:(a,b)=>a.components===b.components},
    'com.buuz135.replication.recipe.MatterValueRecipe':{CODEC:{codec:()=>codec}},
    'net.minecraft.commands.Commands':{literal:()=>({requires(fn){this.gate=fn;return this;},executes(fn){this.fn=fn;return this;}})},
    'net.minecraft.core.registries.BuiltInRegistries':R,
    'net.minecraft.resources.RegistryOps':{create:()=>({})},'com.mojang.serialization.JsonOps':{INSTANCE:{}},
    'java.time.Instant':{now:()=> '2026-11-30T02:00:00Z'},
    'net.minecraft.core.component.DataComponents':{FOOD:'food',ATTRIBUTE_MODIFIERS:'attributes'},
    'net.minecraft.world.item.Tiers':{GOLD:gold,NETHERITE:{}},
    'net.minecraft.core.registries.Registries':{LOOT_TABLE:'loot'},
    'net.minecraft.network.chat.Component':{literal:text=>text}
  };
  const context={Java:{loadClass:name=>types[name] || {CODEC:codec,DIRECT_CODEC:codec}},
    JsonIO:{read:name=>name.endsWith('tmm-surveys.json')?{enabled}: {integration_commit:'a'.repeat(40)},
      parseRaw:JSON.parse,write:(name,data)=>files.set(name,JSON.parse(JSON.stringify(data)))},
    ServerEvents:{commandRegistry:fn=>fn({register:c=>command=c}),tick:fn=>ticks=fn},
    Date:{now:()=>now},console};
  vm.runInNewContext(code,context,{filename:'tmm_registry_capture.js'});
  return {files,messages,start:()=>command.fn({getSource:()=>source}),tick:()=>ticks({server}),
    gate:()=>command.gate(source),gets:()=>gets,permission:value=>permission=value,
    advance:value=>now+=value,clockStep:value=>context.Date.now=()=>now+=value,disable:()=>enabled=false};
}

test('command queues work; ticks are bounded and shards retain native numeric text',()=>{
  const h=harness();assert.equal(h.start(),1);assert.equal(h.gets(),0);
  assert.equal(h.start(),0); // no overlapping exports
  h.tick();assert.equal(h.gets(),64);
  for(let i=0;i<10;i++)h.tick();
  const manifest=h.files.get('kubejs/export/tmm-registry-capture.json');
  assert.equal(manifest.command_completed,true);assert.equal(manifest.total_entries,300);
  assert.equal(manifest.running,false);assert.ok(manifest.shards.length>=3);
  const rows=manifest.shards.flatMap(s=>{
    assert.ok(s.entries<=128);return h.files.get('kubejs/export/'+s.file);
  });
  assert.equal(rows.length,300);
  assert.equal(rows[0].value.tier.value.vanilla_gold.value,true);
  assert.equal(rows[0].value.tier.value.uses.value,32);
  assert.match(rows[0].value.default_components.raw_json,/9223372036854775807/);
  assert.equal(rows[0].value.attributes.value.modifiers[0].amount,4);
  assert.equal(rows[0].value.attribute_component.value.modifiers.length,0);
});

test('opt-in and permission gates stop work and retain completed partial rows',()=>{
  const disabled=harness(300,false);assert.equal(disabled.start(),0);assert.equal(disabled.gets(),0);
  const h=harness();h.permission(false);assert.equal(h.gate(),false);
  h.permission(true);assert.equal(h.start(),1);h.tick();h.disable();
  for(let i=0;i<20;i++)h.tick();
  const manifest=h.files.get('kubejs/export/tmm-registry-capture.json');
  // A short fixture could finish before the periodic gate, so use a larger one below.
  assert.ok(manifest.total_entries<=300);
  const large=harness(5000);large.start();large.tick();large.disable();
  for(let i=0;i<25;i++)large.tick();
  const stopped=large.files.get('kubejs/export/tmm-registry-capture.json');
  assert.equal(stopped.command_completed,false);assert.equal(stopped.running,false);
  assert.equal(stopped.completed_phase,'capture_stopped_partial');
  assert.ok(stopped.total_entries<5000);assert.ok(stopped.shards.length>0);
});

test('cooperative time budget yields before the row limit',()=>{
  const h=harness(5000);h.start();h.clockStep(1);h.tick();
  assert.ok(h.gets()>0);assert.ok(h.gets()<64);
});

test('only Replication matter rows encode the dedicated payload, including empty results',()=>{
  const recipe=(type,item,count,payload)=>({
    id:()=>type+'/test',
    value:()=>({getType:()=>type,json:payload,
      'getResultItem(net.minecraft.core.HolderLookup$Provider)':()=>({getItem:()=>item,getCount:()=>count})})
  });
  const anchor={input:{tag:'c:stones'},matter:[{type:'replication:earth',amount:2}]};
  const h=harness(1,true,[
    recipe('replication:matter_value','minecraft:air',0,anchor),
    recipe('minecraft:stonecutting','minecraft:stone_stairs',1,{})
  ]);
  h.start();h.tick();
  const [,a,s]=h.files.get('kubejs/export/tmm-registry-captures/1000/0.json');
  assert.deepEqual(a.value.result_summary.value,{id:'minecraft:air',count:0});
  assert.deepEqual(JSON.parse(a.value.matter_payload.raw_json),anchor);
  assert.equal(s.value.matter_payload,undefined);
  assert.equal(s.value.result_summary.value.id,'minecraft:stone_stairs');
  assert.equal(s.value.native_value.status,'unknown');
});

test('Market observations retain disabled presets, component differences and effective payments',()=>{
  const item={getDefaultInstance:()=>({components:0}),toString:()=> 'minecraft:wheat_seeds'};
  const recipe=approved=>({id:()=> 'test:seed_'+approved,value:()=>({
    getType:()=> 'farmingforblockheads:market',approved,
    getPreset:()=> 'minecraft:seeds',getCategory:()=>null,
    getPaymentOrDefault:()=>({count:()=>2,tooltip:()=>({isPresent:()=>false}),
      ingredient:()=>({isSimple:()=>true,getItems:()=>[{getItem:()=> 'minecraft:emerald'}]})}),
    'getResultItem(net.minecraft.core.HolderLookup$Provider)':()=>({
      getItem:()=>item,getCount:()=>1,getComponentsPatch:()=>({isEmpty:()=>true}),components:approved?0:1})
  })});
  const h=harness(1,true,[recipe(true),recipe(false)]);
  h.start();h.tick();
  const m=h.files.get('kubejs/export/tmm-registry-capture.json');
  assert.equal(m.projecte_start.value,4);assert.equal(m.projecte_end.value,4);
  const [,a,b]=h.files.get('kubejs/export/tmm-registry-captures/1000/0.json');
  assert.deepEqual(a.value.market.value.payment,{items:['minecraft:emerald'],count:2,special:false});
  assert.equal(a.value.market.value.enabled,true);
  assert.equal(a.value.market.value.output.default_stack,true);
  assert.equal(b.value.market.value.enabled,false);
  assert.equal(b.value.market.value.output.default_stack,false);
});
