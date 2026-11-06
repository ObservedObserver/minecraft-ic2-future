"""Check extraction against local28: unrelated IC2 assets, IDs and source remain unchanged."""
from pathlib import Path
import hashlib,json,subprocess,zipfile,io,tarfile
ROOT=Path(__file__).resolve().parents[3]
BASE='62d41bfc'
archive=tarfile.open(fileobj=io.BytesIO(subprocess.check_output(['git','archive',BASE,'mods/ic2'],cwd=ROOT)))
def original(path):return archive.extractfile(path).read()
def owned(path):return Path(path).name.startswith('boring') or Path(path).name=='tunnel_boring.png'
files=subprocess.check_output(['git','ls-tree','-r','--name-only',BASE,'mods/ic2/src'],cwd=ROOT,text=True).splitlines()
allowed={
 'core/ref/Ic2Items.java','core/ref/Ic2Entities.java','core/ref/Ic2ScreenHandlers.java',
 'core/proxy/SideProxyClient.java','core/init/IC2Config.java','core/gametest/Ic2GameTests.java',
 'forge/Ic2Network.java','forge/ClientEventHandlerForge.java','forge/ClientModEventHandlerForge.java',
}
counts={'unchanged_ic2_files':0,'unchanged_language_entries':0,'moved_art_files':0}
for path in files:
 if '/entity/boring/' in path or path.endswith('/BoringMachineGameTests.java') or owned(path):
  assert not (ROOT/path).exists(),f'Embedded boring file remains: {path}'
  continue
 if '/resources/assets/ic2/lang/' in path:
  before=json.loads(original(path));after=json.loads((ROOT/path).read_text())
  expected={k:v for k,v in before.items() if not k.startswith(('boring.ic2.','item.ic2.boring','entity.ic2.boring','key.ic2.boring'))}
  assert after==expected,path
  counts['unchanged_language_entries']+=len(after);continue
 if path.removeprefix('mods/ic2/src/main/java/ic2/') in allowed:continue
 assert (ROOT/path).read_bytes()==original(path),f'Unrelated IC2 file modified: {path}'
 counts['unchanged_ic2_files']+=1
for path in subprocess.check_output(['git','ls-tree','-r','--name-only',BASE,'mods/ic2/art/tunnel-boring'],cwd=ROOT,text=True).splitlines():
 if path.endswith('README.md'):continue
 assert original(path)==(ROOT/path.replace('mods/ic2/','mods/infrastructure/')).read_bytes(),path
 counts['moved_art_files']+=1
for name in ['entity','item']:
 old=f'mods/ic2/src/main/resources/assets/ic2/textures/{name}/tunnel_boring.png'
 new=old.replace('mods/ic2','mods/infrastructure').replace('assets/ic2/','assets/ic2_infrastructure/')
 assert original(old)==(ROOT/new).read_bytes()
# IDs outside the removed family are still registered by the same source statements.
for name in ['Ic2Items','Ic2Entities','Ic2ScreenHandlers']:
 path=f'mods/ic2/src/main/java/ic2/core/ref/{name}.java'
 before=original(path).decode();after=(ROOT/path).read_text()
 assert ''.join(line for line in before.splitlines(True) if 'BORING_' not in line)==after,name
jars={'core':ROOT/'mods/ic2/build/libs/ic2-neoforge-26.3.0-local.29.jar',
      'addon':ROOT/'mods/infrastructure/build/libs/ic2-infrastructure-26.3.0-local.1.jar'}
for key,path in jars.items():
 with zipfile.ZipFile(path) as jar:
  assert jar.testzip() is None
  names=jar.namelist()
  if key=='core':
   assert not any('boring' in n.lower() for n in names), 'Old classes/resources survived incremental build'
   assert not any('ic2_infrastructure' in n for n in names)
  else:
   assert not any(n.startswith('ic2/') for n in names),'IC2 shaded into addon'
   assert not any('test/' in n or 'gametest' in n for n in names),'Test suite shipped'
   assert 'LICENSE' in names and 'NOTICE.md' in names
   assert len([n for n in names if n.startswith('data/ic2_infrastructure/recipe/') and n.endswith('.json')])==11
 counts[key+'_sha256']=hashlib.sha256(path.read_bytes()).hexdigest()
print(json.dumps(counts,indent=2))
