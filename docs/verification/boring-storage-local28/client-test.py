"""Final eleven-mod client: real menu clicks, input packets and JVM persistence."""
from pathlib import Path
import json, os, shutil, subprocess, time, zipfile, sys

ROOT=Path(__file__).resolve().parents[3]
HERE=Path(__file__).resolve().parent
BASE=ROOT/'.local/boring-storage'
RUN=BASE/'client'
JAVA=Path(os.environ.get('JAVA_HOME',ROOT/'.local/logistics-art/runtime/jre.bundle/Contents/Home'))/'bin'
CP=[p.replace('minecraft-patched-26.3.0.83.jar','minecraft-patched-26.3.0.83-merged.jar')
    for p in json.loads((BASE/'runtime.json').read_text())['classpath'] if p.endswith('.jar')]
JAR=ROOT/'mods/ic2/build/libs/ic2-neoforge-26.3.0-local.28.jar'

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
with zipfile.ZipFile(ROOT/'.local/releases/Minecraft26.3-Mods-Boring-local27.zip') as bundle:
    for name in bundle.namelist():
        if '/mods/'in name and name.endswith('.jar') and not Path(name).name.startswith('ic2-'):
            (RUN/'mods'/Path(name).name).write_bytes(bundle.read(name))
shutil.copy2(JAR,RUN/'mods')
subprocess.run([str(JAVA/'javac'),'-cp',os.pathsep.join(CP+[str(JAR)]),'-d',str(BASE/'classes'),str(HERE/'StorageClientProbe.java')],check=True)
with zipfile.ZipFile(RUN/'mods/storage-probe.jar','w') as jar:
    for path in (BASE/'classes').rglob('*.class'):jar.write(path,path.relative_to(BASE/'classes'))
    jar.writestr('META-INF/neoforge.mods.toml','modLoader="javafml"\nloaderVersion="[4,)"\nlicense="All Rights Reserved"\n[[mods]]\nmodId="storage_probe"\nversion="1"\ndisplayName="Storage verification"\n')
(RUN/'config').mkdir(exist_ok=True)
config=RUN/'config/neoforge-client.toml'
if not config.exists():config.write_text('showLoadWarnings = false\n')
else:config.write_text(config.read_text().replace('showLoadWarnings = true','showLoadWarnings = false'))
if not (RUN/'options.txt').exists():
    (RUN/'options.txt').write_text('enableVsync:false\nmaxFps:60\nrenderDistance:3\nsimulationDistance:3\nlang:zh_cn\nonboardAccessibility:false\ntutorialStep:none\n')
