"""Generate original models/textures and import selected audio with synthesized fallback cues."""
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
for name,els in [('rifle_round',[box([7,3,7],[9,10,9],5),box([7.3,10,7.3],[8.7,12,8.7],4),box([7.6,12,7.6],[8.4,13,8.4],4)])]:
 save(a+'models/item/'+name+'.json',{'textures':{'body':'firearms:item/palette','particle':'firearms:item/palette'},'elements':els,'display':{'gui':{'rotation':[15,30,0]},'firstperson_righthand':{'rotation':[0,0,0],'scale':[.7,.7,.7]}}})
for name in ['service_carbine','carbine_magazine','rifle_round']:save(a+'items/'+name+'.json',{'model':{'type':'minecraft:model','model':'firearms:item/'+name}})
from model_assets import generate
generate(ROOT,save)
for locale,entries in [('zh_cn',{'itemGroup.firearms':'制式枪械 · 试玩','item.firearms.service_carbine':'制式卡宾枪','item.firearms.carbine_magazine':'卡宾枪弹匣','item.firearms.rifle_round':'5.56×45 mm 标准弹','key.firearms.reload':'更换卡宾枪弹匣'}),('en_us',{'itemGroup.firearms':'Service Carbine · Prototype','item.firearms.service_carbine':'Service Carbine','item.firearms.carbine_magazine':'Carbine Magazine','item.firearms.rifle_round':'5.56×45 mm Standard Round','key.firearms.reload':'Reload carbine'})]:save(a+'lang/'+locale+'.json',entries)
from audio_assets import generate as generate_audio
generate_audio(ROOT,save)
save('data/firearms/damage_type/bullet.json',{'message_id':'firearms.bullet','scaling':'never','exhaustion':.1})
for tag in ['is_projectile','bypasses_cooldown']:save('data/minecraft/tags/damage_type/'+tag+'.json',{'values':['firearms:bullet']})
save('data/firearms/tags/entity_type/headshot_targets.json',{'values':['minecraft:zombie','minecraft:husk','minecraft:drowned','minecraft:skeleton','minecraft:stray','minecraft:wither_skeleton','minecraft:pillager','minecraft:vindicator','minecraft:witch']})
recipes={'service_carbine':{'type':'minecraft:crafting_shaped','pattern':['III','CRI','  P'],'key':{'I':'minecraft:iron_ingot','C':'minecraft:copper_ingot','R':'minecraft:redstone','P':'minecraft:oak_planks'},'result':{'id':'firearms:service_carbine'}},'carbine_magazine':{'type':'minecraft:crafting_shaped','pattern':['I I',' C '],'key':{'I':'minecraft:iron_ingot','C':'minecraft:copper_ingot'},'result':{'id':'firearms:carbine_magazine'}}}
for name,recipe in recipes.items():
 save('data/firearms/recipe/'+name+'.json',recipe)
 selectors=sorted(set(recipe.get('key',{}).values())|set(recipe.get('ingredients',[])))
 criteria={f'ingredient_{i}':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':[v]}]}} for i,v in enumerate(selectors)}
 criteria['has_recipe']={'trigger':'minecraft:recipe_unlocked','conditions':{'recipes':['firearms:'+name]}}
 save('data/firearms/advancement/recipes/'+name+'.json',{'parent':'minecraft:recipes/root','criteria':criteria,'requirements':[list(criteria)],'rewards':{'recipes':['firearms:'+name]}})
from survival_assets import generate as generate_survival
generate_survival(ROOT,save)
from ammunition_assets import generate as generate_ammunition
generate_ammunition(ROOT,save)
from magazine_assets import generate as generate_magazines
generate_magazines(ROOT,save)
from component_icons import generate as generate_component_icons
generate_component_icons(ROOT,save)
from shot_effect_assets import build as generate_shot_effects
generate_shot_effects()
print('Generated carbine assets')
from kar98k_assets import generate as generate_kar98k
generate_kar98k(ROOT,save)
from red_dot_assets import generate as generate_red_dot
generate_red_dot(ROOT,save)
from expanded_magazines import generate as generate_expanded_magazines
generate_expanded_magazines(ROOT,save)

from inventory_icons import generate as generate_inventory_icons
generate_inventory_icons(ROOT,save)
from heavy_machine_gun import generate as generate_heavy_machine_gun
generate_heavy_machine_gun(ROOT,save)
from vulcan_machine_gun_art import generate as generate_vulcan_machine_gun
generate_vulcan_machine_gun(ROOT,save)
from flame_assets import generate as generate_flame
generate_flame(ROOT,save)
