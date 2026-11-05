#!/usr/bin/env python3
"""Packaging art v3: hand-authored 16x16 block textures, models and native-style GUI sheets.

``resources()`` returns ``{path: bytes}`` relative to ``mods/packaging/src/main/resources``.
The parent tool merges this dict *after* ``tools/packaging_assets.py`` so the crate texture
and model paths listed there are replaced.  This module never emits recipes, tags,
translations or anything that registers gameplay content.

Approach: every texture is drawn on a 16x16 grid of palette keys with a few deliberate
helpers (frame boards, corner plates, plank runs, ribs) plus explicit pixel lists for the
details.  No random noise, no gradients, no scaled-down illustrations.  Light always comes
from the top-left so neighbouring blocks tile consistently.

Standard library + Pillow only.  Output is deterministic.

Optional preview:  python3 tools/packaging_art_v2.py --out /tmp/packaging-art  [--scale 8]
"""
import argparse
import io
import json
from pathlib import Path

from PIL import Image, ImageDraw

SIDES = ('north', 'south', 'west', 'east', 'up', 'down')


# --------------------------------------------------------------------------- grid canvas
class _Grid:
    def __init__(self, fill, w=16, h=16):
        self.w, self.h = w, h
        self.g = [[fill] * w for _ in range(h)]

    def put(self, x, y, k):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.g[y][x] = k

    def rect(self, x0, y0, x1, y1, k):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.put(x, y, k)

    def hline(self, x0, x1, y, k):
        self.rect(x0, y, x1, y, k)

    def vline(self, x, y0, y1, k):
        self.rect(x, y0, x, y1, k)

    def stamp(self, x0, y0, rows):
        for dy, row in enumerate(rows):
            for dx, k in enumerate(row):
                if k != '.':
                    self.put(x0 + dx, y0 + dy, k)

    def points(self, pts, k):
        for x, y in pts:
            self.put(x, y, k)

    def png(self, pal):
        im = Image.new('RGB', (self.w, self.h))
        px = im.load()
        for y in range(self.h):
            for x in range(self.w):
                px[x, y] = pal[self.g[y][x]]
        return _save(im)


def _save(im):
    buf = io.BytesIO()
    im.save(buf, format='PNG')
    return buf.getvalue()


def _frame(c, top, left, right, bottom):
    """Two-pixel boards around the face. Each tuple is (outer, inner) palette keys."""
    for x in range(16):
        c.put(x, 0, top[0]); c.put(x, 1, top[1])
        c.put(x, 14, bottom[1]); c.put(x, 15, bottom[0])
    for y in range(2, 14):
        c.put(0, y, left[0]); c.put(1, y, left[1])
        c.put(14, y, right[1]); c.put(15, y, right[0])


def _caps(c, cap):
    """3x3 corner plates, identical lighting at every corner."""
    for x0, y0 in ((0, 0), (13, 0), (0, 13), (13, 13)):
        c.stamp(x0, y0, cap)


# --------------------------------------------------------------------------- palettes
WOOD = {
    'K': (58, 36, 18), 'S': (86, 55, 28), 'D': (118, 78, 40), 'M': (160, 108, 54),
    'L': (192, 140, 76), 'H': (216, 170, 104),
    'i': (52, 56, 64), 'I': (110, 117, 128), 'W': (178, 185, 195),
    'P': (234, 219, 186), 'p': (208, 190, 152),
}
WOOD_CAP = ('WWI', 'WIi', 'Iii')
WOOD_FRAME = dict(top=('H', 'L'), left=('H', 'L'), right=('D', 'L'), bottom=('D', 'L'))

IRON = {
    'K': (32, 36, 43), 'S': (50, 57, 66), 'D': (68, 77, 88), 'M': (89, 100, 113),
    'L': (116, 127, 140), 'H': (150, 160, 172), 'R': (206, 211, 218),
    'O': (196, 112, 40), 'o': (142, 76, 26),
    'P': (226, 224, 212), 'p': (196, 193, 180), 'F': (40, 45, 53),
}
IRON_CAP = ('HHL', 'HRD', 'LDS')
IRON_FRAME = dict(top=('H', 'M'), left=('H', 'M'), right=('S', 'M'), bottom=('S', 'M'))

