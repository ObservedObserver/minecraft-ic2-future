#!/usr/bin/env python3
"""Cuboid source, Blockbench modded entity, Java layer and shared WebGL preview."""
import argparse, base64, hashlib, itertools, json, math, struct, uuid, zlib
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
ART=ROOT/'mods/infrastructure/art/tunnel-boring'
PREVIEW=ROOT/'docs/design/tunnel-boring-art/model-preview'
PALETTE={
 'ivory':'d7c9af','ivory_light':'eee2c9','ivory_shadow':'b9ab94','gold':'dbaa28','gold_light':'f2c64a',
 'charcoal':'353638','track':'303134','steel':'6d6c69','slab':'a2a3a1','darksteel':'505255',
 'ice':'8fcee8','teal':'178d9c','sponge':'e4bd36','sponge_dark':'a57418','copper':'c88451','wood':'986337','leather':'40413f',
 'green':'73ad28','orange':'e87419','ember':'ee7d14','skin':'b58158','shirt':'279997','pants':'42476a','hair':'503623','black':'202628','screen':'8ca1a0','silver':'b4b8b8'}
MATERIALS=list(PALETTE)
SIZE=512
HEIGHT=1024
CUBES=[]
HEAD_GROUPS={f'head_{n}':n for n in [3,4,5,7]}

def cube(group,name,a,b,mat):
 assert all(b[i]>a[i] for i in range(3)),name
 CUBES.append({'group':group,'name':name,'from':list(a),'to':list(b),'material':mat})

def body():
 c=lambda n,a,b,m:cube('body',n,a,b,m)
 # The carrier is narrower than the tracks. Body width 48; rear lid reaches Z=21.
 c('belly',(-17,5,-19),(17,11,19),'charcoal')
 c('floor',(-14,11,-19),(14,15,19),'ivory_shadow')
 for side in [-1,1]:
  x=side*18.75
  for y0,y1,l in [(0,1,16),(1,2,17),(2,3,18),(3,10,19),(10,11,18),(11,12,17),(12,13,16)]:
   c(f'track_{side}_{y0}',(x-5.25,y0,-l),(x+5.25,y1,l),'track')
  # Plaques stand proud of a continuous dark belt, within the body bounds.
  for z in [-11,11]:
   a,b=(-24,4,z-2),(-23,9,z+2)
   if side>0:a,b=(23,4,z-2),(24,9,z+2)
   c(f'track_gold_{side}_{z}',a,b,'gold')
  x=side*14
  c(f'carrier_{side}',(x-6,13,-20),(x+6,18,20),'ivory')
  c(f'inner_wall_{side}',(side*7-1,18,-18),(side*7+1,27,7),'ivory_light')
  # Low outer cradle with stepped end cheeks; no fence-like corner posts.
  ox=side*20
  c(f'outer_lower_{side}',(ox-1,18,-19),(ox+1,21,19),'ivory')
  for z in [-18,17]:
   c(f'outer_cheek_{side}_{z}',(ox-1,21,z-2),(ox+1,25,z+2),'ivory_light')
  c(f'front_shoulder_{side}',(x-6,18,-20),(x+6,24,-18),'ivory')
 for side in [-1,1]:
  x=side*14
  c('rear_mount_cheek',(x-7,18,14),(x+7,26,20),'ivory')
  ox=side*19
  c('rear_mount_cap',(ox-2,26,17),(ox+2,28,20),'gold')
 c('cooling_riser',(8,18,-19),(20,25,-1),'ivory_shadow')
 c('rear_sill',(-8,13,18),(8,20,20),'ivory')
 c('front_bulkhead',(-8,15,-20),(8,28,-18),'ivory_light')
 c('seat_base',(-5,15,1),(5,18,8),'leather')
 c('seat_cushion',(-5,18,0),(5,20,7),'charcoal')
 c('seat_back',(-5,20,4),(5,31,6),'leather')
 c('console_stem',(-3,15,-12),(3,22,-8),'charcoal')
 c('console',(-5,22,-14),(5,27,-8),'darksteel')
 c('console_switch',(-2,26,-14.5),(2,28,-13.5),'gold_light')

