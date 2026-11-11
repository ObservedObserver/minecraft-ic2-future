"""Native key input smoke check, with observations at the actual OpenAL source event."""
import json,time,hashlib,shutil
from pathlib import Path
import client
HERE=Path(__file__).resolve().parent

def wait_for(fn,timeout=15):
 end=time.monotonic()+timeout
 while time.monotonic()<end:
  try:
   v=fn()
   if v:return v
  except (FileNotFoundError,json.JSONDecodeError):pass
  time.sleep(.05)
 raise TimeoutError('client observation')

def sources():return json.loads((client.RUN/'played-sources.json').read_text())
def count(rows,name):return sum(r['id']=='firearms:'+name for r in rows)

wait_for(lambda:(client.RUN/'ready.json').exists(),60)
client.command('setup');time.sleep(.3);client.command('skin wide')
start=len(sources());client.command('reload')
wait_for(lambda:client.state()['rounds']==30)
time.sleep(.5)
reload=sources()[start:]
assert {n:count(reload,n) for n in ['carbine_reload','mag_out','mag_in','bolt']}=={'carbine_reload':2,'mag_out':1,'mag_in':1,'bolt':1},reload
client.command('hold fire 1');wait_for(lambda:client.state()['rounds']<=20);client.command('hold fire 0');time.sleep(.5)
state=client.state();shots=sources()[start:];fired=30-state['rounds']
assert fired>=10
assert count(shots,'carbine_shot')==fired,(fired,shots)
assert count(shots,'carbine_distant')==0
played={r['file'] for r in shots if r['id']=='firearms:carbine_shot'}
assert played=={'firearms:sounds/carbine_shot_1.ogg','firearms:sounds/carbine_shot_2.ogg'},played
assert all(r['relative'] and not r['looping'] for r in shots if r['id']=='firearms:carbine_shot')
# A tactical reload still omits the empty-chamber bolt cue.
start2=len(sources());client.command('reload');wait_for(lambda:client.state()['rounds']==30);time.sleep(.4)
tactical=sources()[start2:]
assert count(tactical,'mag_out')==1 and count(tactical,'mag_in')==1 and count(tactical,'bolt')==0,tactical
# Reset supplies so a fuller spare magazine actually exists for cancellation.
client.command('setup');time.sleep(.3);client.command('reload');wait_for(lambda:client.state()['rounds']==30);time.sleep(.4)
# Interrupt an accepted reload: insertion/bolt cues must never play afterwards.
client.command('hold fire 1');wait_for(lambda:client.state()['rounds']<30);client.command('hold fire 0');time.sleep(.3)
start3=len(sources());client.command('reload');wait_for(lambda:count(sources()[start3:],'carbine_reload')>0);client.command('slot 3');time.sleep(3.2)
cancel=sources()[start3:];assert count(cancel,'mag_in')==0 and count(cancel,'bolt')==0
client.command('slot 0');client.command('shot gta-audio-native-arms');time.sleep(.5)
client.command('save');time.sleep(.3)
result={'fired_in_burst':fired,'local_shot_sources':count(shots,'carbine_shot'),'duplicate_distant_sources':0,'played_variants':sorted(played),'empty_reload_sources':reload,'tactical_reload_sources':tactical,'cancel_sources':cancel,'saved_server_state':client.state('server'),'jar_sha256':hashlib.sha256(client.JAR.read_bytes()).hexdigest()}
assert hashlib.sha256((client.RUN/'mods'/client.JAR.name).read_bytes()).hexdigest()==result['jar_sha256']
(HERE/'client-results.json').write_text(json.dumps(result,indent=2)+'\n')
for p in ['played-sources.json','arms.json']:shutil.copy2(client.RUN/p,HERE/p)
shutil.copy2(client.RUN/'screenshots/gta-audio-native-arms.png',HERE/'gta-audio-native-arms.png')
(client.RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()))
print(json.dumps(result,indent=2))
