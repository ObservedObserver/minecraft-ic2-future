#!/usr/bin/env python3
"""Cuboid source, Blockbench modded entity, Java layer and shared WebGL preview."""
import argparse, base64, hashlib, itertools, json, struct, uuid, zlib
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
ART=ROOT/'mods/ic2/art/tunnel-boring'
PREVIEW=ROOT/'docs/design/tunnel-boring-art/model-preview'
PALETTE={
 'ivory':'d7c9af','ivory_light':'eee2c9','ivory_shadow':'b9ab94','gold':'dbaa28','gold_light':'f2c64a',
 'charcoal':'353638','track':'303134','steel':'777979','slab':'a2a3a1','darksteel':'505255',
 'ice':'8fcee8','teal':'178d9c','sponge':'e4bd36','copper':'c88451','wood':'986337','leather':'40413f',
 'green':'73ad28','orange':'e87419','skin':'b58158','shirt':'279997','pants':'42476a','hair':'503623','black':'202628','screen':'8ca1a0','silver':'b4b8b8'}
MATERIALS=list(PALETTE)
SIZE=512
CUBES=[]

def cube(group,name,a,b,mat):
 assert all(b[i]>a[i] for i in range(3)),name
 CUBES.append({'group':group,'name':name,'from':list(a),'to':list(b),'material':mat})

def body():
 c=lambda n,a,b,m:cube('body',n,a,b,m)
 # 44 x 40 units = 2.75 x 2.5 blocks. Nose points towards -Z.
 c('belly',(-18,5,-20),(18,10,20),'charcoal')
 c('floor',(-15,10,-19),(15,14,19),'ivory_shadow')
 for side in [-1,1]:
  x=side*18
  c(f'track_{side}',(x-3.75,1,-17),(x+3.75,9,17),'track')
  c(f'track_upper_{side}',(x-3.5,9,-16),(x+3.5,11,16),'track')
  c(f'track_lower_{side}',(x-3.5,0,-16),(x+3.5,1,16),'track')
  for z in [-15,15]: c(f'track_end_{side}_{z}',(x-3.5,2,z-3),(x+3.5,8,z+3),'track')
  c(f'low_sill_{side}',(x-4,11,-20),(x+4,18,20),'ivory')
  c(f'inner_rim_{side}',(side*7-1,18,-18),(side*7+1,24,13),'ivory_light')
  for z in [-18,18]:
   c(f'corner_{side}_{z}',(x-3.5,18,z-2),(x+3.5,25,z+2),'ivory_light')
   c(f'corner_cap_{side}_{z}',(x-3,25,z-2),(x+3,27,z+2),'gold')
  for z in [-10,10]:
   ox=side*22
   a,b=(ox-.2,3,z-2),(ox+.2,7,z+2)
   # Outward plaques are inset inside the 44-unit body bounds.
   if side==1:a=(21,3,z-2);b=(22,7,z+2)
   else:a=(-22,3,z-2);b=(-21,7,z+2)
   c(f'track_gold_{side}_{z}',a,b,'gold')
 c('rear_sill',(-14,11,18),(14,17,20),'ivory')
 c('front_bulkhead',(-14,14,-19.75),(14,26.75,-17),'ivory_light')
 c('seat_base',(-5,14,1),(5,18,8),'leather')
 c('seat_cushion',(-5,18,0),(5,20,7),'charcoal')
 c('seat_back',(-5,20,5),(5,31,8),'leather')
 c('console_stem',(-3,14,-12),(3,22,-8),'charcoal')
 c('console',(-5,22,-14),(5,26,-7),'darksteel')
 c('console_switch',(-1.5,25.6,-12),(1.5,26.6,-9),'gold_light')

