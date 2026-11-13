"""Compare an actual fresh JVM against the survival run's normal saved state."""
import json,time
from pathlib import Path
import client
HERE=Path(__file__).resolve().parent
for _ in range(240):
    if (client.RUN/'ready.json').exists():break
    time.sleep(.25)
else:raise TimeoutError('fresh client ready')
client.command('workshopstate');time.sleep(.4)
saved=json.loads((HERE/'survival-client-results.json').read_text())
workshops=json.loads((client.RUN/'workshops.json').read_text());player=client.state('server');client.command('partsstate');parts=json.loads((client.RUN/'parts-stock.json').read_text());assert parts==saved['saved_parts'],parts
assert workshops==saved['saved_workshops'],(workshops,saved['saved_workshops'])
for field in ['ammo','rounds','magazines','inserted','wear']:
    assert player[field]==saved['saved_player'][field],(field,player,saved['saved_player'])
(HERE/'restart-results.json').write_text(json.dumps({'parts':parts,'workshops':workshops,'player':player,'verified':'fresh JVM after normal save and exit'},ensure_ascii=False,indent=2)+'\n')
print('Fresh JVM preserved gun wear/ammunition, repaired name/components and all workshop/hopper inventories')
