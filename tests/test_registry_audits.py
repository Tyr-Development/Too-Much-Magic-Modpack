import importlib.util
import json
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch

ROOT=Path(__file__).resolve().parents[1]
def module(name,path):
    spec=importlib.util.spec_from_file_location(name,path);value=importlib.util.module_from_spec(spec);spec.loader.exec_module(value);return value
idx=module('audit_index',ROOT/'scripts/registry_index.py')
audit=module('audit',ROOT/'scripts/registry_audits.py')

class AuditTest(unittest.TestCase):
    def test_material_names_do_not_approve_and_hash_changes_invalidate_rules(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp);db=root/'test.sqlite';w=idx.Warehouse(db)
            w.db.execute('INSERT INTO artifacts VALUES(?,?,?,?)',('Aquaculture-1.21.1-2.7.22.jar','changed','[]','jar'))
            w.resource('test','assets/test/lang/en_us.json',b'{"item.test.gold_colored_food":"Gold Snack"}')
            w.resource('test','data/test/loot_table/fishing.json',b'{"pools":[{"entries":[{"weight":10,"quality":-2},{"weight":5,"quality":2}],"bonus_rolls":0.5}]}')
            source=w.source('runtime-fixture','capture.json',b'{}','runtime')
            w.entry('item','test:gold_colored_food',source,'runtime',{'durability':0})
            w.entry('item','test:ordinary_implement',source,'runtime',{'durability':32,'tier':{'status':'observed','value':{'name':'GOLD','vanilla_gold':{'status':'observed','value':True}}}})
            w.entry('item','test:painted_staff',source,'runtime',{'durability':32,'tier':{'status':'observed','value':{'name':'GOLD','vanilla_gold':{'status':'unknown','reason':'unsupported'}}}})
            w.db.commit();w.db.close()
            with patch.object(sys,'argv',['registry_audits','--database',str(db),'--output',str(root/'out'),'--mods',str(root)]):audit.main()
            equip=json.loads((root/'out/equipment-candidates.json').read_text())
            self.assertEqual(equip['candidates'][0]['classification'],'rejected_not_damageable_default')
            self.assertFalse(equip['candidates'][0]['repair_eligible'])
            self.assertTrue(equip['stale_evidence_rules'])
            by_id={r['id']:r for r in equip['candidates']}
            self.assertEqual(by_id['test:ordinary_implement']['classification'],'native_gold_tier_candidate')
            self.assertIsNone(by_id['test:ordinary_implement']['proposed_repair_inclusion'])
            self.assertEqual(by_id['test:painted_staff']['classification'],'unknown_material_damageable')
            luck=json.loads((root/'out/luck-witnesses.json').read_text())
            self.assertEqual(luck['providers'][0]['classification'],'unknown')
            witnesses=luck['loot_formulas'][0]['witnesses']
            self.assertEqual(witnesses[0]['extra_rolls_at_0_5_20'],{'0':0,'5':2,'20':10})
            self.assertEqual(witnesses[1]['weights_at_0_5_20'],{'0':10,'5':0,'20':0})
            self.assertEqual(witnesses[2]['weights_at_0_5_20'],{'0':5,'5':15,'20':45})
if __name__=='__main__':unittest.main()
