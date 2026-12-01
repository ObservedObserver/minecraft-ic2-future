"""Promote the verified candidate to the existing LAN service, then verify full HTTP downloads."""
from pathlib import Path
import argparse,hashlib,json,os,shutil,urllib.request
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
parser=argparse.ArgumentParser();parser.add_argument('--address',required=True);address=parser.parse_args().address
candidate=json.loads((HERE/'candidate.lock.json').read_text())
before=json.loads((HERE/'before-restart.json').read_text());after=json.loads((HERE/'after-restart.json').read_text());assert before==after
assert len(before['offers'])==11
for id in ['mygo_swim_cover','mygo_hitoshizuku','mygo_haruhikage']:
 for state in [True,False]:assert json.loads((HERE/f'audio-{id}-{str(state).lower()}.json').read_text())['active']==state
lock=ROOT/'pack/mods.lock.json';previous=json.loads(lock.read_text());assert previous['package']=='Minecraft26.3-Mods-Infrastructure-local1.zip'
history=ROOT/'pack/history/mods-infrastructure-local1.lock.json';assert not history.exists();shutil.copy2(lock,history)
lock.write_text(json.dumps(candidate,ensure_ascii=False,indent=2)+'\n')
public=ROOT/'.local/packaging-lan/public'
files={candidate['package']:(ROOT/'.local/releases'/candidate['package'],candidate['package_sha256'])}
music=next(r for r in candidate['mods'] if Path(r['file']).name.startswith('music-'))
files[Path(music['file']).name]=(ROOT/'mods/music/build/libs'/Path(music['file']).name,music['sha256'])
for name,(source,sha) in files.items():
 assert hashlib.sha256(source.read_bytes()).hexdigest()==sha
 target=public/name
 if not target.exists():os.link(source,target)
 assert hashlib.sha256(target.read_bytes()).hexdigest()==sha
sums=public/'SHA256SUMS.txt';content=sums.read_text();(HERE/'SHA256SUMS-before.txt').write_text(content)
for name,(_,sha) in files.items():
 content='\n'.join(line for line in content.splitlines() if not line.endswith('  '+name))+'\n'+sha+'  '+name+'\n'
temp=public/'SHA256SUMS.music.tmp';temp.write_text(content);os.replace(temp,sums)
page=(HERE/'index.html').read_bytes();temp=public/'index.music.tmp';temp.write_bytes(page);os.replace(temp,public/'index.html')
server=ROOT/'.local/packaging-lan/server.json';metadata=json.loads(server.read_text());(HERE/'server-before.json').write_text(server.read_text())
metadata.update(ip=address,package=candidate['package'],updated='2026-11-06');server.write_text(json.dumps(metadata,ensure_ascii=False,indent=2)+'\n')
opener=urllib.request.build_opener(urllib.request.ProxyHandler({}));records=[]
for name in ['',*files,'SHA256SUMS.txt','Minecraft26.3-Mods-Infrastructure-local1.zip','logistics-neoforge-26.3.0-local.4.jar']:
 with opener.open(f'http://{address}:8778/'+name,timeout=30) as response:data=response.read();status=response.status
 sha=hashlib.sha256(data).hexdigest()
 if name in files:assert sha==files[name][1]
 if not name:assert data==page
 if name==previous['package']:assert sha==previous['package_sha256']
 records.append({'url':f'http://{address}:8778/'+name,'status':status,'bytes':len(data),'sha256':sha})
(HERE/'download.json').write_text(json.dumps(records,ensure_ascii=False,indent=2)+'\n');print(json.dumps(records,indent=2))
