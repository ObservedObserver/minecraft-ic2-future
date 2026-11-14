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
command('caliberresume');command('view THIRD_PERSON_FRONT');time.sleep(.4);command('shot drum-front');command('save');command('quit')
print('Fresh JVM preserved gun 96/100, spare drums 7 and 2, and 62 loose rounds')
