"""Create and normally save the legacy fixture in the released local11 client."""
from pathlib import Path
import json,time
import client
HERE=Path(__file__).resolve().parent
assert client.PHASE=='before'
for _ in range(1000):
 if (client.RUN/'ready.json').exists():break
 time.sleep(.1)
else:raise TimeoutError('old client startup')
client.command('hold fire 0');client.command('hold aim 0');client.command('close');client.command('caliberfixture');time.sleep(.3)
client.command('caliberstate');actual=json.loads((client.RUN/'caliber-state.json').read_text())
assert actual['frozen'] and actual['loader_progress']==5
inv=actual['inventory'];assert inv[0]['rounds']==7 and inv[0]['wear']==123 and inv[0]['inserted'] and inv[0]['custom_name']=='旧存档卡宾枪'
assert inv[1]['rounds']==9 and inv[1]['custom_name']=='旧半匣' and inv[2]['rounds']==30
assert [inv[i]['count'] for i in [3,4,5,6]]==[17,19,11,13]
assert actual['loader'][0]['count']==25 and actual['loader'][1]['rounds']==7
(HERE/'baseline-saved-state.json').write_text(json.dumps(actual,ensure_ascii=False,indent=2)+'\n')
client.command('save');(client.RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()))
print('Released local11 saved all old ammunition parts, named used gun/magazine and a loader halfway through its cycle')
