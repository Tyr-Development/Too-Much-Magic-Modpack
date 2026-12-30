#!/usr/bin/env python3
"""Read-only #1219 comparison for the selected TMM Gateways and pinned native tables."""
import argparse
from collections import Counter
import hashlib
import json
from pathlib import Path
import tomllib
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / 'kubejs/data'
CLIENT_SHA1 = '30c73b1c5da787909b2f73340419fdf13b9def88'
# Two Iron's subclasses pass a vanilla EntityType to super(). The Stand has
# its own type, no bundled table and no ordinary loot override in 3.16.4.
ALIASES = {'irons_spellbooks:catacombs_zombie': 'minecraft:zombie',
           'irons_spellbooks:magehunter_vindicator': 'minecraft:vindicator'}
STAND = 'irons_spellbooks:cursed_armor_stand'


def pinned(jars, slug):
    meta = tomllib.loads((ROOT / f'mods/{slug}.pw.toml').read_text())
    path = jars / meta['filename']
    pin = meta['download']
    if hashlib.new(pin['hash-format'], path.read_bytes()).hexdigest() != pin['hash']:
        raise ValueError(f'Wrong pinned artifact: {path}')
    return ZipFile(path)


def average(value):
    if isinstance(value, (int, float)):
        return value
    if value.get('type', 'minecraft:uniform') != 'minecraft:uniform':
        raise ValueError(value)
    return (value['min'] + value['max']) / 2


def probability(node, level, player):
    result = 1.0
    for condition in node.get('conditions', []):
        kind = condition['condition']
        if kind == 'minecraft:killed_by_player':
            result *= player
        elif kind == 'minecraft:random_chance':
            result *= condition['chance']
        elif kind == 'minecraft:random_chance_with_enchanted_bonus':
            scale = condition['enchanted_chance']
            if condition['enchantment'] != 'minecraft:looting' or scale['type'] != 'minecraft:linear':
                raise ValueError(condition)
            p = scale['base'] + (level - 1) * scale['per_level_above_first'] if level else condition['unenchanted_chance']
            result *= min(1, p)
        else:
            raise ValueError(condition)
    return result


def expected(table, read, level, player=True):
    """Means only, for the observed pools. Reject new mechanics needing review."""
    result = Counter()
    if table.get('functions'):
        raise ValueError('Unmodelled table functions')
    for pool in table['pools']:
        if pool.get('functions') or pool.get('bonus_rolls', 0):
            raise ValueError('Unmodelled pool functions or luck')
        trials = average(pool['rolls']) * probability(pool, level, player)
        entries = pool['entries']
        weights = sum(e.get('weight', 1) for e in entries)
        for entry in entries:
            if entry.get('quality') or (entry.get('conditions') and len(entries) > 1):
                raise ValueError('Conditional weights need joint normalization')
            rate = trials * entry.get('weight', 1) / weights * probability(entry, level, player)
            if entry['type'] == 'minecraft:loot_table' and not entry.get('functions'):
                for item, count in expected(read(entry['value']), read, level, player).items():
                    result[item] += rate * count
                continue
            if entry['type'] != 'minecraft:item':
                raise ValueError(entry)
            count = 1
            for fn in entry.get('functions', []):
                kind = fn['function']
                if kind in ('irons_spellbooks:randomize_spell', 'minecraft:furnace_smelt'):
                    continue  # Count attempts and combine raw/cooked forms.
                if fn.get('conditions') or 'limit' in fn:
                    raise ValueError(fn)
                if kind == 'minecraft:set_count' and not fn.get('add'):
                    count = average(fn['count'])
                elif kind == 'minecraft:enchanted_count_increase' and fn['enchantment'] == 'minecraft:looting':
                    # Symmetric uniform draws, integer endpoints, round(level * draw).
                    count += level * average(fn['count'])
                else:
                    raise ValueError(fn)
            result[entry['name']] += count * rate
    return result


def audit(gate, read, level, player=True):
    kills, final = Counter(), Counter()
    for wave in gate['waves']:
        if wave.get('rewards'):
            raise ValueError('New intermediate rewards require a separate comparison')
        overrides = [m['loot_table'] for m in wave.get('modifiers', []) if m['type'] == 'gateways:loot_table']
        if len(overrides) > 1:
            raise ValueError('Multiple death table overrides require review')
        for mob in wave['entities']:
            entity = ALIASES.get(mob['entity'], mob['entity'])
            table = entity.replace(':', ':entities/')
            if not overrides and entity == STAND:
                if read(table, optional=True) is not None:
                    raise ValueError('New Cursed Armor Stand table requires review')
                continue
            for item, amount in expected(read(overrides[0] if overrides else table), read, level, player).items():
                kills[item] += mob['count'] * amount
    for reward in gate['rewards']:
        kind = reward['type']
        if kind == 'gateways:stack':
            final[reward['stack']['id']] += reward['stack'].get('count', 1)
        elif kind == 'gateways:experience':
            final['XP'] += reward['experience']
        elif kind == 'gateways:summon':
            final['live ' + reward['entity']['entity']] += reward['entity']['count']
        elif kind in ('gateways:loot_table', 'gateways:entity_loot'):
            synthetic = kind == 'gateways:entity_loot'
            table = reward['entity'].replace(':', ':entities/') if synthetic else reward['loot_table']
            # EntityLootReward supplies a player context. Chest rolls have no kill.
            for item, count in expected(read(table), read, level if synthetic else 0, synthetic).items():
                final[item] += count * reward.get('rolls', 1)
        else:
            raise ValueError(reward)
    return kills, final


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--jars', required=True, type=Path, help='Directory of pinned provider JARs')
    parser.add_argument('--client', required=True, type=Path, help='Official Minecraft 1.21.1 client JAR')
    args = parser.parse_args()
    if hashlib.sha1(args.client.read_bytes()).hexdigest() != CLIENT_SHA1:
        raise ValueError('Expected the official 1.21.1 client')
    archives = {'minecraft': ZipFile(args.client), 'irons_spellbooks': pinned(args.jars, 'irons-spells-n-spellbooks'),
                'ars_nouveau': pinned(args.jars, 'ars-nouveau'), 'gateways': pinned(args.jars, 'gateways-to-eternity')}

    def read(key, optional=False):
        domain, name = key.split(':')
        path = f'{domain}/loot_table/{name}.json'
        if (DATA / path).is_file():
            return json.loads((DATA / path).read_text())
        archive = archives[domain]
        if optional and f'data/{path}' not in archive.namelist():
            return None
        return json.loads(archive.read(f'data/{path}'))

    for path in sorted(DATA.glob('*/gateways/**/*.json')):
        domain, _, *name = path.relative_to(DATA).with_suffix('').parts
        key = domain + ':' + '/'.join(name)
        gate = json.loads(path.read_text())
        rows = {}
        for label, level, player in [('L0', 0, True), ('L3', 3, True), ('L8', 8, True), ('uncredited', 0, False)]:
            kills, final = audit(gate, read, level, player)
            rows[label] = {'kills': dict(kills), 'completion': dict(final)}
        print(json.dumps({'id': key, 'means': rows}, sort_keys=True))


if __name__ == '__main__':
    main()
