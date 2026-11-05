"""Run old-JAR witnesses, material discovery, client sync, and JVM persistence.

Requires the locally resolved runtime manifest documented in README.md.
Only this verification's isolated client/world/mods directory is changed.
"""
from pathlib import Path
import hashlib
import json
import os
import shutil
import subprocess
import time
import zipfile

ROOT = Path(__file__).resolve().parents[3]
BASE = ROOT / '.local/recipe-discovery'
RUN = BASE / 'client'
HERE = Path(__file__).resolve().parent
JAVA = Path(os.environ.get('JAVA_HOME', ROOT / '.local/logistics-art/runtime/jre.bundle/Contents/Home')) / 'bin'
CP = [p.replace('minecraft-patched-26.3.0.83.jar', 'minecraft-patched-26.3.0.83-merged.jar')
      for p in json.loads((BASE / 'runtime.json').read_text())['runGameTestServer']['classpath'] if p.endswith('.jar')]
CURRENT = ['mods/ic2/build/libs/ic2-neoforge-26.3.0-local.26.jar',
           'mods/packaging/build/libs/packaging-neoforge-26.3.0-local.3.jar',
           'mods/teacraft/build/libs/tea-craft-neoforge-26.3-1.4.19-local.3.jar',
           'mods/logistics/build/libs/logistics-neoforge-26.3.0-local.4.jar']


def wait_file(name, expected=None, timeout=180):
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        if (RUN / 'error.json').exists():
            raise RuntimeError((RUN / 'error.json').read_text())
        if process.poll() is not None:
            raise RuntimeError(f'Client exited {process.returncode}; inspect {log.name}')
        path = RUN / name
        if path.exists() and (expected is None or json.loads(path.read_text()) == expected):
            return
        time.sleep(0.5)
    raise TimeoutError(name)


def command(value):
    (RUN / 'request.txt').write_text(value)
    wait_file('done.json', value)


(RUN / 'mods').mkdir(parents=True, exist_ok=True)
for jar in (RUN / 'mods').glob('*.jar'):
    jar.unlink()  # Only this script's private verification mods directory.
subprocess.run([str(JAVA / 'javac'), '-cp', os.pathsep.join(CP), '-d', str(BASE / 'classes'),
                str(HERE / 'DiscoveryClientProbe.java')], check=True)
with zipfile.ZipFile(RUN / 'mods/discovery-probe.jar', 'w') as jar:
    for path in (BASE / 'classes').rglob('*.class'):
        jar.write(path, path.relative_to(BASE / 'classes'))
    jar.writestr('META-INF/neoforge.mods.toml', 'modLoader="javafml"\nloaderVersion="[4,)"\nlicense="All Rights Reserved"\n[[mods]]\nmodId="discovery_probe"\nversion="1"\ndisplayName="Recipe discovery verification"\n')
shutil.copy2(HERE / 'expected-recipes.json', RUN / 'expected.json')
old_lock = json.loads((ROOT / 'pack/history/mods-boring-local25.lock.json').read_text())
with zipfile.ZipFile(ROOT / '.local/releases/Minecraft26.3-Mods-Boring-local25.zip') as bundle:
    for mod in old_lock['mods']:
        entry = next(n for n in bundle.namelist() if n.endswith('/' + mod['file']))
        data = bundle.read(entry)
        assert hashlib.sha256(data).hexdigest() == mod['sha256']
        (RUN / 'mods' / Path(entry).name).write_bytes(data)
shutil.copy2(ROOT / 'mods/logistics/build/libs/logistics-neoforge-26.3.0-local.3.jar', RUN / 'mods')
if not (RUN / 'options.txt').exists():
    (RUN / 'options.txt').write_text('enableVsync:false\nmaxFps:60\nrenderDistance:3\nsimulationDistance:3\nlang:zh_cn\nshowTutorial:false\n')
# Isolated test configuration; warnings remain in logs, without blocking the
# automated world's startup behind the interactive warning acknowledgement.
config = RUN / 'config/neoforge-client.toml'
if config.exists():
    config.write_text(config.read_text().replace('showLoadWarnings = true', 'showLoadWarnings = false'))
for phase in ('witness', 'fixed', 'restart'):
    if phase == 'fixed':
        for name in ('ic2-neoforge-26.3.0-local.25.jar', 'packaging-neoforge-26.3.0-local.2.jar',
                     'tea-craft-neoforge-26.3-1.4.19-local.2.jar', 'logistics-neoforge-26.3.0-local.3.jar'):
            (RUN / 'mods' / name).unlink()
        for name in CURRENT:
            shutil.copy2(ROOT / name, RUN / 'mods')
    if phase == 'restart':
        (RUN / 'mods/logistics-neoforge-26.3.0-local.4.jar').unlink()
    for name in ('ready.json', 'done.json', 'error.json', 'request.txt'):
        (RUN / name).unlink(missing_ok=True)
    vm = ['-Dneoforge.disableBlaze3DValidation=true', '--sun-misc-unsafe-memory-access=allow',
          '--enable-native-access=ALL-UNNAMED', '--add-opens', 'java.base/java.lang.invoke=ALL-UNNAMED',
          '--add-exports', 'jdk.naming.dns/com.sun.jndi.dns=java.naming', '-Xmx3G', '-XstartOnFirstThread', '-XX:StackShadowPages=32']
    args = ['--username', 'RecipeVerifier', '--version', '26.3', '--gameDir', str(RUN),
            '--assetsDir', str(ROOT / '.cache/gradle/caches/neoformruntime/assets'), '--assetIndex', '34',
            '--uuid', '6c38c386b7a9407f926cc4ab54fe0018', '--accessToken', '0', '--userType', 'legacy',
            '--versionType', 'release', '--width', '1280', '--height', '800']
    env = dict(os.environ)
    env.pop('MOD_CLASSES', None)
    log = (BASE / f'client-{phase}.log').open('w')
    process = subprocess.Popen([str(JAVA / 'java'), *vm, '-cp', os.pathsep.join(CP),
                                'net.neoforged.fml.startup.Client', *args], cwd=RUN, env=env, stdout=log, stderr=subprocess.STDOUT)
    print(f'{phase}: started client PID {process.pid}', flush=True)
    try:
        wait_file('ready.json')
        command(f'{"verify" if phase == "restart" else "witness" if phase == "witness" else "test"} {phase}')
        print(f'{phase}: server assertions passed', flush=True)
        if phase != 'witness':
            time.sleep(3)
            command(f'client {phase}-client')
            print(f'{phase}: client recipe displays present', flush=True)
        (RUN / 'request.txt').write_text('quit')
        process.wait(timeout=90)
        assert process.returncode == 0, process.returncode
    except BaseException:
        (RUN / 'request.txt').write_text('quit')
        try:
            process.wait(timeout=30)
        except subprocess.TimeoutExpired:
            process.terminate()
        raise
    finally:
        log.close()
    for path in RUN.glob(phase + '*.json'):
        shutil.copy2(path, HERE)
    print(f'{phase}: saved and closed JVM', flush=True)
print('All client verification phases passed', flush=True)
