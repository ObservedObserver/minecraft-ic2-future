from client import *
for _ in range(110):
 if (RUN/'ready.json').exists():break
 time.sleep(.5)
else:raise TimeoutError('client ready')
command('focus 1');command('close');command('caliberresume');command('setup');command('aimfixture');command('view FIRST_PERSON');command('hold use 1');time.sleep(1)
prefix=os.environ.get("CAPTURE_PREFIX",PHASE)
results=[]
for name,yaw,pitch in [('south',0,0),('west',90,0),('north',180,0),('east',-90,0),('up',45,-40),('down',-135,40)]:
 command(f'artcamera .5 101 .5 {yaw} {pitch}');time.sleep(1.2);command('shot '+prefix+'-'+name);command('camerastate');r=json.loads((RUN/'camera-state.json').read_text());r['name']=name;results.append(r)
 time.sleep(.4);shutil.copy2(RUN/'screenshots'/f'{prefix}-{name}.png',HERE/f'{prefix}-{name}.png')
(HERE/(prefix+'-views.json')).write_text(json.dumps(results,indent=2)+'\n')
command('hold use 0');command('quit');print('Six stationary view captures complete')
