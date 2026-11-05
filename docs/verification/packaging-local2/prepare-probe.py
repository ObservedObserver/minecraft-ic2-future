"""Compile a disposable client fixture into the isolated instance; never into release mods."""
from pathlib import Path
import json,os,subprocess,zipfile
root=Path(__file__).resolve().parents[3];base=root/'.local/packaging-local2';run=base/'copy-only-client 中文'
cp=[p for p in json.loads((base/'runtime.json').read_text())['runGameTestServer']['classpath'] if p.endswith('.jar')]
cp += [str(p) for p in (run/'mods').glob('*.jar') if p.name!='packaging-probe.jar']
classes=base/'probe-classes';(classes/'META-INF').mkdir(parents=True,exist_ok=True)
(classes/'META-INF/neoforge.mods.toml').write_text('modLoader="javafml"\nloaderVersion="[1,)"\nlicense="All Rights Reserved"\n[[mods]]\nmodId="packaging_probe"\nversion="1"\ndisplayName="Packaging verification probe"\n')
java=root/'.local/logistics-art/runtime/jre.bundle/Contents/Home/bin/javac'
subprocess.run([str(java),'-cp',os.pathsep.join(cp),'-d',str(classes),str(Path(__file__).with_name('PackagingProbe.java'))],check=True)
with zipfile.ZipFile(run/'mods/packaging-probe.jar','w') as z:
 for p in classes.rglob('*'):
  if p.is_file():z.write(p,p.relative_to(classes))
for name in ['ready','request.json','done.txt','probe-error.txt']:(run/name).unlink(missing_ok=True)
