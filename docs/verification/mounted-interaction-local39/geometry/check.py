"""Check the deployed heavy gun meshes against local38 and sample their attachment throughout recoil."""
from collections import Counter
from itertools import product
import json
import math
from pathlib import Path
import re
import subprocess

ROOT = Path(__file__).resolve().parents[4]
MODELS = Path("mods/firearms/src/main/resources/assets/firearms/models")
CLIENT = ROOT / "mods/firearms/src/main/java/dev/firearms/client"
REFERENCE = "a191b36c4d5648b5b8d5c3eacc77db6cd5f55e6c"
BASE = "block/heavy_machine_gun.json"
UPPER = "item/heavy_machine_gun_upper.json"
CRADLE = "item/heavy_machine_gun_cradle.json"
RECEIVER = "item/heavy_machine_gun_receiver.json"
SADDLE = "item/heavy_machine_gun_saddle.json"
LINK = "item/heavy_machine_gun_link.json"
ITEM = "item/heavy_machine_gun.json"


def model(name, previous=False):
    path = MODELS / name
    if previous:
        return json.loads(subprocess.check_output(["git", "show", f"{REFERENCE}:{path}"], cwd=ROOT))
    return json.loads((ROOT / path).read_bytes())


def shifted(element, offset):
    def move(point):
        return [round(v + delta, 6) for v, delta in zip(point, offset)]

    element = {**element, "from": move(element["from"]), "to": move(element["to"])}
    if "rotation" in element:
        rotation = element["rotation"]
        element["rotation"] = {**rotation, "origin": move(rotation["origin"])}
    return json.dumps(element, sort_keys=True)


def posed(names, previous=False):
    pieces = Counter()
    for name in names:
        offset = (0, 0, 0) if name == BASE else (0, 12, 0)
        for element in model(name, previous)["elements"]:
            pieces[shifted(element, offset)] += 1
    return pieces


def named(model_name, part_name):
    return [p for p in model(model_name)["elements"] if p["name"] == part_name]


def contains(box, point):
    return all(a <= p <= b for a, p, b in zip(box["from"], point, box["to"]))


