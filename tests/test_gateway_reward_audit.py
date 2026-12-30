import json
import math
import unittest
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / 'scripts'))
from audit_gateway_rewards import DATA, audit, expected


def read(key):
    domain, path = key.split(':')
    return json.loads((DATA / domain / 'loot_table' / (path + '.json')).read_text())


class GatewayRewardAuditTests(unittest.TestCase):
    def test_player_condition_looting_and_nested_tables(self):
        rare = {'rolls': 1, 'conditions': [
            {'condition': 'minecraft:killed_by_player'},
            {'condition': 'minecraft:random_chance_with_enchanted_bonus',
             'enchantment': 'minecraft:looting', 'unenchanted_chance': 0.125,
             'enchanted_chance': {'type': 'minecraft:linear', 'base': 0.15, 'per_level_above_first': 0.05}}
        ], 'entries': [{'type': 'minecraft:item', 'name': 'scrap'}]}
        table = {'pools': [{'rolls': {'min': 1, 'max': 3}, 'entries': [
            {'type': 'minecraft:loot_table', 'value': 'test:nested'}]}]}
        for level, mean in [(0, .25), (3, .5), (8, 1), (25, 2)]:
            with self.subTest(level=level):
                self.assertAlmostEqual(expected(table, lambda _: {'pools': [rare]}, level)['scrap'], mean)
        self.assertEqual(expected({'pools': [rare]}, read, 0, player=False)['scrap'], 0)
        rare['conditions'].append({'condition': 'unknown:condition'})
        with self.assertRaises(ValueError):
            expected({'pools': [rare]}, read, 3)

    def test_catalog_and_caster_completion(self):
        gates = {p.stem: json.loads(p.read_text()) for p in DATA.glob('*/gateways/**/*.json')}
        required = json.loads((ROOT / 'manifest/gateway_required_mobs.json').read_text())
        paths = {f"mob_{t['family']}_{t['entity'].split(':')[1]}" for t in required['targets']}
        self.assertEqual(set(gates), paths | {'caerbannog', 'chaos_bunny'})
        bundles = 0
        for name, gate in gates.items():
            self.assertFalse(any(w.get('rewards') for w in gate['waves']), name)
            self.assertFalse(gate['failures'], name)
            if not any(r['type'] == 'gateways:loot_table' for r in gate['rewards']):
                continue
            bundles += 1
            final_only = dict(gate, waves=[])
            final = audit(final_only, read, 0)[1]
            self.assertEqual(final, audit(final_only, read, 8)[1])
            self.assertEqual(final['irons_spellbooks:blank_rune'], 3)
            self.assertEqual(final['irons_spellbooks:scroll'], 3)
            self.assertTrue(math.isclose(sum(v for k, v in final.items() if k.endswith('_ink')), 20))
            self.assertAlmostEqual(final['irons_spellbooks:legendary_ink'], .2)
        self.assertEqual(bundles, 6)
        chaos = gates['chaos_bunny']
        self.assertEqual([w['entities'][0]['count'] for w in chaos['waves']], [5, 10, 20, 40, 80, 1])
        for wave in chaos['waves']:
            self.assertIn('tmm_caerbannog_chaos', wave['entities'][0]['nbt']['Tags'])
        kills, final = audit(chaos, read, 8)
        self.assertFalse(kills)
        self.assertEqual(final, {'kubejs:chaos_bunny_trophy': 1})
