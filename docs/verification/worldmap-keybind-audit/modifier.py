from pathlib import Path
import os,json,subprocess,zipfile,shutil
root=Path.cwd(); base=root/'.local/worldmap-keybind-audit'; run=base/'client';java=root/'.local/logistics-art/runtime/jre.bundle/Contents/Home/bin'
cp=[p.replace('minecraft-patched-26.3.0.83.jar','minecraft-patched-26.3.0.83-merged.jar') for p in json.loads((root/'mods/infrastructure/build/runtime.json').read_text())['classpath'] if p.endswith('.jar') and not Path(p).name.startswith('ic2-neoforge-')]
(run/'mods').mkdir(parents=True,exist_ok=True)
for p in (root/'.local/boring-contact-local3/client/mods').glob('*.jar'):
 if p.name!='contact-probe.jar': shutil.copy2(p,run/'mods')
subprocess.run([str(java/'javac'),'-cp',os.pathsep.join(cp),'-d',str(base/'classes'),str(base/'KeyProbe.java')],check=True)
with zipfile.ZipFile(run/'mods/key-probe.jar','w') as z:
 for p in (base/'classes').rglob('*.class'):z.write(p,p.relative_to(base/'classes'))
 z.writestr('META-INF/neoforge.mods.toml','modLoader="javafml"\nloaderVersion="[4,)"\nlicense="All Rights Reserved"\n[[mods]]\nmodId="key_probe"\nversion="1"\ndisplayName="Key audit"\n')
opts=(run/'options.txt').read_text(); opts=opts.replace('key_gui.xaero_open_map:key.keyboard.f10','key_gui.xaero_open_map:key.keyboard.m:SHIFT').replace('key_key.inventory:key.keyboard.f10','key_key.inventory:key.keyboard.e:CONTROL');(run/'options.txt').write_text(opts)
(run/'config').mkdir(exist_ok=True);(run/'config/neoforge-client.toml').write_text('showLoadWarnings = false\n')
env=dict(os.environ);env.pop('MOD_CLASSES',None)
for phase in ['modifier']:
 with (base/(phase+'.log')).open('w') as log:
  cmd=[str(java/'java'),'-Dneoforge.disableBlaze3DValidation=true','--sun-misc-unsafe-memory-access=allow','--enable-native-access=ALL-UNNAMED','--add-opens','java.base/java.lang.invoke=ALL-UNNAMED','--add-exports','jdk.naming.dns/com.sun.jndi.dns=java.naming','-Xmx3G','-XstartOnFirstThread','-XX:StackShadowPages=32','-cp',os.pathsep.join(cp),'net.neoforged.fml.startup.Client','--username','KeyVerifier','--version','26.3','--gameDir',str(run),'--assetsDir',str(root/'.cache/gradle/caches/neoformruntime/assets'),'--assetIndex','34','--uuid','7c38c386b7a9407f926cc4ab54fe0018','--accessToken','0','--userType','legacy','--versionType','release','--width','854','--height','480']
  subprocess.run(cmd,cwd=run,env=env,stdout=log,stderr=subprocess.STDOUT,check=True,timeout=180)
 shutil.copy2(run/'options.txt',base/(phase+'-options.txt'))
 print(phase,(run/'second.txt').read_text(),flush=True)