def head():
 c=lambda n,a,b,m:cube('head',n,a,b,m)
 c('backplate',(-22,2,-23),(22,38,-20),'ivory')
 c('rim_left',(-24,9,-26),(-20,31,-22),'ivory_light')
 c('rim_right',(20,9,-26),(24,31,-22),'ivory_light')
 c('rim_top',(-20,36,-26),(20,40,-22),'ivory_light')
 c('rim_bottom',(-20,0,-26),(20,4,-22),'ivory_light')
 c('cutting_plate',(-20,4,-25),(20,36,-23),'steel')
 # Large stepped cross, modeled in relief. No circular mesh or fine teeth.
 c('hub_vertical',(-6,9,-27),(6,31,-25),'darksteel')
 c('hub_left',(-12,15,-27),(-6,25,-25),'darksteel')
 c('hub_right',(6,15,-27),(12,25,-25),'darksteel')
 c('hub_center',(-4,17,-28),(4,23,-27),'charcoal')
 for x in [-21,21]:
  for y in [5,35]:
   c(f'tooth_mount_{x}_{y}',(x-3,y-4,-26.5),(x+3,y+4,-22),'gold')
   c(f'tooth_{x}_{y}',(x-2.5,y-3,-28),(x+2.5,y+3,-24.5),'ivory_light')

def module(group,x,z,kind):
 # Shared cartridge envelope 12 x 12 x 13. Faces point outward on shoulder slots.
 def c(n,a,b,m):cube(group,n,(x+a[0],18+a[1],z+a[2]),(x+b[0],18+b[1],z+b[2]),m)
 c('socket',(-6,0,-6),(6,1,6),'charcoal')
 for xx in [-5,5]:c(f'rail_{xx}',(xx-.6,1,-4.5),(xx+.6,2,4.5),'darksteel')
 if kind=='water':
  c('water_channel',(-6,1,-6),(6,4,6),'teal')
  c('sponge',(-5,4,-5),(5,11,5),'sponge')
  for xx in [-5.5,5.5]:c('cradle', (xx-.5,4,-5),(xx+.5,5.5,5),'ivory_light')
  for zz in [-5.5,5.5]:c('end_cradle',(-6,4,zz-.5),(6,6,zz+.5),'ivory')
 elif kind=='battery':
  for xx in [-3.2,3.2]:
   c('cell',(xx-2.6,1,-5),(xx+2.6,11,5),'charcoal')
   c('terminal',(xx-1.6,11,-4),(xx+1.6,12.5,-1),'copper')
  c('band_top',(-6,11,-.8),(6,12,1),'ivory_light')
  for xx in [-5.5,5.5]:
   c('band_side',(xx-.5,2,-.8),(xx+.5,11,1),'ivory_light')
   c('status',(xx-.55,5,2.5),(xx+.55,7,4),'green')
 elif kind=='cooling':
  c('ice_core',(-4.8,1,-5.8),(4.8,10,5.8),'ice')
  for zz in [-4,0,4]:
   c('rib_top',(-6,10,zz-1),(6,12,zz+1),'charcoal')
   for xx in [-5,5]:c('rib_side',(xx-1,1,zz-1),(xx+1,10,zz+1),'charcoal')
 elif kind=='lining':
  c('tray',(-6,1,-6),(6,3,6),'charcoal')
  for xx in [-5.5,5.5]:c('guide',(xx-.5,3,-5),(xx+.5,10,5),'charcoal')
  for i in range(3):
   c(f'slab_{i}',(-5,3+i*2.6,-5+i*1.3),(5,5.2+i*2.6,5-i*.3),'slab')
  c('pusher',(-5,3,-6),(5,6,-5),'ivory_light')
 elif kind=='cargo':
  c('case',(-5.7,1,-5),(5.7,9,5.5),'wood')
  c('lid',(-6,9,-5.8),(6,11,5.8),'ivory_light')
  c('top_latch',(-1,10,-5.5),(1,11.4,5.95),'ivory')
  for yy in [3.3,6.2]:c('drawer_seam',(-5.8,yy-.5,4.7),(5.8,yy+.5,5.7),'charcoal')
  c('handle_recess',(-2.8,4.7,4.8),(2.8,7.3,5.8),'black')
  c('handle',(-2,4.8,5),(2,5.8,6),'darksteel')
  c('latch',(-1.2,7,5),(1.2,10,6),'gold')
 elif kind=='generator':
  c('low_chamber',(-6,1,-5),(6,7,0),'charcoal')
  c('fire_frame_left',(-4.5,1,-6),(-3.5,7,-5),'charcoal')
  c('fire_frame_right',(3.5,1,-6),(6,7,-5),'charcoal')
  c('fire_frame_base',(-3.5,1,-6),(3.5,2,-5),'charcoal')
  c('fire_frame_top',(-3.5,5.8,-6),(3.5,7,-5),'charcoal')
  c('high_chamber',(-6,1,0),(6,13,6),'charcoal')
  c('fire',(-3.5,2,-6),(3.5,5.8,-5),'orange')
  for xx in [-6,6]:
   for yy in [6,9.5]:c('vent',(xx-.05 if xx<0 else xx-.95,yy,1),(xx+.95 if xx<0 else xx+.05,yy+1.5,5),'orange')
  c('heatshield',(-6.3,1,-6),(-4.5,8,-3.5),'silver')
 for xx in [-5.4,5.4]:
  for zz in [-4.8,4.8]:c('corner_clip',(xx-.8,2,zz-.8),(xx+.8,5,zz+.8),'gold')

