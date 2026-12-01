"""Garden crop stage models for the 26.3 crop rack. Coordinates are in model pixels."""

import struct
import zlib

# Original 4x4 swatches in a 16px atlas. Variation within each swatch is intentionally
# subtle so one pixel-wide stalks and narrow cap edges remain legible when mipmapped.
SWATCHES = {
    'bark': '785443',
    'grain': 'bc9867',
    'russet': 'ac5430',
    'amber': 'e49a4a',
    'gill': 'efd8aa',
    'wine': '694a72',
    'mauve': 'ac7ba3',
    'bud': 'ebd5d5',
    'stem': '576741',
    'blade': '87a551',
    'node': 'bec777',
    'fiber': 'ecdca9',
    'ink': '4a3838',
    'gold': 'ffca57',
    'teal': '387e76',
    'pearl': 'c6efab',
}
ATLAS = 'ic2:block/crop/garden_materials'

# Species, localization. Ordinary crop cards use the same IDs as their planting items.
LABELS = {
    'shelf_mushroom': ('Shelf Mushroom', '层孔菇'),
    'red_shrub': ('Red Shrub', '红灌木'),
    'bush': ('Bush', '灌木丛'),
    'firefly_bush': ('Firefly Bush', '萤火虫灌木丛'),
    'chorus_flower': ('Chorus Flower', '紫颂花'),
    'vine': ('Vines', '藤蔓'),
    'weeping_vines': ('Weeping Vines', '垂泪藤'),
    'twisting_vines': ('Twisting Vines', '缠怨藤'),
    'glow_lichen': ('Glow Lichen', '发光地衣'),
    'spore_blossom': ('Spore Blossom', '孢子花'),
    'lily_pad': ('Lily Pad', '睡莲'),
    'kelp': ('Kelp', '海带'),
    'seagrass': ('Seagrass', '海草'),
    'sea_pickle': ('Sea Pickle', '海泡菜'),
    'small_dripleaf': ('Small Dripleaf', '小型垂滴叶'),
    'big_dripleaf': ('Big Dripleaf', '大型垂滴叶'),
    'moss_block': ('Moss Block', '苔藓块'),
    'pale_moss_block': ('Pale Moss Block', '苍白苔藓块'),
    'moss_carpet': ('Moss Carpet', '覆地苔藓'),
    'pale_moss_carpet': ('Pale Moss Carpet', '苍白覆地苔藓'),
    'pale_hanging_moss': ('Pale Hanging Moss', '苍白垂须'),
    'hanging_roots': ('Hanging Roots', '垂根'),
    'crimson_roots': ('Crimson Roots', '绯红菌索'),
    'warped_roots': ('Warped Roots', '诡异菌索'),
    'nether_sprouts': ('Nether Sprouts', '下界苗'),
    'short_grass': ('Short Grass', '矮草丛'),
    'tall_grass': ('Tall Grass', '高草丛'),
    'fern': ('Fern', '蕨'),
    'large_fern': ('Large Fern', '大型蕨'),
    'short_dry_grass': ('Short Dry Grass', '矮枯草丛'),
    'tall_dry_grass': ('Tall Dry Grass', '高枯草丛'),
    'dead_bush': ('Dead Bush', '枯萎的灌木'),
    'leaf_litter': ('Leaf Collector', '集叶床'),
    'layered_shelf_mushroom': ('Tiered Shelf Mushroom', '叠伞菇'),
    'fiber_bamboo': ('Fiber Bamboo', '纤维竹'),
    'shroomlight_fungus': ('Lanterncap', '菌光菇'),
    'tidal_lantern_algae': ('Tidal Lantern Algae', '潮灯藻'),
    'bell_chorus': ('Bell Chorus', '垂铃紫颂'),
    'autumn_carpet_bush': ('Autumn Carpet Bush', '秋毯灌丛'),
}
for family, color in [
    ('tube', '管'),
    ('brain', '脑纹'),
    ('bubble', '气泡'),
    ('fire', '火'),
    ('horn', '鹿角'),
]:
    for suffix, ending in [('coral', '珊瑚'), ('coral_fan', '珊瑚扇'), ('coral_block', '珊瑚块')]:
        ident = f'{family}_{suffix}'
        LABELS[ident] = (ident.replace('_', ' ').title(), color + ending)

MAX_AGE = {'chorus_flower': 4, 'autumn_carpet_bush': 4, 'bell_chorus': 5}


