from client import *
for _ in range(110):
 if (RUN/'ready.json').exists():break
 time.sleep(.5)
else:raise TimeoutError('client ready')
command('focus 1');command('close');command('caliberresume');command('setup');command('riflesetup 5 1');command('view FIRST_PERSON');command('hold use 1');time.sleep(1)
def zoom():
 command('zoomstate');return json.loads((RUN/'zoom-state.json').read_text())
result={'default':zoom()};assert result['default']['target']==4
command('shot zoom-4x');command('scroll -4');time.sleep(.4);result['two']=zoom();assert result['two']['target']==2 and abs(result['two']['current']-2)<.1 and result['two']['slot']==0
command('shot zoom-2x');command('scroll -100');time.sleep(.4);result['min']=zoom();assert result['min']['target']==1 and result['min']['slot']==0
command('shot zoom-1x');command('scroll 100');time.sleep(.4);result['max']=zoom();assert result['max']['target']==4 and result['max']['slot']==0
command('hold use 0');time.sleep(.3);command('scroll -1');time.sleep(.2);result['hip']=zoom();assert result['hip']['slot']==1 and not result['hip']['active']
command('slot 0');command('hold use 1');time.sleep(.6);command('scroll -2');time.sleep(.3);command('hold fire 1');time.sleep(.1);command('hold fire 0');time.sleep(1.5);assert state('server')['rounds']==4;assert zoom()['target']==3
command('hold use 0');time.sleep(.5)
result['range_shots']=[]
for view,shoulder in [('FIRST_PERSON',0),('THIRD_PERSON_BACK',1)]:
 command('view '+view)
 for distance in [128,159,162]:
  command(f'rangetarget {distance} {shoulder}');time.sleep(.7);command('look 0');command('hold use 1');time.sleep(.8)
  command('hold fire 1');time.sleep(.15);command('hold fire 0');time.sleep(.4);command('rangehealth')
  shot=json.loads((RUN/'range-health.json').read_text());shot.update(distance=distance,view=view);result['range_shots'].append(shot)
  assert shot['rounds']==4 and shot['range']==160,shot
  expected=100 if distance>160 else 100-(21.6-(distance-96)*.225)
  assert abs(shot['health']-expected)<.25,shot
  command('hold use 0');time.sleep(1.2)
command('rangecleanup');command('view FIRST_PERSON');command('caliberfreeze');result['saved']=json.loads((RUN/'caliber-state.json').read_text());(HERE/'client-results.json').write_text(json.dumps(result,indent=2)+'\n')
for p in (RUN/'screenshots').glob('zoom-*.png'):shutil.copy2(p,HERE/p.name)
command('quit');print('Long-range first/third-person native shots and native scroll: 4/2/1x, limits, scoped slot lock, normal hotbar and rifle firing verified')
