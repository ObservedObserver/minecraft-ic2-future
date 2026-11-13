from pathlib import Path
import json,hashlib,shutil,os,urllib.request
R=Path(__file__).resolve().parents[3];H=Path(__file__).resolve().parent;P=R/'.local/packaging-lan/public'
old=json.loads((H/'base.lock.json').read_text());new=json.loads((H/'candidate.lock.json').read_text());lock=R/'pack/mods.lock.json'
assert json.loads(lock.read_text())==old and new['firearms']['protocol']==8
name=new['package'];sha=lambda b:hashlib.sha256(b).hexdigest()
source=R/'.local/releases'/name;assert sha(source.read_bytes())==new['package_sha256']
shutil.copy2(source,P/(name+'.tmp'));os.replace(P/(name+'.tmp'),P/name);(P/(name+'.sha256')).write_text(new['package_sha256']+'  '+name+'\n')
page=(P/'index.html').read_text();(H/'previous-index.html').write_text(page)
a=page.index('<section>');b=page.index('</section>',a)+len('</section>')
section=f'''<section><h2>完整十五模组内测包 · 枪械 local13</h2><a class="download" href="{name}" download>下载完整包 · {new['package_bytes']/1048576:.1f} MiB</a>
<p>新增 98K：7.92×57 mm、5 发内置弹仓、逐发装填、拉栓动作和普通狙击枪声。支持在枪械工作台装卸 4 倍瞄准镜。</p>
<p>卡宾枪基础身体伤害 7，98K 为 24，爆头统一三倍，护甲正常结算。普通无装备僵尸：近距卡宾枪身体 3～4 枪、爆头一枪；98K 身体一枪。</p>
<p>保留 MC 原生手臂、卡宾枪手感、旧弹药与生存进度，其他十四个模组保持 FluidCells-local33 原版，包含 IC2 尾量灌装修复。</p>
<ol><li>退出游戏、备份存档并解压。</li><li>移出同模组旧 JAR。</li><li>复制全部 15 个 JAR 到实例 mods。联机双方的 firearms 都升级至 local13，协议 8。</li></ol>
<p>98K 左键单击开火、右键瞄准、R 逐发补弹；制造和装卸瞄准镜说明随包。Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25。不含启动器、游戏本体或光影包。</p>
<p><small>仅本次局域网内测。SHA-256：{new['package_sha256']}</small></p></section>'''
page=page[:a]+section+page[b:];page=page.replace('IC2 local33 完整内测包','枪械 local13 完整内测包').replace('最新完整内测包 · IC2 local33','最新完整内测包 · 枪械 local13').replace('<section><h2>历史版本</h2>',f'<section><h2>历史版本</h2><p><a href="{old["package"]}" download>此前 IC2 local33 完整包</a></p>')
(P/'index.html.tmp').write_text(page);os.replace(P/'index.html.tmp',P/'index.html');sums=P/'SHA256SUMS.txt';sums.write_text(new['package_sha256']+'  '+name+'\n'+sums.read_text())
base='http://192.168.1.6:8778/'
assert name in urllib.request.urlopen(base,timeout=10).read().decode()
body=urllib.request.urlopen(base+name,timeout=40).read();assert len(body)==new['package_bytes'] and sha(body)==new['package_sha256']
assert sha(urllib.request.urlopen(base+old['package'],timeout=40).read())==old['package_sha256']
(H/'download.json').write_text(json.dumps({'url':base+name,'status':200,'full_GET_verified':True,'previous_package_preserved':True,'bytes':len(body),'sha256':sha(body)},indent=2)+'\n')
history=R/'pack/history/mods-fluidcells-local33.lock.json'
if history.exists():assert history.read_bytes()==(H/'base.lock.json').read_bytes()
else:history.write_bytes((H/'base.lock.json').read_bytes())
lock.write_bytes((H/'candidate.lock.json').read_bytes());print(base+name)
