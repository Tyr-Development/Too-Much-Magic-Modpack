#!/usr/bin/env python3
"""Lossless, provenance-aware registry warehouse. Standard library; never boots a game."""
from __future__ import annotations
import argparse
from collections import Counter
from datetime import datetime, timezone
import gzip
import hashlib
import io
import json
from pathlib import Path
import re
import sqlite3
import sys
import tomllib
import zipfile
import zlib

SCHEMA = 1
def canonical(value):
    return json.dumps(value, sort_keys=True, ensure_ascii=False, separators=(',', ':'))
def digest(raw):
    return hashlib.sha256(raw).hexdigest()

def semantic_value(value):
    """Normalize observed native JSON text for comparison; raw source bytes stay exact."""
    if isinstance(value,list):return [semantic_value(v) for v in value]
    if not isinstance(value,dict):return value
    result={k:semantic_value(v) for k,v in value.items()}
    if value.get('status')=='observed' and 'value' in value and isinstance(value.get('raw_json'),str):
        try:result['raw_json']=json.loads(value['raw_json'])
        except ValueError:pass
    return result

def semantic_hash(value,evidence):
    normalized=semantic_value(value) if evidence=='runtime' else value
    return digest(canonical(normalized).encode())

def write_json_shards(output,group,rows,max_rows=128,max_bytes=262144):
    """Deterministic research/index shards; oversized individual records are explicit."""
    output=output.resolve();parts=[];pending=[];size=2
    def flush():
        nonlocal pending,size
        if not pending:return
        relative=group+'/'+str(len(parts)).zfill(4)+'.json'
        path=(output/relative).resolve()
        if not path.is_relative_to(output):raise ValueError('Shard output escapes directory')
        raw=(canonical(pending)+'\n').encode('utf-8');path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(raw)
        parts.append({'path':relative,'entries':len(pending),'bytes':len(raw),'sha256':digest(raw),'oversized_single_record':len(raw)>max_bytes})
        pending=[];size=2
    for row in rows:
        length=len(canonical(row).encode('utf-8'))+1
        if pending and (len(pending)>=max_rows or size+length>max_bytes):flush()
        pending.append(row);size+=length
    flush();return parts

DDL = '''
PRAGMA foreign_keys=ON;
CREATE TABLE metadata(key TEXT PRIMARY KEY, value TEXT NOT NULL);
CREATE TABLE blobs(sha256 TEXT PRIMARY KEY, bytes INTEGER, zlib BLOB NOT NULL);
CREATE TABLE artifacts(name TEXT PRIMARY KEY, sha256 TEXT, mods_json TEXT, kind TEXT);
CREATE TABLE mods(artifact TEXT REFERENCES artifacts, mod_id TEXT, declared_version TEXT, resolved_version TEXT,
 PRIMARY KEY(artifact,mod_id));
CREATE TABLE sources(id INTEGER PRIMARY KEY, artifact TEXT, path TEXT, sha256 TEXT REFERENCES blobs,
 evidence TEXT CHECK(evidence IN ('static','runtime')), UNIQUE(artifact,path));
CREATE TABLE entries(id INTEGER PRIMARY KEY, registry TEXT, registry_id TEXT, namespace TEXT,
 source INTEGER REFERENCES sources, evidence TEXT, payload_json TEXT, semantic_sha256 TEXT,
 UNIQUE(registry,registry_id,source));
CREATE INDEX entry_lookup ON entries(registry,registry_id,evidence);
CREATE TABLE facts(entry INTEGER REFERENCES entries, field TEXT, value_json TEXT,
 PRIMARY KEY(entry,field));
CREATE TABLE tags(entry INTEGER REFERENCES entries, tag TEXT, PRIMARY KEY(entry,tag));
CREATE INDEX tag_lookup ON tags(tag);
CREATE TABLE tag_members(entry INTEGER REFERENCES entries, member TEXT, is_tag INTEGER,
 required INTEGER, PRIMARY KEY(entry,member));
CREATE TABLE capabilities(entry INTEGER REFERENCES entries, capability TEXT, certainty TEXT,
 PRIMARY KEY(entry,capability));
CREATE TABLE class_witnesses(artifact TEXT, class TEXT, signals_json TEXT,
 PRIMARY KEY(artifact,class));
CREATE TABLE errors(source TEXT, reason TEXT);
'''
KINDS = {'recipe':'recipe','recipes':'recipe','loot_table':'loot_table','loot_tables':'loot_table',
 'damage_type':'damage_type','enchantment':'enchantment','worldgen/structure':'structure',
 'worldgen/structure_set':'structure_set','dimension':'dimension','dimension_type':'dimension_type',
 'tags/item':'item_tag','tags/items':'item_tag','tags/entity_type':'entity_tag','tags/fluid':'fluid_tag'}
