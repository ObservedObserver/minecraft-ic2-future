from client import *
for _ in range(110):
 if (RUN/'ready.json').exists():break
 time.sleep(.5)
else:raise TimeoutError('client ready')
command('focus 1');command('close');command('caliberresume');command('setup');command('iconsetup');command('view FIRST_PERSON');time.sleep(.6)
command('inventory');time.sleep(.8);command('shot inventory-icons');command('close');command('workshops');command('openbench');time.sleep(.8);command('shot workbench-icons');command('close')
command('hold use 1');time.sleep(.8);command('shot held-carbine');command('hold fire 1');time.sleep(.13);command('hold fire 0');command('hold use 0');time.sleep(1)
assert 20<=state('server')['rounds']<30
command('riflesetup 5 1');command('hold use 1');time.sleep(.8);command('scroll -2');time.sleep(.3);command('zoomstate');assert json.loads((RUN/'zoom-state.json').read_text())['target']==3
command('hold fire 1');time.sleep(.1);command('hold fire 0');time.sleep(1.5);assert state('server')['rounds']==4
command('hold use 0');command('view THIRD_PERSON_BACK');time.sleep(.6);command('shot held-rifle-third');command('view FIRST_PERSON');command('caliberfreeze')
result={'inventory_and_workbench_screenshots':True,'native_carbine_and_rifle_shots':True,'scope_zoom':3,'saved':json.loads((RUN/'caliber-state.json').read_text())}
(HERE/'client-results.json').write_text(json.dumps(result,indent=2)+'\n')
for n in ['inventory-icons','workbench-icons','held-carbine','held-rifle-third']:shutil.copy2(RUN/'screenshots'/f'{n}.png',HERE/f'{n}.png')
command('quit');print('GUI screenshots, native firing, scope zoom and save completed')
