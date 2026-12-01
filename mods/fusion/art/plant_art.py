"""Draw the 32 px fusion plant materials and build their vanilla cuboid models.

Run with Python and Pillow. --check compares all generated assets with the checkout.
"""

import argparse
import io
import json
import random
from pathlib import Path

from PIL import Image, ImageDraw

ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/ic2_fusion"
OUT = {}
STEEL = ["#273743", "#44545d", "#72868b", "#a5b4ad", "#ced5c5"]
DARK = ["#14262e", "#243740", "#3b5058", "#60757b", "#819499"]
COPPER = ["#4e3833", "#77473a", "#b86d47", "#d89559", "#f0be79"]
AQUA = ["#183f49", "#276571", "#448c93", "#83c0bc", "#bbdfca"]
GOLD = ["#534738", "#76603e", "#ac864f", "#cfac71", "#e9ce92"]
PURPLE = ["#353647", "#4f5067", "#767388", "#a29aab", "#c4bbc4"]
FACES = ("north", "east", "south", "west", "up", "down")


def png(name, im):
    stream = io.BytesIO()
    im.save(stream, format="PNG", optimize=True)
    OUT["textures/" + name + ".png"] = stream.getvalue()


def rect(d, coordinates, color):
    d.rectangle(coordinates, fill=color)


def bevel(d, box, colors, recessed=False):
    x, y, r, b = box
    light, shadow = (colors[0], colors[3]) if recessed else (colors[3], colors[0])
    rect(d, box, colors[2])
    d.line([(x, b - 1), (x, y), (r - 1, y)], fill=light)
    d.line([(x, b), (r, b), (r, y)], fill=shadow)


def plate(colors=STEEL):
    im = Image.new("RGB", (32, 32), colors[0])
    d = ImageDraw.Draw(im)
    bevel(d, (0, 0, 31, 31), colors)
    rect(d, (2, 2, 29, 29), colors[2])
    for x, y in [(3, 3), (27, 3), (3, 27), (27, 27)]:
        rect(d, (x, y, x + 1, y + 1), colors[1])
        d.point((x, y), fill=colors[4])
    return im, d


def port(d, cx, cy, radius, colors):
    for r, col in [
        (radius, DARK[0]),
        (radius - 1, colors[3]),
        (radius - 2, colors[1]),
        (radius - 3, DARK[0]),
    ]:
        if r < 1:
            continue
        cut = max(1, round(r * 0.4))
        d.polygon(
            [
                (cx - r + cut, cy - r),
                (cx + r - cut, cy - r),
                (cx + r, cy - r + cut),
                (cx + r, cy + r - cut),
                (cx + r - cut, cy + r),
                (cx - r + cut, cy + r),
                (cx - r, cy + r - cut),
                (cx - r, cy - r + cut),
            ],
            fill=col,
        )


def slats(d, box, horizontal=True):
    x, y, r, b = box
    bevel(d, box, DARK, recessed=True)
    if horizontal:
        for j in range(y + 2, b - 1, 3):
            rect(d, (x + 2, j, r - 2, j + 1), DARK[0])
            d.line((x + 2, j + 2, r - 2, j + 2), fill=DARK[3])
    else:
        for i in range(x + 2, r - 1, 3):
            rect(d, (i, y + 2, i + 1, b - 2), DARK[0])


