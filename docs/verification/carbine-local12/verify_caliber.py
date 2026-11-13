"""Check the same old saved items before setup, then exercise real crafting/loading/input."""
from pathlib import Path
import json,shutil,time
from PIL import Image,UnidentifiedImageError
import client
HERE=Path(__file__).resolve().parent
assert client.PHASE=='after'
class Results(dict):
 def __setitem__(self,key,value):
  super().__setitem__(key,value);(HERE/'client-partial-results.json').write_text(json.dumps(self,ensure_ascii=False,indent=2)+'\n')
results=Results()
def wait(fn,seconds=90):
 end=time.monotonic()+seconds
 while time.monotonic()<end:
  try:
   value=fn()
   if value:return value
  except (FileNotFoundError,json.JSONDecodeError):pass
  time.sleep(.1)
 raise TimeoutError('caliber verification observation')
def snapshot():
 client.command('caliberstate');return json.loads((client.RUN/'caliber-state.json').read_text())
def total(s,item):return sum(x['count'] for x in s['inventory'] if x['item']=='firearms:'+item)
def image(name):
 p=client.RUN/'screenshots'/f'{name}.png';deadline=time.monotonic()+30
 while time.monotonic()<deadline:
  p.unlink(missing_ok=True);client.command('shot '+name)
  def complete():
   try:
    with Image.open(p) as im:im.load();return True
   except (OSError,UnidentifiedImageError):return False
  wait(complete,max(1,deadline-time.monotonic()))
  with Image.open(p) as im:
   rgb=im.convert('RGB');samples=[rgb.getpixel((x,y)) for y in range(0,rgb.height,32) for x in range(0,rgb.width,32)]
   loading_red=sum(r>120 and r>2*g and r>2*b for r,g,b in samples)/len(samples)
  # Translations can be ready before the native red resource-reload overlay fades.
  if loading_red>.4:time.sleep(.5);continue
  shutil.copy2(p,HERE/p.name);return
 raise TimeoutError('Native resource-reload overlay still covers screenshot '+name)
def labels(locale):
 client.command('language '+locale)
 def translated():
  client.command('caliberlabels');value=json.loads((client.RUN/'caliber-labels.json').read_text())
  expected='5.56×45 mm 标准弹' if locale=='zh_cn' else '5.56×45 mm Standard Round'
  return value if value['firearms:rifle_round']['name']==expected else False
 value=wait(translated,60)
 # The existing probe reports translated text but does not expose overlay lifetime.
 time.sleep(3)
 return value
wait(lambda:(client.RUN/'ready.json').exists(),100)
# No setup or fixture command may precede this complete legacy inventory comparison.
baseline=json.loads((HERE/'baseline-saved-state.json').read_text());before=snapshot();assert before==baseline,(baseline,before)
results['old_saved_items_before_setup']=before
for locale in ['zh_cn','en_us']:
 value=labels(locale)
 for item in ['rifle_round','cartridge_case','standard_projectile']:
  assert value['firearms:'+item]['name'].startswith('5.56'),value
 for item in ['rifle_round','cartridge_case','standard_projectile','carbine_magazine','service_carbine']:
  assert any('5.56×45 mm' in line for line in value['firearms:'+item]['tooltip']),value
 assert not any('5.56' in line for line in value['firearms:powder_charge']['tooltip']),value
 results['labels-'+locale]=value
labels('zh_cn');client.command('slot 3');time.sleep(.3);image('existing-556-round')
# The first output is made from old saved components and must merge into the old round stack.
for kind,item,yield_count in [('round','rifle_round',1),('case','cartridge_case',64),('projectile','standard_projectile',32),('powder','powder_charge',32)]:
 start=snapshot();client.command('calibercraft '+kind);time.sleep(.25);client.command('ammocraftstate');grid=json.loads((client.RUN/'crafting.json').read_text())
 assert grid[0]=={'item':'firearms:'+item,'count':yield_count},grid
 client.command('crafttake');time.sleep(.3);client.command('close');time.sleep(.2);after=snapshot()
 assert total(after,item)==total(start,item)+yield_count,(kind,start,after)
 if kind=='round':
  assert after['inventory'][3]['count']==18 and after['inventory'][3]['item']=='firearms:rifle_round'
  for part in ['cartridge_case','standard_projectile','powder_charge']:assert total(after,part)==total(start,part)-1
 assert after['inventory'][0]==before['inventory'][0] and after['inventory'][1]==before['inventory'][1]
 results['native-craft-'+kind]={'before':start,'grid':grid,'after':after}
# Resume the five remaining ticks of the actual old saved machine process.
client.command('caliberresume');time.sleep(.7);loaded=snapshot()
assert loaded['loader_progress']==0 and loaded['loader'][0]['count']==2 and loaded['loader'][1]['count']==0 and loaded['loader'][4]['rounds']==30,loaded
results['old-loader-completed-once']=loaded
# Hand loading an old named partly full magazine consumes only assembled legacy rounds.
client.command('slot 1');time.sleep(.25);start=snapshot();client.command('hold aim 1');time.sleep(1.45);client.command('hold aim 0');time.sleep(.3);after=snapshot();n=after['inventory'][1]['rounds']-start['inventory'][1]['rounds']
assert 1<=n<=4 and total(start,'rifle_round')-total(after,'rifle_round')==n,(start,after)
assert after['inventory'][1]['custom_name']=='旧半匣'
for part in ['cartridge_case','standard_projectile','powder_charge']:assert total(start,part)==total(after,part)
results['manual-old-magazine']={'before':start,'after':after,'rounds_loaded':n}
# Native R exchanges the old full spare for the named used gun's seven rounds.
client.command('slot 0');time.sleep(.3);client.command('reload');time.sleep(3);after=snapshot()
assert after['inventory'][0]['rounds']==30 and after['inventory'][0]['wear']==123 and after['inventory'][0]['custom_name']=='旧存档卡宾枪',after
assert after['inventory'][2]['rounds']==7 and after['inventory'][2]['item']=='firearms:carbine_magazine',after
results['old-gun-native-reload']=after
client.command('view THIRD_PERSON_BACK');client.command('hold aim 1');time.sleep(.7);client.command('camerastate');camera=json.loads((client.RUN/'camera-state.json').read_text())
assert camera['shoulder_active'] and camera['shoulder_blend']>.95 and not camera['center_intersects_player'],camera
start=snapshot();client.command('hold fire 1');time.sleep(.08);client.command('hold fire 0');time.sleep(.4);after=snapshot();spent=start['inventory'][0]['rounds']-after['inventory'][0]['rounds']
assert 1<=spent<=3 and after['inventory'][0]['wear']-start['inventory'][0]['wear']==spent,(start,after)
assert after['inventory'][0]['custom_name']=='旧存档卡宾枪'
results['old-gun-shoulder-shot']={'before':start,'after':after,'camera':camera};image('shoulder-old-gun')
client.command('hold aim 0');client.command('view FIRST_PERSON');client.command('caliberfreeze');time.sleep(.2);saved=snapshot();results['saved_state']=saved
client.command('save');(HERE/'client-results.json').write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n')
(client.RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()))
print('Legacy IDs/inventory, localized caliber, native crafting/stack merging, old loader/manual loading, native reload/shoulder shot and normal save passed')
