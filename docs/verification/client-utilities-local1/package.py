"""Build a full copy-JAR release from verified artifacts; do not rebuild unrelated modules."""
from pathlib import Path
import hashlib,io,json,shutil,zipfile
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
NAME='Minecraft26.3-Mods-Utilities-local1';BASE=ROOT/'.local/client-utilities';sha=lambda b:hashlib.sha256(b).hexdigest()
old=json.loads((ROOT/'pack/mods.lock.json').read_text());assert old['package']=='Minecraft26.3-Mods-Biome-local31.zip'
previous=ROOT/'.local/releases'/old['package'];assert sha(previous.read_bytes())==old['package_sha256']
assert len(json.loads((HERE/'scenarios.json').read_text()))==20
assert json.loads((HERE/'restart-check.json').read_text())['passed']
entries={}
with zipfile.ZipFile(previous) as z:
    for n in z.namelist():
        rel=n.split('/',1)[1]
        if not rel.startswith('mods/') and rel not in ['mods-manifest.json','SHA256SUMS.txt']:entries[rel]=z.read(n)
manifest=json.loads(json.dumps(old));manifest.update(package=NAME+'.zip',mod_count=14,release_date='2026-11-10',source_commit=None,
    source_state='Client Utilities local1 sources included in the ZIP; Twilight Forest local7 from verified commit 57604364; twelve other artifacts preserved from Biome-local31.',
    scope='Fourteen-mod copy-JAR bundle: optional client fishing/combat/eating helper and verified Twilight Forest local7 nighttime visual patch; twelve Biome-local31 JARs unchanged.')
manifest['source_versions'].update(client_utilities='26.3.0-local.1',twilightforest='4.9-local.7')
manifest['client_utilities']={'source':'mods/client-utilities','license':'GPL-3.0-only','side':'client','optional':True,'default_enabled':False,'menu':'Right Shift'}
for k in ['package_bytes','package_sha256']:manifest.pop(k,None)
manifest['mods']=[]
for r in json.loads((HERE/'client-mods.json').read_text()):
    p=BASE/'client/mods'/r['file'];data=p.read_bytes();assert sha(data)==r['sha256'];entries['mods/'+p.name]=data
    with zipfile.ZipFile(io.BytesIO(data)) as z:
        assert z.testzip() is None
        if p.name.startswith('client-utilities-'):assert not any('Probe' in n or 'CoordinationTest' in n for n in z.namelist())
    manifest['mods'].append(dict(r,file='mods/'+r['file']))
unchanged=[r for r in manifest['mods'] if r in old['mods']];assert len(unchanged)==12
entries['安装说明.txt']='''Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25
生活与战斗助手 local1 完整整合包（14 个 JAR）

1. 正常退出游戏，备份存档。
2. 将同模组旧版 JAR 移出实例 mods 文件夹，避免重复加载。
3. 将本包 mods 内全部 14 个 JAR 复制到实例 mods 文件夹。
4. 启动 NeoForge 26.3.0.83。无需 CMD、PowerShell 或安装器。

右 Shift 打开“生活与战斗助手”，按需开启自动钓鱼、自动攻击、自动吃饭。
默认全部关闭，退出/重连后仍关闭；参数会保存。更多说明见“生活与战斗助手.md”。
助手是可选客户端模组；不需要时可省略 client-utilities JAR，服务器不必安装。
IC2 Infrastructure 基建扩展也可单独省略。都安装是 14 个，省略一个是 13 个，两者都省略是 12 个。

本包保留 IC2 local31 群系/纳米剑修复和八首唱片，另汇入已验收的暮色 local7 夜间视觉补丁。
暮色补丁需要服务器提供新版维度数据；Complementary Reimagined r5.9.3 实时阴影开启路径已验证。
关闭实时阴影的光影路径尚未覆盖。光影包不包含在本 ZIP 内，也不是安装前置条件。

自动功能仅发起正常交互，伤害、掉落和进食结果仍由服务器决定。
完整包专服仍有暮色已有问题；本次不宣称完整包专服可用。Windows 原生输入未实测。
从旧内置盾构版升级，旧 ic2:boring_* 车辆、模块及车内物资不迁移；其他 IC2 内容和普通管壁保留。
独立物流仍单独提供，不在本包内。
'''.encode()
entries['生活与战斗助手.md']=(ROOT/'mods/client-utilities/README.md').read_bytes()
entries['暮色夜间补丁.md']='''# 暮色 local7 夜间视觉补丁

维度中显式声明太阳角 180°、月亮角 0°。保持天空光等级、刷怪、时钟、IC2 夜视和游戏进度规则。
已验证 Complementary Reimagined r5.9.3 开启实时阴影的路径；关闭实时阴影时仍受 Iris 固定 worldTime=0 的限制，不承诺覆盖全部光影设置。
这是维度数据修复，联机时服务器也须使用新版暮色。没有修改官方光影 ZIP。
'''.encode()
for name in ['LICENSE','NOTICE.md']:entries['licenses/Client-Utilities-'+name]=(ROOT/'mods/client-utilities'/name).read_bytes()
source=io.BytesIO()
with zipfile.ZipFile(source,'w',zipfile.ZIP_DEFLATED) as z:
    project=ROOT/'mods/client-utilities'
    for p in sorted(project.rglob('*')):
        if not p.is_file() or any(part in ['build','.gradle'] or part.startswith('run-') for part in p.relative_to(project).parts):continue
        z.write(p,'client-utilities/'+str(p.relative_to(project)))
entries['sources/client-utilities-local1-source.zip']=source.getvalue()
manifest['client_utilities']['source_archive_sha256']=sha(source.getvalue())
entries['mods-manifest.json']=(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n').encode()
entries['SHA256SUMS.txt']=''.join(f"{r['sha256']}  {r['file']}\n" for r in manifest['mods']).encode()
out=ROOT/'.local/releases'/(NAME+'.zip');assert not out.exists(), 'Preserve prior releases'
with zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
    for n,data in sorted(entries.items()):z.writestr(NAME+'/'+n,data)
with zipfile.ZipFile(out) as z:
    assert z.testzip() is None;assert not any('/saves/' in n or 'probe' in n.lower() or n.endswith(('.cmd','.ps1')) for n in z.namelist())
    clean=BASE/'干净安装-final/解压';z.extractall(clean)
target=BASE/'干净安装-final/实例/mods';target.mkdir(parents=True)
for r in manifest['mods']:
    p=clean/NAME/r['file'];shutil.copy2(p,target/p.name);assert sha((target/p.name).read_bytes())==r['sha256']
assert len(list(target.glob('*.jar')))==14
manifest.update(package_bytes=out.stat().st_size,package_sha256=sha(out.read_bytes()))
(HERE/'candidate.lock.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n')
(HERE/'release.json').write_text(json.dumps({'package':str(out.relative_to(ROOT)),'bytes':out.stat().st_size,'sha256':manifest['package_sha256'],'mod_count':14,'unchanged_previous_jars':12,'zip_integrity':True,'chinese_path_extract_and_copy':True,'production_mods_match_client_test':True},indent=2)+'\n')
print(out,out.stat().st_size,manifest['package_sha256'])
