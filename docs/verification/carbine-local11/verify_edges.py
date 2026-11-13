"""After verify_restart.py, observe compressed walls and shooting at both pitch limits.

This uses the already-running fresh JVM and leaves it open for normal quit.
Existing main-run evidence is preserved; edge-results.json identifies replacements.
"""
from pathlib import Path
import json,math,shutil,time
from PIL import Image
import client

HERE=Path(__file__).resolve().parent
assert (HERE/'restart-results.json').exists(),'Run the fresh-JVM inventory verification first'
results={'replaces_main_samples':['collision-rear-mid2','collision-rear-edge']}
def checkpoint():
 temporary=HERE/'edge-partial-results.json.tmp';temporary.write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n');temporary.replace(HERE/'edge-partial-results.json')
def snapshot():
 client.command('camerastate');return json.loads((client.RUN/'camera-state.json').read_text())
def fixture(name):
 client.command('hold aim 0');client.command('hold fire 0');client.command('close');client.command('camerafixture '+name);client.command('slot 0');client.command('look 0');client.command('view THIRD_PERSON_BACK');time.sleep(.5)
def screenshot(name):
 path=client.RUN/'screenshots'/f'{name}.png';path.unlink(missing_ok=True);(HERE/path.name).unlink(missing_ok=True);client.command('shot '+name)
 deadline=time.monotonic()+30
 while True:
  try:
   with Image.open(path) as im:im.load();rgb=im.convert('RGB')
   break
  except OSError:
   if time.monotonic()>=deadline:raise
   time.sleep(.1)
 shutil.copy2(path,HERE/path.name);x,y=rgb.width//2,rgb.height//2
 return {'file':path.name,'size':list(rgb.size),'center_rgb':list(rgb.getpixel((x,y)))}
def finish_frames(name):
 path=client.RUN/f'{name}-frames.json';deadline=time.monotonic()+15
 while not path.exists():
  if (client.RUN/'error.json').exists():raise RuntimeError((client.RUN/'error.json').read_text())
  if time.monotonic()>=deadline:raise TimeoutError(name)
  time.sleep(.1)
 rows=json.loads(path.read_text());shutil.copy2(path,HERE/path.name);assert len(rows)>10,(name,len(rows));return rows
def forward_pitch(row):
 x,y,z=row['forward'];return -math.degrees(math.atan2(y,math.hypot(x,z)))

client.command('fps 60')
for name in ['rear-mid2','rear-edge']:
 fixture(name);client.command('hold aim 1');time.sleep(.8);value=snapshot()
 assert value['shoulder_active'] and value['shoulder_blend']>.95,value
 assert .7<value['camera_distance']<1.6 and not value['camera_in_solid'],value
 assert value['local_avatar_hidden'] or not value['center_intersects_player'],value
 results['collision-'+name]={'state':value,'pixels':screenshot('edge-'+name)};checkpoint()

for label,pitch in [('upper',-90),('lower',90)]:
 fixture('open');client.command('hold aim 1');client.command('look '+str(pitch));time.sleep(.8)
 before=client.state('server');initial=snapshot();name='edge-pitch-'+label
 assert abs(initial['shoulder_pitch']-pitch)<.1 and abs(forward_pitch(initial)-pitch)<.1,initial
 (client.RUN/f'{name}-frames.json').unlink(missing_ok=True);client.command('camerarecord '+name+' 2.0')
 client.command('hold fire 1');time.sleep(1.05);client.command('hold fire 0');rows=finish_frames(name);time.sleep(.3)
 after=client.state('server');final=snapshot();spent=before['rounds']-after['rounds']
 assert 1<=spent<=20 and after['tick']-before['tick']>=20,(before,after)
 assert after['wear']-before['wear']==spent,(before,after)
 assert final.get('received_shots',0)-initial.get('received_shots',0)>=1,(initial,final)
 measured=[]
 for row in rows:
  assert row['shoulder_active'] and row['shoulder_blend']>.95,row
  assert all(math.isfinite(v) for key in ['camera','eye','forward'] for v in row[key]),row
  assert math.isfinite(row['shoulder_pitch']) and -90<=row['shoulder_pitch']<=90,row
  actual=forward_pitch(row);delta=abs(actual-row['shoulder_pitch'])
  assert -90<=actual<=90 and .99<sum(v*v for v in row['forward'])<1.01,row
  # Rendered camera interpolates the current input; one tick of recoil may separate them.
  assert delta<2.1,(actual,row['shoulder_pitch'],row)
  measured.append({'frame':row['frame'],'elapsed_ms':row['elapsed_ms'],'rendered_forward_pitch':actual,'shot_intent_pitch':row['shoulder_pitch'],'difference_degrees':delta})
 results['pitch-'+label]={'requested_pitch':pitch,'before':before,'after':after,'accepted_shots':spent,'initial':initial,'final':final,'frame_count':len(rows),'max_render_intent_difference_degrees':max(v['difference_degrees'] for v in measured),'pitch_observations':measured,'pixels':screenshot(name)};checkpoint()

client.command('hold fire 0');client.command('hold aim 0');client.command('view FIRST_PERSON')
(HERE/'edge-results.json').write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n')
print('Compressed rear camera and both pitch-limit shooting observations passed; client remains open')
