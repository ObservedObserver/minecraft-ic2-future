"""Original open reflex sight; one set of dimensions for mounted, held and inventory views."""
import json,random,math
from pathlib import Path
from PIL import Image

def item_selector(optic,model,fallback):
    return {'model':{'type':'minecraft:select','property':'minecraft:component','component':'firearms:optic',
        'cases':[{'when':'firearms:'+optic,'model':{'type':'minecraft:model','model':'firearms:item/'+model}}],
        'fallback':{'type':'minecraft:model','model':'firearms:item/'+fallback}}}

SCALE = .55
# +Z is toward the charging handle and stock. Mount over the rear receiver rail.
MOUNT_Z = 2.05
RAIL_Y = 1.02
# A shallow, wide window above the existing rail saddle. Keep eye relief and
# mounting depth unchanged; derive ADS height from the actual window centre.
HOOD_CENTRE_Y = 3.43
HOOD_HALF_STRAIGHT_X = .92
HOOD_HALF_STRAIGHT_Y = .48
HOOD_RADIUS = .78
APERTURE_Y = RAIL_Y + (HOOD_CENTRE_Y - RAIL_Y) * SCALE
# Match the reference's ~14% screen-width hood at 16:9, rather than scaling
# only its outline. Scale the entire optic around its sight line, preserving
# the approved eye relief and height; a narrow riser connects it to the rail.
COMPACT_SCALE = .60

def cubes():
    # Cuboids may rotate around their own centre. Keep angles in vanilla's supported set.
    parts=[]
    def b(x,y,z,w,h,d,c=0,angle=0):parts.append((x,y,z,w,h,d,c,angle))
    def beam(ax,ay,bx,by,t,z,d,c):
        cx,cy=(ax+bx)/2,(ay+by)/2
        length=math.hypot(bx-ax,by-ay)+.018
        angle=math.degrees(math.atan2(by-ay,bx-ax))%180
        if angle>90:angle-=180
        w,h=length,t
        if angle>45:angle-=90;w,h=h,w
        if angle< -45:angle+=90;w,h=h,w
        angle=round(angle*2)/2
        assert angle in [-45,-22.5,0,22.5,45],angle
        b(cx-w/2,cy-h/2,z,w,h,d,c,angle)
    # Low dovetail saddle, separate clamps, recessed centre and two mounting fasteners.
    b(-1.13,1.02,-1.15,2.26,.28,2.75,3)
    b(-1.30,1.14,-1.02,2.60,.19,2.62,1)
    for side in [-1,1]:
        x=-1.48 if side<0 else 1.22
        b(x,1.04,-.80,.26,.30,2.13,0)
        b(x,1.15,1.34,.26,.07,.13,2)
    # Tapered receiver body, with shoulders instead of a single rectangular block.
    b(-1.22,1.33,-.88,2.44,.50,2.48,0)
    b(-1.39,1.51,-.75,.24,.33,2.22,1,-22.5)
    b(1.15,1.51,-.75,.24,.33,2.22,1,22.5)
    b(-1.23,1.83,-.71,2.46,.19,2.12,1)
    b(-1.11,2.02,-.60,2.22,.09,1.82,0)
    b(-1.12,1.42,1.615,2.24,.29,.035,3)
    b(-.53,1.48,1.66,1.06,.13,.018,4)
    # Restrained engraved datum marks, well below the clear window.
    for x,w in [(-.37,.26),(-.04,.12),(.14,.23)]:b(x,1.52,1.682,w,.035,.012,2)
    b(-.22,2.09,.84,.44,.13,.30,3)
    b(-.065,2.20,1.05,.13,.025,.06,5)
    # Rounded rectangular hood: true diagonal facets replace the old stair-step silhouette.
    points=[]
    for cx,cy,start in [(HOOD_HALF_STRAIGHT_X,HOOD_CENTRE_Y-HOOD_HALF_STRAIGHT_Y,-90),
                        (HOOD_HALF_STRAIGHT_X,HOOD_CENTRE_Y+HOOD_HALF_STRAIGHT_Y,0),
                        (-HOOD_HALF_STRAIGHT_X,HOOD_CENTRE_Y+HOOD_HALF_STRAIGHT_Y,90),
                        (-HOOD_HALF_STRAIGHT_X,HOOD_CENTRE_Y-HOOD_HALF_STRAIGHT_Y,180)]:
        for degree in [start,start+45,start+90]:
            angle=math.radians(degree)
            points.append((cx+HOOD_RADIUS*math.cos(angle),cy+HOOD_RADIUS*math.sin(angle)))
    for i,(ax,ay) in enumerate(points):
        bx,by=points[(i+1)%len(points)]
        beam(ax,ay,bx,by,.180,.10,.57,0)
        # Narrow bevels on the front and rear edges show machined metal without a bright outline.
        beam(ax,ay,bx,by,.120,.685,.055,1)
        beam(ax,ay,bx,by,.105,.035,.055,4)
    # Two braced feet and small screw heads anchor the hood to the body.
    for x in [-1.45,1.14]:
        b(x,1.88,.02,.31,.50,.76,0)
        b(x+.055,2.06,.79,.20,.20,.035,2,45)
        b(x+.065,2.14,.833,.18,.035,.018,3)
    # Side adjustment dial: eight-sided cap with a recessed screwdriver slot and index ticks.
    b(1.38,1.43,-.40,.30,.48,.90,3)
    b(1.67,1.46,-.33,.16,.42,.76,4)
    b(1.66,1.56,-.43,.18,.22,.96,4)
    b(1.84,1.55,-.25,.025,.24,.58,1)
    b(1.87,1.64,-.21,.018,.045,.50,3)
    for z in [-.35,-.12,.11,.34]:b(1.845,1.49,z,.025,.045,.045,2)
    # Rear battery cover has a bevel, a seam and two countersunk screws.
    b(-.98,1.32,-1.02,1.96,.43,.12,4)
    b(-.84,1.39,-1.07,1.68,.28,.05,0)
    for x in [-.92,.73]:
        b(x,1.50,1.66,.17,.17,.025,1,45)
        b(x+.015,1.565,1.69,.14,.025,.012,3)
    # Size the physical attachment against the receiver; do not shrink the whole gun.
    mounted=[(x*SCALE,RAIL_Y+(y-RAIL_Y)*SCALE,MOUNT_Z+.48+(z-.48)*SCALE,w*SCALE,h*SCALE,d*SCALE,c,angle)
             for x,y,z,w,h,d,c,angle in parts]
    compact=[(x*COMPACT_SCALE,APERTURE_Y+(y-APERTURE_Y)*COMPACT_SCALE,
              MOUNT_Z+.48+(z-MOUNT_Z-.48)*COMPACT_SCALE,
              w*COMPACT_SCALE,h*COMPACT_SCALE,d*COMPACT_SCALE,c,angle)
             for x,y,z,w,h,d,c,angle in mounted]
    # Open-sided rail adapter. Its top overlaps the smaller saddle, so the
    # optic remains physically attached without lowering the eye onto stock.
    saddle_y=APERTURE_Y+(RAIL_Y-APERTURE_Y)*COMPACT_SCALE
    compact += [(-.56,RAIL_Y,MOUNT_Z+.05,1.12,.12,.86,3,0),
                (-.42,saddle_y-.09,MOUNT_Z+.05,.84,.11,.86,1,0)]
    for x in [-.36,.24]:
        compact.append((x,RAIL_Y+.10,MOUNT_Z+.12,.12,saddle_y-RAIL_Y-.08,.72,0,0))
    return compact

