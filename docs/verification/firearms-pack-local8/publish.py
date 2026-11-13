"""Reuse the existing LAN-only download service, then verify the complete HTTP body."""
from pathlib import Path
import hashlib,json,os,re,shutil,urllib.request
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
public=ROOT/'.local/packaging-lan/public';lock=json.loads((HERE/'candidate.lock.json').read_text());name=lock['package']
assert (HERE/'restart-results.json').exists()
assert json.loads((HERE/'shooting.json').read_text())['native_R_and_mouse']
sha=lambda b:hashlib.sha256(b).hexdigest()
source=ROOT/'.local/releases'/name
assert sha(source.read_bytes())==lock['package_sha256']
temp=public/(name+'.tmp');shutil.copy2(source,temp);os.replace(temp,public/name)
(public/(name+'.sha256')).write_text(f"{lock['package_sha256']}  {name}\n")
index=public/'index.html';original=index.read_text();(HERE/'previous-index.html').write_text(original)
assert 'Minecraft26.3-Mods-Utilities-local2.zip' in original
new=original.replace('<title>Minecraft 26.3 · 刷怪塔助手 local2 完整包</title>','<title>Minecraft 26.3 · 卡宾枪 local8 完整内测包</title>').replace('最新完整包 · 刷怪塔助手 local2 · 2026-11-10','最新完整内测包 · 卡宾枪 local8 · 2026-11-13')
start=new.index('<section>');end=new.index('</section>',start)+len('</section>')
section=f'''<section><h2>完整十五模组内测包</h2><a class="download" href="{name}" download>下载最新完整包 · {lock['package_bytes']/1048576:.1f} MiB</a>
<p>新增制式卡宾枪 local8：铜色弹药、弹壳／弹头分件合成、预装弹匣、逐颗补弹、快速装弹台、制造和维修。原生玩家手臂与当前射击手感保留。</p>
<p>原 Utilities-local2 的 14 个模组原样保留，包括 IC2 local31、基建 local4、暮色 local7、八首唱片、助手 local2、地图和背包整理。</p>
<ol><li>退出游戏，备份存档，解压 ZIP。</li><li>移出实例 mods 中同模组的旧版 JAR，包括旧 firearms。</li><li>把新包 mods 内全部 15 个 JAR 复制进去，再启动。</li></ol>
<p>Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25。不含启动器或游戏本体，无需 CMD 或安装脚本。光影单独管理，独立物流仍单独提供。</p>
<p>持枪左键射击、右键瞄准、R 换预装弹匣；主手持弹匣长按右键逐颗补弹。制造与维修步骤见包内安装说明及卡宾枪使用说明。</p>
<p>联机时枪械模组两端都用 local8。这是客户端整合包；完整包专服仍有既有问题。仅供本次局域网内测。</p>
<p><small>SHA-256：{lock['package_sha256']} · <a href="{name}.sha256">校验文件</a></small></p></section>'''
new=new[:start]+section+new[end:]
new=new.replace('<section><h2>历史版本</h2>','<section><h2>历史版本</h2><p><a href="Minecraft26.3-Mods-Utilities-local2.zip" download>此前十四模组助手 local2 完整包</a></p>')
(public/'index.html.tmp').write_text(new);os.replace(public/'index.html.tmp',index)
sums=public/'SHA256SUMS.txt';old=sums.read_text() if sums.exists() else ''
sums.write_text(f"{lock['package_sha256']}  {name}\n"+''.join(x+'\n' for x in old.splitlines() if not x.endswith('  '+name)))
base='http://192.168.1.6:8778/'
page=urllib.request.urlopen(base,timeout=20).read().decode();assert name in page and '全部 15 个 JAR' in page
with urllib.request.urlopen(base+name,timeout=60) as r:
 body=r.read();status=r.status;length=r.headers.get('Content-Length')
assert len(body)==lock['package_bytes'] and sha(body)==lock['package_sha256']
# Retain the previous download alongside the new one.
oldlock=json.loads((HERE/'base.lock.json').read_text())
with urllib.request.urlopen(base+oldlock['package'],timeout=60) as r:assert sha(r.read())==oldlock['package_sha256']
(HERE/'download.json').write_text(json.dumps({'url':base+name,'homepage':base,'status':status,'content_length':length,'bytes':len(body),'sha256':sha(body),'full_GET_verified':True,'previous_package_preserved':True,'same_host_LAN_IP_check':True,'other_device_not_tested':True},indent=2)+'\n')
print(base+name)
