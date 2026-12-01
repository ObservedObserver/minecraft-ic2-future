"""Final thirteen-mod client, natural server ticks, native use packet and JVM save/restart."""
from pathlib import Path
import hashlib, json, os, shutil, subprocess, time, zipfile, sys

ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
BASE=ROOT/'.local/biome-local31';RUN=BASE/'client'
JAVA=ROOT/'.local/logistics-art/runtime/jre.bundle/Contents/Home/bin'
CP=[p.replace('minecraft-patched-26.3.0.83.jar','minecraft-patched-26.3.0.83-merged.jar')
    for p in json.loads((ROOT/'mods/music/build/runtime.json').read_text())['classpath'] if p.endswith('.jar')]
JAR=ROOT/'mods/ic2/build/libs/ic2-neoforge-26.3.0-local.31.jar'
old=json.loads((ROOT/'pack/mods.lock.json').read_text())
assert old['package']=='Minecraft26.3-Mods-NanoSaber-local30.zip'
resume = bool(sys.argv[1:])
assert resume or not (RUN/'saves/BiomeVerification').exists(), 'Preserve existing test world before rerunning'
(RUN/'mods').mkdir(parents=True,exist_ok=True)
assert resume or not list((RUN/'mods').glob('*.jar'))
with zipfile.ZipFile(ROOT/'.local/releases'/old['package']) as z:
    for row in old['mods']:
        if Path(row['file']).name.startswith('ic2-neoforge-'):continue
        data=z.read(old['package'][:-4]+'/'+row['file'])
        assert hashlib.sha256(data).hexdigest()==row['sha256']
        (RUN/'mods'/Path(row['file']).name).write_bytes(data)
shutil.copy2(JAR,RUN/'mods')
assert len([p for p in (RUN/'mods').glob('*.jar') if p.name!='biome-probe.jar'])==13
(HERE/'client-mods.json').write_text(json.dumps([
    {'file':p.name,'sha256':hashlib.sha256(p.read_bytes()).hexdigest()}
    for p in sorted((RUN/'mods').glob('*.jar')) if p.name!='biome-probe.jar'],indent=2)+'\n')
classes=BASE/'probe-classes';classes.mkdir(exist_ok=True)
subprocess.run([str(JAVA/'javac'),'-cp',os.pathsep.join(CP+[str(JAR)]),'-d',str(classes),str(HERE/'BiomeClientProbe.java')],check=True)
with zipfile.ZipFile(RUN/'mods/biome-probe.jar','w') as z:
    for p in classes.rglob('*.class'):z.write(p,p.relative_to(classes))
    z.writestr('META-INF/neoforge.mods.toml','modLoader="javafml"\nloaderVersion="[1,)"\nlicense="All Rights Reserved"\n[[mods]]\nmodId="biome_probe"\nversion="1"\ndisplayName="Biome verification"\n')
(RUN/'config').mkdir(exist_ok=True)
(RUN/'config/neoforge-client.toml').write_text('showLoadWarnings = false\n')
(RUN/'options.txt').write_text('enableVsync:false\nmaxFps:60\nrenderDistance:3\nsimulationDistance:5\nlang:zh_cn\nonboardAccessibility:false\ntutorialStep:none\n')

def wait_file(name,expected=None):
    deadline=time.monotonic()+180
    while time.monotonic()<deadline:
        if (RUN/'error.json').exists():raise RuntimeError((RUN/'error.json').read_text())
        if process.poll() is not None:raise RuntimeError(f'Client exited {process.returncode}; {log.name}')
        p=RUN/name
        if p.exists():
            try:
                if expected is None or json.loads(p.read_text())==expected:return
            except json.JSONDecodeError:pass
        time.sleep(.2)
    raise TimeoutError(name)

def command(value):
    request=value+' '+str(time.monotonic_ns());(RUN/'request.txt').write_text(request)
    wait_file('done.json',request)

for phase in (['restart'] if sys.argv[1:]==['restart'] else ['build','restart']):
    for name in ['ready.json','error.json','done.json','request.txt']:(RUN/name).unlink(missing_ok=True)
    env=dict(os.environ);env.pop('MOD_CLASSES',None)
    log=(BASE/f'client-{phase}.log').open('w')
    vm=['-Dneoforge.disableBlaze3DValidation=true','--sun-misc-unsafe-memory-access=allow','--enable-native-access=ALL-UNNAMED',
        '--add-opens','java.base/java.lang.invoke=ALL-UNNAMED','--add-exports','jdk.naming.dns/com.sun.jndi.dns=java.naming',
        '-Xmx3G','-XstartOnFirstThread','-XX:StackShadowPages=32']
    args=['--username','BiomeVerifier','--version','26.3','--gameDir',str(RUN),'--assetsDir',str(ROOT/'.cache/gradle/caches/neoformruntime/assets'),
          '--assetIndex','34','--uuid','7c38c386b7a9407f926cc4ab54fe0031','--accessToken','0','--userType','legacy',
          '--versionType','release','--width','1280','--height','800']
    process=subprocess.Popen([str(JAVA/'java'),*vm,'-cp',os.pathsep.join(CP),'net.neoforged.fml.startup.Client',*args],cwd=RUN,env=env,stdout=log,stderr=subprocess.STDOUT)
    print(phase,'PID',process.pid,flush=True)
    try:
        wait_file('ready.json')
        if phase=='build':
            command('setup');time.sleep(1);command('check');command('weather');command('prepare');time.sleep(3);command('checklive')
        else:
            command('restore')
            assert json.loads((RUN/'before-restart.json').read_text())==json.loads((RUN/'after-restart.json').read_text())
            assert json.loads((RUN/'after-restart.json').read_text())==json.loads((RUN/'after-recompute.json').read_text())
            pack=RUN/'saves/BiomeVerification/datapacks/biome-proof'
            (pack/'data/ic2/tags/worldgen/biome/biome_types').mkdir(parents=True)
            (pack/'pack.mcmeta').write_text(json.dumps({'pack':{'min_format':[121,0],'max_format':[121,0],'description':'Isolated IC2 reload verification'}}))
            (pack/'data/ic2/tags/worldgen/biome/biome_types/wet.json').write_text(json.dumps({'replace':True,'values':[]}))
            command('reload-on');command('override');command('reload-off');command('restoredtags')
        (RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()))
        process.wait(timeout=90);assert process.returncode==0
    finally:
        if process.poll() is None:
            (RUN/'request.txt').write_text('quit')
            try:process.wait(timeout=30)
            except subprocess.TimeoutExpired:process.terminate();process.wait(timeout=20)
        log.close()
for p in RUN.glob('*.json'):
    if p.name.startswith(('before-','after-','classifications','machines','solar-weather','override','restoredtags')):shutil.copy2(p,HERE)
print('Passed thirteen-mod biome classification, consumers, JVM persistence and live data-pack override/reload',flush=True)
