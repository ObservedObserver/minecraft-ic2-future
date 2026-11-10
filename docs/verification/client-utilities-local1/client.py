"""Isolated fourteen-production-mod client, plus a separate disposable observation probe."""
from pathlib import Path
import hashlib,json,os,shutil,subprocess,sys,time,zipfile
ROOT=Path(__file__).resolve().parents[3]; HERE=Path(__file__).resolve().parent
BASE=ROOT/'.local/client-utilities'; RUN=BASE/'client'; JAVA=ROOT/'.local/logistics-art/runtime/jre.bundle/Contents/Home/bin'
JAR=ROOT/'mods/client-utilities/build/libs/client-utilities-neoforge-26.3.0-local.1.jar'
CP=[p.replace('minecraft-patched-26.3.0.83.jar','minecraft-patched-26.3.0.83-merged.jar') for p in json.loads((ROOT/'mods/client-utilities/build/runtime.json').read_text())['classpath'] if p.endswith('.jar')]
def state(name='client'):
    if (RUN/'error.json').exists():raise RuntimeError((RUN/'error.json').read_text())
    return json.loads((RUN/f'{name}-state.json').read_text())
def command(value,timeout=30):
    request=value+' '+str(time.monotonic_ns());(RUN/'request.txt').write_text(request)
    deadline=time.monotonic()+timeout
    while time.monotonic()<deadline:
        if (RUN/'error.json').exists():raise RuntimeError((RUN/'error.json').read_text())
        try:
            if json.loads((RUN/'done.json').read_text())==request:return
        except (FileNotFoundError,json.JSONDecodeError):pass
        time.sleep(.1)
    raise TimeoutError(value)
def launch():
    (RUN/'mods').mkdir(parents=True,exist_ok=True)
    if not list((RUN/'mods').glob('*.jar')):
        old=json.loads((ROOT/'pack/mods.lock.json').read_text());assert old['package']=='Minecraft26.3-Mods-Biome-local31.zip'
        with zipfile.ZipFile(ROOT/'.local/releases'/old['package']) as z:
            for row in old['mods']:
                data=z.read(old['package'][:-4]+'/'+row['file']);assert hashlib.sha256(data).hexdigest()==row['sha256']
                if 'twilightforest-' in row['file']:continue
                (RUN/'mods'/Path(row['file']).name).write_bytes(data)
        twilight=ROOT/'.local/releases/twilightforest-26.3-4.9-local.7-universal.jar'
        assert hashlib.sha256(twilight.read_bytes()).hexdigest()=='70e15b531dfc64ca82f5484471e91ce908b9671db69bc89956bdf393ac4138fa'
        shutil.copy2(twilight,RUN/'mods')
    shutil.copy2(JAR,RUN/'mods')
    artifacts=[p for p in sorted((RUN/'mods').glob('*.jar')) if p.name!='utilities-probe.jar'];assert len(artifacts)==14
    (HERE/'client-mods.json').write_text(json.dumps([{'file':p.name,'bytes':p.stat().st_size,'sha256':hashlib.sha256(p.read_bytes()).hexdigest()} for p in artifacts],indent=2)+'\n')
    classes=BASE/'probe-classes';classes.mkdir(exist_ok=True)
    subprocess.run([str(JAVA/'javac'),'-cp',os.pathsep.join(CP+[str(p) for p in artifacts]),'-d',str(classes),str(HERE/'UtilitiesProbe.java')],check=True)
    with zipfile.ZipFile(RUN/'mods/utilities-probe.jar','w') as z:
        for p in classes.rglob('*.class'):z.write(p,p.relative_to(classes))
        z.writestr('META-INF/neoforge.mods.toml','modLoader="javafml"\nloaderVersion="[1,)"\nlicense="All Rights Reserved"\n[[mods]]\nmodId="utilities_probe"\nversion="1"\ndisplayName="Utility verification"\n')
    (RUN/'config').mkdir(exist_ok=True)
    (RUN/'config/neoforge-client.toml').write_text('showLoadWarnings = false\n')
    if not (RUN/'options.txt').exists():(RUN/'options.txt').write_text('enableVsync:false\nmaxFps:60\nrenderDistance:3\nsimulationDistance:5\nlang:zh_cn\nonboardAccessibility:false\ntutorialStep:none\nguiScale:2\n')
    for name in ['ready.json','error.json','done.json','request.txt','client-state.json','server-state.json']:(RUN/name).unlink(missing_ok=True)
    env=dict(os.environ);env.pop('MOD_CLASSES',None)
    log=(BASE/f'client-{time.time_ns()}.log').open('w');(BASE/'latest-log.txt').write_text(log.name)
    vm=['-Dneoforge.disableBlaze3DValidation=true','--sun-misc-unsafe-memory-access=allow','--enable-native-access=ALL-UNNAMED','--add-opens','java.base/java.lang.invoke=ALL-UNNAMED','--add-exports','jdk.naming.dns/com.sun.jndi.dns=java.naming','-Xmx3G','-XstartOnFirstThread','-XX:StackShadowPages=32']
    args=['--username','UtilityVerifier','--version','26.3','--gameDir',str(RUN),'--assetsDir',str(ROOT/'.cache/gradle/caches/neoformruntime/assets'),'--assetIndex','34','--uuid','7c38c386b7a9407f926cc4ab54fe0031','--accessToken','0','--userType','legacy','--versionType','release','--width','1280','--height','800']
    p=subprocess.Popen([str(JAVA/'java'),*vm,'-cp',os.pathsep.join(CP),'net.neoforged.fml.startup.Client',*args],cwd=RUN,env=env,stdout=log,stderr=subprocess.STDOUT,start_new_session=True)
    (BASE/'pid.txt').write_text(str(p.pid));print('Started',p.pid,log.name)
if __name__=='__main__':
    if sys.argv[1]=='start':launch()
    elif sys.argv[1]=='state':print(json.dumps({'client':state(),'server':state('server')},ensure_ascii=False,indent=2))
    elif sys.argv[1]=='quit':(RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()))
    else:command(' '.join(sys.argv[1:]));print('Done')
