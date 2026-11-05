"""Package the verified eleven-mod copy-JAR delivery with retained licenses."""
from pathlib import Path
import hashlib
import json
import subprocess
import zipfile

ROOT = Path(__file__).resolve().parents[3]
HERE = Path(__file__).resolve().parent
RELEASE = ROOT / '.local/releases'
BASE = ROOT / '.local/recipe-discovery'
OLD = json.loads((ROOT / 'pack/history/mods-boring-local25.lock.json').read_text())
NAME = 'Minecraft26.3-Mods-RecipeBook-local26'
NEW = json.loads(json.dumps(OLD))
hashof = lambda data: hashlib.sha256(data).hexdigest()
replacements = {
    'ic2': ROOT / 'mods/ic2/build/libs/ic2-neoforge-26.3.0-local.26.jar',
    'packaging': ROOT / 'mods/packaging/build/libs/packaging-neoforge-26.3.0-local.3.jar',
    'teacraft': ROOT / 'mods/teacraft/build/libs/tea-craft-neoforge-26.3-1.4.19-local.3.jar',
}
def replacement_key(filename):
    for prefix, key in (('/ic2-', 'ic2'), ('/packaging-', 'packaging'), ('/tea-craft-', 'teacraft')):
        if prefix in filename:
            return key
    return None

NEW.update(package=NAME + '.zip', release_date='2026-11-05',
           source_commit=subprocess.check_output(['git', 'rev-parse', 'HEAD'], cwd=ROOT, text=True).strip(),
           scope='Complete eleven-mod copy-JAR bundle; material-based recipe-book discovery for IC2 local26, TeaCraft local3 and Packaging local3; other eight JARs unchanged.')
NEW.pop('package_bytes', None)
NEW.pop('package_sha256', None)
NEW['source_versions'].update(ic2='26.3.0-local.26', packaging='26.3.0-local.3', teacraft='1.4.19-local.3')
NEW['teacraft']['version'] = '1.4.19-local.3'
NEW['teacraft']['build'] += '; material-based recipe-book unlock advancements'
NEW['packaging']['version'] = '26.3.0-local.3'
NEW['packaging']['build'] += '; material-based recipe-book unlock advancements'
files = {}
with zipfile.ZipFile(RELEASE / OLD['package']) as bundle:
    for entry in bundle.namelist():
        rel = entry.split('/', 1)[1]
        if not rel or entry.endswith('/') or rel in ('mods-manifest.json', 'SHA256SUMS.txt', '安装说明.txt'):
            continue
        if any(rel == mod['file'] and replacement_key(rel) for mod in OLD['mods']):
            continue
        files[rel] = bundle.read(entry)
for mod in NEW['mods']:
    key = replacement_key(mod['file'])
    if key:
        jar = replacements[key]
        data = jar.read_bytes()
        mod.update(file='mods/' + jar.name, bytes=len(data), sha256=hashof(data))
        files[mod['file']] = data
    else:
        assert hashof(files[mod['file']]) == mod['sha256']
assert len([name for name in files if name.startswith('mods/') and name.endswith('.jar')]) == 11
files['安装说明.txt'] = '''Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25

把 mods 内全部 11 个 JAR 复制到游戏实例 mods 文件夹，移出同模组旧版，避免同时加载两个版本。
不需要 CMD、PowerShell、额外配置或数据包。不包含游戏本体、启动器和光影。保留原存档与已有可选光影配置。

本次更新 IC2 local26、TeaCraft 1.4.19-local.3、打包模组 local3，补齐 151 个配方的材料解锁条件。
获得任一种相关原料后，原版配方书就能显示对应配方，不必先手动合成一次。
旧存档可继续使用；若更新后背包里已有材料但尚未显示，重新拾取或移动一下材料。
配方书的“仅显示可合成”筛选仍会隐藏缺材料的配方，查看全部已解锁配方时请关闭此筛选。
原合成材料、数量、机器玩法与盾构机功能保留。其他八个 JAR 与 Boring-local25 包字节一致。
独立物流 local4 的 8 个配方也已修复，物流仍为单独试玩 JAR，不自动加入此十一模组包。

已在 macOS 隔离客户端验收原版库存触发、客户端配方同步和正常保存/JVM 重启。
Windows 原生和完整包独立专服未验收，原有暮色独立专服问题仍在。
'''.encode()
files['配方书修复说明.md'] = (HERE / '使用说明.md').read_bytes()
files['mods-manifest.json'] = (json.dumps(NEW, ensure_ascii=False, indent=2) + '\n').encode()
files['SHA256SUMS.txt'] = ''.join(hashof(data) + '  ' + path + '\n' for path, data in sorted(files.items())).encode()
path = RELEASE / (NAME + '.zip')
assert not path.exists(), f'Refusing to overwrite an existing delivery: {path}'
with zipfile.ZipFile(path, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as bundle:
    for name, data in sorted(files.items()):
        bundle.writestr(NAME + '/' + name, data)
NEW.update(package_bytes=path.stat().st_size, package_sha256=hashof(path.read_bytes()))
clean = BASE / '干净复制验收/mods'
clean.mkdir(parents=True, exist_ok=True)
with zipfile.ZipFile(path) as bundle:
    assert bundle.testzip() is None
    for mod in NEW['mods']:
        data = bundle.read(NAME + '/' + mod['file'])
        assert hashof(data) == mod['sha256']
        (clean / Path(mod['file']).name).write_bytes(data)
        assert data == (BASE / 'client' / mod['file']).read_bytes()
assert len(list(clean.glob('*.jar'))) == 11
assert len(list((BASE / 'client/mods').glob('*.jar'))) == 12  # Eleven production mods plus test probe.
(ROOT / 'pack/mods.lock.json').write_text(json.dumps(NEW, ensure_ascii=False, indent=2) + '\n')
(RELEASE / (NAME + '.zip.sha256')).write_text(NEW['package_sha256'] + '  ' + NAME + '.zip\n')
(HERE / 'release.json').write_text(json.dumps({
    'package': NEW['package'], 'bytes': NEW['package_bytes'], 'sha256': NEW['package_sha256'],
    'source_commit': NEW['source_commit'], 'mods': NEW['mods'], 'other_eight_jars_byte_identical': True,
    'clean_install_mod_count': 11, 'client_jars_identical': True, 'windows_native_tested': False,
}, ensure_ascii=False, indent=2) + '\n')
print(path)
print(NEW['package_sha256'])
