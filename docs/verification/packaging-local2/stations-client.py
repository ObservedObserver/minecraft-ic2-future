from verify import *
mode=sys.argv[1]
until(lambda:(base/'ready').exists(),55)
if mode=='manual':
 cmd('close');cmd('command',text='setblock 0 201 3 air');cmd('command',text='setblock 2 201 3 air');cmd('stations_setup');cmd('command',text='kill @e[type=minecraft:item]');cmd('supply_manual');cmd('station',unpack=False)
 cmd('shot',name='station-empty')
 # Real mouse clicks: pick up full stack, place in input; supply shells likewise.
 cmd('click',x=16,y=160);cmd('click',x=34,y=54)
 cmd('click',x=34,y=160);cmd('click',x=34,y=88)
 r=record('station-collected');assert r['stationMenu']=={'buffered':23,'target':512,'status':2,'unpacking':False},r
 cmd('shot',name='station-collected')
 cmd('click',x=45,y=130);r=record('station-tail');st=r['stations'][0]
 assert any(x.get('cargoCount')==23 for x in st['slots']) and st['buffered']==0,st
 cmd('shot',name='station-sealed')
 # Take finished crate and one remaining shell back to ordinary player slots.
 cmd('click',x=142,y=70);cmd('click',x=16,y=160)
 cmd('click',x=34,y=88);cmd('click',x=34,y=160)
 cmd('close');cmd('station',unpack=True)
 cmd('click',x=16,y=160);cmd('click',x=34,y=54)
 r=record('station-unpacked');assert r['stations'][1]['buffered']==23,r
 cmd('shot',name='station-unpacked')
 cmd('click',x=142,y=70);cmd('click',x=16,y=160);cmd('close')
 r=record('station-cycle');assert count(r,'minecraft:coal')==23 and count(r,'packaging:empty_wood_crate')==1 and r['stations'][1]['buffered']==0,r
 # Reclaim uses a real UI click and returns the complete unsealed batch.
 cmd('station',unpack=False);cmd('click',x=16,y=160);cmd('click',x=34,y=54)
 cmd('click',x=125,y=130);r=record('station-reclaimed');assert count(r,'minecraft:coal')==23 and r['stations'][0]['buffered']==0,r
 cmd('close');cmd('hud',hide=True);cmd('command',text='tp @a 2.5 202 7.5 180 18');cmd('shot',name='stations-art');cmd('hud',hide=False)
elif mode=='automation':
 log=base/'logs/latest.log';offset=len(log.read_text()) if log.exists() else 0
 if 'validate' not in sys.argv:
  for x in [8,11]:
   for y in [201,202,203,204,205]:cmd('command',text=f'setblock {x} {y} 4 air')
  cmd('command',text='setblock 9 203 4 air');cmd('command',text='kill @e[type=minecraft:item]');cmd('automate')
  until(lambda:'游戏加速已完成' in log.read_text()[offset:] or 'Sprint finished' in log.read_text()[offset:],50)
 r=record('automation-drained')
 outputs={x['pos']:x['items'] for x in r['automation']}
 packed=outputs['8, 201, 4'];assert len(packed)==1 and packed[0].get('cargoCount')==512,outputs
 loose=outputs['11, 201, 4'];assert sum(x['count'] for x in loose if x['id']=='minecraft:coal')==1024 and sum(x['count'] for x in loose if x['id']=='minecraft:dirt')==65,loose
 assert all(s['buffered']==0 for s in r['stations'][2:]),r
 assert sum(x['count'] for s in r['stations'][2:3] for x in s['slots'] if x['id']=='packaging:empty_wood_crate')==1,r
 cmd('command',text='time set 6000');cmd('command',text='tp @a 9.5 204 11.5 180 20');cmd('hud',hide=True);cmd('shot',name='hopper-automation');cmd('hud',hide=False)
elif mode=='persist':
 cmd('command',text='tp @a 1.5 201 6.5 180 10');cmd('persistent');cmd('station',unpack=False)
 for scale in [2,3,4]:cmd('scale',value=scale);cmd('shot',name='station-scale-'+str(scale))
 cmd('scale',value=3);cmd('language',value='en_us');time.sleep(2);cmd('shot',name='station-english');cmd('close');cmd('station',unpack=True);cmd('shot',name='unpacker-english');cmd('language',value='zh_cn');time.sleep(2);cmd('shot',name='station-blocked');cmd('close')
 r=record('before-restart');assert r['stations'][0]['buffered']==123 and r['stations'][1]['buffered']==1024,r
 cmd('quit')
elif mode=='resume':
 r=record('after-restart');old=json.loads((out/'before-restart.json').read_text())
 for key in ['inventory','blocks','chest','stations','automation']:assert r[key]==old[key],key
 cmd('station',unpack=False);cmd('click',x=125,y=130);r=record('restart-reclaim');assert count(r,'minecraft:coal')==123 and r['stations'][0]['buffered']==0,r
 cmd('close');cmd('station',unpack=True);cmd('shot',name='restart-unpacker')
 if 'keep' not in sys.argv:cmd('quit')
print(mode,'passed')
