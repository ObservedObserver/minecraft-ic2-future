"""Revise the complete pack's installation workflow without changing any mod JAR."""
from pathlib import Path
import hashlib
import json
import shutil
import zipfile

ROOT = Path(__file__).resolve().parents[3]
REPORT = Path(__file__).resolve().parent
BASE = ROOT / '.local/pack-local23-glow'
NAME = 'Minecraft26.3-Full-local23-r2'


def sha(data):
    return hashlib.sha256(data).hexdigest()


def main():
    old = json.loads((ROOT / 'pack/mods.lock.json').read_text())
    assert old['package'] == 'Minecraft26.3-Full-local23.zip'
    archive = ROOT / '.local/releases' / old['package']
    assert sha(archive.read_bytes()) == old['package_sha256']
    stage = BASE / NAME
    stage.mkdir(exist_ok=False)
    with zipfile.ZipFile(archive) as source:
        for name in source.namelist():
            if name.endswith('/'): continue
            relative = Path(*Path(name).parts[1:])
            target = stage / relative
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(source.read(name))
    manifest = json.loads(json.dumps(old))
    manifest.pop('package_sha256', None)
    manifest.update(package=NAME + '.zip', packaging_revision=2)
    manifest['installation'] = {
        'windows_entry': '安装整合包.cmd',
        'script': 'Install-Modpack.ps1',
        'includes_mods_and_shader_configuration': True,
        'official_shader_download_or_verified_local_reuse': True,
    }
    shutil.copyfile(ROOT / 'tools/Install-Modpack.ps1', stage / 'Install-Modpack.ps1')
    shutil.copyfile(ROOT / 'tools/Install-IC2OreGlow.ps1', stage / 'Install-IC2OreGlow.ps1')
    cmd = (ROOT / 'tools/Install-Modpack.cmd').read_text()
    (stage / '安装整合包.cmd').write_bytes(cmd.replace('\r\n', '\n').replace('\n', '\r\n').encode('ascii'))
    shutil.copyfile(REPORT / '安装说明.md', stage / '安装说明.md')
    (stage / 'mods-manifest.json').write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + '\n')
    for mod in old['mods']:
        data = (stage / mod['file']).read_bytes()
        assert sha(data) == mod['sha256'] and len(data) == mod['bytes']
    files = sorted(p for p in stage.rglob('*') if p.is_file() and p.name != 'SHA256SUMS.txt')
    (stage / 'SHA256SUMS.txt').write_text(''.join(sha(p.read_bytes()) + '  ' + p.relative_to(stage).as_posix() + '\n' for p in files))
    output = ROOT / '.local/releases' / (NAME + '.zip')
    assert not output.exists()
    with zipfile.ZipFile(output, 'w', zipfile.ZIP_DEFLATED, compresslevel=6) as bundle:
        for path in sorted(stage.rglob('*')):
            if path.is_file(): bundle.write(path, NAME + '/' + path.relative_to(stage).as_posix())
    with zipfile.ZipFile(output) as bundle:
        assert bundle.testzip() is None
        assert len([n for n in bundle.namelist() if '/mods/' in n and n.endswith('.jar')]) == 10
        assert not any('/shaderpacks/' in n or '/saves/' in n or 'probe' in n.lower() for n in bundle.namelist())
        for line in (stage / 'SHA256SUMS.txt').read_text().splitlines():
            digest, rel = line.split('  ', 1)
            assert sha(bundle.read(NAME + '/' + rel)) == digest
    digest = sha(output.read_bytes())
    output.with_suffix('.zip.sha256').write_text(digest + '  ' + output.name + '\n')
    manifest['package_sha256'] = digest
    (BASE / 'candidate-lock.json').write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + '\n')
    (REPORT / 'artifact.json').write_text(json.dumps({'package': output.name, 'bytes': output.stat().st_size, 'sha256': digest, 'mods': manifest['mods'], 'installation': manifest['installation']}, ensure_ascii=False, indent=2) + '\n')
    print(output.name, output.stat().st_size, digest)


if __name__ == '__main__': main()
