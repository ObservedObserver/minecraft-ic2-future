"""Run native GameTests against packaged production/test JARs, not class folders."""
from pathlib import Path
import json,os,shutil,subprocess,xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[3];base=root/'.local/packaging-local2';run=base/'jar-tests'
(run/'mods').mkdir(parents=True,exist_ok=True)
for p in (run/'mods').glob('packaging-*.jar'):p.unlink()
for folder,suffix in [('libs',''),('test-libs','-gametest')]:
 p=root/'mods/packaging/build'/folder/('packaging-neoforge-26.3.0-local.2'+suffix+'.jar');shutil.copy2(p,run/'mods'/p.name)
cp=[p for p in json.loads((base/'runtime.json').read_text())['runGameTestServer']['classpath'] if p.endswith('.jar')]
report=base/'jar-gametest.xml';report.unlink(missing_ok=True)
java=root/'.local/logistics-art/runtime/jre.bundle/Contents/Home/bin/java';env=dict(os.environ);env.pop('MOD_CLASSES',None)
with open(base/'jar-tests.log','w') as log:
 subprocess.run([str(java),'--enable-native-access=ALL-UNNAMED','--add-opens','java.base/java.lang.invoke=ALL-UNNAMED','-cp',os.pathsep.join(cp),'net.neoforged.fml.startup.GameTestServer','--tests','packaging:*','--report',str(report)],cwd=run,env=env,stdout=log,stderr=subprocess.STDOUT,check=True)
r=ET.parse(report).getroot();cases=r.findall('.//testcase');assert len(cases)==56 and all('packaging.' in c.attrib['classname'] or 'packaging:' in str(c.attrib) for c in cases),[c.attrib for c in cases];assert not r.findall('.//failure') and not r.findall('.//error')
shutil.copy2(report,Path(__file__).with_name('gametest-final-jar.xml'))
print('Final production JAR: 56 native tests passed')
