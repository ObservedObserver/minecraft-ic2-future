"""KeyboardHandler and Screen mouse dispatcher checks, distinct from physical OS input."""
import json,time,shutil
from client import command,state,HERE,RUN
from pathlib import Path
deadline=time.monotonic()+120
while not (RUN/'ready.json').exists():
    if time.monotonic()>deadline:raise TimeoutError('client readiness')
    time.sleep(.2)
results=[]
def wait(pred,timeout=12):
    end=time.monotonic()+timeout
    while time.monotonic()<end:
        c,s=state(),state('server')
        if pred(c,s):return
        time.sleep(.1)
    raise AssertionError((c,s))
def record(name):
    results.append({'case':name,'client':state(),'server':state('server')})
    (HERE/'ui-events.json').write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n');print('PASS',name,flush=True)
def shot(name):
    before=set((RUN/'screenshots').glob('*.png'));command('shot')
    for _ in range(40):
        added=set((RUN/'screenshots').glob('*.png'))-before
        if added:
            p=next(iter(added))
            if p.read_bytes().endswith(b'\x00\x00\x00\x00IEND\xaeB`\x82'):
                shutil.copy2(p,HERE/(name+'.png'));return
        time.sleep(.1)
    raise TimeoutError('screenshot')
command('stop');command('close');command('key KEY_RSHIFT');wait(lambda c,s:c['screen']=='UtilitiesScreen');record('menu-through-keyboard-handler');shot('menu')
command('click 参数');command('click 进食饥饿值');wait(lambda c,s:c['hungerSetting']==12);record('settings-through-native-button-dispatch');shot('settings')
command('click 攻击设置');command('click 隔墙攻击');command('click 隔墙距离');
wait(lambda c,s:state('geometry')['config']['throughWalls'] and state('geometry')['config']['wallsRange']==4);record('wall-toggle-and-range-saved-through-buttons');shot('wall-settings')
command('uiscale 6');command('widgets');widgets=json.loads((RUN/'widgets.json').read_text());assert all(0<=b['x'] and b['x']+b['width']<=widgets['width'] and 0<=b['y'] and b['y']+b['height']<=widgets['height'] for b in widgets['buttons'])
(HERE/'scaled-widgets.json').write_text(json.dumps(widgets,ensure_ascii=False,indent=2)+'\n');shot('settings-scaled');record('all-settings-fit-large-gui-scale');command('uiscale 2')
command('click 物品与好友');command('field 0 BAD');command('click 保存');time.sleep(.3);assert state()['screen']=='UtilitiesScreen';record('invalid-id-does-not-save-or-close')
command('field 0 minecraft:golden_apple,minecraft:rotten_flesh');command('field 2 FriendTester');command('click 保存');wait(lambda c,s:c['screen']=='')
cfg=json.loads((RUN/'config/client-utilities.json').read_text());assert cfg['friends']==['FriendTester'];assert cfg['excludedFood']==['minecraft:golden_apple','minecraft:rotten_flesh'];record('lists-saved-through-menu')
command('stop');command('setup food');command('manual 0');command('enable EAT');wait(lambda c,s:c['eating']);command('key KEY_2');time.sleep(1)
assert state()['slot']==1 and not state()['eating'] and not state()['keyUse'] and state('server')['hotbar'][2]['count']==4;record('real-keyboard-dispatch-cancels-food')
command('stop');command('setup food');command('manual 0');command('enable EAT');wait(lambda c,s:c['eating']);command('usekey hold');wait(lambda c,s:not c['eating'] and c['keyUse']);record('remapped-use-key-remains-held-by-player');command('usekey release');wait(lambda c,s:not c['keyUse'])
command('stop');command('setup food');command('manual 0');command('key KEY_RSHIFT');wait(lambda c,s:c['screen']=='UtilitiesScreen');command('click 自动吃饭');command('click 自动攻击')
wait(lambda c,s:set(c['enabled'])=={'EAT','ATTACK'})
record('enabled-before-save-exit');(HERE/'before-restart.json').write_text(json.dumps({'client':state(),'server':state('server'),'config':json.loads((RUN/'config/client-utilities.json').read_text())},ensure_ascii=False,indent=2)+'\n')
(RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()))
