"""Plant new specimens through a real integrated client; photograph all new hybrid stages."""

import argparse
import hashlib
import json
import os
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path
from zipfile import ZipFile

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
sys.path.insert(0, str(ROOT / 'tools'))
from crop_garden_models import LABELS  # noqa: E402

parser = argparse.ArgumentParser()
parser.add_argument('jar', type=Path)
parser.add_argument('--baseline-mods', type=Path, default=ROOT / '.local/ev-r6-nov28/mods')
parser.add_argument('--work', type=Path, default=ROOT / '.local/crop-breeding-local41')
parser.add_argument('--compile-only', action='store_true')
args = parser.parse_args()
jar = args.jar.resolve()
args.work.mkdir(parents=True, exist_ok=True)
run = Path(tempfile.mkdtemp(prefix='client-', dir=args.work))
print(run, flush=True)
mods = run / 'mods'
mods.mkdir()


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


lock = json.loads((ROOT / 'pack/mods.lock.json').read_text())
manifest = {}
for mod in lock['mods']:
    name = Path(mod['file']).name
    if name.startswith('ic2-neoforge-'):
        source = jar
    else:
        source = args.baseline_mods / name
        assert digest(source) == mod['sha256'], source
    shutil.copyfile(source, mods / source.name)
    manifest[source.name] = digest(mods / source.name)
assert len(manifest) == 15
(run / 'production-mods.json').write_text(json.dumps(manifest, indent=2) + '\n')

java = ROOT / '.local/logistics-art/runtime/jre.bundle/Contents/Home/bin'
runtime = json.loads((ROOT / 'mods/client-utilities/build/runtime.json').read_text())['classpath']
cp = [
    p.replace('minecraft-patched-26.3.0.83.jar', 'minecraft-patched-26.3.0.83-merged.jar')
    for p in runtime
    if p.endswith('.jar') and not Path(p).name.startswith('ic2-neoforge-')
]
classes = run / 'classes'
classes.mkdir()
assert all(Path(p).is_file() for p in cp)
subprocess.run(
    [
        java / 'javac',
        '-proc:none',
        '-cp',
        os.pathsep.join(cp + [str(jar)]),
        '-d',
        classes,
        HERE / 'GardenClientCheck.java',
    ],
    check=True,
)
if args.compile_only:
    sys.exit(0)
with ZipFile(mods / 'garden-client-probe.jar', 'w') as probe:
    for path in classes.rglob('*.class'):
        probe.write(path, path.relative_to(classes))
    probe.writestr(
        'META-INF/neoforge.mods.toml',
        'modLoader="javafml"\nloaderVersion="[1,)"\nlicense="MIT"\n[[mods]]\n'
        'modId="garden_client_check"\nversion="1"\ndisplayName="Garden client probe"\n',
    )

hybrids = set(
    'layered_shelf_mushroom fiber_bamboo shroomlight_fungus tidal_lantern_algae bell_chorus autumn_carpet_bush'.split()
)
ordinary = sorted(LABELS.keys() - hybrids)
(run / 'ordinary.txt').write_text('\n'.join(ordinary))
(run / 'all.txt').write_text('\n'.join(sorted(LABELS)))
(run / 'config').mkdir()
(run / 'config/neoforge-client.toml').write_text('showLoadWarnings = false\n')
(run / 'options.txt').write_text(
    'lang:zh_cn\nonboardAccessibility:false\ntutorialStep:none\n'
    'enableVsync:false\nrenderDistance:4\nsimulationDistance:5\nmaxFps:45\nguiScale:2\npauseOnLostFocus:false\n'
)
env = dict(os.environ)
env.pop('MOD_CLASSES', None)
argv = [
    java / 'java',
    '--enable-native-access=ALL-UNNAMED',
    '--sun-misc-unsafe-memory-access=allow',
    '--add-opens',
    'java.base/java.lang.invoke=ALL-UNNAMED',
    '--add-exports',
    'jdk.naming.dns/com.sun.jndi.dns=java.naming',
    '-Xmx3G',
    '-XstartOnFirstThread',
    '-XX:StackShadowPages=32',
    '-Dneoforge.disableBlaze3DValidation=true',
    '-cp',
    os.pathsep.join(cp),
    'net.neoforged.fml.startup.Client',
    '--username',
    'GardenAuditor',
    '--version',
    '26.3',
    '--gameDir',
    str(run),
    '--assetsDir',
    str(ROOT / '.cache/gradle/caches/neoformruntime/assets'),
    '--assetIndex',
    '34',
    '--uuid',
    '7c38c386b7a9407f926cc4ab54fe0035',
    '--accessToken',
    '0',
    '--userType',
    'legacy',
    '--versionType',
    'release',
    '--width',
    '1200',
    '--height',
    '720',
]
with (run / 'client.log').open('w') as output:
    code = subprocess.run(
        argv, cwd=run, env=env, stdout=output, stderr=subprocess.STDOUT, timeout=185
    ).returncode
log = (run / 'client.log').read_text()
assert code == 0 and 'Saving chunks for level' in log and not (run / 'error.txt').exists(), run
actions = (run / 'garden.log').read_text().splitlines()
assert sum(s.startswith('render ') for s in actions) == 10
assert sum(s.startswith('plant ') for s in actions) == 48
assert len(list((run / 'screenshots').glob('*.png'))) == 10
print('\n'.join(actions[:1] + actions[-14:]))
result = {
    'minecraft': '26.3',
    'neoforge': '26.3.0.83',
    'productionMods': manifest,
    'bakedModels': actions[0],
    'plantings': [s.removeprefix('plant ') for s in actions if s.startswith('plant ')],
    'rendered': [s.removeprefix('render ') for s in actions if s.startswith('render ')],
    'analyzer': {
        'interaction': 'survival useItemOn on the empty crossing stick',
        'observedChargeEU': [10000, 9100],
        'clientSystemChat': [s.removeprefix('chat ') for s in actions if s.startswith('chat ')],
    },
    'screenshots': {p.name: digest(p) for p in sorted((run / 'screenshots').glob('*.png'))},
}
(run / 'client-results.json').write_text(json.dumps(result, indent=2, ensure_ascii=False) + '\n')
