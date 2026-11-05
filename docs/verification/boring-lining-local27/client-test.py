"""Final eleven-mod client: real menu clicks, input packets and JVM persistence."""
from pathlib import Path
import json, os, shutil, subprocess, time, zipfile, sys

ROOT=Path(__file__).resolve().parents[3]
HERE=Path(__file__).resolve().parent
BASE=ROOT/'.local/boring-lining'
RUN=BASE/'client'
JAVA=Path(os.environ.get('JAVA_HOME',ROOT/'.local/logistics-art/runtime/jre.bundle/Contents/Home'))/'bin'
CP=[p.replace('minecraft-patched-26.3.0.83.jar','minecraft-patched-26.3.0.83-merged.jar')
    for p in json.loads((BASE/'runtime.json').read_text())['classpath'] if p.endswith('.jar')]
JAR=ROOT/'mods/ic2/build/libs/ic2-neoforge-26.3.0-local.27.jar'

def wait_file(name,expected=None):
    deadline=time.monotonic()+180
    while time.monotonic()<deadline:
        if (RUN/'error.json').exists():raise RuntimeError((RUN/'error.json').read_text())
        if process.poll() is not None:raise RuntimeError(f'Client exited {process.returncode}; {log.name}')
        path=RUN/name
        if path.exists() and (expected is None or json.loads(path.read_text())==expected):return
        time.sleep(.2)
    raise TimeoutError(name)

def command(text):
    text += ' ' + str(time.monotonic_ns())
    (RUN/'request.txt').write_text(text)
    wait_file('done.json',text)

def snapshot(name):
    command('snapshot '+name)
    return json.loads((RUN/(name+'.json')).read_text())

(RUN/'mods').mkdir(parents=True,exist_ok=True)
for path in (RUN/'mods').glob('*.jar'):path.unlink() # Private test mods directory only.
with zipfile.ZipFile(ROOT/'.local/releases/Minecraft26.3-Mods-RecipeBook-local26.zip') as bundle:
    for name in bundle.namelist():
        if '/mods/'in name and name.endswith('.jar') and not Path(name).name.startswith('ic2-'):
            (RUN/'mods'/Path(name).name).write_bytes(bundle.read(name))
shutil.copy2(JAR,RUN/'mods')
subprocess.run([str(JAVA/'javac'),'-cp',os.pathsep.join(CP+[str(JAR)]),'-d',str(BASE/'classes'),str(HERE/'LiningClientProbe.java')],check=True)
with zipfile.ZipFile(RUN/'mods/lining-probe.jar','w') as jar:
    for path in (BASE/'classes').rglob('*.class'):jar.write(path,path.relative_to(BASE/'classes'))
    jar.writestr('META-INF/neoforge.mods.toml','modLoader="javafml"\nloaderVersion="[4,)"\nlicense="All Rights Reserved"\n[[mods]]\nmodId="lining_probe"\nversion="1"\ndisplayName="Lining verification"\n')
(RUN/'config').mkdir(exist_ok=True)
config=RUN/'config/neoforge-client.toml'
if not config.exists():config.write_text('showLoadWarnings = false\n')
else:config.write_text(config.read_text().replace('showLoadWarnings = true','showLoadWarnings = false'))
if not (RUN/'options.txt').exists():
    (RUN/'options.txt').write_text('enableVsync:false\nmaxFps:60\nrenderDistance:3\nsimulationDistance:3\nlang:zh_cn\nonboardAccessibility:false\ntutorialStep:none\n')
