"""Imported catalogue client UI and normal JVM save/restart; isolated test world."""
from pathlib import Path
import json
import os
import shutil
import subprocess
import sys
import time
import zipfile
from verify import ROOT, HERE, BASE, JAVA, CP, PRODUCTION

RUN = BASE / 'client'
TRACKS = ['mygo_swim_cover','mygo_hitoshizuku','mygo_haruhikage']
old_world = ROOT / '.local/music-expansion-local4/client/saves/MusicVerification'
world = RUN / 'saves/MusicVerification'
if world.exists():
    raise RuntimeError('This verification requires a fresh copy of the local4 test world; preserve or move the previous run first')
shutil.copytree(old_world,world)
CP = [p.replace('minecraft-patched-26.3.0.83.jar','minecraft-patched-26.3.0.83-merged.jar') for p in CP]
(RUN / 'mods').mkdir(parents=True, exist_ok=True)
for p in (RUN / 'mods').glob('*.jar'):
    p.unlink()
shutil.copy2(PRODUCTION, RUN / 'mods')
classes = BASE / 'probe-classes'
subprocess.run([str(JAVA / 'javac'), '-cp', os.pathsep.join(CP+[str(PRODUCTION)]), '-d', str(classes), str(HERE / 'MusicClientProbe.java')], check=True)
with zipfile.ZipFile(RUN / 'mods/music-probe.jar', 'w') as jar:
    for p in classes.rglob('*.class'):
        jar.write(p, p.relative_to(classes))
    jar.writestr('META-INF/neoforge.mods.toml','modLoader="javafml"\nloaderVersion="[1,)"\nlicense="All Rights Reserved"\n[[mods]]\nmodId="music_probe"\nversion="1"\ndisplayName="Music verification"\n')
(RUN / 'config').mkdir(exist_ok=True)
(RUN / 'config/neoforge-client.toml').write_text('showLoadWarnings = false\n')
(RUN / 'options.txt').write_text('soundDevice:"MacBook Pro Speakers"\nenableVsync:false\nmaxFps:60\nrenderDistance:3\nsimulationDistance:5\nlang:zh_cn\nonboardAccessibility:false\ntutorialStep:none\n')


def wait_file(name, expected=None):
    deadline = time.monotonic()+150
    while time.monotonic()<deadline:
        if (RUN/'error.json').exists():
            raise RuntimeError((RUN/'error.json').read_text())
        if process.poll() is not None:
            raise RuntimeError(f'Client exited {process.returncode}; see {log.name}')
        p = RUN/name
        if p.exists() and (expected is None or json.loads(p.read_text()) == expected):
            return
        time.sleep(.2)
    raise TimeoutError(name)


def command(text):
    request = text+' '+str(time.monotonic_ns())
    (RUN/'request.txt').write_text(request)
    wait_file('done.json',request)
    time.sleep(.3)


for phase in ['build','restart']:
    for n in ['ready.json','error.json','done.json','request.txt']:
        (RUN/n).unlink(missing_ok=True)
    env=dict(os.environ)
    env.pop('MOD_CLASSES',None)
    log=(BASE/f'client-{phase}.log').open('w')
    vm=['-Dneoforge.disableBlaze3DValidation=true','--sun-misc-unsafe-memory-access=allow','--enable-native-access=ALL-UNNAMED',
        '--add-opens','java.base/java.lang.invoke=ALL-UNNAMED','--add-exports','jdk.naming.dns/com.sun.jndi.dns=java.naming',
        '-Xmx2G','-XstartOnFirstThread','-XX:StackShadowPages=32']
    args=['--username','MusicVerifier','--version','26.3','--gameDir',str(RUN),'--assetsDir',str(ROOT/'.cache/gradle/caches/neoformruntime/assets'),
        '--assetIndex','34','--uuid','7c38c386b7a9407f926cc4ab54fe0019','--accessToken','0','--userType','legacy',
        '--versionType','release','--width','1280','--height','800']
    process=subprocess.Popen([str(JAVA/'java'),*vm,'-cp',os.pathsep.join(CP),'net.neoforged.fml.startup.Client',*args],cwd=RUN,env=env,stdout=log,stderr=subprocess.STDOUT)
    print(phase,'client PID',process.pid,flush=True)
    try:
        wait_file('ready.json')
        if phase=='build':
            command('snapshot upgraded')
            upgraded=json.loads((RUN/'upgraded.json').read_text())
            previous=json.loads((ROOT/'docs/verification/music-expansion-local4/after-restart.json').read_text())
            assert len(upgraded['offers'])==11 and upgraded['level']==2,upgraded
            for i,(offer,old) in enumerate(zip(upgraded['offers'],previous['offers'])):
                assert offer['result']==old['result'] and offer['uses']==old['uses'],(offer,old)
                expected = {3:2,4:2,5:4}.get(i)
                assert offer['cost']==(str(expected)+' music:live_ticket' if expected else old['cost']),offer
            assert upgraded['level']==previous['level'] and upgraded['xp']==previous['xp']
            command('fund'); command('open'); command('capture tiers-before-purchase')
            for index in range(3,6):
                command('select '+str(index)); command('capture tier-'+str(index)); command('buy'); command('close'); command('open')
            command('close'); command('snapshot before-restart')
            before=json.loads((RUN/'before-restart.json').read_text())
            for track in TRACKS:
                assert '1 music:disc_'+track in before['inventory'],before
            assert all('music:live_ticket' not in item for item in before['inventory']),before
            for i,o in enumerate(before['offers']):
                assert o['uses']==upgraded['offers'][i]['uses']+(1 if 3<=i<=5 else 0),o
        else:
            command('snapshot after-restart')
            after=json.loads((RUN/'after-restart.json').read_text())
            before=json.loads((RUN/'before-restart.json').read_text())
            assert before==after,(before,after)
            command('open'); command('select last'); command('capture reloaded-catalogue')
            command('close')
        (RUN/'request.txt').write_text('quit '+str(time.monotonic_ns()))
        process.wait(timeout=60)
        assert process.returncode==0,log.name
    finally:
        if process.poll() is None:
            process.terminate();process.wait(timeout=20)
        log.close()
for p in RUN.glob('*.json'):
    if p.name.startswith(('upgraded','before-','after-','play-','audio-')):
        shutil.copy2(p,HERE)
for p in (RUN/'screenshots').glob('*.png'):
    shutil.copy2(p,HERE)
print('Old merchant repriced to 2/2/4 tickets; uses preserved; purchases and JVM restart passed')
