from pathlib import Path
import os,json,subprocess,sys,zipfile,shutil
root=Path.cwd();base=root/'.local/tbm-dev';run=base/'client';run.mkdir(exist_ok=True);(run/'mods').mkdir(exist_ok=True)
cp=json.loads((root/'.local/tbm-dev/runtime.json').read_text())['runGameTestServer']['classpath'];cp=[p.replace('minecraft-patched-26.3.0.83.jar','minecraft-patched-26.3.0.83-merged.jar') for p in cp if p.endswith('.jar')]
java=root/'.local/logistics-art/runtime/jre.bundle/Contents/Home/bin'
jar=root/'mods/ic2/build/libs/ic2-neoforge-26.3.0-local.25.jar'
if sys.argv[1]=='build':
 shutil.copy2(jar,run/'mods'/jar.name)
 subprocess.run([str(java/'javac'),'-cp',os.pathsep.join(cp+[str(jar)]),'-d',str(base/'probe-classes'),str(base/'BoringClientProbe.java')],check=True)
 with zipfile.ZipFile(run/'mods/boring-client-probe.jar','w') as z:
  for p in (base/'probe-classes').rglob('*.class'):z.write(p,p.relative_to(base/'probe-classes'))
  z.writestr('META-INF/neoforge.mods.toml','modLoader="javafml"\nloaderVersion="[4,)"\nlicense="All Rights Reserved"\n[[mods]]\nmodId="boring_client_probe"\nversion="1"\ndisplayName="Boring development probe"\n')
else:
 vm=['-Dneoforge.disableBlaze3DValidation=true','--sun-misc-unsafe-memory-access=allow','--enable-native-access=ALL-UNNAMED','--add-opens','java.base/java.lang.invoke=ALL-UNNAMED','--add-exports','jdk.naming.dns/com.sun.jndi.dns=java.naming','-Xmx3G','-XstartOnFirstThread','-XX:StackShadowPages=32']
 args=['--username','BoringVerifier','--version','26.3','--gameDir',str(run),'--assetsDir',str(root/'.cache/gradle/caches/neoformruntime/assets'),'--assetIndex','34','--uuid','5c38c386b7a9407f926cc4ab54fe0018','--accessToken','0','--userType','legacy','--versionType','release','--width','1440','--height','1000']
 env=dict(os.environ);env.pop('MOD_CLASSES',None)
 with open(base/(sys.argv[2]+'.log'),'w') as log:raise SystemExit(subprocess.call([str(java/'java'),*vm,'-cp',os.pathsep.join(cp),'net.neoforged.fml.startup.Client',*args],cwd=run,env=env,stdout=log,stderr=subprocess.STDOUT))
