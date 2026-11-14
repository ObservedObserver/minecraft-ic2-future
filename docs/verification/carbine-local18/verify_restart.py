"""Read saved inventory before fixtures; verify native reload and sights in a fresh JVM."""
from pathlib import Path
import json,time
import client
H=Path(__file__).resolve().parent;R=client.RUN
for _ in range(600):
 if (R/'ready.json').exists():break
 time.sleep(.2)
else:raise RuntimeError('client not ready')
client.command('focus 1');client.command('slot 0');client.command('caliberstate');actual=json.loads((R/'caliber-state.json').read_text());expected=json.loads((H/'client-results.json').read_text())['saved_state']
assert actual['inventory']==expected['inventory']
client.command('camerastate');camera=json.loads((R/'camera-state.json').read_text());assert camera['bolt_age']==-1 and camera['casings']==0 and camera['smoke']==0
client.command('hold aim 1');time.sleep(.8);client.command('camerastate');aim=json.loads((R/'camera-state.json').read_text());assert aim['optic']=='firearms:red_dot_sight' and not aim['magnified'] and 55<aim['fov']<57
client.command('reloadassets');time.sleep(4);client.command('camerastate');reloaded=json.loads((R/'camera-state.json').read_text());assert reloaded['optic']=='firearms:red_dot_sight' and 55<reloaded['fov']<57
client.command('shot saved-red-dot');client.command('hold aim 0');client.command('save')
(H/'restart-results.json').write_text(json.dumps({'fresh_JVM_inventory_matches':True,'inventory':actual,'no_saved_actions_or_particles':camera,'red_dot_after_restart':aim,'resource_reload_red_dot':reloaded},ensure_ascii=False,indent=2)+'\n')
client.command('quit');print('Fresh JVM saved inventory, red dot and resource reload passed')
