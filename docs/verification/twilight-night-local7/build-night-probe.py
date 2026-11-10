import json,subprocess,pathlib,os,zipfile,sys
root=pathlib.Path.cwd();cp=json.load(open('.local/wireless-relay/runtime.json'))['runGameTestServer']['classpath'];cp=[p.replace('minecraft-patched-26.3.0.83.jar','minecraft-patched-26.3.0.83-merged.jar') for p in cp if p.endswith('.jar')];cp+=list(map(str,(root/'.local/iris-audit/night-after/mods').glob('*.jar')))
subprocess.run([str(root/'.local/logistics-art/runtime/jre.bundle/Contents/Home/bin/javac'),'-cp',os.pathsep.join(cp),'-d','.local/iris-audit/night-probe-classes','.local/iris-audit/NightProbe.java'],check=True)
for target in sys.argv[1:]:
 with zipfile.ZipFile('.local/iris-audit/'+target+'/mods/night-probe.jar','w') as z:
  for p in pathlib.Path('.local/iris-audit/night-probe-classes').rglob('*.class'):z.write(p,p.relative_to('.local/iris-audit/night-probe-classes'))
  z.writestr('META-INF/neoforge.mods.toml','modLoader="javafml"\nloaderVersion="[4,)"\nlicense="All Rights Reserved"\n[[mods]]\nmodId="night_probe"\nversion="1"\ndisplayName="Night verification"\n')
