"""Replace only Client Utilities in the locked Infrastructure-local4 full bundle."""
from pathlib import Path
import hashlib,io,json,shutil,subprocess,zipfile
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
BASE=ROOT/'.local/client-utilities-local2';NAME='Minecraft26.3-Mods-Utilities-local2'
sha=lambda b:hashlib.sha256(b).hexdigest()
old=json.loads((HERE/'base.lock.json').read_text());assert old==json.loads((ROOT/'pack/mods.lock.json').read_text())
assert old['package']=='Minecraft26.3-Mods-Infrastructure-local4.zip'
assert len(json.loads((HERE/'geometry.json').read_text()))==17
assert len(json.loads((HERE/'scenarios.json').read_text()))==20
assert len(json.loads((HERE/'ui-events.json').read_text()))==9
assert json.loads((HERE/'restart-check.json').read_text())['passed']
previous=ROOT/'.local/releases'/old['package'];assert sha(previous.read_bytes())==old['package_sha256']
entries={}
with zipfile.ZipFile(previous) as z:
    for n in z.namelist():
        rel=n.split('/',1)[1]
        if rel in ['mods-manifest.json','SHA256SUMS.txt','安装说明.md','安装说明.txt']:continue
        if rel.startswith(('mods/client-utilities-','sources/client-utilities-')):continue
        entries[rel]=z.read(n)
unchanged=[r for r in old['mods'] if not r['file'].startswith('mods/client-utilities-')];assert len(unchanged)==13
for r in unchanged:assert len(entries[r['file']])==r['bytes'] and sha(entries[r['file']])==r['sha256']
jar=ROOT/'mods/client-utilities/build/libs/client-utilities-neoforge-26.3.0-local.2.jar';data=jar.read_bytes();entries['mods/'+jar.name]=data
with zipfile.ZipFile(io.BytesIO(data)) as z:
    assert z.testzip() is None;assert not any('Probe' in n or 'Test' in n for n in z.namelist())
mods=sorted(unchanged+[{'file':'mods/'+jar.name,'bytes':len(data),'sha256':sha(data)}],key=lambda r:r['file'])
tested=json.loads((HERE/'client-mods-after.json').read_text())
assert {Path(r['file']).name:r['sha256'] for r in mods}=={r['file']:r['sha256'] for r in tested}
commit=subprocess.check_output(['git','rev-parse','HEAD'],text=True).strip()
assert subprocess.check_output(['git','show',commit+':mods/client-utilities/gradle.properties'],text=True).endswith('mod_version=26.3.0-local.2\n')
assert not subprocess.check_output(['git','diff','HEAD','--','mods/client-utilities'],text=True)
source=subprocess.check_output(['git','archive','--format=zip',commit,'mods/client-utilities']);entries['sources/client-utilities-local2-source.zip']=source
manifest=json.loads(json.dumps(old));manifest.update(package=NAME+'.zip',mods=mods,source_commit=commit,base_source_commit=commit,
    source_state='Client Utilities local2 from the recorded source commit; all thirteen other JARs and their source archives preserved from Infrastructure-local4.',
    scope='Fourteen-mod copy-JAR bundle: exposed-hitbox targeting for mob-farm openings and optional wall attacks. Thirteen Infrastructure-local4 JARs unchanged.')
manifest['source_versions']['client_utilities']='26.3.0-local.2'
manifest['client_utilities'].update(version='26.3.0-local.2',commit=commit,source_archive_sha256=sha(source),through_walls_default=False)
for key in ['package_bytes','package_sha256']:manifest.pop(key,None)
entries['生活与战斗助手.md']=(ROOT/'mods/client-utilities/README.md').read_bytes()
entries['安装说明.md']='''# Minecraft 26.3 完整整合包 · Utilities local2

需要 Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25。

1. 正常退出游戏，备份存档。
2. 移出实例 mods 里相同模组的旧版 JAR，避免重复加载。
3. 把本包 mods 内全部 14 个 JAR 复制到实例 mods，再启动游戏。无需 CMD、PowerShell 或安装器。

本次只更新客户端助手 local2；保留 Infrastructure local4 的基岩缝清理、自动出货、废料样本及两页界面，IC2 local31、暮色 local7、八首唱片等其他 13 个模组原样。

刷怪塔只露出脚的口子现在无需开启隔墙即可识别。右 Shift → 参数 → 攻击设置… 可开启隔墙攻击，默认关闭；隔墙距离默认 3.5 格，同时受总攻击距离限制。参数保存，三个自动功能重进世界后仍关闭。详见“生活与战斗助手.md”。

助手仅客户端可选，服务器无需安装；基建扩展也可分别省略。全装 14 个、省略一个 13 个、两个都省略 12 个。独立物流仍另外提供。

保留原存档和配置，无需重建世界。不要在本包里混入旧助手 local1。光影独立可选，不含官方光影 ZIP；暮色 local7 仍有关闭实时阴影路径的既有兼容边界。完整包专服、Windows 原生及长期多人未完整验收。

旧内置盾构版升级到独立基建扩展，旧 ic2:boring_* 车辆、模块和车内物资不迁移；其他 IC2 内容和普通管壁保留。
'''.encode()
entries['mods-manifest.json']=(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n').encode()
entries['SHA256SUMS.txt']=''.join(f"{r['sha256']}  {r['file']}\n" for r in mods).encode()
out=ROOT/'.local/releases'/(NAME+'.zip')
with zipfile.ZipFile(out,'x',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
    for n,data in sorted(entries.items()):z.writestr(NAME+'/'+n,data)
with zipfile.ZipFile(out) as z:
    assert z.testzip() is None;assert not any('/saves/' in n or 'probe' in n.lower() or n.endswith(('.cmd','.ps1')) for n in z.namelist())
    clean=BASE/'干净安装/解压';z.extractall(clean)
target=BASE/'干净安装/实例/mods';target.mkdir(parents=True)
for r in mods:
    p=clean/NAME/r['file'];shutil.copy2(p,target/p.name);assert sha((target/p.name).read_bytes())==r['sha256']
assert len(list(target.glob('*.jar')))==14
manifest.update(package_bytes=out.stat().st_size,package_sha256=sha(out.read_bytes()))
(HERE/'candidate.lock.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n')
(HERE/'release.json').write_text(json.dumps({'package':str(out.relative_to(ROOT)),'bytes':out.stat().st_size,'sha256':manifest['package_sha256'],'mod_count':14,'unchanged_previous_jars':13,'source_commit':commit,'zip_integrity':True,'chinese_path_extract_and_copy':True,'production_mods_match_client_test':True},indent=2)+'\n')
print(out,manifest['package_sha256'])