def draw_shells():
    im, d = plate()
    bevel(d, (5, 5, 26, 26), STEEL)
    d.line([(6, 20), (10, 20), (13, 23), (25, 23)], fill=STEEL[1])
    d.line([(6, 21), (10, 21), (13, 24), (25, 24)], fill=STEEL[3])
    rect(d, (7, 8, 13, 9), DARK[1])
    d.line((15, 8, 18, 8), fill=STEEL[3])
    png("block/vessel", im)

    im, d = plate(DARK)
    # Windings reach both edges, preserving stripe registration across adjacent coil blocks.
    for j in range(0, 32, 4):
        rect(d, (0, j, 31, j + 2), COPPER[2])
        d.line((0, j, 31, j), fill=COPPER[3])
        d.line((0, j + 2, 31, j + 2), fill=COPPER[1])
    for x in (5, 23):
        bevel(d, (x, 0, x + 3, 31), DARK)
        for y in (4, 24):
            d.line((x + 1, y, x + 2, y), fill=STEEL[3])
    png("block/coil", im)

    im, d = plate(GOLD)
    bevel(d, (4, 5, 27, 26), DARK, recessed=True)
    for y in (8, 14, 20):
        bevel(d, (6, y, 25, y + 3), GOLD)
        d.line((7, y + 1, 23, y + 1), fill=GOLD[3])
    png("block/blanket", im)

    im, d = plate(PURPLE)
    port(d, 15, 15, 11, COPPER)
    port(d, 15, 15, 7, PURPLE)
    d.line([(11, 16), (14, 12), (18, 12), (15, 16), (18, 16), (13, 20)], fill=AQUA[3], width=2)
    png("block/recovery", im)

    im, d = plate()
    slats(d, (5, 7, 26, 22))
    for x in (8, 11, 14):
        d.point((x, 25), fill=STEEL[4])
    png("block/controller", im)

    im, d = plate(AQUA)
    bevel(d, (6, 3, 25, 28), DARK, recessed=True)
    for x in (10, 17):
        bevel(d, (x, 5, x + 4, 24), AQUA)
        rect(d, (x + 1, 11, x + 2, 22), AQUA[3])
    rect(d, (7, 25, 24, 26), AQUA[1])
    png("block/concentrator", im)

    im, d = plate()
    bevel(d, (4, 6, 27, 14), DARK)
    rect(d, (8, 9, 22, 10), STEEL[2])
    bevel(d, (4, 16, 27, 25), DARK)
    rect(d, (8, 19, 22, 20), STEEL[2])
    png("block/fuel_bench", im)


def instruments():
    im, d = plate(DARK)
    bevel(d, (3, 3, 28, 24), DARK, recessed=True)
    rect(d, (5, 5, 26, 22), "#14363c")
    for y in (8, 14, 20):
        d.line((6, y, 25, y), fill="#20474a")
    d.line(
        [(8, 12), (11, 8), (16, 8), (19, 12), (19, 15), (15, 19), (11, 19), (8, 16), (8, 12)], fill=AQUA[3]
    )
    d.line(
        [(11, 13), (13, 11), (15, 11), (16, 13), (16, 15), (14, 16), (12, 16), (11, 15), (11, 13)],
        fill=AQUA[2],
    )
    for j, color in enumerate((AQUA[4], AQUA[2], GOLD[3])):
        rect(d, (22, 8 + j * 4, 25 - j, 9 + j * 4), color)
    for x, color in [(6, AQUA[3]), (10, GOLD[2]), (22, DARK[3])]:
        rect(d, (x, 27, x + 2, 28), color)
    png("block/controller_front", im)

    im, d = plate(DARK)
    bevel(d, (3, 6, 18, 24), STEEL, recessed=True)
    for x in range(5, 17, 4):
        for y in range(9, 22, 4):
            rect(d, (x, y, x + 2, y + 2), DARK[1])
            d.line((x, y, x + 2, y), fill=STEEL[3])
    port(d, 24, 12, 4, COPPER)
    rect(d, (21, 19, 26, 22), AQUA[3])
    png("block/keys", im)

    im, d = plate(AQUA)
    bevel(d, (5, 4, 14, 26), DARK, recessed=True)
    rect(d, (8, 6, 10, 23), DARK[0])
    rect(d, (8, 13, 10, 23), AQUA[3])
    for y in range(7, 24, 4):
        d.line((12, y, 13, y), fill=STEEL[4])
    port(d, 22, 11, 6, STEEL)
    d.line((22, 11, 24, 8), fill=GOLD[4])
    for y in (19, 22, 25):
        d.line((18, y, 26, y), fill=DARK[1])
    png("block/concentrator_front", im)

    im, d = plate()
    bevel(d, (3, 7, 28, 23), DARK, recessed=True)
    rect(d, (5, 9, 26, 20), DARK[0])
    for x in (7, 12, 17):
        bevel(d, (x, 11, x + 2, 19), COPPER)
    rect(d, (5, 23, 27, 25), GOLD[2])
    for x in (5, 12, 19):
        d.line((x + 3, 23, x + 1, 25), fill=DARK[0], width=2)
    png("block/fuel_bench_front", im)

    im, d = plate()
    port(d, 15, 15, 11, AQUA)
    for x in (12, 16, 20):
        d.line((x, 12, x - 2, 18), fill=AQUA[1])
    png("block/coupling", im)

    # Small cuboids sample these tiles at a common two pixels per model unit.
    for name, shades in [
        ("frame", DARK),
        ("alloy", STEEL),
        ("copper", COPPER),
        ("insulator", GOLD),
        ("enamel", AQUA),
        ("inductor", PURPLE),
    ]:
        im = Image.new("RGB", (32, 32), shades[2])
        d = ImageDraw.Draw(im)
        rng = random.Random(name)
        for _ in range(9):
            x, y = rng.randrange(3, 28), rng.randrange(3, 29)
            mix = tuple(
                (a * 3 + b) // 4 for a, b in zip(bytes.fromhex(shades[2][1:]), bytes.fromhex(shades[3][1:]))
            )
            d.line((x, y, x + rng.randrange(1, 4), y), fill=mix)
        d.line((0, 0, 31, 0), fill=shades[3])
        d.line((0, 1, 0, 31), fill=shades[3])
        png("block/" + name, im)


