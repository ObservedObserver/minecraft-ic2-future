"""Actual native crafting output and in-game copper colour comparison."""
from pathlib import Path
import json,time,shutil
import client
HERE=Path(__file__).resolve().parent
for _ in range(240):
 if (client.RUN/'ready.json').exists():break
 time.sleep(.25)
else:raise TimeoutError('client ready')
def shot(name):
 client.command('shot '+name);time.sleep(.7);shutil.copy2(client.RUN/'screenshots'/f'{name}.png',HERE/f'{name}.png')
client.command('slot 0');client.command('setup');client.command('ammocraft');time.sleep(.6);shot('round-assembly');client.command('ammocraftstate');before=json.loads((client.RUN/'crafting.json').read_text())
assert before[0]['item']=='firearms:rifle_round' and before[0]['count']==1,before
client.command('crafttake');time.sleep(.8);client.command('ammocraftstate');after=json.loads((client.RUN/'crafting.json').read_text());state=client.state('server')
assert all(s['count']==0 for s in after),after
assert state['ammo']==32,state
shot('round-assembly-taken');client.command('close')
(HERE/'native-crafting-results.json').write_text(json.dumps({'before':before,'after':after,'player':state},ensure_ascii=False,indent=2)+'\n')
client.command('artscene');client.command('ammostage');client.command('artfov 48');client.command('hud');client.command('artcamera .5 101.2 -4.0 0 4');time.sleep(.8);shot('copper-components')
client.command('hud');client.command('artfov 60');client.command('slot 0');time.sleep(.6);shot('round-held');client.command('slot 1');time.sleep(.6);shot('case-held');client.command('slot 2');time.sleep(.6);shot('projectile-held')
client.command('slot 0');client.command('artfov 70');client.command('reloadassets');time.sleep(2)
print('Native crafting consumed 32 of each part and produced 32 rounds; materials and held models captured')
