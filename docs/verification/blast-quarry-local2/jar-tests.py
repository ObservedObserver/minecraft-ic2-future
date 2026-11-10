"""Run the complete infrastructure suite against production JARs, including local30 IC2."""
from pathlib import Path
import hashlib,json,os,shutil,subprocess,zipfile,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).parent;BASE=ROOT/'.local/blast-quarry-local2'
addon=ROOT/'mods/infrastructure/build/libs/ic2-infrastructure-26.3.0-local.2.jar'
tests=ROOT/'mods/infrastructure/build/test-libs/ic2-infrastructure-26.3.0-local.2-gametest.jar'
core=ROOT/'mods/ic2/build/libs/ic2-neoforge-26.3.0-local.31.jar'
cp=[p for p in json.loads((ROOT/'mods/infrastructure/build/runtime.json').read_text())['classpath'] if p.endswith('.jar') and not Path(p).name.startswith('ic2-neoforge-')]
java=ROOT/'.local/logistics-art/runtime/jre.bundle/Contents/Home/bin/java'
env=dict(os.environ);env.pop('MOD_CLASSES',None);results={}
with zipfile.ZipFile(addon) as jar:
 assert not any(p.startswith('dev/ic2/infrastructure/test/') for p in jar.namelist()),'tests leaked into production'
for variant in ['current','local30']:
 run=BASE/('jar-'+variant);(run/'mods').mkdir(parents=True,exist_ok=True)
 for p in (run/'mods').glob('*.jar'):p.unlink()
 for p in [addon,tests]:shutil.copy2(p,run/'mods')
 if variant=='current':shutil.copy2(core,run/'mods')
 else:
  with zipfile.ZipFile(ROOT/'.local/releases/Minecraft26.3-Mods-NanoSaber-local30.zip') as jar:
   name=next(p for p in jar.namelist() if p.endswith('ic2-neoforge-26.3.0-local.30.jar'))
   (run/'mods'/Path(name).name).write_bytes(jar.read(name))
 report=HERE/('gametest-final-jar-'+variant+'.xml');log=BASE/('jar-'+variant+'.log')
 with log.open('w') as out:
  p=subprocess.run([str(java),'--enable-native-access=ALL-UNNAMED','--add-opens','java.base/java.lang.invoke=ALL-UNNAMED','-cp',os.pathsep.join(cp),'net.neoforged.fml.startup.GameTestServer','--tests','ic2_infrastructure:*','--report',str(report)],cwd=run,env=env,stdout=out,stderr=subprocess.STDOUT,timeout=180)
 assert p.returncode==0,log
 cases=ET.parse(report).findall('.//testcase');assert len(cases)==101 and all(c.get('name','').startswith('ic2_infrastructure:') and not list(c) for c in cases)
 results[variant]={'passed':len(cases),'sha256':{p.name:hashlib.sha256(p.read_bytes()).hexdigest() for p in (run/'mods').glob('*.jar')}}
(HERE/'final-jars.json').write_text(json.dumps(results,indent=2)+'\n');print(json.dumps(results,indent=2))
