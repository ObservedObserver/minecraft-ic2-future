"""Actual manual-loading frames with native wide/slim hands and independent sleeves."""
import json,time,shutil
from pathlib import Path
import client
HERE=Path(__file__).resolve().parent
out=[]
for skin,width,hand,sleeves in [('test_wide',4,'right',(0,1)),('test_wide',4,'left',(1,0)),('test_slim',3,'right',(0,1)),('test_slim',3,'left',(1,0))]:
    client.command('hold aim 0');client.command('manualsetup');client.command('skin '+skin);client.command(hand);client.command('sleeves %d %d'%sleeves);client.command('cleararms');client.command('hold aim 1');time.sleep(.7)
    arms=json.loads((client.RUN/'arms.json').read_text());assert set(arms)=={'LEFT','RIGHT'} and all(a['width']==width for a in arms.values()),arms
    assert arms['LEFT']['sleeve']==bool(sleeves[0]) and arms['RIGHT']['sleeve']==bool(sleeves[1]),arms
    name='manual-'+skin+'-'+hand;client.command('shot '+name);time.sleep(.3);shutil.copy2(client.RUN/'screenshots'/f'{name}.png',HERE/f'{name}.png')
    out.append({'skin':skin,'hand':hand,'arms':arms});client.command('hold aim 0')
client.command('skin wide');client.command('right');client.command('sleeves 1 1')
(HERE/'manual-arms-results.json').write_text(json.dumps(out,indent=2)+'\n')
print('Manual loading uses native wide/slim, left/right and independent sleeve models')
