from pathlib import Path
import json,time
import client
H=Path(__file__).resolve().parent
for _ in range(450):
 if (client.RUN/'ready.json').exists():break
 time.sleep(.1)
else:raise RuntimeError('client not ready')
def snap():
 client.command('caliberstate');return json.loads((client.RUN/'caliber-state.json').read_text())
def bench():
 client.command('riflebenchstate');return json.loads((client.RUN/'rifle-bench.json').read_text())
saved=json.loads((H/'client-results.json').read_text())['saved_state'];actual=snap();assert saved['inventory']==actual['inventory'];results={'fresh_JVM_inventory':actual}
client.command('riflecraft');time.sleep(.3);client.command('crafttake');time.sleep(.3);client.command('ammocraftstate');grid=json.loads((client.RUN/'crafting.json').read_text());assert all(row['count']==0 for row in grid);client.command('close');after=snap();assert sum(s['count'] for s in after['inventory'] if s['item']=='firearms:round_792x57')==42;results['native_craft']=after
client.command('riflebench scope');client.command('workbutton');time.sleep(.3);b=bench();assert b[4]['optic']=='firearms:scope_4x' and b[4]['rounds']==4 and b[4]['wear']==1 and b[1]['count']==0;results['native_scope_install']=b
client.command('riflebenchdetach');client.command('detachbutton');time.sleep(.3);b=bench();assert b[4]['optic']=='' and b[1]['item']=='firearms:scope_4x' and b[1]['count']==1;results['native_scope_detach']=b
client.command('close');client.command('riflebench assemble');client.command('workbutton');time.sleep(.3);b=bench();assert b[4]['item']=='firearms:kar98k' and b[4]['rounds']==0 and all(s['count']==0 for s in b[:4]);results['native_assembly']=b
client.command('close');client.command('save');(H/'restart-results.json').write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n');(client.RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()));print('Fresh JVM, native recipe and workbench scope install/detach/assembly passed')
