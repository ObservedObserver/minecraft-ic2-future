"""Regression for visible deck/trim depth fighting and surface preservation."""
import unittest
from logistics_assets import box, model, CONFIG, SHAPES
from logistics_geometry import exterior_faces, coplanar_overlaps, face_rect


def area(elements, face=None):
    total = 0
    for element in elements:
        for direction in element['faces']:
            if face is not None and direction != face:
                continue
            _, (x0, y0, x1, y1) = face_rect(element, direction)
            total += (x1-x0)*(y1-y0)
    return total


class BeltSurfaceTests(unittest.TestCase):
    def test_old_side_overlap_and_closed_surface(self):
        old = [box('deck', [0,0,0], [16,2,16], '#bottom', '#belt'),
               box('left_edge', [0,0,0], [1,2.5,16]),
               box('right_edge', [15,0,0], [16,2.5,16])]
        self.assertTrue(coplanar_overlaps(old))
        fixed = exterior_faces(old)
        self.assertEqual([], coplanar_overlaps(fixed))
        # Independent outside dimensions: top/bottom 256 each; outer sides
        # 40 each; ends 33 each; two exposed inner lips of area 8 each.
        self.assertAlmostEqual(674, area(fixed))
        self.assertAlmostEqual(48, area(fixed, 'west'))
        self.assertAlmostEqual(48, area(fixed, 'east'))
        for e in fixed:
            if 'west' in e['faces'] and e['from'][0] == 0:
                self.assertEqual('#frame', e['faces']['west']['texture'])

    def test_partial_side_uv_stays_in_place(self):
        old = [box('deck', [0,0,0], [16,2,16], '#bottom', '#belt'),
               box('edge_front', [0,0,0], [1,2.5,3]),
               box('edge_back', [0,0,13], [1,2.5,16])]
        fixed = exterior_faces(old)
        gap = [e for e in fixed if 'west' in e['faces'] and e['faces']['west']['texture'] == '#bottom']
        self.assertEqual(1, len(gap))
        self.assertEqual([0,0,3], gap[0]['from'])
        self.assertEqual([0,2,13], gap[0]['to'])
        self.assertEqual([3,14,13,16], gap[0]['faces']['west']['uv'])

    def test_all_tiers_shapes_and_animation_states(self):
        for tier in CONFIG['tiers']:
            for shape in SHAPES:
                for idle in (False, True):
                    with self.subTest(tier=tier['id'],shape=shape,idle=idle):
                        m=model(tier,shape,idle)
                        self.assertEqual([], coplanar_overlaps(m['elements']))
                        self.assertTrue(m['elements'])
                        for e in m['elements']:
                            for f in e['faces'].values():
                                self.assertTrue(all(0 <= v <= 16 for v in f['uv']))


if __name__ == '__main__':
    unittest.main()
