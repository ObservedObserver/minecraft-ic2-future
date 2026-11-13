"""Compare all saved inventory and workshop fields before any post-restart mutation."""
from pathlib import Path
import json,time
import client
HERE=Path(__file__).resolve().parent
for _ in range(1000):
 if (client.RUN/'ready.json').exists():break
 time.sleep(.1)
else:raise TimeoutError('fresh client ready')
client.command('caliberstate');actual=json.loads((client.RUN/'caliber-state.json').read_text());saved=json.loads((HERE/'client-results.json').read_text())['saved_state']
assert saved==actual,(saved,actual)
client.command('camerastate');camera=json.loads((client.RUN/'camera-state.json').read_text());assert camera['shoulder_blend']==0 and not camera['shoulder_active'],camera
(HERE/'restart-results.json').write_text(json.dumps({'saved_inventory_and_workshop':actual,'camera':camera,'verified':'fresh JVM preserves upgraded named gun, all ammunition parts, magazines and loader inventory'},ensure_ascii=False,indent=2)+'\n')
(client.RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()))
print('Fresh JVM retained the complete upgraded inventory and workshop; normal quit requested')
