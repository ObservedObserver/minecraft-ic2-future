"""Publish the verified complete local11 bundle on the existing private LAN service."""
from pathlib import Path
import hashlib,json,os,shutil,urllib.request
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
public=ROOT/'.local/packaging-lan/public';lock=json.loads((HERE/'candidate.lock.json').read_text());old=json.loads((HERE/'base.lock.json').read_text());name=lock['package']
assert (HERE/'camera-results.json').exists() and (HERE/'restart-results.json').exists() and (HERE/'artifact.json').exists()
assert old['package']=='Minecraft26.3-Mods-Firearms-local10.zip' and lock['firearms']['protocol']==7
current_lock=ROOT/'pack/mods.lock.json';history=ROOT/'pack/history/mods-firearms-local10.lock.json'
assert json.loads(current_lock.read_text())==old,'Current release changed; review before publishing'
if history.exists():assert json.loads(history.read_text())==old,'Never replace a different historical lock'
sha=lambda b:hashlib.sha256(b).hexdigest()
source=ROOT/'.local/releases'/name;assert sha(source.read_bytes())==lock['package_sha256']
tmp=public/(name+'.tmp');shutil.copy2(source,tmp);os.replace(tmp,public/name)
(public/(name+'.sha256')).write_text(f"{lock['package_sha256']}  {name}\n")
index=public/'index.html';page=index.read_text();(HERE/'previous-index.html').write_text(page)
assert old['package'] in page
page=page.replace('卡宾枪 local10','卡宾枪 local11').replace(old['package'],name)
a=page.index('<section>');b=page.index('</section>',a)+len('</section>')
page=page[:a]+f'''<section><h2>完整十五模组内测包 · local11</h2><a class="download" href="{name}" download>下载最新完整包 · {lock['package_bytes']/1048576:.1f} MiB</a>
<p>卡宾枪新增后方第三人称越肩瞄准：按 F5 切到人物背后，长按右键平滑移向右肩并拉近，松开恢复。准星保留，近墙时镜头缩回；枪口方向受遮挡时显示红色提示，不能隔墙命中。</p>
<p>原生手臂、第一人称表现、弹匣美术、枪声与制造、补给、耐久维修规则保留。</p>
<p>仅更新卡宾枪；其余十四个模组与 local10 完整包逐字节一致。</p>
<ol><li>退出游戏并备份存档，解压 ZIP。</li><li>移出 mods 中同模组旧版，尤其是 firearms local10。</li><li>复制包内全部 15 个 JAR 到实例 mods 后启动。</li></ol>
<p>Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25。不含启动器、游戏本体或光影包，不用安装脚本。枪械协议 7，联机两端均需 local11。</p>
<p>左键射击、右键瞄准、R 换预装弹匣。主手持弹匣长按右键逐颗补弹。弹壳不可回收，曳光只提供飞行观感，命中仍由服务端即时判定。完整说明随包。</p>
<p><small>仅供本次局域网内测。SHA-256：{lock['package_sha256']}</small></p></section>'''+page[b:]
page=page.replace('<section><h2>历史版本</h2>','<section><h2>历史版本</h2><p><a href="'+old['package']+'" download>此前卡宾枪 local10 完整包</a></p>')
(public/'index.html.tmp').write_text(page);os.replace(public/'index.html.tmp',index)
p=public/'SHA256SUMS.txt';previous=p.read_text();p.write_text(f"{lock['package_sha256']}  {name}\n"+previous)
base='http://192.168.1.6:8778/'
assert name in urllib.request.urlopen(base,timeout=10).read().decode()
with urllib.request.urlopen(base+name,timeout=60) as response:body=response.read();status=response.status
assert len(body)==lock['package_bytes'] and sha(body)==lock['package_sha256']
with urllib.request.urlopen(base+old['package'],timeout=60) as response:assert sha(response.read())==old['package_sha256']
(HERE/'download.json').write_text(json.dumps({'url':base+name,'homepage':base,'status':status,'bytes':len(body),'sha256':sha(body),'full_GET_verified':True,'previous_package_preserved':True,'checked_from_host_LAN_IP':True},indent=2)+'\n')
if not history.exists():
 with history.open('x') as out:out.write((HERE/'base.lock.json').read_text())
lock_tmp=current_lock.with_suffix('.json.tmp');lock_tmp.write_text((HERE/'candidate.lock.json').read_text());os.replace(lock_tmp,current_lock)
print(base+name)
