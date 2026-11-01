"""Remove covered cuboid faces in one shared local coordinate system.

Belt slabs and trims use the same rotation, so visibility can be resolved before
rotation without moving any surface or changing the model's outside dimensions.
"""
from copy import deepcopy

FACE_AXES = {'down': (1, -1), 'up': (1, 1), 'north': (2, -1),
             'south': (2, 1), 'west': (0, -1), 'east': (0, 1)}
EPS = 1e-8


def face_rect(element, face):
    axis, sign = FACE_AXES[face]
    axes = [i for i in range(3) if i != axis]
    a, b = element['from'], element['to']
    return (a if sign < 0 else b)[axis], [a[axes[0]], a[axes[1]], b[axes[0]], b[axes[1]]]


def intersection(a, b):
    r = [max(a[0], b[0]), max(a[1], b[1]), min(a[2], b[2]), min(a[3], b[3])]
    return r if r[2] - r[0] > EPS and r[3] - r[1] > EPS else None


def subtract(rect, cover):
    cut = intersection(rect, cover)
    if cut is None:
        return [rect]
    x0, y0, x1, y1 = rect
    a, b, c, d = cut
    return [r for r in ([x0, y0, a, y1], [c, y0, x1, y1],
                        [a, y0, c, b], [a, d, c, y1])
            if r[2] - r[0] > EPS and r[3] - r[1] > EPS]


def uv_coordinates(a, b, face):
    x0, y0, z0 = a
    x1, y1, z1 = b
    return {'up': [x0, z0, x1, z1], 'down': [x0, -z1, x1, -z0],
            'north': [-x1, -y1, -x0, -y0], 'south': [x0, -y1, x1, -y0],
            'west': [z0, -y1, z1, -y0], 'east': [-z1, -y1, -z0, -y0]}[face]


def exterior_faces(elements):
    rotations = [e.get('rotation') for e in elements]
    if any(r != rotations[0] for r in rotations):
        raise ValueError('Face clipping requires a shared element rotation')
    result = []
    for i, element in enumerate(elements):
        kept = deepcopy(element)
        kept['faces'] = {}
        patches = []
        for face, definition in element['faces'].items():
            axis, sign = FACE_AXES[face]
            axes = [a for a in range(3) if a != axis]
            plane, rect = face_rect(element, face)
            visible = [rect]
            for j, other in enumerate(elements):
                if i == j:
                    continue
                lo, hi = other['from'][axis], other['to'][axis]
                # A later element owns coincident outside faces. The frame is
                # authored after the deck, so its exterior material wins.
                outside = hi if sign > 0 else lo
                covered = lo - EPS <= plane <= hi + EPS
                if abs(plane - outside) <= EPS and j < i:
                    covered = False
                if covered:
                    cover = [other['from'][axes[0]], other['from'][axes[1]],
                             other['to'][axes[0]], other['to'][axes[1]]]
                    visible = [part for r in visible for part in subtract(r, cover)]
            if visible == [rect]:
                kept['faces'][face] = deepcopy(definition)
                continue
            for n, r in enumerate(visible):
                patch = deepcopy(element)
                patch['name'] = f"{element['name']}_{face}_{n}"
                a, b = list(element['from']), list(element['to'])
                a[axis] = b[axis] = plane
                a[axes[0]], a[axes[1]], b[axes[0]], b[axes[1]] = r
                patch['from'], patch['to'] = a, b
                old = uv_coordinates(element['from'], element['to'], face)
                new = uv_coordinates(a, b, face)
                uv = definition['uv']
                d = deepcopy(definition)
                d['uv'] = [round(uv[k % 2] + (new[k] - old[k % 2]) /
                           (old[k % 2 + 2] - old[k % 2]) *
                           (uv[k % 2 + 2] - uv[k % 2]), 5) for k in range(4)]
                patch['faces'] = {face: d}
                patches.append(patch)
        if kept['faces']:
            result.append(kept)
        result.extend(patches)
    return result


def coplanar_overlaps(elements):
    """Report positive-area intersections, including opposing faces."""
    faces = [(e, f, *face_rect(e, f)) for e in elements for f in e['faces']]
    result = []
    for i, (a, fa, pa, ra) in enumerate(faces):
        for b, fb, pb, rb in faces[i + 1:]:
            if a.get('rotation') != b.get('rotation') or FACE_AXES[fa][0] != FACE_AXES[fb][0]:
                continue
            if abs(pa - pb) <= EPS and (area := intersection(ra, rb)):
                result.append({'a': [a['name'], fa], 'b': [b['name'], fb], 'rectangle': area})
    return result
