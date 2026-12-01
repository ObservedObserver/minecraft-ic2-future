#!/usr/bin/env python3
"""Build the committed stage resources for vanilla and garden crop additions."""
import argparse
import copy
import json
from pathlib import Path

from crop_garden_models import LABELS, MAX_AGE, atlas_png, stage_model

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'mods/ic2/src/main/resources'
# ID, maximum age, texture, English label, Chinese label.
CROPS = [
    ('poplar_sapling', 4, 'poplar_sapling', 'Poplar Sapling', '杨树树苗'),
    ('mangrove_propagule', 4, 'mangrove_propagule', 'Mangrove Propagule', '红树胎生苗'),
    ('azalea', 4, 'azalea_plant', 'Azalea', '杜鹃丛'),
    ('flowering_azalea', 4, 'flowering_azalea_side', 'Flowering Azalea', '盛开的杜鹃丛'),
    ('bamboo', 3, 'bamboo_stage0', 'Bamboo', '竹子'),
    ('sweet_berries', 3, 'sweet_berry_bush_stage3', 'Sweet Berries', '甜浆果'),
    ('glow_berries', 3, 'cave_vines_lit', 'Glow Berries', '发光浆果'),
    ('crimson_fungus', 4, 'crimson_fungus', 'Crimson Fungus', '绯红菌'),
    ('warped_fungus', 4, 'warped_fungus', 'Warped Fungus', '诡异菌'),
    ('open_eyeblossom', 3, 'open_eyeblossom', 'Open Eyeblossom', '张开的眼眸花'),
    ('closed_eyeblossom', 3, 'closed_eyeblossom', 'Closed Eyeblossom', '闭合的眼眸花'),
    ('golden_dandelion', 3, 'golden_dandelion', 'Golden Dandelion', '金蒲公英'),
    ('sunflower', 3, 'sunflower_front', 'Sunflower', '向日葵'),
    ('lilac', 3, 'lilac_top', 'Lilac', '丁香'),
    ('peony', 3, 'peony_top', 'Peony', '牡丹'),
    ('rose_bush', 3, 'rose_bush_top', 'Rose Bush', '玫瑰丛'),
    ('pink_petals', 3, 'pink_petals', 'Pink Petals', '粉红色花簇'),
    ('wildflowers', 3, 'wildflowers', 'Wildflowers', '野花簇'),
    ('cactus_flower', 3, 'cactus_flower', 'Cactus Flower', '仙人掌花'),
]


def outputs():
    result = {}
    template = json.loads((RES / 'assets/ic2/models/block/crop/pale_oak_sapling_0.json').read_text())
    empty_loot = json.loads((RES / 'data/ic2/loot_table/blocks/pale_oak_sapling_crop.json').read_text())
    legacy_states_path = RES / 'assets/ic2/blockstates/crop.json'
    legacy_states = json.loads(legacy_states_path.read_text())
    axe_path = RES / 'data/minecraft/tags/block/mineable/axe.json'
    axe = json.loads(axe_path.read_text())
    soil_path = RES / 'data/minecraft/tags/block/maintains_farmland.json'
    soil = json.loads(soil_path.read_text())
    languages = {lang: json.loads((RES / f'assets/ic2/lang/{lang}.json').read_text())
                 for lang in ['en_us', 'zh_cn']}
    garden = [(name, MAX_AGE.get(name, 3), None, *label) for name, label in LABELS.items()]
    result[RES / 'assets/ic2/textures/block/crop/garden_materials.png'] = atlas_png()
    for name, maximum, texture, en, zh in CROPS + garden:
        variants = {}
        for age in range(maximum + 1):
            model_ref = f'ic2:block/crop/{name}_{age}'
            variants[f'age={age}'] = {'model': model_ref}
            legacy_states['variants'][f'crop_type={name},age={age}'] = {'model': model_ref}
            model = copy.deepcopy(template)
            height = round(6 + 8 * age / maximum, 3)
            half_width = round(3 + 4 * age / maximum, 3)
            # Low flower clusters stay flat, expanding within the crop square as they grow.
            if name in LABELS:
                model = stage_model(name, age)
            elif name in ['pink_petals', 'wildflowers']:
                model = {'render_type': 'cutout_mipped',
                         'textures': {'particle': f'minecraft:block/{texture}',
                                      'flowerbed': f'minecraft:block/{texture}'},
                         'elements': [{'from': [8-half_width, 1, 8-half_width],
                                       'to': [8+half_width, 1, 8+half_width],
                                       'shade': False,
                                       'faces': {face: {'uv': [0, 0, 16, 16],
                                                        'texture': '#flowerbed'}
                                                 for face in ['up', 'down']}}]}
            else:
                model['textures']['cross'] = f'minecraft:block/{texture}'
                for element in model['elements']:
                    element['from'] = [8-half_width, 0, 8] if element['from'][2] == 8 else [8, 0, 8-half_width]
                    element['to'] = [8+half_width, height, 8] if element['to'][2] == 8 else [8, height, 8+half_width]
                if name == 'sweet_berries':
                    model['textures']['cross'] = f'minecraft:block/sweet_berry_bush_stage{age}'
                elif name == 'glow_berries' and age < maximum:
                    model['textures']['cross'] = 'minecraft:block/cave_vines'
            result[RES / f'assets/ic2/models/block/crop/{name}_{age}.json'] = model
        result[RES / f'assets/ic2/blockstates/{name}_crop.json'] = {'variants': variants}
        result[RES / f'data/ic2/loot_table/blocks/{name}_crop.json'] = empty_loot
        if f'ic2:{name}_crop' not in axe['values']:
            axe['values'].append(f'ic2:{name}_crop')
        if f'ic2:{name}_crop' not in soil['values']:
            soil['values'].append(f'ic2:{name}_crop')
        for lang, label in [('en_us', en), ('zh_cn', zh)]:
            languages[lang][f'ic2.crop.{name}'] = label
            languages[lang][f'block.ic2.{name}_crop'] = label
    result[legacy_states_path] = legacy_states
    result[axe_path] = axe
    result[soil_path] = soil
    for lang, data in languages.items():
        result[RES / f'assets/ic2/lang/{lang}.json'] = data
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('command', choices=['build', 'check'])
    args = parser.parse_args()
    generated = outputs()
    for path, data in generated.items():
        if args.command == 'build':
            path.parent.mkdir(parents=True, exist_ok=True)
            if isinstance(data, bytes):
                path.write_bytes(data)
            else:
                path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + '\n')
        elif not path.exists() or (path.read_bytes() if isinstance(data, bytes) else json.loads(path.read_text())) != data:
            raise SystemExit(f'Stage resources are out of date: {path.relative_to(ROOT)}')
    print(f'{args.command}: {len(CROPS) + len(LABELS)} crops, {len(generated)} resource files')


if __name__ == '__main__':
    main()
