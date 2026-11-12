"""Actual input, gun motion and reload captures using the isolated production client."""
from pathlib import Path
import json,time,shutil
import client
HERE=Path(__file__).resolve().parent
results=[]
def wait(fn,seconds=20):
 end=time.monotonic()+seconds
 while time.monotonic()<end:
  try:
   v=fn()
   if v:return v
  except (FileNotFoundError,json.JSONDecodeError):pass
  time.sleep(.05)
 raise TimeoutError('observation')
def record(name,ticks):
 for suffix in ['observations','sounds']:(client.RUN/f'{name}-{suffix}.json').unlink(missing_ok=True)
 client.command(f'record {name} {ticks}')
def finish(name):
 wait(lambda:(client.RUN/f'{name}-observations.json').exists())
 for suffix in ['observations','sounds']:shutil.copy2(client.RUN/f'{name}-{suffix}.json',HERE/f'{name}-{suffix}.json')
 return json.loads((HERE/f'{name}-observations.json').read_text())
def sources():return json.loads((client.RUN/'played-sources.json').read_text())
wait(lambda:(client.RUN/'ready.json').exists(),60)
client.command('setup');client.command('skin wide');record('empty-reload',70);client.command('reload');finish('empty-reload')
assert client.state('server')['rounds']==30
for fps,aim in [(60,False),(30,True)]:
 client.command('fps '+str(fps));client.command('hold aim '+str(int(aim)));time.sleep(.6)
 start=client.state()['rounds'];before=len(sources());name='aim-burst-30fps' if aim else 'hip-burst-60fps'
 record(name,65);client.command('hold fire 1');time.sleep(.9);client.command('hold fire 0');rows=finish(name);time.sleep(.3)
 end=client.state()['rounds'];played=sources()[before:];shots=[x for x in played if x['id']=='firearms:carbine_shot']
 assert 4<=start-end<=8,(start,end)
 assert len(shots)==start-end,(len(shots),start,end)
 assert not any(x['id']=='firearms:carbine_distant' for x in played)
 assert abs(rows[-1]['camera'])<.001 and abs(rows[-1]['recoil'])<.001,rows[-1]
 results.append({'name':name,'fired':start-end,'local_sound_sources':len(shots),'peak_recoil':max(r['recoil'] for r in rows),'peak_camera':max(r['camera'] for r in rows),'settled':rows[-1]})
client.command('hold aim 0');client.command('fps 60');time.sleep(.4)
old=client.state()['rounds'];record('tactical-reload',55);client.command('reload');finish('tactical-reload');assert client.state('server')['rounds']==30 and old in client.state('server')['magazines']
# Native left-handed/slim empty reload exercises the mirrored contact path and handle reach.
client.command('setup');client.command('skin slim');client.command('left');record('left-empty-reload',70);client.command('reload');finish('left-empty-reload');assert client.state()['rounds']==30
client.command('right');client.command('skin wide');client.command('hold aim 1');time.sleep(.7);client.command('shot aim-settled');client.command('hold aim 0')
# Held input cannot resume firing through the pause menu until released.
client.command('hold fire 1');time.sleep(.25);client.command('menu');time.sleep(.4);client.command('close');time.sleep(.3);frozen=client.state()['rounds'];time.sleep(.5);assert client.state()['rounds']==frozen
client.command('hold fire 0');time.sleep(.2);client.command('hold fire 1');time.sleep(.2);client.command('hold fire 0');time.sleep(.4);assert client.state()['rounds']<frozen
(HERE/'motion-client-results.json').write_text(json.dumps(results,indent=2)+'\n')
print('Live reload, 60 FPS hip, 30 FPS ADS, sound count, recovery, left/slim and pause-input checks passed')