def cartridge(full):
    im = Image.new("RGBA", (32, 32))
    d = ImageDraw.Draw(im)
    d.polygon([(3, 10), (16, 4), (28, 8), (29, 21), (15, 29), (3, 24)], fill=DARK[0])
    d.polygon([(4, 11), (16, 6), (27, 9), (14, 15)], fill=STEEL[3])
    d.polygon([(5, 11), (16, 7), (25, 9), (14, 14)], fill=DARK[0])
    if full:
        for x, y, col in [(7, 10, AQUA), (12, 10, COPPER), (17, 10, AQUA)]:
            d.polygon(
                [(x, y - 5), (x + 2, y - 6), (x + 4, y - 5), (x + 4, y), (x + 2, y + 1), (x, y)], fill=col[0]
            )
            rect(d, (x + 1, y - 4, x + 3, y - 1), col[2])
            d.line((x + 1, y - 3, x + 1, y - 1), fill=col[4])
            d.line((x + 1, y - 5, x + 3, y - 5), fill=col[3])
    else:
        for x in (10, 15, 20):
            d.line((x, 10, x + 2, 9), fill=DARK[2])
    d.polygon([(4, 12), (13, 16), (13, 26), (4, 23)], fill=STEEL[1])
    d.polygon([(15, 16), (27, 10), (27, 20), (15, 27)], fill=STEEL[2])
    d.line((16, 16, 26, 11), fill=STEEL[4])
    d.line((16, 24, 26, 19), fill=DARK[1])
    d.line((17, 19, 24, 16), fill=AQUA[3] if full else DARK[2], width=2)
    d.line((5, 15, 12, 18), fill=COPPER[3] if full else STEEL[3], width=2)
    rect(d, (7, 19, 10, 21), DARK[1])
    d.point((5, 22), fill=STEEL[3])
    png("item/" + ("fuel_box" if full else "empty_box"), im)


def cuboid(bounds, material, panels=None):
    x, y, z, a, b, c = bounds
    sizes = {
        "north": (a - x, b - y),
        "south": (a - x, b - y),
        "east": (c - z, b - y),
        "west": (c - z, b - y),
        "up": (a - x, c - z),
        "down": (a - x, c - z),
    }
    faces = {}
    boundary = {"north": z, "west": x, "down": y, "east": 16 - a, "south": 16 - c, "up": 16 - b}
    for side in FACES:
        panel = (panels or {}).get(side)
        uv = [0, 0, 16, 16] if panel else [0, 0, *sizes[side]]
        faces[side] = {"uv": uv, "texture": "#" + (panel or material)}
        if boundary[side] == 0:
            faces[side]["cullface"] = side
    return {"from": [x, y, z], "to": [a, b, c], "faces": faces}