def head(blocks):
 # Exact physical width/height, with the lower edge on the vehicle's floor.
 # All sizes meet the same body plane Z=-20; the body itself never scales.
 group=f'head_{blocks}';size=16*blocks;half=size//2
 c=lambda n,a,b,m:cube(group,n,a,b,m)
 c('backplate',(-half,0,-23),(half,size,-20),'charcoal' if blocks==7 else 'ivory')
 c('cutting_plate',(-half+1,1,-26),(half-1,size-1,-23),'darksteel' if blocks==7 else 'steel')
 c('mount_interface',(-6,18,-21),(6,30,-20),'darksteel')
 r=size//4;stem=size//12;mid=size//2
 c('hub_vertical',(-stem,mid-r,-26),(stem,mid+r,-25),'charcoal')
 c('hub_left',(-r,mid-stem,-26),(-stem,mid+stem,-25),'charcoal')
 c('hub_right',(stem,mid-stem-1,-26),(r,mid+stem-1,-25),'charcoal')
 c('hub_step_left',(-stem-2,mid-r+3,-26),(-stem,mid-stem,-25),'charcoal')
 c('hub_step_right',(stem,mid+stem-1,-26),(stem+2,mid+r-3,-25),'charcoal')
 tooth=blocks;mount=tooth+1;edge=mount+1
 for x in [-half+edge,half-edge]:
  for y in [edge,size-edge]:
   c(f'tooth_mount_{x}_{y}',(x-mount,y-mount,-25),(x+mount,y+mount,-23),'gold')
   c(f'tooth_{x}_{y}',(x-tooth,y-tooth,-28),(x+tooth,y+tooth,-24),'silver')

