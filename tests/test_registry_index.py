import argparse
import importlib.util
import io
import json
from pathlib import Path
import tempfile
import unittest
import zipfile
import zlib

SPEC=importlib.util.spec_from_file_location('registry_index',Path(__file__).resolve().parents[1]/'scripts/registry_index.py')
idx=importlib.util.module_from_spec(SPEC);SPEC.loader.exec_module(idx)

class RegistryIndexTest(unittest.TestCase):
    def setUp(self):
        self.temp=tempfile.TemporaryDirectory();self.root=Path(self.temp.name);self.connections=[]
    def tearDown(self):
        for db in self.connections:db.close()
        self.temp.cleanup()
    def warehouse(self,name):
        w=idx.Warehouse(self.root/name);self.connections.append(w.db);return w
    def test_lossless_layers_tags_and_capabilities(self):
        w=self.warehouse('raw.sqlite')
        raw=b'{ "values": ["test:a", {"id":"#test:sub","required":false}] }\n'
        w.resource('base','data/test/tags/item/tools.json',raw)
        w.resource('override','data/test/tags/item/tools.json',b'{"replace":true,"values":[]}')
        self.assertEqual(w.db.execute('SELECT count(*) FROM entries').fetchone()[0],2)
        recovered=zlib.decompress(w.db.execute('SELECT zlib FROM blobs WHERE sha256=?',(idx.digest(raw),)).fetchone()[0])
        self.assertEqual(recovered,raw)
        self.assertEqual(w.db.execute('SELECT member,is_tag,required FROM tag_members ORDER BY member').fetchall(),[('test:a',0,1),('test:sub',1,0)])
        sid=w.source('capture','sample.json',b'{}','runtime')
        w.entry('item','test:gold_color',sid,'runtime',{'food':False,'durability':0})
        self.assertEqual(w.db.execute("SELECT count(*) FROM capabilities WHERE capability IN ('food','damageable')").fetchone()[0],0)
    def test_capture_rejects_wrong_build_and_retains_unknown(self):
        w=self.warehouse('capture.sqlite');p=self.root/'capture.json'
        p.write_text(json.dumps({'schema':'tmm-registry-capture/1','build_sha':'a'*40,'entries':[{'registry':'item','id':'test:a','value':{'tier':{'status':'unknown','reason':'unsupported'}}}]}))
        with self.assertRaises(ValueError):w.capture(p,'b'*40)
        self.assertEqual(w.db.execute('SELECT count(*) FROM sources').fetchone()[0],0)
        w.capture(p,'a'*40)
        self.assertIn('unknown',w.db.execute('SELECT payload_json FROM entries').fetchone()[0])
    def test_nested_archive_provenance(self):
        def jar(files):
            out=io.BytesIO()
            with zipfile.ZipFile(out,'w') as z:
                for key,value in files.items():z.writestr(key,value)
            return out.getvalue()
        w=self.warehouse('nested.sqlite');nested=jar({'data/test/recipe/a.json':'{"type":"test:craft"}'})
        outer=jar({'META-INF/jars/child.jar':nested,'META-INF/neoforge.mods.toml':'[[mods]]\nmodId="test"\nversion="1.2"'})
        w.archive(outer,'parent.jar')
        self.assertEqual(w.db.execute('SELECT artifact FROM sources WHERE path LIKE "%recipe%"').fetchone()[0],'parent.jar!META-INF/jars/child.jar')
        self.assertEqual(w.db.execute('SELECT mod_id,declared_version FROM mods').fetchall(),[('test','1.2')])
    def test_streamed_capture_shards_and_path_guard(self):
        w=self.warehouse('stream.sqlite');part=self.root/'part.json'
        part.write_text(json.dumps([{'registry':'recipe','id':'_magic_scroll:','value':{'type':'observed'}}]))
        manifest={'schema':'tmm-registry-capture/2','build_sha':'a'*40,'total_entries':1,'shards':[{'file':'part.json','entries':1}]}
        path=self.root/'manifest.json';path.write_text(json.dumps(manifest));w.capture(path,'a'*40)
        self.assertEqual(w.db.execute('SELECT registry_id FROM entries').fetchone()[0],'_magic_scroll:')
        manifest['shards'][0]['file']='../escape.json';path.write_text(json.dumps(manifest))
        with self.assertRaisesRegex(ValueError,'escapes'):w.capture(path,'a'*40)
    def test_runtime_diff_ignores_shard_locations_and_native_json_key_order(self):
        for name,source,text in [('old.sqlite','one.json','{"a":1,"b":9223372036854775807}'),
                                 ('new.sqlite','shards/two.json','{ "b":9223372036854775807, "a":1 }')]:
            w=self.warehouse(name);sid=w.source('capture',source,b'{}','runtime')
            w.entry('item','test:a',sid,'runtime',{'native_value':{'status':'observed','value':{'a':1},'raw_json':text}})
            w.db.commit();w.db.close()
        idx.compare(argparse.Namespace(before=self.root/'old.sqlite',after=self.root/'new.sqlite',output=self.root/'comparison.json'))
        d=json.loads((self.root/'comparison.json').read_text())
        self.assertEqual([d[k] for k in ('added','removed','changed')],[[],[],[]])
        a={'status':'observed','value':{},'raw_json':'{"n":9223372036854775807}'}
        b={'status':'observed','value':{},'raw_json':'{"n":9223372036854775806}'}
        self.assertNotEqual(idx.semantic_hash(a,'runtime'),idx.semantic_hash(b,'runtime'))
    def test_research_shards_are_bounded_lossless_and_confined(self):
        rows=[{'id':'test:'+str(i),'value':'text'*20} for i in range(20)]
        parts=idx.write_json_shards(self.root,'research/test',rows,max_rows=3,max_bytes=400)
        recovered=[]
        for part in parts:
            raw=(self.root/part['path']).read_bytes()
            self.assertLessEqual(len(raw),400);self.assertLessEqual(part['entries'],3)
            self.assertEqual(idx.digest(raw),part['sha256']);recovered.extend(json.loads(raw))
        self.assertEqual(recovered,rows)
        with self.assertRaisesRegex(ValueError,'escapes'):idx.write_json_shards(self.root,'../escape',[{'id':'test:a'}])
    def test_deterministic_shards_and_semantic_diff(self):
        for file,values in [('a.sqlite',{'same':1,'changed':2,'removed':3}),('b.sqlite',{'same':1,'changed':8,'added':4})]:
            w=self.warehouse(file)
            for key,value in values.items():w.resource('mod-'+file,'data/test/recipe/'+key+'.json',json.dumps({'value':value,'large':'x'*300}).encode())
            w.db.commit();w.db.close()
        for name in ('x','y'):idx.export(argparse.Namespace(database=self.root/'a.sqlite',output=self.root/name,max_bytes=256,max_rows=2))
        self.assertEqual((self.root/'x/manifest.json').read_bytes(),(self.root/'y/manifest.json').read_bytes())
        for p in (self.root/'x').rglob('*.json'):
            if p.name!='manifest.json':self.assertLessEqual(p.stat().st_size,256)
        idx.compare(argparse.Namespace(before=self.root/'a.sqlite',after=self.root/'b.sqlite',output=self.root/'diff.json'))
        d=json.loads((self.root/'diff.json').read_text())
        self.assertEqual([len(d[k]) for k in ('added','removed','changed')],[1,1,1])

if __name__=='__main__':unittest.main()
