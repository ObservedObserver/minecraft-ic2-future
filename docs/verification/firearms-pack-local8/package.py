"""Assemble the locked fourteen-mod delivery plus the verified firearms local8 JAR."""
from pathlib import Path
import hashlib,io,json,shutil,subprocess,zipfile
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
BASE=ROOT/'.local/firearms-pack-local8';NAME='Minecraft26.3-Mods-Firearms-local8'
sha=lambda b:hashlib.sha256(b).hexdigest()
old=json.loads((HERE/'base.lock.json').read_text());assert old['mod_count']==14
previous=ROOT/'.local/releases'/old['package'];assert sha(previous.read_bytes())==old['package_sha256']
entries={}
with zipfile.ZipFile(previous) as z:
 for n in z.namelist():
  rel=n.split('/',1)[1]
  if rel in ['mods-manifest.json','SHA256SUMS.txt','安装说明.md','安装说明.txt']:continue
  entries[rel]=z.read(n)
for r in old['mods']:assert len(entries[r['file']])==r['bytes'] and sha(entries[r['file']])==r['sha256']
jar=ROOT/'output/firearms-local8/firearms-neoforge-26.3.0-local.8.jar';data=jar.read_bytes()
assert sha(data)==json.loads((ROOT/'docs/verification/carbine-local8/artifact.json').read_text())['sha256']
entries['mods/'+jar.name]=data
mods=sorted(old['mods']+[{'file':'mods/'+jar.name,'bytes':len(data),'sha256':sha(data)}],key=lambda r:r['file'])
for r in mods:
 with zipfile.ZipFile(io.BytesIO(entries[r['file']])) as z:
  assert z.testzip() is None
  assert not any('carbine_probe' in n or '/dev/firearms/test/' in n for n in z.namelist())
tested=json.loads((HERE/'client-mods.json').read_text());assert {Path(r['file']).name:r['sha256'] for r in mods}=={r['file']:r['sha256'] for r in tested}
commit=subprocess.check_output(['git','rev-parse','HEAD'],text=True).strip()
assert not subprocess.check_output(['git','diff','HEAD','--','mods/firearms'],text=True)
source=subprocess.check_output(['git','archive','--format=zip',commit,'mods/firearms']);entries['sources/firearms-local8-source.zip']=source
entries['卡宾枪使用说明.md']=(ROOT/'output/firearms-local8/使用说明.md').read_bytes()
entries['licenses/Firearms-audio-provenance.json']=(ROOT/'mods/firearms/art/audio-source/provenance.json').read_bytes()
entries['licenses/Firearms-NOTICE.md']='枪械源码与资源来自随包 sources/firearms-local8-source.zip。枪声使用用户提供的 GTA 素材，素材属于原权利人，来源见同目录 Firearms-audio-provenance.json。仅用于本次私人局域网内测，未公开发布。\n'.encode()
entries['安装说明.md']=(HERE/'安装说明.md').read_bytes()
manifest=json.loads(json.dumps(old));manifest.update(package=NAME+'.zip',mods=mods,mod_count=15,source_commit=commit,base_source_commit=old['source_commit'],release_date='2026-11-13',scope='Fifteen-mod LAN test bundle: verified firearms local8 added; fourteen Utilities-local2 JARs unchanged.',source_state='Firearms local8 from recorded commit. All fourteen base JARs and their source archives retained unchanged.')
manifest['source_versions']['firearms']='26.3.0-local.8'
manifest['firearms']={'version':'26.3.0-local.8','source':'mods/firearms','commit':commit,'protocol':5,'source_archive_sha256':sha(source),'distribution':'private LAN playtest; user-supplied GTA sound attribution retained'}
for k in ['package_bytes','package_sha256']:manifest.pop(k,None)
entries['mods-manifest.json']=(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n').encode()
entries['SHA256SUMS.txt']=''.join(f"{r['sha256']}  {r['file']}\n" for r in mods).encode()
out=ROOT/'.local/releases'/(NAME+'.zip')
with zipfile.ZipFile(out,'x',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for n,b in sorted(entries.items()):z.writestr(NAME+'/'+n,b)
with zipfile.ZipFile(out) as z:
 assert z.testzip() is None
 assert not any('/saves/' in n or 'probe' in n.lower() or n.endswith(('.cmd','.ps1')) for n in z.namelist())
 z.extractall(BASE/'干净安装/解压')
target=BASE/'干净安装/实例/mods';target.mkdir(parents=True)
for r in mods:
 p=BASE/'干净安装/解压'/NAME/r['file'];shutil.copy2(p,target/p.name);assert sha((target/p.name).read_bytes())==r['sha256']
assert len(list(target.glob('*.jar')))==15
manifest.update(package_bytes=out.stat().st_size,package_sha256=sha(out.read_bytes()))
(HERE/'candidate.lock.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n')
(HERE/'release.json').write_text(json.dumps({'package':str(out.relative_to(ROOT)),'bytes':out.stat().st_size,'sha256':manifest['package_sha256'],'mod_count':15,'unchanged_previous_jars':14,'source_commit':commit,'zip_integrity':True,'chinese_path_extract_and_copy':True,'production_mods_match_client_test':True},indent=2)+'\n')
print(out,manifest['package_sha256'])