def module(group,x,z,kind):
 # Interfaces fit the carrier, shells retain their individual proportions.
 mount_y=25 if kind=='cooling' else 20
 def c(n,a,b,m):cube(group,n,(x+a[0],mount_y+a[1],z+a[2]),(x+b[0],mount_y+b[1],z+b[2]),m)
 def cap(xx,zz,y=7):c('gold_upper',(xx-1,y,zz-1),(xx+1,y+3,zz+1),'gold')
 if kind=='water':
  c('channel',(-6,0,-9),(6,3,9),'teal')
  c('sponge',(-4.5,3,-8.5),(4.5,9,8.5),'sponge')
  for xx in [-5.25,5.25]:
   c('cream_lower_cheek',(xx-.75,3,-6.5),(xx+.75,6,7.5),'ivory')
   c('cream_step_cheek',(xx-.75,6,-1),(xx+.75,9,7.5),'ivory_light')
  for xx in [-5,5]:
   for zz in [-8,8]:
    c('channel_corner',(xx-1,3,zz-1),(xx+1,5,zz+1),'teal')
    cap(xx,zz,5 if zz<0 else 6)
 elif kind=='battery':
  c('socket',(-6,0,-7),(6,1,7),'charcoal')
  for xx in [-3.25,3.25]:
   c('cell',(xx-2.75,1,-6.5),(xx+2.75,10,6.5),'charcoal')
   c('terminal_plinth',(xx-2,10,-6),(xx+2,11,-2),'charcoal')
   c('rear_cell_top',(xx-2,10,3),(xx+2,12,6.5),'charcoal')
   c('terminal',(xx-1.5,11,-5.5),(xx+1.5,12.5,-3),'copper')
  c('band_top',(-6,11,-1.5),(6,12.5,3),'ivory_light')
  for xx in [-5.5,5.5]:
   c('band_side',(xx-.5,1,-1.5),(xx+.5,11,3),'ivory_light')
   c('band_return',(xx-.5,1,-5),(xx+.5,3,-1.5),'ivory')
   for zz in [3.5,5.5]:c('status',(xx-.6,5,zz-.5),(xx+.6,7,zz+.5),'green')
  for xx in [-5,5]:
   for zz in [-6,6]:
    cap(xx,zz,8)
    c('gold_foot',(xx-1,0,zz-1),(xx+1,2,zz+1),'gold')
 elif kind=='cooling':
  c('ice_core',(-5,0,-8),(5,10,8),'ice')
  # Broad, stepped shoulders approximate the draft's chamfer with native boxes.
  for zz in [-4,2,7]:
   for xx in [-5.5,5.5]:c('rib_vertical',(xx-.5,0,zz-1.5),(xx+.5,8,zz+1.5),'charcoal')
   for xx in [-5,5]:c('rib_shoulder',(xx-1,8,zz-1.5),(xx+1,10,zz+1.5),'charcoal')
   c('rib_crown',(-5,10,zz-1.5),(5,12,zz+1.5),'charcoal')
  for xx in [-5,5]:
   c('front_post',(xx-1,0,-9),(xx+1,7,-7),'charcoal')
   cap(xx,-8,7);cap(xx,8,9)
   c('gold_foot',(xx-1,0,-9),(xx+1,2,-7),'gold')
 elif kind=='lining':
  c('tray',(-6,0,-8),(6,3,8),'charcoal')
  for xx in [-5.5,5.5]:
   c('side_guide',(xx-.5,3,-7),(xx+.5,5,7),'charcoal')
   c('rear_guide',(xx-.5,5,5),(xx+.5,10,8),'charcoal')
   if xx>0:c('long_guide',(xx-.5,5,-2),(xx+.5,10,5),'charcoal')
  for i in range(3):c(f'panel_{i}',(-5,3+i*2,-6+i),(5,5+i*2,7),'slab')
  c('front_pusher',(-4,0,-8.5),(4,4,-7.5),'ivory_light')
  for xx in [-5,5]:
   cap(xx,-7,3);cap(xx,7,7)
 elif kind=='cargo':
  c('wood_case',(-7,0,-6),(7,8,6),'wood')
  c('lid',(-8,8,-7),(8,10,7),'ivory_light')
  c('top_strap',(-2,10,-7),(2,11,7),'ivory')
  c('front_strap',(-1.5,6,5),(1.5,10,7),'ivory_light')
  c('latch',(-1,4,5),(2,7,7),'gold')
  c('key_cut',(0,5,6),(1,6,8),'charcoal');CUBES[-1]['void']=True
  c('key_recess',(0,5,5),(1,6,6),'copper')
  c('drawer_seam',(-6,3,5),(6,4,6),'charcoal')
  for xx in [-6.5,6.5]:
   for zz in [-5,5]:
    c('corner_post',(xx-1,0,zz-1),(xx+1,8,zz+1),'charcoal')
    cap(xx,zz,5)
    c('gold_foot',(xx-1,0,zz-1),(xx+1,2,zz+1),'gold')
  # Grey rim is flush with the wood; the black opening is one unit behind it.
  for side in [-1,1]:
   xx=side*6.5
   c('handle_back',(xx-.5,3,-2),(xx+.5,6,2),'black')
   for yy in [3,5]:c('handle_rail',(xx-.5,yy,-2),(xx+.5,yy+1,2),'darksteel')
   for zz in [-2,1]:c('handle_end',(xx-.5,4,zz),(xx+.5,5,zz+1),'darksteel')
 elif kind=='generator':
  c('low_chamber',(-6,0,-5),(6,7,0),'charcoal')
  # Furnace front is recessed behind a one-unit frame.
  c('fire_back',(-4,1,-5),(3,6,-4),'orange')
  c('fire_left',(-6,0,-6),(-4,7,-5),'charcoal')
  c('fire_right',(3,0,-6),(6,7,-5),'charcoal')
  c('fire_bottom',(-4,0,-6),(3,1,-5),'charcoal')
  c('fire_top',(-4,6,-6),(3,7,-5),'charcoal')
  c('high_chamber',(-5,0,0),(5,13,6),'charcoal')
  # Vent faces point sideways; the glowing strips sit behind the surrounding rim.
  for xx in [-5.5,5.5]:
   c('vent_wall',(xx-.5,0,0),(xx+.5,4,6),'charcoal')
   c('vent_middle',(xx-.5,6,0),(xx+.5,8,6),'charcoal')
   c('vent_top',(xx-.5,10,0),(xx+.5,13,6),'charcoal')
   for zz in [0,5]:c('vent_jamb',(xx-.5,4,zz),(xx+.5,10,zz+1),'charcoal')
   for yy in [4,8]:
    ix=-4.5 if xx<0 else 4.5
    c('hot_vent',(ix-.5,yy,1),(ix+.5,yy+2,5),'ember')
  for yy in [8,11]:
   c('outward_cut',(0,yy,-1),(5,yy+1,1),'charcoal');CUBES[-1]['void']=True
   c('outward_vent',(0,yy,1),(5,yy+1,2),'ember')
  c('silver_side',(4.5,0,-6),(6.5,8,0),'silver')
  c('silver_top',(3,7,-6),(4.5,8,0),'silver')
  for xx in [-5,5]:
   cap(xx,-5,5)
   c('gold_foot',(xx-1,0,-6),(xx+1,2,-4),'gold')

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


