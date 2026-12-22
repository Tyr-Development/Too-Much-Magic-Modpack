"""Repeatable EQUIP-A01 candidate discovery and LUCK-A01 evidence inventory.

No name-based material approvals. No absence-of-string negative conclusions.
"""
import argparse
from collections import Counter
import io
import json
from pathlib import Path
import re
import sqlite3
import subprocess
import zipfile
import zlib

def walk(value,path='$'):
    yield path,value
    if isinstance(value,dict):
        for k,v in value.items():yield from walk(v,path+'.'+k)
    elif isinstance(value,list):
        for i,v in enumerate(value):yield from walk(v,path+'['+str(i)+']')

def archive_bytes(root,label):
    parts=label.split('!'); raw=(root/parts[0]).read_bytes()
    for part in parts[1:]:
        with zipfile.ZipFile(io.BytesIO(raw)) as jar:raw=jar.read(part)
    return raw

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--database',type=Path,required=True);p.add_argument('--output',type=Path,required=True)
    p.add_argument('--mods',type=Path,required=True);p.add_argument('--java-bin',type=Path)
    p.add_argument('--bytecode-dir',type=Path);p.add_argument('--vanilla-jar',type=Path)
    p.add_argument('--rules',type=Path,default=Path(__file__).with_name('registry-audit-rules.json'))
    a=p.parse_args();a.output.mkdir(parents=True,exist_ok=True)
    db=sqlite3.connect(f'file:{a.database.as_posix()}?mode=ro',uri=True)
    providers={name:{'artifact':name,'sha256':sha,'mods':json.loads(mods),'classification':'unknown',
        'reason':'Static scan only; no witness is not a native-code negative',
        'class_witnesses':[],'loot_formula_witnesses':0}
        for name,sha,mods in db.execute('SELECT name,sha256,mods_json FROM artifacts ORDER BY name')}
    formulas=[]
    for rid,payload,artifact,path,evidence in db.execute("SELECT registry_id,payload_json,s.artifact,s.path,e.evidence FROM entries e JOIN sources s ON e.source=s.id WHERE registry='loot_table' ORDER BY registry_id,s.artifact,s.path"):
        value=json.loads(payload)
        if evidence=='runtime':
            native=value.get('native_value',{})
            if native.get('status')!='observed':continue
            value=native['value']
        witnesses=[]
        for loc,v in walk(value):
            if not isinstance(v,dict):continue
            if v.get('quality',0)!=0:
                q=v['quality'];w=v.get('weight',1)
                sample={str(l):max(0,int((w+q*l)//1)) for l in (0,5,20)} if isinstance(q,(float,int)) and isinstance(w,(float,int)) else None
                witnesses.append({'path':loc,'kind':'quality_weight','name':v.get('name',v.get('value')),'weight':w,'quality':q,
                    'formula':'max(floor(weight + quality * context_luck), 0)', 'weights_at_0_5_20':sample})
            if 'bonus_rolls' in v and v['bonus_rolls'] not in (0,0.0,{'type':'minecraft:constant','value':0}):
                b=v['bonus_rolls'];constant=b if isinstance(b,(int,float)) else b.get('value') if isinstance(b,dict) and b.get('type')=='minecraft:constant' else None
                witnesses.append({'path':loc,'kind':'bonus_rolls','provider':b,
                    'formula':'rolls.getInt(context) + floor(bonus_rolls.getFloat(context) * context_luck)',
                    'extra_rolls_at_0_5_20':{str(l):int((constant*l)//1) for l in (0,5,20)} if constant is not None else None})
        if witnesses:
            formulas.append({'id':rid,'artifact':artifact,'path':path,'evidence':'runtime_observed_serialized_table' if evidence=='runtime' else 'bundled_static_definition',
                'conditions_or_overrides_may_disable':evidence!='runtime','witnesses':witnesses})
            if artifact in providers:providers[artifact]['loot_formula_witnesses']+=1
    for artifact,cls,signals in db.execute('SELECT * FROM class_witnesses ORDER BY artifact,class'):
        row={'class':cls,'signals':json.loads(signals),'status':'candidate_unreviewed'}
        # Preserve exact disassembly outside repository; emit bounded reference windows for triage.
        if a.java_bin and ('getLuck' in row['signals'] or 'LUCK' in row['signals']):
            if not a.bytecode_dir:raise ValueError('--java-bin requires --bytecode-dir')
            a.bytecode_dir.mkdir(parents=True,exist_ok=True)
            try:
                if a.vanilla_jar and artifact==a.vanilla_jar.name: jarpath=a.vanilla_jar
                elif '!' not in artifact:jarpath=a.mods/artifact
                else:
                    jarpath=a.bytecode_dir/('nested-'+str(list(providers).index(artifact))+'.jar')
                    if not jarpath.exists():jarpath.write_bytes(archive_bytes(a.mods,artifact))
                filename=str(list(providers).index(artifact))+'-'+cls.replace('/','_')+'.txt'
                cached=a.bytecode_dir/filename
                if cached.exists() and cached.stat().st_size:
                    text=cached.read_text(encoding='utf-8'); exit_code=0
                else:
                    result=subprocess.run([str(a.java_bin/'javap.exe'),'-J-Dfile.encoding=UTF-8','-c','-p','-classpath',str(jarpath),cls[:-6].replace('/','.')],capture_output=True,timeout=30)
                    text=result.stdout.decode('utf-8',errors='replace');exit_code=result.returncode
                    cached.write_text(text,encoding='utf-8')
                lines=text.splitlines(); windows=[]
                for i,line in enumerate(lines):
                    if re.search(r'getLuck:|Attributes\.LUCK|getAttributeValue:|withLuck:',line):
                        windows.append('\n'.join(lines[max(0,i-5):i+7]))
                row.update({'javap_exit':exit_code,'local_disassembly':filename,'reference_windows':windows,
                    'status':'disassembled_candidate_requires_dataflow_review'})
            except (OSError,subprocess.TimeoutExpired) as e:row['error']=str(e)
        providers[artifact]['class_witnesses'].append(row)
    # Translation keys are exact resource strings, not proof of registered or damageable items.
    candidates={}
    for artifact,path,compressed in db.execute("SELECT s.artifact,s.path,b.zlib FROM sources s JOIN blobs b ON s.sha256=b.sha256 WHERE s.path LIKE '%/lang/en_us.json' ORDER BY s.artifact,s.path"):
        for key,name in json.loads(zlib.decompress(compressed)).items():
            if not key.startswith('item.') or not re.search('gold|netherite',key,re.I):continue
            parts=key.split('.',2)
            if len(parts)!=3:continue
            rid=parts[1]+':'+parts[2]
            candidates.setdefault(rid,[]).append({'artifact':artifact,'path':path,'key':key,'name':name})
    equipment=[{'id':rid,'classification':'unknown_material_candidate','runtime_observed':False,
        'durability':None,'slot':None,'native_material':None,'repair_eligible':None,'unbreaking_eligible':None,
        'fortune_eligible':None,'looting_eligible':None,'diamond_equivalent':None,'evidence':ev}
        for rid,ev in sorted(candidates.items())]
    rules=json.loads(a.rules.read_text(encoding='utf-8'))
    stale=[]
    by_id={r['id']:r for r in equipment}
    runtime_counts=Counter()
    runtime_damageable=Counter()
    for rid,payload in db.execute("SELECT registry_id,payload_json FROM entries WHERE registry='item' AND evidence='runtime' ORDER BY registry_id"):
        value=json.loads(payload);namespace=rid.split(':')[0];runtime_counts[namespace]+=1
        damage=value.get('durability')
        if damage and damage>0:runtime_damageable[namespace]+=1
        material=value.get('armor_material',{})
        native=material.get('value') if material.get('status')=='observed' else None
        tier_material=None
        material_evidence='runtime-observed ArmorItem material holder key; not a name/recipe inference'
        tier=value.get('tier',{})
        if tier.get('status')=='observed' and isinstance(tier.get('value'),dict):
            for field,material_id in [('vanilla_gold','minecraft:gold'),('vanilla_netherite','minecraft:netherite')]:
                identity=tier['value'].get(field,{})
                if identity.get('status')=='observed' and identity.get('value') is True:
                    tier_material=material_id
                    if native is not None and native!=material_id:
                        material_evidence='Conflicting armor/tier materials; owner/native review required'
                        native=None;break
                    if native is None:material_evidence='runtime-observed native Tier.equals identity; tier reuse alone does not prove physical material'
        if rid not in by_id and not (damage and damage>0) and native not in ('minecraft:gold','minecraft:netherite'):continue
        row=by_id.get(rid)
        if row is None:
            row={'id':rid,'classification':'unknown_material_damageable','native_material':None,
                 'repair_eligible':None,'unbreaking_eligible':None,'fortune_eligible':None,'looting_eligible':None,'diamond_equivalent':None}
            equipment.append(row);by_id[rid]=row
        row.update({'runtime_observed':True,'durability':damage,'slot':value.get('equipment_slot'),
                    'display_name':value.get('display_name',{}),'tags':value.get('tags',[]),
                    'default_components_status':value.get('default_components',{}).get('status','unknown')})
        if tier.get('status')=='observed':row['tier_observation']=tier
        attributes=value.get('attributes',{})
        if attributes.get('status')=='observed':row['effective_attributes']=attributes['value']
        if isinstance(damage,(int,float)) and damage<=0:
            row.update({'classification':'rejected_not_damageable_default','repair_eligible':False,
                'proposed_repair_inclusion':False,'classification_scope':'Observed default stack only; arbitrary component variants unreviewed'})
        if tier_material and damage and damage>0 and native is None:
            row.update({'classification':'native_gold_tier_candidate' if tier_material=='minecraft:gold' else 'native_netherite_tier_candidate',
                'native_tier_material':tier_material,'material_evidence':material_evidence,
                'proposed_repair_inclusion':None})
        if damage and damage>0 and native in ('minecraft:gold','minecraft:netherite'):
            row.update({'classification':'native_gold_equipment' if native=='minecraft:gold' else 'native_netherite_equipment',
                'native_material':native,'proposed_repair_inclusion':True,
                'material_evidence':material_evidence})
        row['unbreaking_tag_observed']='minecraft:enchantable/durability' in value.get('tags',[])
    for rule in rules['equipment']:
        if providers.get(rule['artifact'],{}).get('sha256')!=rule['sha256']:
            stale.append({'id':rule['id'],'reason':'Exact reviewed binary unavailable or changed'});continue
        row=by_id.get(rule['id'])
        if row is None:
            row={'id':rule['id'],'runtime_observed':False};equipment.append(row)
        if row.get('native_tier_material') is not None and row.get('native_tier_material')==rule.get('native_material'):
            row['reviewed_static_evidence']=rule
            row.update({k:v for k,v in rule.items() if k not in ('id','evidence')})
            row['material_evidence']+='; supplemented by exact-hash reviewed native material evidence'
        elif row.get('material_evidence'):
            row['reviewed_static_evidence']=rule
            if row.get('native_material')!=rule.get('native_material'):
                row['static_runtime_material_conflict']=True
        else:row.update({k:v for k,v in rule.items() if k!='id'})
    for rule in rules['luck']:
        provider=providers.get(rule['artifact'])
        if provider and provider['sha256']==rule['sha256']:
            provider['classification']=rule['classification'];provider['reviewed_native_evidence']=rule
            provider['reason']='Exact-hash native evidence cache applied; remaining paths still unknown'
        else:stale.append({'artifact':rule['artifact'],'reason':'Luck evidence hash mismatch'})
    runtime_tables={}
    for table in formulas:
        if table['evidence']=='runtime_observed_serialized_table':
            runtime_tables.setdefault(table['id'].split(':')[0],set()).add(table['id'])
    for name,provider in providers.items():
        namespaces={r[0] for r in db.execute('SELECT mod_id FROM mods WHERE artifact=?',(name,))}
        if name.startswith('minecraft-'):namespaces.add('minecraft')
        ids=sorted(set().union(*(runtime_tables.get(ns,set()) for ns in namespaces))) if namespaces else []
        provider['runtime_table_evidence']={'formula_table_count':len(ids),'ids':ids,
            'meaning':'Nonzero native weight/bonus formula observed when supplied context Luck; separate from custom-code classification',
            'ownership':'Namespace mapping; a different provider such as Improvable Skills may inject the entry'}
    equipment.sort(key=lambda r:r['id'])
    counts=Counter(r['id'].split(':')[0] for r in equipment)
    equip={'case':'EQUIP-A01','status':'PARTIAL: no same-build runtime capture; translation candidates require native verification',
        'candidates':equipment,'candidate_counts_by_namespace':dict(sorted(counts.items())),
        'stale_evidence_rules':stale,
        'runtime_items_by_namespace':dict(sorted(runtime_counts.items())),
        'runtime_damageable_by_namespace':dict(sorted(runtime_damageable.items())),
        'limits':'Gold ingredient/color/name is not material proof. No proposed selector approvals inferred.'}
    if runtime_counts:equip['status']='PARTIAL native-material review; runtime registry and default durability observed, unsupported tiers remain unknown'
    loot={'case':'LUCK-A01','status':'PARTIAL: static definitions and native witness discovery, not all custom implementations reviewed',
        'coverage_denominator':len(providers),'providers':list(providers.values()),'loot_formulas':formulas,
        'limits':['Includes nested containers and vanilla control. Provider != one mod.',
          'A context being passed is not a consumed Luck outcome. Custom getLuck methods can be unrelated.',
          'No formula witness is not proof of no Luck consumer. Reflection/mappings/inherited code need review.',
          'Formula weights are conditional pool weights, not unconditional drop probabilities.',
          'Raw layers are preserved; enabled pack order, generated tables and KubeJS overrides need live capture.']}
    if runtime_tables:loot['status']='PARTIAL custom-code review; effective runtime formula tables observed and mapped by provider namespace'
    for name,obj in [('equipment-candidates.json',equip),('luck-witnesses.json',loot)]:
        (a.output/name).write_text(json.dumps(obj,indent=2,ensure_ascii=False)+'\n',encoding='utf-8')
    db.close()
    print(json.dumps({'equipment_candidates':len(equipment),'loot_tables_with_formula_witnesses':len(formulas),
        'provider_containers':len(providers),'native_class_candidates':sum(len(v['class_witnesses']) for v in providers.values())}))
if __name__=='__main__':main()
