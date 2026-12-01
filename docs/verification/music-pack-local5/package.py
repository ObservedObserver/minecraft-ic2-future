"""Build a thirteen-mod candidate; preserve all twelve previously delivered JARs."""
from pathlib import Path
import hashlib,json,shutil,zipfile
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
NAME='Minecraft26.3-Mods-Music-local5'
old=json.loads((ROOT/'pack/mods.lock.json').read_text())
assert old['package']=='Minecraft26.3-Mods-Infrastructure-local1.zip'
previous=ROOT/'.local/releases'/old['package']
assert hashlib.sha256(previous.read_bytes()).hexdigest()==old['package_sha256']
music=ROOT/'mods/music/build/libs/music-neoforge-26.3.0-local.5.jar'
verified=json.loads((ROOT/'docs/verification/music-tiers-local5/jar-checks.json').read_text())['production_eight_tracks']
assert hashlib.sha256(music.read_bytes()).hexdigest()==verified['sha256']
manifest=json.loads(json.dumps(old))
manifest.update(package=NAME+'.zip',source_commit=None,base_source_commit=old['source_commit'],
 source_state='Music local5 built from the current local working tree; no release source commit created.',
 release_date='2026-11-06',mod_count=13,
 scope='Thirteen-mod copy-JAR bundle: adds Live Ticket Records local5 with eight tracks; all twelve Infrastructure-local1 JARs unchanged.')
manifest['source_versions']['music']='26.3.0-local.5'
manifest['music']={'version':'26.3.0-local.5','source':'mods/music','tracks':8,'tier_ticket_prices':{'1':1,'2':2,'3':4},'unlock_villager_level':2,'audio':'mono OGG Vorbis, included in JAR','license':'All Rights Reserved; music attribution retained'}
for k in ['package_bytes','package_sha256']:manifest.pop(k,None)
manifest['mods'].append({'file':'mods/'+music.name,'bytes':music.stat().st_size,'sha256':verified['sha256']})
entries={}
with zipfile.ZipFile(previous) as z:
 for n in z.namelist():
  rel=n.split('/',1)[1]
  if rel in ['mods-manifest.json','SHA256SUMS.txt','安装说明.txt']:continue
  entries[rel]=z.read(n)
for row in old['mods']:
 assert hashlib.sha256(entries[row['file']]).hexdigest()==row['sha256']
entries['mods/'+music.name]=music.read_bytes()
entries['安装说明.txt']='''Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25

退出游戏，解压 ZIP。移出实例 mods 中相同模组的旧版 JAR，再把新包 mods 内全部 13 个 JAR 复制进去。
不需要 CMD、PowerShell、资源包、数据包或额外音频文件。保留原世界和配置，光影单独管理。
不需要基建载具时可省略 ic2-infrastructure-26.3.0-local.1.jar，剩余 12 个 JAR 照常安装。

本次新增唱片模组 local5，内置八首完整曲目，其余十二个模组与 Infrastructure-local1 完全一致。
64 绿宝石兑换 1 张演唱会门票。唱片商一级提供门票、唱片机、音符盒，二级开放全部曲目。
swim (Cover)、壱雫空为二级唱片，各 2 票；春日影 (MyGO!!!!! ver.) 为三级、4 票。其余五首各 1 票。
唱片柜配方为 8 块木板围绕 1 个音符盒。将其放在未交易且可就业的失业村民附近作为工作站。
购买 5 次门票即可把初级唱片商升到二级。把买到的唱片放入原版唱片机播放，音量在“唱片”分类调整。
旧唱片商会补齐目录并更新价格，保留已用交易次数。详细曲目见 唱片模组使用说明.md。

原有 IC2 local29 + 可选 IC2 Infrastructure local1 保持。安装扩展时双方都需扩展和新版 IC2。
从仍内置盾构机的 local28 或更早版本升级时，旧 ic2:boring_* 车辆、模块、盾头和车内物资不迁移；先用旧版取出需保留物资。
其他 IC2 物品、机器及普通管壁保持。卸载基建扩展会移除扩展车辆及车内物资。见盾构机使用说明。
完整包按客户端和集成服务器交付，暮色独立专服已知问题仍存在。
'''.encode()
catalog=json.loads((ROOT/'mods/music/catalog/catalog.json').read_text())
rows='\n'.join(f"| {t['title']} | {t['artist']} | {t['tier']} | {t['tickets']} |" for t in catalog['tracks'])
entries['唱片模组使用说明.md']=('''# 演唱会唱片 local5

64 绿宝石换 1 张演唱会门票。唱片商一级提供门票和设备，购买五次门票升级到二级后，同一商人出售下面全部曲目。唱片等级只影响价格和标签颜色，不额外要求村民升三级。

| 曲目 | 作者/来源署名 | 唱片等级 | 门票 |
| --- | --- | --- | --- |
'''+rows+'''

8 块任意木板围绕 1 个音符盒合成唱片柜，作为唱片商工作站。保留村民正常工作和补货条件。一级唱片为青绿标签，二级紫色，三级金色。

使用原版唱片机播放，音量在音乐和声音选项的“唱片”分类调整。音频已经压缩并内置在模组，无需手动导入或联网下载。

现有唱片和曲目 ID 保留；旧商人会更新价格和补齐新曲目，交易使用次数保留。更新时客户端与服务器应使用相同唱片模组版本。
''').encode()
entries['licenses/Live-Ticket-Records-NOTICE.md']=('''# Live Ticket Records local5

本地源码：mods/music。模组元数据声明 All Rights Reserved。美术源、生成提示词和导出记录保留在该工程 art/records。

本包音频由用户指定的本地文件压缩导入，保留各曲目的作者/来源署名；其他组件许可证不覆盖这些音频，也不授予额外音乐许可。

'''+rows+'\n').encode()
assert len([n for n in entries if n.startswith('mods/') and n.endswith('.jar')])==13
entries['mods-manifest.json']=(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n').encode()
entries['SHA256SUMS.txt']=''.join(f"{r['sha256']}  {r['file']}\n" for r in manifest['mods']).encode()
output=ROOT/'.local/releases'/(NAME+'.zip');assert not output.exists()
with zipfile.ZipFile(output,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=6) as z:
 for rel,data in sorted(entries.items()):z.writestr(NAME+'/'+rel,data)
with zipfile.ZipFile(output) as z:
 assert z.testzip() is None
 assert not any(n.endswith(('.cmd','.ps1')) or '/saves/' in n or 'probe' in n.lower() for n in z.namelist())
 clean=ROOT/'.local/music-pack-local5/干净安装/解压';z.extractall(clean)
 target=ROOT/'.local/music-pack-local5/干净安装/实例/mods';target.mkdir(parents=True)
 for row in manifest['mods']:
  src=clean/NAME/row['file'];dst=target/src.name;shutil.copy2(src,dst)
  assert hashlib.sha256(dst.read_bytes()).hexdigest()==row['sha256']
  with zipfile.ZipFile(dst) as j:assert j.testzip() is None
manifest.update(package_bytes=output.stat().st_size,package_sha256=hashlib.sha256(output.read_bytes()).hexdigest())
(HERE/'candidate.lock.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n')
(HERE/'release.json').write_text(json.dumps({'package':str(output.relative_to(ROOT)),'bytes':output.stat().st_size,'sha256':manifest['package_sha256'],'mod_count':13,'unchanged_previous_jars':12,'zip_integrity':True,'chinese_path_extract_and_copy':True,'mods':manifest['mods']},ensure_ascii=False,indent=2)+'\n')
print(output,output.stat().st_size,manifest['package_sha256'])
