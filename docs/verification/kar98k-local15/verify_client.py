"""Final-JAR presentation, camera collision, native arms and saved inventory checks."""
import json,time,shutil
from pathlib import Path
from PIL import Image
import client
H=Path(__file__).resolve().parent;R=client.RUN;results={}
def read(name):return json.loads((R/name).read_text())
def snapshot():
 client.command('camerastate');return read('camera-state.json')
def image(name):
 client.command('shot '+name);time.sleep(.25);shutil.copy2(R/'screenshots'/(name+'.png'),H/(name+'.png'))
def record(name,fps):
 client.command(f'fps {fps}');client.command(f'record {name} 40');client.command('hold fire 1');time.sleep(.12);client.command('hold fire 0');time.sleep(2.3)
 obs=read(name+'-observations.json');sounds=read(name+'-sounds.json')
 (H/(name+'-observations.json')).write_text(json.dumps(obs)+'\n');(H/(name+'-sounds.json')).write_text(json.dumps(sounds)+'\n')
 return obs,sounds
client.command('focus 1');client.command('slot 0');client.command('right');client.command('hold aim 0');client.command('camerafixture clear');client.command('riflesetup 5 1');client.command('view FIRST_PERSON');client.command('look 0')
for fps in [30,60]:
 client.command('hold aim 1');time.sleep(.8)
 obs,sounds=record('firstperson-'+str(fps),fps)
 events={s['id']:s['tick'] for s in sounds};shot=events['firearms:rifle_shot']
 assert [events['firearms:rifle_'+k]-shot for k in ['unlock','extract','feed','lock']]==[6,12,18,20]
 active=[r for r in obs if 0<=r['camera_state']['bolt_age']<24]
 assert max(r['camera_state']['casings'] for r in active)==1
 assert all(r['camera_state']['casings']==0 for r in active if r['camera_state']['bolt_age']<12)
 results['cycle_'+str(fps)]={'sounds':events,'camera':snapshot()}
 image('scope-dot-'+str(fps));im=Image.open(H/('scope-dot-'+str(fps)+'.png'));cx,cy=im.width//2,im.height//2
 assert sum(im.convert('RGB').getpixel((x,y))==(238,238,238) for x in range(cx-4,cx+4) for y in range(cy-4,cy+4))>=4
 client.command('hold aim 0')
for hand,skin in [('left','testslim'),('right','testwide')]:
 client.command(hand);client.command('skin '+skin);client.command('sleeves 1 0');client.command('cleararms');time.sleep(.3);snapshot()
 arms=read('arms.json');assert set(arms)=={'LEFT','RIGHT'};assert arms['LEFT']['sleeve'] and not arms['RIGHT']['sleeve']
 results[hand+'_native_arms']=arms
client.command('skin native');client.command('sleeves 1 1');client.command('right')
for fixture in ['clear','rear','side','ceiling','narrow']:
 client.command('hold aim 0');client.command('camerafixture '+fixture);client.command('view THIRD_PERSON_BACK');client.command('hold aim 1');time.sleep(.8)
 c=snapshot();assert not c['camera_in_solid'];assert not c['center_intersects_player'] or c['local_avatar_hidden']
 if fixture=='clear':
  assert abs(c['camera_offset'][0]+.9)<.01 and abs(c['camera_offset'][1]-.46)<.01
  assert not c['local_avatar_hidden'];image('shoulder-composition')
 results['camera_'+fixture]=c
client.command('hold aim 0');client.command('camerafixture clear');client.command('view FIRST_PERSON');client.command('hold aim 1');time.sleep(.8);image('carbine-ads-dot')
im=Image.open(H/'carbine-ads-dot.png').convert('RGB');cx,cy=im.width//2,im.height//2
assert sum(im.getpixel((x,y))==(238,238,238) for x in range(cx-4,cx+4) for y in range(cy-4,cy+4))>=4
obs,sounds=record('carbine-smoke',60);assert max(r['camera_state']['smoke'] for r in obs)>0
assert not any('rifle_' in s['id'] for s in sounds)
row=next(r for r in obs if r['camera_state']['smoke']>0);shutil.copy2(R/'screenshots'/f'carbine-smoke-{row["tick"]:04d}.png',H/'smoke-trajectory.png')
client.command('effectburst');client.command('effects');effects=read('effects.json');assert effects['smoke']<=24 and effects['tracers']<=32 and effects['casings']<=96
results['bounded_effects']=effects;time.sleep(3);assert snapshot()['smoke']==0
client.command('hold aim 0');client.command('riflesetup 0 1');client.command('reload');time.sleep(5.3)
client.command('caliberstate');saved=read('caliber-state.json');assert saved['inventory'][0]['rounds']==5 and saved['inventory'][1]['count']==35
results['saved_state']=saved;client.command('save');(H/'client-results.json').write_text(json.dumps(results,indent=2)+'\n');client.command('quit')
print('Final client camera, dot, cycles, smoke, native arms and save checks passed')
