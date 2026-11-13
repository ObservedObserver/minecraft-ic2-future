"""Armory workshop art: original voxel geometry and deliberately placed 32px pixels.

All geometry stays inside one block. Front is north; blockstate rotations turn the
entire workstation, while loader ports remain available on every horizontal side.
Run standalone with build/check, or through the firearms asset generator.
"""
from pathlib import Path
import json,sys,tempfile
from PIL import Image,ImageDraw
from magazine_assets import magazine_cubes,loose_cubes,element as magazine_element
ROOT=Path(__file__).resolve().parents[1]/'src/main/resources'
PREFIX='assets/firearms/'
PALETTE={'armor':('#535e54','#707a68','#3d473f'),'steel':('#78858a','#b0bab9','#4c595f'),
         'edge':('#b9b9a4','#dedac0','#878e7f'),'rubber':('#242c2e','#354143','#171e20'),
         'copper':('#c15a36','#fc9982','#6d3421'),'brass':('#bb8d49','#e0bd75','#825d32'),'dark':('#333c41','#536067','#242c31'),
         'mat':('#38534e','#57716a','#293f3c'),'drawer':('#596451','#879178','#333e35'),
         'plate':('#d0c8a8','#e6ddbc','#7e826e'),'vent':('#313d3e','#64746e','#182326'),
         'port':('#263135','#6e7b76','#141d20'),'tray':('#56636a','#9aa8a8','#37444c')}