def atlas_png():
    def chunk(tag, data):
        return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data))

    pixels = bytearray()
    colors = [bytes.fromhex(c) for c in SWATCHES.values()]
    pattern = [-6, 0, 4, -3, 2, -5, 1, 5, 0, 3, -4, 0, 4, -2, 0, -6]
    for y in range(16):
        pixels.append(0)
        for x in range(16):
            rgb = colors[(y // 4) * 4 + x // 4]
            offset = pattern[(y % 4) * 4 + x % 4]
            pixels.extend(max(0, min(255, c + offset)) for c in rgb)
    return (
        b'\x89PNG\r\n\x1a\n'
        + chunk(b'IHDR', struct.pack('>IIBBBBB', 16, 16, 8, 2, 0, 0, 0))
        + chunk(b'IDAT', zlib.compress(bytes(pixels), 9))
        + chunk(b'IEND', b'')
    )


class Plant:
    def __init__(self):
        self.textures = {}
        self.elements = []

    def surface(self, material):
        if material in SWATCHES:
            i = list(SWATCHES).index(material)
            u, v = i % 4 * 4, i // 4 * 4
            self.textures['material'] = ATLAS
            return {'texture': '#material', 'uv': [u, v, u + 4, v + 4]}
        self.textures[material] = 'minecraft:block/' + material
        return {'texture': '#' + material, 'uv': [0, 0, 16, 16]}

    def box(self, x, y, z, w, h, d, material, glow=0):
        """A box centred horizontally at x/z, with its foot on y."""
        face = self.surface(material)
        element = {
            'from': [round(x - w / 2, 3), y, round(z - d / 2, 3)],
            'to': [round(x + w / 2, 3), round(y + h, 3), round(z + d / 2, 3)],
            'faces': {side: face for side in ('up', 'down', 'east', 'west', 'north', 'south')},
        }
        if glow:
            element['light_emission'] = glow
        self.elements.append(element)

    def cross(self, x, y, z, w, h, texture, glow=0):
        face = self.surface(texture)
        for side in ('x', 'z'):
            along_x = side == 'x'
            self.elements.append(
                {
                    'from': [x - w / 2 if along_x else x, y, z if along_x else z - w / 2],
                    'to': [x + w / 2 if along_x else x, y + h, z if along_x else z + w / 2],
                    'rotation': {'axis': 'y', 'angle': 45, 'origin': [x, y, z]},
                    'shade': False,
                    'light_emission': glow,
                    'faces': {s: face for s in (('north', 'south') if along_x else ('west', 'east'))},
                }
            )

    def rack(self):
        for x in (3.5, 12.5):
            self.box(x, 0, 8, 1, 12, 1, 'bark')
        self.box(8, 10.75, 8, 11, 1, 1, 'grain')

    def model(self):
        return {
            'parent': 'minecraft:block/block',
            'render_type': 'cutout_mipped',
            'textures': dict(self.textures, particle=next(iter(self.textures.values()))),
            'elements': self.elements,
        }


def chorus(p, age, bells):
    p.box(8, 0, 8, 2.5, 2 + 1.65 * age, 2.5, 'wine')
    p.box(8, 1 + 1.65 * age, 8, 3, 1, 3, 'mauve')
    arms = [(8, 8), (4, 8), (11, 10)]
    if age > 0:
        p.box(6, 1.5 + age, 8, 4.5, 2, 2, 'wine')
    if age >= 2:
        p.box(10, 3 + age, 9, 4, 2, 3, 'mauve')
    maximum = 5 if bells else 4
    for i, (x, z) in enumerate(arms[: min(age + 1, 3)]):
        y = 2 + age + (2 if i == 0 else 0)
        p.box(x, y - 1, z, 1.8, 2.5, 1.8, 'mauve')
        if age == 0:
            continue
        if bells and age >= 3:
            p.box(x + 0.8, y + 1, z, 3, 1, 1.4, 'mauve')
            p.box(x + 2, y - 1, z, 0.8, 2.3, 0.8, 'bud')
        bx = x + 2 if bells and age >= 3 else x
        by = y - 2.8 if bells and age >= 3 else y + 1.5
        if age == maximum:
            if bells or i == 0:
                p.box(bx, by, z, 3.3, 2.4, 3.3, 'mauve')
                p.box(bx, by - 0.7, z, 2.2, 0.8, 2.2, 'bud')
                p.box(bx - 0.65, by + 1.5, z - 1.6, 1, 0.8, 0.5, 'bud')
        elif age >= 2:
            p.box(bx, by, z, 2.2, 1.7, 2.2, 'bud')


def mushroom(p, age, name):
    glow = name == 'shroomlight_fungus'
    single = name == 'shelf_mushroom'
    p.box(8, 0, 8, 3, 3 + age * 2, 3, 'bark' if not glow else 'grain')
    tiers = [(8, 8, 3 + age * 2, 3 + 1.6 * age)]
    if name == 'layered_shelf_mushroom' and age >= 2:
        tiers.append((5.5, 9, age, 4.5 if age == 2 else 7))
    for x, z, y, w in tiers:
        p.box(x, y, z, w - 1, 1, w - 1, 'gill')
        p.box(x, y + 0.85, z, w, 1.4, w - 0.6, 'grain' if single else ('ink' if glow else 'amber'))
        p.box(x, y + 1.9, z, w - 1.8, 0.9, w - 2, 'bark' if single or glow else 'russet')
        if glow and age == 3:
            for dx, dz in [(-2, 0), (1, -1.5), (0.5, 2)]:
                p.box(x + dx, y + 2.81, z + dz, 1.3, 0.2, 1, 'gold', 15)


def lantern(p, age):
    for i, (x, z) in enumerate([(7, 8), (10, 9), (5, 6)]):
        if i > age:
            break
        h = max(2, 3 + age * 2 - i * 1.5)
        p.box(x, 0, z, 1.5, h, 1.5, 'teal')
        p.box(x - 1, h * 0.4, z, 2.5, 1.2, 1.7, 'blade')
        p.box(x, h, z, 2.75, 2, 2.75, 'node' if age < 3 else 'pearl')


def bamboo(p, age):
    for x, z, step in [(7, 7, 0), (10, 9, 2)]:
        if age < step:
            continue
        h = 3 + age * 3 - step
        p.box(x, 0, z, 1.9, h, 1.9, 'blade')
        for level in range(2, h, 3):
            p.box(x, level, z, 2.3, 0.8, 2.3, 'node')
        p.box(x - 1.3, h - 1, z, 3, 1, 1.3, 'stem')
        if age == 3:
            # Split culm skin curls away from the node, visible from either end of the row.
            for side in (-1, 1):
                p.box(x, h - 3, z + side * 1.2, 1.4, 2.5, 0.65, 'fiber')
                p.box(x - 0.45, h - 4, z + side * 1.75, 0.8, 1.8, 0.65, 'fiber')
            p.box(x + 1.1, h - 6, z, 0.7, 2.2, 0.7, 'fiber')


def litter(p, age):
    for x, z in [(5, 8), (8, 5), (10, 10), (5, 5), (11, 6), (7, 11)][: min(6, age + 2)]:
        p.box(x, 0.12, z, 2.5, 0.35, 1.7, 'russet' if x % 2 else 'amber')


def stage_model(name, age):
    p = Plant()
    w, h = 4 + 2.4 * age, 3 + 3 * age
    if name in ('bell_chorus', 'chorus_flower'):
        chorus(p, age, name == 'bell_chorus')
    elif name in ('shelf_mushroom', 'layered_shelf_mushroom', 'shroomlight_fungus'):
        mushroom(p, age, name)
    elif name == 'fiber_bamboo':
        bamboo(p, age)
    elif name == 'tidal_lantern_algae':
        lantern(p, age)
    elif name == 'autumn_carpet_bush':
        p.box(8, 0, 8, 1.5, 3 + age, 1.5, 'bark')
        if age < 4:
            p.cross(8, 2, 8, w, h, 'red_shrub' if age >= 2 else 'azalea_plant')
        else:
            p.cross(8, 1, 8, 8, 7, 'dead_bush')
            litter(p, age)
    elif name in (
        'leaf_litter',
        'moss_block',
        'pale_moss_block',
        'moss_carpet',
        'pale_moss_carpet',
    ) or name.endswith('_coral_block'):
        if name == 'leaf_litter':
            for x in (2.5, 13.5):
                p.box(x, 0, 8, 1, 1.3, 12, 'bark')
            for z in (2.5, 13.5):
                p.box(8, 0, z, 10, 1.3, 1, 'grain')
            litter(p, age)
        else:
            texture = name.replace('moss_carpet', 'moss_block')
            depth = (1 + 0.2 * age) if 'carpet' in name else 2 + 1.4 * age
            p.box(8, 0, 8, w, depth, w - 1, texture)
    elif name in ('lily_pad', 'big_dripleaf', 'small_dripleaf'):
        leaf_y = 0.5 if name == 'lily_pad' else h * 0.65
        p.box(8, 0, 8, 1.3, leaf_y, 1.3, 'stem')
        surface = 'blade' if name == 'lily_pad' else name + '_top'
        p.box(8, leaf_y, 8, w, 0.55, w * 0.54, surface)
        p.box(8, leaf_y + 0.03, 8 + w * 0.34, w * 0.65, 0.4, w * 0.25, surface)
        p.box(7, leaf_y + 0.02, 8 - w * 0.34, w * 0.48, 0.42, w * 0.25, surface)
    elif name in (
        'vine',
        'glow_lichen',
        'weeping_vines',
        'twisting_vines',
        'spore_blossom',
        'pale_hanging_moss',
        'hanging_roots',
    ):
        p.rack()
        if name == 'spore_blossom':
            p.box(8, 8.8, 8, 2, 2, 2, 'stem')
            for x, z in [(7, 8), (9, 8), (8, 7), (8, 9)]:
                p.box(
                    8 + (x - 8) * (1 + age * 0.6),
                    8 - age * 0.5,
                    8 + (z - 8) * (1 + age * 0.6),
                    2 + age * 0.6,
                    1.4,
                    2 + age * 0.6,
                    'mauve',
                )
            p.box(8, 7.5 - age * 0.5, 8, 2, 1, 2, 'amber')
        elif name in ('vine', 'glow_lichen'):
            for i in range(age + 1):
                x, z = 4 + i * 1.9, 7.3
                p.box(x, 7 - i, z, 0.8, 4 + i, 0.8, 'stem')
                p.box(x + 0.8, 8 - i, z, 2.5, 1.8, 0.9, 'teal' if name == 'glow_lichen' else 'blade')
        else:
            y = 0 if name == 'twisting_vines' else 10.8 - (2 + age * 2.5)
            p.cross(8, y, 8, 5 + age, 2 + age * 2.5, name)
    elif name == 'sea_pickle':
        for i, (x, z) in enumerate([(6, 8), (10, 7), (9, 10), (7, 5)][: age + 1]):
            ph = 3 + (i % 3) + age * 0.6
            p.box(x, 0, z, 2, ph, 2, 'stem')
            p.box(x, ph, z, 1, 0.75, 1, 'node')
    elif name == 'bush':
        # A single woody stem with progressively wider, low rounded leaf clusters.
        p.box(8, 0, 8, 1.4, 2 + age, 1.4, 'bark')
        for i, (x, z) in enumerate([(8, 8), (6, 7), (10, 8), (8, 10)][: age + 1]):
            side = 2 + age * 0.65
            p.box(x, 1.5 + age * 0.7 + i % 2, z, side, 1.6 + age * 0.35, side, 'stem')
            p.box(x, 2.9 + age + i % 2, z, side - 1, 0.9, side - 0.7, 'blade')
    elif name in ('fern', 'large_fern'):
        # Two ranks of paired pinnae distinguish the fronds from a grass tuft.
        height = 2.8 + age * (3.4 if name == 'large_fern' else 2)
        p.box(8, 0, 8, 0.9, height, 0.9, 'stem')
        for j in range(1, 3 + age):
            y = height * j / (3 + age)
            width = 1 + (3 + age - j) * 0.6
            for sign in (-1, 1):
                p.box(8 + sign * width * 0.55, y, 8, width + 0.3, 0.7, 1, 'blade')
                p.box(8 + sign * width, y + 0.6, 8, 0.9, 0.65, 0.9, 'node')
    elif name in ('short_grass', 'tall_grass'):
        height = 2 + age * (3.4 if name == 'tall_grass' else 2.1)
        for i, (x, z) in enumerate([(8, 8), (6, 7), (10, 9), (7, 10)][: age + 1]):
            h = height * (1 - i * 0.1)
            lean = (-1, -1, 1, 1)[i]
            p.box(x, 0, z, 1.2, h * 0.54, 0.9, 'stem')
            p.box(x + 0.55 * lean, h * 0.48, z, 1.1, h * 0.35, 0.8, 'blade')
            p.box(x + 1.15 * lean, h * 0.78, z, 0.7, h * 0.22, 0.7, 'blade')
    elif name.endswith('_coral_fan'):
        p.cross(8, 0, 8, w, 2 + age * 1.4, name)
    else:
        p.cross(8, 0, 8, w, h, name)
        if name == 'firefly_bush' and age == 3:
            p.cross(8, 0, 8, w, h, 'firefly_bush_emissive', 15)
    return p.model()
