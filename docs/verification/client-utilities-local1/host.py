"""Promote the verified local release on the existing LAN service and verify full downloads."""
from pathlib import Path
import hashlib,json,os,re,shutil,subprocess,urllib.request
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
sha=lambda b:hashlib.sha256(b).hexdigest()
candidate=json.loads((HERE/'candidate.lock.json').read_text());assert json.loads((HERE/'restart-check.json').read_text())['passed']
lock=ROOT/'pack/mods.lock.json';old=json.loads(lock.read_text());assert old['package']=='Minecraft26.3-Mods-Biome-local31.zip'
history=ROOT/'pack/history/mods-biome-local31.lock.json';assert not history.exists()
public=ROOT/'.local/packaging-lan/public';page=(public/'index.html').read_text();(HERE/'index-before.html').write_text(page)
page=re.sub(r'<title>.*?</title>','<title>Minecraft 26.3 · 生活与战斗助手完整包</title>',page,count=1)
page=page.replace('最新完整包 · IC2 群系机制修复 local31 · 2026-11-10','最新完整包 · 生活与战斗助手 local1 · 2026-11-10')
start=page.index('<section><h2>完整十三模组包</h2>');end=page.index('</section>',start)+len('</section>')
page=page[:start]+f'''<section><h2>完整十四模组包</h2><a class="download" href="{candidate['package']}" download>下载最新完整包 · {candidate['package_bytes']/1048576:.1f} MiB</a>
<p>新增可选的生活与战斗助手：自动钓鱼、自动攻击、自动吃饭，右 Shift 打开中文菜单，默认全部关闭。汇入已验收的暮色 local7 夜间视觉补丁，保留 IC2 local31 群系/纳米剑修复、八首唱片和其余模组。</p>
<ol><li>退出游戏，解压 ZIP。</li><li>移出实例 mods 中同模组的旧版 JAR。</li><li>把新包 mods 内全部 14 个 JAR 复制进去，再正常启动。</li></ol>
<p>助手和 IC2 Infrastructure 都可分别省略：全装 14 个，少一个 13 个，两个都不要则 12 个。无需 CMD、PowerShell 或安装器；服务器不必安装助手。</p>
<p>Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25。光影单独管理，独立物流仍单独交付。</p></section>
<section><h2>助手怎么用</h2><p>右 Shift 打开菜单，分别开启三个功能。饥饿时先吃饭，再恢复战斗或钓鱼；手动换槽时让出控制。默认攻击怪物，保护宠物和命名生物；不自动吃金苹果。参数会保存，重新进入世界仍需手动开启。</p></section>
<section><h2>暮色夜间补丁</h2><p>local7 修正固定夜间维度的太阳/月亮角度，不改亮度等级、刷怪和 IC2 夜视。已验证 Reimagined r5.9.3 开启实时阴影的路径，关闭实时阴影仍有已知限制。联机时服务器也要使用新版暮色。</p></section>'''+page[end:]
row=next(r for r in candidate['mods'] if r['file'].startswith('mods/client-utilities-'));jar=Path(row['file']).name
page=page.replace('<section><h2>单独下载</h2>',f'<section><h2>单独下载</h2><p><a href="{jar}" download>生活与战斗助手 local1 · 可选客户端模组</a></p>')
page=page.replace('<section><h2>历史版本</h2>','<section><h2>历史版本</h2><p><a href="Minecraft26.3-Mods-Biome-local31.zip" download>此前十三模组群系修复 local31 完整包</a></p>')
files={candidate['package']:(ROOT/'.local/releases'/candidate['package'],candidate['package_sha256']),jar:(ROOT/'mods/client-utilities/build/libs'/jar,row['sha256'])}
for name,(source,expected) in files.items():
    assert sha(source.read_bytes())==expected;target=public/name
    if not target.exists():os.link(source,target)
    assert sha(target.read_bytes())==expected
sums=public/'SHA256SUMS.txt';content=sums.read_text()
for name,(_,digest) in files.items():content='\n'.join(l for l in content.splitlines() if not l.endswith('  '+name))+'\n'+digest+'  '+name+'\n'
for path,text in [(sums,content),(public/'index.html',page)]:
    tmp=path.with_suffix('.utilities.tmp');tmp.write_text(text);os.replace(tmp,path)
address=subprocess.check_output(['ipconfig','getifaddr','en0'],text=True).strip()
listening=subprocess.check_output(['lsof','-nP','-iTCP:8778','-sTCP:LISTEN'],text=True);pid=int(listening.splitlines()[1].split()[1])
assert str(public) in subprocess.check_output(['ps','-p',str(pid),'-o','command='],text=True)
assert f'{address}:8778' in listening,'Existing server address must match current network'
opener=urllib.request.build_opener(urllib.request.ProxyHandler({}));records=[]
for name in ['',*files,'SHA256SUMS.txt',old['package']]:
    with opener.open(f'http://{address}:8778/'+name,timeout=30) as response:data=response.read();status=response.status
    digest=sha(data)
    if name in files:assert digest==files[name][1]
    if not name:assert data.decode()==page
    if name==old['package']:assert digest==old['package_sha256']
    records.append({'url':f'http://{address}:8778/'+name,'status':status,'bytes':len(data),'sha256':digest})
(HERE/'download.json').write_text(json.dumps(records,indent=2)+'\n')
server=ROOT/'.local/packaging-lan/server.json';s=json.loads(server.read_text());s.update(package=candidate['package'],ip=address,updated='2026-11-10');server.write_text(json.dumps(s,indent=2)+'\n')
shutil.copy2(lock,history);lock.write_text(json.dumps(candidate,ensure_ascii=False,indent=2)+'\n')
print('Verified and promoted',candidate['package'],f'http://{address}:8778/')
