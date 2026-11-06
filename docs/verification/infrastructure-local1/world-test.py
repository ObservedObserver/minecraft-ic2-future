"""Load a local28 world with standalone local29 and with the optional addon, then remove addon."""
from pathlib import Path
import json,os,shutil,subprocess,time,zipfile
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent;BASE=ROOT/'.local/infrastructure-refactor'
JAVA=Path(os.environ.get('JAVA_HOME',ROOT/'.local/logistics-art/runtime/jre.bundle/Contents/Home'))/'bin'
CP=[p.replace('minecraft-patched-26.3.0.83.jar','minecraft-patched-26.3.0.83-merged.jar') for p in json.loads((ROOT/'mods/infrastructure/build/runtime.json').read_text())['classpath'] if p.endswith('.jar') and not Path(p).name.startswith('ic2-neoforge-')]
CORE=ROOT/'mods/ic2/build/libs/ic2-neoforge-26.3.0-local.29.jar';ADDON=ROOT/'mods/infrastructure/build/libs/ic2-infrastructure-26.3.0-local.1.jar'
subprocess.run([str(JAVA/'javac'),'-cp',os.pathsep.join(CP+[str(CORE)]),'-d',str(BASE/'world-probe-classes'),str(HERE/'WorldProbe.java')],check=True)
probe=BASE/'world-probe.jar'
with zipfile.ZipFile(probe,'w') as jar:
 for p in (BASE/'world-probe-classes').rglob('*.class'):jar.write(p,p.relative_to(BASE/'world-probe-classes'))
 jar.writestr('META-INF/neoforge.mods.toml','modLoader="javafml"\nloaderVersion="[4,)"\nlicense="All Rights Reserved"\n[[mods]]\nmodId="world_probe"\nversion="1"\ndisplayName="Extraction save verification"\n')

def wait_file(name,expected=None):
 deadline=time.monotonic()+180
 while time.monotonic()<deadline:
  if (RUN/'error.json').exists():raise RuntimeError((RUN/'error.json').read_text())
  if process.poll() is not None:raise RuntimeError(f'Client exited {process.returncode}: {phase}')
  p=RUN/name
  if p.exists() and (expected is None or json.loads(p.read_text())==expected):return
  time.sleep(.2)
 raise TimeoutError(name)
def command(s):
 s+=' '+str(time.monotonic_ns());(RUN/'request.txt').write_text(s);wait_file('done.json',s)
for phase in ['legacy','core-only','with-addon','removed-addon']:
 RUN=BASE/('world-'+phase);(RUN/'mods').mkdir(parents=True,exist_ok=True)
 for p in (RUN/'mods').glob('*.jar'):p.unlink()
 if phase!='legacy':
  source=BASE/'world-legacy'/'saves'
  if phase=='removed-addon':source=BASE/'client'/'saves'
  shutil.copytree(source,RUN/'saves',dirs_exist_ok=True)
  if phase=='removed-addon':
   shutil.move(RUN/'saves/StorageVerification',RUN/'saves/ExtractionVerification')
 if phase=='removed-addon':
  for p in (BASE/'client/mods').glob('*.jar'):
   if not p.name.startswith('ic2-') and p.name!='storage-probe.jar':shutil.copy2(p,RUN/'mods')
 shutil.copy2(probe,RUN/'mods')
 if phase=='legacy':
  with zipfile.ZipFile(ROOT/'.local/releases/Minecraft26.3-Mods-Boring-local28.zip') as z:
   n=next(n for n in z.namelist() if n.endswith('ic2-neoforge-26.3.0-local.28.jar'));(RUN/'mods'/Path(n).name).write_bytes(z.read(n))
 else:shutil.copy2(CORE,RUN/'mods')
 if phase=='with-addon':shutil.copy2(ADDON,RUN/'mods')
 for name in ['ready.json','error.json','done.json','request.txt']:(RUN/name).unlink(missing_ok=True)
 (RUN/'config').mkdir(exist_ok=True);(RUN/'config/neoforge-client.toml').write_text('showLoadWarnings = false\n')
 (RUN/'options.txt').write_text('enableVsync:false\nmaxFps:60\nrenderDistance:3\nsimulationDistance:3\nlang:zh_cn\nonboardAccessibility:false\ntutorialStep:none\n')
 vm=['-Dneoforge.disableBlaze3DValidation=true','--sun-misc-unsafe-memory-access=allow','--enable-native-access=ALL-UNNAMED','--add-opens','java.base/java.lang.invoke=ALL-UNNAMED','--add-exports','jdk.naming.dns/com.sun.jndi.dns=java.naming','-Xmx3G','-XstartOnFirstThread','-XX:StackShadowPages=32']
 args=['--username','StorageVerifier','--version','26.3','--gameDir',str(RUN),'--assetsDir',str(ROOT/'.cache/gradle/caches/neoformruntime/assets'),'--assetIndex','34','--uuid','7c38c386b7a9407f926cc4ab54fe0018','--accessToken','0','--userType','legacy','--versionType','release','--width','1280','--height','800']
 env=dict(os.environ);env.pop('MOD_CLASSES',None)
 log=(BASE/('world-'+phase+'.log')).open('w');process=subprocess.Popen([str(JAVA/'java'),*vm,'-cp',os.pathsep.join(CP),'net.neoforged.fml.startup.Client',*args],cwd=RUN,env=env,stdout=log,stderr=subprocess.STDOUT)
 print(phase,'PID',process.pid,flush=True)
 try:
  wait_file('ready.json')
  if phase=='legacy':command('setup');time.sleep(1)
  command('snapshot '+phase)
  state=json.loads((RUN/(phase+'.json')).read_text())
  if phase=='legacy':
   assert state['vehicles']==['ic2:boring_machine'];assert state['crystal_charge']==43210
  else:
   assert not state['vehicles'],state
   if phase!='removed-addon':
    old=json.loads((HERE/'world-legacy.json').read_text())
    for key in ['ic2_stacks','crystal_charge','ic2_blocks','ic2_block_entities','wall','ic2_item_ids']:assert state[key]==old[key],key
    assert state['legacy_head']=='0 minecraft:air'
    assert state['addon_installed']==(phase=='with-addon')
  shutil.copy2(RUN/(phase+'.json'),HERE/('world-'+phase+'.json'))
  (RUN/'request.txt').write_text('quit');process.wait(timeout=90);assert process.returncode==0
 except BaseException:
  (RUN/'request.txt').write_text('quit')
  try:process.wait(timeout=30)
  except subprocess.TimeoutExpired:process.terminate()
  raise
 finally:log.close()
print('Actual old save retained IC2 items, charge, machines and walls with/without addon. Addon removal also opened successfully.',flush=True)
