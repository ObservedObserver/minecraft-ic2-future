"""Repackage verified JARs for ordinary drag-and-drop installation; no rebuild."""
from pathlib import Path
import hashlib,io,json,shutil,zipfile
ROOT=Path(__file__).resolve().parents[3]
HISTORY=ROOT/'pack/history/mods-packaging-local1-installer.lock.json'
if not HISTORY.exists():shutil.copy2(ROOT/'pack/mods.lock.json',HISTORY)
old=json.loads(HISTORY.read_text());source=ROOT/'.local/releases'/old['package']
assert hashlib.sha256(source.read_bytes()).hexdigest()==old['package_sha256']
name='Minecraft26.3-Mods-Packaging-local1'
base=ROOT/'.local/manual-mods-install';stage=base/name;stage.mkdir(parents=True,exist_ok=True)
with zipfile.ZipFile(source) as z:
 for m in old['mods']:
  matches=[n for n in z.namelist() if n.endswith('/'+m['file'])];assert len(matches)==1
  data=z.read(matches[0]);assert len(data)==m['bytes'] and hashlib.sha256(data).hexdigest()==m['sha256']
  with zipfile.ZipFile(io.BytesIO(data)) as jar:assert jar.testzip() is None
  target=stage/m['file'];target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(data)
 for n in z.namelist():
  parts=Path(n).parts;rel=Path(*parts[1:])
  if len(parts)>1 and (parts[1] in ['licenses','TeaCraft整合'] or parts[1]=='Xaero-Modrinth-来源.json') and not n.endswith('/'):
   target=stage/rel;target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(z.read(n))
intro='''安装方法

适用环境：Minecraft 26.3、NeoForge 26.3.0.83、Java 25。

1. 退出游戏，打开启动器中这个游戏实例的 mods 文件夹。
2. 若已有同一模组的旧版 JAR，把旧版移出 mods，避免新旧两个版本一起加载。
3. 将本包 mods 文件夹中的全部 11 个 JAR 复制进去，然后正常启动游戏。

不要把整份 ZIP 放进 mods，也不要套成 mods/mods。
不需要运行 CMD、PowerShell、安装器，也不需要额外复制配置、数据包或资源包。
这些 JAR 与上一份已验证的 Packaging-local1 完整包完全一致，只简化交付方式。

光影是独立的可选画面功能。已有光影和设置可继续保留；本包不会安装或修改光影。
仅复制这些 JAR 不会自动安装 Complementary 或启用 IC2 矿石高亮，但不影响模组玩法。

若当前其他模组已是上一份完整包的版本，只增加 packaging-neoforge-26.3.0-local.1.jar 即可。
打包模组：木箱 8 组，铁箱 16 组；空箱右击空气选择同种物品封装，拆箱消耗外壳。
普通箱子 + 4 铁粒合成空木箱；空木箱 + 8 铁锭合成空铁箱。
'''
(stage/'安装说明.txt').write_text(intro,encoding='utf-8-sig')
manifest=json.loads(json.dumps(old));manifest['package']=name+'.zip';manifest['packaging_revision']=2
manifest['scope']='Complete eleven-mod JAR bundle; copy all JARs to mods. No installer or shader changes.'
manifest['installation']={'method':'copy_jars_to_mods','required_files':'mods/*.jar','requires_script':False,'requires_extra_mod_configuration':False,'includes_mods_and_shader_configuration':False}
manifest['shader'].pop('local_ore_glow_installer',None);manifest['shader']['installation']='optional, separately managed; not configured by this bundle'
for k in ['package_sha256','package_bytes']:manifest.pop(k,None)
(stage/'mods-manifest.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n')
files=sorted(p for p in stage.rglob('*') if p.is_file() and p.name!='SHA256SUMS.txt')
assert not any(p.suffix.lower() in ['.cmd','.bat','.ps1'] for p in files)
(stage/'SHA256SUMS.txt').write_text(''.join(f'{hashlib.sha256(p.read_bytes()).hexdigest()}  {p.relative_to(stage).as_posix()}\n' for p in files))
archive=ROOT/'.local/releases'/manifest['package']
with zipfile.ZipFile(archive,'w',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for p in sorted(stage.rglob('*')):
  if p.is_file():z.write(p,Path(name)/p.relative_to(stage))
# Validate the actual final archive and simulate exactly the user's file-copy procedure.
extracted=base/'extracted';instance=base/'copy-only-instance';(instance/'mods').mkdir(parents=True,exist_ok=True)
with zipfile.ZipFile(archive) as z:
 assert z.testzip() is None
 assert len([n for n in z.namelist() if n.endswith('.jar')])==11
 z.extractall(extracted)
for m in manifest['mods']:
 shutil.copy2(extracted/name/m['file'],instance/m['file'])
 assert hashlib.sha256((instance/m['file']).read_bytes()).hexdigest()==m['sha256']
assert len(list(instance.rglob('*.*')))==11
packaging=next(m for m in manifest['mods'] if Path(m['file']).name.startswith('packaging-'))
with zipfile.ZipFile(instance/packaging['file']) as jar:
 toml=jar.read('META-INF/neoforge.mods.toml').decode()
 assert 'modId="minecraft"' in toml and 'modId="neoforge"' in toml
 assert 'assets/packaging/lang/zh_cn.json' in jar.namelist() and 'data/packaging/recipe/empty_wood_crate.json' in jar.namelist()
 assert not any('packagingprobe/' in n or 'dev/packaging/test/' in n for n in jar.namelist())
shutil.copy2(instance/packaging['file'],ROOT/'.local/releases'/Path(packaging['file']).name)
manifest.update(package_bytes=archive.stat().st_size,package_sha256=hashlib.sha256(archive.read_bytes()).hexdigest())
(ROOT/'pack/mods.lock.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n')
report={'package':manifest['package'],'bytes':manifest['package_bytes'],'sha256':manifest['package_sha256'],'all_11_jars_unchanged':manifest['mods']==old['mods'],'copy_only_instance_files':sorted(str(p.relative_to(instance)) for p in instance.rglob('*') if p.is_file()),'scripts_in_bundle':False,'packaging_jar':packaging,'checks':'ZIP/JAR integrity, all hashes, copied files, packaged metadata/recipes/localization; no new game run, unchanged validated binaries'}
Path(__file__).with_name('result.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
print(json.dumps({k:report[k] for k in ['package','bytes','sha256','all_11_jars_unchanged']}))
