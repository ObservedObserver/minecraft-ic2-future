"""98K original game assets and recipes; no network needed to regenerate."""
import json,subprocess
from pathlib import Path
from kar98k_model import generate as model
from scope_assets import generate as scope

def generate(root,save):
 scope(root);model(root,save);a='assets/firearms/';data='data/firearms/'
 names={'kar98k':('98K','98K'),'round_792x57':('7.92×57 mm 标准弹','7.92×57 mm Standard Round'),'case_792x57':('7.92×57 mm 铜弹壳','7.92×57 mm Copper Case'),'projectile_792':('7.92 mm 普通弹头','7.92 mm Standard Projectile'),'bolt_receiver':('栓动机匣','Bolt-action Receiver'),'wood_stock':('步枪木托','Rifle Wood Stock'),'scope_4x':('4 倍瞄准镜','4× Scope')}
 for locale,i in [('zh_cn',0),('en_us',1)]:
  path=root/a/'lang'/f'{locale}.json';d=json.loads(path.read_text());d.update({'item.firearms.'+n:v[i] for n,v in names.items()});d.update({'caliber.firearms.792x57':'7.92×57 mm','key.firearms.reload':['枪械换弹 / 补弹','Reload weapon'][i],'firearms.bench_hint':['机匣 + 枪管 + 握持件 + 燧石','Receiver + barrel + stock + flint'][i],'firearms.repair_hint':['枪 + 维修包 / 瞄准镜，余槽留空','Gun + kit / scope; other slots empty'][i],'firearms.assemble_repair':['组装 / 维修 / 装镜','Assemble / repair / scope'][i]});save(a+'lang/'+locale+'.json',d)
 for name,base in [('round_792x57','rifle_round'),('case_792x57','cartridge_case'),('projectile_792','standard_projectile'),('bolt_receiver','receiver'),('wood_stock','furniture')]:
  d=json.loads((root/a/'models/item'/f'{base}.json').read_text())
  # Same copper material family; longer round silhouette and wood stock use own geometry below.
  if name.startswith(('round_','case_','projectile_')):
   for e in d.get('elements',[]):
    for key in ['from','to']:e[key][1]=8+(e[key][1]-8)*1.18
  save(a+'models/item/'+name+'.json',d);save(a+'items/'+name+'.json',{'model':{'type':'minecraft:model','model':'firearms:item/'+name}})
 # Standalone optic and stock are derived from the same model, not drawn placeholder icons.
 groups=model(root,save)
 for name,group in [('scope_4x','scope'),('wood_stock','stock'),('bolt_receiver','bolt')]:
  els=[]
  for x,y,z,w,h,depth,c in groups[group]:
   u=c%4*4;v=c//4*4;els.append({'from':[x+8,y+9,z+4],'to':[x+w+8,y+h+9,z+depth+4],'faces':{f:{'texture':'#body','uv':[u,v,u+3.8,v+3.8]} for f in ['north','south','east','west','up','down']}})
  save(a+'models/item/'+name+'.json',{'textures':{'body':'firearms:item/kar98k','particle':'firearms:item/kar98k'},'elements':els,'display':{'gui':{'rotation':[15,135,-12],'scale':[1,1,1]}}});save(a+'items/'+name+'.json',{'model':{'type':'minecraft:model','model':'firearms:item/'+name}})
 recipes={
  'case_792x57':(['minecraft:copper_ingot']*3+['minecraft:iron_nugget'],32),
  'projectile_792':(['minecraft:iron_ingot']*2+['minecraft:copper_ingot'],16),
  'round_792x57':(['firearms:case_792x57','firearms:projectile_792','firearms:powder_charge','firearms:powder_charge'],1),
  'bolt_receiver':(['firearms:receiver','minecraft:iron_ingot','minecraft:iron_nugget'],1),
  'wood_stock':(['minecraft:oak_planks']*3+['minecraft:leather'],1),
  'scope_4x':(['minecraft:spyglass','minecraft:iron_ingot']*1+['minecraft:iron_ingot','minecraft:glass'],1)}
 for name,(ingredients,count) in recipes.items():
  save(data+'recipe/'+name+'.json',{'type':'minecraft:crafting_shapeless','ingredients':ingredients,'result':{'id':'firearms:'+name,'count':count}})
  criteria={f'ingredient_{i}':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':[v]}]}} for i,v in enumerate(sorted(set(ingredients)))}
  criteria['has_recipe']={'trigger':'minecraft:recipe_unlocked','conditions':{'recipes':['firearms:'+name]}}
  save(data+'advancement/recipes/'+name+'.json',{'parent':'minecraft:recipes/root','criteria':criteria,'requirements':[list(criteria)],'rewards':{'recipes':['firearms:'+name]}})
 source=Path(__file__).parent/'audio-source/snp_rifle_1.mp3'
 for name,filter in [('rifle_shot','volume=0.78'),('rifle_distant','lowpass=f=1800,volume=0.55')]:
  subprocess.run(['ffmpeg','-v','error','-y','-i',str(source),'-af',filter,'-ac','1','-ar','44100','-c:a','libvorbis','-q:a','5',str(root/a/'sounds'/f'{name}.ogg')],check=True)
 path=root/a/'sounds.json';d=json.loads(path.read_text());d.update({n:{'sounds':['firearms:'+n]} for n in ['rifle_shot','rifle_distant']});save(a+'sounds.json',d)
