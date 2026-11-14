"""Replace only firearms in the locked fifteen-mod local19 delivery.

Run after the local20 source commit and final production-client verification.
This creates a candidate archive/lock only; it does not publish or update pack/.
"""
from pathlib import Path
import hashlib
import io
import json
import shutil
import subprocess
import zipfile

ROOT = Path(__file__).resolve().parents[3]
HERE = Path(__file__).resolve().parent
BASE = ROOT / '.local/carbine-local20'
NAME = 'Minecraft26.3-Mods-Firearms-local20'
VERSION = '26.3.0-local.20'
sha = lambda data: hashlib.sha256(data).hexdigest()

old = json.loads((HERE / 'base.lock.json').read_text())
assert old['mod_count'] == 15 and old['package'] == 'Minecraft26.3-Mods-Firearms-local19.zip'
assert json.loads((ROOT / 'pack/mods.lock.json').read_text()) == old, 'The delivered baseline changed; review before packaging'
assert (HERE / 'client-results.json').exists() and (HERE / 'restart-results.json').exists(), 'Complete client and fresh-JVM checks first'
previous = ROOT / '.local/releases' / old['package']
assert sha(previous.read_bytes()) == old['package_sha256']
entries = {}
with zipfile.ZipFile(previous) as archive:
    assert archive.testzip() is None
    for name in archive.namelist():
        relative = name.split('/', 1)[1]
        if relative in ['mods-manifest.json', 'SHA256SUMS.txt', '安装说明.md', '安装说明.txt']:
            continue
        entries[relative] = archive.read(name)
for row in old['mods']:
    assert len(entries[row['file']]) == row['bytes']
    assert sha(entries[row['file']]) == row['sha256']

unchanged = [row for row in old['mods'] if not row['file'].startswith('mods/firearms-')]
assert len(unchanged) == 14
for name in list(entries):
    if name.startswith(('mods/firearms-', 'sources/firearms-')):
        del entries[name]
jar = ROOT / 'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.20.jar'
data = jar.read_bytes()
artifact = json.loads((HERE / 'artifact.json').read_text())
assert artifact['sha256'] == sha(data) and artifact['protocol'] == 11
assert artifact['client_used_final_JAR'] and artifact['other_fourteen_JARs_identical_to_local19']
entries['mods/' + jar.name] = data
mods = sorted(unchanged + [{'file': 'mods/' + jar.name, 'bytes': len(data), 'sha256': sha(data)}], key=lambda row: row['file'])
assert len(mods) == 15
for row in mods:
    with zipfile.ZipFile(io.BytesIO(entries[row['file']])) as archive:
        assert archive.testzip() is None
        assert not any('carbine_probe' in name or name.startswith('dev/firearms/test/') for name in archive.namelist())

# The production files must be exactly those used by the final full client run.
tested = json.loads((HERE / 'after-client-mods.json').read_text())
assert {Path(row['file']).name: row['sha256'] for row in mods} == {row['file']: row['sha256'] for row in tested}
assert {Path(row['file']).name: row['sha256'] for row in mods if not row['file'].startswith('mods/firearms-')} == {row['file']: row['sha256'] for row in tested if not row['file'].startswith('firearms-')}
commit = subprocess.check_output(['git', 'rev-parse', 'HEAD'], text=True).strip()
assert not subprocess.check_output(['git', 'status', '--porcelain', '--untracked-files=all', '--', 'mods/firearms'], text=True), 'Commit the complete firearms source first'
properties = subprocess.check_output(['git', 'show', commit + ':mods/firearms/gradle.properties'], text=True)
assert 'mod_version=' + VERSION in properties.splitlines(), 'HEAD must contain local20'
source = subprocess.check_output(['git', 'archive', '--format=zip', commit, 'mods/firearms'])
entries['sources/firearms-local20-source.zip'] = source
entries['卡宾枪使用说明.md'] = (HERE / 'installation.md').read_bytes()
entries['安装说明.md'] = (HERE / 'installation.md').read_bytes()
entries['licenses/Firearms-audio-provenance.json'] = (ROOT / 'mods/firearms/art/audio-source/provenance.json').read_bytes()
entries['licenses/Firearms-NOTICE.md'] = ('枪械源码与资源来自随包 sources/firearms-local20-source.zip。枪声使用用户提供的 GTA 素材，素材属于原权利人，来源见同目录 Firearms-audio-provenance.json。仅用于本次私人局域网内测，未公开发布。\n').encode()

manifest = json.loads(json.dumps(old))
manifest.update(package=NAME + '.zip', mods=mods, mod_count=15, source_commit=commit,
                base_source_commit=old['source_commit'], release_date='2026-11-13',
                scope='Fifteen-mod LAN test bundle: firearms local20 scales the complete reflex optic to 60 percent around the unchanged sight line, matching approximately 14 percent screen width at 16:9; adds a narrow rail riser and preserves shouldered framing; fourteen Firearms-local19 JARs unchanged.',
                source_state='Firearms local20 from recorded commit. Fourteen other production JARs and their existing source archives retained unchanged.')
manifest['source_versions']['firearms'] = VERSION
manifest['firearms'] = {'version': VERSION, 'source': 'mods/firearms', 'commit': commit,
                        'protocol': 11, 'source_archive_sha256': sha(source),
                        'distribution': 'private LAN playtest; user-supplied GTA sound attribution retained'}
for key in ['package_bytes', 'package_sha256']:
    manifest.pop(key, None)
entries['mods-manifest.json'] = (json.dumps(manifest, ensure_ascii=False, indent=2) + '\n').encode()
entries['SHA256SUMS.txt'] = ''.join(f"{row['sha256']}  {row['file']}\n" for row in mods).encode()

out = ROOT / '.local/releases' / (NAME + '.zip')
with zipfile.ZipFile(out, 'x', zipfile.ZIP_DEFLATED, compresslevel=6) as archive:
    for name, contents in sorted(entries.items()):
        archive.writestr(NAME + '/' + name, contents)
with zipfile.ZipFile(out) as archive:
    assert archive.testzip() is None
    assert not any('/saves/' in name or 'probe' in name.lower() or name.endswith(('.cmd', '.ps1')) for name in archive.namelist())
    assert len([name for name in archive.namelist() if '/mods/' in name and name.endswith('.jar')]) == 15
    archive.extractall(BASE / '干净安装/解压')
target = BASE / '干净安装/实例/mods'
target.mkdir(parents=True)
for row in mods:
    path = BASE / '干净安装/解压' / NAME / row['file']
    shutil.copy2(path, target / path.name)
    assert sha((target / path.name).read_bytes()) == row['sha256']
assert len(list(target.glob('*.jar'))) == 15
manifest.update(package_bytes=out.stat().st_size, package_sha256=sha(out.read_bytes()))
(HERE / 'candidate.lock.json').write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + '\n')
(HERE / 'release.json').write_text(json.dumps({'package': str(out.relative_to(ROOT)), 'bytes': out.stat().st_size,
    'sha256': manifest['package_sha256'], 'mod_count': 15, 'unchanged_previous_jars': 14,
    'source_commit': commit, 'zip_integrity': True, 'chinese_path_extract_and_copy': True,
    'production_runtime_matches_client_test': True}, indent=2) + '\n')
print(out, manifest['package_sha256'])