STATION = {
    'K': (28, 30, 35), 'S': (48, 53, 60), 'D': (70, 76, 85), 'M': (96, 104, 114),
    'L': (128, 137, 148), 'H': (168, 176, 186), 'R': (206, 211, 218),
    'x': (52, 34, 20), 'w': (78, 52, 31), 'v': (104, 70, 42), 'V': (132, 92, 56),
    'n': (40, 44, 50), 'b': (200, 150, 86), 'B': (132, 88, 46), 'P': (234, 219, 186),
    'g': (118, 196, 86), 'G': (62, 136, 52),      # packing accent (green, "in")
    'a': (242, 180, 62), 'A': (186, 114, 30),     # unpacking accent (amber, "out")
}
STATION_CAP = IRON_CAP
STATION_FRAME = IRON_FRAME


# --------------------------------------------------------------------------- wood crate
def _wood_planks(c, vertical=False):
    for a, b in ((2, 5), (6, 9), (10, 13)):
        for t in range(a, b + 1):
            k = 'L' if t == a else 'S' if t == b else 'M'
            for u in range(2, 14):
                c.put(t, u, k) if vertical else c.put(u, t, k)
    c.hline(2, 13, 2, 'D')   # cast shadow under the top board
    c.vline(2, 2, 13, 'D')   # cast shadow beside the left board


_WOOD_GRAIN = [(5, 4), (6, 4), (7, 4), (9, 8), (10, 8), (4, 12), (5, 12), (10, 11), (11, 11)]


def _wood_face(kind):
    c = _Grid('M')
    vertical = kind == 'top'
    _wood_planks(c, vertical)
    c.points([(y, x) for x, y in _WOOD_GRAIN] if vertical else _WOOD_GRAIN, 'D')
    if kind == 'side':
        # Diagonal brace, bottom-left to top-right, three tones wide.
        for x in range(2, 14):
            y = 15 - x
            if y - 1 >= 2: c.put(x, y - 1, 'H')
            c.put(x, y, 'L')
            if y + 1 <= 13: c.put(x, y + 1, 'D')
        c.points([(3, 12), (8, 7), (12, 3)], 'K')   # nail heads along the brace
    if kind == 'top':
        # Sealing strap across the lid planks.
        c.hline(2, 13, 7, 'I'); c.hline(2, 13, 8, 'i')
        c.points([(4, 7), (11, 7)], 'W')
    _frame(c, **WOOD_FRAME)
    _caps(c, WOOD_CAP)
    if kind == 'front':
        _label(c, frame='K', paper='P', shade='p', tack='W')
    return c


def _wood_open_top():
    c = _Grid('D')
    c.rect(2, 2, 13, 13, 'D')
    c.hline(2, 13, 2, 'K'); c.vline(2, 2, 13, 'K')
    c.hline(3, 13, 3, 'S'); c.vline(3, 3, 13, 'S')
    for x in (7, 11):
        c.vline(x, 4, 12, 'S')                       # floor plank seams
    c.hline(3, 13, 13, 'M'); c.vline(13, 3, 13, 'M')  # lit inner faces of near walls
    _frame(c, **WOOD_FRAME)
    _caps(c, WOOD_CAP)
    return c


def _label(c, frame, paper, shade, tack):
    """12x12 label: frame at pixels 2..13, 10x10 card at 3..12."""
    c.rect(2, 2, 13, 13, frame)
    c.rect(3, 3, 12, 12, paper)
    c.hline(3, 12, 12, shade)
    c.vline(12, 3, 12, shade)
    c.points([(2, 2), (13, 2), (2, 13), (13, 13)], tack)


# --------------------------------------------------------------------------- iron crate
def _iron_ribs(c, vertical=True):
    for u in range(2, 14):
        k = 'DLMM'[(u - 2) % 4]
        for t in range(2, 14):
            c.put(u, t, k) if vertical else c.put(t, u, k)
    c.hline(2, 13, 2, 'S'); c.vline(2, 2, 13, 'S')


