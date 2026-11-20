"""Paint the flame equipment atlas and generate the item displays and survival data."""
import json
import math
import random
from PIL import Image


def paint_sheet(root):
    colors = [
        (69, 79, 85), (40, 46, 49), (148, 162, 160), (39, 112, 111),
        (78, 148, 137), (189, 101, 63), (224, 170, 86), (85, 52, 41),
        (229, 213, 165), (172, 59, 43), (245, 109, 23), (255, 175, 61),
        (255, 231, 146), (153, 217, 225), (44, 50, 48), (252, 133, 42)]
    rng = random.Random(32)
    sheet = Image.new("RGBA", (256, 128))
    for index, base in enumerate(colors):
        tile = Image.new("RGBA", (32, 64))
        for y in range(64):
            for x in range(32):
                grain = rng.choice((-4,-2,0,0,2,4))
                if index in (3,4):  # chips on a painted edge
                    grain += 13 if y % 11 == 1 and x % 8 < 4 else 0
                elif index in (5,6):
                    grain += (10,5,-4,-7,1,2)[y % 6]
                elif index == 7:
                    grain += -13 if (x+y//2) % 4 == 0 else 3
                elif index == 10:
                    vein = math.sin(x*.62 + y*.77) + math.cos(y*1.13-x*.4)
                    grain += round(vein*12)
                elif index == 13:
                    # Clear panes with broken pale streaks, leaving the meniscus visible.
                    alpha = 112 if (x+y//3)%7==0 and y%9<5 else 30
                    tile.putpixel((x,y), (*base,alpha))
                    continue
                rgb = tuple(max(0,min(255,c+grain)) for c in base)
                tile.putpixel((x,y), (*rgb,255))
        sheet.paste(tile, (index%8*32,index//8*64))
    sheet.save(root/"assets/firearms/textures/item/flame_enamel.png")


def generate(root, save):
    assets = "assets/firearms/"
    paint_sheet(root)
    hand = {"translation":[0,1.0,-2.5],"scale":[.83]*3}
    display = {"gui":{"rotation":[15,120,-9],"translation":[0,0,0],"scale":[.70]*3},
               "thirdperson_righthand":hand,"thirdperson_lefthand":hand,
               "ground":{"translation":[0,2,0],"scale":[.47]*3},
               "fixed":{"rotation":[0,90,0],"scale":[.67]*3}}
    can_hand = {"translation":[0,1,0],"scale":[1.25]*3}
    tank_display = {**display,"gui":{"rotation":[13,32,-6],"scale":[1.82]*3},
                    "thirdperson_righthand":can_hand,"thirdperson_lefthand":can_hand,
                    "firstperson_righthand":{"translation":[-1.6,2,-1],"scale":[1.32]*3},
                    "firstperson_lefthand":{"translation":[-1.6,2,-1],"scale":[1.32]*3}}
    for name,tank_only,transforms in (("flamethrower",False,display),("fuel_canister",True,tank_display)):
        base = "firearms:item/"+name
        save(assets+"models/item/"+name+".json", {"textures":{"particle":"firearms:item/palette"},
             "display":transforms})
        save(assets+"items/"+name+".json", {"model":{"type":"minecraft:special","base":base,
             "model":{"type":"firearms:flame_equipment","tank_only":tank_only}}})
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
