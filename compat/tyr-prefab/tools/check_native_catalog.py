#!/usr/bin/env python3
"""Read-only, actual-native catalog oracle. Never installs assets or starts Minecraft.

Requires an already prepared MC 1.21.1 library directory (e.g. Prism libraries),
the exact Prefab 1.0.9 jar, Java 21, and an output path outside the catalog.
No dependency downloads. Cross-checks every native coordinate against the cheap
Python conversion guard, including sub-blocks and block entities, at all facings.
"""
import argparse
import gzip
import hashlib
import json
import os
from pathlib import Path
import struct
import subprocess
import tempfile
from native_geometry import FACING, authored_positions, construction_bounds, relative_position

PREFAB_SHA512 = 'f395c56c2c5ebb2b2852570a49e4d0a2a356e0797c69c2cb24e510be9587e06edb5bc978e8e59541e02a5dd5cf5143c9820949133fa4908645233194224f66cf'
ORIGIN = (101,80,-203)


def digest(path, algorithm='sha256'):
    with path.open('rb') as stream:
        return hashlib.file_digest(stream,algorithm).hexdigest()


def read_asset(path):
    with gzip.open(path,'rb') as stream:
        raw=stream.read(32*1024*1024+1)
    if len(raw)>32*1024*1024:
        raise ValueError('Expanded native asset exceeds limit')
    return json.loads(raw)


def model_cases(catalog, entries):
    result={}
    for row in entries:
        native=read_asset(catalog/row['file'])
        authored=native['clearSpace']['shape']['direction']
        positions=list(authored_positions(native))
        for facing in FACING:
            low,high=construction_bounds(native['clearSpace'],ORIGIN,facing)
            hashed=hashlib.sha256()
            outside=0
            counts=[0,0,0]
            for kind,offset in positions:
                code={'block':0,'sub-block':1,'block-entity':2}[kind]
                counts[code]+=1
                point=relative_position(offset,ORIGIN,authored,facing)
                hashed.update(bytes([code])+struct.pack('>iii',*point))
                outside+=any(p<lo or p>hi for p,lo,hi in zip(point,low,high,strict=True))
            result[(row['id'],facing)]=dict(min=list(low),max=list(high),coordinate_sha256=hashed.hexdigest(),
                blocks=counts[0],sub_blocks=counts[1],block_entities=counts[2],outside=outside)
    return result


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--catalog',type=Path,required=True)
    parser.add_argument('--prefab-jar',type=Path,required=True)
    parser.add_argument('--minecraft-libraries',type=Path,required=True)
    parser.add_argument('--java-home',type=Path,required=True)
    parser.add_argument('--output',type=Path,required=True)
    parser.add_argument('--anchors',type=Path,default=Path(__file__).with_name('tmm-house-anchors.json'))
    args=parser.parse_args()
    if digest(args.prefab_jar,'sha512')!=PREFAB_SHA512:
        raise ValueError('Expected exact pinned Prefab 1.0.9 binary')
    mc=args.minecraft_libraries/'net/minecraft/client/1.21.1-20240808.144430/client-1.21.1-20240808.144430-srg.jar'
    if not mc.is_file():
        raise FileNotFoundError('Already prepared mapped Minecraft 1.21.1 jar required; no download/launch fallback')
    entries=json.loads((args.catalog/'houses.json').read_text(encoding='utf-8'))['houses']
    anchors=json.loads(args.anchors.read_text(encoding='utf-8'))
    ids=[r['id'] for r in entries]
    filenames=[r['file'] for r in entries]
    if len(ids)!=len(set(ids)) or set(ids)!={'tmm:'+key for key in anchors} or len(filenames)!=len(set(filenames)):
        raise ValueError('Approved catalog identities missing, duplicated or unexpected')
    if set(filenames)!={p.name for p in args.catalog.glob('*.gz')}:
        raise ValueError('Written asset inventory differs from manifest')
    for row in entries:
        if Path(row['file']).name!=row['file'] or digest(args.catalog/row['file'])!=row['sha256']:
            raise ValueError('Unsafe file or catalog digest mismatch')
    suffix='.exe' if os.name=='nt' else ''
    with tempfile.TemporaryDirectory(prefix='prefab-native-bounds-') as temporary:
        work=Path(temporary)
        classpath=os.pathsep.join(str(p.resolve()).replace('\\','/') for p in
            [work,args.prefab_jar,mc,*sorted(args.minecraft_libraries.rglob('*.jar'))])
        def argument_file(name,arguments):
            path=work/name
            path.write_text('\n'.join('"'+str(a).replace('\\','/')+'"' for a in arguments)+'\n',encoding='utf-8')
            return '@'+str(path)
        compile_args=argument_file('compile.args',['-proc:none','-cp',classpath,'-d',work,Path(__file__).with_name('NativeBoundsOracle.java')])
        subprocess.run([str(args.java_home/'bin'/('javac'+suffix)),compile_args],check=True,timeout=120)
        run_args=argument_file('run.args',['-Xmx512m','-cp',classpath,'NativeBoundsOracle',args.catalog.resolve(),work/'oracle.json'])
        native=subprocess.run([str(args.java_home/'bin'/('java'+suffix)),run_args],check=False,timeout=300)
        if native.returncode not in (0,2) or not (work/'oracle.json').is_file():
            raise RuntimeError('Native oracle did not complete')
        report=json.loads((work/'oracle.json').read_text(encoding='utf-8'))
        expected=model_cases(args.catalog,entries)
        seen=set()
        for row in report['cases']:
            key=(row['id'],row['facing'])
            if key in seen or key not in expected:
                raise ValueError('Duplicate/unexpected native validation identity')
            seen.add(key)
            for field,value in expected[key].items():
                if row[field]!=value:
                    raise ValueError(f'Python/native coordinate disagreement: {key} {field}')
        if seen!=set(expected):
            raise ValueError('Incomplete native validation')
        report.update(prefab_sha512=PREFAB_SHA512,minecraft_jar_sha256=digest(mc),
            python_native_every_coordinate_agrees=True,case_count=len(seen),
            assets={row['id']:row['sha256'] for row in entries})
        args.output.parent.mkdir(parents=True,exist_ok=True)
        args.output.write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
        print(f'Python/native all-coordinate agreement: {len(seen)} cases; output {args.output.name}')
        return native.returncode


if __name__=='__main__':
    raise SystemExit(main())
