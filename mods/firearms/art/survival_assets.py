"""Small survival recipe tree and original pixel workshop assets."""
import json
from PIL import Image,ImageDraw

def generate(root,save):
    a='assets/firearms/'
    names={'receiver':('机匣组件','Receiver assembly'),'barrel_assembly':('枪管组件','Barrel assembly'),'furniture':('握持组件','Furniture assembly'),'repair_kit':('枪械维修包','Gun repair kit'),'gunsmith_bench':('枪械工作台','Gunsmith bench'),'magazine_loader':('快速装弹台','Magazine loader')}
    for key in ['receiver','barrel_assembly','furniture','repair_kit']:
        im=Image.new('RGBA',(16,16));d=ImageDraw.Draw(im)
        if key=='receiver':
            d.rectangle((2,5,13,10),fill='#37424a');d.rectangle((3,4,11,5),fill='#8c9a9e');d.rectangle((7,10,10,12),fill='#242c31');d.rectangle((10,6,12,7),fill='#c9ae65')
        elif key=='barrel_assembly':
            d.rectangle((2,6,13,9),fill='#34434c');d.rectangle((3,6,12,6),fill='#9caab0');d.rectangle((1,5,3,10),fill='#232a2c');d.rectangle((12,5,14,10),fill='#53656d')
        elif key=='furniture':
            d.polygon([(2,4),(9,4),(10,8),(14,8),(14,12),(9,12),(7,8),(2,8)],fill='#363b3e');d.rectangle((3,4,8,5),fill='#8c9396');d.line((10,10,13,10),fill='#a49b8c')
        else:
            d.rectangle((2,5,13,12),fill='#3c6669');d.rectangle((5,3,10,5),fill='#899e9e');d.rectangle((3,5,12,6),fill='#a9c5be');d.rectangle((7,7,8,10),fill='#e2cc8a');d.rectangle((6,8,9,9),fill='#e2cc8a')
        dest=root/a/f'textures/item/{key}.png';dest.parent.mkdir(parents=True,exist_ok=True);im.save(dest)
        save(a+f'models/item/{key}.json',{'parent':'minecraft:item/generated','textures':{'layer0':f'firearms:item/{key}'}})
        save(a+f'items/{key}.json',{'model':{'type':'minecraft:model','model':f'firearms:item/{key}'}})
    for key in ['gunsmith_bench','magazine_loader']:
        for face in ['top','side','bottom']:
            im=Image.new('RGB',(16,16),'#47545c');d=ImageDraw.Draw(im)
            d.rectangle((1,1,14,14),fill='#65747a');d.line((1,1,14,1),fill='#b5c2bf');d.rectangle((2,3,13,12),fill='#354249')
            if face=='top':
                if key=='magazine_loader':
                    for x in [5,8,11]:d.rectangle((x,5,x+1,10),fill='#d3b76c')
                else:
                    d.rectangle((3,6,12,9),fill='#9da9ab');d.rectangle((5,5,7,10),fill='#3b899a')
            elif face=='side':
                d.rectangle((4,4,11,11),fill='#17272f');d.rectangle((6,5,9,10),fill='#9baeb5' if key=='magazine_loader' else '#6da4b6');d.rectangle((0,13,15,15),fill='#2f3539')
            else:d.rectangle((4,4,11,11),fill='#191f22');d.polygon([(6,6),(9,6),(9,9),(11,9),(8,12),(4,9),(6,9)],fill='#c1a366')
            dest=root/a/f'textures/block/{key}_{face}.png';dest.parent.mkdir(parents=True,exist_ok=True);im.save(dest)
        save(a+f'models/block/{key}.json',{'parent':'minecraft:block/cube_bottom_top','textures':{f:f'firearms:block/{key}_{f}' for f in ['top','side','bottom']}})
        save(a+f'blockstates/{key}.json',{'variants':{'':{'model':f'firearms:block/{key}'}}})
        save(a+f'items/{key}.json',{'model':{'type':'minecraft:model','model':f'firearms:block/{key}'}})
    # The carbine now only comes from the bench, with a direct flint ingredient.
    for part in ['recipe/service_carbine.json','advancement/recipes/service_carbine.json']:(root/'data/firearms'/part).unlink(missing_ok=True)
    def shaped(pattern,key,item,count=1):return {'type':'minecraft:crafting_shaped','pattern':pattern,'key':key,'result':{'id':'firearms:'+item,'count':count}}
    recipes={
      'receiver':shaped(['ICI','IRI'],{'I':'minecraft:iron_ingot','C':'minecraft:copper_ingot','R':'minecraft:redstone'},'receiver'),
      'barrel_assembly':shaped(['III'],{'I':'minecraft:iron_ingot'},'barrel_assembly'),
      'furniture':shaped(['LI','LI'],{'I':'minecraft:iron_ingot','L':'minecraft:leather'},'furniture'),
      'repair_kit':{'type':'minecraft:crafting_shapeless','ingredients':['minecraft:iron_ingot','minecraft:copper_ingot','minecraft:leather'],'result':{'id':'firearms:repair_kit'}},
      'gunsmith_bench':shaped(['III','RCR','I I'],{'I':'minecraft:iron_ingot','R':'minecraft:redstone','C':'minecraft:crafting_table'},'gunsmith_bench'),
      'magazine_loader':shaped(['ICI','RHR','I I'],{'I':'minecraft:iron_ingot','C':'minecraft:copper_ingot','R':'minecraft:redstone','H':'minecraft:hopper'},'magazine_loader')}
    for n,r in recipes.items():
        save(f'data/firearms/recipe/{n}.json',r)
        ingredients=sorted(set(r.get('key',{}).values())|set(r.get('ingredients',[])))
        criteria={f'ingredient_{i}':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':[v]}]}} for i,v in enumerate(ingredients)}
        criteria['has_recipe']={'trigger':'minecraft:recipe_unlocked','conditions':{'recipes':['firearms:'+n]}}
        save(f'data/firearms/advancement/recipes/{n}.json',{'parent':'minecraft:recipes/root','criteria':criteria,'requirements':[list(criteria)],'rewards':{'recipes':['firearms:'+n]}})
    save('data/minecraft/tags/block/mineable/pickaxe.json',{'values':['firearms:gunsmith_bench','firearms:magazine_loader']})
    zh={'firearms.load_available':'装入现有弹药','firearms.assemble_repair':'组装 / 维修','firearms.loader_hint':'顶部进弹药 · 四侧进弹匣 · 底部出货','firearms.bench_hint':'每种组件各 1 个，加 1 个燧石组装','firearms.loader_auto':'凑齐自动装满；弹药不够可手动补入','firearms.repair_hint':'维修：枪＋维修包，另两格留空','firearms.slot.ammo':'散弹药','firearms.slot.magazine':'弹匣','firearms.slot.output':'成品','firearms.slot.body_gun':'机匣/枪','firearms.slot.barrel_kit':'管/修包','firearms.slot.furniture':'握持件','firearms.slot.flint':'燧石'}
    en=dict(zip(zh,['Load available','Assemble / Repair','Ammo: top. Magazines: sides. Output: bottom.','One of each assembly plus one flint.','Auto fill when supplied; partial fill via button.','Repair: gun + kit. Leave other inputs empty.','Ammo','Magazine','Output','Body/Gun','Tube/Kit','Grip','Flint']))
    for lang,extra,idx in [('zh_cn',zh,0),('en_us',en,1)]:
        p=root/a/f'lang/{lang}.json';data=json.loads(p.read_text());data.update(extra)
        for n,title in names.items():data[('block' if n.endswith(('bench','loader')) else 'item')+'.firearms.'+n]=title[idx]
        save(a+f'lang/{lang}.json',data)
