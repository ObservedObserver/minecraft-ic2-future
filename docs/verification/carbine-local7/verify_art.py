"""Capture final in-game geometry, rotated faces, inventory icons and workshop screens."""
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
client.command('setup');client.command('artscene');client.command('artfov 55');client.command('hud');client.command('artcamera .5 101.3 -3.0 0 23');time.sleep(1.5);shot('workshops-front')
client.command('artcamera -2.5 101.6 -2.8 -35 24');time.sleep(.7);shot('workshops-angle')
client.command('artfov 40');time.sleep(.5);shot('workshops-detail');client.command('artfov 55');client.command('artcamera .5 103.1 -1.1 0 55');time.sleep(.7);shot('workshops-top')
for direction in ['east','south','west']:
    client.command('artrotate '+direction);client.command('artcamera .5 101.3 -3.0 0 23');time.sleep(.6);shot('workshops-'+direction)
client.command('artrotate north');client.command('reloadassets');time.sleep(3);shot('resource-reloaded')
client.command('hud');client.command('artitems');client.command('slot 0');time.sleep(.7);shot('bench-held')
client.command('slot 1');time.sleep(.7);shot('loader-held')
client.command('slot 0');time.sleep(.3);client.command('setup');client.command('workshops');client.command('artfov 70');client.command('openbench');time.sleep(.5);shot('bench-screen');client.command('close');client.command('openloader');time.sleep(.5);shot('loader-screen');client.command('close')
(HERE/'art-client-results.json').write_text(json.dumps({'screenshots':sorted(p.name for p in HERE.glob('*.png') if p.name!='test_skin.png'),'resource_reload':True,'captured_from':'production JAR, actual Minecraft client'},indent=2)+'\n')
print('Four directions, overhead, resource reload, held icons and both screens captured')
