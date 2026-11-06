"""Run all boring regressions against the precise final production JAR."""
from pathlib import Path
import json,os,shutil,subprocess,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[3];BASE=ROOT/'.local/boring-storage';HERE=Path(__file__).resolve().parent
run=BASE/'final-jar-server';(run/'mods').mkdir(parents=True,exist_ok=True)
jar=ROOT/'mods/ic2/build/libs/ic2-neoforge-26.3.0-local.28.jar'
for old in (run/'mods').glob('*.jar'):old.unlink()
shutil.copy2(jar,run/'mods')
cp=[p for p in json.loads((BASE/'runtime.json').read_text())['classpath'] if p.endswith('.jar')]
java=Path(os.environ.get('JAVA_HOME',ROOT/'.local/logistics-art/runtime/jre.bundle/Contents/Home'))/'bin/java'
env=dict(os.environ);env.pop('MOD_CLASSES',None)
report=HERE/'gametest-final-jar.xml'
with (BASE/'final-jar-tests.log').open('w') as log:
    subprocess.run([str(java),'--enable-native-access=ALL-UNNAMED','--add-opens','java.base/java.lang.invoke=ALL-UNNAMED',
                    '-cp',os.pathsep.join(cp),'net.neoforged.fml.startup.GameTestServer','--tests','ic2:boringmachinegametests.*',
                    '--report',str(report)],cwd=run,env=env,stdout=log,stderr=subprocess.STDOUT,check=True)
cases=ET.parse(report).findall('.//testcase')
assert len(cases)==70 and all(c.get('name','').startswith('ic2:') and not list(c) for c in cases)
print('Final JAR: all 70 boring GameTests passed')
