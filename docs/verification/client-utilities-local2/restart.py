"""After an actual JVM restart: preferences and inventory persist, enabled flags do not."""
import json,time,shutil
from client import command,state,RUN,HERE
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
assert cfg['throughWalls'] and cfg['wallsRange']==4
assert s['hotbar']==before['server']['hotbar'] and s['food']==10
(HERE/'restart-check.json').write_text(json.dumps({'passed':True,'client':c,'server':s,'config':cfg,'inventory_unchanged':True,'settings_unchanged':True},ensure_ascii=False,indent=2)+'\n')
# After preserving the restart evidence, capture the repaired opening in the same final JAR.
command('config throughWalls false');command('setup feet');command('manual 0');command('enable ATTACK')
end=time.monotonic()+12
while time.monotonic()<end:
    if state('server')['subjects'][0]['health']<20 and state('geometry').get('viewPointClear'):break
    time.sleep(.1)
else:raise AssertionError('Restarted feet-window attack failed')
command('stop');(HERE/'restart-feet.json').write_text(json.dumps({'server':state('server'),'geometry':state('geometry')},ensure_ascii=False,indent=2)+'\n')
images=set((RUN/'screenshots').glob('*.png'));command('shot')
end=time.monotonic()+5
while time.monotonic()<end:
    added=set((RUN/'screenshots').glob('*.png'))-images
    if added:
        p=next(iter(added))
        if p.read_bytes().endswith(b'\x00\x00\x00\x00IEND\xaeB`\x82'):
            shutil.copy2(p,HERE/'feet-hit.png');break
    time.sleep(.1)
else:raise AssertionError('Screenshot did not finish')
command('config throughWalls true')
(RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()))
print('PASS real JVM restart, settings/inventory persist; actions remain disabled')