def model(name, elements, particle):
    textures = {f["texture"][1:] for e in elements for f in e["faces"].values()}
    tex = {name: "ic2_fusion:block/" + name for name in sorted(textures)}
    tex["particle"] = "ic2_fusion:block/" + particle
    obj = {"parent": "minecraft:block/block", "textures": tex, "elements": elements}
    # One face per line makes changes to individual UVs readable in the source tree.
    header = json.dumps({"parent": obj["parent"], "textures": tex}, indent=2)[:-2]
    rows = []
    for element in elements:
        rotation = f', "rotation": {json.dumps(element["rotation"])}' if "rotation" in element else ""
        lines = [f'    {{"from": {element["from"]}, "to": {element["to"]}{rotation}, "faces": {{']
        for side, face in element["faces"].items():
            lines.append(f'      "{side}": {json.dumps(face)},')
        lines[-1] = lines[-1][:-1]
        rows.append("\n".join(lines) + "\n    }}")
    OUT["models/block/" + name + ".json"] = (
        header + ',\n  "elements": [\n' + ",\n".join(rows) + "\n  ]\n}\n"
    ).encode()


def shell_models():
    for name, rim in [
        ("vessel", "alloy"),
        ("coil", "frame"),
        ("blanket", "insulator"),
        ("recovery", "inductor"),
    ]:
        sides = {face: name for face in FACES}
        if name == "coil":
            # Flat side faces keep the exposed horizontal copper turns aligned.
            parts = [cuboid((0, 0.15, 0, 16, 15.85, 16), "frame", sides)]
            for x in (2.5, 11.5):
                for y, b in [(0, 0.15), (15.85, 16)]:
                    parts.append(cuboid((x, y, 0, x + 2, b, 16), rim))
        else:
            parts = [cuboid((0.25, 0, 0.25, 15.75, 16, 15.75), rim, {"up": name, "down": name})]
            for bounds, face in [
                ((1, 0.5, 0, 15, 15.5, 0.25), "north"),
                ((1, 0.5, 15.75, 15, 15.5, 16), "south"),
                ((0, 0.5, 1, 0.25, 15.5, 15), "west"),
                ((15.75, 0.5, 1, 16, 15.5, 15), "east"),
            ]:
                parts.append(cuboid(bounds, rim, {face: name}))
        model(name, parts, name)


