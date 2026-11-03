from pathlib import Path
import json,time,sys
base=Path('.local/wireless-local24/clean instance 中文');out=Path('docs/verification/wireless-local24')
def until(fn,seconds=50):
 end=time.monotonic()+seconds
 while time.monotonic()<end:
  if (base/'probe-error.txt').exists():raise RuntimeError((base/'probe-error.txt').read_text())
  if fn():return
  time.sleep(.2)
 raise TimeoutError('waiting for probe')
def cmd(action,**kwargs):
 ident=str(time.time_ns());r={'id':ident,'action':action,**kwargs}
 (base/'request.tmp').write_text(json.dumps(r));(base/'request.tmp').replace(base/'request.json')
 until(lambda:(base/'done.txt').exists() and (base/'done.txt').read_text()==ident)
 time.sleep(1.0)
def record(name):
 cmd('record',name=name);until(lambda:(base/(name+'.json')).exists())
 data=json.loads((base/(name+'.json')).read_text());(out/(name+'.json')).write_text(json.dumps(data,indent=2)+'\n');return data
def use(i):cmd('use',node=i)
def menu(i):
 cmd('empty');use(i)
def loading(i):
 menu(i);cmd('click',x=230,y=146);r=record('toggle-'+str(i));assert r['menuLoading'] and r['nodes'][i]['loading'];cmd('close')
until(lambda:(base/'ready').exists(),60)
mode=sys.argv[1]
if mode=='first':
 cmd('setup');r=record('default-off');assert all(not n['loading'] for n in r['nodes'])
 cmd('tool');cmd('offline');use(1);r=record('offline-cleared');assert r['serverSelection']=='{}'
 use(0);use(1);use(1);use(2);r=record('paired');assert r['serverSelection']=='{}' and all(n['upstream']!='—' for n in r['nodes'][1:])
 use(1);cmd('air');r=record('air-cleared');assert r['serverSelection']=='{}'
 for i in range(3):loading(i)
 cmd('cold');time.sleep(4);r=record('local-output');assert r['localLoadEU']>39936 and r['nodes'][2]['eu']>0
 cmd('shot',name='night-site')
 menu(1);cmd('shot',name='relay-menu');cmd('close')
 cmd('freeze');r=record('before-restart');assert all(n['loading'] for n in r['nodes'])
 cmd('far');time.sleep(5);r=record('distant-outage');assert all(n['ticking'] and not n['clientPresent'] for n in r['nodes'])
 cmd('quit');print('first acceptance passed',flush=True)
elif mode=='resume':
 r=record('after-restart');old=json.loads((out/'before-restart.json').read_text())
 for n,p in zip(r['nodes'],old['nodes']):
  for key in ['mode','identity','eu','loss','enabled','loading','upstream','downstream']:assert n[key]==p[key],(key,n,p)
 assert all(n['ticking'] for n in r['nodes'])
 cmd('recover');time.sleep(3);r=record('power-restored');assert abs(r['nodes'][2]['eu']-20.48)<1e-8
 cmd('home');time.sleep(2)
 for i in range(3):
  menu(i);cmd('click',x=230,y=146);cmd('close')
 r=record('loading-off');assert all(not n['loading'] and n['selectedChunkCount']==0 and not n['selfTicket'] for n in r['nodes'])
 cmd('quit');print('resume acceptance passed',flush=True)
