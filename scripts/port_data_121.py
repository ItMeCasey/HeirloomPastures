#!/usr/bin/env python3
"""Writes the 1.21.1 data and item models from the 26.1 ones: ingredients are objects there, and each item has a models/item file."""
import json
import pathlib
import shutil

ROOT = pathlib.Path(__file__).resolve().parent.parent
# the shared data is in the 26.x shape too, so the 1.x builds leave common's data out and take this copy
SOURCES = (ROOT / 'common/src/main/resources/data', ROOT / 'version-26.1.2/src/main/resources/data')
OUT = ROOT / 'version-1.21.1/src/main/resources'
ASSETS = ROOT / 'common/src/main/resources/assets/heirloompastures'


def ingredient(value):
    if isinstance(value, list):
        return [ingredient(v) for v in value]
    if isinstance(value, str):
        value = 'minecraft:chain' if value == 'minecraft:iron_chain' else value
        return {'tag': value[1:]} if value.startswith('#') else {'item': value}
    return value


def recipe(data):
    for key in ('ingredient', 'container', 'first', 'second'):
        if key in data:
            data[key] = ingredient(data[key])
    if 'ingredients' in data:
        data['ingredients'] = [ingredient(v) for v in data['ingredients']]
    if 'key' in data:
        data['key'] = {k: ingredient(v) for k, v in data['key'].items()}
    return data


def loot(value):
    """Later versions name a condition or function by "type" and allow one without a list; here the old names are read, and
    anything else is silently ignored."""
    if isinstance(value, list):
        return [loot(v) for v in value]
    if not isinstance(value, dict):
        return value
    out = {}
    for key, inner in value.items():
        if key in ('modifier', 'condition'):
            name = 'function' if key == 'modifier' else 'condition'
            out[name + 's'] = [part(v, name) for v in (inner if isinstance(inner, list) else [inner])]
        else:
            out[key] = loot(inner)
    return out


def part(value, name):
    """One condition or function."""
    out = loot(value)
    out[name] = out.pop('type')
    if 'predicate' in out:
        out['predicate'] = {k.removeprefix('minecraft:'): v for k, v in out['predicate'].items()}
    return out


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=1) + '\n', encoding='utf-8', newline='\n')


def main():
    shutil.rmtree(OUT, ignore_errors=True)
    for base, source in ((base, f) for base in SOURCES for f in base.rglob('*.json')):
        name = source.relative_to(base)
        # trades are code on this version
        if 'villager_trade' in name.parts:
            continue
        data = json.loads(source.read_text(encoding='utf-8'))
        if 'recipe' in name.parts:
            data = recipe(data)
        elif 'loot_table' in name.parts:
            data = loot(data)
        elif 'tags' in name.parts:
            # one name this version does not know drops the whole tag
            data['values'] = [v for v in data['values'] if v != 'minecraft:wildflowers']
        write(OUT / 'data' / name, data)
    # NeoForge and Forge here read the list of global loot modifiers from a file; later versions find them
    names = sorted('heirloompastures:' + f.stem for f in (OUT / 'data/heirloompastures/loot_modifiers').glob('*.json'))
    write(OUT / 'data/neoforge/loot_modifiers/global_loot_modifiers.json', {'replace': False, 'entries': names})
    for item in (ASSETS / 'items').glob('*.json'):
        if item.stem == 'animal_crate':
            continue
        model = json.loads(item.read_text(encoding='utf-8'))['model']['model']
        if model != 'heirloompastures:item/' + item.stem:
            write(OUT / 'assets/heirloompastures/models/item' / item.name, {'parent': model})
    # later versions let an animal say this itself
    write(OUT / 'data/minecraft/tags/entity_type/can_breathe_under_water.json',
          {'replace': False, 'values': ['heirloompastures:crayfish']})
    crate(OUT / 'assets/heirloompastures/models/item')


def crate(models):
    """A filled crate has model data 1, drawn by code, which draws model data 2 for the posts around the animal."""
    def view(rotation, translation, scale):
        return {'rotation': rotation, 'translation': translation, 'scale': [scale] * 3}

    # the item positions of a block
    display = {'gui': view([30, 225, 0], [0, 0, 0], 0.625), 'ground': view([0, 0, 0], [0, 3, 0], 0.25),
               'fixed': view([0, 0, 0], [0, 0, 0], 0.5), 'thirdperson_righthand': view([75, 45, 0], [0, 2.5, 0], 0.375),
               'firstperson_righthand': view([0, 45, 0], [0, 0, 0], 0.4), 'firstperson_lefthand': view([0, 225, 0], [0, 0, 0], 0.4)}
    write(models / 'animal_crate.json', {'parent': 'heirloompastures:block/animal_crate', 'overrides': [
        {'predicate': {'custom_model_data': 1}, 'model': 'heirloompastures:item/animal_crate_live'},
        {'predicate': {'custom_model_data': 2}, 'model': 'heirloompastures:block/animal_crate_filled'}]})
    write(models / 'animal_crate_live.json', {'parent': 'builtin/entity', 'gui_light': 'side', 'display': display,
                                             'textures': {'particle': 'minecraft:block/oak_planks'}})


if __name__ == '__main__':
    main()