SIGNALS = (b'getLuck', b'withLuck', b'generic.luck', b'bonus_rolls', b'getQuality',
           b'LUCK', b'luck', b'luck_of_the_sea')

def native_material_capabilities(value,evidence):
    if evidence!='runtime' or not isinstance(value,dict):return []
    caps=[];tier=value.get('tier',{})
    if tier.get('status')=='observed' and isinstance(tier.get('value'),dict):
        for field,cap in [('vanilla_gold','native_gold_tier'),('vanilla_netherite','native_netherite_tier')]:
            fact=tier['value'].get(field,{})
            if fact.get('status')=='observed' and fact.get('value') is True:caps.append(cap)
    material=value.get('armor_material',{})
    if material.get('status')=='observed':
        if material.get('value')=='minecraft:gold':caps.append('native_gold_armor_material')
        if material.get('value')=='minecraft:netherite':caps.append('native_netherite_armor_material')
    return caps

class Warehouse:
    def __init__(self, path):
        if path.exists():
            raise ValueError('Refusing to overwrite database: ' + str(path))
        path.parent.mkdir(parents=True, exist_ok=True)
        self.db = sqlite3.connect(path)
        self.db.executescript(DDL)
        self.db.execute('PRAGMA user_version=1')
    def blob(self, raw):
        sha = digest(raw)
        self.db.execute('INSERT OR IGNORE INTO blobs VALUES(?,?,?)', (sha,len(raw),zlib.compress(raw)))
        return sha
    def source(self, artifact, path, raw, evidence):
        sha = self.blob(raw)
        return self.db.execute('INSERT INTO sources(artifact,path,sha256,evidence) VALUES(?,?,?,?)',
                               (artifact,path,sha,evidence)).lastrowid
    def entry(self, registry, rid, source, evidence, value):
        # ResourceLocation permits an empty path; custom installed recipes use it.
        if not re.fullmatch(r'[a-z0-9_.-]+:[a-z0-9_./-]*',rid):
            raise ValueError('Invalid registry ID: '+rid)
        payload = canonical(value)
        eid = self.db.execute('INSERT INTO entries(registry,registry_id,namespace,source,evidence,payload_json,semantic_sha256) VALUES(?,?,?,?,?,?,?)',
                    (registry,rid,rid.split(':')[0],source,evidence,payload,semantic_hash(value,evidence))).lastrowid
        if isinstance(value,dict):
            for k,v in value.items():
                self.db.execute('INSERT INTO facts VALUES(?,?,?)',(eid,k,canonical(v)))
            for tag in sorted(set(value.get('tags',[]))):
                self.db.execute('INSERT INTO tags VALUES(?,?)',(eid,tag))
            # Only explicit captured facts imply capabilities. Names are search leads.
            caps = []
            if value.get('durability',0) and evidence=='runtime': caps.append('damageable')
            if value.get('food') not in (None,False) and evidence=='runtime': caps.append('food')
            if value.get('equipment_slot') is not None and evidence=='runtime': caps.append('equipment')
            if registry in ('enchantment','entity_type','fluid','damage_type','structure','recipe','loot_table'):
                caps.append(registry)
            if registry=='item' and re.search(r'gold|netherite', rid): caps.append('material_review_candidate')
            if registry=='item':caps.extend(native_material_capabilities(value,evidence))
            for cap in caps:
                self.db.execute('INSERT INTO capabilities VALUES(?,?,?)',(eid,cap,evidence if cap!='material_review_candidate' else 'lexical_lead_only'))
            if registry.endswith('_tag'):
                for member in value.get('values',[]):
                    target=member if isinstance(member,str) else member['id']
                    required=True if isinstance(member,str) else member.get('required',True)
                    self.db.execute('INSERT OR IGNORE INTO tag_members VALUES(?,?,?,?)',
                                    (eid,target.lstrip('#'),target.startswith('#'),required))
        return eid
    def resource(self, artifact, path, raw):
        sid=self.source(artifact,path,raw,'static')
        try: value=json.loads(raw)
        except (ValueError,UnicodeError): return
        match=re.fullmatch(r'(?:.*/)?data/([^/]+)/(.+)\.json',path)
        if not match: return
        ns,tail=match.groups()
        for directory,kind in sorted(KINDS.items(),key=lambda kv:-len(kv[0])):
            if tail.startswith(directory+'/'):
                self.entry(kind,ns+':'+tail[len(directory)+1:],sid,'static',value)
                return
        # Preserve all other custom data registries without guessing their semantics.
        directory,sep,name=tail.partition('/')
        if sep: self.entry('data/'+directory,ns+':'+name,sid,'static',value)
    def archive(self, raw, label, depth=0):
        if depth>8: raise ValueError('Nested archive depth exceeded')
        mods=[]
        with zipfile.ZipFile(io.BytesIO(raw)) as jar:
            for metadata in ('META-INF/neoforge.mods.toml','META-INF/mods.toml','fabric.mod.json'):
                if metadata in jar.namelist():
                    b=jar.read(metadata)
                    self.source(label,metadata,b,'static')
                    try:
                        v=json.loads(b) if metadata.endswith('.json') else tomllib.loads(b.decode())
                        mods.extend(v.get('mods',[{'modId':v.get('id'),'version':v.get('version')}]))
                    except (ValueError,UnicodeError) as e: self.db.execute('INSERT INTO errors VALUES(?,?)',(label,str(e)))
            self.db.execute('INSERT INTO artifacts VALUES(?,?,?,?)',(label,digest(raw),canonical(mods),'jar'))
            manifest_text=jar.read('META-INF/MANIFEST.MF').decode('utf-8',errors='replace') if 'META-INF/MANIFEST.MF' in jar.namelist() else ''
            manifest_version=re.search(r'^Implementation-Version: (.+)$',manifest_text,re.M)
            for mod in mods:
                mid=mod.get('modId') or mod.get('id')
                declared=str(mod.get('version','unknown'))
                resolved=(manifest_version.group(1).strip() if manifest_version else None) if declared=='${file.jarVersion}' else declared if '$' not in declared and declared!='unknown' else None
                if mid:self.db.execute('INSERT OR IGNORE INTO mods VALUES(?,?,?,?)',(label,mid,declared,resolved))
            if 'META-INF/MANIFEST.MF' in jar.namelist():
                self.source(label,'META-INF/MANIFEST.MF',jar.read('META-INF/MANIFEST.MF'),'static')
            for name in sorted(jar.namelist()):
                if name.endswith('/'): continue
                if name.endswith(('.jar','.zip')) and (name.startswith('META-INF/') or 'datapack' in name):
                    self.archive(jar.read(name),label+'!'+name,depth+1)
                elif name.endswith('.json') and (name.startswith('data/') or '/data/' in name or '/lang/' in name):
                    self.resource(label,name,jar.read(name))
                elif name.endswith('.class'):
                    b=jar.read(name)
                    signals=[s.decode() for s in SIGNALS if s in b]
                    if signals: self.db.execute('INSERT INTO class_witnesses VALUES(?,?,?)',(label,name,canonical(signals)))
    def capture(self,path,build):
        raw=path.read_bytes()
        data=json.loads(gzip.decompress(raw) if path.suffix=='.gz' else raw)
        if data.get('schema') not in ('tmm-registry-capture/1','tmm-registry-capture/2') or data.get('build_sha')!=build:
            raise ValueError('Capture schema/build mismatch; historical captures need a separate warehouse')
        capture_id=digest(raw)
        sid=self.source('runtime-capture/'+capture_id,path.name,raw,'runtime')
        seen=set()
        def ingest(rows,source):
            for row in rows:
                key=(row['registry'],row['id'])
                if key in seen:raise ValueError('Duplicate captured registry identity: '+str(key))
                seen.add(key)
                self.entry(row['registry'],row['id'],source,'runtime',row['value'])
        if data['schema']=='tmm-registry-capture/1':ingest(data['entries'],sid)
        else:
            base=path.parent.resolve()
            for shard in data['shards']:
                part=(base/shard['file']).resolve()
                if not part.is_relative_to(base):raise ValueError('Capture shard escapes export directory')
                part_raw=part.read_bytes();rows=json.loads(part_raw)
                if len(rows)!=shard['entries']:raise ValueError('Capture shard count mismatch')
                part_id=self.source('runtime-capture/'+capture_id,shard['file'],part_raw,'runtime')
                ingest(rows,part_id)
            if len(seen)!=data['total_entries']:raise ValueError('Capture total mismatch')
        self.db.execute('INSERT INTO metadata VALUES(?,?)',('runtime_capture/'+capture_id,canonical({k:v for k,v in data.items() if k!='entries'})))

