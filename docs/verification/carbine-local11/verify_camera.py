"""Production-client shoulder-camera validation; probe only observes/dispatches native input.

Run after client.py start. Set CAMERA_SHADERS=1 after prepare_shader.py for a
second rendering pass with the already-local Complementary shader pack.
"""
from pathlib import Path
import json,math,os,shutil,time
from PIL import Image
import client
HERE=Path(__file__).resolve().parent
class CheckpointResults(dict):
 def __setitem__(self,key,value):
  super().__setitem__(key,value)
  temporary=HERE/'camera-partial-results.json.tmp'
  temporary.write_text(json.dumps(self,ensure_ascii=False,indent=2)+'\n')
  temporary.replace(HERE/'camera-partial-results.json')
results=CheckpointResults()
def wait(fn,seconds=90):
 end=time.monotonic()+seconds
 while time.monotonic()<end:
  try:
   value=fn()
   if value:return value
  except (FileNotFoundError,json.JSONDecodeError):pass
  time.sleep(.1)
 raise TimeoutError('camera client observation')
def state():
 client.command('camerastate');return json.loads((client.RUN/'camera-state.json').read_text())
def shot(name):
 p=client.RUN/'screenshots'/f'{name}.png';p.unlink(missing_ok=True);(HERE/p.name).unlink(missing_ok=True)
 client.command('shot '+name);deadline=time.monotonic()+30
 while True:
  try:
   with Image.open(p) as picture:picture.load();im=picture.convert('RGB')
   break
  except OSError:
   if time.monotonic()>=deadline:raise
   time.sleep(.1)
 shutil.copy2(p,HERE/p.name);x,y=im.width//2,im.height//2
 return {'size':list(im.size),'center_rgb':list(im.getpixel((x,y))),'center_patch':[[list(im.getpixel((x+dx,y+dy))) for dx in range(-4,5)] for dy in range(-4,5)]}
def frame_record(name,seconds):
 (client.RUN/f'{name}-frames.json').unlink(missing_ok=True);client.command(f'camerarecord {name} {seconds}')
def finish_record(name):
 p=client.RUN/f'{name}-frames.json';wait(p.exists,12);rows=json.loads(p.read_text());shutil.copy2(p,HERE/p.name)
 assert len(rows)>10 and all(math.isfinite(v) for r in rows for v in r['camera']),name
 return rows
def fixture(name):
 client.command('hold aim 0');client.command('hold fire 0');client.command('close');client.command('camerafixture '+name);client.command('slot 0');client.command('look 0');time.sleep(.45)
def aim_point(x,y,z):
 # Iteration accounts for the shoulder camera moving when body yaw changes.
 for _ in range(4):client.command(f'aimat {x} {y} {z}');time.sleep(.12)
 time.sleep(.3)
def fire_once_or_short_burst():
 before=client.state('server');client.command('hold fire 1');time.sleep(.06);client.command('hold fire 0');time.sleep(.5);after=client.state('server')
 assert 1<=before['rounds']-after['rounds']<=3,(before,after)
 return before,after
wait(lambda:(client.RUN/'ready.json').exists())
# Strictly before any setup: verify the saved local10 magazine and spare rounds.
saved=json.loads((HERE/'baseline-saved-state.json').read_text())['saved_player'];actual=client.state('server')
for key in ['rounds','ammo','magazines','wear','inserted']:assert actual[key]==saved[key],(key,actual,saved)
results['local10_saved_inventory_preserved']=actual
client.command('view FIRST_PERSON');client.command('skin wide');fixture('open')
client.command('f5');time.sleep(.7);baseline=state();assert baseline['pov']=='THIRD_PERSON_BACK',baseline
results['rear_hip']=baseline
for fps in [60,30]:
 client.command('fps '+str(fps));client.command('hold aim 0');time.sleep(.8)
 name=f'aim-{fps}fps';frame_record(name,2.2);client.command('hold aim 1');rows=finish_record(name);final=state()
 assert final['shoulder_active'] and final['shoulder_blend']>.95,final
 assert abs(final['camera_offset'][0])>.2 and not final['camera_in_solid'],final
 assert not final['center_intersects_player'],final
 assert final['camera_distance']<baseline['camera_distance'],(baseline,final)
 results[name]={'final':final,'frame_count':len(rows),'center_pixels':shot(name)}
 name=f'release-{fps}fps';frame_record(name,1.5);client.command('hold aim 0');rows=finish_record(name);final=state()
 assert final['shoulder_blend']<.05,final
 results[name]={'final':final,'frame_count':len(rows)}
client.command('fps 60')
# Rear/side/ceiling collision, including a confined room.
for kind in ['rear','rear-mid','rear-mid2','rear-edge','side','ceiling','narrow']:
 fixture(kind);client.command('view THIRD_PERSON_BACK');client.command('hold aim 1')
 if kind=='ceiling':client.command('look 35')
 time.sleep(.8);value=state();assert not value['camera_in_solid'],value
 if kind.startswith('rear-'):assert not value['center_intersects_player'] or value['local_avatar_hidden'],value
 results['collision-'+kind]={'state':value,'pixels':shot('collision-'+kind)}
