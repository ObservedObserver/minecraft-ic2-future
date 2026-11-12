"""Original voxel ammunition assets using hues sampled from Minecraft 26.3 copper.
Game crafting quantities are balance values, not real manufacturing specifications.
"""
from pathlib import Path
import json,math
from PIL import Image,ImageDraw
# Vanilla copper_ingot.png: shadow 109/52/33, body 193/90/54,
# light 231/124/86, glint 252/153/130. Small glints only, never a yellow fill.
COLORS=['#6d3421','#9c4e31','#c15a36','#e77c56','#fc9982','#8a4129','#7f898d','#d2d8d1']
def generate(root,save):
    prefix='assets/firearms/'
    tex=Image.new('RGB',(64,32));d=ImageDraw.Draw(tex)
    for i,c in enumerate(COLORS):
        x=i*8;d.rectangle((x,0,x+7,31),fill=c)
        if i in (1,2,3):
            d.line((x+1,2,x+1,29),fill=COLORS[min(i+1,4)]);d.line((x+7,0,x+7,31),fill=COLORS[max(0,i-1)])
            d.line((x+2,3,x+4,3),fill=COLORS[min(i+1,4)])
    target=root/prefix/'textures/item/ammunition.png';target.parent.mkdir(parents=True,exist_ok=True);tex.save(target)
    def box(lo,hi,c=2):
        faces={f:{'texture':'#body','uv':[c*2,0,c*2+2,16]} for f in ['north','south','east','west','up','down']}
        for f,index in [('east',max(1,c-1)),('up',min(4,c+1)),('down',0)]:
            if c<6:faces[f]['uv']=[index*2,0,index*2+2,16]
        return {'from':lo,'to':hi,'faces':faces}
    def segment(y,h,w,c):
        # Six overlapping prisms make an exact octagonal cross-section.
        # End caps use a uniform texel so coplanar overlap has identical colour.
        a=w/2;b=a*(math.sqrt(2)-1);r=(a-b)/math.sqrt(2)
        pieces=[box([8-a,y,8-b],[8+a,y+h,8+b],c),box([8-b,y,8-a],[8+b,y+h,8+a],c)]
        for x,z in [(8-b,8-b),(8-b,8+b),(8+b,8-b),(8+b,8+b)]:
            e=box([x-r,y,z-r],[x+r,y+h,z+r],c);e['rotation']={'origin':[x,y,z],'axis':'y','angle':45,'rescale':False};pieces.append(e)
        for e in pieces:
            for f,col in [('up',min(4,c+1) if c<6 else c),('down',0 if c<6 else c)]:e['faces'][f]['uv']=[col*2+1,2,col*2+1.15,2.15]
        return pieces
    case=segment(2,.4,3.4,3)+segment(2.4,.35,2.6,0)+segment(2.75,5.8,3,2)+segment(8.55,.55,2.65,3)+segment(9.1,.7,2.15,2)
    head=segment(9.8,1.6,1.85,1)+segment(11.4,.8,1.5,2)+segment(12.2,.65,1.1,2)+segment(12.85,.6,.6,3)
    models={'rifle_round':case+head,'cartridge_case':case+[box([7.2,9.8,7.2],[8.8,9.87,8.8],0)],
            'standard_projectile':segment(3,.3,2.9,6)+segment(3.3,4,2.9,1)+segment(7.3,1.7,2.4,2)+segment(9,1.4,1.7,2)+segment(10.4,1,1,3)}
    for name,els in models.items():
        save(prefix+f'models/item/{name}.json',{'ambientocclusion':False,'textures':{'body':'firearms:item/ammunition','particle':'firearms:item/ammunition'},'elements':els,'display':{'gui':{'rotation':[15,30,-12],'scale':[1.05,1.05,1.05]},'ground':{'translation':[0,2,0],'scale':[.55,.55,.55]},'fixed':{'scale':[1.3,1.3,1.3]},'firstperson_righthand':{'rotation':[0,15,-12],'scale':[.45,.45,.45]},'firstperson_lefthand':{'rotation':[0,-15,12],'scale':[.45,.45,.45]}}})
        save(prefix+f'items/{name}.json',{'model':{'type':'minecraft:model','model':f'firearms:item/{name}'}})
    # Powder portions are a simple game inventory unit, avoiding one whole gunpowder per shot.
    im=Image.new('RGBA',(16,16));d=ImageDraw.Draw(im);d.polygon([(5,2),(11,2),(12,5),(14,12),(12,14),(3,14),(2,12),(4,5)],fill='#434d50');d.line((5,3,10,3),fill='#a8b1a6');d.rectangle((4,7,11,11),fill='#c15a36');d.rectangle((6,8,9,10),fill='#e77c56');d.line((3,12,11,12),fill='#657074');im.save(root/prefix/'textures/item/powder_charge.png')
    save(prefix+'models/item/powder_charge.json',{'parent':'minecraft:item/generated','textures':{'layer0':'firearms:item/powder_charge'}})
    save(prefix+'items/powder_charge.json',{'model':{'type':'minecraft:model','model':'firearms:item/powder_charge'}})
    # Independent hand-loading atlas: preserve the existing gun texture and arm rendering.
    hand=Image.open(root/prefix/'textures/item/carbine.png').convert('RGBA');d=ImageDraw.Draw(hand)
    for index,c in enumerate([COLORS[2],COLORS[1],COLORS[3],COLORS[0]]):
        x=192+(index%2)*24;y=128+(index//2)*24;d.rectangle((x,y,x+23,y+23),fill=c);d.line((x+2,y,x+2,y+23),fill=COLORS[4]);d.line((x+9,y,x+9,y+23),fill=COLORS[0])
    hand.save(root/prefix/'textures/item/magazine_loading.png')
    # Colour the visible round on the loose magazine without changing the gun model atlas.
    mag=json.loads((root/prefix/'models/item/carbine_magazine.json').read_text());mag['textures']['ammo']='firearms:item/ammunition'
    for face in mag['elements'][-1]['faces'].values():face['texture']='#ammo';face['uv']=[4,0,6,16]
    save(prefix+'models/item/carbine_magazine.json',mag)
    recipes={
        'cartridge_case':(['minecraft:copper_ingot','minecraft:copper_ingot'],'cartridge_case',64),
        'standard_projectile':(['minecraft:copper_ingot','minecraft:iron_ingot'],'standard_projectile',32),
        'powder_charge':(['minecraft:gunpowder'],'powder_charge',32),
        'rifle_round':(['firearms:cartridge_case','firearms:standard_projectile','firearms:powder_charge'],'rifle_round',1)}
    for name,(ingredients,item,count) in recipes.items():
        save(f'data/firearms/recipe/{name}.json',{'type':'minecraft:crafting_shapeless','ingredients':ingredients,'result':{'id':'firearms:'+item,'count':count}})
        criteria={f'ingredient_{i}':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':[v]}]}} for i,v in enumerate(ingredients)}
        criteria['has_recipe']={'trigger':'minecraft:recipe_unlocked','conditions':{'recipes':['firearms:'+name]}}
        save(f'data/firearms/advancement/recipes/{name}.json',{'parent':'minecraft:recipes/root','criteria':criteria,'requirements':[list(criteria)],'rewards':{'recipes':['firearms:'+name]}})
    for locale,labels in [('zh_cn',['铜弹壳','普通弹头','火药份']),('en_us',['Copper cartridge case','Standard projectile','Powder portion'])]:
        path=root/prefix/f'lang/{locale}.json';data=json.loads(path.read_text())
        for name,label in zip(['cartridge_case','standard_projectile','powder_charge'],labels):data['item.firearms.'+name]=label
        save(prefix+f'lang/{locale}.json',data)
