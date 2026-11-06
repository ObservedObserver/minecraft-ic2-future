"""Run standalone core and addon tests against exact production JARs; reject missing/old IC2."""
from pathlib import Path
import json,os,shutil,subprocess,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent;BASE=ROOT/'.local/infrastructure-refactor'
core=ROOT/'mods/ic2/build/libs/ic2-neoforge-26.3.0-local.29.jar'
addon=ROOT/'mods/infrastructure/build/libs/ic2-infrastructure-26.3.0-local.1.jar'
tests=ROOT/'mods/infrastructure/build/test-libs/ic2-infrastructure-26.3.0-local.1-gametest.jar'
cp=[p for p in json.loads((ROOT/'mods/infrastructure/build/runtime.json').read_text())['classpath'] if p.endswith('.jar') and not Path(p).name.startswith('ic2-neoforge-')]
java=Path(os.environ.get('JAVA_HOME',ROOT/'.local/logistics-art/runtime/jre.bundle/Contents/Home'))/'bin/java'
env=dict(os.environ);env.pop('MOD_CLASSES',None)
result={}
for mode in ['addon','missing-ic2','old-ic2']:
 run=BASE/('jar-'+mode);(run/'mods').mkdir(parents=True,exist_ok=True)
 for p in (run/'mods').glob('*.jar'):p.unlink()
 shutil.copy2(addon,run/'mods')
 if mode=='addon':
  shutil.copy2(core,run/'mods');shutil.copy2(tests,run/'mods')
 elif mode=='old-ic2':
  import zipfile
  with zipfile.ZipFile(ROOT/'.local/releases/Minecraft26.3-Mods-Boring-local28.zip') as z:
   name=next(n for n in z.namelist() if n.endswith('ic2-neoforge-26.3.0-local.28.jar'))
   (run/'mods'/Path(name).name).write_bytes(z.read(name))
 report=HERE/'gametest-final-jar.xml'
 log=BASE/(mode+'-final-jar.log')
 with log.open('w') as out:
  p=subprocess.run([str(java),'--enable-native-access=ALL-UNNAMED','--add-opens','java.base/java.lang.invoke=ALL-UNNAMED','-cp',os.pathsep.join(cp),
                   'net.neoforged.fml.startup.GameTestServer','--tests','ic2_infrastructure:*','--report',str(report)],
                  cwd=run,env=env,stdout=out,stderr=subprocess.STDOUT,timeout=180)
 if mode=='addon':
  assert p.returncode==0,log
  cases=ET.parse(report).findall('.//testcase')
  assert len(cases)==71 and all(c.get('name','').startswith('ic2_infrastructure:') and not list(c) for c in cases)
  result[mode]={'passed':len(cases),'exit':p.returncode}
 else:
  text=log.read_text();assert p.returncode!=0 and 'requires' in text and 'ic2' in text,text[-2000:]
  result[mode]={'rejected':True,'exit':p.returncode,'evidence':[line for line in text.splitlines() if 'requires' in line or 'Currently' in line]}
(HERE/'dependency-checks.json').write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n')
print(json.dumps(result,ensure_ascii=False,indent=2))
