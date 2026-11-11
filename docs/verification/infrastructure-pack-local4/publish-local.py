"""Publish the verified bundle to the existing LAN directory and verify full HTTP bytes."""
from pathlib import Path
import hashlib,json,re,shutil,urllib.request
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).parent
candidate=ROOT/'.local/infrastructure-pack-local4/candidate.lock.json'
lock=json.loads(candidate.read_text());name=lock['package']
public=ROOT/'.local/packaging-lan/public'
assert json.loads((ROOT/'pack/mods.lock.json').read_text())['package']=='Minecraft26.3-Mods-Infrastructure-local3.zip'
archive=ROOT/'pack/history/mods-infrastructure-local3.lock.json'
assert not archive.exists()
archive.write_bytes((ROOT/'pack/mods.lock.json').read_bytes())
shutil.copy2(ROOT/'.local/releases'/name,public/name)
jar=ROOT/'mods/infrastructure/build/libs/ic2-infrastructure-26.3.0-local.4.jar'
shutil.copy2(jar,public/jar.name)
page=public/'index.html';original=page.read_text();(ROOT/'.local/infrastructure-pack-local4/index-before.html').write_text(original)
new=original.replace('最新完整包 · IC2 Infrastructure local3','最新完整包 · IC2 Infrastructure local4').replace('href="Minecraft26.3-Mods-Infrastructure-local3.zip" download','href="'+name+'" download',1)
new=new.replace('IC2 Infrastructure local3 加入独立 3×3 与矩形轨道爆破矿机。盾构机前进时遇到普通生物会停车处理，玩家、命名生物和宠物仍受保护。保留生活与战斗助手、暮色 local7、IC2 local31 和八首唱片。','IC2 Infrastructure local4 支持保留基岩并清理基岩缝，新增六向自动出货与可选废料清单，界面分开采和出货两页。保留盾构机实体处理、生活与战斗助手、暮色 local7、IC2 local31 和八首唱片；其余 13 个模组与上一完整包一致。')
new=new.replace('<section><h2>历史版本</h2>','<section><h2>历史版本</h2><p><a href="Minecraft26.3-Mods-Infrastructure-local3.zip" download>此前十四模组基建 local3 完整包</a></p>')
new=new.replace('<section><h2>单独下载</h2>','<section><h2>单独下载</h2><p><a href="'+jar.name+'" download>基建扩展 local4 · 单独 JAR</a></p>')
page.write_text(new)
sums=public/'SHA256SUMS.txt'
sums.write_text(sums.read_text()+lock['package_sha256']+'  '+name+'\n'+hashlib.sha256(jar.read_bytes()).hexdigest()+'  '+jar.name+'\n')
(ROOT/'pack/mods.lock.json').write_bytes(candidate.read_bytes())
results=[]
for file in ['',name,jar.name,'SHA256SUMS.txt','Minecraft26.3-Mods-Infrastructure-local3.zip']:
 url='http://192.168.1.6:8778/'+file
 with urllib.request.urlopen(url,timeout=45) as response: data=response.read();status=response.status
 local=public/(file or 'index.html')
 assert status==200 and data==local.read_bytes(),url
 if not file: assert re.search(r'href="([^"]+\.zip)"',data.decode()).group(1)==name
 results.append({'url':url,'status':status,'bytes':len(data),'sha256':hashlib.sha256(data).hexdigest()})
(HERE/'download.json').write_text(json.dumps(results,indent=2)+'\n')
(HERE/'index.html').write_text(new)
print('Verified complete download, standalone JAR, historical bundle, checksums and latest homepage link.')
