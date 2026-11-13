"""Original 32px inventory sprites for the five survival supplies.

Hand-placed pixel contours use the vanilla item lighting convention: pale upper
left edges, deep lower right edges, and a small number of flat material shades.
No recipes or three-dimensional gun/workshop resources are written here.
"""
from pathlib import Path
from PIL import Image, ImageDraw

STEEL = ['#202629', '#394449', '#59676a', '#8b9897', '#c5ccc3', '#edf0da']
LEATHER = ['#38291f', '#62452d', '#926b43', '#bb9460', '#d5b477']


def sprite(name):
    im = Image.new('RGBA', (32, 32))
    d = ImageDraw.Draw(im)
    s, l = STEEL, LEATHER
    if name == 'receiver':
        # The upper receiver, rail teeth, ejection recess, magwell and trigger guard.
        d.polygon([(3,9),(6,9),(6,6),(23,6),(23,8),(28,8),(29,11),(27,17),(23,17),(23,23),(17,25),(14,19),(12,19),(12,25),(7,25),(6,23),(6,18),(2,17)], fill=s[0])
        d.polygon([(4,10),(7,10),(7,8),(23,8),(23,10),(27,10),(27,13),(25,16),(19,16),(19,19),(14,18),(7,17),(4,16)], fill=s[2])
        d.rectangle((7,8,22,9), fill=s[4])
        d.line((4,11,25,11), fill=s[3])
        for x in range(8,23,3):
            d.rectangle((x,5,x+1,6), fill=s[0])
            d.point((x,5), fill=s[4])
        d.rectangle((11,12,22,15), fill=s[0])
        d.rectangle((12,12,21,12), fill=s[4])
        d.rectangle((12,13,19,14), fill=s[1])
        d.rectangle((21,13,24,14), fill=s[3])
        d.polygon([(17,17),(22,17),(22,22),(18,23),(16,19)], fill=s[1])
        d.line((18,18,21,18), fill=s[3])
        d.line((18,19,19,22), fill=s[2])
        d.rectangle((7,18,11,23), fill=s[2])
        d.rectangle((8,18,10,22), fill=(0,0,0,0))
        d.line((11,18,10,20), fill=s[4])
        d.rectangle((4,14,5,15), fill=s[0])
        d.point((4,14), fill=s[4])
        d.point((15,16), fill=s[4])
        d.line((4,16,7,16), fill=s[3])
    elif name == 'barrel_assembly':
        # A diagonal complete tube with muzzle, gas collar and stepped chamber end.
        d.polygon([(2,23),(4,19),(8,18),(20,6),(20,3),(24,1),(29,6),(27,10),(24,10),(12,22),(11,27),(7,30)], fill=s[0])
        d.polygon([(4,23),(7,20),(10,20),(22,8),(22,5),(24,3),(27,6),(25,8),(23,8),(11,21),(10,25),(7,28)], fill=s[2])
        d.line((8,20,23,5), fill=s[4], width=2)
        d.line((10,22,25,7), fill=s[1], width=2)
        d.line((10,20,24,6), fill=s[3])
        # Muzzle opening and a brighter rim, not a solid rectangle.
        d.polygon([(23,2),(28,6),(27,8),(22,4)], fill=s[3])
        d.line((23,2,27,5), fill=s[5])
        d.line((24,4,26,6), fill=s[0], width=2)
        # Collar ribs make the thin component readable at inventory scale.
        for x,y in [(11,17),(14,14),(17,11)]:
            d.line((x-1,y-2,x+3,y+2), fill=s[0], width=2)
            d.line((x-1,y-3,x+1,y-1), fill=s[4])
        d.polygon([(4,22),(7,20),(10,23),(8,27)], fill=s[3])
        d.line((4,22,7,20), fill=s[5])
        d.line((6,25,8,23), fill=s[1])
        d.line((7,28,10,25), fill=s[0])
    elif name == 'furniture':
        # Separate shoulder stock and pistol grip in one assembly icon.
        d.polygon([(2,6),(5,4),(22,4),(25,6),(25,11),(20,11),(15,14),(12,19),(4,19),(2,17)], fill=s[0])
        d.polygon([(5,6),(21,6),(23,7),(23,9),(18,9),(13,12),(10,17),(5,17)], fill=s[2])
        d.line((5,6,21,6), fill=s[4])
        d.line((5,7,5,16), fill=s[3])
        d.polygon([(8,10),(15,10),(11,15),(8,15)], fill=s[0])
        d.polygon([(9,11),(12,11),(10,13),(9,13)], fill=(0,0,0,0))
        d.rectangle((2,7,4,17), fill=s[1])
        for y in range(8,17,3):d.line((2,y,4,y), fill=s[0])
        d.rectangle((20,6,22,7), fill=s[3])
        d.point((17,8), fill=s[5])
        d.polygon([(22,15),(27,15),(30,19),(26,28),(22,30),(16,27),(19,19),(18,17)], fill=s[0])
        d.polygon([(22,17),(26,17),(28,19),(24,27),(22,28),(18,26),(21,19),(20,18)], fill=s[2])
        d.line((22,17,26,17), fill=s[4])
        d.line((21,20,19,25), fill=s[3])
        for y in range(20,26,2):d.line((22,y,26-(y-20)//2,y+1), fill=s[0])
        d.line((20,27,23,28), fill=s[1])
    elif name == 'repair_kit':
        # Leather tool case, metal clasp and exposed wrench. No medical cross.
        d.rectangle((4,10,27,28), fill=l[0])
        d.polygon([(4,10),(7,7),(25,7),(28,10),(28,25),(25,29),(5,29),(3,27),(3,13)], fill=l[0])
        d.polygon([(5,11),(8,9),(24,9),(26,11),(26,25),(24,27),(6,27),(5,25)], fill=l[2])
        d.rectangle((6,16,25,25), fill=l[1])
        d.line((6,11,24,11), fill=l[4])
        d.line((6,12,6,24), fill=l[3])
        d.line((7,26,24,26), fill=l[2])
        for x in range(8,25,3):d.point((x,24), fill=l[3])
        d.rectangle((21,11,23,26), fill=l[0])
        d.rectangle((21,17,24,21), fill=s[0])
        d.rectangle((22,17,24,19), fill=s[4])
        d.point((23,18), fill=s[1])
        d.polygon([(9,8),(9,4),(12,2),(15,2),(17,4),(17,7),(15,9),(15,21),(13,23),(10,21),(11,10)], fill=s[0])
        d.polygon([(11,8),(10,5),(12,3),(12,6),(14,7),(16,5),(16,7),(14,9),(14,20),(12,21),(12,9)], fill=s[3])
        d.line((12,10,12,19), fill=s[5])
        d.point((13,20), fill=s[0])
        d.line((10,5,11,4), fill=s[4])
        d.line((15,8,15,9), fill=s[1])
        d.rectangle((6,14,8,15), fill=l[4])
    elif name == 'powder_charge':
        # Open paper portion with an exposed charcoal powder pile, tied copper seal.
        d.polygon([(8,3),(21,3),(25,8),(24,24),(28,27),(26,30),(5,30),(3,27),(7,23),(6,8)], fill=l[0])
        d.polygon([(9,5),(20,5),(23,9),(22,24),(24,27),(7,27),(9,23),(8,9)], fill=l[2])
        d.polygon([(9,5),(20,5),(22,9),(8,9)], fill=l[4])
        d.polygon([(10,6),(20,6),(21,8),(9,8)], fill=s[0])
        d.line((9,10,9,21), fill=l[3])
        d.line((21,10,21,23), fill=l[1])
        d.polygon([(11,11),(19,11),(20,17),(18,22),(11,21),(10,17)], fill='#d0b58a')
        d.polygon([(12,17),(14,14),(17,14),(19,18),(18,20),(12,20)], fill=s[0])
        d.line((13,17,15,15), fill=s[2])
        d.point((17,18), fill=s[3])
        # Loose granular foreground with deliberate clustered pixels.
        d.polygon([(4,26),(7,23),(10,24),(13,22),(17,24),(20,23),(23,26),(27,27),(25,29),(5,29)], fill=s[0])
        for box,c in [((6,25,8,26),s[2]),((10,25,12,27),s[1]),((13,24,15,25),s[3]),((17,26,19,27),s[2]),((21,25,22,26),s[1]),((24,27,25,28),s[2]),((8,28,9,28),s[3]),((14,28,16,28),s[1])]:d.rectangle(box,fill=c)
        d.rectangle((22,11,25,15), fill='#6d3421')
        d.rectangle((22,11,24,13), fill='#c15a36')
        d.point((22,11), fill='#fc9982')
    else:
        raise ValueError(name)
    return im


NAMES = ['powder_charge', 'receiver', 'barrel_assembly', 'furniture', 'repair_kit']


def generate(root, save=None):
    target = Path(root)/'assets/firearms/textures/item'
    target.mkdir(parents=True, exist_ok=True)
    for name in NAMES:
        sprite(name).save(target/f'{name}.png')


if __name__ == '__main__':
    generate(Path(__file__).resolve().parents[1]/'src/main/resources')
