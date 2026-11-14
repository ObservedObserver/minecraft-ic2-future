"""Fifteen production JAR client, plus a separate disposable observation probe."""
from pathlib import Path
import hashlib,json,os,shutil,subprocess,sys,time,zipfile
ROOT=Path(__file__).resolve().parents[3]; HERE=Path(__file__).resolve().parent
BASE=ROOT/'.local/carbine-local26'; PHASE=os.environ.get('UTILITY_PHASE','after'); RUN=BASE/PHASE
JAVA=Path(os.environ.get('JAVA_HOME',str(ROOT/'.local/logistics-art/runtime/jre.bundle/Contents/Home')))/'bin'
JAR=(ROOT/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.25.jar') if PHASE=='before' else ROOT/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.26.jar'
CP=[p.replace('minecraft-patched-26.3.0.83.jar','minecraft-patched-26.3.0.83-merged.jar') for p in json.loads((ROOT/'mods/firearms/build/runtime.json').read_text())['classpath'] if p.endswith('.jar')]
def state(name='client'):
    if (RUN/'error.json').exists():raise RuntimeError((RUN/'error.json').read_text())
    return json.loads((RUN/f'{name}-state.json').read_text())
def command(value,timeout=30):
    request=value+' '+str(time.monotonic_ns());(RUN/'request.txt').write_text(request)
    if value=='quit':return
    deadline=time.monotonic()+timeout
    while time.monotonic()<deadline:
        if (RUN/'error.json').exists():raise RuntimeError((RUN/'error.json').read_text())
        try:
            if json.loads((RUN/'done.json').read_text())==request:return
        except (FileNotFoundError,json.JSONDecodeError):pass
        time.sleep(.1)
    raise TimeoutError(value)
def launch():
    (RUN/'ready.json').unlink(missing_ok=True)
    (RUN/'mods').mkdir(parents=True,exist_ok=True)
    for stale in (RUN/'mods').glob('firearms-*.jar'):
        if stale.name!=JAR.name:stale.unlink()
    old=json.loads((HERE/'base.lock.json').read_text())
    with zipfile.ZipFile(ROOT/'.local/releases'/old['package']) as z:
        for row in old['mods']:
            if Path(row['file']).name.startswith('firearms-'):continue
            data=z.read(old['package'][:-4]+'/'+row['file'])
            assert hashlib.sha256(data).hexdigest()==row['sha256']
            (RUN/'mods'/Path(row['file']).name).write_bytes(data)
    shutil.copy2(JAR,RUN/'mods')
    artifacts=[p for p in sorted((RUN/'mods').glob('*.jar')) if p.name!='carbine-probe.jar']
    assert len(artifacts)==15
    (HERE/(PHASE+'-client-mods.json')).write_text(json.dumps([{'file':p.name,'bytes':p.stat().st_size,'sha256':hashlib.sha256(p.read_bytes()).hexdigest()} for p in artifacts],indent=2)+'\n')
    classes=BASE/('probe-classes-'+PHASE)
    if classes.exists():shutil.rmtree(classes)
    classes.mkdir()
    subprocess.run([str(JAVA/'javac'),'-cp',os.pathsep.join(CP+[str(JAR)]),'-d',str(classes),str(HERE/'CarbineProbe.java')],check=True)
    with zipfile.ZipFile(RUN/'mods/carbine-probe.jar','w') as z:
        for p in classes.rglob('*.class'):z.write(p,p.relative_to(classes))
        z.write(HERE/'test_skin.png','assets/carbine_probe/textures/test_skin.png')
        z.writestr('META-INF/neoforge.mods.toml','modLoader="javafml"\nloaderVersion="[1,)"\nlicense="All Rights Reserved"\n[[mods]]\nmodId="carbine_probe"\nversion="1"\ndisplayName="Carbine verification"\n')
    (RUN/'config').mkdir(exist_ok=True)
    (RUN/'config/neoforge-client.toml').write_text('showLoadWarnings = false\n')
    if not (RUN/'options.txt').exists():(RUN/'options.txt').write_text('enableVsync:false\nmaxFps:60\nrenderDistance:3\nsimulationDistance:5\nlang:zh_cn\nonboardAccessibility:false\ntutorialStep:none\nguiScale:2\n')
    for name in ['ready.json','error.json','done.json','request.txt','client-state.json','server-state.json','camera-state.json','caliber-state.json','caliber-labels.json']:(RUN/name).unlink(missing_ok=True)
    env=dict(os.environ);env.pop('MOD_CLASSES',None)
    log=(BASE/f'client-{PHASE}-{time.time_ns()}.log').open('w');(BASE/f'latest-log-{PHASE}.txt').write_text(log.name)
    vm=['-Dneoforge.disableBlaze3DValidation=true','--sun-misc-unsafe-memory-access=allow','--enable-native-access=ALL-UNNAMED','--add-opens','java.base/java.lang.invoke=ALL-UNNAMED','--add-exports','jdk.naming.dns/com.sun.jndi.dns=java.naming','-Xmx3G','-XstartOnFirstThread','-XX:StackShadowPages=32']
    args=['--username',('RifleObserver' if PHASE=='observer' else 'CarbineVerifier'),'--version','26.3','--gameDir',str(RUN),'--assetsDir',str(ROOT/'.cache/gradle/caches/neoformruntime/assets'),'--assetIndex','34','--uuid',('7c38c386b7a9407f926cc4ab54fe0032' if PHASE=='observer' else '7c38c386b7a9407f926cc4ab54fe0031'),'--accessToken','0','--userType','legacy','--versionType','release','--width','1280','--height','800']
    if PHASE=='observer':vm.append('-Dfirearms.probe.join=127.0.0.1:25590')
    p=subprocess.Popen([str(JAVA/'java'),*vm,'-cp',os.pathsep.join(CP),'net.neoforged.fml.startup.Client',*args],cwd=RUN,env=env,stdout=log,stderr=subprocess.STDOUT,start_new_session=True)
    (BASE/f'pid-{PHASE}.txt').write_text(str(p.pid));print('Started',p.pid,log.name)
if __name__=='__main__':
    if sys.argv[1]=='start':launch()
    elif sys.argv[1]=='state':print(json.dumps({'client':state(),'server':state('server')},ensure_ascii=False,indent=2))
    elif sys.argv[1]=='quit':(RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()))
    else:command(' '.join(sys.argv[1:]));print('Done')
