// Minimal host fixture for executing the production collector in pinned Rhino.
// Native codec/API interoperability remains a separate live acceptance case.
var registryFixture = {files:{}, messages:[], gets:0, command:null, onTick:null};
var console = {info: text => registryFixture.messages.push(String(text)), error: text => registryFixture.messages.push(String(text))};
var Java = (function () {
  let list = array => ({forEach: fn => array.forEach(fn), iterator: () => {
    let n=0;return {hasNext:()=>n<array.length,next:()=>array[n++]};
  }});
  let entry = (id,value) => ({getKey:()=>({location:()=>id}),getValue:()=>value});
  let codec={encodeStart:(ops,value)=>({getOrThrow:()=>value.raw || JSON.stringify(value.json || {})})};
  let gold={toString:()=> 'GOLD', equals:other=>other===gold, getUses:()=>32,getSpeed:()=>12,
    getAttackDamageBonus:()=>0,getEnchantmentValue:()=>22,getRepairIngredient:()=>({json:{item:'minecraft:gold_ingot'}})};
  let stack={json:{id:'test:tool',count:1}, getHoverName:()=>({getString:()=> 'Tool'}),
    getComponents:()=>({raw:'{"test:long":9223372036854775807}'}),getMaxDamage:()=>32,getEquipmentSlot:()=>null,
    get:key=>key==='food'?null:{json:{modifiers:[]}},getAttributeModifiers:()=>({json:{modifiers:[{amount:4}]}})};
  let item={getDefaultInstance:()=>{registryFixture.gets++;return stack;},getTier:()=>gold,
    getEquipmentSlot:()=>{throw Error('Use stack getter');},getMaterial:()=>{throw Error('Not armor');}};
  let items=[];for(let i=0;i<200;i++)items.push(entry('test:tool_'+i,item));
  let registry={entrySet:()=>list(items),wrapAsHolder:()=>({tags:()=>list([])})};
  let server={registryAccess:()=>({registries:()=>list([])}),
    reloadableRegistries:()=>({getKeys:()=>list([])}),getRecipeManager:()=>({getRecipes:()=>list([])})};
  registryFixture.source={getServer:()=>server,hasPermission:()=>true,
    sendSuccess:text=>{if(typeof text==='function')throw Error('Component bridge received function');registryFixture.messages.push(text);},sendFailure:text=>registryFixture.messages.push(String(text))};
  let types={
    'net.minecraft.commands.Commands':{literal:()=>({requires(fn){return this;},executes(fn){this.fn=fn;return this;}})},
    'net.minecraft.core.registries.BuiltInRegistries':{REGISTRY:{entrySet:()=>list([entry('minecraft:item',registry)])}},
    'net.minecraft.resources.RegistryOps':{create:()=>({})},'com.mojang.serialization.JsonOps':{INSTANCE:{}},
    'java.time.Instant':{now:()=> '2026-11-30T03:00:00Z'},
    'net.minecraft.core.component.DataComponents':{FOOD:'food',ATTRIBUTE_MODIFIERS:'attributes'},
    'net.minecraft.world.item.Tiers':{GOLD:gold,NETHERITE:{}},
    'net.minecraft.core.registries.Registries':{LOOT_TABLE:'loot'},
    'net.minecraft.network.chat.Component':{literal:text=>text}
  };
  return {loadClass:name=>types[name] || {CODEC:codec,DIRECT_CODEC:codec}};
})();
var JsonIO={
  read:path=>path.endsWith('tmm-surveys.json')?{enabled:true}:{integration_commit:'aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa'},
  parseRaw:JSON.parse,write:(path,value)=>{registryFixture.files[path]=JSON.parse(JSON.stringify(value));}
};
var ServerEvents={commandRegistry:fn=>fn({register:command=>{registryFixture.command=command;}}),
  tick:fn=>{registryFixture.onTick=fn;}};
