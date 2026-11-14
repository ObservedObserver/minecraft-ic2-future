from client import *
for _ in range(120):
 if (RUN/'ready.json').exists():break
 time.sleep(.5)
else:raise TimeoutError('ready')
command('focus 1');command('close');command('caliberresume');command('setup');command('aimfixture');command('view FIRST_PERSON');command('right');command('hold use 1');time.sleep(1)
checks={}
for name,sweep,walk,fire in [('turn',2,False,False),('fast-turn',-6,False,False),('walk',0,True,False),('fire',0,False,True),('left',0,False,False)]:
 command('artcamera .5 101 .5 0 0');time.sleep(.8)
 if name=='left':command('left');time.sleep(.8)
 command('sweep '+str(sweep))
 if walk:command('hold move 1');command('sprint 1')
 if fire:command('hold fire 1')
 command('record motion-'+name+' 25');time.sleep(1.7)
 command('sweep 0');command('hold move 0');command('sprint 0');command('hold fire 0')
 obs=json.loads((RUN/('motion-'+name+'-observations.json')).read_text());checks[name]=obs
 if walk:assert all(not x['camera_state']['sprinting'] and abs(x['camera_state']['speed']-.03)<.001 for x in obs)
 if fire:assert obs[-1]['rounds']<obs[0]['rounds']
 shutil.copy2(RUN/('motion-'+name+'-observations.json'),HERE/('motion-'+name+'.json'))
 # Keep three original frames per condition for visual inspection.
 pics=sorted((RUN/'screenshots').glob('motion-'+name+'-*.png'))
 for p in [pics[2],pics[len(pics)//2],pics[-2]]:shutil.copy2(p,HERE/p.name)
command('right');command('hold use 0');time.sleep(.5);command('caliberfreeze')
checks={'motion_cases':list(checks),'saved':json.loads((RUN/'caliber-state.json').read_text())}
(HERE/'client-results.json').write_text(json.dumps(checks,indent=2)+'\n')
command('quit');print('Shader motion, walking, firing and left hand recorded; saved normally')
