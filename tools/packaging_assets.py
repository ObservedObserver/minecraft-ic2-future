#!/usr/bin/env python3
"""Deterministic coarse-pixel crate resources. No generated concept artwork is used as a texture."""
import argparse, hashlib, io, json
from pathlib import Path
from PIL import Image, ImageDraw
ROOT = Path(__file__).resolve().parents[1]
BASE = ROOT / 'mods/packaging/src/main/resources'

def resources():
    files = {}
    def js(path, value): files[path] = (json.dumps(value, ensure_ascii=False, indent=2)+'\n').encode()
    def texture(tier, face):
        iron = tier == 'iron'
        base = (87,98,112) if iron else (165,113,54)
        im = Image.new('RGB',(16,16),base); d = ImageDraw.Draw(im)
        for y in range(16):
            for x in range(16):
                # Few broad tonal blocks; no stochastic fine noise.
                delta = (((x//3 + y//2*3) % 4) - 2)*3
                d.point((x,y),fill=tuple(max(0,c+delta) for c in base))
        if iron:
            for x in [3,6,9,12]:
                d.line((x,2,x,13),fill=(56,65,78));d.line((x+1,2,x+1,13),fill=(109,119,131))
            frame, dark = (120,131,143),(47,55,66)
        else:
            for y in [4,8,12]:d.line((1,y,14,y),fill=(105,69,34))
            if face in ['side','front','empty_front']:d.line((2,13,13,2),fill=(196,143,72),width=3)
            frame,dark=(185,130,62),(65,49,35)
        for box in [(0,0,15,1),(0,14,15,15),(0,0,1,15),(14,0,15,15)]:d.rectangle(box,fill=frame)
        for x in [0,14]:
            for y in [0,14]: d.rectangle((x,y,x+1,y+1),fill=dark if not iron else (145,154,165))
        if face == 'front':
            # 12/16 face area; vanilla item-frame-size content is rendered on top.
            d.rectangle((2,2,13,13),fill=(113,101,80))
            d.rectangle((3,3,12,12),fill=(232,217,184))
        if face == 'empty_top':
            d.rectangle((2,2,13,13),fill=(53,58,64) if iron else (81,53,29))
            d.rectangle((4,4,11,11),fill=(66,72,80) if iron else (103,70,35))
        buf=io.BytesIO();im.save(buf,format='PNG');return buf.getvalue()
    for tier in ['wood','iron']:
        for face in ['front','side','top','empty_front','empty_top']:
            files[f'assets/packaging/textures/block/{tier}_{face}.png']=texture(tier,face)
        for empty in [False,True]:
            name=('empty_' if empty else '')+tier+'_crate'
            tex={k:f'packaging:block/{tier}_{v}' for k,v in {'side':'side','top':'empty_top' if empty else 'top','front':'empty_front' if empty else 'front'}.items()}
            tex['particle']=tex['side']
            faces={side:{'texture':'#'+('front' if side=='north' else 'top' if side=='up' else 'side'),'cullface':side} for side in ['north','south','west','east','up','down']}
            js(f'assets/packaging/models/block/{name}.json',{'parent':'minecraft:block/block','textures':tex,'elements':[{'from':[0,0,0],'to':[16,16,16],'faces':faces}]})
            js(f'assets/packaging/models/item/{name}.json',{'parent':f'packaging:block/{name}'})
            js(f'assets/packaging/items/{name}.json',{'model':{'type':'minecraft:model','model':f'packaging:item/{name}'}})
            if not empty:
                js(f'assets/packaging/blockstates/{name}.json',{'variants':{f'facing={face}':{'model':f'packaging:block/{name}','y':angle} for face,angle in [('north',0),('east',90),('south',180),('west',270)]}})
    js('data/packaging/recipe/empty_wood_crate.json',{'type':'minecraft:crafting_shaped','category':'misc','pattern':[' N ','NCN',' N '],'key':{'N':'minecraft:iron_nugget','C':'minecraft:chest'},'result':{'id':'packaging:empty_wood_crate','count':1}})
    js('data/packaging/recipe/empty_iron_crate.json',{'type':'minecraft:crafting_shaped','category':'misc','pattern':['III','ICI','III'],'key':{'I':'minecraft:iron_ingot','C':'packaging:empty_wood_crate'},'result':{'id':'packaging:empty_iron_crate','count':1}})
    js('data/packaging/tags/item/not_packable.json',{'replace':False,'values':[{'id':f'ic2:{tier}_storage_box','required':False} for tier in ['wooden','bronze','iron','steel','iridium']]+['minecraft:bundle','minecraft:shulker_box']})
    js('data/minecraft/tags/block/mineable/axe.json',{'replace':False,'values':['packaging:wood_crate']})
    js('data/minecraft/tags/block/mineable/pickaxe.json',{'replace':False,'values':['packaging:iron_crate']})
    en={'itemGroup.packaging':'Cargo Packaging','item.packaging.empty_wood_crate':'Empty wooden packaging crate','item.packaging.empty_iron_crate':'Empty iron packaging crate','block.packaging.wood_crate':'Sealed wooden cargo crate','block.packaging.iron_crate':'Sealed iron cargo crate','item.packaging.wood_crate':'Sealed wooden cargo crate','item.packaging.iron_crate':'Sealed iron cargo crate','packaging.menu.pack':'Pack cargo','packaging.menu.unpack':'Sealed cargo','packaging.contents':'%s × %s','packaging.single_use':'Unpacking consumes the entire shell','packaging.quantity':'Quantity','packaging.choose':'Select an inventory item','packaging.max':'Fill','packaging.minus_stack':'− stack','packaging.plus_stack':'+ stack','packaging.unpack_all':'Unpack all · consume shell','packaging.seal':'Seal crate','packaging.amount':'%s items · %s stacks max','packaging.status.1':'Items changed or no output space','packaging.status.2':'Need room for %s more items','packaging.status.3':'This item cannot be packed','packaging.status.4':'Unpacking is not permitted'}
    zh={'itemGroup.packaging':'打包模组','item.packaging.empty_wood_crate':'空木质包装箱','item.packaging.empty_iron_crate':'空铁质包装箱','block.packaging.wood_crate':'已封装木质货箱','block.packaging.iron_crate':'已封装铁质货箱','item.packaging.wood_crate':'已封装木质货箱','item.packaging.iron_crate':'已封装铁质货箱','packaging.menu.pack':'物资打包','packaging.menu.unpack':'封装货物','packaging.contents':'%s × %s','packaging.single_use':'拆箱将消耗整个外壳','packaging.quantity':'数量','packaging.choose':'点击背包物品来选择','packaging.max':'装满','packaging.minus_stack':'−一组','packaging.plus_stack':'+一组','packaging.unpack_all':'全部拆出并消耗外壳','packaging.seal':'封装货箱','packaging.amount':'数量 %s · 容量 %s 组','packaging.status.1':'物资不足或没有成品空间','packaging.status.2':'还差 %s 个物品容量，原箱保留','packaging.status.3':'此物品不能打包','packaging.status.4':'此处不允许拆箱'}
    for lang,data in [('en_us',en),('zh_cn',zh)]:js(f'assets/packaging/lang/{lang}.json',data)
    return files

def main():
    parser=argparse.ArgumentParser();parser.add_argument('action',choices=['build','check']);args=parser.parse_args()
    files=resources()
    for path,data in files.items():
        target=BASE/path
        if args.action=='build':target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(data)
        else:
            assert target.read_bytes()==data,f'Out of sync: {path}'
            if path.endswith('.json'):json.loads(data)
            else:
                im=Image.open(io.BytesIO(data));im.verify()
    print(json.dumps({'files':len(files),'textures':sum(p.endswith('.png') for p in files),'label_pixels':12,'item_frame_scale':0.5,'result':'ok'}))
if __name__=='__main__':main()