def import_legacy(args):
    """Adapt existing census exports, retaining complete raw bytes and explicit historical provenance."""
    metadata=json.loads(args.metadata.read_text(encoding='utf-8'))
    if not re.fullmatch('[a-f0-9]{40}',metadata.get('build_sha','')) or not metadata.get('captured_utc'):
        raise ValueError('Legacy import needs build_sha and captured_utc metadata')
    raw=args.capture.read_bytes();data=json.loads(gzip.decompress(raw) if args.capture.suffix=='.gz' else raw)
    w=Warehouse(args.database)
    for k,v in dict(metadata,schema_version=SCHEMA,capture_mode='legacy observed fields only').items():
        w.db.execute('INSERT INTO metadata VALUES(?,?)',(k,canonical(v)))
    sid=w.source('legacy-capture',args.capture.name,raw,'runtime')
    for key,kind in [('items','item'),('entities','entity_type'),('recipes','recipe'),('structures','structure')]:
        for row in data.get(key,[]):
            rid=row if isinstance(row,str) else row['id']
            w.entry(kind,rid,sid,'runtime',{} if isinstance(row,str) else row)
    w.db.commit();w.db.close()

def build(args):
    mc=args.minecraft
    manifest=(mc.parent/'BUILD-MANIFEST.json').read_bytes()
    meta=json.loads(manifest)
    sha=meta['integration_commit']
    if not re.fullmatch('[0-9a-f]{40}',sha): raise ValueError('Invalid build SHA')
    w=Warehouse(args.database)
    w.source('build','BUILD-MANIFEST.json',manifest,'static')
    for k,v in {'schema_version':SCHEMA,'build_sha':sha,'captured_utc':datetime.now(timezone.utc).isoformat(),
                'python_version':sys.version.split()[0],'semantic_hash_method':'canonical-native-json-v2',
                'capture_mode':'offline installed resources; runtime only if explicit matched capture supplied',
                'field_policy':'Absent facts are unknown; static data never establishes effective registry membership'}.items():
        w.db.execute('INSERT INTO metadata VALUES(?,?)',(k,canonical(v)))
    launcher=mc.parent/'mmc-pack.json'
    if launcher.exists():
        launcher_raw=launcher.read_bytes()
        w.source('build','mmc-pack.json',launcher_raw,'static')
        components=[{k:r.get(k) for k in ('uid','version')} for r in json.loads(launcher_raw).get('components',[])]
        w.db.execute('INSERT INTO metadata VALUES(?,?)',('launcher_components',canonical(components)))
    jars=sorted((mc/'mods').glob('*.jar'))+args.vanilla_jar
    for path in jars: w.archive(path.read_bytes(),path.name)
    # Include installed overrides and script/config evidence; never index saves/player data.
    for root in ('kubejs/data','kubejs/server_scripts','kubejs/startup_scripts','config','defaultconfigs'):
        for path in sorted((mc/root).rglob('*')):
            if path.is_file() and path.suffix in ('.json','.toml','.js','.json5','.snbt','.cfg','.properties'):
                w.resource('installed-overrides',path.relative_to(mc).as_posix(),path.read_bytes())
    for number,path in enumerate(args.datapack):
        if path.is_file(): w.archive(path.read_bytes(),'selected-datapack-'+str(number)+'-'+path.name)
        else:
            for p in sorted(path.rglob('*.json')): w.resource('selected-datapack-'+str(number),p.relative_to(path).as_posix(),p.read_bytes())
    for path in args.capture: w.capture(path,sha)
    w.db.commit()
    if w.db.execute('PRAGMA integrity_check').fetchone()[0]!='ok': raise ValueError('Integrity check failed')
    summary={k:json.loads(v) for k,v in w.db.execute('SELECT * FROM metadata')}
    summary.update({'artifacts':w.db.execute('SELECT count(*) FROM artifacts').fetchone()[0],
      'entries_by_evidence':dict(w.db.execute('SELECT evidence,count(*) FROM entries GROUP BY evidence')),
      'entries_by_registry':dict(w.db.execute('SELECT registry,count(*) FROM entries GROUP BY registry')),
      'sources':w.db.execute('SELECT count(*) FROM sources').fetchone()[0],
      'runtime_complete':False,'errors':list(w.db.execute('SELECT * FROM errors'))})
    w.db.close()
    args.database.with_suffix('.summary.json').write_text(json.dumps(summary,indent=2)+'\n',encoding='utf-8')
    print(json.dumps({key:summary[key] for key in ('schema_version','build_sha','artifacts','entries_by_evidence','sources','runtime_complete')}))

