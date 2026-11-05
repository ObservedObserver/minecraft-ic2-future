"""Create the local25 copy-JAR bundle, retaining other ten JARs and all licenses."""
from pathlib import Path
import hashlib,json,subprocess,zipfile
root=Path(__file__).resolve().parents[3]
release=root/'.local/releases';out=root/'docs/verification/tunnel-boring-local25'
history=root/'pack/history/mods-packaging-local2.lock.json'
if not history.exists():history.write_bytes((root/'pack/mods.lock.json').read_bytes())
old=json.loads(history.read_text());new=json.loads(history.read_text())
name='Minecraft26.3-Mods-Boring-local25';jar=root/'mods/ic2/build/libs/ic2-neoforge-26.3.0-local.25.jar'
hashof=lambda data:hashlib.sha256(data).hexdigest()
new['package']=name+'.zip';new['source_versions']['ic2']='26.3.0-local.25'
new['scope']='Complete eleven-mod copy-JAR bundle; IC2 local25 modular player-driven boring machine; other ten JARs unchanged.'
new['source_commit']=subprocess.check_output(['git','rev-parse','HEAD'],cwd=root,text=True).strip()
new['release_date']='2026-11-05'
new.pop('package_bytes',None);new.pop('package_sha256',None)
for r in new['mods']:
 if '/ic2-' in r['file']:r.update(file='mods/'+jar.name,bytes=jar.stat().st_size,sha256=hashof(jar.read_bytes()))
files={}
with zipfile.ZipFile(release/old['package']) as z:
 for n in z.namelist():
  rel=n.split('/',1)[1]
  if not rel or n.endswith('/') or rel.startswith('mods/ic2-') or rel in ['SHA256SUMS.txt','mods-manifest.json','安装说明.txt']:continue
  files[rel]=z.read(n)
files['mods/'+jar.name]=jar.read_bytes()
files['安装说明.txt']=('Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25\n\n把 mods 内全部 11 个 JAR 复制到游戏实例 mods 文件夹；移出相同模组的旧版本，不能两版共存。\n不需要 CMD、PowerShell、附加配置或资源包；不包含游戏本体、启动器与光影。保留原存档与原有可选光影配置。\n\n本次仅更新 IC2 至 local25，增加玩家驾驶的模块化盾构机。其余十个 JAR 与 Packaging-local2 包相同。\n右击驾驶，潜行右击装配，W 掘进，S 倒车，F8 停车装配，潜行左击拆回。\n先装盾头、电池和电钻；水域入口须从干燥封闭通道的未开挖前壁开始，吸水与管壁模块配合自备建材。\n这是首版试玩数值；按格移动，大盾头推荐 F5 视角。详见盾构机使用说明.md。\n完整包已在 macOS 客户端验收，未宣称 Windows 原生或独立专服通过。\n').encode()
files['盾构机使用说明.md']=(root/'docs/design/tunnel-boring-implementation.md').read_bytes()
files['mods-manifest.json']=(json.dumps(new,ensure_ascii=False,indent=2)+'\n').encode()
files['SHA256SUMS.txt']=(''.join(hashof(data)+'  '+path+'\n' for path,data in sorted(files.items()))).encode()
zip_path=release/(name+'.zip')
with zipfile.ZipFile(zip_path,'w',zipfile.ZIP_DEFLATED,compresslevel=9) as z:
 for path,data in sorted(files.items()):z.writestr(name+'/'+path,data)
new['package_bytes']=zip_path.stat().st_size;new['package_sha256']=hashof(zip_path.read_bytes())
(root/'pack/mods.lock.json').write_text(json.dumps(new,ensure_ascii=False,indent=2)+'\n')
clean=root/'.local/tbm-dev/clean-install-中文';clean.mkdir(exist_ok=True)
with zipfile.ZipFile(zip_path) as z:
 assert z.testzip() is None
 for r in new['mods']:
  data=z.read(name+'/'+r['file']);assert hashof(data)==r['sha256']
  p=clean/r['file'];p.parent.mkdir(exist_ok=True);p.write_bytes(data)
  assert data==(root/'.local/tbm-dev/client'/r['file']).read_bytes()
assert len(list((clean/'mods').glob('*.jar')))==11
report={'source_commit':new['source_commit'],'package':new['package'],'bytes':new['package_bytes'],'sha256':new['package_sha256'],'mods':new['mods'],'other_ten_jars_byte_identical':True,'clean_install_mod_count':11,'client_jars_identical':True,'windows_native_tested':False}
(out/'release.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
print(zip_path);print(new['package_sha256'])
