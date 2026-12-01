"""Exact production-JAR tests for the eight imported tracks. Isolated world."""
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
BASE = ROOT / '.local/music-tiers-local5'
sys.path.insert(0, str(ROOT / 'tools'))
import music_catalog as music

JAVA = Path(os.environ['JAVA_HOME']) / 'bin'
CP = [p for p in json.loads((ROOT / 'mods/music/build/runtime.json').read_text())['classpath'] if p.endswith('.jar')]
PRODUCTION = ROOT / 'mods/music/build/libs/music-neoforge-26.3.0-local.5.jar'
TESTS = ROOT / 'mods/music/build/test-libs/music-neoforge-26.3.0-local.5-gametest.jar'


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
    results = {'production_eight_tracks': test_jar(PRODUCTION, 'production-jar')}
    with zipfile.ZipFile(PRODUCTION) as jar:
        tracks = json.loads(jar.read('music_catalog.json'))['tracks']
        assert len(tracks) == 8
        previous = json.loads((HERE / 'previous-catalog.json').read_text())['tracks']
        assert [(t['tier'],t['tickets']) for t in tracks[:3]] == [(2,2),(2,2),(3,4)]
        assert tracks[3:] == previous[3:]
        for t,old in zip(tracks,previous):
            assert {k:v for k,v in t.items() if k not in ['tier','tickets']} == {k:v for k,v in old.items() if k not in ['tier','tickets']}
            name='disc_'+t['id']
            texture=json.loads(jar.read('assets/music/models/item/'+name+'.json'))['textures']['layer0']
            assert texture == music.disc_texture(t['tier'])
        assert len([n for n in jar.namelist() if n.endswith('.ogg')]) == 8
        assert not any('fixture_' in n or '/test/' in n for n in jar.namelist())
        for track in tracks:
            audio = jar.read('assets/music/sounds/records/' + track['id'] + '.ogg')
            assert hashlib.sha256(audio).hexdigest() == track['sha256']
    (HERE / 'jar-checks.json').write_text(json.dumps(results, indent=2) + '\n')
    print(json.dumps(results, indent=2))
