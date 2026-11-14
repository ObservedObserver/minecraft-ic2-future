"""Final packaged JAR: native crafting/workbench input, ADS, shooting and original arms."""
import json,time,shutil
from pathlib import Path
from PIL import Image
import client
H=Path(__file__).resolve().parent;R=client.RUN;results={}
def read(name):return json.loads((R/name).read_text())
def state():
 client.command('camerastate');return read('camera-state.json')
def inventory():
 client.command('caliberstate');return read('caliber-state.json')
def bench():
 client.command('riflebenchstate');return read('rifle-bench.json')
def shot(name):
 client.command('shot '+name);time.sleep(.3);shutil.copy2(R/'screenshots'/(name+'.png'),H/(name+'.png'))
def put(item):
 slots=inventory()['inventory'];i=next(i for i,s in enumerate(slots) if s['item']==item and s['count']>0)
 client.command('shift '+str(32+i if i<9 else 5+i-9));time.sleep(.2)
def gun(s,optic,wear=123):
 assert s['item']=='firearms:service_carbine' and s['optic']==optic and s['rounds']==30 and s['wear']==wear and s['custom_name']=='旧存档卡宾枪',s
client.command('focus 1');client.command('hold aim 0');client.command('right');client.command('view FIRST_PERSON');client.command('camerafixture clear')
client.command('redcraft');time.sleep(.5);shot('native-red-dot-recipe');client.command('crafttake');time.sleep(.4)
items=inventory();client.command('ammocraftstate');assert sum(s['count'] for s in items['inventory'] if s['item']=='firearms:red_dot_sight')==2
assert all(s['count']==0 for s in read('crafting.json'))
results['native_crafting']=items;client.command('close')
client.command('reddotsetup 0');client.command('opticbench');time.sleep(.3)
put('firearms:service_carbine');put('firearms:red_dot_sight');shot('bench-fit-inputs');client.command('workbutton');time.sleep(.2)
b=bench();gun(b[4],'firearms:red_dot_sight');assert b[0]['count']==b[1]['count']==0;results['installed']=b
client.command('shiftoutput');put('firearms:service_carbine');client.command('detachbutton');time.sleep(.2)
b=bench();gun(b[4],'');assert b[1]['item']=='firearms:red_dot_sight' and b[1]['count']==1;results['detached']=b;shot('bench-detach-output')
client.command('shiftoutput');client.command('shift 1');put('firearms:service_carbine');put('firearms:red_dot_sight');client.command('workbutton');time.sleep(.2);gun(bench()[4],'firearms:red_dot_sight')
client.command('shiftoutput');put('firearms:service_carbine');put('firearms:repair_kit');client.command('workbutton');time.sleep(.2)
b=bench();gun(b[4],'firearms:red_dot_sight',0);results['repaired']=b;client.command('shiftoutput');client.command('close')
client.command('camerafixture clear');client.command('reddotsetup 1');client.command('slot 0');client.command('cameratarget .5 101.8 14');client.command('look 0');client.command('hold aim 1');time.sleep(.9)
c=state();assert c['optic']=='firearms:red_dot_sight' and not c['magnified'] and 55<c['fov']<57
results['ads']=c;shot('red-dot-ads')
im=Image.open(H/'red-dot-ads.png').convert('RGB');cx,cy=im.width//2,im.height//2
assert any(im.getpixel((x,y))[0]>240 and 65<im.getpixel((x,y))[1]<100 for x in range(cx-4,cx+4) for y in range(cy-4,cy+4))
for fps in [30,60]:
 client.command('fps '+str(fps));client.command('look 0');client.command('record burst-'+str(fps)+' 40');client.command('hold fire 1');time.sleep(.65);client.command('hold fire 0');time.sleep(2)
 obs=read('burst-'+str(fps)+'-observations.json');sounds=read('burst-'+str(fps)+'-sounds.json')
 assert max(r['camera_state']['casings'] for r in obs)>0 and max(r['camera_state']['smoke'] for r in obs)>0
 assert max(r['camera_state']['recoil'] for r in obs)>.05
 assert all(not r['camera_state']['magnified'] for r in obs)
 assert not any('rifle_' in s['id'] for s in sounds)
 (H/('burst-'+str(fps)+'-observations.json')).write_text(json.dumps(obs)+'\n');(H/('burst-'+str(fps)+'-sounds.json')).write_text(json.dumps(sounds)+'\n')
 row=max(obs,key=lambda r:r['camera_state']['recoil']);shutil.copy2(R/'screenshots'/f'burst-{fps}-{row["tick"]:04d}.png',H/f'red-dot-recoil-{fps}.png')
 results['burst_'+str(fps)]={'frames':len(obs),'sounds':sounds,'after':inventory()}
client.command('reload');time.sleep(2.7);g=inventory()['inventory'][0];assert g['rounds']==30 and g['optic']=='firearms:red_dot_sight';results['native_reload']=g
for hand,skin in [('left','testslim'),('right','testwide')]:
 client.command(hand);client.command('skin '+skin);client.command('sleeves 1 0');client.command('cleararms');time.sleep(.4);state()
 arms=read('arms.json');assert set(arms)=={'LEFT','RIGHT'} and arms['LEFT']['sleeve'] and not arms['RIGHT']['sleeve'];results[hand+'_arms']=arms;shot('red-dot-'+hand)
client.command('skin native');client.command('sleeves 1 1');client.command('right');client.command('hold aim 0');client.command('look 0');shot('red-dot-hip')
client.command('view THIRD_PERSON_BACK');client.command('hold aim 1');time.sleep(.9);shot('red-dot-third-person');results['third_person']=state()
client.command('hold aim 0');client.command('view FIRST_PERSON');client.command('inventory');time.sleep(.2);shot('red-dot-icons');client.command('close')
client.command('reddotsetup 0');client.command('slot 0');client.command('hold aim 1');time.sleep(.8);shot('unmounted-ads');assert state()['optic']==''
client.command('hold aim 0');client.command('riflesetup 5 1');client.command('slot 0');client.command('hold aim 1');time.sleep(.9);c=state();assert c['magnified'] and c['fov']<20;results['four_x_regression']=c;shot('four-x-regression')
client.command('hold aim 0');client.command('reddotsetup 1');client.command('slot 0');client.command('look 0');client.command('save')
(H/'client-results.json').write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n');print('Native crafting, mounting/removal/repair, red dot, 30/60 FPS recoil, native arms and 4x regression passed')