def machine_models():
    b = cuboid
    parts = [
        b((0, 0, 0, 16, 2, 16), "frame"),
        b(
            (0.5, 2, 1.5, 15.5, 10, 15.5),
            "alloy",
            {"north": "controller", "east": "controller", "west": "controller", "south": "controller"},
        ),
        b((0, 10, 0, 16, 11, 16), "frame"),
        b((1, 11, 0.5, 15, 11.5, 4.4), "alloy", {"up": "keys"}),
        b((2, 11, 10, 14, 13, 14), "frame"),
        b((3, 13, 12, 13, 14, 14), "frame"),
    ]
    screen = [
        b((1, 12.5, 5, 15, 13.5, 15), "frame", {"up": "controller_front"}),
        b((0.25, 12.5, 5, 1, 14, 15), "alloy"),
        b((15, 12.5, 5, 15.75, 14, 15), "alloy"),
    ]
    parts[3]["faces"]["up"]["rotation"] = 180
    screen[0]["faces"]["up"]["rotation"] = 180
    for part in screen:
        part["rotation"] = {"origin": [8, 13, 10], "axis": "x", "angle": -22.5}
    model("controller", parts + screen, "controller")

    parts = [
        b((0, 0, 0, 16, 2, 16), "frame", {"down": "coupling"}),
        b(
            (0.5, 2, 0.5, 15.5, 7.5, 15.5),
            "enamel",
            {
                "north": "concentrator_front",
                "south": "concentrator",
                "west": "concentrator",
                "east": "concentrator",
            },
        ),
        b((0, 7.5, 0, 16, 8.5, 16), "alloy"),
    ]
    # Three stepped widths approximate rounded vessels. The clamp replaces a slice
    # of the shell so its surface never coincides with the painted tank wall.
    for x in (1, 8.5):
        for y, h, inset, metal in [
            (8.5, 1, 0.25, "frame"),
            (9.5, 3.5, 0, "enamel"),
            (13, 1, 0, "alloy"),
            (14, 1, 0.35, "enamel"),
            (15, 0.5, 0.8, "alloy"),
        ]:
            parts.extend(
                [
                    b((x + 1 + inset, y, 2 + inset, x + 5.5 - inset, y + h, 14 - inset), metal),
                    b((x + inset, y, 3 + inset, x + 1 + inset, y + h, 13 - inset), metal),
                    b((x + 5.5 - inset, y, 3 + inset, x + 6.5 - inset, y + h, 13 - inset), metal),
                ]
            )
        parts.append(b((x + 1.6, 9.5, 1.75, x + 4.9, 13, 2), "frame", {"north": "concentrator"}))
    parts += [b((4, 15.5, 6, 12, 16, 10), "alloy", {"up": "coupling"})]
    model("concentrator", parts, "concentrator")

    parts = [
        b((0, 0, 0, 16, 1.5, 16), "frame"),
        b(
            (0.5, 1.5, 1, 15.5, 9.5, 15.5),
            "alloy",
            {"north": "fuel_bench_front", "south": "coupling", "west": "fuel_bench", "east": "fuel_bench"},
        ),
        b((0, 9.5, 0, 16, 11, 16), "frame"),
        b((1, 11, 1, 15, 11.5, 15), "alloy"),
        b((1.5, 11.5, 9, 14.5, 12, 14), "frame"),
        b((2, 12, 9, 4, 15.5, 14), "copper"),
        b((12, 12, 9, 14, 15.5, 14), "copper"),
        b((2, 15.5, 9, 14, 16, 14), "frame"),
        b((6.5, 14, 10, 9.5, 15.5, 13), "alloy"),
        b((6, 12, 9.5, 10, 12.5, 13.5), "insulator"),
    ]
    for x in (2, 5, 8):
        parts.append(b((x, 11.5, 3, x + 1.5, 12.5, 6), "enamel"))
    model("fuel_bench", parts, "fuel_bench")


def verify_model_links():
    """Walk the same blockstate/item references used by the resource loader."""
    for path in ASSETS.glob("models/block/*.json"):
        name = path.stem
        block_model = "ic2_fusion:block/" + name
        variants = json.loads((ASSETS / "blockstates" / (name + ".json")).read_text())["variants"]
        item = json.loads((ASSETS / "items" / (name + ".json")).read_text())
        assert all(variant["model"] == block_model for variant in variants.values()), name
        assert item["model"]["model"] == block_model, name
        model_data = json.loads(path.read_text())
        assert all(value.startswith("ic2_fusion:block/") for value in model_data["textures"].values()), name
        for value in model_data["textures"].values():
            assert (ASSETS / "textures" / (value.split(":")[1] + ".png")).is_file(), value
        for elem in model_data["elements"]:
            assert all(0 <= a < b <= 16 for a, b in zip(elem["from"], elem["to"])), (name, elem)
            for face in elem["faces"].values():
                assert face["texture"].removeprefix("#") in model_data["textures"], (name, face)
                assert all(0 <= v <= 16 for v in face["uv"]), (name, face)
    for name in ("fuel_box", "empty_box"):
        item = json.loads((ASSETS / "items" / (name + ".json")).read_text())
        assert item["model"]["model"] == "ic2_fusion:item/" + name
        model_data = json.loads((ASSETS / "models/item" / (name + ".json")).read_text())
        assert model_data["textures"]["layer0"] == "ic2_fusion:item/" + name


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    draw_shells()
    instruments()
    cartridge(False)
    cartridge(True)
    shell_models()
    machine_models()
    for filename, data in OUT.items():
        path = ASSETS / filename
        if args.check:
            if not path.exists() or path.read_bytes() != data:
                raise SystemExit(f"Asset differs: {path}")
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(data)
    if args.check:
        verify_model_links()
    print(f"{len(OUT)} fusion art assets {'verified' if args.check else 'written'}")


if __name__ == "__main__":
    main()
