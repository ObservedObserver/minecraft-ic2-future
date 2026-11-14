"""Inspect the low-opacity trail against a near wall from the shoulder camera."""
import time,json,shutil,os
from pathlib import Path
import client
H=Path(__file__).resolve().parent;R=client.RUN
for _ in range(200):
 if (R/'ready.json').exists():break
 time.sleep(.5)
else:raise TimeoutError('client start')
client.command('focus 1');client.command('slot 0');client.command('camerafixture blocked');client.command('view THIRD_PERSON_BACK');client.command('hold aim 1');time.sleep(1)
client.command('record smoke-wall 28');client.command('hold fire 1');time.sleep(.07);client.command('hold fire 0');time.sleep(1.8)
rows=json.loads((R/'smoke-wall-observations.json').read_text());active=[r for r in rows if r['camera_state']['smoke']>0]
assert active
(H/'smoke-wall-observations.json').write_text(json.dumps(rows)+'\n')
for r in active[1:5]:shutil.copy2(R/'screenshots'/f'smoke-wall-{r["tick"]:04d}.png',H/f'smoke-wall-{r["tick"]:04d}.png')
client.command('hold aim 0')
if not os.environ.get('SMOKE_KEEP_OPEN'):client.command('quit')
print('Wall trail visual sequence captured')
