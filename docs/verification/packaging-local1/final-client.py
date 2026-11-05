from verify import cmd,record,until,base,out,count
import json,time
until(lambda:(base/'ready').exists(),90)
r=record('after-restart');old=json.loads((out/'before-restart.json').read_text())
for key in ['inventory','blocks','chest']:assert r[key]==old[key],key
cmd('hand');cmd('air');cmd('click',x=85,y=130);r=record('restart-unpacked');assert count(r,'minecraft:cobblestone')==512
# Rebuild only the disposable scene after persistence assertions.
cmd('setup');cmd('command',text='kill @e[type=minecraft:item]');cmd('compat');cmd('hud',hide=True);cmd('shot',name='labels-frame-comparison')
cmd('shader',enabled=False);time.sleep(3);cmd('shot',name='labels-no-shader')
cmd('shader',enabled=True);time.sleep(3)
cmd('hud',hide=False);cmd('empty');cmd('command',text='tp @a 0.5 201 3 180 5');cmd('use',tier=0)
r=record('block-menu');assert r['serverMenu']['sealed'] and r['serverMenu']['count']==512
cmd('click',x=85,y=130);r=record('block-unpacked');assert len(r['blocks'])==3 and count(r,'minecraft:cobblestone')==512
cmd('quit')
print('Final JAR restart, block interaction, shaders on/off and IC2 compatibility passed')
