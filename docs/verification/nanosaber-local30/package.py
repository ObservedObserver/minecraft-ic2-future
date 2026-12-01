"""Replace only IC2 in the latest thirteen-mod bundle; preserve licenses and other JARs."""
from pathlib import Path
import hashlib, json, shutil, zipfile
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
NAME='Minecraft26.3-Mods-NanoSaber-local30'
old=json.loads((ROOT/'pack/mods.lock.json').read_text())
assert old['package']=='Minecraft26.3-Mods-Music-local5.zip'
previous=ROOT/'.local/releases'/old['package']
sha=lambda data:hashlib.sha256(data).hexdigest()
assert sha(previous.read_bytes())==old['package_sha256']
jar=ROOT/'mods/ic2/build/libs/ic2-neoforge-26.3.0-local.30.jar'
entries={}
with zipfile.ZipFile(previous) as z:
    for name in z.namelist():
        rel=name.split('/',1)[1]
        if rel in ['mods-manifest.json','SHA256SUMS.txt']:continue
        entries[rel]=z.read(name)
for row in old['mods']:assert sha(entries[row['file']])==row['sha256']
manifest=json.loads(json.dumps(old))
manifest.update(package=NAME+'.zip',release_date='2026-11-10',source_commit=None,
    source_state='IC2 local30 nano-saber idle timer fix built from the current working tree; no source commit created.',
    scope='Thirteen-mod copy-JAR bundle: IC2 local30 restores nano-saber idle energy consumption; other twelve Music-local5 JARs unchanged.')
manifest['source_versions']['ic2']='26.3.0-local.30'
for key in ['package_bytes','package_sha256']:manifest.pop(key,None)
for i,row in enumerate(manifest['mods']):
    if Path(row['file']).name.startswith('ic2-neoforge-'):
        del entries[row['file']]
        manifest['mods'][i]={'file':'mods/'+jar.name,'bytes':jar.stat().st_size,'sha256':sha(jar.read_bytes())}
entries['mods/'+jar.name]=jar.read_bytes()
instructions=entries['安装说明.txt'].decode()
instructions=instructions.replace('本次新增唱片模组 local5，内置八首完整曲目，其余十二个模组与 Infrastructure-local1 完全一致。',
    '本次升级 IC2 至 local30，修复纳米剑开机待机不耗电；其余十二个模组与 Music-local5 完全一致。\n纳米剑开机时，快捷栏每 16 tick 扣 64 EU，背包每 64 tick 扣 16 EU；不用时右击关闭。普通攻击仍为每次 400 EU。\n唱片模组 local5 保留八首完整曲目。')
instructions=instructions.replace('原有 IC2 local29 + 可选 IC2 Infrastructure local1 保持。','IC2 local30 + 可选 IC2 Infrastructure local1，扩展保持原字节。')
entries['安装说明.txt']=instructions.encode()
entries['纳米剑修复说明.md']='''# IC2 local30 纳米剑待机修复

修复开机状态下待机计时丢失，恢复原来的耗电值。正常 20 TPS 下，快捷栏包括手持与未选中位置约 80 EU/秒，背包约 5 EU/秒。不用时右击关闭；关闭后不扣待机电。普通命中仍为 400 EU/次，满电容量仍为 160000 EU。

计时随物品保存，移动位置、保存重启不会丢失。旧纳米剑直接兼容，不需要重新合成。
退出游戏，移出旧版 IC2 JAR，将本包 mods 中全部 13 个 JAR 复制到实例 mods。可选省略 IC2 Infrastructure，剩余 12 个照常安装。无需 CMD 或 PowerShell。其余十二个模组与 Music-local5 包字节相同，八首唱片全部保留。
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
    clean=ROOT/'.local/nanosaber-local30/干净安装/解压';z.extractall(clean)
target=ROOT/'.local/nanosaber-local30/干净安装/实例/mods';target.mkdir(parents=True)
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
