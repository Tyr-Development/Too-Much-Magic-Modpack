"""Publish compact, asset-free registry survey summaries; keep raw warehouse local."""
import argparse
from collections import Counter
import hashlib
import json
from pathlib import Path
import sqlite3
from registry_index import write_json_shards

def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--database',type=Path,required=True)
    p.add_argument('--audits',type=Path,required=True);p.add_argument('--output',type=Path,required=True)
    p.add_argument('--checkpoint-phase',help='Explicit provenance when recovering an older checkpoint without its phase in the envelope')
    a=p.parse_args();a.output.mkdir(parents=True,exist_ok=True)
    previous_path=a.output/'research-manifest.json'
    previous=json.loads(previous_path.read_text(encoding='utf-8')).get('shards',[]) if previous_path.exists() else []
    db=sqlite3.connect(f'file:{a.database.as_posix()}?mode=ro',uri=True)
    meta={k:json.loads(v) for k,v in db.execute('SELECT * FROM metadata')}
    def compact_envelope(value):
        if not isinstance(value,dict) or 'shards' not in value:return value
        return dict({k:v for k,v in value.items() if k!='shards'},shard_count=len(value['shards']))
    artifacts=[]
    for name,sha in db.execute('SELECT name,sha256 FROM artifacts ORDER BY name'):
        columns=[r[1] for r in db.execute('PRAGMA table_info(mods)')]
        mods=[dict(zip(columns,row)) for row in db.execute('SELECT * FROM mods WHERE artifact=? ORDER BY mod_id',(name,))]
        artifacts.append({'artifact':name,'sha256':sha,'mods':mods})
    inventory={'schema_version':1,'metadata':{k:compact_envelope(v) if k.startswith('runtime_capture/') else v for k,v in meta.items()},'artifacts':artifacts,
        'sources':db.execute('SELECT count(*) FROM sources').fetchone()[0],
        'entries_by_registry_evidence':[{'registry':r,'evidence':e,'count':n} for r,e,n in db.execute('SELECT registry,evidence,count(*) FROM entries GROUP BY registry,evidence ORDER BY registry,evidence')],
        'raw_database':{'filename':a.database.name,'sha256':hashlib.sha256(a.database.read_bytes()).hexdigest(),'bytes':a.database.stat().st_size,
            'storage':'Owner-local external evidence directory; raw configs/translations/upstream resources not published in Git',
            'complete_effective_registry':False},
        'errors':list(db.execute('SELECT * FROM errors'))}
    luck=json.loads((a.audits/'luck-witnesses.json').read_text(encoding='utf-8'))
    for provider in luck['providers']:
        provider['class_candidate_count']=len(provider['class_witnesses'])
        provider['class_witnesses']=[{k:v for k,v in row.items() if k in ('class','signals','status','javap_exit','error')} for row in provider['class_witnesses']]
    equipment=json.loads((a.audits/'equipment-candidates.json').read_text(encoding='utf-8'))
    equipment['classification_counts']=dict(Counter(r['classification'] for r in equipment['candidates']))
    luck['provider_classifications']=dict(Counter(r['classification'] for r in luck['providers']))
    luck['loot_formula_counts_by_evidence']=dict(Counter(r['evidence'] for r in luck['loot_formulas']))
    equipment['provider_review_denominator']=len(artifacts)
    runtime_counts=equipment.get('runtime_items_by_namespace',{})
    equipment['provider_reviews']=[]
    for artifact in artifacts:
        namespaces={m['mod_id'] for m in artifact['mods']}
        if artifact['artifact'].startswith('minecraft-'):namespaces.add('minecraft')
        rows=[r for r in equipment['candidates'] if r['id'].split(':')[0] in namespaces]
        equipment['provider_reviews'].append({'artifact':artifact['artifact'],
            'status':'partial_native_material_review' if rows else 'unknown_no_native_material_review',
            'total_runtime_items':sum(runtime_counts.get(ns,0) for ns in namespaces) if runtime_counts else None,
            'candidate_classifications':dict(Counter(r['classification'] for r in rows))})
    research=[]
    for obj,field,group,by_namespace in [(equipment,'candidates','equipment',True),
            (equipment,'provider_reviews','equipment-providers',False),
            (luck,'providers','luck-providers',False),(luck,'loot_formulas','luck-tables',True)]:
        rows=obj.pop(field);groups={}
        for row in rows:
            namespace=row['id'].split(':')[0] if by_namespace else 'all'
            if namespace in ('.','..'):namespace='encoded-'+hashlib.sha256(namespace.encode()).hexdigest()[:8]
            groups.setdefault(namespace,[]).append(row)
        shards=[]
        for namespace,values in sorted(groups.items()):shards.extend(write_json_shards(a.output,'research/'+group+'/'+namespace,values))
        obj[field+'_index']={'entries':len(rows),'shards':shards};obj['schema_version']=2;research.extend(shards)
    for filename,obj in [('inventory.json',inventory),('luck.json',luck),('equipment.json',equipment)]:
        (a.output/filename).write_bytes((json.dumps(obj,indent=2,ensure_ascii=False)+'\n').encode('utf-8'))
    captures=[v for k,v in meta.items() if k.startswith('runtime_capture/')]
    if captures:
        status={};failures={}
        for field in ('display_name','default_components','tier','armor_material','attributes','food_observation','tags_observation'):
            rows=db.execute("SELECT e.registry_id,f.value_json FROM facts f JOIN entries e ON e.id=f.entry WHERE e.evidence='runtime' AND e.registry='item' AND f.field=?",(field,)).fetchall()
            status[field]=dict(Counter(json.loads(raw).get('status','unknown') for _,raw in rows))
            if field in ('default_components','attributes','food_observation'):
                failures[field]=[{'id':rid,'reason':json.loads(raw).get('reason')} for rid,raw in rows if json.loads(raw).get('status')=='unknown']
        raw_sources=[{'path':path,'sha256':sha,'bytes':size} for path,sha,size in db.execute("SELECT s.path,s.sha256,b.bytes FROM sources s JOIN blobs b ON b.sha256=s.sha256 WHERE s.artifact LIKE 'runtime-capture/%' ORDER BY s.path")]
        raw_source_shards=write_json_shards(a.output,'research/capture-sources/all',raw_sources)
        research.extend(raw_source_shards)
        summary={'schema_version':2,'build_sha':meta['build_sha'],'capture_envelopes':[compact_envelope(v) for v in captures],
            'checkpoint_phase':a.checkpoint_phase,
            'clean_command_success':all(v.get('command_completed') is True and v.get('running') is False and not v.get('errors') for v in captures),
            'raw_capture_sources_index':{'entries':len(raw_sources),'shards':raw_source_shards},
            'entries_by_registry':dict(db.execute("SELECT registry,count(*) FROM entries WHERE evidence='runtime' GROUP BY registry ORDER BY registry")),
            'item_field_statuses':status,'selected_field_failures':failures,
            'limits':['Saved data does not establish clean command completion or complete codec coverage.',
                'Missing values and unsupported native getters remain unknown. Default stacks do not enumerate all component variants.']}
        codec_statuses={};codec_failures=[]
        for registry in ('loot_table','enchantment','structure','damage_type','recipe'):
            rows=db.execute("SELECT registry_id,payload_json FROM entries WHERE evidence='runtime' AND registry=?",(registry,)).fetchall()
            codec_statuses[registry]=dict(Counter(json.loads(raw).get('native_value',{}).get('status','unknown') for _,raw in rows))
            if registry!='recipe':
                codec_failures.extend({'registry':registry,'id':rid,'reason':json.loads(raw).get('native_value',{}).get('reason')} for rid,raw in rows if json.loads(raw).get('native_value',{}).get('status')=='unknown')
        summary['native_codec_statuses']=codec_statuses;summary['native_codec_failures']=codec_failures
        (a.output/'runtime-capture-summary.json').write_bytes((json.dumps(summary,indent=2)+'\n').encode('utf-8'))
    current={r['path'] for r in research}
    for row in previous:
        if row['path'] in current:continue
        target=(a.output/row['path']).resolve()
        if not target.is_relative_to((a.output/'research').resolve()) or target.suffix!='.json':
            raise ValueError('Unsafe obsolete report-shard path')
        target.unlink(missing_ok=True)
    (a.output/'research-manifest.json').write_bytes((json.dumps({'schema_version':2,'shards':research},indent=2)+'\n').encode())
    db.close()
if __name__=='__main__':main()
