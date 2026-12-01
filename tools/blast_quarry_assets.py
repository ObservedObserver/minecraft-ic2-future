#!/usr/bin/env python3
"""Art-only quarry cuboids, pixel atlas, editable Blockbench files and preview data."""
import argparse, base64, copy, hashlib, io, json, random, uuid
from itertools import combinations
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
ART = ROOT / 'mods/infrastructure/art/blast-quarry'
VIEW = ROOT / 'docs/design/blast-quarry/model-preview'
LEGACY = ROOT / 'mods/infrastructure/art/tunnel-boring'
PARTS = {
    'miner': ('爆破矿机', '主体 1×1×1 格；底部有收束爆破口，侧面预留两种流体插盒接口。'),
    'rail': ('主轨段', '沿 X 方向拼接的固定轨道，顶面为导向滑槽，侧面橙线标示供能通道。'),
    'beam': ('移动横梁段', '沿 Z 方向拼接的悬臂梁；只使用单侧主轨，不增加四角支柱。'),
    'drive': ('横梁驱动座', '包覆主轨的滑座，承载悬臂梁并沿 X 方向移动。'),
    'saddle': ('矿机滑座', '环抱横梁并沿 Z 方向移动，下方连接同一台爆破矿机。'),
    'controller': ('供料控制端', '固定在主轨起点，具有 TNT 投料口、EU 接口、产物出口与状态面板。'),
    'end': ('轨道端挡', '封闭主轨末端，橙色端面明确行程边界。'),
    'mount': ('独立安装架', '两条短托臂跨过 3×3 井口，支点留在井外；无需立柱。'),
    'water': ('吸水插盒 · 复用', '沿用盾构机原有立方体、尺寸和 UV，仅平移到局部原点。'),
    'cooling': ('冷凝插盒 · 复用', '沿用盾构机原有立方体、尺寸和 UV，仅平移到局部原点。'),
}
PALETTE = {'shell':'b9bcb7','edge':'d8d9cd','steel':'707b7c','dark':'293437',
           'black':'172124','orange':'db862b','copper':'b16c42','green':'8ecb5b',
           'red':'a94c36','screen':'294a4b','hazard':'cf8b32','vent':'343e40',
           'panel':'a5aea9','port':'605443','blue':'659fa9','light':'c0df91'}
CUBES = []

def cube(g,n,a,b,m):
    assert all(b[i]>a[i] for i in range(3))
    CUBES.append(dict(group=g,name=n,**{'from':list(a),'to':list(b)},material=m))