def export(args):
    db=sqlite3.connect(f'file:{args.database.as_posix()}?mode=ro',uri=True)
    if args.output.exists() and any(args.output.iterdir()): raise ValueError('Export requires empty output directory')
    args.output.mkdir(parents=True,exist_ok=True)
    manifest={'schema_version':SCHEMA,'database_sha256':digest(args.database.read_bytes()),'shards':[]}
    groups={}
    for row in db.execute('SELECT e.id,e.registry,e.registry_id,e.namespace,e.evidence,e.payload_json,s.artifact,s.path,e.semantic_sha256 FROM entries e JOIN sources s ON e.source=s.id ORDER BY e.registry,e.registry_id,s.artifact,s.path'):
        eid,reg,rid,ns,ev,payload,artifact,path,sha=row
        record={'registry':reg,'id':rid,'evidence':ev,'source':{'artifact':artifact,'path':path},'sha256':sha,'value':json.loads(payload)}
        keys=['namespace/'+ns]
        keys+=['capability/'+cap for cap, in db.execute('SELECT capability FROM capabilities WHERE entry=? ORDER BY capability',(eid,))]
        for key in keys: groups.setdefault(key,[]).append(record)
    for group,rows in sorted(groups.items()):
        part=[]; size=2; count=0
        def flush():
            nonlocal part,size,count
            if not part:return
            name=group+'/'+str(count).zfill(4)+'.json'
            path=args.output/name;path.parent.mkdir(parents=True,exist_ok=True)
            raw=(canonical(part)+'\n').encode();path.write_bytes(raw)
            manifest['shards'].append({'path':name,'entries':len(part),'bytes':len(raw),'sha256':digest(raw)})
            count+=1;part=[];size=2
        for row in rows:
            length=len(canonical(row).encode())+1
            # Oversized values stay losslessly in SQLite; indexes carry a lookup reference.
            if length>args.max_bytes:
                row={k:v for k,v in row.items() if k!='value'};row['value_in_sqlite']=True
                length=len(canonical(row).encode())+1
            if part and (size+length>args.max_bytes or len(part)>=args.max_rows):flush()
            part.append(row);size+=length
        flush()
    (args.output/'manifest.json').write_text(json.dumps(manifest,indent=2)+'\n',encoding='utf-8')
    db.close()
    print(canonical({'shards':len(manifest['shards'])}))

