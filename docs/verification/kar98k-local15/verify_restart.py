from pathlib import Path
import json,time
import client
H=Path(__file__).resolve().parent;R=client.RUN
for _ in range(1000):
 if (R/'ready.json').exists():break
 time.sleep(.1)
else:raise RuntimeError('client not ready')
client.command('focus 1');client.command('caliberstate');actual=json.loads((R/'caliber-state.json').read_text());expected=json.loads((H/'client-results.json').read_text())['saved_state']
assert actual['inventory']==expected['inventory']
client.command('camerastate');camera=json.loads((R/'camera-state.json').read_text());assert camera['bolt_age']==-1 and camera['casings']==0 and camera['smoke']==0
client.command('hold aim 1');time.sleep(.8);client.command('camerastate');scoped=json.loads((R/'camera-state.json').read_text());assert scoped['fov']<20
client.command('reloadassets');time.sleep(3);client.command('camerastate');reloaded=json.loads((R/'camera-state.json').read_text());assert reloaded['fov']<20
client.command('hold aim 0');client.command('save')
(H/'restart-results.json').write_text(json.dumps({'fresh_JVM_inventory_matches':True,'inventory':actual,'no_saved_bolt_or_particles':camera,'scope_after_restart':scoped,'resource_reload_scope':reloaded},ensure_ascii=False,indent=2)+'\n')
(R/'request.txt').write_text('quit '+str(time.monotonic_ns()));print('Fresh JVM saved inventory, cleared cosmetics, scope and resource reload passed')
