"""Native R reload and mouse fire/aim with the complete production mod set."""
import json,time
from pathlib import Path
import client
here=Path(__file__).resolve().parent
client.command('close');client.command('setup');time.sleep(.4)
client.command('reload');time.sleep(3.4)
loaded=client.state('server');assert loaded['rounds']==30 and loaded['inserted'],loaded
client.command('hold aim 1');client.command('hold fire 1');time.sleep(.65);client.command('hold fire 0');client.command('hold aim 0');time.sleep(.3)
fired=client.state('server');assert 0<fired['rounds']<30 and fired['wear']==30-fired['rounds'],fired
assert fired['health']<100,fired
client.command('shot firing');time.sleep(.4)
import shutil
shutil.copy2(client.RUN/'screenshots/firing.png',here/'firing.png')
(here/'shooting.json').write_text(json.dumps({'loaded':loaded,'fired':fired,'native_R_and_mouse':True},indent=2)+'\n')
print('Native R reload and aimed firing damaged target and consumed ammunition/durability.')
