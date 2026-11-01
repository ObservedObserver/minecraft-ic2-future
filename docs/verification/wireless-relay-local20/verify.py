"""Native client operations and real dedicated-server restart; only the explicit isolated run dir."""
from pathlib import Path
import json, socket, struct, time, sys, re, math
BASE=Path(sys.argv[1]).resolve(); mode=sys.argv[2]
POSITIONS=[(8,64,8),(104,64,8),(200,64,8),(296,64,8)]
class Rcon:
 def __init__(self):
  self.s=socket.create_connection(('127.0.0.1',25599),10);self.s.settimeout(10)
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
 ident=str(time.time_ns());d=BASE/'client/probe';d.mkdir(exist_ok=True)
 (d/'next.json').write_text(json.dumps({'id':ident,'action':kind,**kw}));(d/'next.json').replace(d/'request.json')
 deadline=time.monotonic()+40
 while not (d/(ident+'.json')).exists():
  if time.monotonic()>deadline:raise TimeoutError(kind)
  time.sleep(.1)
 value=json.loads((d/(ident+'.json')).read_text());records.append({'action':kind,'response':value});assert value['ok'];return value
def pos(p):return ' '.join(map(str,p))
def near(p): run(f'tp WirelessVerifier {p[0]+.5} 65 {p[2]+2.5} 180 35')
def snapshot():
 states=[]
 for p in POSITIONS:
  raw=run('data get block '+pos(p))
  state={k:float(re.search(r'\b'+k+r': ([0-9.eE+-]+)d',raw).group(1)) for k in ['wirelessEU','wirelessLoss']}
  for k in ['identity','wirelessMode']:
   state[k]=re.search(r'\b'+k+r': "([^"]+)"',raw).group(1)
  for k in ['upstream','downstream']:
   m=re.search(r'\b'+k+r': \{([^}]+)\}',raw);state[k]=m.group(1) if m else None
  states.append(state)
 return states
try:
 if mode=='allow':
  run('whitelist off')
 elif mode=='setup':
  run('gamemode creative WirelessVerifier');run('time set noon');run('weather clear')
  for i,p in enumerate(POSITIONS):
   x,y,z=p;run(f'forceload add {x} {z}')
   run(f'fill {x-2} 63 5 {x+5} 63 11 minecraft:stone')
   run(f'fill {x-2} 64 5 {x+5} 68 11 minecraft:air')
   run(f'setblock {pos(p)} ic2:wireless_power_coil[facing=north]')
   # Existing IC2 loader, independent adjacent source, never powered by the relay itself.
   run(f'setblock {x+3} 64 8 ic2:chunk_loader')
   run(f'setblock {x+4} 64 8 ic2:creative_generator')
   near(p);run('item replace entity WirelessVerifier hotbar.0 with minecraft:air')
   run('item replace entity WirelessVerifier hotbar.1 with ic2:wireless_power_copper_core 1')
   a=action('use',x=x,y=y,z=z);assert 'GuiWirelessPower' in a['screen'],a
   slot=next(v['index'] for v in a['slots'] if 'wireless_power_copper_core' in v['item'])
   a=action('slot',slot=slot);assert a['core']=='COPPER',a
   for _ in range(0 if i==0 else 1 if i==3 else 2): a=action('click',x=40,y=175)
   assert a['mode']==('TX' if i==0 else 'RX' if i==3 else 'RELAY'),a
   action('close')
  run('item replace entity WirelessVerifier hotbar.0 with ic2:frequency_transmitter')
  for a,b in zip(POSITIONS,POSITIONS[1:]):
   near(a);action('use',x=a[0],y=a[1],z=a[2]);near(b);action('use',x=b[0],y=b[1],z=b[2])
  run('setblock 7 64 8 ic2:creative_generator');run('setblock 297 64 8 ic2:batbox')
  time.sleep(2)
  for p in POSITIONS:run(f'forceload remove {p[0]} {p[2]}')
  near(POSITIONS[1]);run('item replace entity WirelessVerifier hotbar.0 with minecraft:air')
  a=action('use',x=104,y=64,z=8)
  assert a['mode']=='RELAY' and a['upstream']!='—' and a['downstream']!='—',a
  assert a['loss']>0 and a['sent']>0 and a['received']>0,a
  action('screenshot');action('close')
  run('tp WirelessVerifier 4096 80 4096')
  time.sleep(3)
  states=snapshot();assert states[1]['wirelessLoss']>0 and states[2]['wirelessLoss']>0,states
  load=run('data get block 297 64 8');assert float(re.search(r'storage: ([0-9.eE+-]+)d',load).group(1))>0,load
  for p in POSITIONS:
   state=run(f'data get block {p[0]+3} 64 8');assert 'active: 1b' in state,state
  forced=run('forceload query');assert 'No chunks' in forced or 'No force loaded' in forced,forced
  print('Native GUI, 288-block chain, existing IC2 loaders and remote load verified.')
 elif mode=='before_restart':
  run('setblock 7 64 8 minecraft:air');run('setblock 297 64 8 minecraft:air')
  for p in POSITIONS:run('data merge block '+pos(p)+' {enabled:0b}')
  for p,charge in zip(POSITIONS,[123.125,45.5,10.25,7.75]):
   run('data merge block '+pos(p)+f' {{wirelessEU:{charge}d}}')
  run('save-all flush');states=snapshot();(BASE/'saved-state.json').write_text(json.dumps(states,indent=2))
 elif mode=='after_restart':
  expected=json.loads((BASE/'saved-state.json').read_text());actual=snapshot()
  assert actual==expected,(actual,expected)
  for p in POSITIONS:run('data merge block '+pos(p)+' {enabled:1b}')
  time.sleep(3);after=snapshot()
  final=sum(s['wirelessEU']*.8**(3-i) for i,s in enumerate(expected))
  assert math.isclose(after[-1]['wirelessEU'],final,abs_tol=1e-8),(after,final)
  assert all(math.isclose(s['wirelessEU'],0,abs_tol=1e-8) for s in after[:-1]),after
  added_loss=sum(a['wirelessLoss']-b['wirelessLoss'] for a,b in zip(after,expected))
  assert math.isclose(added_loss+final,sum(s['wirelessEU'] for s in expected),abs_tol=1e-8)
  (BASE/'restart-result.json').write_text(json.dumps({'before':expected,'reloaded':actual,'after':after,'expectedFinalEU':final,'addedLoss':added_loss,'passed':True},indent=2))
  print('Restart restored all identities, links, modes, EU and loss; final EU',final)
 elif mode=='stop':
  run('save-all flush')
  try:run('stop')
  except EOFError:pass
 else:raise ValueError(mode)
finally:
 (BASE/(mode+'.json')).write_text(json.dumps(records,ensure_ascii=False,indent=2))
