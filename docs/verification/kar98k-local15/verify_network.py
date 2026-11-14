"""Two JVMs, all fifteen production mods, real loopback packets and native key events."""
import importlib.util,json,os,shutil,time
from pathlib import Path
H=Path(__file__).resolve().parent
def load(phase):
 os.environ['UTILITY_PHASE']=phase
 spec=importlib.util.spec_from_file_location(phase,H/'client.py');m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m);return m
host=load('after');observer=load('observer')
def wait(path,timeout=100):
 end=time.monotonic()+timeout
 while time.monotonic()<end:
  if path.exists():return json.loads(path.read_text())
  time.sleep(.2)
 raise TimeoutError(str(path))
wait(observer.RUN/'ready.json')
host.command('focus 1');host.command('slot 0');observer.command('focus 1');host.command('observerplace')
host.command('view THIRD_PERSON_BACK');host.command('hold aim 1');host.command('look 0');time.sleep(1)
results={}
for hand in ['right','left']:
 host.command(hand);host.command('riflesetup 5 1');time.sleep(.4)
 name='remote-'+hand
 observer.command(f'record {name} 45');host.command(f'record {name} 45')
 host.command('hold fire 1');time.sleep(.12);host.command('hold fire 0');time.sleep(2.5)
 for who,client in [('shooter',host),('observer',observer)]:
  obs=wait(client.RUN/(name+'-observations.json'));sounds=wait(client.RUN/(name+'-sounds.json'))
  (H/(who+'-'+name+'-observations.json')).write_text(json.dumps(obs)+'\n')
  (H/(who+'-'+name+'-sounds.json')).write_text(json.dumps(sounds)+'\n')
  events={s['id']:s['tick'] for s in sounds}
  mechanical={k:events['firearms:rifle_'+k] for k in ['unlock','extract','feed','lock']}
  assert [mechanical[k]-mechanical['unlock'] for k in ['unlock','extract','feed','lock']]==[0,6,12,14],mechanical
  assert all(sum(s['id']=='firearms:rifle_'+k for s in sounds)==1 for k in mechanical)
  def age(row):
   c=row['camera_state'];return c['bolt_age'] if who=='shooter' else next((p['age'] for p in c['others'] if p['name']=='CarbineVerifier'),-1)
  active=[r for r in obs if 0<=age(r)<24]
  before=[r for r in active if age(r)<12];after=[r for r in active if age(r)>=12]
  assert before and after
  assert all(r['camera_state']['casings']==0 for r in before)
  assert all(r['camera_state']['casings']==1 for r in after)
  assert max(r['camera_state']['smoke'] for r in obs)==1
  if who=='observer':
   poses=[r['camera_state']['third_poses'] for r in active]
   shooter_id=str(next(p['id'] for r in active for p in r['camera_state']['others'] if p['name']=='CarbineVerifier'))
   arm=hand
   values=[v[shooter_id][arm] for v in poses if shooter_id in v]
   assert len(values)>10 and max(v[2] for v in values)-min(v[2] for v in values)>1.5,values
   for label,target in [('grip',1),('unlock',8),('extract',13),('lock',21)]:
    row=min(active,key=lambda r:abs(age(r)-target))
    shutil.copy2(client.RUN/'screenshots'/f'{name}-{row["tick"]:04d}.png',H/f'{name}-{label}.png')
  results[who+'-'+hand]={'mechanical_ticks':mechanical,'case_at_extraction':True,'one_case':True,'smoke':True,'frames':len(active)}
 time.sleep(1)
host.command('right');host.command('hold aim 0')
# Accepted shot canceled by a real inventory switch: all clients stop future cues/cases.
host.command('riflesetup 5 1');observer.command('record remote-cancel 38');host.command('hold fire 1');time.sleep(.12);host.command('hold fire 0');host.command('slot 1');time.sleep(2.2)
obs=wait(observer.RUN/'remote-cancel-observations.json');sounds=wait(observer.RUN/'remote-cancel-sounds.json')
assert not any(s['id']=='firearms:rifle_extract' for s in sounds)
assert all(r['camera_state']['casings']==0 for r in obs)
results['remote_switch_cancel']=True
(H/'network-results.json').write_text(json.dumps(results,indent=2)+'\n')
observer.command('quit');host.command('slot 0');print('Two-client observer scenarios passed')
