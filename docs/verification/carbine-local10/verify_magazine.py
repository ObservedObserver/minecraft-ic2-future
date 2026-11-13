"""Observe the shared magazine in real item, loading and gun render routes."""
from pathlib import Path
import json,time,shutil
import client
HERE=Path(__file__).resolve().parent
results={}
def wait(fn,seconds=65):
 end=time.monotonic()+seconds
 while time.monotonic()<end:
  try:
   value=fn()
   if value:return value
  except (FileNotFoundError,json.JSONDecodeError):pass
  time.sleep(.1)
 raise TimeoutError('client observation')
def shot(name):
 client.command('shot '+name);time.sleep(.4);shutil.copy2(client.RUN/'screenshots'/f'{name}.png',HERE/f'{name}.png')
def record(name,ticks):
 for suffix in ['observations','sounds']:(client.RUN/f'{name}-{suffix}.json').unlink(missing_ok=True)
 client.command(f'record {name} {ticks}')
def finish(name):
 wait(lambda:(client.RUN/f'{name}-observations.json').exists())
 for suffix in ['observations','sounds']:shutil.copy2(client.RUN/f'{name}-{suffix}.json',HERE/f'{name}-{suffix}.json')
wait(lambda:(client.RUN/'ready.json').exists())
# Check the old world's saved state before any fixture resets it.
saved=json.loads((HERE/'baseline-saved-state.json').read_text())
client.command('workshopstate');client.command('partsstate');time.sleep(.3)
assert json.loads((client.RUN/'workshops.json').read_text())==saved['saved_workshops']
assert json.loads((client.RUN/'parts-stock.json').read_text())==saved['saved_parts']
for field in ['rounds','ammo','magazines','wear','inserted']:assert client.state('server')[field]==saved['saved_player'][field]
results['local9_saved_state_preserved']=True
client.command('setup');client.command('skin wide');client.command('view FIRST_PERSON');record('gun-reload',65);client.command('reload');finish('gun-reload');assert client.state('server')['rounds']==30
shot('gun-magazine')
client.command('manualsetup');time.sleep(.4);shot('held-magazine');client.command('inventory');time.sleep(.4);shot('inventory-magazine');client.command('close')
# Native mouse clicks cannot bypass the original 12 tick per-round loading time.
for _ in range(6):client.command('hold aim 1');client.command('hold aim 0')
time.sleep(.4);assert client.state('server')['rounds']==0
record('loading-right',85);client.command('hold aim 1');time.sleep(3);client.command('hold aim 0');finish('loading-right')
credits=json.loads((client.RUN/'manual-credits.json').read_text());assert len(credits)>=3
assert all(b['tick']-a['tick']==12 for a,b in zip(credits,credits[1:]))
results['right_credits']=credits
client.command('left');client.command('skin slim');record('loading-left',65);client.command('hold aim 1');time.sleep(2);client.command('hold aim 0');finish('loading-left');shot('held-left')
state=client.state('server');assert state['ammo']+state['rounds']==64
results['loading_ammo_conserved']=state
client.command('view THIRD_PERSON_FRONT');shot('third-magazine')
client.command('right');client.command('skin wide');client.command('view FIRST_PERSON');client.command('magstage');client.command('slot 8');client.command('artcamera 1 101 .1 0 0');time.sleep(.5);shot('gun-and-magazine')
client.command('dropmag');client.command('artcamera .5 101.2 .5 0 25');time.sleep(.5);shot('dropped-magazine')
client.command('artscene');client.command('artcamera .5 102.4 -1.7 0 25');time.sleep(.5);shot('workshop-magazines')
client.command('reloadassets');time.sleep(4);shot('resource-reload')
log=Path((client.BASE/'latest-log-after.txt').read_text()).read_text()
assert 'Rejecting block model firearms:' not in log and 'Unable to bake item model: \'firearms:' not in log, 'magazine/block asset failed to load'
# Persist an already loaded magazine for an exact fresh-JVM comparison.
client.command('setup');client.command('manualsetup');client.command('slot 0');time.sleep(.4);client.command('hold aim 1');time.sleep(2);client.command('hold aim 0');time.sleep(.4)
client.command('save');time.sleep(.3);results['saved_player']=client.state('server')
assert results['saved_player']['rounds']>0 and results['saved_player']['ammo']+results['saved_player']['rounds']==64
(HERE/'client-results.json').write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n')
(client.RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()))
print('Old save, shared magazine views, left/right loading, 12 tick credits, ammo conservation and native save passed')
