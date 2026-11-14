from pathlib import Path
import json,hashlib,shutil,os,urllib.request
R=Path(__file__).resolve().parents[3];H=Path(__file__).resolve().parent;P=R/'.local/packaging-lan/public'
old=json.loads((H/'base.lock.json').read_text());new=json.loads((H/'candidate.lock.json').read_text());lock=R/'pack/mods.lock.json'
assert json.loads(lock.read_text())==old and new['firearms']['protocol']==12
name=new['package'];sha=lambda b:hashlib.sha256(b).hexdigest()
source=R/'.local/releases'/name;assert sha(source.read_bytes())==new['package_sha256']
shutil.copy2(source,P/(name+'.tmp'));os.replace(P/(name+'.tmp'),P/name);(P/(name+'.sha256')).write_text(new['package_sha256']+'  '+name+'\n')
page=(P/'index.html').read_text();(H/'previous-index.html').write_text(page)
a=page.index('<section>');b=page.index('</section>',a)+len('</section>')
section=f'''<section><h2>完整十五模组内测包 · 枪械 local21</h2><a class="download" href="{name}" download>下载完整包 · {new['package_bytes']/1048576:.1f} MiB</a>
<p>新增 45 发长条扩容弹匣、100 发圆鼓，均使用 5.56×45 mm。材料成本分别为普通弹匣的两倍和八倍。</p>
<p>普通与 45 发弹匣换弹 1.3 秒、空仓 1.7 秒；弹鼓保留 2.2 秒、空仓 2.8 秒。支持逐颗手装、装弹台分批供弹与旧枪库存。</p>
<ol><li>退出游戏并解压。</li><li>移出同模组旧 JAR。</li><li>复制全部 15 个 JAR 到实例 mods。协议 12，联机两端必须同更。</li></ol>
<p>45 发弹匣用四铁两铜；弹鼓用八块壳片，六铁三铜制作三块壳片。保留原生手臂、红点镜和 98K。其他十四个模组与 Firearms-local20 完全一致。Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25。</p>
<p><small>仅本次局域网内测。SHA-256：{new['package_sha256']}</small></p></section>'''
page=page[:a]+section+page[b:];page=page.replace('枪械 local20 完整内测包','枪械 local21 完整内测包').replace('最新完整内测包 · 枪械 local20','最新完整内测包 · 枪械 local21').replace('<section><h2>历史版本</h2>',f'<section><h2>历史版本</h2><p><a href="{old["package"]}" download>此前枪械 local20 完整包</a></p>')
(P/'index.html.tmp').write_text(page);os.replace(P/'index.html.tmp',P/'index.html');sums=P/'SHA256SUMS.txt';sums.write_text(new['package_sha256']+'  '+name+'\n'+sums.read_text())
base='http://192.168.1.6:8778/'
assert name in urllib.request.urlopen(base,timeout=10).read().decode()
body=urllib.request.urlopen(base+name,timeout=40).read();assert len(body)==new['package_bytes'] and sha(body)==new['package_sha256']
assert sha(urllib.request.urlopen(base+old['package'],timeout=40).read())==old['package_sha256']
(H/'download.json').write_text(json.dumps({'url':base+name,'status':200,'full_GET_verified':True,'previous_package_preserved':True,'bytes':len(body),'sha256':sha(body)},indent=2)+'\n')
history=R/'pack/history/mods-firearms-local20.lock.json'
if history.exists():assert history.read_bytes()==(H/'base.lock.json').read_bytes()
else:history.write_bytes((H/'base.lock.json').read_bytes())
lock.write_bytes((H/'candidate.lock.json').read_bytes());print(base+name)