def compare(args):
    def read(path):
        db=sqlite3.connect(f'file:{path.as_posix()}?mode=ro',uri=True)
        metadata=dict(db.execute('SELECT * FROM metadata'))
        rows={}
        for reg,rid,ev,payload,artifact,source in db.execute('SELECT e.registry,e.registry_id,e.evidence,e.payload_json,s.artifact,s.path FROM entries e JOIN sources s ON e.source=s.id'):
            # Jar versions change filenames: compare definitions by provider path, preserving variants.
            key=(ev,reg,rid) if ev=='runtime' else (ev,reg,rid,source)
            rows.setdefault(key,[]).append(semantic_hash(json.loads(payload),ev))
        db.close()
        return metadata,{canonical(k):sorted(v) for k,v in rows.items()}
    am,a=read(args.before);bm,b=read(args.after)
    out={'schema_version':SCHEMA,'before':am,'after':bm,'added':sorted(b.keys()-a.keys()),
         'removed':sorted(a.keys()-b.keys()),'changed':sorted(k for k in a.keys()&b.keys() if a[k]!=b[k]),
         'limits':'Static definition changes are not effective registry changes. Runtime diffs need comparable complete captures.'}
    before_build=json.loads(am['build_sha']) if 'build_sha' in am else None
    after_build=json.loads(bm['build_sha']) if 'build_sha' in bm else None
    out['comparison_type']='same_build_recapture' if before_build and before_build==after_build else 'successive_builds' if before_build and after_build else 'unverified_provenance'
    out['comparison_hash_method']='canonical-native-json-v2; runtime shard paths ignored'
    args.output.write_text(json.dumps(out,indent=2)+'\n',encoding='utf-8')

