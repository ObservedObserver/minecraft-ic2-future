"""Promote the verified local release on the existing LAN service and verify full downloads."""
from pathlib import Path
import hashlib,json,os,re,shutil,subprocess,urllib.request
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
sha=lambda b:hashlib.sha256(b).hexdigest()
candidate=json.loads((HERE/'candidate.lock.json').read_text());assert json.loads((HERE/'restart-check.json').read_text())['passed']
lock=ROOT/'pack/mods.lock.json';old=json.loads(lock.read_text());assert old['package']=='Minecraft26.3-Mods-Infrastructure-local4.zip'
history=ROOT/'pack/history/mods-infrastructure-local4.lock.json';assert not history.exists()
public=ROOT/'.local/packaging-lan/public';page=(public/'index.html').read_text();(HERE/'index-before.html').write_text(page)
page=re.sub(r'<title>.*?</title>','<title>Minecraft 26.3 · 刷怪塔助手 local2 完整包</title>',page,count=1)
page=page.replace('最新完整包 · IC2 Infrastructure local4 · 2026-11-10','最新完整包 · 刷怪塔助手 local2 · 2026-11-10')
page=page.replace('href="Minecraft26.3-Mods-Infrastructure-local4.zip"',f'href="{candidate["package"]}"',1)
page=re.sub(r'下载最新完整包 · [0-9.]+ MiB',f'下载最新完整包 · {candidate["package_bytes"]/1048576:.1f} MiB',page,count=1)
old_description='IC2 Infrastructure local4 支持保留基岩并清理基岩缝，新增六向自动出货与可选废料清单，界面分开采和出货两页。保留盾构机实体处理、生活与战斗助手、暮色 local7、IC2 local31 和八首唱片；其余 13 个模组与上一完整包一致。'
assert old_description in page
page=page.replace(old_description,'助手升级至 local2，修复刷怪塔只露脚的小口子无法自动攻击，增加默认关闭的隔墙攻击开关。基建 local4、暮色 local7、IC2 local31 和八首唱片等其他 13 个模组原样保留。')
page=re.sub(r'<section><h2>助手怎么用</h2>.*?</section>',
    '<section><h2>助手怎么用</h2><p>右 Shift 开启自动攻击，露脚口不需要开启隔墙攻击。要攻击完全被墙挡住的目标，进入“参数 → 攻击设置…”开启“隔墙攻击”，并按需调整隔墙距离。默认关闭，距离同时受总攻击距离限制；是否命中仍由服务器决定。</p><p>自动钓鱼、自动吃饭及手动操作优先规则保留，宠物和命名生物保护保留。设置保存，但重新进入世界需手动开启自动功能。</p></section>',page,count=1,flags=re.S)
row=next(r for r in candidate['mods'] if r['file'].startswith('mods/client-utilities-'));jar=Path(row['file']).name
page=page.replace('href="client-utilities-neoforge-26.3.0-local.1.jar" download>生活与战斗助手 local1',f'href="{jar}" download>生活与战斗助手 local2')
page=page.replace('<section><h2>历史版本</h2>','<section><h2>历史版本</h2><p><a href="Minecraft26.3-Mods-Infrastructure-local4.zip" download>此前十四模组基建 local4 完整包</a></p>')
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
