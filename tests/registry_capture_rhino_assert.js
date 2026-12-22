var registryStarted=registryFixture.command.fn({getSource:()=>registryFixture.source});
if (registryStarted!==1) throw Error('Collector did not start: '+registryFixture.messages.join('; '));
if (registryFixture.gets!==0) throw Error('Enumeration ran synchronously in command');
for (let i=0;i<1000;i++) {
  let before=registryFixture.gets;
  registryFixture.onTick({});
  if (registryFixture.gets-before>64) throw Error('Tick row bound exceeded');
  let state=registryFixture.files['kubejs/export/tmm-registry-capture.json'];
  if (state && state.command_completed) break;
}
var registryManifest=registryFixture.files['kubejs/export/tmm-registry-capture.json'];
if (!registryManifest.command_completed || registryManifest.total_entries!==200) throw Error('Export did not finish');
if (registryManifest.errors.length) throw Error('Unexpected capture errors: '+registryManifest.errors.join('; '));
var registryFirst=registryFixture.files['kubejs/export/'+registryManifest.shards[0].file][0];
if (!registryFirst.value.tier.value.vanilla_gold.value) throw Error('Tier identity was not captured');
if (registryFirst.value.default_components.raw_json.indexOf('9223372036854775807')<0) throw Error('Raw numeric text lost');
if (registryFirst.value.attributes.value.modifiers[0].amount!==4) throw Error('Effective attributes lost');