def _iron_face(kind):
    c = _Grid('M')
    _iron_ribs(c, vertical=kind != 'top')
    if kind == 'side':
        c.points([(7, 10), (11, 5)], 'H')            # two restrained scuffs on ridges
    if kind == 'top':
        c.vline(7, 2, 13, 'O'); c.vline(8, 2, 13, 'o')   # orange seal strap
    _frame(c, **IRON_FRAME)
    _caps(c, IRON_CAP)
    if kind == 'front':
        _label(c, frame='F', paper='P', shade='p', tack='R')
        # Seal tabs clipped over the top and bottom rails.
        c.points([(7, 0), (8, 0), (7, 15), (8, 15)], 'O')
        c.points([(7, 1), (8, 1), (7, 14), (8, 14)], 'o')
    return c


def _iron_open_top():
    c = _Grid('S')
    c.rect(2, 2, 13, 13, 'S')
    c.hline(2, 13, 2, 'K'); c.vline(2, 2, 13, 'K')
    c.hline(3, 13, 3, 'K'); c.vline(3, 3, 13, 'K')
    for x in (6, 10):
        c.vline(x, 4, 12, 'D')                       # floor ribs
    c.hline(4, 13, 13, 'D'); c.vline(13, 4, 13, 'D')
    _frame(c, **IRON_FRAME)
    _caps(c, IRON_CAP)
    return c


# --------------------------------------------------------------------------- stations
PACK_ICON = (               # green arrow down into a closed, labelled crate
    '....gG....',
    '....gG....',
    '..gggGGG..',
    '...ggGG...',
    '....gG....',
    '.bbbbbbbB.',
    '.BBBBBBBB.',
    '.bbbPPbbB.',
    '.bbbbbbbB.',
    '.BBBBBBBB.',
)
UNPACK_ICON = (             # amber arrow rising out of an opened crate
    '....aA....',
    '...aaAA...',
    '..aaaAAA..',
    '....aA....',
    'b...aA...B',
    '.b..aA..B.',
    '.bKKaAKKB.',
    '.bbbbbbbB.',
    '.bbbbbbbB.',
    '.BBBBBBBB.',
)


def _station_side():
    c = _Grid('D')
    # Upper wooden panel: two spruce planks.
    for y, k in ((2, 'x'), (3, 'v'), (4, 'v'), (5, 'x'), (6, 'V'), (7, 'v'), (8, 'w')):
        c.hline(2, 13, y, k)
    c.vline(2, 2, 8, 'x')
    c.points([(5, 4), (6, 4), (10, 7), (11, 7)], 'w')
    # Steel band with two rivets.
    c.hline(2, 13, 9, 'L'); c.hline(2, 13, 10, 'S')
    c.points([(4, 9), (11, 9)], 'R')
    # Lower kick plate with three vents.
    c.rect(2, 11, 13, 13, 'D')
    for x0 in (4, 7, 10):
        c.hline(x0, x0 + 1, 11, 'K'); c.hline(x0, x0 + 1, 12, 'S')
    _frame(c, **STATION_FRAME)
    _caps(c, STATION_CAP)
    return c


def _station_bottom():
    c = _Grid('D')
    c.rect(2, 2, 13, 13, 'D')
    c.hline(2, 13, 2, 'S'); c.vline(2, 2, 13, 'S')
    c.rect(5, 5, 10, 10, 'S')
    c.rect(6, 6, 9, 9, 'K')
    c.hline(6, 10, 10, 'M'); c.vline(10, 6, 10, 'M')
    c.points([(4, 4), (11, 4), (4, 11), (11, 11)], 'L')
    _frame(c, **STATION_FRAME)
    _caps(c, STATION_CAP)
    return c