def carve(a,b):
 """Subtract a later solid from an earlier one, retaining integer native boxes."""
 lo=[max(a['from'][i],b['from'][i]) for i in range(3)]
 hi=[min(a['to'][i],b['to'][i]) for i in range(3)]
 if any(hi[i]<=lo[i] for i in range(3)):return [a]
 parts=[];left=a['from'][:];right=a['to'][:]
 for axis in range(3):
  if left[axis]<lo[axis]:
   end=right[:];end[axis]=lo[axis];parts.append(a|{'from':left[:],'to':end});left[axis]=lo[axis]
  if right[axis]>hi[axis]:
   start=left[:];start[axis]=hi[axis];parts.append(a|{'from':start,'to':right[:]});right[axis]=hi[axis]
 return parts

def solid_boxes():
 # One model unit is one texture pixel. Integer cuts prevent sub-pixel Box UVs.
 # Later solids replace earlier material; openings are cut before native export.
 source=[]
 for e in CUBES:
  a=[round(v) for v in e['from']];b=[max(a[i]+1,round(e['to'][i])) for i in range(3)]
  source.append(e|{'from':a,'to':b})
  if e['group']=='water' and e['name']=='sponge':
   sponge_parts=[source.pop()]
   holes=[];floors=[]
   for xx in [-17,-15,-12]:
    for zz in [-17,-14,-11,-8,-5]:
     holes.append({'from':[xx,28,zz],'to':[xx+1,30,zz+1]})
     floors.append(e|{'name':'pore_floor','from':[xx,27,zz],'to':[xx+1,28,zz+1],'material':'sponge_dark'})
    for yy in [24,27]:
     holes.append({'from':[xx,yy,-19],'to':[xx+1,yy+1,-17]})
     floors.append(e|{'name':'pore_back','from':[xx,yy,-17],'to':[xx+1,yy+1,-16],'material':'sponge_dark'})
   for hole in holes:sponge_parts=[part for old in sponge_parts for part in carve(old,hole)]
   source.extend(sponge_parts+floors)
 result=[]
 for group in dict.fromkeys(e['group'] for e in source):
  parts=[]
  for e in [v for v in source if v['group']==group]:
   parts=[p for a in parts for p in carve(a,e)]
   if not e.get('void'):parts.append(e)
  if group=='body':
   for g in ['water','battery','cooling','lining','cargo','generator']:
    members=[e for e in source if e['group']==g]
    opening={'from':[min(e['from'][i] for e in members) for i in range(3)],'to':[max(e['to'][i] for e in members) for i in range(3)]}
    parts=[p for a in parts for p in carve(a,opening)]
  result.extend(parts)
 CUBES[:]=result

