"""Inspect the compact reflex sight through native aim/fire/reload input."""
import json,time,shutil
from pathlib import Path
from PIL import Image
import client
H=Path(__file__).resolve().parent;R=client.RUN;results={};c=client.command
read=lambda n:json.loads((R/n).read_text())
def state():c('camerastate');return read('camera-state.json')
def inventory():c('caliberstate');return read('caliber-state.json')
def shot(name):
 c('shot '+name);time.sleep(.2);shutil.copy2(R/'screenshots'/(name+'.png'),H/(name+'.png'))
assert 'firearms-neoforge-26.3.0-local.20.jar' in {r['file'] for r in json.loads((H/'after-client-mods.json').read_text())}
c('focus 1');c('hold aim 0');c('right');c('skin native');c('sleeves 1 1');c('view FIRST_PERSON');c('camerafixture clear');c('artfov 70');c('resize 1280 800')
for optic in [0,1]:
 name='reflex' if optic else 'irons';c('reddotsetup '+str(optic));c('slot 0');c('cameratarget .5 101.8 14');c('look 0')
 for fps in [30,60]:
  c('fps '+str(fps));c('hold aim 0');time.sleep(.6);key=name+'-transition-'+str(fps)
  c('record '+key+' 30');c('hold aim 1');time.sleep(.7);shot(name+'-ads-'+str(fps));c('hold aim 0');time.sleep(1.3)
  obs=read(key+'-observations.json');values=[r['camera_state']['aim'] for r in obs]
  assert min(values)<.1 and max(values)>.98 and any(.1<v<.9 for v in values),values
  (H/(key+'.json')).write_text(json.dumps(obs)+'\n');results[key]={'samples':len(obs),'min':min(values),'max':max(values)}
 c('hold aim 1');time.sleep(.6);results[name+'_ads']=state()
 for width,height,fov in [(1280,720,70),(1024,768,90),(1280,800,110)]:
  c(f'resize {width} {height}');c('artfov '+str(fov));time.sleep(.5);shot(f'{name}-{width}x{height}-fov{fov}')
 c('resize 1280 800');c('artfov 70');c('hold aim 0');time.sleep(.6);shot(name+'-hip')
c('reddotsetup 1');c('slot 0');c('hold aim 1');time.sleep(.7)
for fps in [30,60]:
 c('fps '+str(fps));c('look 0');key='burst-'+str(fps);c('record '+key+' 40');c('hold fire 1');time.sleep(.65);c('hold fire 0');time.sleep(2)
 obs=read(key+'-observations.json');sounds=read(key+'-sounds.json')
 assert max(r['camera_state']['casings'] for r in obs)>0 and max(r['camera_state']['smoke'] for r in obs)>0
 assert max(r['camera_state']['recoil'] for r in obs)>.05
 (H/(key+'-observations.json')).write_text(json.dumps(obs)+'\n');(H/(key+'-sounds.json')).write_text(json.dumps(sounds)+'\n')
 row=max(obs,key=lambda r:r['camera_state']['recoil']);shutil.copy2(R/'screenshots'/f'{key}-{row["tick"]:04d}.png',H/f'reflex-recoil-{fps}.png');results[key]=inventory()
c('record aimed-reload 65');c('reload');time.sleep(3.4);g=inventory()['inventory'][0];assert g['rounds']==30 and g['optic']=='firearms:red_dot_sight';results['reload']=g
obs=read('aimed-reload-observations.json');assert min(r['camera_state']['aim'] for r in obs)<.1 and obs[-1]['camera_state']['aim']>.97
(H/'aimed-reload.json').write_text(json.dumps(obs)+'\n')
for hand,skin in [('left','testslim'),('right','testwide')]:
 c(hand);c('skin '+skin);c('sleeves 1 0');c('cleararms');time.sleep(.5);state();arms=read('arms.json');assert set(arms)=={'LEFT','RIGHT'} and arms['LEFT']['sleeve'] and not arms['RIGHT']['sleeve'];results[hand+'_arms']=arms;shot('reflex-'+hand)
c('skin native');c('sleeves 1 1');c('right');c('hold aim 0');c('inventory');time.sleep(.3);shot('reflex-icons');c('close');c('view THIRD_PERSON_BACK');c('hold aim 1');time.sleep(.7);shot('third-person');c('hold aim 0');c('view FIRST_PERSON')
c('riflesetup 5 1');c('slot 0');c('hold aim 1');time.sleep(.9);s=state();assert s['magnified'] and s['fov']<20;results['four_x_regression']=s;shot('four-x-regression')
c('hold aim 0');c('reddotsetup 1');c('slot 0');c('hold aim 1');time.sleep(.8);c('hold fire 1');time.sleep(.24);c('hold fire 0');c('hold aim 0');time.sleep(1);results['saved_state']=inventory();assert results['saved_state']['inventory'][0]['rounds']<30;c('save')
(H/'client-results.json').write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n');c('quit');print('Compact reflex geometry, 30/60 FPS, three aspect/FOV pairs, recoil/reload, native arms, icons, 4x and save passed')