def _station_top(light, dark):
    c = _Grid('M')
    c.rect(2, 2, 13, 13, 'L')                        # flat lip ring
    c.rect(3, 3, 12, 12, 'S')
    c.hline(3, 12, 3, 'K'); c.vline(3, 3, 12, 'K')    # shaded far walls
    c.hline(4, 12, 12, 'L'); c.vline(12, 4, 12, 'L')  # lit near walls
    c.hline(4, 11, 4, 'K'); c.vline(4, 4, 11, 'K')
    c.hline(5, 11, 11, 'D'); c.vline(11, 5, 11, 'D')
    c.rect(5, 5, 10, 10, 'K')                        # throat
    for x in (6, 9):                                 # two grate bars
        c.vline(x, 5, 10, 'S'); c.put(x, 5, 'D')
    _frame(c, **STATION_FRAME)
    _caps(c, STATION_CAP)
    # Inward chevrons on all four rails: "feed here".
    c.hline(6, 9, 0, light); c.hline(7, 8, 1, dark)
    c.hline(6, 9, 15, light); c.hline(7, 8, 14, dark)
    c.vline(0, 6, 9, light); c.vline(1, 7, 8, dark)
    c.vline(15, 6, 9, light); c.vline(14, 7, 8, dark)
    return c


def _station_front(icon):
    c = _Grid('M')
    _frame(c, **STATION_FRAME)
    _caps(c, STATION_CAP)
    c.rect(2, 2, 13, 13, 'n')
    c.hline(2, 13, 2, 'K'); c.vline(2, 2, 13, 'K')    # recessed plate: dark top-left
    c.hline(3, 13, 13, 'L'); c.vline(13, 3, 13, 'L')  # lit bottom-right lip
    c.stamp(3, 3, icon)
    return c


def _block_textures():
    out = {}
    for face in ('front', 'side', 'top'):
        out[f'wood_{face}'] = _wood_face(face).png(WOOD)
        out[f'iron_{face}'] = _iron_face(face).png(IRON)
    # Empty shells: no label (they are never placed), open top.
    out['wood_empty_front'] = _wood_face('side').png(WOOD)
    out['wood_empty_top'] = _wood_open_top().png(WOOD)
    out['iron_empty_front'] = _iron_face('side').png(IRON)
    out['iron_empty_top'] = _iron_open_top().png(IRON)
    out['station_side'] = _station_side().png(STATION)
    out['station_bottom'] = _station_bottom().png(STATION)
    out['packing_station_top'] = _station_top('g', 'G').png(STATION)
    out['unpacking_station_top'] = _station_top('a', 'A').png(STATION)
    out['packing_station_front'] = _station_front(PACK_ICON).png(STATION)
    out['unpacking_station_front'] = _station_front(UNPACK_ICON).png(STATION)
    return out


# --------------------------------------------------------------------------- GUI sheets
BG = (198, 198, 198, 255)
WHITE = (255, 255, 255, 255)
SHADE = (85, 85, 85, 255)
BLACK = (0, 0, 0, 255)
SLOT_DARK = (55, 55, 55, 255)
SLOT_IN = (139, 139, 139, 255)
TRACK = (72, 72, 72, 255)
GUI_W, GUI_H = 176, 240

GHOST_EMPTY = (
    '................',
    '................',
    '..##........##..',
    '...##......##...',
    '..############..',
    '..#++++++++++#..',
    '..#+########+#..',
    '..#++++++++++#..',
    '..#++++++++++#..',
    '..#+########+#..',
    '..#++++++++++#..',
    '..#++++++++++#..',
    '..############..',
    '................',
    '................',
    '................',
)
GHOST_SEALED = (
    '................',
    '................',
    '................',
    '..############..',
    '..#++++++++++#..',
    '..#++++++++++#..',
    '..#+++####+++#..',
    '..#+++#..#+++#..',
    '..#+++#..#+++#..',
    '..#+++####+++#..',
    '..#++++++++++#..',
    '..#++++++++++#..',
    '..############..',
    '................',
    '................',
    '................',
)
GHOST_PAL = {'#': (104, 104, 104, 255), '+': (124, 124, 124, 255)}

ACCENT = {
    'pack': ((150, 214, 112, 255), (110, 190, 80, 255), (62, 136, 52, 255)),
    'unpack': ((252, 206, 112, 255), (238, 172, 56, 255), (176, 108, 28, 255)),
}


