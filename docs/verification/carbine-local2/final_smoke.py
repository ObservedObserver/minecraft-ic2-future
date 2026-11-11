import json,time
from pathlib import Path
import client
HERE=Path(__file__).resolve().parent
for _ in range(120):
    if (client.RUN/'ready.json').exists():break
    time.sleep(.25)
time.sleep(.5)
initial=client.state('server');assert initial['rounds']==14 and initial['magazines']==[30,0] and initial['ammo']==64
client.command('setup');time.sleep(.3);client.command('record empty-reload 70');client.command('reload');time.sleep(3.6)
assert client.state('server')['rounds']==30
client.command('shot hip');client.command('hold aim 1');time.sleep(.6);client.command('shot ads')
client.command('hold fire 1');time.sleep(.5);client.command('hold fire 0');time.sleep(.4)
shot=client.state('server');assert 25<=shot['rounds']<=27
client.command('hold aim 0');client.command('record tactical-reload 58');client.command('reload');time.sleep(3.1)
assert client.state('server')['rounds']==30
client.command('save');time.sleep(.4)
s={'client':client.state(),'server':client.state('server'),'initial':initial,'burst':shot};(HERE/'final-smoke-before.json').write_text(json.dumps(s,indent=2)+'\n')
(client.RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()));print('Final visual JAR smoke passed',s['server'])
