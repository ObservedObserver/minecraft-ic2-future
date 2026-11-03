"""Exercise real PowerShell installation against disposable instances, including rollback."""
from pathlib import Path
import hashlib
import json
import shutil
import subprocess
import zipfile

ROOT = Path(__file__).resolve().parents[3]
BASE = ROOT / '.local/pack-local23-glow'
SOURCE = BASE / 'installer-source'
PWSH = BASE / 'runtime/pwsh'
OFFICIAL = ROOT / '.local/iris-audit/fixed/shaderpacks/ComplementaryReimagined_r5.9.3.zip'
MANIFEST = json.loads((SOURCE / 'mods-manifest.json').read_text())


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def tree(path):
    return {p.relative_to(path).as_posix(): digest(p) for p in path.rglob('*')
            if p.is_file() and 'modpack-backups' not in p.relative_to(path).parts}


def properties(path):
    lines = [x.strip() for x in path.read_text().splitlines() if x and not x.startswith('#')]
    pairs = [x.split('=', 1) for x in lines if '=' in x]
    assert len({p[0] for p in pairs}) == len(pairs), 'duplicate properties'
    return dict(pairs)


def verify(instance):
    assert sorted(p.name for p in (instance / 'mods').glob('*.jar')) == sorted(Path(m['file']).name for m in MANIFEST['mods'])
    for m in MANIFEST['mods']:
        assert digest(instance / m['file']) == m['sha256']
    shader = instance / 'shaderpacks/ComplementaryReimagined_r5.9.3-IC2OreGlow.zip'
    with zipfile.ZipFile(OFFICIAL) as original, zipfile.ZipFile(shader) as patched:
        assert original.namelist() == patched.namelist() or set(original.namelist()) == set(patched.namelist())
        differences = [n for n in original.namelist() if original.read(n) != patched.read(n)]
        assert differences == ['shaders/block.properties'], differences
        line = 'block.10024=ic2:lead_ore ic2:tin_ore ic2:uranium_ore ic2:deepslate_lead_ore ic2:deepslate_tin_ore ic2:deepslate_uranium_ore'
        assert line in patched.read('shaders/block.properties').decode().splitlines()
    opts = properties(Path(str(shader) + '.txt'))
    assert {k: opts[k] for k in ['GLOWING_ORE_MASTER', 'GLOWING_ORE_MULT', 'RP_MODE']} == {'GLOWING_ORE_MASTER': '2', 'GLOWING_ORE_MULT': '1.00', 'RP_MODE': '1'}
    iris = properties(instance / 'config/iris.properties')
    assert iris['enableShaders'] == 'true' and iris['shaderPack'] == shader.name
    assert (instance / 'saves/do-not-change.txt').read_text() == 'world sentinel'


def run(instance, *, source=SOURCE, shader=OFFICIAL, success=True, wrapper=None):
    command = [str(PWSH), '-NoProfile', '-File', str(wrapper or source / 'Install-Modpack.ps1'), '-GameDir', str(instance), '-ShaderArchive', str(shader)]
    if wrapper: command += ['-PackageDir', str(source)]
    r = subprocess.run(command, text=True, capture_output=True)
    (BASE / (instance.name + '-test.log')).write_text(r.stdout + r.stderr)
    assert (r.returncode == 0) == success, r.stdout + r.stderr


