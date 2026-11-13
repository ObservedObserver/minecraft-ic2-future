"""Repeat only the corrected nonempty-magazine save fixture."""
import client,json,time
from pathlib import Path
HERE=Path(__file__).resolve().parent
for _ in range(260):
 if (client.RUN/'ready.json').exists():break
 time.sleep(.25)
else:raise TimeoutError('client ready')
client.command('hold aim 0');client.command('close');client.command('setup');client.command('manualsetup');client.command('slot 0');time.sleep(.5)
assert client.state()['rounds']==0
client.command('hold aim 1');time.sleep(2);client.command('hold aim 0');time.sleep(.4)
state=client.state('server');assert state['rounds']>0 and state['ammo']+state['rounds']==64,state
client.command('save');time.sleep(.4)
results=json.loads((HERE/'client-results.json').read_text());results['saved_player']=client.state('server');results['save_fixture_selected_magazine_slot']=True
(HERE/'client-results.json').write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n')
(client.RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()))
print('Native loading saved a nonempty magazine with conserved ammunition')
