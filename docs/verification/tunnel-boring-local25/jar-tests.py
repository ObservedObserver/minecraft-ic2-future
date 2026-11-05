"""Run the delivered IC2 JAR in an isolated native GameTest server. Requires local runtime manifest."""
from pathlib import Path
import json, os, shutil, subprocess, xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[3]
base=root/'.local/tbm-dev';run=base/'final-jar-server';(run/'mods').mkdir(parents=True,exist_ok=True)
jar=root/'mods/ic2/build/libs/ic2-neoforge-26.3.0-local.25.jar'
shutil.copy2(jar,run/'mods'/jar.name)
cp=[p for p in json.loads((root/'.local/tbm-dev/runtime.json').read_text())['runGameTestServer']['classpath'] if p.endswith('.jar')]
java=Path(os.environ.get('JAVA_HOME',root/'.local/logistics-art/runtime/jre.bundle/Contents/Home'))/'bin/java'
report=root/'docs/verification/tunnel-boring-local25/gametest-final-jar.xml'
env=dict(os.environ);env.pop('MOD_CLASSES',None)
with (base/'jar-tests.log').open('w') as log:
 subprocess.run([str(java),'--enable-native-access=ALL-UNNAMED','--add-opens','java.base/java.lang.invoke=ALL-UNNAMED','-cp',os.pathsep.join(cp),'net.neoforged.fml.startup.GameTestServer','--tests','ic2:boringmachinegametests.*','--report',str(report)],cwd=run,env=env,stdout=log,stderr=subprocess.STDOUT,check=True)
cases=ET.parse(report).findall('.//testcase');assert len(cases)==33
assert all(not list(c) for c in cases)
print('Final JAR: 33 native boring tests passed')
