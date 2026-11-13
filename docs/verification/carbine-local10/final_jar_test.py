"""Run native GameTests using only packaged production and test JARs."""
from pathlib import Path
import json,os,shutil,subprocess,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent;RUN=ROOT/'.local/carbine-local10/packaged-tests'
(RUN/'mods').mkdir(parents=True,exist_ok=True)
for p in [ROOT/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.10.jar',ROOT/'mods/firearms/build/test-libs/firearms-neoforge-26.3.0-local.10-gametest.jar']:shutil.copy2(p,RUN/'mods')
cp=[p for p in json.loads((ROOT/'mods/firearms/build/runtime.json').read_text())['classpath'] if p.endswith('.jar')]
env=dict(os.environ);env.pop('MOD_CLASSES',None)
java=ROOT/'.local/logistics-art/runtime/jre.bundle/Contents/Home/bin/java'
args=[str(java),'--sun-misc-unsafe-memory-access=allow','--enable-native-access=ALL-UNNAMED','--add-opens','java.base/java.lang.invoke=ALL-UNNAMED','--add-exports','jdk.naming.dns/com.sun.jndi.dns=java.naming','-Dneoforge.enableGameTest=true','-Xmx2G','-cp',os.pathsep.join(cp),'net.neoforged.fml.startup.GameTestServer','--tests','firearms:*','--report',str(HERE/'packaged-gametest.xml')]
with (HERE/'packaged-gametest-output.txt').open('w') as out:subprocess.run(args,cwd=RUN,env=env,stdout=out,stderr=subprocess.STDOUT,check=True)
tree=ET.parse(HERE/'packaged-gametest.xml');cases=tree.findall('.//testcase');assert len(cases)>=51 and not tree.findall('.//failure');print(str(len(cases))+' packaged JAR GameTests passed')
