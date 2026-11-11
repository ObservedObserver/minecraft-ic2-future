"""Deterministic original block model, palette texture and synthesized prototype audio."""
from pathlib import Path
import json,random,math,struct,wave,subprocess,zlib,binascii,tempfile
ROOT=Path(__file__).resolve().parents[1]/'src/main/resources'
def save(name,data):
 p=ROOT/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n')
a='assets/firearms/'
colors=[(39,44,48),(67,74,79),(96,103,104),(23,27,30),(160,142,101),(203,169,104),(224,212,164),(44,55,58)]
rng=random.Random(87)
raw=b''
for y in range(32):
 raw+=b'\0'
 for x in range(32):
  c=colors[x//4];v=rng.choice([-3,-1,0,0,0,2]);raw+=bytes([max(0,min(255,k+v)) for k in c])+b'\xff'
def chunk(t,d):return struct.pack('>I',len(d))+t+d+struct.pack('>I',binascii.crc32(t+d)&0xffffffff)
p=ROOT/a/'textures/item/palette.png';p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',32,32,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw))+chunk(b'IEND',b''))
def box(lo,hi,c):
 return {'from':lo,'to':hi,'faces':{f:{'uv':[c*2,0,c*2+2,8],'texture':'#body'} for f in ['north','south','east','west','up','down']}}
# Compact receiver, long ventilated handguard, rail, magazine, pistol grip and fixed stock.
e=[]
def b(lo,hi,c=0):e.append(box(lo,hi,c))
b([6.5,8,3],[9.5,11,12]);b([6.8,7.3,6],[9.2,8,12],1)
b([6.65,8.3,-3],[9.35,10.7,3],1);b([7.45,9,-7],[8.55,10,-3],3);b([7.2,8.8,-8],[8.8,10.2,-6.5],1)
for z in [-2,0,2]:
 b([6.5,9,z],[6.7,10,z+.9],3);b([9.3,9,z],[9.5,10,z+.9],3)
for z in range(-2,12,2):b([7.2,11,z],[8.8,11.25,z+1],2)
b([7.2,11.25,9],[7.6,12,10],3);b([8.4,11.25,9],[8.8,12,10],3);b([7.2,11.25,9],[8.8,11.5,10],3);b([7.8,11.25,-2],[8.2,12,-1],3)
b([7,3.8,5],[9,8,8],1);b([6.9,3.5,5],[9.1,4,8],3)
for y in [4.5,5.5,6.5]:b([6.93,y,5.2],[7.03,y+.2,7.8],2)
b([7,4.5,10],[9,7.5,12.5],3)
b([6.8,6.5,8.2],[9.2,6.8,10.3],1);b([6.8,6.5,8.2],[7.1,8,8.5],1)
b([7,8.5,12],[9,10.2,17],1);b([6.5,7,16],[9.5,10.6,21],0);b([6.3,6.8,20.5],[9.7,10.8,22],3)
b([9.5,9,7],[9.7,10,10],3);b([9.7,9.2,7.3],[9.8,9.8,9.7],2)
display={'gui':{'rotation':[25,135,0],'translation':[0,0,0],'scale':[.65,.65,.65]},'firstperson_righthand':{'rotation':[0,0,0],'translation':[0,1,0],'scale':[.8,.8,.8]},'firstperson_lefthand':{'rotation':[0,0,0],'translation':[0,1,0],'scale':[.8,.8,.8]},'thirdperson_righthand':{'rotation':[0,0,0],'translation':[0,3,1],'scale':[.65,.65,.65]},'thirdperson_lefthand':{'rotation':[0,0,0],'translation':[0,3,1],'scale':[.65,.65,.65]},'ground':{'scale':[.45,.45,.45]},'fixed':{'rotation':[0,90,0],'scale':[.65,.65,.65]}}
save(a+'models/item/service_carbine.json',{'textures':{'body':'firearms:item/palette','particle':'firearms:item/palette'},'elements':e,'display':display})
# The stock rests behind the first-person camera; keep the complete model in-world.
view=[el for el in e if el['from'][2]<12]
save(a+'models/item/service_carbine_view.json',{'textures':{'body':'firearms:item/palette','particle':'firearms:item/palette'},'elements':view,'display':display})
for name,els in [('carbine_magazine',[box([6,2,6],[10,13,10],1),box([5.8,2,5.8],[10.2,3,10.2],3),box([6.4,13,6.4],[9.6,14,9.6],5)]),('rifle_round',[box([7,3,7],[9,10,9],5),box([7.3,10,7.3],[8.7,12,8.7],4),box([7.6,12,7.6],[8.4,13,8.4],4)])]:
 save(a+'models/item/'+name+'.json',{'textures':{'body':'firearms:item/palette','particle':'firearms:item/palette'},'elements':els,'display':{'gui':{'rotation':[15,30,0]},'firstperson_righthand':{'rotation':[0,0,0],'scale':[.7,.7,.7]}}})
for name in ['service_carbine','carbine_magazine','rifle_round']:save(a+'items/'+name+'.json',{'model':{'type':'minecraft:model','model':'firearms:item/'+name}})
save(a+'items/service_carbine.json',{'model':{'type':'minecraft:select','property':'minecraft:display_context','cases':[{'when':['firstperson_righthand','firstperson_lefthand'],'model':{'type':'minecraft:model','model':'firearms:item/service_carbine_view'}}],'fallback':{'type':'minecraft:model','model':'firearms:item/service_carbine'}}})
for locale,entries in [('zh_cn',{'itemGroup.firearms':'制式枪械 · 试玩','item.firearms.service_carbine':'制式卡宾枪','item.firearms.carbine_magazine':'卡宾枪弹匣','item.firearms.rifle_round':'标准步枪弹','key.firearms.reload':'更换卡宾枪弹匣'}),('en_us',{'itemGroup.firearms':'Service Carbine · Prototype','item.firearms.service_carbine':'Service Carbine','item.firearms.carbine_magazine':'Carbine Magazine','item.firearms.rifle_round':'Standard Rifle Round','key.firearms.reload':'Reload carbine'})]:save(a+'lang/'+locale+'.json',entries)
sounds={}
for name,duration in [('carbine_shot',.28),('carbine_reload',2.2),('carbine_empty',.09),('magazine_load',.08),('hit',.09),('headshot',.16)]:
 rate=44100;rng=random.Random(name);samples=[];previous=0
 for i in range(int(duration*rate)):
  t=i/rate;n=rng.uniform(-1,1);previous=.7*previous+.3*n
  if name=='carbine_shot':v=.5*n*math.exp(-t*65)+.4*previous*math.exp(-t*14)+.5*math.sin(2*math.pi*(90*t-70*t*t))*math.exp(-t*24)
  elif name=='carbine_reload':
   v=0
   for start in [.05,.65,1.55,1.86]:
    u=t-start
    if u>=0:v+=(.55*n+.18*math.sin(2*math.pi*750*u))*math.exp(-u*55)
  elif name in ['hit','headshot']:v=.3*math.sin(2*math.pi*(1800 if name=='headshot' else 950)*t)*math.exp(-t*35)+.12*n*math.exp(-t*70)
  else:v=.35*n*math.exp(-t*70)+.25*math.sin(2*math.pi*900*t)*math.exp(-t*60)
  samples.append(struct.pack('<h',int(max(-.98,min(.98,v))*25000)))
 out=ROOT/a/('sounds/'+name+'.ogg');out.parent.mkdir(parents=True,exist_ok=True)
 with tempfile.TemporaryDirectory() as td:
  wav=Path(td)/'sound.wav'
  with wave.open(str(wav),'wb') as w:w.setnchannels(1);w.setsampwidth(2);w.setframerate(rate);w.writeframes(b''.join(samples))
  subprocess.run(['ffmpeg','-v','error','-y','-i',str(wav),'-fflags','+bitexact','-flags:a','+bitexact','-c:a','libvorbis','-q:a','5',str(out)],check=True)
 sounds[name]={'sounds':[{'name':'firearms:'+name,'attenuation_distance':48 if name=='carbine_shot' else 16}]}
save(a+'sounds.json',sounds)
save('data/firearms/damage_type/bullet.json',{'message_id':'firearms.bullet','scaling':'never','exhaustion':.1})
for tag in ['is_projectile','bypasses_cooldown']:save('data/minecraft/tags/damage_type/'+tag+'.json',{'values':['firearms:bullet']})
save('data/firearms/tags/entity_type/headshot_targets.json',{'values':['minecraft:zombie','minecraft:husk','minecraft:drowned','minecraft:skeleton','minecraft:stray','minecraft:wither_skeleton','minecraft:pillager','minecraft:vindicator','minecraft:witch']})
recipes={'service_carbine':{'type':'minecraft:crafting_shaped','pattern':['III','CRI','  P'],'key':{'I':'minecraft:iron_ingot','C':'minecraft:copper_ingot','R':'minecraft:redstone','P':'minecraft:oak_planks'},'result':{'id':'firearms:service_carbine'}},'carbine_magazine':{'type':'minecraft:crafting_shaped','pattern':['I I',' I '],'key':{'I':'minecraft:iron_ingot'},'result':{'id':'firearms:carbine_magazine'}},'rifle_round':{'type':'minecraft:crafting_shapeless','ingredients':['minecraft:copper_ingot','minecraft:iron_nugget','minecraft:gunpowder'],'result':{'id':'firearms:rifle_round','count':32}}}
for name,recipe in recipes.items():
 save('data/firearms/recipe/'+name+'.json',recipe)
 selectors=sorted(set(recipe.get('key',{}).values())|set(recipe.get('ingredients',[])))
 criteria={f'ingredient_{i}':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':[v]}]}} for i,v in enumerate(selectors)}
 criteria['has_recipe']={'trigger':'minecraft:recipe_unlocked','conditions':{'recipes':['firearms:'+name]}}
 save('data/firearms/advancement/recipes/'+name+'.json',{'parent':'minecraft:recipes/root','criteria':criteria,'requirements':[list(criteria)],'rewards':{'recipes':['firearms:'+name]}})
print('Generated original carbine assets')
