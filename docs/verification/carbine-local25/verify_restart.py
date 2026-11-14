from client import *
for _ in range(90):
 if (RUN/'ready.json').exists():break
 time.sleep(.5)
else:raise TimeoutError('Restart readiness')
command('focus 1');command('close');command('caliberstate')
expected=json.loads((HERE/'client-results.json').read_text())['saved']
actual=json.loads((RUN/'caliber-state.json').read_text())
assert expected['inventory']==actual['inventory'],(expected,actual)
(HERE/'restart-results.json').write_text(json.dumps(actual,indent=2)+'\n')
command('zoomstate');z=json.loads((RUN/'zoom-state.json').read_text());assert z['target']==4,z;command('caliberresume');command('camerastate');check=json.loads((RUN/'camera-state.json').read_text());assert abs(check['speed']-.1)<.001,check;command('save');command('quit')
print('Fresh JVM preserved gun, optics, ammunition and wear')
