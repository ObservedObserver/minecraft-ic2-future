"""Native keys/menu packets and persisted inventory in the isolated production client."""
import json,time,shutil
from pathlib import Path
import client
HERE=Path(__file__).resolve().parent
results={}
def wait(fn,limit=35):
 end=time.monotonic()+limit
 while time.monotonic()<end:
  try:
   val=fn()
   if val:return val
  except (FileNotFoundError,json.JSONDecodeError):pass
  time.sleep(.08)
 raise TimeoutError('observation')
def shot(name):
 client.command('shot '+name);time.sleep(.4);shutil.copy2(client.RUN/'screenshots'/f'{name}.png',HERE/f'{name}.png')
def workshops():
 client.command('workshopstate');return json.loads((client.RUN/'workshops.json').read_text())
wait(lambda:(client.RUN/'ready.json').exists(),65)
client.command('hold aim 0');client.command('hold fire 0');client.command('close');client.command('slot 0');time.sleep(.3);client.command('setup');client.command('skin wide');client.command('workshops')
client.command('openbench');time.sleep(.4);shot('bench');client.command('workbutton');time.sleep(.4)
w=workshops();assert w['bench'][4]['item']=='firearms:service_carbine' and w['bench'][3]['count']==1,w
client.command('workbutton');time.sleep(.3);assert workshops()==w,'blocked output changed inputs'
client.command('shiftoutput');time.sleep(.4);assert workshops()['bench'][4]['count']==0
results['assembly']=w
client.command('close');client.command('openloader');time.sleep(.4);shot('loader');client.command('workbutton');time.sleep(.4)
w=workshops();assert w['loader'][4]['rounds']==17 and w['loader'][0]['count']==0 and w['loader'][1]['count']==0;results['partial_load']=w
client.command('close');client.command('repairsetup');client.command('openbench');time.sleep(.3);shot('repair-before');client.command('workbutton');time.sleep(.4)
w=workshops();assert w['bench'][4]['wear']==1500 and w['bench'][4]['rounds']==13 and w['bench'][4]['name']=='保留命名' and w['bench'][1]['count']==3;results['repair']=w;shot('repair-after');client.command('close')
client.command('manualsetup');time.sleep(.4)
# Repeated native right-click press/release pairs, each shorter than a full stroke.
for i in range(8):client.command('hold aim 1');client.command('hold aim 0')
time.sleep(.4);assert client.state('server')['rounds']==0 and client.state('server')['ammo']==64
for suffix in ['observations','sounds']:(client.RUN/f'manual-loading-{suffix}.json').unlink(missing_ok=True)
client.command('record manual-loading 120');client.command('hold aim 1');time.sleep(3.5);client.command('hold aim 0');time.sleep(.4)
rows=json.loads(wait(lambda:(client.RUN/'manual-loading-observations.json').read_text()))
sounds=json.loads((client.RUN/'manual-loading-sounds.json').read_text());loads=[x['tick'] for x in sounds if x['id']=='firearms:magazine_load']
assert 4<=len(loads)<=6,loads
credits=json.loads((client.RUN/'manual-credits.json').read_text())
assert all(b['tick']-a['tick']==12 and b['rounds']==a['rounds']+1 for a,b in zip(credits,credits[1:])),credits
(HERE/'manual-server-credits.json').write_text(json.dumps(credits,indent=2)+'\n')
state=client.state('server');assert state['rounds']+state['ammo']==64 and state['rounds']==len(loads),state
results['manual']={'state':state,'sound_ticks':loads};shot('manual-idle')
for suffix in ['observations','sounds']:shutil.copy2(client.RUN/f'manual-loading-{suffix}.json',HERE/f'manual-loading-{suffix}.json')
# Real hoppers: 27-round magazine receives 3, remaining 2 wait for the next magazine.
client.command('hopperfixture');time.sleep(4);w=workshops();assert w['output_hopper'][0]['rounds']==30 and w['loader'][0]['count']==2 and w['loader'][1]['rounds']==0,w
results['hoppers']=w;shot('hopper-workshop')
client.command('wearsetup');time.sleep(.4);client.command('hold fire 1');time.sleep(.8);client.command('hold fire 0');time.sleep(.4)
state=client.state('server');assert state['wear']==2000 and state['rounds']==4,state
results['worn_gun']=state;shot('worn-gun')
client.command('partsstock');client.command('partsstate');results['saved_parts']=json.loads((client.RUN/'parts-stock.json').read_text());client.command('save');time.sleep(.4);results['saved_workshops']=workshops();results['saved_player']=client.state('server')
(HERE/'survival-client-results.json').write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n')
(client.RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()))
print('Assembly, native menu shift-click, repair, slow loading/spam, hoppers, worn gun and save passed')
