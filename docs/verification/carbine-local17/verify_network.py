"""Two separate fifteen-mod JVMs, loopback networking and native input events."""
import importlib.util,json,os,shutil,time
from pathlib import Path
H=Path(__file__).resolve().parent

def load(phase):
 os.environ['UTILITY_PHASE']=phase
 spec=importlib.util.spec_from_file_location(phase,H/'client.py');m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m);return m
host=load('after');observer=load('observer')
def read(client,name):return json.loads((client.RUN/name).read_text())
def camera(client):client.command('camerastate');return read(client,'camera-state.json')
def pose(c):
 who=next(p for p in c['others'] if p['name']=='CarbineVerifier');return c['third_poses'][str(who['id'])]
for _ in range(600):
 if (observer.RUN/'ready.json').exists():break
 time.sleep(.2)
else:raise RuntimeError('observer not ready')
host.command('focus 1');observer.command('focus 1');host.command('observerplace');host.command('slot 0');host.command('view THIRD_PERSON_BACK');host.command('hold aim 1');host.command('look 0');time.sleep(1)
results={}
for hand in ['right','left']:
 host.command(hand);host.command('reddotsetup 1');time.sleep(.6)
 c=camera(observer);p=pose(c);assert p['optic']=='firearms:red_dot_sight' and not p['native_item_empty'];results[hand+'_mounted']=c
 observer.command('shot remote-red-dot-'+hand);time.sleep(.3);shutil.copy2(observer.RUN/'screenshots'/('remote-red-dot-'+hand+'.png'),H/('remote-red-dot-'+hand+'.png'))
 name='remote-red-dot-burst-'+hand;observer.command('record '+name+' 40');host.command('hold fire 1');time.sleep(.65);host.command('hold fire 0');time.sleep(2)
 obs=read(observer,name+'-observations.json');sounds=read(observer,name+'-sounds.json')
 assert max(r['camera_state']['casings'] for r in obs)>0 and max(r['camera_state']['smoke'] for r in obs)>0
 assert any(s['id']=='firearms:carbine_distant' for s in sounds),sounds
 assert not any('rifle_' in s['id'] for s in sounds)
 results[hand+'_remote_shooting']={'sounds':sounds,'casings':max(r['camera_state']['casings'] for r in obs),'smoke':max(r['camera_state']['smoke'] for r in obs)}
 (H/(name+'-observations.json')).write_text(json.dumps(obs)+'\n');(H/(name+'-sounds.json')).write_text(json.dumps(sounds)+'\n')
 host.command('reddotsetup 0');time.sleep(.6);c=camera(observer);assert pose(c)['optic']=='';results[hand+'_removed']=c
host.command('right');host.command('hold aim 0');host.command('reddotsetup 1');host.command('slot 0');host.command('view FIRST_PERSON');host.command('look 0')
(H/'network-results.json').write_text(json.dumps(results,indent=2)+'\n');observer.command('quit')
# Save a partially used mounted gun through the normal server flush, then close the host.
host.command('hold fire 1');time.sleep(.35);host.command('hold fire 0');time.sleep(.5);host.command('caliberstate');saved=read(host,'caliber-state.json');g=saved['inventory'][0];assert g['optic']=='firearms:red_dot_sight' and 0<g['rounds']<30 and g['wear']>123
path=H/'client-results.json';data=json.loads(path.read_text());data['saved_state']=saved;path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n');host.command('save');host.command('quit');print('Remote mounted and removed models, native arms, shot effects and save passed')