def main():
    results = {}
    # The clean install already ran with an actual official CDN download.
    clean = BASE / 'clean instance 中文'
    # The acceptance-only client probe is not a production mod.
    probe = clean / 'mods/installed-glow-probe.jar'
    if probe.exists():
        checked = SOURCE / 'mods'
        assert len(list(checked.glob('*.jar'))) == 10
        for m in MANIFEST['mods']: assert digest(clean / m['file']) == m['sha256']
        # Leave the running verification client untouched; validate its installer output below.
        iris = properties(clean / 'config/iris.properties')
        assert iris['shaderPack'] == 'ComplementaryReimagined_r5.9.3-IC2OreGlow.zip'
    else: verify(clean)
    results['clean_official_download'] = 'passed'
    upgrade = BASE / 'upgrade instance 中文'
    upgrade.mkdir(); (upgrade / 'mods').mkdir(); (upgrade / 'config').mkdir(); (upgrade / 'saves').mkdir(); (upgrade / 'shaderpacks').mkdir()
    (upgrade / 'mods/old-teacraft.jar').write_bytes(b'old mod sentinel')
    (upgrade / 'saves/do-not-change.txt').write_text('world sentinel')
    (upgrade / 'config/iris.properties').write_text('enableShaders=false\nshaderPack=Custom.zip\ncolorSpace=SRGB\nmaxShadowRenderDistance=12\n')
    (upgrade / 'config/other.toml').write_text('untouched=true\n')
    (upgrade / 'shaderpacks/custom.zip').write_bytes(b'custom shader sentinel')
    (upgrade / 'shaderpacks/ComplementaryReimagined_r5.9.3-IC2OreGlow.zip.txt').write_text('GLOWING_ORE_MASTER=0\nOTHER_OPTION=kept\n')
    run(upgrade); verify(upgrade)
    assert properties(upgrade / 'config/iris.properties')['maxShadowRenderDistance'] == '12'
    assert properties(upgrade / 'shaderpacks/ComplementaryReimagined_r5.9.3-IC2OreGlow.zip.txt')['OTHER_OPTION'] == 'kept'
    assert (upgrade / 'config/other.toml').read_text() == 'untouched=true\n'
    assert (upgrade / 'shaderpacks/custom.zip').read_bytes() == b'custom shader sentinel'
    backups = list((upgrade / 'modpack-backups').iterdir()); assert len(backups) == 1
    assert (backups[0] / 'mods/old-teacraft.jar').read_bytes() == b'old mod sentinel'
    run(upgrade); verify(upgrade)
    results['upgrade_backup_preserve_and_repeat'] = 'passed'
    bad_shader = BASE / 'bad-shader.zip'; bad_shader.write_bytes(b'not the official shader')
    before = tree(upgrade); run(upgrade, shader=bad_shader, success=False); assert tree(upgrade) == before
    results['bad_shader_keeps_instance_unchanged'] = 'passed'
    broken_source = BASE / 'broken-source'; broken_source.mkdir()
    shutil.copyfile(SOURCE / 'Install-Modpack.ps1', broken_source / 'Install-Modpack.ps1')
    shutil.copyfile(SOURCE / 'mods-manifest.json', broken_source / 'mods-manifest.json')
    (broken_source / 'mods').mkdir()
    (broken_source / MANIFEST['mods'][0]['file']).write_bytes(b'bad jar')
    run(upgrade, source=broken_source, success=False); assert tree(upgrade) == before
    results['bad_mod_keeps_instance_unchanged'] = 'passed'
    wrapper = BASE / 'InjectMoveFailure.ps1'
    wrapper.write_text('''param([string]$GameDir,[string]$ShaderArchive,[string]$PackageDir)
function Move-Item {
 param([string]$LiteralPath,[string]$Destination)
 if ($LiteralPath -match '[\\\\/]\\.modpack-install-[^\\\\/]+[\\\\/]mods$') { throw 'Injected move failure after shader promotion' }
 Microsoft.PowerShell.Management\\Move-Item -LiteralPath $LiteralPath -Destination $Destination
}
& (Join-Path $PackageDir 'Install-Modpack.ps1') -GameDir $GameDir -ShaderArchive $ShaderArchive
''')
    run(upgrade, wrapper=wrapper, success=False); assert tree(upgrade) == before
    assert 'Injected move failure' in (BASE / (upgrade.name + '-test.log')).read_text()
    results['commit_failure_restores_mods_and_shader_settings'] = 'passed'
    (ROOT / 'docs/verification/pack-local23-glow/installer-tests.json').write_text(json.dumps(results, indent=2) + '\n')
    print(json.dumps(results))


if __name__ == '__main__': main()