def geometry():
 CUBES.clear();body()
 # Driver left is -X when facing -Z.
 module('water',-14,-10,'water');module('battery',-14,7,'battery')
 module('cooling',14,-10,'cooling');module('lining',14,7,'lining')
 module('cargo',0,13,'cargo');module('generator',0,14,'generator');pilot()
 for e in CUBES:
  if e['group']=='cargo':
   a,b=e['from'],e['to'];e['from']=[a[2]-13,a[1],13-b[0]];e['to']=[b[2]-13,b[1],13-a[0]]
  if e['group']=='generator':
   a,b=e['from'],e['to'];e['from']=[-b[0],a[1],28-b[2]];e['to']=[-a[0],b[1],28-a[2]]
 for blocks in [3,4,5,7]:head(blocks)
 solid_boxes()
 # Pack tall UV rectangles first; dimensions remain one pixel per model unit.
 keys={tuple([e['material']]+[e['to'][i]-e['from'][i] for i in range(3)]) for e in CUBES}
 patches={};u=v=row=0
 old_keys={tuple([e['material']]+[e['to'][i]-e['from'][i] for i in range(3)]) for e in CUBES if e['group']!='head_7'}
 order=lambda k:(-(k[2]+k[3]),-2*(k[1]+k[3]),k)
 for key in sorted(old_keys,key=order)+sorted(keys-old_keys,key=order):
  _,w,h,d=key;pw,ph=math.ceil(2*(w+d))+2,math.ceil(h+d)+2
  if u+pw>SIZE:u=0;v+=row;row=0
  assert v+ph<=HEIGHT,'Atlas overflow'
  patches[key]=(u,v);row=max(row,ph);u+=pw
 for i,e in enumerate(CUBES):
  w,h,d=[e['to'][j]-e['from'][j] for j in range(3)]
  u,v=patches[(e['material'],w,h,d)]
  uv={'north':[u+d,v+d,u+d+w,v+d+h],'east':[u,v+d,u+d,v+d+h],'south':[u+2*d+w,v+d,u+2*d+2*w,v+d+h],'west':[u+d+w,v+d,u+2*d+w,v+d+h],'up':[u+d+w,v+d,u+d,v],'down':[u+d+2*w,v,u+d+w,v+d]}
  e.update({'uv_offset':[u,v],'faces':{k:{'uv':value,'texture':0} for k,value in uv.items()},'uuid':str(uuid.uuid5(uuid.NAMESPACE_URL,f'tbm/{e["group"]}/{i}/{e["name"]}'))})
 return CUBES