def rotate_x(p, degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    x, y, z = p
    return x, c*y-s*z, s*y+c*z


def rotate_y(p, degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    x, y, z = p
    return c*x+s*z, y, -s*x+c*z


def check():
    # Minecraft item models are centred on (8,8,8). At the fixed 1.25-block pivot their Y offset is 12.
    neutral = posed([BASE, UPPER], previous=True)
    assert neutral == posed([BASE, CRADLE, UPPER])
    rigid = posed([BASE, SADDLE, RECEIVER], previous=True)
    assert rigid == posed([BASE, CRADLE, SADDLE, RECEIVER])
    assert model(ITEM) == model(ITEM, previous=True)

    renderer = (CLIENT / "HeavyMachineGunRenderer.java").read_text()
    common = (CLIENT.parent / "MountedGunTarget.java").read_text()
    height = float(re.search(r"PIVOT_HEIGHT\s*=\s*([\d.]+)", common)[1])
    hinge_y = float(re.search(r"HEAVY_HINGE = new Vec3\(0, \(([\d.]+) - 8\) / 16, 0\)", common)[1])
    assert height == 1.25
    travel = float(re.search(r"RECOIL_TRAVEL\s*=\s*([\d.]+)f", renderer)[1])
    rise = float(re.search(r"pose.translate\(0,([\d.]+)f\*kick,-RECOIL_TRAVEL\*kick\)", renderer)[1])
    kick_angle = float(re.search(r"pose.rotateDegrees\(Axis.XP,-([\d.]+)f\*kick\)", renderer)[1])
    y_match = re.search(r"float\[\] LINK_HEIGHT = \{([^}]+)\}", renderer)
    link_heights = [float(n.strip().rstrip("f")) for n in y_match[1].split(",")]
    x_match = re.search(r"float x=([\d.]+)f\+([\d.]+)f\*t;", renderer)
    link_x, spacing = map(float, x_match.groups())
    static_links = [piece for piece in model(UPPER)["elements"] if piece["name"] in
                    {"visible belt", "copper end", "belt binding"}]
    idle_links = Counter(shifted(p, (0, 0, 0)) for p in static_links)
    unit_link = model(LINK)["elements"]

    for phase in (0, 1):
        moving_links = Counter()
        for i in range(len(link_heights)-1):
            x = link_x + spacing*(i+phase)
            y = link_heights[i+phase]
            for p in unit_link:
                k = shifted(p, (x-8, y-8, 0))
                hidden = (phase == 0 and i == 0) or (phase == 1 and i == len(link_heights)-2)
                if hidden:
                    host = model(SADDLE if phase == 0 else RECEIVER)["elements"]
                    # The initial link spans the rim seam. The tin and lid meet here.
                    for corner in product(*zip(json.loads(k)["from"], json.loads(k)["to"])):
                        assert any(contains(h, corner) for h in host)
                else:
                    moving_links[k] += 1
        assert moving_links == idle_links

    caps = named(CRADLE, "pivot cap")
    body, = named(RECEIVER, "receiver")
    ears = named(CRADLE, "saddle ear")
    saddle, = named(CRADLE, "saddle")
    boss, = named(BASE, "centre boss")
    assert len(caps) == len(ears) == 2
    assert [part["name"] for part in model(CRADLE)["elements"]] == [
        "saddle", "saddle ear", "pivot cap", "saddle ear", "pivot cap"]
    saddle_contact = (8, 4, 8)
    assert contains(saddle, saddle_contact) and contains(boss, (8, 16, 8))
    pins = []
    for cap, ear in zip(caps, ears):
        lo, hi = cap["from"], cap["to"]
        center = tuple((a+b)/2 for a, b in zip(lo, hi))
        assert math.isclose(center[1], hinge_y) and math.isclose(center[2], 8)
        # Pick a point on each cap axis inside the respective ear and receiver.
        pin = (max(lo[0], ear["from"][0], body["from"][0]) + .08, center[1], center[2])
        assert contains(cap, pin) and contains(ear, pin) and contains(body, pin)
        assert all(max(a,b) < min(c,d) for a,b,c,d in zip(
            saddle["from"], ear["from"], saddle["to"], ear["to"]))
        pins.append(pin)
    yaws = range(-180, 181, 15)
    pitches = range(-90, 91, 5)
    strokes = range(101)
    margin = math.inf
    error = 0
    for yaw, pitch in product(yaws, pitches):
        for pin in pins:
            relative = (pin[0]-8, pin[1]-hinge_y, pin[2]-8)
            yaw_only = rotate_y(relative, -yaw)
            pitched = rotate_y(rotate_x(relative, pitch), -yaw)
            error = max(error, math.dist(yaw_only, pitched)/16)
    for step in strokes:
        kick = step/100
        for pin in pins:
            # Undo the recoil transform at the fixed pin and test against the actual receiver cuboid.
            q = rotate_x((pin[0]-8, pin[1]-8-16*rise*kick, pin[2]-8+16*travel*kick), kick_angle*kick)
            point = tuple(i+8 for i in q)
            assert contains(body, point)
            margin = min(margin, min(min(p-a,b-p) for p,a,b in zip(point,body["from"],body["to"]))/16)
    assert error < 1e-12 and margin > 0
    return {"local38_reference": REFERENCE, "neutral_geometry_matched_elements_including_faces_and_uvs": neutral.total(),
            "matching_rigid_elements_in_cycling_model": rigid.total(), "inventory_model_unchanged": True,
            "cradle_elements": len(model(CRADLE)["elements"]), "visible_belt_links_at_both_cycle_ends": len(idle_links)//len(unit_link),
            "hidden_end_links_checked_against_geometry": 2, "world_hinge_height_above_block": height+(hinge_y-8)/16,
            "yaw_pitch_combinations": len(yaws)*len(pitches), "recoil_samples_per_pin": len(strokes),
            "largest_pin_drift_blocks": error, "minimum_pin_to_receiver_surface_blocks": round(margin, 8)}


if __name__ == "__main__":
    print(json.dumps(check(), indent=2))
