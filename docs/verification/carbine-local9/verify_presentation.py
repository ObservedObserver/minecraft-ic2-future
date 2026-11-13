"""Native input, actual rendered models, accepted-shot effects and cosmetic cleanup."""
from pathlib import Path
import client,json,time,shutil
HERE=Path(__file__).resolve().parent
for _ in range(320):
 if (client.RUN/'ready.json').exists():break
 time.sleep(.25)
else:raise TimeoutError('ready')
def shot(name):
 client.command('shot '+name);time.sleep(.4);shutil.copy2(client.RUN/'screenshots'/f'{name}.png',HERE/f'{name}.png')
def effects():
 client.command('effects');return json.loads((client.RUN/'effects.json').read_text())
client.command('setup');client.command('skin wide');client.command('reload');time.sleep(3.3)
shot('stock-hip');client.command('hold aim 1');time.sleep(.4);shot('stock-aim')
assert effects()['pose']=='FIREARMS_CARBINE_AIM'
client.command('view THIRD_PERSON_BACK');shot('third-back');client.command('view THIRD_PERSON_FRONT');shot('third-front')
client.command('look -30');shot('third-up');client.command('look 30');shot('third-down');client.command('look 0')
client.command('skin slim');client.command('left');time.sleep(.5);shot('third-left');assert effects()['pose']=='FIREARMS_CARBINE_AIM'
client.command('hold aim 0');time.sleep(.7);assert effects()['pose']=='idle'
client.command('right');client.command('skin wide');client.command('view FIRST_PERSON')
client.command('setup');client.command('wall');client.command('reload');time.sleep(3.2)
client.command('record impact 90');client.command('hold aim 1');client.command('hold fire 1');time.sleep(.65);client.command('hold fire 0');client.command('hold aim 0')
active=effects();assert active['marks']>0 and active['casings']>0 and active['received']>0,active
assert active['pose']=='FIREARMS_CARBINE_AIM',active
shot('wall-impact');time.sleep(4)
settled=effects();assert settled['casings']==0 and settled['tracers']==0 and settled['marks']>0 and settled['pose']=='idle',settled
# Replaying a previously confirmed visual event stresses queue bounds, not server damage.
client.command('effectburst');capped=effects();assert capped['marks']<=128 and capped['casings']<=96 and capped['tracers']<=32,capped
client.command('clearwall');time.sleep(.5);removed=effects();assert removed['marks']==0,removed
# Recreate a real mark and let its full lifetime elapse.
client.command('wall');client.command('look 0');client.command('hold fire 1');time.sleep(.3);client.command('hold fire 0');assert effects()['marks']>0
time.sleep(16);expired=effects();assert expired['marks']==expired['casings']==expired['tracers']==0,expired
client.command('artscene');client.command('icons');client.command('artcamera 0.5 101 -2.6 0 0');client.command('artfov 50');shot('component-icons');client.command('artfov 70')
(HERE/'presentation.json').write_text(json.dumps({'active':active,'settled':settled,'bounded_replay':capped,'block_removed':removed,'expired':expired,'vanilla_pose_aim_release_left_right':True},indent=2)+'\n')
print('First/third person views, native poses, live shots, effect queue bounds/block removal/lifetime passed.')
