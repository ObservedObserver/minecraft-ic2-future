"""Pixel art and shared Minecraft models for the fixed emplacement. The operator faces +Z."""
import math
import random

from PIL import Image, ImageDraw, ImageColor
from ammunition_assets import COLORS as COPPER


# Sixteen 32 px tiles share the block atlas so the deployed and item models sample identical pixels.
COLORS = {
    "paint": (86, 102, 84), "shadow_paint": (59, 74, 65), "rim": (125, 139, 115), "steel": (78, 91, 101),
    "blue": (51, 64, 76), "edge": (119, 134, 139), "black": (32, 40, 46), "grip": (75, 55, 44),
    "copper": ImageColor.getrgb(COPPER[2]), "tip": ImageColor.getrgb(COPPER[1]), "link": (82, 91, 97), "rubber": (45, 47, 44),
    "tin": (83, 100, 77), "cover": (79, 92, 94), "panel": (60, 72, 83), "bore": (43, 49, 54),
}
TILE = {name: i for i, name in enumerate(COLORS)}


def atlas(root):
    image = Image.new("RGB", (128, 128))
    rng = random.Random(2815)
    for name, base in COLORS.items():
        tile = Image.new("RGB", (32, 32), base)
        pen = ImageDraw.Draw(tile)

        def shade(delta):
            return tuple(max(0, min(255, v + delta)) for v in base)

        for _ in range(70):
            x, y = rng.randrange(32), rng.randrange(32)
            pen.line((x, y, x + rng.randrange(1, 4), y), fill=shade(rng.choice((-6, -4, 4, 6))))
        if name in ("copper", "tip"):
            # The voxel faces sample the top-left corner of the tile at close range.
            pen.line((0, 0, 0, 31), fill=COPPER[3] if name == "copper" else COPPER[2])
            pen.line((3, 0, 3, 31), fill=COPPER[1] if name == "copper" else COPPER[0])
        if name in ("grip", "rubber"):
            for y in range(2, 32, 4):
                pen.line((0, y, 31, y), fill=shade(-14))
                pen.line((0, y+1, 31, y+1), fill=shade(6))
        if name in ("tin", "cover", "panel"):
            pen.rectangle((1, 1, 30, 30), outline=shade(-21))
            pen.line((2, 29, 2, 2, 29, 2), fill=shade(19))
            for x, y in ((4, 4), (26, 4), (4, 26), (26, 26)):
                pen.rectangle((x, y, x+1, y+1), fill=shade(-20))
                pen.point((x, y), fill=shade(37))
        if name == "tin":
            # A cream chevron and a narrow ochre identification stripe on the box wall.
            pen.rectangle((6, 8, 25, 10), fill=(171, 136, 72))
            for x in (9, 15):
                pen.polygon([(x, 16), (x+3, 16), (x+6, 20), (x+3, 24), (x, 24), (x+3, 20)],
                            fill=(198, 193, 154))
        if name == "cover":
            for y in (8, 12, 16, 20):
                pen.line((7, y, 24, y), fill=shade(-17))
                pen.line((8, y+1, 24, y+1), fill=shade(11))
        if name == "panel":
            for x in (9, 14, 19):
                pen.line((x, 9, x+2, 9, x+5, 19), fill=shade(-22), width=2)
                pen.line((x+2, 11, x+5, 20), fill=shade(9))
        if name == "bore":
            pen.rounded_rectangle((4, 4, 27, 27), radius=7, fill=shade(23))
            pen.rounded_rectangle((6, 6, 25, 25), radius=6, fill=(29, 33, 37))
            pen.rounded_rectangle((9, 9, 22, 22), radius=4, fill=(15, 19, 22))
        index = TILE[name]
        image.paste(tile, (index % 4 * 32, index // 4 * 32))
    path = root / "assets/firearms/textures/block/heavy_machine_gun.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


def part(name, lo, hi, material, *, panels=None, rotation=None, tiles=TILE):
    dx, dy, dz = (b-a for a, b in zip(lo, hi))
    faces = {}
    for face, width, height in (("north", dx, dy), ("south", dx, dy), ("east", dz, dy),
                                ("west", dz, dy), ("up", dx, dz), ("down", dx, dz)):
        graphic = (panels or {}).get(face)
        slot = tiles[graphic or material]
        u, v = slot % 4 * 4, slot // 4 * 4
        w, h = (4, 4) if graphic else (min(4, width*.34), min(4, height*.34))
        faces[face] = {"texture": "#sheet", "uv": [u, v, round(u+w, 3), round(v+h, 3)]}
    element = {"name": name, "from": list(lo), "to": list(hi), "faces": faces}
    if rotation:
        axis, angle, origin = rotation
        element["rotation"] = {"origin": origin, "axis": axis, "angle": angle}
    return element


def pedestal():
    parts = [part("centre boss", [5.9, 7, 5.9], [10.1, 16.2, 10.1], "steel"),
             part("lower collar", [5, 8.9, 5], [11, 10.4, 11], "shadow_paint")]
    # Four inclined legs run up from the shoes to the collar, leaving daylight between them.
    for axis in ("x", "z"):
        for side in (-1, 1):
            foot = 8 + side*5.9

            def coords(c, y, lateral):
                return [c, y, lateral] if axis == "z" else [lateral, y, c]

            def leg(name, c0, y0, l0, c1, y1, l1, material, tilt=False):
                rotation = (axis, side*(22.5 if axis == "z" else -22.5), coords(foot, 1, 8)) if tilt else None
                return part(name, coords(c0, y0, l0), coords(c1, y1, l1), material, rotation=rotation)

            outer = foot+side*1.05
            def facing_plate(name, y0, y1, half_width, finish):
                c0, c1 = sorted((outer, outer+side*.14))
                return leg(name, c0, y0, 8-half_width, c1, y1, 8+half_width, finish, True)

            parts.extend([leg("rubber shoe", foot-1.85, 0, 5.9, foot+1.85, 1.0, 10.1, "rubber"),
                          leg("shoe cap", foot-1.7, 1, 6.1, foot+1.7, 1.6, 9.9, "steel"),
                          leg("splayed leg", foot-1.05, 1, 6.85, foot+1.05, 12.1, 9.15, "paint", True),
                          leg("wear band", foot-1.15, 3.3, 6.7, foot+1.15, 4.15, 9.3, "rim", True),
                          facing_plate("pressed leg rib", 4.5, 9.9, .52, "shadow_paint"),
                          facing_plate("shoe pin", 2, 2.7, .41, "edge")])
    # Stepped corners give the turntable a round silhouette in block geometry.
    for low, high, width, finish in ((10.75, 12.4, 8.8, "shadow_paint"), (12.4, 13.1, 8.3, "edge"),
                                     (13.1, 14.7, 7.8, "paint"), (14.7, 15.5, 6.2, "black")):
        r = width/2
        for x0, x1, z0, z1 in ((-r, r, -r+.95, r-.95),
                               (-r+1.1, r-1.1, -r, -r+.95), (-r+1.1, r-1.1, r-.95, r)):
            parts.append(part("turntable", [8+x0, low, 8+z0], [8+x1, high, 8+z1], finish))
    return parts


def upper_body():
    parts = []

    def add(name, lo, hi, material, **kwargs):
        parts.append(part(name, lo, hi, material, **kwargs))

    add("saddle", [5.55, 3.5, 5.9], [10.45, 6.5, 10.1], "blue")
    add("lower receiver", [5.85, 5.5, 1.8], [10.15, 7.1, 13.2], "blue")
    add("receiver", [5.35, 6.9, 1.7], [10.65, 10.1, 13.5], "steel", panels={"east": "panel", "west": "panel"})
    add("case opening", [10.64, 8.05, 7.1], [10.76, 9.65, 10.35], "black")
    add("case opening lip", [10.66, 9.65, 6.95], [10.93, 9.94, 10.51], "edge")
    add("cover lip", [5.15, 10.1, 2.2], [10.85, 10.55, 12.7], "shadow_paint")
    add("top cover", [5.65, 10.55, 2.5], [10.35, 11.1, 12.2], "paint")
    add("cover crown", [6.13, 11.1, 4.15], [9.87, 11.38, 10.92], "paint", panels={"up": "cover"})
    add("cover hinge", [5.3, 10.55, 11.2], [10.7, 11.35, 12.0], "steel")
    for x in (5.1, 10.3):
        add("saddle ear", [x, 4.8, 6.4], [x+.6, 7.5, 9.7], "paint")
        add("pivot cap", [x-.15, 6.6, 7.2], [x+.75, 7.5, 8.8], "edge")
    add("rear crossbar", [3.95, 7.0, -.2], [12.05, 8.1, 1.0], "steel")
    add("rear bridge", [6.6, 7.15, .55], [9.4, 9.1, 1.8], "shadow_paint")
    for x in (4.0, 10.7):
        add("wood grip", [x, 5.1, -1.35], [x+1.3, 8.8, .25], "grip",
            rotation=("x", -12, [x+.65, 8.05, -.2]))
        add("grip cap", [x-.08, 8.4, -1.35], [x+1.38, 8.9, .25], "black")
    add("rear notch", [6.65, 11.0, 3.0], [9.35, 11.25, 3.7], "blue")
    for x in (6.6, 8.8):
        add("sight wing", [x, 11.25, 2.95], [x+.60, 11.98, 3.8], "black")
        add("pale notch tip", [x+.12, 11.94, 2.92], [x+.48, 12.04, 3.18], "rim")

    add("forward shoulder", [6.05, 6.75, 13.1], [9.95, 10.15, 14.9], "blue")
    add("inner silhouette", [7.22, 7.72, 14.6], [8.78, 9.28, 28.6], "black")
    # Edge rails and three bridges outline the open shroud. The slots show actual sky between rails.
    for x in (6.5, 8.85):
        for y, finish in ((7.1, "steel"), (9.35, "edge")):
            add("shroud rail", [x, y, 14.5], [x+.65, y+.5, 24.75], finish)
    for z in (14.9, 18.7, 22.5):
        add("shroud bridge", [6.35, 7.15, z], [9.65, 9.85, z+.95], "blue")
    add("front band", [6.55, 7.1, 24.35], [9.45, 9.85, 25.3], "steel")
    add("front bead base", [7.15, 9.65, 24.2], [8.85, 10.12, 25.42], "blue")
    add("front bead", [7.76, 10.1, 24.48], [8.24, 11.35, 25.03], "rim")
    add("muzzle collar", [6.82, 7.32, 27.65], [9.18, 9.68, 28.55], "edge")
    add("muzzle", [6.7, 7.47, 28.55], [9.3, 9.53, 30.55], "blue", panels={"south": "bore"})
    add("muzzle top bevel", [7.03, 9.53, 28.55], [8.97, 9.8, 30.55], "steel")
    add("muzzle lower bevel", [7.03, 7.2, 28.55], [8.97, 7.47, 30.55], "black")

    add("box bracket", [2.65, 5.25, 4.6], [5.9, 6.15, 9.85], "blue")
    add("ammo tin", [-.65, 3.35, 4.1], [3.45, 8.55, 11.35], "paint", panels={"west": "tin", "north": "tin"})
    add("tin lower hem", [-.8, 3.22, 3.94], [3.6, 3.68, 11.51], "shadow_paint")
    add("tin lid", [-.88, 8.5, 3.88], [3.68, 9.05, 11.57], "rim")
    for z in (4.95, 9.85):
        add("tin clasp", [-1.0, 7.65, z], [-.75, 8.84, z+.6], "blue")
    for i, y in enumerate((8.95, 9.22, 9.45, 9.55, 9.5, 9.4)):
        parts.extend(fed_link(1.15 + i*.86, y))
    return parts


def fed_link(x, y):
    return [part("visible belt", [x, y, 5.4], [x+.67, y+.60, 8.65], "copper"),
            part("copper end", [x+.10, y+.08, 8.65], [x+.57, y+.51, 9.20], "tip"),
            part("belt binding", [x-.05, y-.04, 6.2], [x+.75, y+.65, 6.94], "link")]


def loose_belt():
    parts = []
    for i in range(7):
        x = 1.1 + i*1.94
        y = round(5.1 + abs(i-3)**1.55*.43, 2)
        z = round(5.1 + math.sin(i*.85)*.7, 2)
        # Open rectangular links, connected along their backs. The holes remain visible in the GUI.
        parts.extend([part("spine", [x, y, z], [x+2.05, y+.65, z+.68], "blue"),
                      part("loop left", [x, y, z+.68], [x+.48, y+.67, z+4.6], "link"),
                      part("loop right", [x+1.27, y, z+.68], [x+1.75, y+.67, z+4.6], "steel"),
                      part("return", [x, y, z+4.6], [x+1.75, y+.7, z+5.3], "edge")])
    return parts


def generate(root, save):
    atlas(root)
    texture = "firearms:block/heavy_machine_gun"
    def model(path, parts, **extra):
        save("assets/firearms/models/"+path+".json",
             {"textures": {"sheet": texture, "particle": texture}, "elements": parts, **extra})

    base, upper = pedestal(), upper_body()
    model("block/heavy_machine_gun", base)
    fork_parts = {"saddle", "saddle ear", "pivot cap"}
    cradle = [p for p in upper if p["name"] in fork_parts]
    head = [p for p in upper if p["name"] not in fork_parts]
    model("item/heavy_machine_gun_upper", head)
    fixed = {"box bracket", "ammo tin", "tin lower hem", "tin lid", "tin clasp"}
    link_names = {piece["name"] for piece in fed_link(8, 8)}
    groups = {"cradle": cradle,
              "receiver": [p for p in head if p["name"] not in fixed | link_names],
              "saddle": [p for p in head if p["name"] in fixed],
              "link": fed_link(8, 8)}
    for group, parts in groups.items():
        path = "item/heavy_machine_gun_" + group
        model(path, parts)
        save("assets/firearms/items/heavy_machine_gun_"+group+".json",
             {"model": {"type": "minecraft:model", "model": "firearms:"+path}})
    raised = []
    for element in upper:
        def lift(point):
            return [point[0], round(point[1]+12, 3), point[2]]
        item_part = {**element, "from": lift(element["from"]), "to": lift(element["to"])}
        if "rotation" in element:
            rotation = element["rotation"]
            item_part["rotation"] = {**rotation, "origin": lift(rotation["origin"])}
        raised.append(item_part)
    model("item/heavy_machine_gun", base+raised, parent="minecraft:block/block",
          display={"gui": {"rotation": [22, 133, 0], "translation": [0, -1.5, 0], "scale": [.56]*3}})
    model("item/ammo_belt", loose_belt(), parent="minecraft:block/block",
          display={"gui": {"rotation": [52, 16, -18], "translation": [0, 1, 0], "scale": [.98]*3}})
