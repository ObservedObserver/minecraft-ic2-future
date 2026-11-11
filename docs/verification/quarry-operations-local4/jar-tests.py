"""Run all infrastructure tests against the exact production artifacts used by the client."""
from pathlib import Path
import hashlib, json, os, shutil, subprocess, zipfile, xml.etree.ElementTree as ET
ROOT = Path(__file__).resolve().parents[3]
HERE = Path(__file__).parent
BASE = ROOT / '.local/quarry-operations-local4'
addon = ROOT / 'mods/infrastructure/build/libs/ic2-infrastructure-26.3.0-local.4.jar'
tests = ROOT / 'mods/infrastructure/build/test-libs/ic2-infrastructure-26.3.0-local.4-gametest.jar'
core = BASE / 'client/mods/ic2-neoforge-26.3.0-local.31.jar'
cp = [p for p in json.loads((ROOT/'mods/infrastructure/build/runtime.json').read_text())['classpath'] if p.endswith('.jar') and not Path(p).name.startswith('ic2-neoforge-')]
java = ROOT / '.local/logistics-art/runtime/jre.bundle/Contents/Home/bin/java'
with zipfile.ZipFile(addon) as jar:
    assert not any(p.startswith('dev/ic2/infrastructure/test/') for p in jar.namelist())
run = BASE / 'jar-current'
(run/'mods').mkdir(parents=True, exist_ok=True)
for p in (run/'mods').glob('*.jar'):
    p.unlink()
for p in [tests, addon, core]:
    shutil.copy2(p, run/'mods')
env = dict(os.environ)
env.pop('MOD_CLASSES', None)
report = HERE / 'gametest-final-jar-current.xml'
with (BASE/'jar-current.log').open('w') as log:
    p = subprocess.run([str(java), '--enable-native-access=ALL-UNNAMED', '--add-opens', 'java.base/java.lang.invoke=ALL-UNNAMED', '-cp', os.pathsep.join(cp), 'net.neoforged.fml.startup.GameTestServer', '--tests', 'ic2_infrastructure:*', '--report', str(report)], cwd=run, env=env, stdout=log, stderr=subprocess.STDOUT, timeout=180)
cases = ET.parse(report).findall('.//testcase')
assert p.returncode == 0 and len(cases) == 130 and all(c.get('name', '').startswith('ic2_infrastructure:') and not list(c) for c in cases)
results = {'current': {'passed': len(cases), 'sha256': {p.name: hashlib.sha256(p.read_bytes()).hexdigest() for p in (run/'mods').glob('*.jar')}}}
(HERE/'final-jars.json').write_text(json.dumps(results, indent=2)+'\n')
print(json.dumps(results, indent=2))
