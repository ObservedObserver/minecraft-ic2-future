from client import *
for _ in range(90):
 if (RUN/'ready.json').exists():break
 time.sleep(.5)
else:raise TimeoutError('client ready')
command('focus 1');command('close');command('caliberresume');command('setup');command('aimfixture');command('view FIRST_PERSON');command('hold use 1');time.sleep(1);command('shot aim-still');command('camerastate')
results={'still':json.loads((RUN/'camera-state.json').read_text())}
assert abs(results['still']['speed']-.03)<.001,results
command('sprint 1');command('hold move 1');time.sleep(1);command('shot aim-walk');command('camerastate');results['walking']=json.loads((RUN/'camera-state.json').read_text());assert not results['walking']['sprinting'],results
command('hold move 0');command('sprint 0');command('record aim-burst 30');command('hold fire 1');time.sleep(.45);command('hold fire 0');time.sleep(1.5);command('shot aim-after');command('hold use 0');time.sleep(.7);command('camerastate');results['released']=json.loads((RUN/'camera-state.json').read_text());assert abs(results['released']['speed']-.1)<.001,results
(HERE/'client-results.json').write_text(json.dumps(results,indent=2)+'\n')
for p in (RUN/'screenshots').glob('aim-*.png'):shutil.copy2(p,HERE/p.name)
command('caliberfreeze');results['saved']=json.loads((RUN/'caliber-state.json').read_text());(HERE/'client-results.json').write_text(json.dumps(results,indent=2)+'\n');command('quit')
print('ADS speed, sprint suppression, release cleanup and actual shooting checked; saved and exited normally')
