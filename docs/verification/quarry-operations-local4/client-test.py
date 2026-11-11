"""Isolated real client, production menu packets and actual save/exit/restart. No player worlds."""
from pathlib import Path
import os,json,subprocess,time,zipfile,shutil,hashlib,sys
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).parent;BASE=ROOT/'.local/quarry-operations-local4';RUN=BASE/'client';JAVA=ROOT/'.local/logistics-art/runtime/jre.bundle/Contents/Home/bin'
CP=[p.replace('minecraft-patched-26.3.0.83.jar','minecraft-patched-26.3.0.83-merged.jar') for p in json.loads((ROOT/'mods/infrastructure/build/runtime.json').read_text())['classpath'] if p.endswith('.jar') and not Path(p).name.startswith('ic2-neoforge-')]
CORE=ROOT/'mods/ic2/build/libs/ic2-neoforge-26.3.0-local.31.jar';ADDON=ROOT/'mods/infrastructure/build/libs/ic2-infrastructure-26.3.0-local.4.jar'
(RUN/'mods').mkdir(parents=True,exist_ok=True)
for p in (RUN/'mods').glob('*.jar'):p.unlink()
with zipfile.ZipFile(ROOT/'.local/releases/Minecraft26.3-Mods-Infrastructure-local3.zip') as bundle:
 for name in bundle.namelist():
  if '/mods/' in name and name.endswith('.jar') and not Path(name).name.startswith('ic2-infrastructure-'):(RUN/'mods'/Path(name).name).write_bytes(bundle.read(name))
CORE=RUN/'mods/ic2-neoforge-26.3.0-local.31.jar'
shutil.copy2(ADDON,RUN/'mods')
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
  if phase=='build':
   command('setup');command('capture independent-menu')
   command('click 出货与废料')
   command('slot 68 0 PICKUP');command('slot 32 0 PICKUP');command('slot 68 0 PICKUP')
   for _ in range(6):command('click 自动出货');time.sleep(.15)
   command('click 废料丢弃');time.sleep(.3);command('capture output-settings')
   s=snapshot('configured');assert s['solo']['outputSide']==6 and s['solo']['discardEnabled'] and s['hotbar0']=='32 minecraft:cobblestone',s
   command('click 开采与库存');command('click 开始');await_status('solo','complete');time.sleep(.5)
   s=snapshot('bedrock-complete');assert s['bedrock'] and s['lowestCleared'] and s['diamonds']==1 and s['cobble']==12 and s['solo']['credits']==39 and s['solo']['eu']==65536-25*128,s
   command('capture independent-complete')
   command('menu rail');command('slot 69 0 QUICK_MOVE');command('capture controller-installation')
   command('menu solo');command('blocked');before=snapshot('before-blocked-work');command('click 开始');await_status('solo','cargo');s=snapshot('blocked-work');assert s['solo']['eu']==before['solo']['eu'] and s['solo']['credits']==before['solo']['credits'],s
   command('capture output-blocked');command('freeze');before=snapshot('before-restart')
  else:
   after=snapshot('after-restart');before=json.loads((HERE/'before-restart.json').read_text());assert before==after,{'before':before,'after':after}
   command('menu solo');command('click 出货与废料');command('capture restored-settings');command('click 开采与库存');command('unblock');command('click 开始');await_status('solo','complete');time.sleep(6)
   s=snapshot('resumed-complete');assert s['solo']['eu']==before['solo']['eu']-9*128 and s['solo']['credits']==before['solo']['credits']-9,s
   assert s['diamonds']==1,s
   dirt=sum(int(v.split()[0]) for v in s['solo']['slots'][5:] if 'minecraft:dirt' in v);assert dirt+s['dirt']==1728,s
   command('capture resumed-menu')
  command('quit');process.wait(timeout=70);assert process.returncode==0
 finally:
  if process.poll() is None:process.terminate();process.wait(timeout=20)
  log.close()
 for p in (RUN/'screenshots').glob('*.png'):shutil.copy2(p,HERE/p.name)
print('Client UI, phantom samples, bedrock gaps, automatic output, blocked inventory and JVM restart passed.')
