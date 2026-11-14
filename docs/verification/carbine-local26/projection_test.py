from pathlib import Path
import json,subprocess,os
r=Path(__file__).resolve().parents[3];h=Path(__file__).resolve().parent
cp=os.pathsep.join([str(r/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.26.jar')]+[p for p in json.loads((r/'mods/firearms/build/runtime.json').read_text())['classpath']if p.endswith('.jar') and 'joml' in p])
b=r/'.local/carbine-local26/math-tests';b.mkdir(exist_ok=True);java=r/'.local/logistics-art/runtime/jre.bundle/Contents/Home/bin'
subprocess.run([str(java/'javac'),'-cp',cp,'-d',str(b),str(h/'ReflexProjectionChecks.java')],check=True)
x=subprocess.run([str(java/'java'),'-cp',str(b)+os.pathsep+cp,'ReflexProjectionChecks'],check=True,capture_output=True,text=True);(h/'projection-results.txt').write_text(x.stdout);print(x.stdout)
