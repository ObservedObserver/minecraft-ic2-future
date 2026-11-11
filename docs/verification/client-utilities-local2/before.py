"""Witness the feet-window failure using the exact previously delivered local1 JAR."""
import json,time
from client import command,state,RUN,HERE
end=time.monotonic()+150
while not (RUN/'ready.json').exists():
    if time.monotonic()>end:raise TimeoutError('readiness')
    time.sleep(.2)
results=[]
for name in ['attack','feet','trapgap','sidegap','wall']:
    command('stop');command('setup '+name);command('manual 0');time.sleep(.7);command('enable ATTACK');time.sleep(3.5)
    s=state('server');g=state('geometry');c=state()
    assert c['active'] and c['enabled']==['ATTACK']
    if name=='attack':assert s['subjects'][0]['health']<20
    else:assert s['subjects'][0]['health']==20 and not g['eyeLineClear']
    results.append({'case':name,'client':c,'server':s,'geometry':g});print('WITNESS',name,s['subjects'][0]['health'],flush=True)
(HERE/'before.json').write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n')
(RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()))