def pilot():
 c=lambda n,a,b,m:cube('pilot',n,a,b,m)
 c('torso',(-4,20,-.5),(4,31,4),'shirt')
 c('head',(-4,31,-2),(4,37,5),'skin')
 c('hair_top',(-4,37,-2),(4,39,6),'hair')
 c('hair_back',(-4,31,5),(4,37,6),'hair')
 for x in [-6,4]:
  c('sleeve',(x,26,-1),(x+2,30,3),'shirt')
  c('arm',(x,24,-7),(x+2,27,0),'skin')
 for x in [-3,1]:
  c('thigh',(x,18,-7),(x+2,21,2),'pants')
  c('shin',(x,14,-8),(x+2,19,-6),'pants')
 for x in [-2.5,1]:c('eyes',(x,34,-2.08),(x+1.5,35,-1.08),'black')


def geometry():
 CUBES.clear();body();head()
 # Driver left is +X, right is -X. Front is -Z.
 module('water',15,-10,'water');module('battery',15,5,'battery')
 module('cooling',-15,-10,'cooling');module('lining',-15,5,'lining')
 module('cargo',0,14,'cargo');module('generator',0,14,'generator');pilot()
 for e in CUBES:
  if e['group']=='generator':
   a,b=e['from'],e['to'];e['from']=[-b[0],a[1],28-b[2]];e['to']=[-a[0],b[1],28-a[2]]
 for i,e in enumerate(CUBES):
  mi=MATERIALS.index(e['material']);u=(mi%4)*128;v=(mi//4)*64
  w,h,d=[e['to'][j]-e['from'][j] for j in range(3)]
  uv={'north':[u+d,v+d,u+d+w,v+d+h],'east':[u,v+d,u+d,v+d+h],'south':[u+2*d+w,v+d,u+2*d+2*w,v+d+h],'west':[u+d+w,v+d,u+2*d+w,v+d+h],'up':[u+d+w,v+d,u+d,v],'down':[u+d+2*w,v,u+d+w,v+d]}
  e.update({'uv_offset':[u,v],'faces':{k:{'uv':value,'texture':0} for k,value in uv.items()},'uuid':str(uuid.uuid5(uuid.NAMESPACE_URL,f'tbm/{e["group"]}/{i}/{e["name"]}'))})
 return CUBES

def texture():
 data=bytearray(SIZE*SIZE*4)
 for mi,(name,hexcol) in enumerate(PALETTE.items()):
  base=tuple(bytes.fromhex(hexcol));ox=(mi%4)*128;oy=(mi//4)*64
  for y in range(64):
   for x in range(128):
    # Deliberate coarse low-contrast patches, not fine noise.
    n=((x//3)*31+(y//3)*67+(x//3)*(y//3)*13+mi*11)%13
    shift=[-9,-6,-4,-2,0,0,0,0,2,3,4,6,8][n]
    col=[max(0,min(255,b+shift)) for b in base]
    if name=='sponge' and x%3==1 and y%3==1:col=[max(0,a-65) for a in base]
    if name=='ice':
     if (x//2+y//2)%5==0:col=[min(255,b+38) for b in base]
     elif (x//2-y//2)%5==0:col=[max(0,b-22) for b in base]
    if name=='track':col=[max(0,min(255,b+shift//2)) for b in base]
    if name=='wood' and y%6==0:col=[max(0,b-24) for b in base]
    idx=((oy+y)*SIZE+ox+x)*4;data[idx:idx+4]=bytes(col+[255])
 def chunk(k,d):return struct.pack('>I',len(d))+k+d+struct.pack('>I',zlib.crc32(k+d)&0xffffffff)
 raw=b''.join(b'\0'+data[y*SIZE*4:(y+1)*SIZE*4] for y in range(SIZE))
 return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',SIZE,SIZE,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw,9))+chunk(b'IEND',b'')

def write_json(p,v):p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(v,ensure_ascii=False,indent=2)+'\n')

def build():
 cubes=geometry();ART.mkdir(parents=True,exist_ok=True);PREVIEW.mkdir(parents=True,exist_ok=True)
 tex=texture();(ART/'tunnel_boring.png').write_bytes(tex);url='data:image/png;base64,'+base64.b64encode(tex).decode()
 groups=list(dict.fromkeys(e['group'] for e in cubes))
 model={'revision':'model-v1-r5','units_per_block':16,'front_axis':'-Z','body_bounds':[[-22,0,-20],[22,31,20]],'default_groups':[g for g in groups if g not in ['generator','pilot']], 'groups':groups,'texture_size':[SIZE,SIZE],'cubes':cubes}
 write_json(ART/'geometry.json',model)
 bb={'meta':{'format_version':'4.10','model_format':'modded_entity','box_uv':True},'name':'TunnelBoringMachine','model_identifier':'tunnel_boring_machine','modded_entity_version':'1.17','modded_entity_flip_y':True,'resolution':{'width':SIZE,'height':SIZE},'elements':[], 'outliner':[], 'textures':[{'name':'tunnel_boring.png','id':'0','uuid':str(uuid.uuid5(uuid.NAMESPACE_URL,'tbm/texture')),'width':SIZE,'height':SIZE,'uv_width':SIZE,'uv_height':SIZE,'source':url,'relative_path':'tunnel_boring.png','mode':'bitmap','visible':True,'saved':True}]}
 for e in cubes:
  bb['elements'].append({k:e[k] for k in ['name','from','to','faces','uv_offset','uuid']}|{'type':'cube','box_uv':True,'origin':[0,0,0],'rotation':[0,0,0],'inflate':0,'autouv':0,'color':groups.index(e['group'])%8})
 for group in groups:
  bb['outliner'].append({'name':group,'uuid':str(uuid.uuid5(uuid.NAMESPACE_URL,'tbm/group/'+group)),'origin':[0,0,0],'rotation':[0,0,0],'export':group!='pilot','visibility':group!='generator','isOpen':True,'children':[e['uuid'] for e in cubes if e['group']==group]})
 write_json(ART/'TunnelBoringMachine.bbmodel',bb)
 java=['// Generated by tools/tunnel_boring_assets.py. Art-stage model layer; not registered.','package ic2.art.tunnelboring;','','import net.minecraft.client.model.geom.PartPose;','import net.minecraft.client.model.geom.builders.CubeListBuilder;','import net.minecraft.client.model.geom.builders.LayerDefinition;','import net.minecraft.client.model.geom.builders.MeshDefinition;','','public final class TunnelBoringModelLayer {','  public static LayerDefinition create() {','    var mesh = new MeshDefinition();','    var root = mesh.getRoot();']
 f=lambda n:f'{float(n):.4f}F'
 for g in groups:
  if g=='pilot':continue
  java.append(f'    root.addOrReplaceChild("{g}", CubeListBuilder.create()')
  for e in cubes:
   if e['group']!=g:continue
   x,y,z=e['from'];X,Y,Z=e['to'];u,v=e['uv_offset']
   java.append(f'      .texOffs({u}, {v}).addBox({", ".join(f(n) for n in [-X,-Y,z,X-x,Y-y,Z-z])})')
  java.append('      , PartPose.offset(0.0F, 24.0F, 0.0F));')
 java+=['    return LayerDefinition.create(mesh, 512, 512);','  }','  public static net.minecraft.client.model.geom.ModelPart bakeDefault() {', '    var root = create().bakeRoot();', '    root.getChild("generator").visible = false;', '    return root;', '  }', '  private TunnelBoringModelLayer() {}','}']
 (ART/'TunnelBoringModelLayer.java').write_text('\n'.join(java)+'\n')
 (PREVIEW/'assets.js').write_text('window.TBM_ASSETS='+json.dumps(model|{'texture':url},ensure_ascii=False,separators=(',',':'))+';\n')
 write_json(ART/'manifest.json',{'revision':'model-v1-r5','cubes':len(cubes),'parts':{g:sum(e['group']==g for e in cubes) for g in groups},'files':{p.name:hashlib.sha256(p.read_bytes()).hexdigest() for p in ART.iterdir() if p.name in ['geometry.json','TunnelBoringMachine.bbmodel','TunnelBoringModelLayer.java','tunnel_boring.png']}})
 print(f'Built {len(cubes)} cuboids, {len(groups)} groups, 512px atlas; Blockbench, Java layer and same-source preview.')

def exposed_coplanar_overlaps(cubes):
 """Flag overlapping same-facing surfaces not covered at their intersection center.

 This is a targeted guard for the demonstrated plate/track defect, not a complete
 mesh intersection or occlusion proof. Opposite-facing attachment faces are valid.
 """
 found=[]
 for a,b in itertools.combinations(cubes,2):
  for axis in range(3):
   other=[i for i in range(3) if i!=axis]
   lo=[max(a['from'][i],b['from'][i]) for i in other]
   hi=[min(a['to'][i],b['to'][i]) for i in other]
   if any(y-x<.0001 for x,y in zip(lo,hi)):continue
   for key,sign in [('from',-1),('to',1)]:
    plane=a[key][axis]
    if abs(plane-b[key][axis])>.0001:continue
    sample=[0,0,0];sample[axis]=plane+sign*.001
    for i,l,h in zip(other,lo,hi):sample[i]=(l+h)/2
    if not any(all(c['from'][i]<sample[i]<c['to'][i] for i in range(3)) for c in cubes):
     found.append([a['group']+'/'+a['name'],b['group']+'/'+b['name'],'xyz'[axis]+key])
 return found

def check():
 model=json.loads((ART/'geometry.json').read_text());assert model['cubes']==geometry(), 'Stale geometry; rebuild';bb=json.loads((ART/'TunnelBoringMachine.bbmodel').read_text());assert len(bb['elements'])==len(model['cubes'])
 for e in model['cubes']:
  assert all(e['to'][i]-e['from'][i]>=1-1e-7 for i in range(3)),e['name']
  if e['group'] not in ['head','pilot']:
   assert -22.01<=e['from'][0] and e['to'][0]<=22.01,e['name']
   assert -20.01<=e['from'][2] and e['to'][2]<=20.01,e['name']
  for f in e['faces'].values():assert all(0<=v<=SIZE for v in f['uv']),e['name']
 for g in ['cargo','generator']:
  active=[e for e in model['cubes'] if e['group'] not in ({'cargo','generator'}-{g}) and e['group']!='pilot']
  overlaps=exposed_coplanar_overlaps(active);assert not overlaps,overlaps
  bounds=[[min(e['from'][i] for e in active) for i in range(3)],[max(e['to'][i] for e in active) for i in range(3)]]
  # Body incl installed modules <=3 x3; front part is separate.
  assert bounds[1][0]-bounds[0][0]<=48.01 and bounds[1][2]-bounds[0][2]<=48.01,bounds
 print('Checked fresh geometry, minimum Box UV size, UV bounds, exposed coplanar overlaps and 3x3 bounds in both configurations; game integration not tested.')
if __name__=='__main__':
 p=argparse.ArgumentParser();p.add_argument('command',choices=['build','check']);a=p.parse_args();build() if a.command=='build' else check()
