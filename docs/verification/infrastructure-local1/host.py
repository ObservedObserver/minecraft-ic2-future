"""Publish verified files to the existing LAN document root; do not start or stop services."""
from pathlib import Path
import argparse
import hashlib,json,os,shutil,urllib.request
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
parser=argparse.ArgumentParser();parser.add_argument('--address',required=True);address=parser.parse_args().address
PUBLIC=ROOT/'.local/packaging-lan/public';BASE=ROOT/'.local/infrastructure-refactor'
lock=json.loads((ROOT/'pack/mods.lock.json').read_text());assert lock['package']=='Minecraft26.3-Mods-Infrastructure-local1.zip'
files={lock['package']:lock['package_sha256']}
for row in lock['mods']:
 name=Path(row['file']).name
 if not name.startswith('ic2-'):continue
 src=ROOT/('mods/infrastructure/build/libs' if name.startswith('ic2-infrastructure-') else 'mods/ic2/build/libs')/name
 dst=ROOT/'.local/releases'/name
 if not dst.exists():shutil.copy2(src,dst)
 assert hashlib.sha256(dst.read_bytes()).hexdigest()==row['sha256'];files[name]=row['sha256']
for name,sha in files.items():
 source=ROOT/'.local/releases'/name;assert hashlib.sha256(source.read_bytes()).hexdigest()==sha
 target=PUBLIC/name
 if not target.exists():os.link(source,target)
 assert hashlib.sha256(target.read_bytes()).hexdigest()==sha
old=(PUBLIC/'index.html').read_text();(BASE/'lan-index-before.html').write_text(old)
style=old.split('<style>',1)[1].split('</style>',1)[0]
html='''<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Minecraft 26.3 · IC2 Infrastructure local1</title><style>'''+style+'''</style></head>
<body><main><h1>Minecraft 26.3 模组下载</h1><p>最新完整包 · IC2 Infrastructure local1 · 2026-11-05</p>
<section><h2>完整十二模组包</h2><a class="download" href="Minecraft26.3-Mods-Infrastructure-local1.zip" download>下载最新完整包 · 50.4 MiB</a>
<p>盾构机已拆为独立扩展 IC2 Infrastructure，依赖 IC2 local29。后续基建载具会继续加入这个扩展。原有车型、三 Tab、仓储和有人自动驾驶保持不变。</p>
<ol><li>退出游戏，解压 ZIP。</li><li>移出实例 mods 中相同模组的旧版 JAR。</li><li>把新包 mods 内全部 12 个 JAR 复制进去，再正常启动。</li></ol>
<p>不需要工程载具时，可以省略 <code>ic2-infrastructure-26.3.0-local.1.jar</code>，其余 11 个照常安装。不需要 CMD、PowerShell 或额外数据包。Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25；光影单独管理。</p>
<p><strong>旧盾构车、盾头、模块和车内物资不迁移。</strong>需要保留旧车里的电池、钻头、矿物或建材，请先用旧版取出。IC2 其他物品和机器保持，已铺的普通管壁保持。卸载扩展也会移除扩展车辆及车内物资。</p>
<p>潜行右击装配，右击驾驶。W 前进，S 取消自动并倒车，F7 切换自动，F8 停车装配。材料用光、满仓、失焦或受阻后需主动重新启动。详细操作见包内使用说明。</p></section>
<section><h2>单独下载</h2><p>扩展必须搭配新版 IC2，客户端与服务端都需要安装。不兼容仍内置盾构机的 IC2 local28。</p>
<p><a href="ic2-infrastructure-26.3.0-local.1.jar" download>IC2 Infrastructure local1</a> · <a href="ic2-neoforge-26.3.0-local.29.jar" download>IC2 local29 本体</a></p></section>
<section><h2>独立物流 local4</h2><p>物流仍单独交付，没有加入上面的完整包。已使用物流时再替换旧 JAR。</p><a href="logistics-neoforge-26.3.0-local.4.jar" download>下载独立物流 local4</a></section>
<section><h2>历史版本</h2><a href="Minecraft26.3-Mods-Boring-local28.zip" download>旧内置盾构机完整包 local28</a><p>仅供旧环境保留或取出旧车物资；不要将新存档降级到此版本。</p></section>
<p><a href="SHA256SUMS.txt">SHA-256 校验值</a></p><p><small>本轮游戏验收在 macOS 完成，Windows 原生未实测。完整包仍有暮色独立专服的已知问题。下载电脑与服务 Mac 须在同一局域网，Mac 保持开机联网。</small></p></main></body></html>
'''
(HERE/'index.html').write_text(html);tmp=PUBLIC/'index.html.infrastructure.tmp';tmp.write_text(html);os.replace(tmp,PUBLIC/'index.html')
sums=PUBLIC/'SHA256SUMS.txt';text=sums.read_text();names=set(files)
text='\n'.join(line for line in text.splitlines() if not any(line.endswith('  '+name) for name in names))+'\n'
text+=''.join(f'{sha}  {name}\n' for name,sha in files.items());tmp=PUBLIC/'SHA256SUMS.infrastructure.tmp';tmp.write_text(text);os.replace(tmp,sums)
# Test the actual LAN address, without proxy, including a complete ZIP download.
opener=urllib.request.build_opener(urllib.request.ProxyHandler({}));records=[]
for name in ['',*files,'SHA256SUMS.txt','logistics-neoforge-26.3.0-local.4.jar']:
 url=f'http://{address}:8778/'+name
 with opener.open(url,timeout=30) as response:data=response.read();status=response.status
 sha=hashlib.sha256(data).hexdigest()
 if name in files:assert sha==files[name]
 if name=='':assert data==html.encode()
 records.append({'url':url,'status':status,'bytes':len(data),'sha256':sha})
(HERE/'download.json').write_text(json.dumps(records,ensure_ascii=False,indent=2)+'\n');print(json.dumps(records,indent=2))
