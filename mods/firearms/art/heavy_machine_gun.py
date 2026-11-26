"""Fixed emplacement, rotating upper assembly, reusable link belt and survival recipes."""
import json


def ammo_box_model():
    pieces = []

    def panel(name, start, end, texture):
        faces = {side: {"texture": "#" + texture} for side in ("down", "up", "north", "south", "west", "east")}
        pieces.append({"name": name, "from": start, "to": end, "faces": faces})

    panel("case", [0.5, 0, 0.5], [15.5, 10, 15.5], "armor")
    panel("lid", [0, 10, 0], [16, 12, 16], "edge")
    for x in (3, 11):
        for z in (0, 15):
            panel("latch", [x, 8, z], [x + 2, 11, z + 1], "brass")
    for x in (5, 10):
        panel("handle foot", [x, 12, 7], [x + 1, 12.5, 9], "steel")
    panel("handle", [5, 12.5, 7], [11, 13, 9], "dark")
    textures = {name: "firearms:block/workshop/" + name for name in ("armor", "edge", "brass", "steel", "dark")}
    textures["particle"] = "#armor"
    return {"parent": "minecraft:block/block", "textures": textures, "elements": pieces}


def generate(root, save):
    assets = "assets/firearms/"
    from heavy_machine_gun_art import generate as generate_models
    generate_models(root, save)
    for name in ("heavy_machine_gun", "heavy_machine_gun_upper", "ammo_belt"):
        save(assets+"items/"+name+".json", {"model":{"type":"minecraft:model","model":"firearms:item/"+name}})
    save(assets+"blockstates/heavy_machine_gun.json",{"variants":{"":{"model":"firearms:block/heavy_machine_gun"}}})
    save(assets+"models/block/ammo_box.json", ammo_box_model())
    box_model = "firearms:block/ammo_box"
    save(assets+"blockstates/ammo_box.json", {"variants": {"": {"model": box_model}}})
    save(assets+"items/ammo_box.json", {"model": {"type": "minecraft:model", "model": box_model}})
    recipes = {
        "ammo_box": ([" I ","ICI"," I "],{"I":"minecraft:iron_ingot","C":"minecraft:chest"}),
        "ammo_belt": ([" I ","I I"," I "],{"I":"minecraft:iron_ingot"}),
        "heavy_machine_gun": (["BMB","IRI","OIO"],{"B":"firearms:barrel_assembly","M":"firearms:receiver",
                                                     "I":"minecraft:iron_block","R":"minecraft:redstone","O":"minecraft:obsidian"}),
        "vulcan_machine_gun": (["BBB","CHC"," R "],{"B":"firearms:barrel_assembly","C":"minecraft:copper_ingot",
                                                      "H":"firearms:heavy_machine_gun","R":"minecraft:redstone_block"})}
    for name,(pattern,key) in recipes.items():
        save("data/firearms/recipe/"+name+".json",{"type":"minecraft:crafting_shaped","pattern":pattern,"key":key,"result":{"id":"firearms:"+name}})
        criteria={k:{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":[v]}]}} for k,v in key.items()}
        save("data/firearms/advancement/recipes/"+name+".json",{"parent":"minecraft:recipes/root","criteria":criteria,
             "requirements":[list(criteria)],"rewards":{"recipes":["firearms:"+name]}})
    labels = {
        "block.firearms.heavy_machine_gun": ("重型机枪","Heavy Machine Gun"),
        "block.firearms.vulcan_machine_gun": ("火神机枪","Vulcan Machine Gun"),
        "subtitle.firearms.vulcan_motor_loop": ("枪管转动","Vulcan barrels spin"),
        "subtitle.firearms.vulcan_fire_loop": ("火神机枪连射","Vulcan fires"),
        "entity.firearms.gunner_seat": ("机枪台操作位","Gunner Seat"),
        "item.firearms.ammo_belt": ("机枪弹链","Machine Gun Belt"),
        "block.firearms.ammo_box": ("机枪弹药箱", "Ammo Belt Box"),
        "hud.firearms.mounted": ("余弹 %s / %s   ·   随身备用 %s 条   ·   %s 换链   ·   %s 离座", "Belt %s / %s   ·   Spares %s   ·   %s reload   ·   %s dismount"),
        "hud.firearms.belt_reload": ("换链中 · 还需 %s 秒", "Changing belt · %s s"),
        "message.firearms.no_spare_belt": ("背包里没有装着子弹的备用弹链", "No loaded spare belt in your inventory"),
        "message.firearms.belt_only": ("先把标准弹装入弹链，再装进机枪台","Load standard rounds into a belt first"),
        "message.firearms.belt_rounds": ("机枪台余弹 %s / %s","Emplacement ammunition %s / %s"),
        "tooltip.firearms.heavy_machine_gun": ("放置后空手右键操作，持弹链右键装入","Place, then use with an empty hand to operate or a belt to load"),
        "message.firearms.occupied": ("机枪台已有人操作","Emplacement occupied")}
    for index,lang in enumerate(("zh_cn","en_us")):
        path=assets+"lang/"+lang+".json"
        data=json.loads((root/path).read_text())
        data.update({k:v[index] for k,v in labels.items()})
        save(path,data)