def generate(root,save):
    a='assets/firearms/';parts=cubes();rng=random.Random(1616)
    # Centre the standalone icon on the complete model, including its riser.
    y_edges=[y+h/2+sign*(abs(w*math.sin(math.radians(angle)))+abs(h*math.cos(math.radians(angle))))/2
             for x,y,z,w,h,d,c,angle in parts for sign in [-1,1]]
    icon_centre_y=(min(y_edges)+max(y_edges))/2
    palette=[(37,44,48),(65,74,78),(112,122,124),(15,20,23),(27,34,37),(87,43,35),(195,58,43),(47,63,65)]
    image=Image.new('RGBA',(256,128))
    for y in range(128):
        for x in range(256):
            color=palette[(y//64)*4+x//64];n=rng.choice([-2,-1,0,0,1,2])+(1 if y%7==0 else 0)
            image.putpixel((x,y),tuple(max(0,min(255,v+n)) for v in color)+(255,))
    texture=root/a/'textures/item/red_dot_sight.png';texture.parent.mkdir(parents=True,exist_ok=True);image.save(texture)
    def element(v,standalone=False):
        x,y,z,w,h,d,c,angle=v;u=c%4*4;vv=c//4*8
        offset=(8,8-icon_centre_y,8-.48-MOUNT_Z) if standalone else (8,9,4)
        result={'from':[x+offset[0],y+offset[1],z+offset[2]],'to':[x+w+offset[0],y+h+offset[1],z+d+offset[2]],
            'faces':{f:{'uv':[u,vv,u+3.8,vv+7.8],'texture':'#optic'} for f in ['north','south','east','west','up','down']}}
        if angle:result['rotation']={'origin':[x+w/2+offset[0],y+h/2+offset[1],z+d/2+offset[2]],'axis':'z','angle':angle,'rescale':False}
        return result
    save(a+'models/item/red_dot_sight.json',{'textures':{'optic':'firearms:item/red_dot_sight','particle':'firearms:item/red_dot_sight'},
        'elements':[element(v,True) for v in parts],'display':{
            'gui':{'rotation':[12,160,-8],'scale':[3.7,3.7,3.7]},'ground':{'scale':[.8,.8,.8]},
            'firstperson_righthand':{'rotation':[0,25,0],'translation':[0,0,0],'scale':[1.5,1.5,1.5]},'fixed':{'scale':[1.5,1.5,1.5]}}})
    save(a+'items/red_dot_sight.json',{'model':{'type':'minecraft:model','model':'firearms:item/red_dot_sight'}})
    mounted=json.loads((root/a/'models/item/service_carbine.json').read_text())
    from model_assets import rear_sight_cubes
    rear_bounds={(x+8,y+9,z+4,x+w+8,y+h+9,z+d+4) for x,y,z,w,h,d,c in rear_sight_cubes()}
    # The optic replaces the rear aperture at this mounting position; the bare model keeps it.
    mounted['elements']=[e for e in mounted['elements'] if tuple(e['from']+e['to']) not in rear_bounds]
    mounted['textures']['optic']='firearms:item/red_dot_sight';mounted['elements'] += [element(v) for v in parts]
    save(a+'models/item/service_carbine_red_dot.json',mounted)
    save(a+'items/service_carbine.json',item_selector('red_dot_sight','service_carbine_red_dot','service_carbine'))
    source=['// Generated by art/red_dot_assets.py; edit the geometry source.','package dev.firearms.client;',
        'import net.minecraft.client.model.geom.*;','import net.minecraft.client.model.geom.builders.*;',
        'final class RedDotGeometry {',f' static final float APERTURE_Y={APERTURE_Y:.6f}f;',' static ModelPart bake(){','  var mesh=new MeshDefinition();']
    for i,(x,y,z,w,h,d,c,angle) in enumerate(parts):
        values=','.join(f'{v:.4f}f' for v in (-w/2,-h/2,-d/2,w,h,d))
        pose=','.join(f'{v:.6f}f' for v in (x+w/2,y+h/2,z+d/2,0,0,math.radians(angle)))
        source.append(f'  mesh.getRoot().addOrReplaceChild("part_{i}",CubeListBuilder.create().texOffs({c%4*64},{c//4*64}).addBox({values}),PartPose.offsetAndRotation({pose}));')
    source+=['  return LayerDefinition.create(mesh,256,128).bakeRoot();',' }','}']
    (root.parent/'java/dev/firearms/client/RedDotGeometry.java').write_text('\n'.join(source)+'\n')
    for locale,i in [('zh_cn',0),('en_us',1)]:
        path=root/a/'lang'/f'{locale}.json';lang=json.loads(path.read_text())
        for key,values in {
            'item.firearms.red_dot_sight':('红点瞄准镜','Red Dot Sight'),
            'tooltip.firearms.optic_installed':('已安装 %s · 第一人称右键瞄准','Installed: %s · hold use to aim in first person'),
            'tooltip.firearms.red_dot':('制式卡宾枪配件 · 1 倍开放式红点 · 枪械工作台装卸','Service carbine optic · 1× reflex sight · fit/remove at gunsmith bench'),
            'firearms.slot.barrel_kit':('枪管/配件','Barrel/part')}.items():lang[key]=values[i]
        save(a+'lang/'+locale+'.json',lang)
    ingredients=['minecraft:iron_ingot','minecraft:iron_ingot','minecraft:glass_pane','minecraft:redstone']
    save('data/firearms/recipe/red_dot_sight.json',{'type':'minecraft:crafting_shapeless','ingredients':ingredients,'result':{'id':'firearms:red_dot_sight','count':1}})
    criteria={f'ingredient_{i}':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':[item]}]}} for i,item in enumerate(sorted(set(ingredients)))}
    criteria['has_recipe']={'trigger':'minecraft:recipe_unlocked','conditions':{'recipes':['firearms:red_dot_sight']}}
    save('data/firearms/advancement/recipes/red_dot_sight.json',{'parent':'minecraft:recipes/root','criteria':criteria,'requirements':[list(criteria)],'rewards':{'recipes':['firearms:red_dot_sight']}})

if __name__=='__main__':
    root=Path(__file__).resolve().parents[1]/'src/main/resources'
    def save(name,data):
        p=root/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n')
    generate(root,save)