def generate(root,save):
    tex='textures/block/workshop/'
    for name,(base,hi,lo) in PALETTE.items():
        im=Image.new('RGB',(32,32),base);d=ImageDraw.Draw(im)
        if name in ['armor','steel','dark','edge','brass','copper']:
            d.line((0,0,31,0),fill=hi);d.line((0,1,0,29),fill=hi);d.line((1,31,31,31),fill=lo)
            # Sparse hand-positioned edge wear; no random noise or baked gradients.
            for x,y,w in [(4,2,3),(21,1,4),(29,9,2),(1,24,3)]:d.line((x,y,min(31,x+w),y),fill=hi)
            if name=='armor':
                d.line((2,26,29,26),fill=lo);d.line((2,27,29,27),fill=hi)
        elif name=='rubber':
            for y in range(2,32,4):d.line((0,y,31,y),fill=lo)
        elif name=='mat':
            d.rectangle((1,1,30,30),outline=hi);d.rectangle((3,3,28,28),outline=lo)
            for x in range(5,29,4):d.line((x,3,x,5),fill=hi)
            for y in range(8,29,4):d.line((3,y,5,y),fill=hi)
            # Small gunsmith marks on a maintenance mat.
            d.rectangle((21,21,26,25),outline=hi);d.line((19,27,27,27),fill=hi)
        elif name=='drawer':
            d.rectangle((1,2,30,29),outline=lo);d.line((2,3,29,3),fill=hi)
            d.rectangle((3,22,10,26),fill='#b9b59a');d.rectangle((4,23,7,24),fill=lo)
            for x in (3,28):d.point((x,5),fill='#b6bca5');d.point((x,27),fill=lo)
        elif name=='plate':
            d.rectangle((0,0,31,31),outline=lo);d.rectangle((2,2,29,29),outline=base)
            # Three diagonal armory marks and a small serial strip, readable at distance.
            for x in (4,12,20):d.polygon([(x,19),(x+4,7),(x+7,7),(x+3,19)],fill='#374440')
            d.rectangle((5,24,26,25),fill=lo);d.rectangle((21,23,26,27),fill='#bb8d49')
        elif name=='vent':
            d.rectangle((1,1,30,30),outline=hi)
            for y in range(6,27,5):d.rectangle((5,y,26,y+1),fill=lo);d.line((5,y+2,26,y+2),fill=hi)
        elif name=='port':
            d.rectangle((1,1,30,30),outline=hi);d.rectangle((4,4,27,27),fill=lo)
            d.rectangle((13,9,18,21),fill='#b8a473');d.rectangle((12,21,19,23),fill='#71817b')
            d.line((14,10,14,19),fill='#e0c795');d.polygon([(8,14),(5,14),(5,12),(2,16),(5,20),(5,18),(8,18)],fill=hi)
        elif name=='tray':
            d.rectangle((0,0,31,31),outline=hi);d.rectangle((3,3,28,28),fill=lo)
            for x in range(7,29,7):d.line((x,5,x,26),fill=base)
        p=root/PREFIX/tex/f'{name}.png';p.parent.mkdir(parents=True,exist_ok=True);im.save(p)
    # Item and block textures use separate atlases. Keep identical gun pixels
    # under the block path so these display parts resolve in the block atlas.
    magazine_atlas=root/PREFIX/'textures/item/carbine.png'
    if not magazine_atlas.is_file():magazine_atlas=ROOT/PREFIX/'textures/item/carbine.png'
    (root/PREFIX/tex/'magazine.png').write_bytes(magazine_atlas.read_bytes())
    textures={k:f'firearms:block/workshop/{k}' for k in PALETTE};textures['particle']=textures['armor']
    textures['magazine']='firearms:block/workshop/magazine'
    def model(loader):
        els=[]
        def box(name,lo,hi,material='armor',overrides=None):
            x,y,z=lo;X,Y,Z=hi;dx,dy,dz=X-x,Y-y,Z-z
            sizes={'north':(dx,dy),'south':(dx,dy),'east':(dz,dy),'west':(dz,dy),'up':(dx,dz),'down':(dx,dz)}
            faces={f:{'texture':'#'+material,'uv':[0,0,w,h]} for f,(w,h) in sizes.items()}
            for f,t in (overrides or {}).items():faces[f]={'texture':'#'+t,'uv':[0,0,16,16]}
            els.append({'name':name,'from':lo,'to':hi,'faces':faces})
        # Common family: reinforced olive cabinet, dark feet, brass corner catches.
        for x in (1,12.5):
            for z in (1,12.5):box('rubber foot',[x,0,z],[x+2.5,1,z+2.5],'rubber')
        box('plinth',[.75,1,.75],[15.25,2,15.25],'dark')
        height=7 if loader else 9
        box('armored cabinet',[1,2,1],[15,height,15])
        for x in (1,14):
            for z in (1,14):box('corner armor',[x-.25,2,z-.25],[x+1.25,height+.5,z+1.25],'dark')
        box('rear access panel',[3,2.5,15],[13,height-.5,15.15],'armor',{'south':'vent'})
        if not loader:
            for y in (2.5,5.6):
                box('tool drawer',[2,y,.75],[10.5,y+2.6,1],'armor',{'north':'drawer'})
                box('drawer pull',[4,y+1.6,.3],[8.5,y+2,.75],'dark')
                box('pull edge',[4.4,y+1.9,.25],[8.1,y+2.1,.65],'steel')
            box('narrow tool locker',[11,2.5,.72],[14,8.5,1],'armor',{'north':'vent'})
            for x in (.75,15):box('side cover',[x,2.6,3],[x+.25,8.5,13],'armor',{'west':'drawer','east':'drawer'})
            box('under worktop',[0,9,0],[16,9.7,16],'dark')
            box('steel worktop',[0,9.7,0],[16,10.5,16],'steel')
            box('front edge rail',[.5,9.7,0],[15.5,10.2,.35],'edge')
            box('maintenance mat',[2,10.5,2.2],[12.8,10.65,11.8],'mat',{'up':'mat'})
            # A deliberately simplified display carbine, recognizable by stock, receiver and barrel.
            box('display stock',[2.5,10.7,5.1],[5.3,11.4,7.1],'rubber')
            box('display receiver',[5,10.7,5.5],[8.5,11.7,6.8],'dark')
            box('display handguard',[8.5,10.7,5.6],[10.8,11.35,6.7],'dark')
            box('display barrel',[10.8,10.9,5.95],[13.6,11.25,6.35],'steel')
            # The display gun points east and lies on its side. Map gun -Z to
            # table +X and gun -Y to table +Z, keeping the feed end in its receiver.
            for i,(x,y,z,w,h,d,c) in enumerate(magazine_cubes()):
                cube=(-z-d,x,-y-h,d,w,h,c)
                part=magazine_element(cube,.34,(6.3625,10.95,6.324),'magazine')
                part['name']=f'display magazine {i}';els.append(part)
            box('display rail',[5.5,11.7,5.9],[8,11.95,6.4],'steel')
            for x in (9,9.7,10.4):box('guard grooves',[x,11.35,5.6],[x+.2,11.5,6.7],'rubber')
            # Rear tool caddy / separated tools, with steel vice on the right corner.
            box('tool caddy',[1.2,10.5,12.5],[9,12.5,14.8],'armor',{'south':'drawer'})
            box('caddy lid',[1,12.5,12.3],[9.2,12.9,15],'dark')
            box('caddy pull',[3.3,12.9,13],[6.3,13.2,13.5],'steel')
            box('vice base',[11,10.5,11],[14.6,11.2,14.7],'dark')
            box('vice body',[11.4,11.2,11.6],[14.2,12.5,14.2],'steel')
            for z in (11.4,13.5):box('vice jaw',[11.1,12.5,z],[14.4,13.4,z+.65],'dark')
            box('vice screw',[12.5,11.8,10.5],[13,12.3,11.6],'brass')
            box('vice handle',[11.7,11.8,10.15],[13.8,12.2,10.5],'steel')
            box('driver handle',[3,10.65,9.1],[5,11.1,9.65],'brass')
            box('driver shank',[5,10.7,9.3],[7.1,10.95,9.5],'steel')
            box('parts tray',[.75,10.5,1],[1.8,10.9,9.5],'dark',{'up':'tray'})
            box('armory stamp',[11.5,8.6,.48],[13.5,9.5,.7],'plate',{'north':'plate'})
        else:
            # Four-side input port faces remain clear with any hopper orientation.
            box('front magazine port',[5,2.5,.65],[11,6.6,1],'dark',{'north':'port'})
            box('rear magazine port',[5,2.5,15],[11,6.6,15.35],'dark',{'south':'port'})
            box('left magazine port',[.65,2.5,5],[1,6.6,11],'dark',{'west':'port'})
            box('right magazine port',[15,2.5,5],[15.35,6.6,11],'dark',{'east':'port'})
            box('bottom output throat',[5,0,5],[11,1,11],'dark',{'down':'port'})
            box('machine deck',[0,7,0],[16,8,16],'steel')
            box('deck inset',[2,8,2],[14,8.3,13.5],'rubber')
            # Tall open frame, actual negative space around the ram.
            for x in (2.5,11.5):
                box('press upright',[x,8,11.5],[x+2,14.8,14.2],'armor')
                box('upright highlight',[x,8.5,11.25],[x+.4,14,11.5],'steel')
            box('press crown',[2.5,14,11],[13.5,15.6,14.7],'dark')
            box('crown badge',[6.4,14.2,10.8],[9.6,15.4,11],'plate',{'north':'plate'})
            box('ram guide',[6.5,10.6,10],[9.5,13.6,12],'armor')
            box('polished ram',[7.25,9.5,9.8],[8.75,11.4,10.8],'steel')
            box('press shoe',[6.8,9.2,9.3],[9.2,9.7,11.4],'dark')
            box('magazine locator',[6,8.3,7],[10,8.7,11.3],'armor')
            # Same magazine in the loading jig, with its broad ribbed side
            # facing the player. The floorplate rests on the existing locator.
            for i,(x,y,z,w,h,d,c) in enumerate(loose_cubes()):
                cube=(-z-d,y,x,d,h,w,c)
                part=magazine_element(cube,.46,(7.1375,11.299,8.7),'magazine')
                part['name']=f'sample magazine {i}';els.append(part)
            # Ammo hopper nested within block bounds, with visible brass feed channels.
            box('feed tray floor',[4.5,14,4],[11.5,14.4,10.5],'dark')
            for x in (4,11.5):box('feed side',[x,14.4,3.5],[x+.5,16,11],'armor')
            for z in (3.5,10.5):box('feed end',[4.5,14.4,z],[11.5,16,z+.5],'armor')
            for x in (5.5,7.5,9.5):
                box('visible feed round',[x,14.4,5],[x+1,15,8.5],'copper')
                box('feed tip',[x+.2,14.5,8.5],[x+.8,14.9,9.2],'copper')
            box('feed chute',[5.5,12.5,8],[10.5,14,10.8],'dark')
            box('press lever',[13.5,8.5,7],[14.1,13,7.7],'steel')
            box('lever grip',[13.1,12.7,6.4],[14.5,13.6,8.3],'rubber')
            box('front catch tray',[2.5,8,1],[12.5,8.4,4.4],'dark',{'up':'tray'})
            for x in (3,12):box('tray rim',[x,8.4,1],[x+.5,8.8,4.4],'steel')
            for x in (2,12.8):box('front brass catches',[x,6.5,.5],[x+1.2,7.2,1],'brass')
        return {'ambientocclusion':True,'textures':textures,'elements':els,'display':{
            'gui':{'rotation':[25,225,0],'translation':[0,0,0],'scale':[.72,.72,.72]},
            'ground':{'translation':[0,3,0],'scale':[.3,.3,.3]},
            'fixed':{'rotation':[0,180,0],'scale':[.55,.55,.55]},
            'thirdperson_righthand':{'rotation':[75,45,0],'translation':[0,2.5,0],'scale':[.35,.35,.35]},
            'firstperson_righthand':{'rotation':[0,45,0],'scale':[.45,.45,.45]},
            'firstperson_lefthand':{'rotation':[0,225,0],'scale':[.45,.45,.45]}}}
    for key in ['gunsmith_bench','magazine_loader']:
        save(PREFIX+f'models/block/{key}.json',model(key=='magazine_loader'))
        save(PREFIX+f'blockstates/{key}.json',{'variants':{f'facing={d}':{'model':f'firearms:block/{key}','y':angle} for d,angle in [('north',0),('east',90),('south',180),('west',270)]}})
        save(PREFIX+f'items/{key}.json',{'model':{'type':'minecraft:model','model':f'firearms:block/{key}'}})
        for face in ['top','side','bottom']:(root/PREFIX/f'textures/block/{key}_{face}.png').unlink(missing_ok=True)

if __name__=='__main__':
    mode=sys.argv[1] if len(sys.argv)>1 else 'build'
    def build(root):
        def save(n,v):
            p=root/n;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(v,ensure_ascii=False,indent=2)+'\n')
        generate(root,save)
    if mode=='build':build(ROOT)
    elif mode=='check':
        with tempfile.TemporaryDirectory() as tmp:
            base=Path(tmp);build(base);files=[p for p in base.rglob('*') if p.is_file()]
            for p in files:assert (ROOT/p.relative_to(base)).read_bytes()==p.read_bytes(),str(p.relative_to(base))
            print(f'{len(files)} workshop assets match source')
    else:raise SystemExit('build or check')
