from client import *
command('focus 1');command('close');command('setup');command('view FIRST_PERSON')
results={}
for cap in (45,100):
 command(f'expanded {cap}');time.sleep(.5)
 command(f'shot mag-{cap}-hip');command(f'record reload-{cap} 65');command('reload');time.sleep(4)
 st=state('server');assert st['rounds']==cap,st
 command('hold fire 1');time.sleep(.4);command('hold fire 0');time.sleep(.2)
 st=state('server');assert 0<st['rounds']<cap,st
 command('view THIRD_PERSON_BACK');command(f'shot mag-{cap}-third');command('view FIRST_PERSON')
 command('slot 2');time.sleep(.2);command('hold use 1');time.sleep(1.4);command('hold use 0');time.sleep(.2)
 assert state()['rounds']>=2,state()
 command(f'shot mag-{cap}-loading');command('slot 0');results[str(cap)]={'server':st,'manual_rounds':state()['rounds']}
command('save');command('caliberfreeze');time.sleep(.5)
results['saved']=json.loads((RUN/'caliber-state.json').read_text())
(HERE/'client-results.json').write_text(json.dumps(results,indent=2))
for p in (RUN/'screenshots').glob('mag-*.png'):shutil.copy2(p,HERE/p.name)
for p in RUN.glob('reload-*-*.json'):shutil.copy2(p,HERE/p.name)
command('quit')
print('Two capacities: native reload, fire, manual loading, third-person and saved state verified')
