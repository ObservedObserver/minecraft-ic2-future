from pathlib import Path
import json,time,shutil
from PIL import Image
import client
H=Path(__file__).resolve().parent
R=client.RUN
results={}
def waitfile(p,seconds=8):
 end=time.monotonic()+seconds
 while time.monotonic()<end:
  try:return json.loads(p.read_text())
  except (FileNotFoundError,json.JSONDecodeError):time.sleep(.1)
 raise RuntimeError(str(p))
def snap():
 client.command('caliberstate');return json.loads((R/'caliber-state.json').read_text())
def image(name):
 client.command('shot '+name+' now');p=R/'screenshots'/f'{name}.png'
 for _ in range(100):
  try:
   with Image.open(p) as im:im.load()
   shutil.copy2(p,H/p.name);return
  except (OSError,FileNotFoundError):time.sleep(.1)
 raise RuntimeError(name)
def record(name,n=66):
 client.command(f'record {name} {n}');client.command(f'camerarecord {name} {n/20}')
def collect(name):
 time.sleep(3.7)
 obs=waitfile(R/f'{name}-observations.json');sounds=waitfile(R/f'{name}-sounds.json');frames=waitfile(R/f'{name}-frames.json')
 for suffix in ['observations','sounds','frames']:shutil.copy2(R/f'{name}-{suffix}.json',H/f'{name}-{suffix}.json')
 return obs,sounds,frames
for _ in range(450):
 if (R/'ready.json').exists():break
 time.sleep(.1)
else:raise RuntimeError('not ready')
results['upgraded_inventory']=snap()
assert results['upgraded_inventory']['inventory']==json.loads((H/'pre-restart-inventory.json').read_text())['inventory']
client.command('camerafixture clear');client.command('riflesetup 5 1');client.command('view FIRST_PERSON');client.command('look 0')
for fps in [60,30]:
 client.command(f'fps {fps}');client.command('hold aim 0');time.sleep(.5)
 name=f'enter{fps}';client.command(f'camerarecord {name} 1.6');client.command('hold aim 1');time.sleep(1.8)
 frames=waitfile(R/f'{name}-frames.json');shutil.copy2(R/f'{name}-frames.json',H/f'{name}-frames.json')
 assert frames[-1]['aim']>.99 and frames[-1]['fov']<20
 assert max(abs(a['fov']-b['fov']) for a,b in zip(frames,frames[1:]))<23
 image(f'scope-{fps}')
 name=f'cycle{fps}-final';record(name);client.command('hold fire 1');time.sleep(.12);client.command('hold fire 0');obs,sounds,frames=collect(name)
 active=[x for x in obs if x['camera_state']['bolt_age']>=0]
 before=[x for x in active if x['camera_state']['bolt_age']<12];after=[x for x in active if x['camera_state']['bolt_age']>=12]
 assert before and all(x['camera_state']['casings']==0 for x in before)
 assert after and all(x['camera_state']['casings']==1 for x in after)
 events={s['id']:s['tick'] for s in sounds};fire=events['firearms:rifle_shot']
 for cue,offset in [('unlock',6),('extract',12),('feed',18),('lock',20)]:
  assert events['firearms:rifle_'+cue]-fire==offset,(fps,events)
  assert sum(s['id']=='firearms:rifle_'+cue for s in sounds)==1
 assert abs(after[0]['camera_state']['world_tick']-events['firearms:rifle_extract'])<=1
 assert min(x['aim'] for x in active)<.02 and frames[-1]['aim']>.99
 results[name]={'sound_offsets':{k:v-fire for k,v in events.items()},'single_delayed_case':True,'automatic_return_to_scope':True,'frames':len(frames)}
 if fps==60:
  for label,row in [('unlock',min(active,key=lambda x:abs(x['camera_state']['bolt_age']-7))),('extract',after[0]),('case-flight',after[min(3,len(after)-1)])]:
   shutil.copy2(R/'screenshots'/f'{name}-{row["tick"]:04d}.png',H/f'98k-{label}.png')
client.command('hold aim 0');client.command('fps 60')
# Aspect ratios use a square lens texture, never stretched to the viewport.
for w,h in [(1280,720),(1024,768)]:
 client.command(f'resize {w} {h}');client.command('hold aim 1');time.sleep(.8);image(f'scope-{w}x{h}');client.command('hold aim 0')
client.command('resize 1280 800')
# Delayed confirmation holds the bolt until authority arrives, then still extracts once.
client.command('riflesetup 5 1');client.command('visualdelay 10');record('late-confirmation');client.command('hold fire 1');time.sleep(.12);client.command('hold fire 0');obs,sounds,frames=collect('late-confirmation');client.command('visualdelay 0')
events={s['id']:s['tick'] for s in sounds};assert events['firearms:rifle_extract']-events['firearms:rifle_shot']>12
assert max(x['camera_state']['casings'] for x in obs)==1
results['late_confirmation']={'single_case':True,'sounds':events}
# Changing slots before extraction cancels queued mechanics and cosmetic cases.
record('switch-cancel');client.command('hold fire 1');time.sleep(.12);client.command('hold fire 0');client.command('slot 1');obs,sounds,frames=collect('switch-cancel')
assert not any(s['id']=='firearms:rifle_extract' for s in sounds);assert all(x['camera_state']['casings']==0 for x in obs)
results['switch_cancel']=True;client.command('slot 0')
# Vanilla slim/left and wide/right arms, including independent sleeve flags.
for hand,skin in [('left','testslim'),('right','testwide')]:
 client.command(hand);client.command('skin '+skin);client.command('sleeves 1 0');client.command('cleararms');time.sleep(.4);client.command('camerastate');image('98k-'+hand)
 arms=json.loads((R/'arms.json').read_text());assert set(arms)=={'LEFT','RIGHT'}
 assert arms['LEFT']['sleeve'] and not arms['RIGHT']['sleeve'];assert all(v['model']==('SLIM' if skin=='testslim' else 'WIDE') for v in arms.values())
 results[hand+'_native_arms']=arms
client.command('skin native');client.command('sleeves 1 1');client.command('view THIRD_PERSON_BACK');client.command('hold aim 1');time.sleep(.8);image('98k-shoulder');client.command('camerastate');assert json.loads((R/'camera-state.json').read_text())['shoulder_active'];client.command('hold aim 0');client.command('view FIRST_PERSON')
# Existing carbine still ejects immediately on server-confirmed shots.
client.command('camerafixture clear');record('carbine-control');client.command('hold fire 1');time.sleep(.08);client.command('hold fire 0');obs,sounds,frames=collect('carbine-control');assert max(x['camera_state']['casings'] for x in obs)>0;assert not any('rifle_extract' in s['id'] for s in sounds);results['carbine_immediate_casing']=True
client.command('riflesetup 0 1');client.command('reload');time.sleep(5.2);results['saved_state']=snap();assert results['saved_state']['inventory'][0]['rounds']==5 and results['saved_state']['inventory'][1]['count']==35
client.command('save');results['played_sounds']=json.loads((R/'played-sources.json').read_text())
(H/'client-results.json').write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n')
(R/'request.txt').write_text('quit '+str(time.monotonic_ns()));print('Final client scenarios passed, saved and quit')
