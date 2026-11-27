"""Vulcan emplacement game art. The head faces +Z; the barrel group turns around (8, 8)."""
from functools import partial
import math
import random

from PIL import Image, ImageColor, ImageDraw

from ammunition_assets import COLORS as ROUND_COLORS
from heavy_machine_gun_art import part as sheet_part


NAME = 'vulcan_machine_gun'
MATERIALS = {
    'enamel': '#373a3f', 'deep': '#26282c', 'lip': '#62676d', 'coal': '#1c1e22',
    'steel': '#4b4f55', 'alloy': '#91979e', 'rubber': '#29292b', 'orange': '#d9844d',
    'motor': '#34373c', 'tin': '#303337', 'grille': '#383b40', 'bore': '#43474d',
    'copper': ROUND_COLORS[2], 'tip': ROUND_COLORS[1], 'ivory': '#f2cc83', 'white': '#fff1ba',
}
TILES = {key: i for i, key in enumerate(MATERIALS)}
part = partial(sheet_part, tiles=TILES)


def paint_atlas(root):
    img = Image.new('RGB', (128, 128))
    rng = random.Random(631)
    for name, colour in MATERIALS.items():
        rgb = ImageColor.getrgb(colour)
        tile = Image.new('RGB', (32, 32), rgb)
        pen = ImageDraw.Draw(tile)

        def shade(delta):
            return tuple(max(0, min(255, v + delta)) for v in rgb)

        # The diffuse atlas carries a soft brushed highlight even with vanilla lighting.
        if name in ('enamel', 'lip', 'steel', 'alloy', 'motor', 'tin'):
            strength = 14 if name in ('lip', 'steel', 'alloy') else 7
            for y in range(32):
                sheen = max(0, 1 - abs(y - 7) / 9)
                pen.line((0, y, 31, y), fill=shade(round(strength * sheen)))

        for _ in range(50):
            x, y = rng.randrange(32), rng.randrange(32)
            pen.line((x, y, x + rng.randrange(1, 5), y), fill=shade(rng.choice((-5, -3, 4))))
        if name in ('motor', 'tin', 'grille'):
            pen.line((1, 29, 1, 1, 30, 1), fill=shade(21))
            pen.line((30, 2, 30, 30, 1, 30), fill=shade(-20))
            for x in (3, 27):
                for y in (3, 27):
                    pen.rectangle((x, y, x+1, y+1), fill=shade(-20))
                    pen.point((x, y), fill=shade(47))
        if name == 'grille':
            for y in range(7, 27, 4):
                pen.line((6, y, 25, y), fill='#7a7e83')
                pen.rectangle((6, y+1, 25, y+2), fill='#1d1e22')
                pen.point((24, y+1), fill='#45484d')
        if name == 'tin':
            # A stencilled V/6 on the ammunition box, also legible on the back wall.
            pen.rectangle((5, 8, 26, 23), fill=shade(-10))
            pen.line((7, 11, 11, 20, 16, 11), fill='#dfb388', width=2)
            pen.line((24, 11, 20, 11, 19, 13, 19, 20, 24, 20, 24, 16, 20, 16), fill='#dfb388', width=2)
            pen.line((6, 25, 24, 25), fill='#c78254')
        if name == 'motor':
            for x in (7, 13, 19):
                pen.line((x, 11, x+5, 17, x+2, 21), fill='#222428', width=3)
                pen.line((x, 10, x+6, 16), fill='#575b61')
            pen.rectangle((6, 23, 15, 24), fill='#e3a276')
        if name == 'bore':
            pen.polygon([(8, 2), (23, 2), (29, 8), (29, 23), (23, 29), (8, 29), (2, 23), (2, 8)],
                        fill='#82878d')
            pen.rounded_rectangle((5, 5, 26, 26), radius=4, fill='#32353a')
            pen.rounded_rectangle((8, 8, 23, 23), radius=3, fill='#141518')
            pen.line((9, 23, 22, 23, 24, 21), fill='#484c52')
        if name in ('rubber', 'copper', 'tip'):
            for x in range(1, 32, 5 if name == 'rubber' else 10):
                pen.line((x, 0, x, 31), fill=shade(18))
                pen.line((x+2, 0, x+2, 31), fill=shade(-16))
        i = TILES[name]
        img.paste(tile, (i % 4 * 32, i // 4 * 32))
    img.save(root / ('assets/firearms/textures/block/' + NAME + '.png'))


def shoe(side, end):
    x, z = 8 + side * 5.2, 8 + end * 5.2
    pieces = []
    for label, width, length, low, high, mat in (
            ('tread', 4.1, 4.1, 0, 1.0, 'rubber'),
            ('jack shoe', 3.8, 3.8, 1, 1.6, 'steel'),
            ('anchor block', 2.5, 2.5, 1.6, 3.1, 'deep'),
            ('bolt', 1.15, 1.15, 3.1, 3.5, 'alloy')):
        pieces.append(part(label, [x-width/2, low, z-length/2], [x+width/2, high, z+length/2], mat))
    return pieces


def pedestal():
    pieces = []
    for side in (-1, 1):
        for end in (-1, 1):
            pieces.extend(shoe(side, end))
        z = 8 + side * 4.15
        pieces.append(part('runner', [2.15, 1.35, z-.8], [13.85, 3.75, z+.8], 'enamel'))
        # Each tapered leg rises inwards from a runner to the pedestal neck.
        for x in (5.28, 10.72):
            pieces.append(part('raked trestle', [x-.84, 2.85, z-.91], [x+.84, 10.0, z+.91],
                               'deep', rotation=('x', -side*22.5, [x, 2.85, z])))
            pieces.append(part('orange leg band', [x-.89, 4.40, z-.96], [x+.89, 5.05, z+.96],
                               'orange', rotation=('x', -side*22.5, [x, 2.85, z])))
    pieces.extend([
        part('central column', [5.8, 6.0, 5.7], [10.2, 15.9, 10.3], 'steel'),
        part('column access plate', [6.6, 6.6, 5.5], [9.4, 9.0, 5.72], 'grille', panels={'north': 'grille'}),
    ])
    for low, high, span, mat in ((9.25, 10.55, 7.6, 'enamel'), (10.55, 11.1, 7.2, 'lip'),
                                 (11.1, 13.45, 6.5, 'coal'), (13.45, 14.6, 7.32, 'enamel')):
        r = span/2
        for x0, x1, z0, z1 in ((-r, r, -r+1, r-1), (-r+1, r-1, -r, -r+1), (-r+1, r-1, r-1, r)):
            pieces.append(part('slew race', [8+x0, low, 8+z0], [8+x1, high, 8+z1], mat))
    pieces.append(part('neck', [5.6, 14.58, 6.3], [10.4, 17.15, 9.7], 'steel'))
    return pieces


def cradle():
    pieces = [part('cradle crossmember', [3.75, 3.95, 6.35], [12.25, 5.35, 9.65], 'deep')]
    for x in (3.75, 11.35):
        pieces.append(part('cradle fork', [x, 4.95, 6.4], [x+.9, 8.85, 9.6], 'enamel'))
        pieces.append(part('trunnion cover', [x-.13, 6.15, 6.58], [x+1.03, 8.4, 9.43], 'steel'))
        pieces.append(part('trunnion bolt', [x-.23, 6.85, 7.36], [x+1.13, 7.71, 8.65], 'alloy'))
    return pieces


def upper():
    pieces = []

    def add(*args, **kwargs):
        pieces.append(part(*args, **kwargs))

    add('power unit lower casing', [4.73, 5.05, 0.4], [11.27, 6.48, 13.8], 'deep')
    add('power unit', [4.42, 6.48, 0.3], [11.58, 9.86, 13.85], 'enamel',
        panels={'east':'motor', 'west':'motor', 'north':'grille'})
    add('lid flange', [4.28, 9.86, .28], [11.72, 10.32, 13.54], 'lip')
    add('lid', [4.65, 10.32, .55], [11.35, 11.12, 13.27], 'enamel', panels={'up':'motor'})
    # A recessed dashboard and narrow guard posts sit below the operator's crosshair.
    add('dashboard', [5.57, 10.34, .08], [10.43, 11.34, 2.2], 'coal')
    for x, mat in ((6.0, 'orange'), (6.68, 'ivory'), (7.36, 'lip')):
        add('status lamp', [x, 10.69, -.01], [x+.42, 11.07, .10], mat)
    add('rear crossbar', [2.83, 7.2, -1.4], [13.17, 8.05, -.35], 'steel')
    add('control bridge', [6.35, 7.03, -1.1], [9.65, 8.73, .4], 'deep')
    for x in (3.0, 11.83):
        add('spade grip', [x, 5.04, -2.15], [x+1.17, 8.55, -.77], 'rubber',
            rotation=('x', -12, [x+.6, 8.05, -.9]))
        add('grip cap', [x-.07, 8.31, -2.15], [x+1.24, 8.68, -.69], 'alloy')
    add('ejection hood', [11.50, 8.90, 5.12], [12.26, 9.53, 8.88], 'steel')
    add('ejection slot', [11.58, 7.75, 5.25], [12.10, 8.93, 8.75], 'coal')
    add('ejection sill', [11.58, 7.57, 5.17], [12.26, 7.77, 8.83], 'lip')
    add('front housing', [4.34, 5.65, 12.93], [11.66, 10.35, 16.45], 'deep')
    add('front upper bevel', [5.18, 10.35, 12.94], [10.82, 11.42, 16.15], 'steel')
    add('front lower bevel', [5.18, 4.58, 12.94], [10.82, 5.65, 16.15], 'steel')
    for x in (4.04, 11.55):
        add('bearing stripe', [x, 6.02, 14.40], [x+.41, 9.98, 15.23], 'orange')
    # Recessed streaks on the side pods read at a distance; their raised fins work up close.
    for x in (3.90, 11.53):
        for z in (10.12, 11.10, 12.08):
            add('cooling fin', [x, 6.61, z], [x+.57, 9.77, z+.36], 'steel')

    add('box rail', [.0, 4.23, 3.25], [4.96, 4.94, 9.93], 'steel')
    add('box', [-2.05, 2.81, 2.22], [1.82, 8.58, 10.70], 'deep',
        panels={'west':'tin', 'north':'tin', 'south':'tin'})
    add('box hem', [-2.15, 2.66, 2.08], [1.93, 3.14, 10.84], 'steel')
    add('box lid', [-2.28, 8.57, 1.99], [2.04, 9.04, 10.93], 'enamel')
    for z in (3.13, 9.10):
        add('box clasp', [-2.36, 7.79, z], [-2.12, 8.87, z+.59], 'orange')
    add('belt slot', [-.65, 9.03, 5.5], [1.54, 9.27, 9.65], 'coal')
    return pieces


def fed_link(x, y):
    return [
        part('linked copper case', [x, y, 5.65], [x+.70, y+.65, 8.67], 'copper'),
        part('round nose', [x+.09, y+.09, 8.67], [x+.61, y+.56, 9.32], 'tip'),
        part('belt clip', [x-.04, y-.025, 6.49], [x+.74, y+.69, 7.21], 'steel'),
    ]


def rotor():
    pieces = []
    for i in range(6):
        a = math.tau*i/6
        x, y = round(8 - 2.05*math.sin(a), 3), round(8 + 2.05*math.cos(a), 3)
        pieces.append(part('barrel', [x-.67, y-.60, 15.80], [x+.67, y+.60, 30.53], 'steel'))
        pieces.append(part('barrel crown', [x-.43, y+.60, 16.60], [x+.43, y+.77, 30.38], 'alloy'))
        pieces.append(part('muzzle ferrule', [x-.74, y-.72, 30.40], [x+.74, y+.72, 31.5], 'steel',
                           panels={'south':'bore'}))
    # Eight separated lugs form a pierced outer ring. Their gap and the one orange
    # index allow the rotor angle to remain readable even across identical barrels.
    for z, thickness, rim in ((16.48, 1.05, 3.13), (22.10, .88, 2.95), (28.86, .84, 2.95)):
        for j in range(8):
            angle = math.tau*j/8
            x, y = round(8-rim*math.sin(angle), 3), round(8+rim*math.cos(angle), 3)
            dx, dy = (1.22, .42) if j % 4 in (0,1) else (.42, 1.22)
            # 45-degree segments use the neighbouring horizontal/vertical orientation.
            rot = ('z', 45, [x, y, z]) if j%2 else None
            mat = 'orange' if j==0 and z>20 else 'coal' if z<18 else 'deep'
            pieces.append(part('rotor clamp', [x-dx, y-dy, z], [x+dx, y+dy, z+thickness],
                               mat, rotation=rot))
    return pieces


def flash():
    return [
        part('amber flare', [7.42, 7.42, 8], [8.58, 8.58, 9.30], 'orange'),
        part('hot flare', [7.64, 7.64, 9.3], [8.36, 8.36, 10.80], 'white'),
        part('outer tongue', [7.83, 7.83, 10.80], [8.17, 8.17, 12.0], 'ivory'),
    ]


def lifted(element):
    def lift(v):
        return [v[0], round(v[1]+12, 3), v[2]]

    result = {**element, 'from': lift(element['from']), 'to': lift(element['to'])}
    if 'rotation' in element:
        result['rotation'] = {**element['rotation'], 'origin': lift(element['rotation']['origin'])}
    return result


def generate(root, save):
    prefix = 'assets/firearms/'
    tex = 'firearms:block/' + NAME
    paint_atlas(root)

    def model(path, elements, **extra):
        save(prefix+'models/'+path+'.json',
             {'textures': {'sheet':tex, 'particle':tex}, 'elements':elements, **extra})

    def item(suffix, elements, **extra):
        name = NAME + suffix
        model('item/'+name, elements, **extra)
        save(prefix+'items/'+name+'.json', {'model': {'type':'minecraft:model', 'model':'firearms:item/'+name}})

    base, fork, head, barrels = pedestal(), cradle(), upper(), rotor()
    model('block/'+NAME, base)
    save(prefix+'blockstates/'+NAME+'.json', {'variants': {'': {'model':tex}}})
    item('_cradle', fork)
    item('_upper', head)
    item('_rotor', barrels)
    item('_link', fed_link(8, 8))
    item('_flash', flash(), ambientocclusion=False)
    kit_feed = []
    for i, y in enumerate((9.14, 9.44, 9.61, 9.58, 9.43, 9.22)):
        kit_feed.extend(fed_link(-.37+i*.86, y))
    item('', base + [lifted(e) for e in fork+head+kit_feed+barrels], parent='minecraft:block/block',
         display={'gui': {'rotation':[22, 133, 0], 'translation':[0, -1.5, 0], 'scale':[.56]*3},
                  'fixed': {'rotation':[0, 90, 0], 'translation':[0,-4,0], 'scale':[.53]*3},
                  'ground': {'translation':[0,2,0], 'scale':[.33]*3}})
