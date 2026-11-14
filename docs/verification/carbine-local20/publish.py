from pathlib import Path
import json,hashlib,shutil,os,urllib.request
R=Path(__file__).resolve().parents[3];H=Path(__file__).resolve().parent;P=R/'.local/packaging-lan/public'
old=json.loads((H/'base.lock.json').read_text());new=json.loads((H/'candidate.lock.json').read_text());lock=R/'pack/mods.lock.json'
assert json.loads(lock.read_text())==old and new['firearms']['protocol']==11
name=new['package'];sha=lambda b:hashlib.sha256(b).hexdigest()
source=R/'.local/releases'/name;assert sha(source.read_bytes())==new['package_sha256']
shutil.copy2(source,P/(name+'.tmp'));os.replace(P/(name+'.tmp'),P/name);(P/(name+'.sha256')).write_text(new['package_sha256']+'  '+name+'\n')
page=(P/'index.html').read_text();(H/'previous-index.html').write_text(page)
a=page.index('<section>');b=page.index('</section>',a)+len('</section>')
section=f'''<section><h2>完整十五模组内测包 · 枪械 local20</h2><a class="download" href="{name}" download>下载完整包 · {new['package_bytes']/1048576:.1f} MiB</a>
<p>按参考图占屏比例缩小整套红点镜。宽屏瞄准时镜框从约 23% 屏宽降到约 14%，镜体同步缩小；红点高度、抵肩距离与枪托表现保持。第一／第三人称和独立配件模型同步更新。</p>
<p>保留 MC 原生手臂、旧枪与弹药、射速、配方、伤害和生存进度。其他十四个模组与 Firearms-local19 完全一致，包含 IC2 local33 修复。</p>
<ol><li>退出游戏并解压。</li><li>移出同模组旧 JAR。</li><li>复制全部 15 个 JAR 到实例 mods。建议联机双方都使用 local20，以使用相同瞄准画面；协议仍为 11。</li></ol>
<p>两铁锭＋玻璃板＋红石粉合成红点镜，在枪械工作台装卸。98K 仍使用原有 4 倍镜。Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25。无需安装脚本，不含启动器或游戏本体。</p>
<p><small>仅本次局域网内测。SHA-256：{new['package_sha256']}</small></p></section>'''
page=page[:a]+section+page[b:];page=page.replace('枪械 local19 完整内测包','枪械 local20 完整内测包').replace('最新完整内测包 · 枪械 local19','最新完整内测包 · 枪械 local20').replace('<section><h2>历史版本</h2>',f'<section><h2>历史版本</h2><p><a href="{old["package"]}" download>此前枪械 local19 完整包</a></p>')
(P/'index.html.tmp').write_text(page);os.replace(P/'index.html.tmp',P/'index.html');sums=P/'SHA256SUMS.txt';sums.write_text(new['package_sha256']+'  '+name+'\n'+sums.read_text())
base='http://192.168.1.6:8778/'
assert name in urllib.request.urlopen(base,timeout=10).read().decode()
body=urllib.request.urlopen(base+name,timeout=40).read();assert len(body)==new['package_bytes'] and sha(body)==new['package_sha256']
assert sha(urllib.request.urlopen(base+old['package'],timeout=40).read())==old['package_sha256']
(H/'download.json').write_text(json.dumps({'url':base+name,'status':200,'full_GET_verified':True,'previous_package_preserved':True,'bytes':len(body),'sha256':sha(body)},indent=2)+'\n')
history=R/'pack/history/mods-firearms-local19.lock.json'
if history.exists():assert history.read_bytes()==(H/'base.lock.json').read_bytes()
else:history.write_bytes((H/'base.lock.json').read_bytes())
lock.write_bytes((H/'candidate.lock.json').read_bytes());print(base+name)