def geometry():
    c=lambda n,a,b,m:cube('miner',n,a,b,m)
    c('pressure_body',(-7,3,-7),(7,13,7),'shell')
    c('upper_seam',(-7,13,-7),(7,14,7),'dark')
    c('top_plate',(-8,14,-8),(8,16,8),'edge')
    c('lower_frame',(-8,1,-8),(8,3,8),'steel')
    for x in [-8,6]:
        for z in [-8,6]: c('corner', (x,3,z),(x+2,14,z+2),'steel')
    c('front_panel',(-5,4,-8),(5,12,-7),'panel')
    c('screen_rim',(-4,8,-8.6),(1,11,-8),'black')
    c('screen',(-3.5,8.5,-8.8),(.5,10.5,-8.6),'screen')
    c('status',(2,9,-8.7),(4,11,-8),'green')
    c('stripe',(-5,4,-8.5),(5,6,-8),'hazard')
    c('ammo_port',(-4,6,7),(4,11,8),'dark')
    c('ammo_lip',(-5,5,7),(5,6,9),'orange')
    for x in [-8,7]:
        c('module_socket',(x,6,-4),(x+1,11,4),'dark')
        c('socket_contact',(x,7,-2),(x+1,10,2),'copper')
    for x in [-5,3]:c('top_latch',(x,16,-3),(x+2,17,3),'dark')
    for z in [-4,-1,2]:c('vent',(-5,16,z),(1,16.5,z+1),'vent')
    # Open square muzzle, never a solid drill or a laser lens.
    for x in [-5,3]:c('muzzle_side',(x,-2,-5),(x+2,1,5),'dark')
    for z in [-5,3]:c('muzzle_end',(-3,-2,z),(3,1,z+2),'steel')
    c('recess',(-3,0,-3),(3,.5,3),'black')
    for x in [-5,3]:c('muzzle_rim',(x,-3,-5),(x+2,-2,5),'orange')
    for z in [-5,3]:c('muzzle_rim',(-3,-3,z),(3,-2,z+2),'orange')
    def rail_box(group,name,a,b,material):
        if group=='beam': a,b=(a[2],a[1],a[0]),(b[2],b[1],b[0])
        cube(group,name,a,b,material)
    for g in ['rail','beam']:
        def r(n,a,b,m):
            rail_box(g,n,a,b,m)
        r('web',(-6,1,-2),(6,5,2),'dark')
        r('lower_flange',(-8,0,-4),(8,1,4),'steel')
        for z in [-4,2]:r('guide',(-8,5,z),(8,7,z+2),'edge')
        for z in [-2,1]:r('busbar',(-8,5,z),(8,6,z+1),'copper')
        r('stripe',(-6,2,-2.5),(6,3,-2),'orange')
        for x in [-7,6]:r('join_clamp',(x,1,-3),(x+1,5,3),'steel')
    c=lambda n,a,b,m:cube('drive',n,a,b,m)
    for z in [-6,4]:c('rail_jaw',(-7,-1,z),(7,9,z+2),'steel')
    c('bridge',(-7,9,-6),(7,11,6),'shell')
    c('motor',(-5,11,-5),(5,16,3),'dark')
    c('motor_cap',(-5,16,-5),(5,17,3),'panel')
    c('crossbeam_joint',(-5,7,6),(5,14,10),'orange')
    c('joint_center',(-3,8,10),(3,13,11),'dark')
    for x in [-5,3]:c('roller',(x,3,-6.5),(x+2,7,-6),'black')
    c=lambda n,a,b,m:cube('saddle',n,a,b,m)
    for x in [-6,4]:c('jaw',(x,-2,-6),(x+2,9,6),'steel')
    c('lid',(-6,9,-6),(6,11,6),'shell')
    c('hanger',(-6,-4,-6),(6,-2,6),'dark')
    c('badge',(-3,11,-3),(3,12,3),'orange')
    c('indicator',(-6.5,3,-2),(-6,6,2),'green')
    c=lambda n,a,b,m:cube('controller',n,a,b,m)
    c('plinth',(-8,0,-8),(8,2,8),'dark')
    c('cabinet',(-7,2,-7),(7,14,7),'shell')
    c('lid',(-8,14,-8),(8,16,8),'edge')
    c('panel',(-5,7,-8),(5,13,-7),'dark')
    c('display',(-4,9,-8.5),(2,12,-8),'screen')
    c('lamp',(3,10,-8.5),(4,12,-8),'green')
    c('output',(-5,3,-8),(5,6,-7),'port')
    c('output_lip',(-5,2,-9),(5,3,-7),'orange')
    c('ammo_throat',(-5,16,-5),(5,17,5),'black')
    for x in [-6,4]:c('hopper',(x,17,-6),(x+2,20,6),'red')
    for z in [-6,4]:c('hopper',(-4,17,z),(4,20,z+2),'red')
    c('power_socket',(-8,5,-3),(-7,11,3),'dark')
    c('power_contact',(-9,7,-1),(-8,9,1),'copper')
    cube('end','cap',(-2,-1,-5),(2,9,5),'steel')
    cube('end','buffer',(2,1,-4),(4,7,4),'hazard')
    for z in [-8,6]:
        cube('mount','arm',(-29,-1,z),(29,0,z+2),'steel')
        for x in [-29,25]:cube('mount','foot',(x,-2,z-2),(x+4,-1,z+4),'dark')
        for x in [-7,5]:cube('mount','pad',(x,0,z),(x+2,1,z+2),'dark')
        for x in [-9,8]:cube('mount','clamp',(x,0,z),(x+1,4,z+2),'orange')
    # The clamps replace the web at their own cross sections. Add the end sections
    # last so the existing Blockbench objects keep their IDs.
    for group in ['rail','beam']:
        for start,end in [(-8,-7),(7,8)]:
            rail_box(group,'web_end',(start,1,-2),(end,5,2),'dark')

def check_track_faces():
    for group in ['rail','beam']:
        for a,b in combinations((c for c in CUBES if c['group']==group),2):
            for axis in range(3):
                if not any(a[side][axis]==b[side][axis] for side in ['from','to']):
                    continue
                other_axes=[i for i in range(3) if i!=axis]
                assert not all(
                    max(a['from'][i],b['from'][i]) < min(a['to'][i],b['to'][i])
                    for i in other_axes
                ), (group,a['name'],b['name'],axis)

