// QA ONLY: explicit OP command. Tick batches, bounded shards; no gameplay changes.
var TMMRegistryCapture = (function () {
  let active = null;
  let loaded = {};
  let ROWS_PER_TICK = 64, TICK_BUDGET_MS = 5, SHARD_ROWS = 128, SHARD_CHARACTERS = 262144;
  function cls(name) {
    if (!loaded[name]) loaded[name]=Java.loadClass(name);
    return loaded[name];
  }
  function probe(fn) {
    try { return {status:'observed',value:fn()}; }
    catch(e) { return {status:'unknown',reason:String(e)}; }
  }
  function message(source,text) {
    // KubeJS exposes its Component overload; a function gets rendered as ArrowFunction.
    try { source.sendSuccess(cls('net.minecraft.network.chat.Component').literal(text),false); }
    catch(e) { console.info(text+' (chat notification unavailable: '+String(e)+')'); }
  }
  function encoded(job,getter) {
    try {
      let pair=getter();
      let raw=String(pair[0].encodeStart(job.ops,pair[1]).getOrThrow());
      // Keep exact native JSON numerals alongside the convenient JS-double parsed view.
      return {status:'observed',value:JSON.parse(raw),raw_json:raw};
    } catch(e) { return {status:'unknown',reason:String(e)}; }
  }
  function mapGeneration() {
    return probe(() => cls('moze_intel.projecte.emc.EMCMappingHandler').getLoadIndex());
  }
  function market(job,recipe,out) {
    let presets=cls('net.blay09.mods.farmingforblockheads.registry.MarketPresetRegistry');
    let payment=recipe.getPaymentOrDefault(), cost=null;
    if (payment!=null) {
      let ingredient=payment.ingredient(), items=[], stacks=ingredient.getItems();
      for (let i=0;i<stacks.length;i++) items.push(String(job.R.ITEM.getKey(stacks[i].getItem())));
      cost={items:items.sort(),count:payment.count(),
        special:!ingredient.isSimple() || payment.tooltip().isPresent()};
    }
    let preset=recipe.getPreset(), category=recipe.getCategory();
    return {enabled:presets.isRecipeEnabled(recipe),
      preset:preset==null?null:String(preset),category:category==null?null:String(category),
      output:{id:String(job.R.ITEM.getKey(out.getItem())),count:out.getCount(),
        default_stack:out.getComponentsPatch().isEmpty() && cls('net.minecraft.world.item.ItemStack').isSameItemSameComponents(out,out.getItem().getDefaultInstance())},
      payment:cost};
  }
  function flush(job) {
    if (!job.pending.length) return;
    let file=job.directory+String(job.result.shards.length)+'.json';
    let text='['+job.pending.join(',')+']';
    JsonIO.write('kubejs/export/'+file,JsonIO.parseRaw(text));
    job.result.shards.push({file:file,entries:job.pending.length,json_characters:text.length});
    job.pending=[];job.pendingCharacters=2;
  }
  function add(job,row) {
    let text=JSON.stringify(row);
    if (job.pending.length && job.pendingCharacters+text.length+1>SHARD_CHARACTERS) flush(job);
    if (text.length>SHARD_CHARACTERS) job.result.oversized_records.push({registry:row.registry,id:row.id,characters:text.length});
    job.pending.push(text);job.pendingCharacters+=text.length+1;job.result.total_entries++;
    if (job.pending.length>=SHARD_ROWS) flush(job);
  }
  function checkpoint(job,phase) {
    flush(job);job.result.completed_phase=phase;job.result.elapsed_ms=Date.now()-job.started;
    JsonIO.write('kubejs/export/tmm-registry-capture.json',JsonIO.parseRaw(JSON.stringify(job.result)));
    JsonIO.write('kubejs/export/tmm-registry-progress.json',{phase:phase,entries:job.result.total_entries,
      shards:job.result.shards.length,running:job.result.running,errors:job.result.errors});
  }
  function finish(job,complete,reason) {
    job.result.projecte_end=mapGeneration();
    active=null;job.result.running=false;job.result.command_completed=complete;
    if (reason) job.result.errors.push(reason);
    checkpoint(job,complete?'capture_complete_with_declared_limits':'capture_stopped_partial');
    message(job.source,complete?'Registry export finished: '+job.result.total_entries+' entries. Review field unknowns.':
      'Registry export stopped; saved shards remain available. '+reason);
  }
  function item(job,value,row) {
    let stack=value.getDefaultInstance(),D=cls('net.minecraft.core.component.DataComponents');
    row.display_name=probe(() => String(stack.getHoverName().getString()));
    row.default_stack=encoded(job,() => [cls('net.minecraft.world.item.ItemStack').CODEC,stack]);
    row.default_components=encoded(job,() => [cls('net.minecraft.core.component.DataComponentMap').CODEC,stack.getComponents()]);
    row.durability_observation=probe(() => Number(stack.getMaxDamage()));
    if (row.durability_observation.status==='observed') row.durability=row.durability_observation.value;
    row.equipment_slot_observation=probe(() => {
      let slot;
      try { slot=value.getEquipmentSlot(); } catch(e) { slot=stack.getEquipmentSlot(); }
      return slot==null?null:String(slot);
    });
    if (row.equipment_slot_observation.status==='observed') row.equipment_slot=row.equipment_slot_observation.value;
    row.tier=probe(() => {
      let tier=value.getTier(),T=cls('net.minecraft.world.item.Tiers');
      return {name:String(tier),vanilla_gold:probe(() => tier.equals(T.GOLD)),vanilla_netherite:probe(() => tier.equals(T.NETHERITE)),
        uses:probe(() => Number(tier.getUses())),speed:probe(() => Number(tier.getSpeed())),
        attack_damage_bonus:probe(() => Number(tier.getAttackDamageBonus())),
        enchantability:probe(() => Number(tier.getEnchantmentValue())),
        repair_ingredient:encoded(job,() => [cls('net.minecraft.world.item.crafting.Ingredient').CODEC,tier.getRepairIngredient()])};
    });
    row.armor_material=probe(() => String(value.getMaterial().unwrapKey().get().location()));
    try {
      let food=stack.get(D.FOOD);
      row.food_observation=food==null?{status:'observed',value:null}:
        encoded(job,() => [cls('net.minecraft.world.food.FoodProperties').DIRECT_CODEC,food]);
    } catch(e) { row.food_observation={status:'unknown',reason:String(e)}; }
    if (row.food_observation.status==='observed') row.food=row.food_observation.value;
    row.attribute_component=encoded(job,() => [cls('net.minecraft.world.item.component.ItemAttributeModifiers').CODEC,stack.get(D.ATTRIBUTE_MODIFIERS)]);
    // Native fallback + NeoForge hooks, rather than treating an empty component as all attributes.
    row.attributes=encoded(job,() => [cls('net.minecraft.world.item.component.ItemAttributeModifiers').CODEC,stack.getAttributeModifiers()]);
  }
  function registryRow(job,task,entry) {
    let value=entry.getValue();
    let row={registry:task.kind,id:String(entry.getKey().location()),value:{tags:[]}};
    row.value.tags_observation=probe(() => {
      task.registry.wrapAsHolder(value).tags().forEach(t => row.value.tags.push(String(t.location())));
      row.value.tags.sort();return true;
    });
    try {
      if (task.kind==='item') item(job,value,row.value);
      else if (task.kind==='entity_type') {
        row.value.display_name=probe(() => String(value.getDescription().getString()));
        row.value.category=probe(() => String(value.getCategory().getName()));
      }
    } catch(e) { row.value.read_error=String(e); }
    let codec=job.codecs[task.name.replace(/^minecraft:/,'')];
    row.value.native_value=codec?encoded(job,() => [codec(),value]):
      {status:'unknown',reason:'No generic value codec for this registry; ID/tags captured'};
    return row;
  }
  function start(ctx) {
    let source=ctx.getSource();
    if (active) { message(source,'A registry export is already running.');return 0; }
    try {
      let config=JsonIO.read('kubejs/config/tmm-surveys.json');
      if (!config || config.enabled!==true) throw Error('QA surveys are not explicitly enabled');
      let build=JsonIO.read('kubejs/config/tmm-survey-build.json');
      if (!build || !/^[a-f0-9]{40}$/.test(String(build.integration_commit))) throw Error('Missing exact build SHA');
      let server=source.getServer(),started=Date.now(),R=cls('net.minecraft.core.registries.BuiltInRegistries');
      let job={source:source,server:server,R:R,started:started,pending:[],pendingCharacters:2,
        directory:'tmm-registry-captures/'+String(started)+'/',tasks:[],task:0,ticks:0,
        ops:cls('net.minecraft.resources.RegistryOps').create(cls('com.mojang.serialization.JsonOps').INSTANCE,server.registryAccess()),
        result:{schema:'tmm-registry-capture/2',collector:'tick-stream-v1',build_sha:String(build.integration_commit),
          captured_utc:String(cls('java.time.Instant').now()),projecte_start:mapGeneration(),shards:[],total_entries:0,errors:[],coverage:{},
          oversized_records:[],running:true,command_completed:false,
          performance:{rows_per_tick_limit:ROWS_PER_TICK,tick_budget_ms:TICK_BUDGET_MS,shard_rows:SHARD_ROWS,
            shard_character_target:SHARD_CHARACTERS,caveat:'A single native getter/codec or disk write can exceed the cooperative budget.'},
          limits:['Default stacks only; arbitrary component variants not enumerated.',
            'Unknown codecs/getters remain explicit; exact native JSON text retained alongside parsed views.',
            'Generic Recipe.CODEC and optional ResourceManager traversal omitted; recipe IDs/types/results captured. Only Replication matter values use a dedicated recipe codec.',
            'Native attribute hooks may initialize caches on detached default stacks.']}};
      job.codecs={enchantment:() => cls('net.minecraft.world.item.enchantment.Enchantment').DIRECT_CODEC,
        damage_type:() => cls('net.minecraft.world.damagesource.DamageType').DIRECT_CODEC,
        'worldgen/structure':() => cls('net.minecraft.world.level.levelgen.structure.Structure').DIRECT_CODEC};
      let seen={};
      let queue = (name,registry) => {
        if (seen[name]) return;seen[name]=true;
        let kind=name.replace(/^minecraft:/,'');if(kind==='worldgen/structure')kind='structure';
        job.tasks.push({name:name,kind:kind,registry:registry,open:() => registry.entrySet().iterator(),count:0});
      };
      R.REGISTRY.entrySet().forEach(e => queue(String(e.getKey().location()),e.getValue()));
      server.registryAccess().registries().forEach(e => queue(String(e.key().location()),e.value()));
      if (!seen['minecraft:loot_table']) job.tasks.push({name:'minecraft:loot_table',kind:'loot_table',count:0,
        open:() => server.reloadableRegistries().getKeys(cls('net.minecraft.core.registries.Registries').LOOT_TABLE).iterator()});
      job.tasks.push({name:'effective:recipe',kind:'recipe',count:0,open:() => server.getRecipeManager().getRecipes().iterator()});
      checkpoint(job,'queued');active=job;
      message(source,'Registry export started in small tick batches. Keep this world open; no rejoin or further command needed.');
      return 1;
    } catch(e) {
      try { JsonIO.write('kubejs/export/tmm-registry-capture-error.json',{error:String(e)}); } catch(ignored) {}
      source.sendFailure(cls('net.minecraft.network.chat.Component').literal('Registry export could not start: '+String(e)));
      return 0;
    }
  }
  function tick() {
    if (!active) return;
    let job=active;
    try {
      if (job.ticks++%20===0) {
        let config=JsonIO.read('kubejs/config/tmm-surveys.json');
        if (!config || config.enabled!==true || !job.source.hasPermission(2)) {
          finish(job,false,'Opt-in or operator permission removed');return;
        }
      }
      let begun=Date.now(),rows=0;
      while (rows<ROWS_PER_TICK && Date.now()-begun<TICK_BUDGET_MS) {
        if (job.task>=job.tasks.length) { finish(job,true,null);return; }
        let task=job.tasks[job.task];
        try {
          if (!task.iterator) task.iterator=task.open();
          if (!task.iterator.hasNext()) {
            job.result.coverage[task.name]={entries:task.count,status:'enumerated'};
            job.task++;continue;
          }
          let next=task.iterator.next(),row;
          if (task.registry) row=registryRow(job,task,next);
          else if (task.kind==='loot_table') {
            row={registry:'loot_table',id:String(next),value:{native_value:encoded(job,() => {
              let key=cls('net.minecraft.resources.ResourceKey').create(cls('net.minecraft.core.registries.Registries').LOOT_TABLE,next);
              return [cls('net.minecraft.world.level.storage.loot.LootTable').DIRECT_CODEC,job.server.reloadableRegistries().getLootTable(key)];
            })}};
          } else {
            let recipe=next.value();
            let type=probe(() => String(job.R.RECIPE_TYPE.getKey(recipe.getType())));
            let result=probe(() => recipe['getResultItem(net.minecraft.core.HolderLookup$Provider)'](job.server.registryAccess()));
            let v={type:type,output:result.status==='observed'
              ? encoded(job,() => [cls('net.minecraft.world.item.ItemStack').CODEC,result.value]) : result,
              native_value:{status:'unknown',reason:'Generic recipe codec quarantined'}};
            // An empty display stack is valid for matter anchors, but ItemStack.CODEC rejects it.
            v.result_summary=result.status==='observed' ? probe(() => ({
              id:String(job.R.ITEM.getKey(result.value.getItem())),count:result.value.getCount()
            })) : result;
            if (type.value==='farmingforblockheads:market') {
              v.market=probe(() => market(job,recipe,result.value));
            }
            if (type.value==='replication:matter_value') {
              v.matter_payload=encoded(job,() => [
                cls('com.buuz135.replication.recipe.MatterValueRecipe').CODEC.codec(),recipe
              ]);
            }
            row={registry:'recipe',id:String(next.id()),value:v};
          }
          add(job,row);task.count++;rows++;
        } catch(e) {
          job.result.errors.push(task.name+': '+String(e));
          job.result.coverage[task.name]={entries:task.count,status:'partial',reason:String(e)};job.task++;
        }
      }
      if (job.ticks%40===0) checkpoint(job,'running:'+job.tasks[Math.min(job.task,job.tasks.length-1)].name);
    } catch(e) {
      active=null;
      try { finish(job,false,String(e)); } catch(writeError) {
        console.error('TMM_REGISTRY_CAPTURE_STOPPED '+String(e)+'; checkpoint failed: '+String(writeError));
      }
    }
  }
  return {start:start,tick:tick};
})();
ServerEvents.commandRegistry(event => {
  let C=Java.loadClass('net.minecraft.commands.Commands');
  event.register(C.literal('tmm_registry_capture').requires(source => source.hasPermission(2))
    .executes(ctx => TMMRegistryCapture.start(ctx)));
});
ServerEvents.tick(event => TMMRegistryCapture.tick());