def _panel(d, w, h):
    x1, y1 = w - 1, h - 1
    d.rectangle((1, 1, x1 - 1, y1 - 1), fill=BG)
    d.rectangle((2, 1, x1 - 3, 2), fill=WHITE)
    d.rectangle((1, 2, 2, y1 - 3), fill=WHITE)
    d.rectangle((3, y1 - 2, x1 - 2, y1 - 1), fill=SHADE)
    d.rectangle((x1 - 2, 3, x1 - 1, y1 - 2), fill=SHADE)
    d.line((2, 0, x1 - 2, 0), fill=BLACK)
    d.line((2, y1, x1 - 2, y1), fill=BLACK)
    d.line((0, 2, 0, y1 - 2), fill=BLACK)
    d.line((x1, 2, x1, y1 - 2), fill=BLACK)
    for p in ((1, 1), (x1 - 1, 1), (1, y1 - 1), (x1 - 1, y1 - 1)):
        d.point(p, fill=BLACK)


def _inset(d, x0, y0, x1, y1, fill=SLOT_IN):
    d.rectangle((x0, y0, x1, y1), fill=fill)
    d.line((x0, y0, x1 - 1, y0), fill=SLOT_DARK)
    d.line((x0, y0, x0, y1 - 1), fill=SLOT_DARK)
    d.line((x0 + 1, y1, x1, y1), fill=WHITE)
    d.line((x1, y0 + 1, x1, y1), fill=WHITE)


def _slot(d, x, y):
    """Vanilla 18x18 slot around an item drawn at (x, y)."""
    _inset(d, x - 1, y - 1, x + 16, y + 16)


def _etch(d, y, x0=8, x1=167):
    d.line((x0, y, x1, y), fill=SLOT_IN)
    d.line((x0, y + 1, x1, y + 1), fill=WHITE)


def _arrow_pixels():
    """22x15 right-pointing arrow, vanilla furnace proportions."""
    pts = set()
    for x in range(14):
        for y in range(5, 10):
            pts.add((x, y))
    for k in range(8):
        for y in range(k, 15 - k):
            pts.add((14 + k, y))
    return pts


def _paint(im, x0, y0, pts, color):
    px = im.load()
    for x, y in pts:
        px[x0 + x, y0 + y] = color


def _paint_lit(im, x0, y0, pts, accent):
    hi, mid, lo = accent
    px = im.load()
    for x, y in pts:
        k = hi if (x, y - 1) not in pts else lo if (x, y + 1) not in pts else mid
        px[x0 + x, y0 + y] = k


def _ghost(im, x0, y0, rows):
    px = im.load()
    for y, row in enumerate(rows):
        for x, k in enumerate(row):
            if k != '.':
                px[x0 + x, y0 + y] = GHOST_PAL[k]


def _gui_base():
    im = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    _panel(d, GUI_W, GUI_H)
    for r in range(3):
        for col in range(9):
            _slot(d, 8 + col * 18, 152 + r * 18)
    for col in range(9):
        _slot(d, 8 + col * 18, 210)
    return im, d


def _crate_gui():
    im, d = _gui_base()
    _slot(d, 8, 23)                    # chosen / sealed contents (menu slot 0)
    _slot(d, 152, 23)                  # crate tier icon, drawn by the screen
    _inset(d, 7, 47, 168, 56, TRACK)   # stack gauge, inner 160x8 at (8,48)
    _etch(d, 61)
    return _save(im)


def _station_gui(mode):
    im, d = _gui_base()
    accent = ACCENT[mode]
    _slot(d, 26, 46)                                  # slot 0 input
    if mode == 'pack':
        _slot(d, 26, 80)                              # slot 1 empty crates
    _inset(d, 129, 57, 154, 82)                       # slot 2 output, 26x26 result frame
    _inset(d, 65, 47, 114, 56, TRACK)                 # buffer progress, inner 48x8 at (66,48)
    # Conduits (2 px, slot-grey) joining into the arrow.
    d.rectangle((43, 53, 64, 54), fill=SLOT_IN)
    if mode == 'pack':
        d.rectangle((63, 53, 64, 88), fill=SLOT_IN)
        d.rectangle((43, 87, 64, 88), fill=SLOT_IN)
    else:
        d.rectangle((63, 53, 64, 70), fill=SLOT_IN)
    d.rectangle((63, 69, 78, 70), fill=SLOT_IN)
    d.rectangle((101, 69, 128, 70), fill=SLOT_IN)
    arrow = _arrow_pixels()
    _paint(im, 79, 63, arrow, SLOT_IN)                # unlit arrow at (79,63)
    # Sprites, all outside the 176x240 panel.
    _ghost(im, 176, 0, GHOST_EMPTY)                   # (176,0) 16x16 empty-crate ghost
    _ghost(im, 192, 0, GHOST_SEALED)                  # (192,0) 16x16 sealed-crate ghost
    _paint_lit(im, 176, 16, arrow, accent)            # (176,16) 22x15 lit arrow
    hi, mid, lo = accent
    d.rectangle((176, 32, 223, 39), fill=mid)         # (176,32) 48x8 progress fill
    d.line((176, 32, 223, 32), fill=hi)
    d.line((176, 39, 223, 39), fill=lo)
    return _save(im)