phases = sys.argv[1:] or ['legacy','build','restart']
for phase in phases:
    for name in ['ready.json','error.json','done.json','request.txt']:(RUN/name).unlink(missing_ok=True)
    for path in (RUN/'mods').glob('ic2-*.jar'):path.unlink()
    if phase == 'legacy':
        with zipfile.ZipFile(ROOT/'.local/releases/Minecraft26.3-Mods-Boring-local27.zip') as bundle:
            name=next(n for n in bundle.namelist() if n.endswith('ic2-neoforge-26.3.0-local.27.jar'))
            (RUN/'mods'/Path(name).name).write_bytes(bundle.read(name))
    else:shutil.copy2(JAR,RUN/'mods')
    vm=['-Dneoforge.disableBlaze3DValidation=true','--sun-misc-unsafe-memory-access=allow','--enable-native-access=ALL-UNNAMED',
        '--add-opens','java.base/java.lang.invoke=ALL-UNNAMED','--add-exports','jdk.naming.dns/com.sun.jndi.dns=java.naming',
        '-Xmx3G','-XstartOnFirstThread','-XX:StackShadowPages=32']
    args=['--username','StorageVerifier','--version','26.3','--gameDir',str(RUN),'--assetsDir',str(ROOT/'.cache/gradle/caches/neoformruntime/assets'),
          '--assetIndex','34','--uuid','7c38c386b7a9407f926cc4ab54fe0018','--accessToken','0','--userType','legacy',
          '--versionType','release','--width','1280','--height','800']
    env=dict(os.environ);env.pop('MOD_CLASSES',None)
    log=(BASE/('client-'+phase+'.log')).open('w')
    process=subprocess.Popen([str(JAVA/'java'),*vm,'-cp',os.pathsep.join(CP),'net.neoforged.fml.startup.Client',*args],cwd=RUN,env=env,stdout=log,stderr=subprocess.STDOUT)
    print(phase,'client PID',process.pid,flush=True)
    try:
        wait_file('ready.json')
        if phase=='legacy':
            command('legacy');time.sleep(.6)
            before=snapshot('legacy-before')
            assert len(before['slots'])==36
        elif phase=='build':
            if 'legacy' in phases:
                upgrade=snapshot('upgraded')
                old=json.loads((RUN/'legacy-before.json').read_text())
                assert upgrade['uuid']==old['uuid'] and upgrade['energy']==old['energy']
                assert upgrade['material_count']==76 and upgrade['cargo_capacity']==108 and upgrade['supply_capacity']==27
                assert upgrade['slots'][10]==old['slots'][10] and upgrade['slots'][35]==old['slots'][35]
                assert not upgrade['automatic'] and len(upgrade['slots'])==170
                print('Actual local27 world upgraded with all contents conserved',flush=True)
            command('setup');time.sleep(.6)
            command('capture assembly-tab')
            command('click 核心货仓');time.sleep(.3)
            command('click 下一页');time.sleep(.3)
            cargo=snapshot('cargo-page-two');assert cargo['page']==1 and cargo['tab']==1
            command('capture cargo-tab-page-two')
            command('slot 36 0 PICKUP');time.sleep(.2)
            command('slot 198 0 PICKUP');time.sleep(.2)
            cargo=snapshot('cargo-taken');assert cargo['slots'][36]=='0 minecraft:air'
            command('slot 198 0 PICKUP');command('slot 36 0 PICKUP');time.sleep(.2)
            command('click 管壁材料');time.sleep(.3)
            command('slot 198 0 PICKUP');command('slot 170 0 PICKUP');command('slot 7 0 PICKUP');time.sleep(.3)
            supply=snapshot('supply-filled');assert supply['material_count']==32 and supply['cargo_capacity']==108
            command('click 管壁：缺口补壁');time.sleep(.3)
            command('capture lining-tab')
            command('click 下一页');time.sleep(.3)
            command('capture lining-tab-page-two')
            command('click 整车装配');time.sleep(.3)
            command('click 自动前进');time.sleep(.3)
            command('focus');time.sleep(.4)
            command('clientstate controls-before-auto');assert json.loads((RUN/'controls-before-auto.json').read_text())['active']
            command('click 驾驶');time.sleep(5)
            stopped=snapshot('auto-material-stop')
            assert stopped['status']=='material' and not stopped['automatic'] and stopped['material_count']==0,stopped
            assert stopped['head_damage']==18 and stopped['anchor']!=supply['anchor'],stopped
            command('capture auto-material-stop-hud')
            command('clientstate controls-after-auto')
            controls=json.loads((RUN/'controls-after-auto.json').read_text());assert not controls['up'] and not controls['down']
            command('refill');time.sleep(1)
            no_restart=snapshot('refill-stays-stopped');assert no_restart['position']==stopped['position'] and not no_restart['automatic']
            command('key auto');time.sleep(.6)
            resumed=snapshot('auto-key-resumed');assert resumed['automatic'] and resumed['position']!=stopped['position'],resumed
            command('key auto');time.sleep(.3)
            manual=snapshot('auto-key-stopped');time.sleep(.5)
            stable=snapshot('auto-key-stable');assert not stable['automatic'] and stable['position']==manual['position']
            command('key auto');time.sleep(.3);command('blur');time.sleep(2)
            blurred=snapshot('auto-focus-stop');assert not blurred['automatic'],blurred
            command('focus');time.sleep(.5)
            refocused=snapshot('refocus-stays-stopped');assert refocused['position']==blurred['position'] and not refocused['automatic']
            command('key menu');time.sleep(.5)
            command('fillcargo');time.sleep(.3)
            command('click 自动前进');time.sleep(.3);command('click 驾驶');time.sleep(3)
            full=snapshot('auto-cargo-stop');assert not full['automatic'] and full['status']=='cargo',full
            command('key menu');time.sleep(.5)
            command('click 货仓已满');time.sleep(.3)
            linked=snapshot('warning-opens-cargo');assert linked['tab']==1
            command('capture cargo-full-tab')
            command('emptycargo');command('click 整车装配');time.sleep(.3)
            command('click 自动前进');time.sleep(.3);command('click 驾驶');time.sleep(.35)
            command('key auto');time.sleep(.3);command('key menu');time.sleep(.4)
            command('click 管壁材料');time.sleep(.3);command('click 下一页');time.sleep(.3)
            saved=snapshot('before-restart');assert not saved['rider'] and not saved['automatic'] and saved['in_transit']
        elif phase=='restart':
            saved=json.loads((RUN/'before-restart.json').read_text());after=snapshot('after-restart')
            assert not after['rider'] and not after['automatic']
            for key in ['uuid','position','anchor','energy','battery','mode','slots','gear','head_damage',
                        'in_transit','travel_progress','travel_ticks','material','material_count','supply_capacity','cargo_capacity']:
                assert after[key]==saved[key],(key,saved[key],after[key])
            command('menu');time.sleep(.3);command('click 管壁材料');time.sleep(.3);command('click 下一页');time.sleep(.3)
            command('capture reloaded-lining-page-two')
            print('Full JVM restart preserved all 170 physical slots and material selection',flush=True)
        (RUN/'request.txt').write_text('quit');process.wait(timeout=90);assert process.returncode==0
    except BaseException:
        (RUN/'request.txt').write_text('quit')
        try:process.wait(timeout=30)
        except subprocess.TimeoutExpired:process.terminate()
        raise
    finally:log.close()
for path in RUN.glob('*.json'):
    if path.name not in ['ready.json','done.json','error.json','usercache.json','usernamecache.json']:shutil.copy2(path,HERE)
for path in (RUN/'screenshots').glob('*.png'):shutil.copy2(path,HERE)
print('Final eleven-mod UI, automatic controls, old-world upgrade and restart passed',flush=True)