visual=len(sys.argv)>1 and sys.argv[1]=='visual'
for phase in (['visual'] if visual else ['build','restart']):
    for name in ['ready.json','error.json','done.json','request.txt']:(RUN/name).unlink(missing_ok=True)
    vm=['-Dneoforge.disableBlaze3DValidation=true','--sun-misc-unsafe-memory-access=allow','--enable-native-access=ALL-UNNAMED',
        '--add-opens','java.base/java.lang.invoke=ALL-UNNAMED','--add-exports','jdk.naming.dns/com.sun.jndi.dns=java.naming',
        '-Xmx3G','-XstartOnFirstThread','-XX:StackShadowPages=32']
    args=['--username','LiningVerifier','--version','26.3','--gameDir',str(RUN),'--assetsDir',str(ROOT/'.cache/gradle/caches/neoformruntime/assets'),
          '--assetIndex','34','--uuid','7c38c386b7a9407f926cc4ab54fe0018','--accessToken','0','--userType','legacy',
          '--versionType','release','--width','1280','--height','800']
    env=dict(os.environ);env.pop('MOD_CLASSES',None)
    log=(BASE/('client-'+phase+'.log')).open('w')
    process=subprocess.Popen([str(JAVA/'java'),*vm,'-cp',os.pathsep.join(CP),'net.neoforged.fml.startup.Client',*args],cwd=RUN,env=env,stdout=log,stderr=subprocess.STDOUT)
    print(phase,'client PID',process.pid,flush=True)
    try:
        wait_file('ready.json')
        if phase=='build':
            command('setup');time.sleep(1)
            command('button 0');command('insert 3');time.sleep(.5)
            invalid_before=snapshot('invalid-before')
            command('button 2');time.sleep(.5);command('drive true');time.sleep(1)
            invalid_after=snapshot('invalid-after')
            assert invalid_after['status']=='material_invalid' and invalid_after['position']==invalid_before['position']
            assert invalid_after['head_damage']==0 and invalid_after['slots']==invalid_before['slots']
            command('capture invalid-material-hud');command('drive false');command('menu');time.sleep(.5)
            for index,name in enumerate(['bricks','concrete','planks']):
                if index:command('menu');time.sleep(.5)
                command('insert '+str(index));time.sleep(.5)
                before=snapshot(name+'-before')
                assert before['mode']==2
                if index==0:command('capture assembly-bricks')
                command('button 2');time.sleep(.5)
                command('drive true');time.sleep(2.5);command('drive false');time.sleep(.5)
                after=snapshot(name+'-after')
                assert after['anchor']!=before['anchor'],(name,before,after)
                assert after[name+'_placed']>before[name+'_placed'],(name,before,after)
                print(name,'placed',after[name+'_placed'],'anchor',after['anchor'],flush=True)
            command('seven');time.sleep(1)
            command('insert 0');command('button 0');command('button 3');command('button 3');time.sleep(.5)
            before=snapshot('seven-before')
            assert before['head_size']==7 and before['gear']==2 and before['head_max_damage']==524288
            command('capture assembly-seven')
            command('button 2');time.sleep(.5)
            command('record true');command('drive true');time.sleep(3.8);command('drive false');time.sleep(.4)
            command('record false seven-trajectory')
            after=snapshot('seven-after')
            assert after['position']!=before['position'] and after['head_damage']>0
            samples=json.loads((RUN/'seven-trajectory.json').read_text())
            delta=[a['z']-b['z'] for a,b in zip(samples,samples[1:])]
            moving=[d for d in delta if d>1e-7]
            assert len(moving)>20 and min(delta)>-1e-6 and max(moving)<.3,(len(moving),min(delta),max(moving))
            (RUN/'trajectory-summary.json').write_text(json.dumps({'samples':len(samples),'moving_samples':len(moving),
                'maximum_tick_distance':max(moving),'mean_moving_distance':sum(moving)/len(moving),'monotonic':True},indent=2))
            print('Seven-head turbo client movement:',len(moving),'fractional samples; max tick distance',max(moving),flush=True)
            command('menu');time.sleep(1)
            saved=snapshot('before-restart')
            assert not saved['rider']
            command('view');time.sleep(1);command('capture seven-final-model')
        elif phase=='restart':
            saved=json.loads((RUN/'before-restart.json').read_text())
            after=snapshot('after-restart')
            assert not after['rider']
            for key in ['uuid','position','anchor','energy','battery','mode','slots','bricks_placed','concrete_placed','planks_placed',
                        'gear','head_size','head_damage','head_max_damage','in_transit','travel_progress','travel_ticks']:
                assert after[key]==saved[key],(key,saved[key],after[key])
            print('Saved machine, inventory, EU and all three wall materials survived JVM restart',flush=True)
        else:
            command('view');time.sleep(1);command('capture seven-final-model')
        (RUN/'request.txt').write_text('quit');process.wait(timeout=90);assert process.returncode==0
    except BaseException:
        (RUN/'request.txt').write_text('quit')
        try:process.wait(timeout=30)
        except subprocess.TimeoutExpired:process.terminate()
        raise
    finally:log.close()
for pattern in ['*-before.json','*-after.json','*-restart.json','*trajectory*.json']:
    for path in RUN.glob(pattern):shutil.copy2(path,HERE)
for path in (RUN/'screenshots').glob('*.png'):shutil.copy2(path,HERE)
print('Visual capture completed' if visual else 'Final eleven-mod client and restart passed',flush=True)
