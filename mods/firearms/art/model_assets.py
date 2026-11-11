"""Original articulated carbine. One geometry source for held and inventory models."""
import json, random, struct, zlib, binascii
from pathlib import Path

def generate(root, save):
    a='assets/firearms/'
    colors=[(48,55,59),(68,76,81),(112,122,126),(23,28,31),(40,47,49),(153,133,86),(196,158,112),(62,72,65),(76,87,79),(31,38,34),(175,183,178),(252,222,151),(104,88,65),(85,94,97),(129,106,74),(237,234,209)]
    rng=random.Random(433); raw=b''
    for y in range(256):
        raw+=b'\0'
        for x in range(256):
            c=colors[(y//64)*4+x//64]
            # Brushed metal, restrained wear; UVs remain inside each material tile.
            n=rng.choice([-3,-1,0,0,1,2])+(2 if y%13==0 else 0)
            raw+=bytes(max(0,min(255,v+n)) for v in c)+b'\xff'
    def chunk(t,d):return struct.pack('>I',len(d))+t+d+struct.pack('>I',binascii.crc32(t+d)&0xffffffff)
    p=root/a/'textures/item/carbine.png';p.parent.mkdir(parents=True,exist_ok=True)
    p.write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',256,256,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw))+chunk(b'IEND',b''))
    groups={name:[] for name in ['body','stock','magazine','bolt','left_hand','left_arm','right_hand','flash']}
    def b(g,x,y,z,w,h,d,c=0):groups[g].append((x,y,z,w,h,d,c))
    # Slim receiver, stepped handguard, exposed barrel and slotted muzzle device.
    b('body',-.68,-1.25,-3.5,1.36,.25,7.2,1)
    b('body',-.85,-1,-3.5,1.7,1.5,7.2)
    b('body',-.68,.5,-3.5,1.36,.25,7.2,1)
    b('body',-.72,-1.65,-2.8,1.44,.55,5.8,1)
    b('body',-.8,-.95,-11,1.6,1.6,7.5,1)
    b('body',-.6,-1.18,-10.7,1.2,.23,7.1,4)
    b('body',-.31,-.3,-16.4,.62,.62,5.4,2)
    b('body',-.43,-.42,-18,.86,.86,1.8,3)
    for z in [-17.7,-17.1,-16.5]:
        b('body',-.45,-.29,z,.9,.13,.22,2)
    for z in [-10.5,-9.1,-7.7,-6.3,-4.9]:
        for x in [-.815,.785]:b('body',x,-.5,z,.03,.5,.7,3)
        b('body',-.4,-1.2,z,.8,.025,.65,3)
    b('body',-.5,.76,-10.8,1,.14,14.3,3)
    for i in range(24):b('body',-.57,.9,-10.7+i*.59,1.14,.12,.28,2)
    # Open rear aperture and fine front post; no solid cube obscuring the target.
    for x in [-.42,.26]:b('body',x,1.03,2.3,.16,.65,.5,3)
    b('body',-.42,1.03,2.3,.84,.16,.5,1)
    b('body',-.075,1.01,-10.3,.15,.63,.22,3)
    for x in [-.36,.28]:b('body',x,1.02,-10.3,.08,.4,.22,2)
    # Magazine well, pistol grip, trigger guard, pins, ejection-port recess and selector.
    b('body',-.78,-2.05,-2.9,1.56,.55,2.6,0)
    b('body',-.6,-3.65,1.5,1.2,2.2,1.35,4)
    b('body',-.63,-3.85,1.65,1.26,.28,1.35,3)
    b('body',-.55,-2.5,-.1,1.1,.15,1.8,1)
    b('body',-.55,-2.5,-.1,.15,.9,.18,1)
    b('body',-.12,-2.25,.75,.24,.65,.2,2)
    b('body',.855,-.25,-.4,.025,.63,2.1,3)
    b('body',.885,-.18,-.25,.025,.16,1.8,2)
    b('body',-.89,-.7,1.8,.05,.17,.65,2)
    for z in [-2.5,2.85]:
        for x in [-.9,.85]:b('body',x,-.9,z,.05,.18,.18,2)
    b('body',-.91,-.1,-2.1,.04,.11,.7,10)
    b('body',-.91,-.3,-2.1,.04,.07,.45,10)
    b('bolt',-.9,.4,3,1.8,.18,.3,2)
    # Curved silhouette approximated with narrow steps rather than one large cuboid.
    b('magazine',-.63,-3.2,-2.7,1.26,1.8,2.3,1)
    b('magazine',-.63,-4.5,-2.9,1.26,1.4,2.3,1)
    b('magazine',-.63,-5.4,-3.2,1.26,1,2.3,1)
    b('magazine',-.7,-5.65,-3.35,1.4,.27,2.55,3)
    for x in [-.66,.63]:
        for z in [-2.45,-1.65,-.85]:b('magazine',x,-4.9,z,.035,2.7,.12,3)
    b('stock',-.5,-.45,3.7,1,1,4.4,2)
    b('stock',-.83,-1.5,6.5,1.66,2.2,4,4)
    b('stock',-.7,.5,6.7,1.4,.35,2.8,0)
    b('stock',-.9,-2,10.1,1.8,3,.5,3)
    b('stock',-.86,-1.1,7.1,.035,.75,2,3)
    # Original neutral gloves and sleeves; animated separately from receiver.
    b('left_hand',-1.15,-2.45,-8.5,2.25,1.45,2.35,9)
    b('left_hand',-.95,-.95,-8.4,.55,.8,1.8,4)
    b('left_hand',.65,-1.9,-8.2,.6,1.6,1.7,4)
    b('left_arm',-1.4,-3.5,-7.7,2.5,1.2,2.4,8)
    b('left_arm',-2,-5,-6.8,2.9,1.7,5.5,7)
    b('left_arm',-2.55,-6.5,-3.3,3.3,2,5.4,7)
    b('right_hand',-.8,-3.4,1.1,1.9,1.8,2,9)
    b('right_hand',.7,-2,0,.4,.5,1.8,4)
    b('right_hand',-.6,-4.6,2.3,2.5,1.6,2.5,8)
    b('right_hand',-.2,-6,3.8,3,2.3,6.5,7)
    b('flash',-.08,-.08,-19.6,.16,.16,1.6,11)
    b('flash',-.65,-.07,-18.9,1.3,.14,.4,11)
    b('flash',-.07,-.65,-18.9,.14,1.3,.4,15)
    # The JSON representation uses translated coordinates; first person uses articulated bones.
    def element(v):
        x,y,z,w,h,d,c=v;u=(c%4)*4;vv=(c//4)*4
        return {'from':[x+8,y+9,z+4],'to':[x+w+8,y+h+9,z+d+4],'faces':{f:{'uv':[u,vv,u+3.8,vv+3.8],'texture':'#body'} for f in ['north','south','east','west','up','down']}}
    display={'gui':{'rotation':[15,135,-8],'translation':[0,0,0],'scale':[.6,.6,.6]},'thirdperson_righthand':{'rotation':[0,0,0],'translation':[0,2,1],'scale':[.85,.85,.85]},'thirdperson_lefthand':{'rotation':[0,0,0],'translation':[0,2,1],'scale':[.85,.85,.85]},'ground':{'scale':[.45,.45,.45]},'fixed':{'rotation':[0,90,0],'scale':[.65,.65,.65]}}
    els=[element(v) for g in ['body','stock','magazine','bolt'] for v in groups[g]]
    save(a+'models/item/service_carbine.json',{'textures':{'body':'firearms:item/carbine','particle':'firearms:item/carbine'},'elements':els,'display':display})
    save(a+'items/service_carbine.json',{'model':{'type':'minecraft:model','model':'firearms:item/service_carbine'}})
    (root/a/'models/item/service_carbine_view.json').unlink(missing_ok=True)
    source=['// Generated by art/model_assets.py; edit the geometry source.','package dev.firearms.client;','import net.minecraft.client.model.geom.*;','import net.minecraft.client.model.geom.builders.*;','public final class CarbineGeometry {',' public static ModelPart bake() {','  var mesh=new MeshDefinition(); var root=mesh.getRoot();']
    for name,cubes in groups.items():
        source.append('  root.addOrReplaceChild("'+name+'",CubeListBuilder.create()')
        for x,y,z,w,h,d,c in cubes:
            nums=','.join(f'{v:.4f}f' for v in (x,y,z,w,h,d))
            source.append(f'   .texOffs({c%4*64},{c//4*64}).addBox({nums})')
        source.append('   ,PartPose.ZERO);')
    source+=['  return LayerDefinition.create(mesh,256,256).bakeRoot();',' }','}']
    out=root.parent/'java/dev/firearms/client/CarbineGeometry.java';out.write_text('\n'.join(source)+'\n')
    return groups
