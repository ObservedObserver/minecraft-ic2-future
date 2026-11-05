from pathlib import Path
import hashlib,json,os,subprocess,zipfile
root=Path(__file__).resolve().parents[3];base=root/'.local/packaging-local1';stage=base/'final-extracted/Minecraft26.3-Full-Packaging-local1';installed=base/'final-install 中文'
manifest=json.loads((stage/'mods-manifest.json').read_text());old=json.loads((root/'pack/history/mods-full-local24.lock.json').read_text())
assert len(manifest['mods'])==11
for entry in old['mods']:
 assert entry in manifest['mods'],'Existing mod changed'
for entry in manifest['mods']:
 assert hashlib.sha256((installed/entry['file']).read_bytes()).hexdigest()==entry['sha256']
props=(installed/'config/iris.properties').read_text();assert 'enableShaders=true' in props and 'shaderPack=ComplementaryReimagined_r5.9.3-IC2OreGlow.zip' in props
with zipfile.ZipFile(installed/'shaderpacks/ComplementaryReimagined_r5.9.3-IC2OreGlow.zip') as z:
 mapping=z.read('shaders/block.properties').decode();assert 'block.10024=ic2:lead_ore ic2:tin_ore ic2:uranium_ore ic2:deepslate_lead_ore ic2:deepslate_tin_ore ic2:deepslate_uranium_ore' in mapping
package=base/'installer-cases';package.mkdir(exist_ok=True)
for src in stage.rglob('*'):
 if src.is_file() and src.name not in ['mods-manifest.json','SHA256SUMS.txt']:
  dst=package/src.relative_to(stage);dst.parent.mkdir(parents=True,exist_ok=True)
  if not dst.exists():os.link(src,dst)
pwsh=root/'.local/pack-local23-glow/runtime/pwsh';shader=root/'.local/wireless-local24/clean instance 中文/shaderpacks/ComplementaryReimagined_r5.9.3.zip'
results={'freshElevenModInstall':True,'preservedTenExistingJars':True,'shaderEnabledAndOreMapping':True,'cases':{}}
for name,change,expected in [('legacy-ten',lambda m:(m.pop('mod_count'),m.update(mods=m['mods'][:-1])),0),('count-mismatch',lambda m:m.update(mod_count=12),1),('duplicate',lambda m:m['mods'].__setitem__(1,m['mods'][0]),1)]:
 m=json.loads(json.dumps(manifest));change(m);(package/'mods-manifest.json').write_text(json.dumps(m))
 dest=base/('install-case-'+name);dest.mkdir(exist_ok=True);(dest/'sentinel.txt').write_text('preserve')
 result=subprocess.run([str(pwsh),'-NoProfile','-File',str(package/'Install-Modpack.ps1'),'-GameDir',str(dest),'-ShaderArchive',str(shader)],capture_output=True,text=True)
 assert (result.returncode==0)==(expected==0),(name,result.stdout,result.stderr)
 assert (dest/'sentinel.txt').read_text()=='preserve'
 if expected:assert not (dest/'mods').exists() and not (dest/'modpack-backups').exists()
 else:assert len(list((dest/'mods').glob('*.jar')))==10
 results['cases'][name]={'exitCode':result.returncode,'untouchedOnFailure':True if expected else None}
(Path(__file__).with_name('installation-checks.json')).write_text(json.dumps(results,indent=2)+'\n')
print(json.dumps(results))
