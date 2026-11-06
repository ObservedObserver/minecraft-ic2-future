"""Package the verified optional addon plus IC2 local29; keep all other delivered JARs intact."""
from pathlib import Path
import hashlib,json,shutil,subprocess,zipfile
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
NAME='Minecraft26.3-Mods-Infrastructure-local1'
lock=ROOT/'pack/mods.lock.json';old=json.loads(lock.read_text())
assert old['package']=='Minecraft26.3-Mods-Boring-local28.zip'
previous=ROOT/'.local/releases'/old['package'];assert hashlib.sha256(previous.read_bytes()).hexdigest()==old['package_sha256']
core=ROOT/'mods/ic2/build/libs/ic2-neoforge-26.3.0-local.29.jar';addon=ROOT/'mods/infrastructure/build/libs/ic2-infrastructure-26.3.0-local.1.jar'
audit=json.loads((HERE/'extraction-audit.json').read_text())
for name,p in [('core',core),('addon',addon)]:
 assert hashlib.sha256(p.read_bytes()).hexdigest()==audit[name+'_sha256']
 assert p.read_bytes()==(ROOT/'.local/infrastructure-refactor/client/mods'/p.name).read_bytes()
manifest=json.loads(json.dumps(old));manifest.update(package=NAME+'.zip',source_commit=subprocess.check_output(['git','rev-parse','HEAD'],cwd=ROOT,text=True).strip(),release_date='2026-11-05',scope='Twelve-mod copy-JAR bundle: IC2 local29 with optional IC2 Infrastructure local1. Boring vehicles extracted without legacy ID migration. Other ten delivered JARs unchanged.')
manifest['source_versions']['ic2']='26.3.0-local.29';manifest['source_versions']['ic2_infrastructure']='26.3.0-local.1'
for k in ['package_bytes','package_sha256']:manifest.pop(k,None)
manifest['mods']=[r for r in manifest['mods'] if not Path(r['file']).name.startswith('ic2-neoforge-')]
for p in [core,addon]:manifest['mods'].append({'file':'mods/'+p.name,'bytes':p.stat().st_size,'sha256':hashlib.sha256(p.read_bytes()).hexdigest()})
entries={}
with zipfile.ZipFile(previous) as z:
 for n in z.namelist():
  rel=n.split('/',1)[1]
  if rel.startswith('mods/ic2-neoforge-') or rel in ['mods-manifest.json','SHA256SUMS.txt','安装说明.txt','盾构机使用说明.md']:continue
  entries[rel]=z.read(n)
for p in [core,addon]:entries['mods/'+p.name]=p.read_bytes()
entries['盾构机使用说明.md']=(HERE/'使用说明.md').read_bytes()
entries['licenses/IC2-Infrastructure-AGPL-3.0.txt']=(ROOT/'mods/infrastructure/LICENSE').read_bytes()
entries['licenses/IC2-Infrastructure-NOTICE.md']=(ROOT/'mods/infrastructure/NOTICE.md').read_bytes()
entries['安装说明.txt']='''Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25

退出游戏，移出同一模组旧版 JAR，把 mods 内全部 12 个 JAR 复制到实例 mods 文件夹。
不需要 CMD、PowerShell、附加数据包或配置。光影单独管理。

本包将盾构机拆为可选扩展 IC2 Infrastructure local1，IC2 本体升级至 local29。
不需要工程载具时，可省略 ic2-infrastructure-26.3.0-local.1.jar，其余 11 个照常安装。
安装扩展时，客户端与服务器都需要扩展和新版 IC2。不能搭配旧 local28 本体。

旧 ic2:boring_* 车辆、模块、盾头和车内物资不迁移。需要保留旧车内的电池、钻头、矿物与建材，先用旧版取出。
其他 IC2 物品与机器不变，已铺的普通管壁方块保留。卸载扩展也会移除扩展车辆和车内物资。

盾构机玩法、外观、三 Tab、54/108 格货仓、27/54 格管壁仓和有人自动驾驶保持原样。
W 前进，S 取消自动并倒车，F7 切换自动，F8 停车装配。补料、回焦不会自行重启。
配置现在位于 config/ic2_infrastructure-local.toml，旧 IC2 盾构自定义配置不自动复制。

其余十个 JAR 与 local28 完全一致。完整包仍按客户端与集成服务器交付，暮色独立专服问题未修复。
'''.encode()
unchanged=[]
for row in old['mods']:
 if row['file'].startswith('mods/ic2-neoforge-'):continue
 assert hashlib.sha256(entries[row['file']]).hexdigest()==row['sha256'];unchanged.append(row['file'])
assert len([n for n in entries if n.startswith('mods/') and n.endswith('.jar')])==12
entries['mods-manifest.json']=(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n').encode()
entries['SHA256SUMS.txt']=''.join(f"{r['sha256']}  {r['file']}\n" for r in manifest['mods']).encode()
output=ROOT/'.local/releases'/(NAME+'.zip');assert not output.exists()
with zipfile.ZipFile(output,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for rel,data in sorted(entries.items()):z.writestr(NAME+'/'+rel,data)
with zipfile.ZipFile(output) as z:
 assert z.testzip() is None
 clean=ROOT/'.local/infrastructure-refactor/干净安装/解压';z.extractall(clean)
 target=ROOT/'.local/infrastructure-refactor/干净安装/实例/mods';target.mkdir(parents=True,exist_ok=True)
 assert not list(target.glob('*.jar'))
 for row in manifest['mods']:
  src=clean/NAME/row['file'];dst=target/src.name;shutil.copy2(src,dst);assert hashlib.sha256(dst.read_bytes()).hexdigest()==row['sha256']
manifest.update(package_bytes=output.stat().st_size,package_sha256=hashlib.sha256(output.read_bytes()).hexdigest())
history=ROOT/'pack/history/mods-boring-local28.lock.json';assert not history.exists();shutil.copy2(lock,history)
lock.write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n')
record={'package':str(output.relative_to(ROOT)),'bytes':manifest['package_bytes'],'sha256':manifest['package_sha256'],'mod_count':12,'unchanged_other_jars':unchanged,'source_commit':manifest['source_commit'],'zip_integrity':True,'chinese_path_extract_and_copy':True,'mods':manifest['mods']}
(HERE/'release.json').write_text(json.dumps(record,ensure_ascii=False,indent=2)+'\n');print(json.dumps({k:v for k,v in record.items() if k!='mods'},ensure_ascii=False,indent=2))
