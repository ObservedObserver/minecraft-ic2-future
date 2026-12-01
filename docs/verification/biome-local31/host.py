"""Promote only after client/restart verification; update local LAN downloads and verify full GETs."""
from pathlib import Path
import hashlib, json, os, shutil, subprocess, urllib.request
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
candidate=json.loads((HERE/'candidate.lock.json').read_text())
assert json.loads((HERE/'before-restart.json').read_text())==json.loads((HERE/'after-restart.json').read_text())
assert json.loads((HERE/'after-restart.json').read_text())==json.loads((HERE/'after-recompute.json').read_text())
assert json.loads((HERE/'override.json').read_text())['humidity']==2
assert json.loads((HERE/'restoredtags.json').read_text())['humidity']==12
assert len(json.loads((HERE/'classifications.json').read_text()))==13
sha=lambda data:hashlib.sha256(data).hexdigest()
lock=ROOT/'pack/mods.lock.json';old=json.loads(lock.read_text())
assert old['package']=='Minecraft26.3-Mods-NanoSaber-local30.zip'
history=ROOT/'pack/history/mods-nanosaber-local30.lock.json';assert not history.exists()
public=ROOT/'.local/packaging-lan/public';page=(public/'index.html').read_text()
(HERE/'index-before.html').write_text(page)
page=page.replace('最新完整包 · IC2 纳米剑修复 local30 · 2026-11-10','最新完整包 · IC2 群系机制修复 local31 · 2026-11-10')
page=page.replace('href="Minecraft26.3-Mods-NanoSaber-local30.zip"','href="'+candidate['package']+'"',1)
page=page.replace('IC2 升级至 local30，修复纳米剑开机待机不耗电。其余十二个模组与唱片 local5 完整包字节相同，八首曲目与可选 IC2 Infrastructure local1 保留。',
    'IC2 升级至 local31，恢复作物群系加成及相关冷热机制，保留纳米剑修复。其余十二个模组与 local30 完整包字节相同，八首曲目与可选 IC2 Infrastructure local1 保留。')
page=page.replace('<section><h2>纳米剑待机修复</h2>',
    '<section><h2>群系机制修复</h2><p>恢复作物群系水分和养分加成，多种加成仍取最高非负值；同时恢复蒸馏器冷热周期等既有机制。暮色分类只供 IC2 使用，不改全局群系标签或其他模组生成。旧存档可继续使用，无需重生成地形。</p></section>\n<section><h2>纳米剑待机修复</h2>')
page=page.replace('href="ic2-neoforge-26.3.0-local.30.jar" download>IC2 local30 · 纳米剑修复',
    'href="ic2-neoforge-26.3.0-local.31.jar" download>IC2 local31 · 群系机制修复')
page=page.replace('<section><h2>历史版本</h2>',
    '<section><h2>历史版本</h2><p><a href="Minecraft26.3-Mods-NanoSaber-local30.zip" download>此前十三模组纳米剑修复 local30 完整包</a></p>')
files={candidate['package']:(ROOT/'.local/releases'/candidate['package'],candidate['package_sha256'])}
row=next(r for r in candidate['mods'] if Path(r['file']).name.startswith('ic2-neoforge-'))
files[Path(row['file']).name]=(ROOT/'mods/ic2/build/libs'/Path(row['file']).name,row['sha256'])
for name,(source,expected) in files.items():
    assert sha(source.read_bytes())==expected
    target=public/name
    if not target.exists():os.link(source,target)
    assert sha(target.read_bytes())==expected
sums=public/'SHA256SUMS.txt';content=sums.read_text();(HERE/'SHA256SUMS-before.txt').write_text(content)
for name,(_,expected) in files.items():
    content='\n'.join(line for line in content.splitlines() if not line.endswith('  '+name))+'\n'+expected+'  '+name+'\n'
temp=public/'SHA256SUMS.saber.tmp';temp.write_text(content);os.replace(temp,sums)
temp=public/'index.saber.tmp';temp.write_text(page);os.replace(temp,public/'index.html');(HERE/'index.html').write_text(page)
address=subprocess.check_output(['ipconfig','getifaddr','en0'],text=True).strip()
listening=subprocess.run(['lsof','-nP','-iTCP:8778','-sTCP:LISTEN'],capture_output=True,text=True)
if listening.returncode:
    log=(ROOT/'.local/biome-local31/http.log').open('a')
    proc=subprocess.Popen(['python3','-m','http.server','8778','--bind',address,'--directory',str(public)],
        stdin=subprocess.DEVNULL,stdout=log,stderr=subprocess.STDOUT,start_new_session=True)
    pid=proc.pid
else:
    pid=int(listening.stdout.splitlines()[1].split()[1])
    assert str(public) in subprocess.check_output(['ps','-p',str(pid),'-o','command='],text=True), 'Verify existing listener before reuse'
server=ROOT/'.local/packaging-lan/server.json';(HERE/'server-before.json').write_text(server.read_text())
server.write_text(json.dumps({'pid':pid,'ip':address,'port':8778,'public':str(public),
    'package':candidate['package'],'standalone_logistics':'logistics-neoforge-26.3.0-local.4.jar','updated':'2026-11-10'},indent=2)+'\n')
opener=urllib.request.build_opener(urllib.request.ProxyHandler({}));records=[]
import time
for name in ['',*files,'SHA256SUMS.txt',old['package']]:
    for attempt in range(20):
        try:
            with opener.open(f'http://{address}:8778/'+name,timeout=30) as response:data=response.read();status=response.status
            break
        except urllib.error.URLError:
            if attempt==19:raise
            time.sleep(.2)
    digest=sha(data)
    if name in files:assert digest==files[name][1]
    if not name:assert data.decode()==page
    if name==old['package']:assert digest==old['package_sha256']
    records.append({'url':f'http://{address}:8778/'+name,'status':status,'bytes':len(data),'sha256':digest})
(HERE/'download.json').write_text(json.dumps(records,ensure_ascii=False,indent=2)+'\n')
shutil.copy2(lock,history);lock.write_text(json.dumps(candidate,ensure_ascii=False,indent=2)+'\n')
print(json.dumps(records,indent=2))
