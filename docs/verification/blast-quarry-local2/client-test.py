"""Isolated real client, production menu packets and actual save/exit/restart. No player worlds."""
from pathlib import Path
import os,json,subprocess,time,zipfile,shutil,hashlib,sys
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).parent;BASE=ROOT/'.local/blast-quarry-local2';RUN=BASE/'client';JAVA=ROOT/'.local/logistics-art/runtime/jre.bundle/Contents/Home/bin'
CP=[p.replace('minecraft-patched-26.3.0.83.jar','minecraft-patched-26.3.0.83-merged.jar') for p in json.loads((ROOT/'mods/infrastructure/build/runtime.json').read_text())['classpath'] if p.endswith('.jar') and not Path(p).name.startswith('ic2-neoforge-')]
CORE=ROOT/'mods/ic2/build/libs/ic2-neoforge-26.3.0-local.31.jar';ADDON=ROOT/'mods/infrastructure/build/libs/ic2-infrastructure-26.3.0-local.2.jar'
(RUN/'mods').mkdir(parents=True,exist_ok=True)
for p in (RUN/'mods').glob('*.jar'):p.unlink()
with zipfile.ZipFile(ROOT/'.local/releases/Minecraft26.3-Mods-Utilities-local1.zip') as bundle:
 for name in bundle.namelist():
  if '/mods/' in name and name.endswith('.jar') and not Path(name).name.startswith('ic2-'):(RUN/'mods'/Path(name).name).write_bytes(bundle.read(name))
for p in [CORE,ADDON]:shutil.copy2(p,RUN/'mods')
subprocess.run([str(JAVA/'javac'),'-cp',os.pathsep.join(CP+[str(CORE),str(ADDON)]),'-d',str(BASE/'classes'),str(HERE/'QuarryClientProbe.java')],check=True)
with zipfile.ZipFile(RUN/'mods/quarry-probe.jar','w') as jar:
 for p in (BASE/'classes').rglob('*.class'):jar.write(p,p.relative_to(BASE/'classes'))
 jar.writestr('META-INF/neoforge.mods.toml','modLoader="javafml"\nloaderVersion="[4,)"\nlicense="All Rights Reserved"\n[[mods]]\nmodId="quarry_probe"\nversion="1"\ndisplayName="Quarry verification"\n')
(RUN/'config').mkdir(exist_ok=True);(RUN/'config/neoforge-client.toml').write_text('showLoadWarnings = false\n')
(RUN/'options.txt').write_text('enableVsync:false\nmaxFps:60\nrenderDistance:4\nsimulationDistance:5\nlang:zh_cn\nonboardAccessibility:false\ntutorialStep:none\n')
(HERE/('client-mods-presentation.json' if sys.argv[1:]==['presentation'] else 'client-mods-functional.json')).write_text(json.dumps({p.name:hashlib.sha256(p.read_bytes()).hexdigest() for p in (RUN/'mods').glob('*.jar')},indent=2)+'\n')
def wait_file(name,expected=None,timeout=150):
 deadline=time.monotonic()+timeout
 while time.monotonic()<deadline:
  if (RUN/'error.json').exists():raise RuntimeError((RUN/'error.json').read_text())
  if process.poll() is not None:raise RuntimeError('Client exited; '+str(log.name))
  path=RUN/name
  if path.exists():
   try:
    if expected is None or json.loads(path.read_text())==expected:return
   except json.JSONDecodeError:pass
  time.sleep(.2)
 raise TimeoutError(name)
def command(text):
 text+=' '+str(time.monotonic_ns());(RUN/'request.txt').write_text(text);wait_file('done.json',text)
def snapshot(name):
 command('snapshot '+name);data=json.loads((RUN/(name+'.json')).read_text());(HERE/(name+'.json')).write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n');return data
def await_status(key,status,timeout=90):
 end=time.monotonic()+timeout
 while time.monotonic()<end:
  data=snapshot('latest')
  if data[key]['status']==status:return data
  time.sleep(.5)
 raise AssertionError(data)
for phase in (sys.argv[1:] or ['build','restart']):
 for n in ['ready.json','error.json','done.json','request.txt']:(RUN/n).unlink(missing_ok=True)
 env=dict(os.environ);env.pop('MOD_CLASSES',None);log=(BASE/('client-'+phase+'.log')).open('w')
 vm=['-Dneoforge.disableBlaze3DValidation=true','--sun-misc-unsafe-memory-access=allow','--enable-native-access=ALL-UNNAMED','--add-opens','java.base/java.lang.invoke=ALL-UNNAMED','--add-exports','jdk.naming.dns/com.sun.jndi.dns=java.naming','-Xmx3G','-XstartOnFirstThread','-XX:StackShadowPages=32']
 args=['--username','QuarryVerifier','--version','26.3','--gameDir',str(RUN),'--assetsDir',str(ROOT/'.cache/gradle/caches/neoformruntime/assets'),'--assetIndex','34','--uuid','7c38c386b7a9407f926cc4ab54fe0018','--accessToken','0','--userType','legacy','--versionType','release','--width','1280','--height','800']
 process=subprocess.Popen([str(JAVA/'java'),*vm,'-cp',os.pathsep.join(CP),'net.neoforged.fml.startup.Client',*args],cwd=RUN,env=env,stdout=log,stderr=subprocess.STDOUT);print(phase,'PID',process.pid,flush=True)
 try:
  wait_file('ready.json')
  if phase=='presentation':
   command('presentation');command('hudoff');command('capture in-game-quarry')
  elif phase=='build':
   command('setup')
   for slot in range(59,64):command(f'slot {slot} 0 QUICK_MOVE')
   command('capture controller-before-assembly');command('click 组装轨道');time.sleep(.5)
   s=snapshot('assembled');assert s['rail']['assembled'] and s['rail']['width']==6 and s['rail']['depth']==6,s
   command('click 开始');command('view');command('capture rail-working');await_status('rail','complete');s=snapshot('rail-complete');assert s['rail']['cobblestone']==72,s
   command('menu solo');command('capture independent-menu');command('click 开始');await_status('solo','complete');s=snapshot('solo-complete');assert s['solo']['cobblestone']==18,s
   command('freeze');command('partial');command('full');command('menu rail');command('click 开始');await_status('rail','cargo');s=snapshot('cargo-wait');assert s['rail']['cellX']==3 and s['rail']['cellZ']==3,s
   command('capture cargo-wait');command('freeze');before=snapshot('before-restart');command('view');command('capture assembly-final')
  else:
   after=snapshot('after-restart');before=json.loads((HERE/'before-restart.json').read_text());assert before==after,{'before':before,'after':after}
   command('unload');command('menu rail');command('click 开始');await_status('rail','complete');s=snapshot('resume-complete');assert s['rail']['cobblestone']==36,s
   command('capture restarted-menu');command('view');command('capture restarted-assembly')
  command('quit');process.wait(timeout=70);assert process.returncode==0
 finally:
  if process.poll() is None:process.terminate();process.wait(timeout=20)
  log.close()
 for p in (RUN/'screenshots').glob('*.png'):shutil.copy2(p,HERE/p.name)
print('Presentation capture passed.' if sys.argv[1:]==['presentation'] else 'Client UI, excavation, collection, full output, resume and JVM restart passed.')