def build_outputs():
    CUBES.clear(); geometry()
    atlas=Image.new('RGBA',(1024,1024),(0,0,0,0))
    atlas.paste(Image.open(LEGACY/'tunnel_boring.png'),(0,0))
    rng=random.Random(8021); tiles={}
    for i,(name,color) in enumerate(PALETTE.items()):
        x,y=512+(i%8)*32,(i//8)*32; tiles[name]=(x,y)
        rgb=tuple(bytes.fromhex(color)); p=atlas.load()
        for v in range(32):
            for u in range(32):
                delta=rng.choice([-5,-2,0,0,0,2,4])
                col=tuple(max(0,min(255,k+delta)) for k in rgb)
                if name=='hazard': col=(39,48,49) if ((u+v)//4)%2 else rgb
                if name=='vent': col=(21,30,33) if v%4<2 else rgb
                if name=='screen': col=(135,195,136) if (v in [9,10,16] and 5<u<24) else rgb
                p[x+u,y+v]=(*col,255)
    for i,c in enumerate(CUBES):
        x,y=tiles[c['material']]; dims=[c['to'][j]-c['from'][j] for j in range(3)]
        c['faces']={}
        for f,(w,h) in {'north':(dims[0],dims[1]),'south':(dims[0],dims[1]),'east':(dims[2],dims[1]),'west':(dims[2],dims[1]),'up':(dims[0],dims[2]),'down':(dims[0],dims[2])}.items():
            c['faces'][f]={'uv':[x,y,x+min(32,w),y+min(32,h)],'texture':0}
        c['uuid']=str(uuid.uuid5(uuid.NAMESPACE_URL,'blast-quarry/v1/'+str(i)))
    legacy=json.loads((LEGACY/'geometry.json').read_text())
    for g in ['water','cooling']:
        src=[c for c in legacy['cubes'] if c['group']==g]
        lo=[min(c['from'][i] for c in src) for i in range(3)]
        hi=[max(c['to'][i] for c in src) for i in range(3)]
        offset=[(lo[0]+hi[0])/2,lo[1],(lo[2]+hi[2])/2]
        for c in src:
            c=copy.deepcopy(c)
            for k in ['from','to']:c[k]=[v-offset[i] for i,v in enumerate(c[k])]
            CUBES.append(c)
    out=io.BytesIO();atlas.save(out,format='PNG');png=out.getvalue()
    data={'revision':'art-v1','units_per_block':16,'texture_size':[1024,1024],
          'parts':{k:{'name':v[0],'description':v[1]} for k,v in PARTS.items()},'cubes':CUBES}
    image_uri='data:image/png;base64,'+base64.b64encode(png).decode()
    outputs={ART/'quarry.png':png,ART/'geometry.json':(json.dumps(data,ensure_ascii=False,indent=2)+'\n').encode()}
    payload={**data,'texture':image_uri}
    outputs[VIEW/'assets.js']=('window.QUARRY_ASSETS='+json.dumps(payload,ensure_ascii=False,separators=(',',':'))+';\n').encode()
    for group in PARTS:
        cubes=[copy.deepcopy(c) for c in CUBES if c['group']==group]
        elements=[{'name':c['name'],'type':'cube','uuid':c['uuid'],'from':c['from'],'to':c['to'],'origin':[0,0,0],'rotation':[0,0,0],'box_uv':False,'faces':c['faces']} for c in cubes]
        bb={'meta':{'format_version':'4.10','model_format':'free','box_uv':False},'name':group,'resolution':{'width':1024,'height':1024},'elements':elements,'outliner':[{'name':group,'origin':[0,0,0],'uuid':str(uuid.uuid5(uuid.NAMESPACE_URL,'quarry/'+group)),'children':[c['uuid'] for c in cubes]}],'textures':[{'name':'quarry.png','id':'0','uuid':str(uuid.uuid5(uuid.NAMESPACE_URL,'quarry/atlas')),'source':image_uri,'width':1024,'height':1024,'uv_width':1024,'uv_height':1024}]}
        outputs[ART/(group+'.bbmodel')]=(json.dumps(bb,ensure_ascii=False,separators=(',',':'))+'\n').encode()
    manifest={str(p.relative_to(ROOT)):hashlib.sha256(b).hexdigest() for p,b in outputs.items()}
    outputs[ART/'manifest.json']=(json.dumps(manifest,indent=2)+'\n').encode()
    return outputs

def main():
    p=argparse.ArgumentParser();p.add_argument('command',choices=['build','check']);args=p.parse_args()
    outputs=build_outputs()
    check_track_faces()
    for path,data in outputs.items():
        if args.command=='build':path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(data)
        elif not path.exists() or path.read_bytes()!=data:raise SystemExit('Out of sync: '+str(path))
    for c in CUBES:
        assert all(c['to'][i]>c['from'][i] for i in range(3)),c['name']
        for f in c['faces'].values():assert all(0<=v<=1024 for v in f['uv'])
    print(f'{args.command}: {len(PARTS)} parts, {len(CUBES)} cuboids, {len(outputs)} files; geometry and UV valid')

if __name__=='__main__':main()
