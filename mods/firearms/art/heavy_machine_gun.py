"""Fixed emplacement, rotating upper assembly, reusable link belt and survival recipes."""
import json


def generate(root, save):
    assets = "assets/firearms/"
    from heavy_machine_gun_art import generate as generate_models
    generate_models(root, save)
    for name in ("heavy_machine_gun", "heavy_machine_gun_upper", "ammo_belt"):
        save(assets+"items/"+name+".json", {"model":{"type":"minecraft:model","model":"firearms:item/"+name}})
    save(assets+"blockstates/heavy_machine_gun.json",{"variants":{"":{"model":"firearms:block/heavy_machine_gun"}}})
    recipes = {
        "ammo_belt": ([" I ","I I"," I "],{"I":"minecraft:iron_ingot"}),
        "heavy_machine_gun": (["BMB","IRI","OIO"],{"B":"firearms:barrel_assembly","M":"firearms:receiver",
                                                     "I":"minecraft:iron_block","R":"minecraft:redstone","O":"minecraft:obsidian"})}
    for name,(pattern,key) in recipes.items():
        save("data/firearms/recipe/"+name+".json",{"type":"minecraft:crafting_shaped","pattern":pattern,"key":key,"result":{"id":"firearms:"+name}})
        criteria={k:{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":[v]}]}} for k,v in key.items()}
        save("data/firearms/advancement/recipes/"+name+".json",{"parent":"minecraft:recipes/root","criteria":criteria,
             "requirements":[list(criteria)],"rewards":{"recipes":["firearms:"+name]}})
    labels = {
        "block.firearms.heavy_machine_gun": ("重型机枪","Heavy Machine Gun"),
        "entity.firearms.gunner_seat": ("机枪台操作位","Gunner Seat"),
        "item.firearms.ammo_belt": ("机枪弹链","Machine Gun Belt"),
        "hud.firearms.mounted": ("弹链 %s / %s   ·   %s 离开机枪台","Belt %s / %s   ·   %s to dismount"),
        "message.firearms.belt_only": ("先把标准弹装入弹链，再装进机枪台","Load standard rounds into a belt first"),
        "message.firearms.belt_rounds": ("机枪台余弹 %s / %s","Emplacement ammunition %s / %s"),
        "tooltip.firearms.heavy_machine_gun": ("放置后空手右键操作，持弹链右键装入","Place, then use with an empty hand to operate or a belt to load"),
        "message.firearms.occupied": ("机枪台已有人操作","Emplacement occupied")}
    for index,lang in enumerate(("zh_cn","en_us")):
        path=assets+"lang/"+lang+".json"
        data=json.loads((root/path).read_text())
        data.update({k:v[index] for k,v in labels.items()})
        save(path,data)
