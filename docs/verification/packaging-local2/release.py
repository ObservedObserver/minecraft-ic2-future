"""Assemble the complete copy-JAR bundle from verified unchanged mods and the local2 candidate."""
from pathlib import Path
import hashlib,io,json,shutil,subprocess,zipfile
ROOT=Path(__file__).resolve().parents[3];base=ROOT/'.local/packaging-local2'
history=ROOT/'pack/history/mods-packaging-local1.lock.json'
if not history.exists():shutil.copy2(ROOT/'pack/mods.lock.json',history)
old=json.loads(history.read_text());source=ROOT/'.local/releases'/old['package']
sha=lambda data:hashlib.sha256(data).hexdigest()
assert sha(source.read_bytes())==old['package_sha256']
name='Minecraft26.3-Mods-Packaging-local2';stage=base/name;stage.mkdir(parents=True,exist_ok=True)
manifest=json.loads(json.dumps(old));manifest.update(package=name+'.zip',source_commit=subprocess.check_output(['git','rev-parse','HEAD'],cwd=ROOT,text=True).strip(),release_date='2026-11-04',packaging_revision=1)
manifest['source_versions']['packaging']='26.3.0-local.2'
manifest['packaging'].update(version='26.3.0-local.2',build='single-use wooden/iron cargo crates, hopper packing/unpacking stations, art v3 and simplified UI')
manifest['scope']='Complete eleven-mod copy-JAR bundle; packaging local2 automation and art v3; the other ten JARs unchanged.'
for key in ['package_sha256','package_bytes']:manifest.pop(key,None)
with zipfile.ZipFile(source) as z:
 for m in manifest['mods']:
  if m['file'].startswith('mods/packaging-'):
   jar=ROOT/'mods/packaging/build/libs/packaging-neoforge-26.3.0-local.2.jar';data=jar.read_bytes();m.update(file='mods/'+jar.name,bytes=len(data),sha256=sha(data))
  else:
   data=z.read(next(n for n in z.namelist() if n.endswith('/'+m['file'])));assert len(data)==m['bytes'] and sha(data)==m['sha256']
  with zipfile.ZipFile(io.BytesIO(data)) as jar:assert jar.testzip() is None
  p=stage/m['file'];p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(data)
 for n in z.namelist():
  parts=Path(n).parts
  if len(parts)>1 and (parts[1] in ['licenses','TeaCraft整合'] or parts[1]=='Xaero-Modrinth-来源.json') and not n.endswith('/'):
   p=stage/Path(*parts[1:]);p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(z.read(n))
(stage/'安装说明.txt').write_text('''安装方法

适用：Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25。
退出游戏，把本包 mods 内全部 11 个 JAR 复制到对应实例的 mods 文件夹。
先移出同一模组旧版本，尤其 packaging-neoforge-26.3.0-local.1.jar。
不要把整个 ZIP 放进 mods，也不要套成 mods/mods。
无需 CMD、PowerShell、额外资源包、数据包或配置。
已有光影可保留；光影独立可选，本包不会安装或改写光影。

本次打包模组 local2：
打包台：上面进物资、侧面进空包装箱、下面出封装货箱，满箱自动封装。
拆包台：上面或侧面进封装货箱、下面出散装物资，上一箱排完才拆下一箱。
两种机器不用电或燃料。右击机器打开专属菜单，不改默认背包。
打包台的“立即封箱”处理尾料；“取回”在背包放得下时交回全部未封装物资。
机器配方：上中铁锭、中心普通箱子（打包台）或剪刀（拆包台），其余 7 格木板。
木箱 8 组、铁箱 16 组，拆包消耗整个包装壳，只能装同种同组件物品。
空木箱：普通箱子 + 4 铁粒；空铁箱：空木箱 + 8 铁锭。
手持空箱右击：选物品，再封箱，已去掉复杂的数量输入。
Claude Opus 5.5 重做木箱、铁箱和机器像素贴图与 UI，大标签尺寸保留。

其他十个模组与上一份 Packaging-local1 包完全相同，独立物流试玩模组未加入。
Windows 原生界面未实测；本次验证使用 macOS 实际十一模组客户端。
''',encoding='utf-8-sig')
(stage/'mods-manifest.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n')
files=sorted(p for p in stage.rglob('*') if p.is_file() and p.name!='SHA256SUMS.txt')
assert not any(p.suffix.lower() in ['.cmd','.bat','.ps1'] for p in files)
(stage/'SHA256SUMS.txt').write_text(''.join(f'{sha(p.read_bytes())}  {p.relative_to(stage).as_posix()}\n' for p in files))
archive=ROOT/'.local/releases'/manifest['package']
with zipfile.ZipFile(archive,'w',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for p in sorted(stage.rglob('*')):
  if p.is_file():z.write(p,Path(name)/p.relative_to(stage))
extracted=base/'final-extracted';installed=base/'final-copy 中文';(installed/'mods').mkdir(parents=True,exist_ok=True)
with zipfile.ZipFile(archive) as z:
 assert z.testzip() is None
 assert len([n for n in z.namelist() if n.endswith('.jar')])==11
 assert not any('/saves/' in n or 'probe' in n or 'gametest' in n for n in z.namelist())
 z.extractall(extracted)
for m in manifest['mods']:
 shutil.copy2(extracted/name/m['file'],installed/m['file'])
 assert sha((installed/m['file']).read_bytes())==m['sha256']
 assert sha((base/'copy-only-client 中文'/m['file']).read_bytes())==m['sha256'],'Client must use exact final JARs'
assert len(list(installed.rglob('*.*')))==11
packaging=next(m for m in manifest['mods'] if m['file'].startswith('mods/packaging-'))
assert sha((base/'jar-tests'/packaging['file']).read_bytes())==packaging['sha256'],'Native tests must use exact final JAR'
with zipfile.ZipFile(installed/packaging['file']) as jar:
 assert not any('packagingprobe/' in n or 'dev/packaging/test/' in n for n in jar.namelist())
 for path in ['dev/packaging/StationEntity.class','assets/packaging/textures/gui/packing_station.png','data/packaging/recipe/unpacking_station.json']:assert path in jar.namelist()
shutil.copy2(installed/packaging['file'],ROOT/'.local/releases'/Path(packaging['file']).name)
manifest.update(package_bytes=archive.stat().st_size,package_sha256=sha(archive.read_bytes()))
(ROOT/'pack/mods.lock.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n')
unchanged=[m for m in manifest['mods'] if not m['file'].startswith('mods/packaging-')];assert unchanged==[m for m in old['mods'] if not m['file'].startswith('mods/packaging-')]
report={'package':manifest['package'],'bytes':manifest['package_bytes'],'sha256':manifest['package_sha256'],'source_commit':manifest['source_commit'],'packaging_jar':packaging,'unchanged_mods':len(unchanged),'installed_files':sorted(str(p.relative_to(installed)) for p in installed.rglob('*') if p.is_file()),'final_jars_match_client_and_native_tests':True,'scripts_or_extra_configuration_required':False,'probe_in_release':False}
Path(__file__).with_name('release.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
print(json.dumps(report,ensure_ascii=False,indent=2))
