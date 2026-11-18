"""Fixed emplacement, rotating upper assembly, reusable link belt and survival recipes."""
import json


def generate(root, save):
    assets = "assets/firearms/"
    materials = ("rubber", "armor", "steel", "edge", "dark", "brass", "copper", "vent")

    def box(start, end, material):
        return {"from": start, "to": end, "faces": {
            face: {"texture": "#" + material, "uv": [0, 0, 12, 12]}
            for face in ("north", "south", "east", "west", "up", "down")}}

    def model(parts):
        textures = {name: "firearms:block/workshop/" + name for name in materials}
        return {"textures": {**textures, "particle": textures["steel"]}, "elements": parts}

    def item(name, path):
        save(assets + "items/" + name + ".json", {"model": {"type": "minecraft:model", "model": "firearms:" + path}})

    base = [box([4, 1, 4], [12, 3, 12], "armor"), box([6, 3, 6], [10, 16, 10], "steel"),
            box([5, 7, 5], [11, 9, 11], "edge"), box([5, 15, 5], [11, 19, 11], "dark")]
    for x, z in [(1, 1), (11, 1), (1, 11), (11, 11)]:
        base.extend([box([x, 0, z], [x+4, 2, z+4], "rubber"),
                     box([min(x+1, 7), 1, min(z+1, 7)], [max(x+3, 9), 3, max(z+3, 9)], "armor")])
    # The barrel points south (+Z). The block renderer rotates around the model centre.
    upper = [box([5.5, 6, 2], [10.5, 10, 13], "armor"),
             box([5.3, 10, 2.3], [10.7, 10.7, 12.4], "steel"),
             box([6.7, 7, 12], [9.3, 9.5, 24], "steel"),
             box([7.1, 7.35, 24], [8.9, 9.15, 29], "dark"),
             box([6.7, 7, 28], [9.3, 9.5, 30], "edge"),
             box([2, 5, 3], [5.3, 9.4, 9], "armor"),
             box([1.8, 9.4, 2.8], [5.3, 10, 9.2], "steel"),
             box([4.5, 7.4, .4], [11.5, 8.4, 2.4], "steel")]
    upper.extend([box([6.1, 10.7, 5], [9.9, 10.9, 9.4], "vent"),
                  box([6, 10.7, 2.6], [7, 11.4, 3.3], "dark"),
                  box([9, 10.7, 2.6], [10, 11.4, 3.3], "dark")])
    for x in [4, 10.5]:
        upper.append(box([x, 5, -.8], [x+1.5, 8.8, 1.4], "rubber"))
    for z in [14, 16, 18, 20, 22]:
        upper.append(box([6.45, 6.8, z], [9.55, 9.7, z+.6], "dark"))
    for z in [4, 5.2, 6.4, 7.6]:
        upper.append(box([4.2, 9.6, z], [6, 10.2, z+.6], "brass"))
    upper.append(box([7.65, 9.1, 24], [8.35, 10.7, 24.65], "edge"))
    save(assets+"models/block/heavy_machine_gun.json",model(base))
    save(assets+"blockstates/heavy_machine_gun.json",{"variants":{"":{"model":"firearms:block/heavy_machine_gun"}}})
    save(assets+"models/item/heavy_machine_gun_upper.json",model(upper))
    item("heavy_machine_gun_upper","item/heavy_machine_gun_upper")
    raised = [{**part, **{k: [part[k][0],part[k][1]+12,part[k][2]] for k in ("from","to")}} for part in upper]
    kit = model(base+raised)
    kit["parent"]="minecraft:block/block"
    kit["display"]={"gui":{"rotation":[26,145,0],"translation":[0,-1.5,0],"scale":[.56,.56,.56]}}
    save(assets+"models/item/heavy_machine_gun.json",kit)
    item("heavy_machine_gun","item/heavy_machine_gun")
    links=[]
    for i in range(6):
        x=2+i*2
        y=5+abs(i-2.5)*.7
        links.extend([box([x,y,5],[x+1,y+1.5,11],"steel"),
                      box([x+1,y+.4,6],[x+2.2,y+1.2,7.5],"edge"),
                      box([x+1,y+.4,8.5],[x+2.2,y+1.2,10],"dark")])
    chain=model(links)
    chain["parent"]="minecraft:block/block"
    chain["display"]={"gui":{"rotation":[50,24,-20],"scale":[.94,.94,.94]}}
    save(assets+"models/item/ammo_belt.json",chain)
    item("ammo_belt","item/ammo_belt")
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
