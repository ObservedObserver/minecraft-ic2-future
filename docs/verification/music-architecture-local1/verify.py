"""Exact-JAR tests and an isolated imported-tone catalogue. No user music/worlds."""
from pathlib import Path
import argparse
import hashlib
import json
import os
import shutil
import subprocess
import sys
import zipfile
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[3]
HERE = Path(__file__).resolve().parent
BASE = ROOT / '.local/music-architecture'
sys.path.insert(0, str(ROOT / 'tools'))
import music_catalog as music

JAVA = Path(os.environ['JAVA_HOME']) / 'bin'
CP = [p for p in json.loads((ROOT / 'mods/music/build/runtime.json').read_text())['classpath'] if p.endswith('.jar')]
PRODUCTION = ROOT / 'mods/music/build/libs/music-neoforge-26.3.0-local.1.jar'
TESTS = ROOT / 'mods/music/build/test-libs/music-neoforge-26.3.0-local.1-gametest.jar'


def fixtures():
    project = BASE / 'fixture'
    if project.exists():
        shutil.rmtree(project)  # This script's disposable synthetic catalogue only.
    (project / 'catalog').mkdir(parents=True)
    catalog = json.loads((music.PROJECT / 'catalog/catalog.json').read_text())
    catalog['tracks'] = []
    (project / 'catalog/catalog.json').write_bytes(music.json_bytes(catalog))
    source = project / 'synthetic.mp3'
    subprocess.run(['ffmpeg', '-nostdin', '-v', 'error', '-f', 'lavfi', '-i', 'sine=frequency=440:duration=3', '-ac', '2', str(source)], check=True)
    for i in range(12):
        music.import_audio(argparse.Namespace(project=project, id=f'fixture_{i:02}', title=f'架构测试曲 {i+1:02}',
            artist='Synthetic verification', audio=source, tier=1 if i<10 else 2, tickets=1 if i<10 else 4))
    target = BASE / 'music-import-fixture.jar'
    generated = project / 'src/generated/resources'
    replacements = {p.relative_to(generated).as_posix(): p.read_bytes() for p in generated.rglob('*') if p.is_file()}
    with zipfile.ZipFile(PRODUCTION) as original, zipfile.ZipFile(target, 'w', zipfile.ZIP_DEFLATED) as jar:
        for n in original.namelist():
            if n not in replacements:
                jar.writestr(n, original.read(n))
        for n, data in replacements.items():
            jar.writestr(n, data)
    return target


def test_jar(jar, name):
    run = BASE / name
    mods = run / 'mods'
    mods.mkdir(parents=True, exist_ok=True)
    for p in mods.glob('*.jar'):
        p.unlink()
    shutil.copy2(jar, mods)
    shutil.copy2(TESTS, mods)
    report = HERE / f'{name}.xml'
    env = dict(os.environ)
    env.pop('MOD_CLASSES', None)
    with (BASE / f'{name}.log').open('w') as log:
        result = subprocess.run([str(JAVA / 'java'), '--enable-native-access=ALL-UNNAMED', '--add-opens',
            'java.base/java.lang.invoke=ALL-UNNAMED', '-cp', os.pathsep.join(CP), 'net.neoforged.fml.startup.GameTestServer',
            '--tests', 'music:*', '--report', str(report)], cwd=run, env=env, stdout=log, stderr=subprocess.STDOUT, timeout=120)
    assert result.returncode == 0, BASE / f'{name}.log'
    cases = ET.parse(report).findall('.//testcase')
    assert len(cases) == 12 and all(c.get('name', '').startswith('music:') and not list(c) for c in cases)
    return {'passed': len(cases), 'sha256': hashlib.sha256(jar.read_bytes()).hexdigest()}


if __name__ == '__main__':
    BASE.mkdir(parents=True, exist_ok=True)
    fixture = fixtures()
    results = {'production_empty': test_jar(PRODUCTION, 'production-jar'), 'imported_tones': test_jar(fixture, 'fixture-jar')}
    with zipfile.ZipFile(PRODUCTION) as jar:
        assert not any('fixture_' in n or '/test/' in n for n in jar.namelist())
        assert json.loads(jar.read('music_catalog.json'))['tracks'] == []
    (HERE / 'jar-checks.json').write_text(json.dumps(results, indent=2) + '\n')
    print(json.dumps(results, indent=2))
