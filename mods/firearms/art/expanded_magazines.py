"""Shared 45-round box and 100-round drum geometry, recipes and item variants."""
import json, math
from magazine_assets import magazine_cubes, loose_cubes, element

def cubes(capacity,loose=False):
    if capacity==45:
        # Feed neck stays fixed; extra curved lower section extends downward.
        result=[]
        for x,y,z,w,h,d,c in magazine_cubes():
            result.append((x,-1.4+(y+1.4)*1.48,z,w,h*1.48,d,c))
    else:
        result=[(-.63,-3.3,-2.7,1.26,1.9,2.3,1)]
        # Circular drum, stepped circumference, raised rim, recessed centre and hub.
        for radius,depth,z,c in [(2.65,2.5,-3.15,3),(2.45,2.58,-3.19,1),(2.13,2.64,-3.22,0)]:
            for i in range(12):
                y0=-radius+2*radius*i/12;y1=y0+2*radius/12
                half=math.sqrt(max(0,radius*radius-max(abs(y0),abs(y1))**2))
                if half>0:result.append((-half,-5.25+y0,z,half*2,y1-y0,depth,c))
        result += [(-.45,-5.7,-3.28,.9,.9,2.76,2),(-.9,-7.93,-2.85,1.8,.18,1.9,3)]
        for x,y in [(-1.6,-5.25),(1.6,-5.25),(0,-3.65),(0,-6.85)]:result.append((x-.1,y-.1,-3.26,.2,.2,.06,2))
    return result+(loose_cubes()[-3:] if loose else [])

def generate(root,save):
    a='assets/firearms/'
    # Add articulated gun and hand-loading geometry from the same definitions.
    p=root.parent/'java/dev/firearms/client/CarbineGeometry.java';text=p.read_text(); additions=''
    q=root.parent/'java/dev/firearms/client/MagazineGeometry.java';loading=q.read_text().rstrip()[:-1]
    for capacity in (45,100):
        additions+='  root.addOrReplaceChild("magazine'+str(capacity)+'",CubeListBuilder.create()\n'
        for x,y,z,w,h,d,c in cubes(capacity):
            additions+=f'   .texOffs({c%4*64},{c//4*64}).addBox('+','.join(f'{v:.4f}f' for v in (x,y,z,w,h,d))+')\n'
        additions+='   ,PartPose.ZERO);\n'
        loading+=f' static CubeListBuilder loading{capacity}() {{ return CubeListBuilder.create()\n'
        for x,y,z,w,h,d,c in cubes(capacity,True):
            v=(x*1.4-1.5,(y+1.4)*1.4+1,(z+1.55)*1.4+.1,w*1.4,h*1.4,d*1.4)
            loading+=f' .texOffs({c%4*64},{c//4*64}).addBox('+','.join(f'{n:.4f}f' for n in v)+')\n'
        loading+='; }\n'
    p.write_text(text.replace('  return LayerDefinition',additions+'  return LayerDefinition'));q.write_text(loading+'}\n')
    old=[element(c,1,(8,9,4)) for c in magazine_cubes()]
    # Compare coordinates: existing gun UV definitions are intentionally retained.
    for capacity,name in [(45,'extended_magazine'),(100,'drum_magazine')]:
        model=json.loads((root/a/'models/item/carbine_magazine.json').read_text())
        model['elements']=[element(c,2.0,(8,17,12)) for c in cubes(capacity,True)]
        save(a+f'models/item/{name}.json',model);save(a+f'items/{name}.json',{'model':{'type':'minecraft:model','model':f'firearms:item/{name}'}})
        for optic in ('','_red_dot'):
            model=json.loads((root/a/f'models/item/service_carbine{optic}.json').read_text())
            model['elements']=[e for e in model['elements'] if not any(all(abs(a-b)<1e-5 for a,b in zip(e['from']+e['to'],o['from']+o['to'])) for o in old)]
            model['elements'] += [element(c,1,(8,9,4)) for c in cubes(capacity)]
            save(a+f'models/item/service_carbine{optic}_{capacity}.json',model)
    def optic(cap=''):
        def m(s):return {'type':'minecraft:model','model':'firearms:item/service_carbine'+s+cap}
        return {'type':'minecraft:select','property':'minecraft:component','component':'firearms:optic','cases':[{'when':'firearms:red_dot_sight','model':m('_red_dot')}],'fallback':m('')}
    save(a+'items/service_carbine.json',{'model':{'type':'minecraft:select','property':'minecraft:component','component':'firearms:magazine_capacity','cases':[{'when':n,'model':optic('_'+str(n))} for n in (45,100)],'fallback':optic()}})
    # Drum uses eight new empty shell blanks, never consumes a loaded magazine.
    recipes={'extended_magazine':['minecraft:iron_ingot']*4+['minecraft:copper_ingot']*2,'magazine_shell':['minecraft:iron_ingot']*6+['minecraft:copper_ingot']*3,'drum_magazine':['firearms:magazine_shell']*8}
    for name,ingredients in recipes.items():
        recipe={'type':'minecraft:crafting_shapeless','ingredients':ingredients,'result':{'id':'firearms:'+name,'count':1}}
        if name=='magazine_shell':recipe['result']['count']=3
        save(f'data/firearms/recipe/{name}.json',recipe)
        criteria={str(i):{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':[v]}]}} for i,v in enumerate(sorted(set(ingredients)))}
        save(f'data/firearms/advancement/recipes/{name}.json',{'parent':'minecraft:recipes/root','criteria':criteria,'requirements':[list(criteria)],'rewards':{'recipes':['firearms:'+name]}})
    shell={'textures':{'body':'firearms:item/carbine','particle':'firearms:item/carbine'},'elements':[element((-.9,-1,-.3,1.8,2,.6,1),4,(8,8,8)),element((-.95,-1.05,-.35,1.9,.15,.7,3),4,(8,8,8))],'display':{'gui':{'rotation':[18,135,-15]}}}
    save(a+'models/item/magazine_shell.json',shell);save(a+'items/magazine_shell.json',{'model':{'type':'minecraft:model','model':'firearms:item/magazine_shell'}})
    for lang,names in [('zh_cn',['45 发扩容弹匣','100 发弹鼓','弹鼓壳片']),('en_us',['45-round Extended Magazine','100-round Drum Magazine','Drum Shell Blank'])]:
        data=json.loads((root/a/f'lang/{lang}.json').read_text())
        for name,label in zip(['extended_magazine','drum_magazine','magazine_shell'],names):data['item.firearms.'+name]=label
        save(a+f'lang/{lang}.json',data)
