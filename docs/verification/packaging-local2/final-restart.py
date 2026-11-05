from verify import *
until(lambda:(base/'ready').exists(),55)
cmd('station',unpack=False);cmd('language',value='en_us');cmd('shot',name='station-english');cmd('close')
cmd('station',unpack=True);cmd('shot',name='unpacker-english');cmd('language',value='zh_cn');cmd('shot',name='station-blocked');cmd('close')
r=record('after-restart');old=json.loads((out/'before-restart.json').read_text())
for key in ['inventory','blocks','chest','stations','automation']:assert r[key]==old[key],key
cmd('station',unpack=False);cmd('click',x=125,y=130);r=record('restart-reclaim');assert count(r,'minecraft:coal')==123 and r['stations'][0]['buffered']==0,r
assert any(x.get('customName')=='Saved coal' for x in r['inventory']),r
cmd('close');cmd('station',unpack=True);cmd('shot',name='restart-unpacker');cmd('quit')
print('Final JAR restart and localized screens passed')
