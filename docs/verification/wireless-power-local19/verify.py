"""Isolated server/client verification. Runtime directory is an explicit argument."""
from pathlib import Path
import json, socket, struct, time, sys, re, math
BASE=Path(sys.argv[1]).resolve()
class Rcon:
 def __init__(self):
  self.s=socket.create_connection(('127.0.0.1',25597),10);self.s.settimeout(10)
  self.send((BASE/'rcon-password').read_text(),3)
 def read(self,n):
  b=b''
  while len(b)<n:
   c=self.s.recv(n-len(b))
   if not c:raise EOFError()
   b+=c
  return b
 def send(self,command,kind=2):
  p=struct.pack('<ii',18,kind)+command.encode()+b'\0\0';self.s.sendall(struct.pack('<i',len(p))+p)
  n,=struct.unpack('<i',self.read(4));r=self.read(n);assert struct.unpack('<i',r[:4])[0]==18
  return r[8:-2].decode()
r=Rcon();records=[]
def run(cmd):
 answer=r.send(cmd);records.append({'command':cmd,'result':answer});return answer
def action(kind,**kw):
 ident=str(time.time_ns());d=BASE/'client/probe';(d/'next.json').write_text(json.dumps({'id':ident,'action':kind,**kw}));(d/'next.json').replace(d/'request.json')
 deadline=time.monotonic()+30
 while not (d/(ident+'.json')).exists():
  if time.monotonic()>deadline:raise TimeoutError(kind)
  time.sleep(.1)
 value=json.loads((d/(ident+'.json')).read_text());records.append({'action':kind,'id':ident,'response':value});assert value['ok'];return value
mode=sys.argv[2]
try:
 if mode=='allow':
  run('whitelist off')
 elif mode=='setup':
  for cmd in ['tick unfreeze','time set noon','weather clear','forceload add -16 -16 31 31','fill -5 63 -5 14 63 12 minecraft:stone','fill -5 64 -5 14 70 12 minecraft:air','setblock 0 64 0 ic2:wireless_power_coil[facing=north]','setblock 0 64 6 ic2:wireless_power_coil[facing=north]','gamemode creative WirelessVerifier','tp WirelessVerifier 0.5 65 2.5 180 35','item replace entity WirelessVerifier hotbar.0 with minecraft:air','item replace entity WirelessVerifier hotbar.1 with ic2:wireless_power_copper_core 1']:
   run(cmd)
 elif mode=='gui_tx':
  a=action('use',x=0,y=64,z=0);assert 'GuiWirelessPower' in a['screen'],a
  slot=next(v['index'] for v in a['slots'] if 'wireless_power_copper_core' in v['item']);a=action('slot',slot=slot);assert a['core']=='COPPER',a
  action('screenshot');action('close')
 elif mode=='gui_rx':
  run('tp WirelessVerifier 0.5 65 8.5 180 35');run('item replace entity WirelessVerifier hotbar.1 with ic2:wireless_power_copper_core 1')
  a=action('use',x=0,y=64,z=6);assert 'GuiWirelessPower' in a['screen'],a
  slot=next(v['index'] for v in a['slots'] if 'wireless_power_copper_core' in v['item']);a=action('slot',slot=slot);assert a['core']=='COPPER'
  a=action('click',x=40,y=143);assert a['receiver'],a;action('close')
 elif mode=='pair':
  action('close')
  run('item replace entity WirelessVerifier hotbar.0 with ic2:frequency_transmitter')
  run('tp WirelessVerifier 0.5 65 2.5 180 35');action('use',x=0,y=64,z=0)
  run('tp WirelessVerifier 0.5 65 8.5 180 35');action('use',x=0,y=64,z=6)
  data=run('data get block 0 64 0');assert 'partnerIdentity' in data and 'partner: ' in data,data
  run('setblock -1 64 0 ic2:creative_generator');run('setblock 0 64 7 ic2:batbox')
  time.sleep(2)
  data=run('data get block 0 64 7');assert 'storage: 0.0d' not in data,data
  run('item replace entity WirelessVerifier hotbar.0 with minecraft:air');run('tp WirelessVerifier 0.5 65 2.5 180 35')
  a=action('use',x=0,y=64,z=0);assert a['loss']>0 and a['partner']!='—',a
  a=action('click',x=40,y=143);assert not a['receiver'],'charged mode must stay TX'
  action('screenshot');action('close')
 elif mode=='gui_state':
  run('tp WirelessVerifier 0.5 65 2.5 180 35')
  a=action('use',x=0,y=64,z=0)
  a=action('click',x=125,y=143);assert not a['enabled'],a
  balance=a['stored'];assert balance>0
  a=action('slot',slot=36);assert a['core']=='NONE' and a['stored']==balance,a
  slot=next(v['index'] for v in a['slots'] if 'wireless_power_copper_core' in v['item'])
  a=action('slot',slot=slot);assert a['core']=='COPPER' and a['stored']==balance,a
  a=action('click',x=125,y=164);assert a['stored']==balance,a
  a=action('click',x=125,y=164);assert a['stored']==0,a
  action('close')
 elif mode=='showcase':
  run('setblock -1 64 0 minecraft:air');run('setblock 0 64 7 minecraft:air')
  for i,tier in enumerate(['copper','gold','composite','lapotron']):
   x=i*3;run(f'setblock {x} 64 0 ic2:wireless_power_coil[facing=north]')
   run(f'data merge block {x} 64 0 {{InvSlots:{{core:{{Contents:[{{Index:0b,id:"ic2:wireless_power_{tier}_core",count:1}}]}}}},enabled:0b}}')
  run('gamemode spectator WirelessVerifier');run('setblock 0 64 6 minecraft:air');run('tp WirelessVerifier 4.5 65.5 -5.5 0 18');action('screenshot')
 elif mode=='closeup':
  run('tp WirelessVerifier -1.8 65 -2.3 -39 26');action('screenshot')
 elif mode=='before_restart':
  # Restore a known fractional paired state; preserve identity and link from native pairing.
  run('setblock -1 64 0 minecraft:air');run('setblock 0 64 7 minecraft:air')
  run('data merge block 0 64 0 {enabled:0b,wirelessEU:123.125d}')
  run('data merge block 0 64 6 {enabled:0b,wirelessEU:456.75d}')
  run('save-all flush')
  run('data get block 0 64 0');run('data get block 0 64 6')
 elif mode=='after_restart':
  a=run('data get block 0 64 0');b=run('data get block 0 64 6')
  assert '123.125d' in a and '456.75d' in b and 'partnerIdentity' in a and 'partnerIdentity' in b,(a,b)
  run('data merge block 0 64 0 {enabled:1b}');run('data merge block 0 64 6 {enabled:1b}');time.sleep(1)
  a=run('data get block 0 64 0');b=run('data get block 0 64 6');assert math.isclose(float(re.search(r'wirelessEU: ([0-9.eE+-]+)d',a).group(1)),0,abs_tol=1e-8),a;assert math.isclose(float(re.search(r'wirelessEU: ([0-9.eE+-]+)d',b).group(1)),555.25,abs_tol=1e-8),b
 elif mode=='stop':
  run('save-all flush')
  try:run('stop')
  except EOFError:pass
 else:raise ValueError(mode)
finally:
 (BASE/(mode+'.json')).write_text(json.dumps(records,ensure_ascii=False,indent=2))
print('Verified',mode)
