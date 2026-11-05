from pathlib import Path
import json,os,subprocess,sys
root=Path(__file__).resolve().parents[3];base=root/'.local/packaging-local2';run=base/'copy-only-client 中文'
cp=json.loads((base/'runtime.json').read_text())['runGameTestServer']['classpath']
cp=[p.replace('minecraft-patched-26.3.0.83.jar','minecraft-patched-26.3.0.83-merged.jar') for p in cp if p.endswith('.jar')]
java=root/'.local/logistics-art/runtime/jre.bundle/Contents/Home/bin/java'
vm=['-Dneoforge.disableBlaze3DValidation=true','--sun-misc-unsafe-memory-access=allow','--enable-native-access=ALL-UNNAMED','--add-opens','java.base/java.lang.invoke=ALL-UNNAMED','--add-exports','jdk.naming.dns/com.sun.jndi.dns=java.naming','-Xmx3G','-XstartOnFirstThread','-XX:StackShadowPages=32']
if 'reopen' in sys.argv:vm+=['-Dpackaging.reopen=true']
args=['--username','PackVerifier','--version','26.3','--gameDir',str(run),'--assetsDir',str(root/'.cache/gradle/caches/neoformruntime/assets'),'--assetIndex','34','--uuid','6c38c386b7a9407f926cc4ab54fe0019','--accessToken','0','--userType','legacy','--versionType','release','--width','1280','--height','900']
env=dict(os.environ);env.pop('MOD_CLASSES',None)
with open(base/('client-'+sys.argv[1]+'.log'),'w') as log:
 raise SystemExit(subprocess.call([str(java),*vm,'-cp',os.pathsep.join(cp),'net.neoforged.fml.startup.Client',*args],cwd=run,env=env,stdout=log,stderr=subprocess.STDOUT))
