"""Replace only IC2 in the latest thirteen-mod bundle; preserve licenses and other JARs."""
from pathlib import Path
import hashlib, json, shutil, zipfile
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
NAME='Minecraft26.3-Mods-Biome-local31'
old=json.loads((ROOT/'pack/mods.lock.json').read_text())
assert old['package']=='Minecraft26.3-Mods-NanoSaber-local30.zip'
previous=ROOT/'.local/releases'/old['package']
sha=lambda data:hashlib.sha256(data).hexdigest()
assert sha(previous.read_bytes())==old['package_sha256']
jar=ROOT/'mods/ic2/build/libs/ic2-neoforge-26.3.0-local.31.jar'
entries={}
with zipfile.ZipFile(previous) as z:
    for name in z.namelist():
        rel=name.split('/',1)[1]
        if rel in ['mods-manifest.json','SHA256SUMS.txt']:continue
        entries[rel]=z.read(name)
for row in old['mods']:assert sha(entries[row['file']])==row['sha256']
manifest=json.loads(json.dumps(old))
manifest.update(package=NAME+'.zip',release_date='2026-11-10',source_commit=None,
    source_state='IC2 local31 biome classification repair built from the current working tree; no source commit created.',
    scope='Thirteen-mod copy-JAR bundle: IC2 local31 restores biome classifications and crop bonuses; other twelve NanoSaber-local30 JARs unchanged.')
manifest['source_versions']['ic2']='26.3.0-local.31'
for key in ['package_bytes','package_sha256']:manifest.pop(key,None)
for i,row in enumerate(manifest['mods']):
    if Path(row['file']).name.startswith('ic2-neoforge-'):
        del entries[row['file']]
        manifest['mods'][i]={'file':'mods/'+jar.name,'bytes':jar.stat().st_size,'sha256':sha(jar.read_bytes())}
entries['mods/'+jar.name]=jar.read_bytes()
instructions=entries['安装说明.txt'].decode()
instructions=instructions.replace('本次升级 IC2 至 local30，修复纳米剑开机待机不耗电；其余十二个模组与 Music-local5 完全一致。',
    '本次升级 IC2 至 local31，恢复作物群系加成和相关冷热机制；其余十二个模组与 NanoSaber-local30 完全一致。纳米剑待机耗电修复保留。')
instructions=instructions.replace('IC2 local30 + 可选 IC2 Infrastructure local1','IC2 local31 + 可选 IC2 Infrastructure local1')
entries['安装说明.txt']=instructions.encode()
entries['群系机制修复说明.md']='''# IC2 local31 群系机制修复

恢复作物群系类型识别。沼泽和丛林恢复原有加成，森林和蘑菇群系恢复养分加成。群系分类使用当前公共标签；蘑菇岛默认没有湿润标签，不凭旧攻略额外增加湿润加成。

多种加成取最高值且不低于 0，不相加，不新增负面惩罚。水分/肥料库存、土层和空气质量规则不改。暮色分类只加入 IC2 自己的标签，不改全局群系标签或生物生成。没有暮色时也可正常加载。

同时恢复既有的太阳能蒸馏器冷热周期、蒸汽发生器环境温度、沙地太阳能天气规则和食人花沼泽/山地生长修正。旧存档可继续使用，群系与地形不重生成。已有蒸馏器会在加载时重新确定周期，更新前正常退出游戏再替换模组。

保留 local30 纳米剑待机耗电修复、八首唱片及全部既有内容。退出游戏，移出同模组旧版 JAR，将本包全部 13 个 JAR 复制到 mods。可选省略 IC2 Infrastructure，剩余 12 个照常安装。无需 CMD 或 PowerShell。
'''.encode()
entries['mods-manifest.json']=(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n').encode()
entries['SHA256SUMS.txt']=''.join(f"{r['sha256']}  {r['file']}\n" for r in manifest['mods']).encode()
assert len([n for n in entries if n.startswith('mods/') and n.endswith('.jar')])==13
output=ROOT/'.local/releases'/(NAME+'.zip');assert not output.exists()
with zipfile.ZipFile(output,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=6) as z:
    for rel,data in sorted(entries.items()):z.writestr(NAME+'/'+rel,data)
with zipfile.ZipFile(output) as z:
    assert z.testzip() is None
    assert not any('/saves/' in n or 'probe' in n.lower() or n.endswith(('.cmd','.ps1')) for n in z.namelist())
    clean=ROOT/'.local/biome-local31/干净安装/解压';z.extractall(clean)
target=ROOT/'.local/biome-local31/干净安装/实例/mods';target.mkdir(parents=True)
for row in manifest['mods']:
    src=clean/NAME/row['file'];dst=target/src.name;shutil.copy2(src,dst)
    assert sha(dst.read_bytes())==row['sha256']
    with zipfile.ZipFile(dst) as z:assert z.testzip() is None
assert len(list(target.glob('*.jar')))==13
manifest.update(package_bytes=output.stat().st_size,package_sha256=sha(output.read_bytes()))
(HERE/'candidate.lock.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n')
(HERE/'release.json').write_text(json.dumps({'package':str(output.relative_to(ROOT)),'bytes':output.stat().st_size,
    'sha256':manifest['package_sha256'],'mod_count':13,'unchanged_previous_jars':12,
    'zip_integrity':True,'chinese_path_extract_and_copy':True,'mods':manifest['mods']},ensure_ascii=False,indent=2)+'\n')
print(output,output.stat().st_size,manifest['package_sha256'])
