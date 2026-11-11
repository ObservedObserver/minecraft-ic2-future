"""Real collision shapes and native attack packets in the complete current modpack."""
import json,time,shutil
from client import command,state,RUN,HERE
end=time.monotonic()+150
while not (RUN/'ready.json').exists():
    if time.monotonic()>end:raise TimeoutError('readiness')
    time.sleep(.2)
results=[]
def wait(predicate,timeout=12):
    end=time.monotonic()+timeout
    while time.monotonic()<end:
        c,s,g=state(),state('server'),state('geometry')
        if predicate(c,s,g):return
        time.sleep(.05)
    raise AssertionError((c,s,g))
def setup(name,walls=False,normal=3,wall=3.5,rotate=True):
    command('stop');command('close')
    for field,value in [('throughWalls',str(walls).lower()),('range',normal),('wallsRange',wall),('rotate',str(rotate).lower())]:command(f'config {field} {value}')
    command('setup '+name);command('manual 0');time.sleep(.7)
def record(name):
    results.append({'case':name,'client':state(),'server':state('server'),'geometry':state('geometry')})
    (HERE/'geometry.json').write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n');print('PASS',name,flush=True)
def positive(label,clear=True):
    command('enable ATTACK');wait(lambda c,s,g:s['subjects'][0]['health']<20 and (not clear or g.get('viewPointClear',False)))
    assert not state('geometry')['eyeLineClear'];record(label);command('stop')
def negative(label):
    command('enable ATTACK');time.sleep(3.5);assert state('server')['subjects'][0]['health']==20;assert state()['enabled']==['ATTACK'] and state()['active'];record(label);command('stop')
assert not state('geometry')['config']['throughWalls'];record('new-default-walls-disabled')
for case in ['feet','trapgap','sidegap','feetbaby']:
    setup(case);positive(case+'-visible-part-hit')
setup('feet',rotate=False);positive('feet-without-auto-rotation',False);assert state('geometry')['pitch']==0
setup('wall');negative('full-wall-blocked-by-default')
setup('wall',walls=True);positive('wall-enabled-native-damage',False);assert not state('geometry')['viewPointClear']
setup('wall',walls=True,wall=1);negative('wall-range-limit')
setup('wallfar',walls=True,normal=4.5,wall=3);negative('wall-range-under-normal-range')
setup('wallfar',walls=True,normal=3,wall=4.5);negative('normal-range-still-limits-wall-mode')
setup('wallfar',walls=True,normal=4.5,wall=4.5);positive('wall-within-both-configured-ranges',False)
setup('feetnamed',walls=True);negative('named-protection-with-wall-mode')
setup('pet',walls=True);command('config animals true');command('enable ATTACK');time.sleep(3.5);assert state('server')['subjects'][0]['health']==8;record('pet-protection-with-wall-mode');command('config animals false')
setup('wall',walls=True);command('enable ATTACK');wait(lambda c,s,g:s['subjects'][0]['health']<20);command('config throughWalls false');time.sleep(.5);health=state('server')['subjects'][0]['health'];time.sleep(2);assert state('server')['subjects'][0]['health']==health;record('turning-off-walls-stops-blocked-attacks')
setup('wall',walls=True);command('menu');command('enable ATTACK');time.sleep(3);assert state('server')['subjects'][0]['health']==20;record('menu-pauses-wall-attacks');command('close');wait(lambda c,s,g:s['subjects'][0]['health']<20);record('menu-close-resumes-wall-attacks')
command('stop');command('config throughWalls false');command('config range 3');command('config wallsRange 3.5');command('config rotate true')
print('ALL GEOMETRY CASES PASSED',flush=True)