# Near targets at two aim heights. Cow is not headshot-whitelisted; check aim, not multiplier.
for label,y in [('body',101.55),('head',102.18)]:
 fixture('near');client.command('view THIRD_PERSON_BACK');client.command('hold aim 1');time.sleep(.8);aim_point(.5,y,3)
 value=state();assert 'cow' in value['center_ray_entity'],value
 before,after=fire_once_or_short_burst();assert after['health']<before['health'],(value,before,after)
 results['near-'+label]={'aim':value,'before':before,'after':after,'pixels':shot('near-'+label)}
# Full obstruction and a corner where camera may see more than the player's eye.
for kind in ['blocked','corner']:
 fixture(kind);client.command('view THIRD_PERSON_BACK');client.command('hold aim 1');time.sleep(.8)
 if kind=='corner':aim_point(-.8,101.7,6)
 else:aim_point(.5,101.7,8)
 value=state();before,after=fire_once_or_short_burst();assert after['health']==before['health'],(value,before,after)
 results[kind]={'aim':value,'before':before,'after':after,'pixels':shot('target-'+kind)}
# Native perspective cycle, menu/item/mode/passenger invalidation.
fixture('open');client.command('view THIRD_PERSON_BACK');client.command('hold aim 1');time.sleep(.8)
for label,commands in [
 ('front',['f5']),('first',['f5']),
 ('menu',['view THIRD_PERSON_BACK','menu']),
 ('other-item',['close','slot 5']),
 ('spectator',['slot 0','cameramode SPECTATOR']),
 ('passenger',['cameramode SURVIVAL','cameramount 1'])]:
 for command in commands:client.command(command)
 time.sleep(.6);value=state();assert not value['shoulder_active'] and value['shoulder_blend']<.01,value
 results['reset-'+label]=value
client.command('cameramount 0');client.command('hold aim 0');client.command('close')
fixture('open');client.command('view THIRD_PERSON_BACK');client.command('left');client.command('skin slim');client.command('hold aim 1');time.sleep(.8)
value=state();assert value['shoulder_active'] and not value['camera_in_solid'];results['left-slim']={'state':value,'pixels':shot('left-slim')}
client.command('right');client.command('skin wide');client.command('hold aim 0')
if os.environ.get('CAMERA_SHADERS')=='1':
 client.command('shader 1',60);time.sleep(5);client.command('hold aim 1');time.sleep(.8);value=state();assert value['shoulder_active'] and not value['camera_in_solid']
 results['shader']={'state':value,'pixels':shot('shader-aim')};client.command('shader 0',60);time.sleep(4);client.command('hold aim 0')
# First-person shots and native R reload; then held shoulder aim during reload.
for label,pov in [('first-person','FIRST_PERSON'),('rear','THIRD_PERSON_BACK')]:
 fixture('open');client.command('view '+pov);client.command('hold aim 1');time.sleep(.8)
 first_before,first_after=fire_once_or_short_burst();second_before,second_after=fire_once_or_short_burst()
 assert second_after['rounds']<=28 and second_after['rounds']>0,second_after
 start=state();name='reload-'+label;frame_record(name,4);client.command('reload');time.sleep(.65);during=state()
 assert during['reloadStart']>=0 and during['shoulder_blend']<.05,during
 if pov=='FIRST_PERSON':assert not during['shoulder_active'] and not start['shoulder_active'],(start,during)
 rows=finish_record(name);after=client.state('server');end=state()
 assert after['rounds']==30 and end['reloadStart']<0,(after,end)
 assert after['rounds']+sum(after['magazines'])==second_after['rounds']+sum(second_after['magazines']),(second_after,after)
 if pov=='THIRD_PERSON_BACK':assert start['shoulder_blend']>.95 and end['shoulder_blend']>.95,(start,end)
 results[name]={'first_before':first_before,'first_after':first_after,'second_after':second_after,'start':start,'during':during,'after':after,'end':end,'frames':len(rows),'pixels':shot(name)}
 client.command('hold aim 0')
# End with a known native-loaded magazine for a subsequent fresh-JVM check.
client.command('view FIRST_PERSON');fixture('open');client.command('manualsetup');client.command('slot 0');time.sleep(.4);client.command('hold aim 1');time.sleep(2);client.command('hold aim 0');time.sleep(.4)
client.command('save');time.sleep(.4);results['saved_player']=client.state('server')
assert results['saved_player']['rounds']>0 and results['saved_player']['rounds']+results['saved_player']['ammo']==64
(HERE/'camera-results.json').write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n')
(client.RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()))
print('Rear shoulder aim, camera collision, near hits/obstruction, native POV/input resets and old-save preservation passed')
