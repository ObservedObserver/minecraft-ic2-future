from pathlib import Path
import json,time,sys
ROOT=Path(__file__).resolve().parents[3]
base=ROOT/'.local/packaging-local1/final-install 中文';out=ROOT/'docs/verification/packaging-local1'
def until(fn,seconds=50):
 end=time.monotonic()+seconds
 while time.monotonic()<end:
  if (base/'probe-error.txt').exists():raise RuntimeError((base/'probe-error.txt').read_text())
  if fn():return
  time.sleep(.2)
 raise TimeoutError('waiting for probe')
def cmd(action,**kwargs):
 ident=str(time.time_ns());r={'id':ident,'action':action,**kwargs}
 (base/'request.tmp').write_text(json.dumps(r));(base/'request.tmp').replace(base/'request.json')
 until(lambda:(base/'done.txt').exists() and (base/'done.txt').read_text()==ident)
 time.sleep(.6)
def record(name):
 cmd('record',name=name);until(lambda:(base/(name+'.json')).exists())
 data=json.loads((base/(name+'.json')).read_text());(out/(name+'.json')).write_text(json.dumps(data,indent=2)+'\n');return data
def count(r,item):return sum(x['count'] for x in r['inventory'] if x['id']==item)
if __name__=='__main__':
 until(lambda:(base/'ready').exists(),55)
 mode=sys.argv[1]
 if mode=='scene':
  cmd('setup');cmd('command',text='kill @e[type=minecraft:item]');cmd('compat');cmd('hud',hide=True);cmd('shot',name='labels-frame-comparison');cmd('hud',hide=False);record('initial-scene')
 elif mode=='menus':
  for tier,amount in [(0,670),(1,1024)]:
   cmd('prepare',tier=tier,count=amount);cmd('air');cmd('click',x=16,y=160)
   r=record('selected-'+str(tier));assert r['serverMenu']['count']==(512 if tier==0 else 1024),r
   cmd('shot',name='pack-menu-'+str(tier));cmd('click',x=85,y=130)
   r=record('packed-'+str(tier));assert count(r,'packaging:empty_'+('wood' if tier==0 else 'iron')+'_crate')==1
   assert count(r,'minecraft:cobblestone')==amount-(512 if tier==0 else 1024)
   cmd('hand');cmd('air');cmd('shot',name='unpack-menu-'+str(tier));cmd('click',x=85,y=130)
   r=record('unpacked-'+str(tier));assert count(r,'minecraft:cobblestone')==amount
   assert not any('cargoCount' in x for x in r['inventory'])
  cmd('full');cmd('air');cmd('click',x=85,y=130);r=record('full-rejected');assert r['serverMenu']['status']==2 and count(r,'packaging:wood_crate')==1
  cmd('shot',name='full-rejected');cmd('free');cmd('click',x=85,y=130);r=record('full-recovered');assert count(r,'minecraft:cobblestone')==65
 elif mode=='quantity':
  cmd('prepare',tier=0,count=512);cmd('air');cmd('click',x=16,y=160)
  cmd('quantity',value='128');r=record('quantity-128');assert r['serverMenu']['count']==128
  cmd('click',x=85,y=130);r=record('quantity-packed');assert count(r,'minecraft:cobblestone')==384 and any(x.get('cargoCount')==128 for x in r['inventory'])
  cmd('hand');cmd('air');cmd('click',x=85,y=130);r=record('quantity-restored');assert count(r,'minecraft:cobblestone')==512
 elif mode=='save':
  cmd('prepare',tier=0,count=512);cmd('air');cmd('click',x=16,y=160);cmd('click',x=85,y=130);record('before-restart');cmd('quit')
 elif mode=='resume':
  r=record('after-restart');old=json.loads((out/'before-restart.json').read_text())
  for key in ['inventory','blocks','chest']:assert r[key]==old[key],key
  cmd('hand');cmd('air');cmd('click',x=85,y=130);r=record('restart-unpacked');assert count(r,'minecraft:cobblestone')==512
  if 'keep' not in sys.argv:cmd('quit')
 print(mode,'passed')
