"""Repackage the exact 14 production JARs verified by the local4 client run."""

import hashlib
import io
import json
from pathlib import Path
import shutil
import subprocess
import zipfile


ROOT = Path(__file__).resolve().parents[3]
WORK = ROOT / '.local/infrastructure-pack-local4'
RELEASES = ROOT / '.local/releases'
NAME = 'Minecraft26.3-Mods-Infrastructure-local4'
PREVIOUS = 'Minecraft26.3-Mods-Infrastructure-local3.zip'
ADDON = 'ic2-infrastructure-26.3.0-local.4.jar'
SOURCE_COMMIT = '4e1c033f'


def sha(data):
    return hashlib.sha256(data).hexdigest()


def encode_json(value):
    return (json.dumps(value, ensure_ascii=False, indent=2) + '\n').encode()


def main():
    previous_lock = ROOT / 'pack/history/mods-infrastructure-local3.lock.json'
    if not previous_lock.exists():
        previous_lock = ROOT / 'pack/mods.lock.json'
    manifest = json.loads(previous_lock.read_bytes())
    assert manifest['package'] == PREVIOUS
    previous_zip = RELEASES / PREVIOUS
    assert sha(previous_zip.read_bytes()) == manifest.pop('package_sha256')
    assert previous_zip.stat().st_size == manifest.pop('package_bytes')

    proof = ROOT / 'docs/verification/quarry-operations-local4'
    tested = json.loads((proof / 'client-mods-functional.json').read_bytes())
    tested.pop('quarry-probe.jar')
    delivery = json.loads((proof / 'delivery.json').read_bytes())['jar']
    addon = (ROOT / delivery['file']).read_bytes()
    assert len(addon) == delivery['bytes'] and sha(addon) == delivery['sha256'] == tested[ADDON]

    entries = {}
    with zipfile.ZipFile(previous_zip) as previous:
        for name in previous.namelist():
            relative = name.split('/', 1)[1]
            if relative in {'mods-manifest.json', 'SHA256SUMS.txt', '安装说明.txt'}:
                continue
            if relative.startswith('mods/ic2-infrastructure-'):
                continue
            if relative.startswith('sources/ic2-infrastructure-'):
                continue
            entries[relative] = previous.read(name)

    unchanged = [row for row in manifest['mods'] if not row['file'].startswith('mods/ic2-infrastructure-')]
    assert len(unchanged) == 13
    assert all(len(entries[row['file']]) == row['bytes'] and sha(entries[row['file']]) == row['sha256']
               for row in unchanged)
    entries['mods/' + ADDON] = addon
    production = {Path(path).name: sha(data) for path, data in entries.items() if path.startswith('mods/')}
    assert production == tested and len(production) == 14

    source = subprocess.check_output(
        ['git', 'archive', '--format=zip', SOURCE_COMMIT, 'mods/infrastructure'], cwd=ROOT)
    with zipfile.ZipFile(io.BytesIO(source)) as archive:
        assert archive.testzip() is None
        assert 'mods/infrastructure/gradle/wrapper/gradle-wrapper.jar' in archive.namelist()
    entries['sources/ic2-infrastructure-local4-source.zip'] = source
    entries['安装说明.md'] = (Path(__file__).parent / 'install.md').read_bytes()
    entries['爆破矿机使用说明.md'] = (ROOT / 'docs/design/blast-quarry/implementation.md').read_bytes()
    entries['盾构机实体处理.md'] = (ROOT / 'docs/design/boring-contact.md').read_bytes()

    manifest.update(
        package=NAME + '.zip',
        scope='Fourteen-mod copy-JAR bundle with Infrastructure local4, including bedrock gap clearing, automatic output, waste samples and quarry UI. Thirteen Infrastructure-local3 JARs are unchanged.',
        source_state='Infrastructure local4 from 4e1c033f. Other production JARs and their source provenance are inherited from Infrastructure-local3. All 14 match the local4 integrated-client run.',
        ic2_infrastructure={
            'source': 'mods/infrastructure',
            'commit': subprocess.check_output(['git', 'rev-parse', SOURCE_COMMIT], cwd=ROOT, text=True).strip(),
            'version': '26.3.0-local.4',
            'license': 'AGPL-3.0-only',
            'optional': True,
            'requires': 'locally maintained IC2 26.3.0-local.29 or newer',
            'source_archive_sha256': sha(source),
        },
    )
    manifest['source_versions']['ic2_infrastructure'] = '26.3.0-local.4'
    manifest['mods'] = sorted(unchanged + [dict(delivery, file='mods/' + ADDON)], key=lambda row: row['file'])
    entries['mods-manifest.json'] = encode_json(manifest)
    entries['SHA256SUMS.txt'] = ''.join(f"{row['sha256']}  {row['file']}\n" for row in manifest['mods']).encode()

    for path, data in entries.items():
        assert '/saves/' not in path and 'probe' not in path.lower() and not path.endswith(('.cmd', '.ps1'))
        if path.startswith('mods/'):
            with zipfile.ZipFile(io.BytesIO(data)) as jar:
                assert jar.testzip() is None
                if path == 'mods/' + ADDON:
                    assert not any('gametest' in name.lower() or 'probe' in name.lower() for name in jar.namelist())

    WORK.mkdir(parents=True, exist_ok=True)
    output = RELEASES / manifest['package']
    with zipfile.ZipFile(output, 'x', zipfile.ZIP_DEFLATED, compresslevel=6) as bundle:
        for path, data in sorted(entries.items()):
            bundle.writestr(NAME + '/' + path, data)
    extracted = WORK / '干净安装/解压'
    target = WORK / '干净安装/实例/mods'
    target.mkdir(parents=True)
    with zipfile.ZipFile(output) as bundle:
        assert bundle.testzip() is None
        bundle.extractall(extracted)
    for jar in (extracted / NAME / 'mods').glob('*.jar'):
        shutil.copy2(jar, target / jar.name)
    assert {jar.name: sha(jar.read_bytes()) for jar in target.glob('*.jar')} == tested

    manifest.update(package_bytes=output.stat().st_size, package_sha256=sha(output.read_bytes()))
    (WORK / 'candidate.lock.json').write_bytes(encode_json(manifest))
    print(output, manifest['package_bytes'], manifest['package_sha256'])


if __name__ == '__main__':
    main()
