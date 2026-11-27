"""Fixed emplacement, rotating upper assembly, reusable link belt and survival recipes."""
import json


def ammo_box_model(large=False):
    pieces = []

    def panel(name, start, end, texture):
        faces = {side: {"texture": "#" + texture} for side in ("down", "up", "north", "south", "west", "east")}
        pieces.append({"name": name, "from": start, "to": end, "faces": faces})

    height = 13 if large else 10
    panel("case", [0.5, 0, 0.5], [15.5, height, 15.5], "armor")
    panel("lid", [0, height, 0], [16, height + 2, 16], "edge")
    for x in (3, 11):
        for z in (0, 15):
            panel("latch", [x, height - 2, z], [x + 2, height + 1, z + 1], "brass")
    for z in ((3, 11) if large else (7,)):
        for x in (5, 10):
            panel("handle foot", [x, height + 2, z], [x + 1, height + 2.5, z + 2], "steel")
        panel("handle", [5, height + 2.5, z], [11, height + 3, z + 2], "dark")
    if large:
        for x in (0.125, 14.625):
            for z in (0.125, 14.625):
                panel("corner post", [x, 0.25, z], [x + 1.25, height, z + 1.25], "steel")
        for z in (0.25, 15.5):
            panel("reinforcing band", [1.375, 5.5, z], [14.625, 6.5, z + .25], "dark")
        for x in (0.25, 15.5):
            panel("reinforcing band", [x, 5.5, 1.375], [x + .25, 6.5, 14.625], "dark")
        for z in (0.375, 15.5):
            panel("label plate", [6.5, 8, z], [9.5, 10, z + .125], "brass")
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
    for name in ("ammo_box", "large_ammo_box"):
        box_model = "firearms:block/" + name
        save(assets+"models/block/"+name+".json", ammo_box_model(large=name == "large_ammo_box"))
        save(assets+"blockstates/"+name+".json", {"variants": {"": {"model": box_model}}})
        save(assets+"items/"+name+".json", {"model": {"type": "minecraft:model", "model": box_model}})
    box = "firearms:ammo_box"
    large_box = "firearms:large_ammo_box"
    save("data/firearms/recipe/large_ammo_box.json", {
        "type": "minecraft:crafting_shapeless", "ingredients": [box, box], "result": {"id": large_box}})
    save("data/firearms/advancement/recipes/large_ammo_box.json", {
        "parent": "minecraft:recipes/root",
        "criteria": {"has_box": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": [box]}]}}},
        "requirements": [["has_box"]], "rewards": {"recipes": [large_box]}})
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
        "block.firearms.large_ammo_box": ("大型机枪弹药箱", "Large Ammo Belt Box"),
        "hud.firearms.mounted": ("余弹 %s / %s   ·   随身备用 %s 条   ·   %s 换链   ·   %s 离座", "Belt %s / %s   ·   Spares %s   ·   %s reload   ·   %s dismount"),
        "hud.firearms.linked": ("连续供弹 %s 发   ·   枪上 %s   ·   箱内 %s   ·   %s 离座", "Linked rounds %s   ·   Gun %s   ·   Box %s   ·   %s dismount"),
        "hud.firearms.linked_empty": ("余弹 0   ·   往箱里补链或按 %s 从背包换链   ·   %s 离座", "Out of rounds   ·   Restock box or %s to reload   ·   %s dismount"),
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
