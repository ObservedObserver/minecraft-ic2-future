"""Native keyboard actions against the production JAR; never writes gameplay internals."""
import json,time
from pathlib import Path
import client
HERE=Path(__file__).resolve().parent
results=[]
def snap(name):
    time.sleep(.3);state={'client':client.state(),'server':client.state('server')};results.append({'name':name,**state});(HERE/'native-client-results.json').write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n');return state
for _ in range(120):
    try:
        if client.state()['screen']=='':break
    except (FileNotFoundError,ValueError):pass
    time.sleep(.25)
client.command('hold fire 0');client.command('hold aim 0');client.command('setup');time.sleep(.4)
client.command('record empty-reload 70');client.command('reload');time.sleep(3.6)
s=snap('empty_reload');assert s['server']['rounds']==30 and s['server']['magazines']==[30,0]
client.command('shot hip')
client.command('hold aim 1');time.sleep(.6);client.command('shot ads');client.command('record aimed-burst 65')
client.command('hold fire 1');time.sleep(1.05);client.command('hold fire 0');time.sleep(2.3)
s=snap('aimed_burst');assert 20<=s['server']['rounds']<=24 and s['client']['rounds']==s['server']['rounds'] and s['server']['health']<100
client.command('hold aim 0');client.command('look 0');client.command('record tactical-reload 58');client.command('reload');time.sleep(3)
s=snap('tactical_reload');assert s['server']['rounds']==30 and 20<=s['server']['magazines'][0]<=24
client.command('hold fire 1');time.sleep(.55);client.command('hold fire 0');time.sleep(.3)
s=snap('short_burst');before=s['server']['rounds']
# A fuller magazine is required: reset a fresh fixture and fire a few rounds, then interrupt.
client.command('setup');time.sleep(.3);client.command('reload');time.sleep(3.1);client.command('hold fire 1');time.sleep(.55);client.command('hold fire 0');time.sleep(.3)
before=client.state('server')['rounds'];client.command('reload');time.sleep(1.65);client.command('slot 3');time.sleep(.3);client.command('slot 0');time.sleep(1)
s=snap('cancel_after_insertion');assert s['server']['rounds']==before and s['server']['magazines']==[30,0]
client.command('left');client.command('shot left-hip');client.command('hold aim 1');time.sleep(.6);client.command('shot left-ads');client.command('hold aim 0');client.command('right')
client.command('hold fire 1');time.sleep(.35);client.command('menu');time.sleep(.4);menu=client.state()['rounds'];client.command('close');time.sleep(.6)
s=snap('menu_no_resume');assert s['server']['rounds']==menu
client.command('hold fire 0');client.command('look 0');client.command('hold aim 1');client.command('delay 8');time.sleep(.5)
before=client.state('server')['rounds'];client.command('record delayed-feedback 60');client.command('hold fire 1');time.sleep(.5);client.command('hold fire 0');time.sleep(2.7)
s=snap('delayed_feedback');assert before-6<=s['server']['rounds']<=before-3 and s['client']['rounds']==s['server']['rounds']
client.command('delay 0');client.command('hold aim 0');client.command('record walk 30');client.command('hold move 1');time.sleep(.75);client.command('hold move 0');time.sleep(.9)
client.command('fps 30');client.command('record fps30 40');client.command('hold fire 1');time.sleep(.45);client.command('hold fire 0');time.sleep(1.7)
snap('fps30_burst');client.command('fps 60');client.command('save');s=snap('before_restart')
(HERE/'native-client-results.json').write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n')
client.command('shot final-hip');(client.RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()));print('Native client checks passed; saved inventory',s['server'])
