from pathlib import Path
import json,time,shutil
from PIL import Image
import client
H=Path(__file__).resolve().parent
results={}
def snapshot():
 client.command('caliberstate');return json.loads((client.RUN/'caliber-state.json').read_text())
def image(name):
 client.command('shot '+name+' now');p=client.RUN/'screenshots'/f'{name}.png'
 for _ in range(100):
  try:
   with Image.open(p) as im:im.load()
   shutil.copy2(p,H/p.name);return
  except (OSError,FileNotFoundError):time.sleep(.1)
 raise RuntimeError('screenshot unfinished')
results['legacy_before_setup']=snapshot()
client.command('caliberresume');client.command('setup');client.command('riflesetup 0 0');client.command('view FIRST_PERSON');client.command('look 0');time.sleep(.7);image('98k-held')
client.command('reload');time.sleep(5.5);after=snapshot();assert after['inventory'][0]['rounds']==5 and after['inventory'][1]['count']==35;results['full_reload']=after
client.command('hold aim 1');client.command('hold fire 1');time.sleep(2);client.command('hold fire 0');client.command('hold aim 0');after=snapshot();assert after['inventory'][0]['rounds']==4 and after['inventory'][0]['wear']==1;results['held_trigger_single_shot']=after
client.command('riflesetup 5 1');client.command('look 0');time.sleep(.7);image('98k-scoped-held');client.command('hold aim 1');time.sleep(1);image('98k-scope-view');client.command('camerastate');results['scoped_camera']=json.loads((client.RUN/'camera-state.json').read_text());assert results['scoped_camera']['fov']<30
client.command('hold fire 1');time.sleep(.25);client.command('hold fire 0');time.sleep(1.5);client.command('hold aim 0')
client.command('view THIRD_PERSON_BACK');client.command('hold aim 1');time.sleep(1);image('98k-shoulder');client.command('camerastate');results['shoulder_camera']=json.loads((client.RUN/'camera-state.json').read_text());assert results['shoulder_camera']['shoulder_active'];client.command('hold aim 0');client.command('view FIRST_PERSON')
results['saved_state']=snapshot();client.command('save');results['played_sounds']=json.loads((client.RUN/'played-sources.json').read_text());assert any(r['id']=='firearms:rifle_shot' for r in results['played_sounds']);assert any(r['id']=='firearms:bolt' for r in results['played_sounds'])
(H/'client-results.json').write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n');(client.RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()));print('Native rifle input, ammo, audio, scope and shoulder checks passed; saved and quit')
