"""Production controller in real game; outcomes read from the integrated server, not mocked."""
import json,time
from client import command,state,HERE,RUN
deadline=time.monotonic()+120
while not (RUN/'ready.json').exists():
    if time.monotonic()>deadline:raise TimeoutError('client readiness')
    time.sleep(.2)
command('config hunger 14')
results=[]
def wait(pred,timeout=12):
    deadline=time.monotonic()+timeout
    while time.monotonic()<deadline:
        c,s=state(),state('server')
        if pred(c,s):return c,s
        time.sleep(.1)
    raise AssertionError({'client':c,'server':s})
def record(name):
    r={'case':name,'client':state(),'server':state('server')};results.append(r)
    (HERE/'scenarios.json').write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n');print('PASS',name,flush=True)
def setup(name):
    command('stop');command('close');command('setup '+name);command('manual 0');time.sleep(.7)
# Normal food use: duration, exact consumption, hunger, selected slot restoration.
setup('food');command('enable EAT');wait(lambda c,s:c['eating'] and s['using'])
start=state('server')['tick']; assert state('server')['hotbar'][2]['count']==4
wait(lambda c,s:s['food']==18 and s['hotbar'][2]['count']==3 and c['slot']==0 and not c['eating'])
assert state('server')['tick']-start>=20
assert state('server')['hotbar'][3]['count']==2 and state('server')['hotbar'][4]['count']==2
record('food-native-consumption-and-restore')
setup('foodoffhand');command('enable EAT');wait(lambda c,s:s['food']==15 and s['offhandCount']==3 and not c['eating']);assert state()['slot']==0;record('food-offhand')
for case in ['foodfull','foodblacklist']:
    setup(case);command('enable EAT');time.sleep(3);assert not state()['eating'];assert state('server')['hotbar'][3]['count']==2;record(case)
setup('food');command('enable EAT');wait(lambda c,s:c['eating']);command('manual 1');time.sleep(1)
assert state()['slot']==1 and not state()['eating'] and not state()['keyUse'];assert state('server')['hotbar'][2]['count']==4;record('manual-selection-cancels-without-restoration')
setup('food');command('enable EAT');wait(lambda c,s:c['eating']);command('menu');time.sleep(2)
assert not state()['eating'] and not state()['keyUse'] and state()['slot']==0;assert state('server')['hotbar'][2]['count']==4
record('menu-interrupts-food');command('stop');command('close')
for case in ['named','wall','range','animal','pet']:
    setup(case);command('enable ATTACK');time.sleep(3);assert state('server')['subjects'][0]['health']==20 if case in ['named','wall','range'] else state('server')['subjects'][0]['health']>0
    expected=20 if case in ['named','wall','range'] else 10 if case=='animal' else 8
    assert state('server')['subjects'][0]['health']==expected,(case,state('server')['subjects']);record('protected-'+case)
setup('attack');command('enable ATTACK');wait(lambda c,s:s['subjects'][0]['health']<20);record('attack-native-damage');wait(lambda c,s:not s['subjects'][0]['alive']);record('attack-natural-cooldown-kill')
setup('saber');command('enable ATTACK');wait(lambda c,s:s['subjects'][0]['health']<20);assert state('server')['saberCharge']<160000;record('ic2-saber-native-damage-and-energy')
setup('combined');command('enable EAT ATTACK FISH');wait(lambda c,s:c['eating'] and s['using']);assert state('server')['subjects'][0]['health']==20;record('food-priority')
wait(lambda c,s:s['hotbar'][2]['count']==3 and s['subjects'][0]['health']<20 and not c['eating']);record('combat-resumes-after-food')
setup('rodlow');command('enable FISH');time.sleep(3);assert state('server')['hook']==-1;record('low-durability-rod-stops')
setup('fish');command('enable FISH');wait(lambda c,s:s['hook']>=0 and s['hookWater']);record('native-cast-water')
wait(lambda c,s:s['hotbar'][0]['damage']>0 and any(x['count']>0 and x['id'] not in ['minecraft:fishing_rod','minecraft:iron_sword'] for x in s['hotbar']),timeout=60)
record('natural-bite-catch-loot');wait(lambda c,s:s['hook']>=0 and s['hookWater']);record('automatic-recast')
command('stop');command('config hunger 11');command('menu');command('shot')
print('ALL SCENARIOS PASSED',flush=True)