def texture():
 data=bytearray(SIZE*HEIGHT*4)
 for e in CUBES:
  name=e['material'];base=tuple(bytes.fromhex(PALETTE[name]))
  for face,f in e['faces'].items():
   u0,v0,u1,v1=f['uv'];left,right=sorted([u0,u1]);top,bottom=sorted([v0,v1])
   for yy in range(math.floor(top),math.ceil(bottom)):
    for xx in range(math.floor(left),math.ceil(right)):
     x,y=xx-int(left),yy-int(top);w,h=right-left,bottom-top
     n=(x//2*31+y//2*67+x//2*(y//2)*13)%17
     shift=[-12,-8,-5,-3,0,0,0,0,0,1,2,3,4,6,8,11,14][n]
     if name in ['ivory','ivory_light','ivory_shadow']:shift=shift//2
     if name in ['charcoal','track','leather']:shift=shift//3
     if w>=4 and h>=4 and name not in ['track','charcoal','steel','sponge']:
      if y==0:shift+=14
      if x==0:shift+=7
      if y>=h-1:shift-=20
      if x>=w-1:shift-=12
     col=[max(0,min(255,b+shift)) for b in base]
     if name in ['gold','gold_light','copper']:
      if y==0:col=[min(255,b+35) for b in base]
      elif x==0:col=[min(255,b+22) for b in base]
     if name=='sponge':col=[max(0,min(255,b+shift//3)) for b in base]
     if name=='ice':
      colors=[(211,243,253),(155,216,242),(133,204,234),(125,194,226),(141,207,235),(146,210,237),(120,188,223),(140,205,232),(150,211,238),(134,202,232),(144,208,236)]
      col=list(colors[(x//2*3+y//3*7+x//2*(y//3))%len(colors)])
      if x%7==2 and y%6 in [1,2]:col=[222,247,253]
     if name=='slab' and face not in ['up','down'] and y>=h-1:col=[123,124,122]
     if name=='wood' and y%4==3:col=[max(0,b-28) for b in base]
     if name=='orange':
      t=y/max(1,h-1);center=1-abs((x+.5)/max(1,w)*2-1)
      col=[212,64,7]
      if t>.35-center*.35:col=[255,114,8]
      if t>.8-center*.5:col=[255,182,19]
      if t>.95-center*.3:col=[255,226,66]
      if x in [0,int(w)-1]:col=[164,49,8]
     idx=(yy*SIZE+xx)*4;data[idx:idx+4]=bytes(col+[255])
 def chunk(k,d):return struct.pack('>I',len(d))+k+d+struct.pack('>I',zlib.crc32(k+d)&0xffffffff)
 raw=b''.join(b'\0'+data[y*SIZE*4:(y+1)*SIZE*4] for y in range(HEIGHT))
 return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',SIZE,HEIGHT,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw,9))+chunk(b'IEND',b'')

def write_json(p,v):p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(v,ensure_ascii=False,indent=2)+'\n')

def build():
 cubes=geometry();ART.mkdir(parents=True,exist_ok=True);PREVIEW.mkdir(parents=True,exist_ok=True)
 tex=texture();(ART/'tunnel_boring.png').write_bytes(tex);url='data:image/png;base64,'+base64.b64encode(tex).decode()
 groups=list(dict.fromkeys(e['group'] for e in cubes))
 model={'revision':'model-v3-heads-r1','units_per_block':16,'front_axis':'-Z','body_bounds':[[min(e['from'][i] for e in cubes if e['group'] not in {*HEAD_GROUPS,'pilot'}) for i in range(3)],[max(e['to'][i] for e in cubes if e['group'] not in {*HEAD_GROUPS,'pilot'}) for i in range(3)]],'default_groups':[g for g in groups if g not in ['generator','pilot','head_4','head_5','head_7']], 'groups':groups,'head_variants':{g:{'blocks':n,'width':n*16,'height':n*16,'bounds':[[-n*8,0,-28],[n*8,n*16,-20]]} for g,n in HEAD_GROUPS.items()},'texture_size':[SIZE,HEIGHT],'cubes':cubes}
 write_json(ART/'geometry.json',model)
 bb={'meta':{'format_version':'4.10','model_format':'modded_entity','box_uv':True},'name':'TunnelBoringMachine','model_identifier':'tunnel_boring_machine','modded_entity_version':'1.17','modded_entity_flip_y':True,'resolution':{'width':SIZE,'height':HEIGHT},'elements':[], 'outliner':[], 'textures':[{'name':'tunnel_boring.png','id':'0','uuid':str(uuid.uuid5(uuid.NAMESPACE_URL,'tbm/texture')),'width':SIZE,'height':HEIGHT,'uv_width':SIZE,'uv_height':HEIGHT,'source':url,'relative_path':'tunnel_boring.png','mode':'bitmap','visible':True,'saved':True}]}
 for e in cubes:
  bb['elements'].append({k:e[k] for k in ['name','from','to','faces','uv_offset','uuid']}|{'type':'cube','box_uv':True,'origin':[0,0,0],'rotation':[0,0,0],'inflate':0,'autouv':0,'color':groups.index(e['group'])%8})
 for group in groups:
  bb['outliner'].append({'name':group,'uuid':str(uuid.uuid5(uuid.NAMESPACE_URL,'tbm/group/'+group)),'origin':[0,0,0],'rotation':[0,0,0],'export':group!='pilot','visibility':group not in ['generator','head_4','head_5','head_7'],'isOpen':True,'children':[e['uuid'] for e in cubes if e['group']==group]})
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
 java+=['    return LayerDefinition.create(mesh, 512, 1024);','  }','  public static net.minecraft.client.model.geom.ModelPart bakeDefault() {', '    var root = create().bakeRoot();', '    root.getChild("generator").visible = false;', '    selectHead(root, 3);', '    return root;', '  }', '  public static void selectHead(net.minecraft.client.model.geom.ModelPart root, int blocks) {', '    if (blocks != 3 && blocks != 4 && blocks != 5 && blocks != 7) throw new IllegalArgumentException("Head size must be 3, 4, 5 or 7");', '    for (int size : new int[] {3, 4, 5, 7}) root.getChild("head_" + size).visible = size == blocks;', '  }', '  private TunnelBoringModelLayer() {}','}']
 (ART/'TunnelBoringModelLayer.java').write_text('\n'.join(java)+'\n')
 (PREVIEW/'assets.js').write_text('window.TBM_ASSETS='+json.dumps(model|{'texture':url},ensure_ascii=False,separators=(',',':'))+';\n')
 write_json(ART/'manifest.json',{'revision':'model-v3-heads-r1','cubes':len(cubes),'parts':{g:sum(e['group']==g for e in cubes) for g in groups},'files':{p.name:hashlib.sha256(p.read_bytes()).hexdigest() for p in ART.iterdir() if p.name in ['geometry.json','TunnelBoringMachine.bbmodel','TunnelBoringModelLayer.java','tunnel_boring.png']}})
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
  if e['group'] not in {*HEAD_GROUPS,'pilot'}:
   assert -24.01<=e['from'][0] and e['to'][0]<=24.01,e['name']
   assert -20.01<=e['from'][2] and e['to'][2]<=21.01,e['name']
  for f in e['faces'].values():assert all(0<=v<=(SIZE if i%2==0 else HEIGHT) for i,v in enumerate(f['uv'])),e['name']
 for head_group,blocks in HEAD_GROUPS.items():
  parts=[e for e in model['cubes'] if e['group']==head_group]
  bounds=[[min(e['from'][i] for e in parts) for i in range(3)],[max(e['to'][i] for e in parts) for i in range(3)]]
  assert bounds==[[-blocks*8,0,-28],[blocks*8,blocks*16,-20]],(head_group,bounds)
  assert model['head_variants'][head_group]['bounds']==bounds
  for rear in ['cargo','generator']:
   inactive=({'cargo','generator'}-{rear})|(set(HEAD_GROUPS)-{head_group})|{'pilot'}
   active=[e for e in model['cubes'] if e['group'] not in inactive]
   overlaps=exposed_coplanar_overlaps(active);assert not overlaps,overlaps
   body_parts=[e for e in active if e['group'] not in HEAD_GROUPS]
   body_bounds=[[min(e['from'][i] for e in body_parts) for i in range(3)],[max(e['to'][i] for e in body_parts) for i in range(3)]]
   assert all(body_bounds[1][i]-body_bounds[0][i]<=48 for i in [0,2]),body_bounds
   for a,b in itertools.combinations(active,2):
    assert not all(min(a['to'][i],b['to'][i])-max(a['from'][i],b['from'][i])>0 for i in range(3)),(a['group'],a['name'],b['group'],b['name'])
 assert set(e['name'] for e in bb['outliner'] if e['visibility'] and e['name'] in HEAD_GROUPS)=={'head_3'}
 manifest=json.loads((ART/'manifest.json').read_text())
 for name,digest in manifest['files'].items():assert hashlib.sha256((ART/name).read_bytes()).hexdigest()==digest,name
 embedded=json.loads((PREVIEW/'assets.js').read_text().removeprefix('window.TBM_ASSETS=').strip().removesuffix(';'))
 assert {k:v for k,v in embedded.items() if k!='texture'}==model
 assert base64.b64decode(embedded['texture'].split(',')[1])==(ART/'tunnel_boring.png').read_bytes()
 assert bb['textures'][0]['source']==embedded['texture']
 for a,b in zip(bb['elements'],model['cubes']):
  assert all(a[k]==b[k] for k in ['from','to','faces','uv_offset','uuid']),b['name']
 print('Checked fresh geometry, minimum Box UV size, UV bounds, exposed coplanar overlaps exact 3/4/5/7-block heads and 3x3 body bounds across eight configurations; game integration not tested.')
if __name__=='__main__':
 p=argparse.ArgumentParser();p.add_argument('command',choices=['build','check']);a=p.parse_args();build() if a.command=='build' else check()
