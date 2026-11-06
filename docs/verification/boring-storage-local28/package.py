"""Build the copy-JAR eleven-mod local28 bundle from verified inputs, then advance the lock."""
from pathlib import Path
import hashlib, io, json, shutil, subprocess, zipfile
ROOT=Path(__file__).resolve().parents[3]
HERE=Path(__file__).resolve().parent
NAME='Minecraft26.3-Mods-Boring-local28'
old_lock_path=ROOT/'pack/mods.lock.json'
old=json.loads(old_lock_path.read_text())
assert old['package']=='Minecraft26.3-Mods-Boring-local27.zip'
old_zip=ROOT/'.local/releases'/old['package']
assert hashlib.sha256(old_zip.read_bytes()).hexdigest()==old['package_sha256']
jar=ROOT/'mods/ic2/build/libs/ic2-neoforge-26.3.0-local.28.jar'
artifact=json.loads((HERE/'artifact.json').read_text())
assert hashlib.sha256(jar.read_bytes()).hexdigest()==artifact['sha256']
assert (ROOT/'.local/boring-storage/client/mods'/jar.name).read_bytes()==jar.read_bytes()
manifest=json.loads(json.dumps(old))
manifest.update(package=NAME+'.zip',source_commit=subprocess.check_output(['git','rev-parse','HEAD'],cwd=ROOT,text=True).strip(),release_date='2026-11-05',
    scope='Complete eleven-mod copy-JAR bundle; IC2 local28 tabbed assembly/cargo/lining UI, independent 54/108 cargo and 27/54 lining storage, legacy inventory migration and attended automatic driving. Other ten JARs unchanged.')
manifest['source_versions']['ic2']='26.3.0-local.28'
for key in ['package_bytes','package_sha256']:manifest.pop(key,None)
for row in manifest['mods']:
    if Path(row['file']).name.startswith('ic2-'):
        row.update(file='mods/'+jar.name,bytes=jar.stat().st_size,sha256=artifact['sha256'])
entries={}
with zipfile.ZipFile(old_zip) as z:
    for name in z.namelist():
        relative=name.split('/',1)[1]
        if relative.startswith('mods/ic2-') or relative in ['mods-manifest.json','SHA256SUMS.txt','安装说明.txt','盾构机使用说明.md']:continue
        entries[relative]=z.read(name)
entries['mods/'+jar.name]=jar.read_bytes()
entries['盾构机使用说明.md']=(HERE/'使用说明.md').read_bytes()
entries['安装说明.txt']='''Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25

退出游戏，移出同模组旧版 JAR，将 mods 内全部 11 个 JAR 复制到游戏实例 mods 文件夹。
不需要 CMD、PowerShell、附加数据包或配置。光影单独管理。

本包更新 IC2 至 local28，原界面入口不变，内部增加整车装配、核心货仓、管壁材料三个 Tab。
基础货仓 54 格，后部扩展后总计 108 格；独立管壁仓普通 27 格、扩容 54 格。
装配页勾选自动前进再点击驾驶，或坐上车后 F7 开关自动；S 取消并倒车，F8 停车装配。
缺料、满仓、盾头损坏、缺电、障碍等会关闭自动；下车、失焦、界面和断线也关闭，补料后须重新开启。
旧车物品可直接升级，独立材料选择和行走进度保存；扩容后的存档不要降回不认识新增槽位的旧 JAR。
其余十个 JAR 与 local27 字节相同，保留配方书和此前累计修改。
详细说明和扩容模块配方见盾构机使用说明.md。本版没有潜影盒自动打包。
'''.encode()
entries['mods-manifest.json']=(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n').encode()
entries['SHA256SUMS.txt']=''.join(f"{r['sha256']}  {r['file']}\n" for r in manifest['mods']).encode()
assert len([n for n in entries if n.endswith('.jar')])==11
assert not any(n.endswith(('.cmd','.ps1')) or 'probe' in n.lower() for n in entries)
unchanged=0
for row in manifest['mods']:
    data=entries[row['file']]
    assert len(data)==row['bytes'] and hashlib.sha256(data).hexdigest()==row['sha256']
    with zipfile.ZipFile(io.BytesIO(data)) as z:assert z.testzip() is None
    if not Path(row['file']).name.startswith('ic2-'):
        previous=next(r for r in old['mods'] if r['file']==row['file']);assert previous==row;unchanged+=1
output=ROOT/'.local/releases'/(NAME+'.zip')
assert not output.exists(), 'Do not overwrite a delivered artifact'
with zipfile.ZipFile(output,'w',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
    for relative,data in sorted(entries.items()):z.writestr(NAME+'/'+relative,data)
with zipfile.ZipFile(output) as z:
    assert z.testzip() is None
    clean=ROOT/'.local/boring-storage/干净安装/解压'
    z.extractall(clean)
    target=ROOT/'.local/boring-storage/干净安装/实例/mods';target.mkdir(parents=True,exist_ok=True)
    assert not list(target.glob('*.jar'))
    for row in manifest['mods']:
        src=clean/NAME/row['file'];dst=target/src.name;shutil.copy2(src,dst)
        assert hashlib.sha256(dst.read_bytes()).hexdigest()==row['sha256']
manifest.update(package_bytes=output.stat().st_size,package_sha256=hashlib.sha256(output.read_bytes()).hexdigest())
history=ROOT/'pack/history/mods-boring-local27.lock.json'
assert not history.exists();shutil.copy2(old_lock_path,history)
old_lock_path.write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n')
record={'package':str(output.relative_to(ROOT)),'bytes':manifest['package_bytes'],'sha256':manifest['package_sha256'],
    'mod_count':11,'unchanged_other_jars':unchanged,'source_commit':manifest['source_commit'],
    'all_mod_hashes_match':True,'zip_integrity':True,'chinese_path_extract_and_copy':True,'scripts_or_probes':False,'mods':manifest['mods']}
(HERE/'release.json').write_text(json.dumps(record,ensure_ascii=False,indent=2)+'\n')
print(json.dumps({k:v for k,v in record.items() if k!='mods'},ensure_ascii=False,indent=2))