def catalog(args):
    """Small, deterministic ID/fingerprint indexes, retaining raw payloads only in warehouse."""
    db=sqlite3.connect(f'file:{args.database.as_posix()}?mode=ro',uri=True)
    if args.output.exists() and any(args.output.iterdir()):raise ValueError('Catalog needs empty directory')
    args.output.mkdir(parents=True,exist_ok=True)
    groups={};manifest={'schema_version':SCHEMA,'evidence':'static and runtime kept distinct','shards':[]}
    for eid,reg,rid,ns,ev,sha in db.execute('SELECT id,registry,registry_id,namespace,evidence,semantic_sha256 FROM entries ORDER BY registry,registry_id,evidence,semantic_sha256'):
        row=[reg,rid,ev]
        for key in ['namespace/'+ns]+['capability/'+r[0] for r in db.execute('SELECT capability FROM capabilities WHERE entry=? ORDER BY capability',(eid,))]:
            groups.setdefault(key,set()).add(tuple(row))
    for key,values in sorted(groups.items()):
        rows=sorted(values)
        for i in range(0,len(rows),args.max_rows):
            name=key+'/'+str(i//args.max_rows).zfill(4)+'.json';path=args.output/name
            path.parent.mkdir(parents=True,exist_ok=True)
            raw=(canonical({'columns':['registry','id','evidence'],'rows':rows[i:i+args.max_rows]})+'\n').encode()
            path.write_bytes(raw);manifest['shards'].append({'path':name,'entries':len(rows[i:i+args.max_rows]),'sha256':digest(raw),'bytes':len(raw)})
    (args.output/'manifest.json').write_bytes((json.dumps(manifest,indent=2)+'\n').encode())
    db.close();print(canonical({'catalog_shards':len(manifest['shards'])}))

def refresh_derived(args):
    """Update derived fingerprints/capability links, preserving all captured bytes/payloads."""
    db=sqlite3.connect(args.database);count=0
    for eid,registry,evidence,payload in db.execute('SELECT id,registry,evidence,payload_json FROM entries ORDER BY id'):
        value=json.loads(payload)
        db.execute('UPDATE entries SET semantic_sha256=? WHERE id=?',(semantic_hash(value,evidence),eid))
        if registry=='item':
            for cap in native_material_capabilities(value,evidence):
                db.execute('INSERT OR IGNORE INTO capabilities VALUES(?,?,?)',(eid,cap,'runtime'))
        count+=1
    db.execute('INSERT OR REPLACE INTO metadata VALUES(?,?)',('semantic_hash_method',canonical('canonical-native-json-v2')))
    db.commit()
    if db.execute('PRAGMA integrity_check').fetchone()[0]!='ok':raise ValueError('Integrity check failed')
    db.close();print(canonical({'refreshed_derived_entries':count,'raw_sources_unchanged':True}))

def main():
    p=argparse.ArgumentParser(description=__doc__);sub=p.add_subparsers(dest='command',required=True)
    b=sub.add_parser('build');b.add_argument('--minecraft',type=Path,required=True);b.add_argument('--database',type=Path,required=True)
    b.add_argument('--capture',type=Path,action='append',default=[]);b.add_argument('--datapack',type=Path,action='append',default=[])
    b.add_argument('--vanilla-jar',type=Path,action='append',default=[]);b.set_defaults(func=build)
    e=sub.add_parser('export');e.add_argument('--database',type=Path,required=True);e.add_argument('--output',type=Path,required=True)
    e.add_argument('--max-bytes',type=int,default=262144);e.add_argument('--max-rows',type=int,default=128);e.set_defaults(func=export)
    d=sub.add_parser('diff');d.add_argument('--before',type=Path,required=True);d.add_argument('--after',type=Path,required=True);d.add_argument('--output',type=Path,required=True);d.set_defaults(func=compare)
    i=sub.add_parser('import-legacy');i.add_argument('--capture',type=Path,required=True);i.add_argument('--metadata',type=Path,required=True);i.add_argument('--database',type=Path,required=True);i.set_defaults(func=import_legacy)
    c=sub.add_parser('catalog');c.add_argument('--database',type=Path,required=True);c.add_argument('--output',type=Path,required=True);c.add_argument('--max-rows',type=int,default=1024);c.set_defaults(func=catalog)
    r=sub.add_parser('refresh-derived');r.add_argument('--database',type=Path,required=True);r.set_defaults(func=refresh_derived)
    args=p.parse_args();args.func(args)
if __name__=='__main__':main()