def _gui_textures():
    return {
        'crate': _crate_gui(),
        'packing_station': _station_gui('pack'),
        'unpacking_station': _station_gui('unpack'),
    }


# --------------------------------------------------------------------------- models
def resources():
    files = {}

    def js(path, value):
        files[path] = (json.dumps(value, ensure_ascii=False, indent=2) + '\n').encode()

    def cube(textures, face_key):
        faces = {s: {'texture': '#' + face_key(s), 'cullface': s} for s in SIDES}
        return {'parent': 'minecraft:block/block', 'textures': textures,
                'elements': [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': faces}]}

    def facing_states(model):
        return {'variants': {f'facing={f}': {'model': model, 'y': a}
                             for f, a in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}}

    def item(name):
        js(f'assets/packaging/models/item/{name}.json', {'parent': f'packaging:block/{name}'})
        js(f'assets/packaging/items/{name}.json',
           {'model': {'type': 'minecraft:model', 'model': f'packaging:item/{name}'}})

    for name, data in _block_textures().items():
        files[f'assets/packaging/textures/block/{name}.png'] = data
    for name, data in _gui_textures().items():
        files[f'assets/packaging/textures/gui/{name}.png'] = data

    for tier in ('wood', 'iron'):
        for empty in (False, True):
            name = ('empty_' if empty else '') + tier + '_crate'
            tex = {'side': f'packaging:block/{tier}_side',
                   'top': f'packaging:block/{tier}_{"empty_top" if empty else "top"}',
                   'front': f'packaging:block/{tier}_{"empty_front" if empty else "front"}'}
            tex['particle'] = tex['side']
            js(f'assets/packaging/models/block/{name}.json',
               cube(tex, lambda s: 'front' if s == 'north' else 'top' if s == 'up' else 'side'))
            item(name)
            if not empty:
                js(f'assets/packaging/blockstates/{name}.json', facing_states(f'packaging:block/{name}'))

    for name in ('packing_station', 'unpacking_station'):
        tex = {'front': f'packaging:block/{name}_front', 'top': f'packaging:block/{name}_top',
               'side': 'packaging:block/station_side', 'bottom': 'packaging:block/station_bottom',
               'particle': 'packaging:block/station_side'}
        js(f'assets/packaging/models/block/{name}.json',
           cube(tex, lambda s: {'north': 'front', 'up': 'top', 'down': 'bottom'}.get(s, 'side')))
        item(name)
        js(f'assets/packaging/blockstates/{name}.json', facing_states(f'packaging:block/{name}'))
    return files


def main():
    parser = argparse.ArgumentParser(description='Write art v3 resources to a preview directory.')
    parser.add_argument('--out', required=True, help='directory to write raw files and enlarged previews')
    parser.add_argument('--scale', type=int, default=8)
    args = parser.parse_args()
    out = Path(args.out)
    files = resources()
    for path, data in files.items():
        target = out / 'resources' / path
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(data)
        if path.endswith('.png'):
            im = Image.open(io.BytesIO(data))
            s = args.scale if im.width <= 16 else 3
            big = out / 'preview' / Path(path).name
            big.parent.mkdir(parents=True, exist_ok=True)
            im.resize((im.width * s, im.height * s), Image.NEAREST).save(big)
    print(json.dumps({'files': len(files), 'textures': sum(p.endswith('.png') for p in files)}))


if __name__ == '__main__':
    main()
