from pathlib import Path
import json,os,subprocess,sys
root=Path.cwd();mode=sys.argv[1];base=Path(sys.argv[2]).resolve() if len(sys.argv)>2 else root/'.local/wireless-relay';run=base/mode
cp=json.loads((base/'runtime.json').read_text())['runGameTestServer']['classpath'];cp=[p for p in cp if p.endswith('.jar')]
java=Path(os.environ['JAVA_HOME'])/'bin/java'
vm=['--sun-misc-unsafe-memory-access=allow','--enable-native-access=ALL-UNNAMED','--add-opens','java.base/java.lang.invoke=ALL-UNNAMED','--add-exports','jdk.naming.dns/com.sun.jndi.dns=java.naming','-Xmx2G']
main='net.neoforged.fml.startup.Server';args=['--nogui']
if mode=='client':
 main='net.neoforged.fml.startup.Client';cp=[p.replace('minecraft-patched-26.3.0.83.jar','minecraft-patched-26.3.0.83-merged.jar') for p in cp];vm+=['-XstartOnFirstThread','-XX:StackShadowPages=32']
 args=['--username','WirelessVerifier','--version','26.3','--gameDir',str(run),'--assetsDir',str(root/'.cache/gradle/caches/neoformruntime/assets'),'--assetIndex','34','--uuid','8c38c386b7a9407f926cc4ab54fe0018','--accessToken','0','--userType','legacy','--versionType','release','--width','1440','--height','1000','--quickPlayMultiplayer','127.0.0.1:25598']
env=dict(os.environ);env.pop('MOD_CLASSES',None)
raise SystemExit(subprocess.call([str(java),*vm,'-cp',os.pathsep.join(cp),main,*args],cwd=run,env=env))
