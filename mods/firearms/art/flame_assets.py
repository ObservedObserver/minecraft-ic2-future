"""Block-built blaze nozzle and removable iron reservoir, using the firearms palette."""
import json


def box(name, lo, hi, color):
    face = {"texture": "#body", "uv": [color * 2, 1, color * 2 + 1.9, 7]}
    return {"name": name, "from": lo, "to": hi,
            "faces": {side: face for side in ("north", "south", "east", "west", "up", "down")}}


def reservoir(x, y, z):
    parts = []
    for name, width, depth, bottom, top, color in (
        ("heel", 3.4, 3.4, 0, .6, 3), ("vessel", 3.6, 3.7, .6, 4.4, 4),
        ("side plates", 4, 2.9, .8, 4.1, 4), ("bottom hoop", 4, 3.9, .6, 1, 1),
        ("top hoop", 4, 3.9, 3.7, 4.1, 1), ("shoulder", 3, 3, 4.4, 4.9, 2),
        ("stopper", 1.8, 1.8, 4.9, 5.5, 5)):
        parts.append(box(name, [x-width/2,y+bottom,z-depth/2], [x+width/2,y+top,z+depth/2], color))
    return parts


def generate(root, save):
    assets = "assets/firearms/"
    body = [
        box("rear grip", [7.1,3.8,12.1], [8.9,8.2,14.2], 3),
        box("grip cap", [6.9,3.5,12], [9.1,4.2,14.4], 1),
        box("upper housing", [6.5,8,5], [9.5,10.8,14.5], 1),
        box("copper spine", [6.8,10.8,5.3], [9.2,11.3,13.9], 4),
        box("canister socket", [6,7.3,6.4], [10,8.2,10.9], 3),
        box("barrel shroud", [7,8.3,1.1], [9,10.5,5.2], 2),
        box("blaze tip", [7.1,8.5,-1.6], [8.9,10.3,1.5], 5),
        box("nozzle mouth", [7.6,9,-1.65], [8.4,9.8,-1.6], 3),
        box("sight tab", [7.7,10.6,2.3], [8.3,11.4,3.1], 5),
        box("rear cap", [6.3,7.9,14.3], [9.7,10.7,15.2], 3)]
    for z in (1.5,3.3,5.1):
        body.append(box("heat ring", [6.65,8.1,z], [9.35,10.8,z+.55], 3))
    hand = {"rotation":[0,0,0], "translation":[0,2,1], "scale":[.85]*3}
    first = {"rotation":[0,0,0], "translation":[0,2,0], "scale":[.88]*3}
    display = {"gui":{"rotation":[18,133,-10],"scale":[.87]*3}, "thirdperson_righthand":hand,
               "thirdperson_lefthand":hand, "firstperson_righthand":first, "firstperson_lefthand":first,
               "ground":{"scale":[.5]*3}, "fixed":{"rotation":[0,90,0]}}
    def model(name, parts, transforms):
        save(assets+"models/item/"+name+".json", {"textures":{"body":"firearms:item/palette",
             "particle":"firearms:item/palette"}, "display":transforms, "elements":parts})
    def reference(name):
        return {"type":"minecraft:model", "model":"firearms:item/"+name}
    model("flamethrower", body, display)
    model("flamethrower_loaded", body + reservoir(8,2,8.6), display)
    model("fuel_canister", reservoir(8,5.3,8), {**display,"gui":{"rotation":[18,32,0],"scale":[2]*3}})
    save(assets+"items/flamethrower.json", {"model":{"type":"minecraft:condition","property":"minecraft:has_component",
         "component":"minecraft:container","on_true":reference("flamethrower_loaded"),"on_false":reference("flamethrower")}})
    save(assets+"items/fuel_canister.json", {"model":reference("fuel_canister")})
    recipes = {"fuel_canister": ([" I ","III"," I "], {"I":"minecraft:iron_ingot"}),
               "flamethrower": (["LBR","  G"], {"L":"minecraft:blaze_rod", "B":"firearms:barrel_assembly",
                                                 "R":"firearms:receiver", "G":"firearms:furniture"})}
    for name,(pattern,key) in recipes.items():
        save("data/firearms/recipe/"+name+".json", {"type":"minecraft:crafting_shaped","pattern":pattern,
             "key":key, "result":{"id":"firearms:"+name}})
        criteria = {k:{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":[v]}]}} for k,v in key.items()}
        save("data/firearms/advancement/recipes/"+name+".json", {"parent":"minecraft:recipes/root","criteria":criteria,
             "requirements":[list(criteria)],"rewards":{"recipes":["firearms:"+name]}})
    save("data/firearms/damage_type/flame_stream.json", {"message_id":"firearms.flame_stream","scaling":"never",
         "exhaustion":.1, "effects":"burning"})
    for tag in ("is_fire","no_knockback"):
        save("data/minecraft/tags/damage_type/"+tag+".json", {"values":["firearms:flame_stream"]})
    labels = {
        "item.firearms.flamethrower": ("喷火枪","Flamethrower"),
        "item.firearms.fuel_canister": ("燃料罐","Fuel Canister"),
        "hud.firearms.flame_gun": ("燃料 %1$s / 9 秒　%2$s 换罐 · 潜行加 %2$s 卸罐",
                                   "Fuel %1$s / 9 s   %2$s swap · sneak + %2$s unload"),
        "hud.firearms.flame_fuel": ("燃料 %s / 9 秒　持罐按住使用键装填火焰弹","Fuel %s / 9 s   Hold use to load fire charges"),
        "hud.firearms.no_canister": ("未装罐　%s 装入燃料罐","No canister   %s to load"),
        "hud.firearms.need_canister": ("需要一个余量更多的燃料罐","A canister with more fuel is required"),
        "hud.firearms.canister_no_space": ("背包需要一个空位才能卸罐","Free an inventory slot to unload the canister"),
        "death.attack.firearms.flame_stream": ("%1$s 被 %2$s 的火流吞没了","%1$s was scorched by %2$s"),
        "death.attack.firearms.flame_stream.item": ("%1$s 被 %2$s 用 %3$s 烧着了","%1$s was scorched by %2$s using %3$s")}
    for index,locale in enumerate(("zh_cn","en_us")):
        path = assets+"lang/"+locale+".json"
        entries = json.loads((root/path).read_text())
        entries.update({k:v[index] for k,v in labels.items()})
        save(path,entries)
