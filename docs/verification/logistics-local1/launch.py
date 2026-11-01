"""Launch the candidate JAR in an isolated directory, using the exported dev runtime."""
from pathlib import Path
import json, os, subprocess, sys
root=Path(__file__).resolve().parents[3]
mode=sys.argv[1]
base=root/'.local/logistics-local1'
run=Path(os.environ.get('LOGISTICS_VERIFY_RUN',str(base)))/mode
cp=json.loads((base/'runtime.json').read_text())['runGameTestServer']['classpath']
cp=[p for p in cp if p.endswith('.jar')]
java=Path(os.environ['JAVA_HOME'])/'bin/java'
vm=['--sun-misc-unsafe-memory-access=allow','--enable-native-access=ALL-UNNAMED','--add-opens','java.base/java.lang.invoke=ALL-UNNAMED','--add-exports','jdk.naming.dns/com.sun.jndi.dns=java.naming','-Xmx2G']
main='net.neoforged.fml.startup.Server';args=['--nogui']
if mode=='client':
    main='net.neoforged.fml.startup.Client'
    cp=[p.replace('minecraft-patched-26.3.0.83.jar','minecraft-patched-26.3.0.83-merged.jar') for p in cp]
    vm+=['-XstartOnFirstThread','-XX:StackShadowPages=32']
    args=['--username','LogiVerifier','--version','26.3','--gameDir',str(run),'--assetsDir',str(root/'.cache/gradle/caches/neoformruntime/assets'),'--assetIndex','34','--uuid','a586fe38f4584dbeb7293b190af78a55','--accessToken','0','--userType','legacy','--versionType','release','--width','1280','--height','800','--quickPlayMultiplayer','127.0.0.1:25596']
env=dict(os.environ);env.pop('MOD_CLASSES',None)
command=[str(java),*vm,'-cp',os.pathsep.join(cp),main,*args]
if len(sys.argv)>2 and sys.argv[2]=='--print':
    print(json.dumps(command));sys.exit()
raise SystemExit(subprocess.call(command,cwd=run,env=env))
