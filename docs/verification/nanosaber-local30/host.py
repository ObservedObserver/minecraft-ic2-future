"""Promote only after client/restart verification; update local LAN downloads and verify full GETs."""
from pathlib import Path
import hashlib, json, os, shutil, subprocess, urllib.request
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
candidate=json.loads((HERE/'candidate.lock.json').read_text())
assert json.loads((HERE/'before-restart.json').read_text())==json.loads((HERE/'after-restart.json').read_text())
assert json.loads((HERE/'measure-restored.json').read_text())['charge']==123392
for slot in [0,1,9]:
    assert json.loads((HERE/f'measure-{slot}.json').read_text())['charge']==160000-(512 if slot<9 else 32)
sha=lambda data:hashlib.sha256(data).hexdigest()
lock=ROOT/'pack/mods.lock.json';old=json.loads(lock.read_text())
assert old['package']=='Minecraft26.3-Mods-Music-local5.zip'
history=ROOT/'pack/history/mods-music-local5.lock.json';assert not history.exists()
public=ROOT/'.local/packaging-lan/public';page=(public/'index.html').read_text()
(HERE/'index-before.html').write_text(page)
page=page.replace('最新完整包 · 唱片 local5 · 2026-11-06','最新完整包 · IC2 纳米剑修复 local30 · 2026-11-10')
page=page.replace('href="Minecraft26.3-Mods-Music-local5.zip"','href="'+candidate['package']+'"',1)
page=page.replace('新增演唱会唱片模组，内置八首曲目、唱片商和唱片柜。原有十二个模组保持原版本，包含 IC2 local29 与可选 IC2 Infrastructure local1。',
    'IC2 升级至 local30，修复纳米剑开机待机不耗电。其余十二个模组与唱片 local5 完整包字节相同，八首曲目与可选 IC2 Infrastructure local1 保留。')
page=page.replace('<section><h2>唱片怎么玩</h2>',
    '<section><h2>纳米剑待机修复</h2><p>开机时，快捷栏每 16 tick 扣 64 EU，背包每 64 tick 扣 16 EU。正常 20 TPS 下约为 80 EU/秒与 5 EU/秒，不用时右击关闭。普通攻击仍为 400 EU/次，满电容量不变。旧纳米剑直接兼容，无需重做。</p></section>\n<section><h2>唱片怎么玩</h2>')
page=page.replace('href="ic2-neoforge-26.3.0-local.29.jar" download>IC2 local29',
    'href="ic2-neoforge-26.3.0-local.30.jar" download>IC2 local30 · 纳米剑修复')
page=page.replace('<section><h2>历史版本</h2>',
    '<section><h2>历史版本</h2><p><a href="Minecraft26.3-Mods-Music-local5.zip" download>此前十三模组唱片 local5 完整包</a></p>')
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
    log=(ROOT/'.local/nanosaber-local30/http.log').open('a')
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
