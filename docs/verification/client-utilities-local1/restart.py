"""After an actual JVM restart: preferences and inventory persist, enabled flags do not."""
import json,time
from client import state,RUN,HERE
end=time.monotonic()+120
while not (RUN/'ready.json').exists():
    if time.monotonic()>end:raise TimeoutError('restart readiness')
    time.sleep(.2)
time.sleep(2)
c,s=state(),state('server');cfg=json.loads((RUN/'config/client-utilities.json').read_text())
before=json.loads((HERE/'before-restart.json').read_text())
assert set(before['client']['enabled'])=={'EAT','ATTACK'}
assert c['enabled']==[] and not c['keyUse'] and not c['eating']
assert c['hungerSetting']==12 and cfg==before['config']
assert s['hotbar']==before['server']['hotbar'] and s['food']==10
(HERE/'restart-check.json').write_text(json.dumps({'passed':True,'client':c,'server':s,'config':cfg,'inventory_unchanged':True,'settings_unchanged':True},ensure_ascii=False,indent=2)+'\n')
(RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()))
print('PASS real JVM restart, settings/inventory persist; actions remain disabled')
