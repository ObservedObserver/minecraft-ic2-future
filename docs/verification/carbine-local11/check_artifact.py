"""Check local11 camera/network changes while preserving every local10 asset/data entry."""
from pathlib import Path
import hashlib,io,json,os,re,subprocess,zipfile

ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
old=json.loads((HERE/'base.lock.json').read_text())
assert old['mod_count']==15 and old['package']=='Minecraft26.3-Mods-Firearms-local10.zip'
row=next(x for x in old['mods'] if '/firearms-' in x['file'])
previous=ROOT/'.local/releases'/old['package']
assert hashlib.sha256(previous.read_bytes()).hexdigest()==old['package_sha256']
with zipfile.ZipFile(previous) as z:before=z.read(old['package'][:-4]+'/'+row['file'])
assert hashlib.sha256(before).hexdigest()==row['sha256']
jar=ROOT/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.11.jar';data=jar.read_bytes()
with zipfile.ZipFile(io.BytesIO(before)) as a,zipfile.ZipFile(io.BytesIO(data)) as b:
 oldfiles={x:a.read(x) for x in a.namelist() if not x.endswith('/')};newfiles={x:b.read(x) for x in b.namelist() if not x.endswith('/')}
 changed=sorted(x for x in oldfiles if oldfiles[x]!=newfiles.get(x));added=sorted(set(newfiles)-set(oldfiles));removed=sorted(set(oldfiles)-set(newfiles))
 allowed_changes={
  'META-INF/neoforge.mods.toml','dev/firearms/Firearms.class','dev/firearms/GunInput.class',
  'dev/firearms/GunService.class','dev/firearms/GunService$State.class',
  'dev/firearms/client/CarbineClient.class','dev/firearms/client/CarbineThirdPerson.class',
  'dev/firearms/client/CarbineThirdPerson$1.class'}
 required_changes=allowed_changes-{'dev/firearms/client/CarbineThirdPerson$1.class'}
 required_added={
  'META-INF/accesstransformer.cfg','dev/firearms/AimPose.class','dev/firearms/ShoulderInput.class',
  'dev/firearms/ShoulderAim.class','dev/firearms/ShoulderAim$ShotSolution.class',
  'dev/firearms/client/ShoulderCamera.class'}
 assert set(changed)<=allowed_changes and required_changes<=set(changed),(changed,allowed_changes)
 assert set(added)==required_added and not removed,(added,removed)
 resources={name:contents for name,contents in oldfiles.items() if name.startswith(('assets/','data/'))}
 assert resources=={name:contents for name,contents in newfiles.items() if name.startswith(('assets/','data/'))},'All assets/data must remain byte-identical'
 at=newfiles['META-INF/accesstransformer.cfg'].decode()
 assert [line.strip() for line in at.splitlines() if line.strip() and not line.lstrip().startswith('#')]==['public net.minecraft.client.Camera setPosition(Lnet/minecraft/world/phys/Vec3;)V']
 assert 'version="26.3.0-local.11"' in newfiles['META-INF/neoforge.mods.toml'].decode()
 assert not any('carbine_probe' in x or x.startswith('dev/firearms/test/') for x in newfiles)

java=Path(os.environ.get('JAVA_HOME',str(ROOT/'.local/logistics-art/runtime/jre.bundle/Contents/Home')))/'bin'
bytecode=subprocess.check_output([str(java/'javap'),'-classpath',str(jar),'-p','-c','dev.firearms.Firearms'],text=True)
assert re.search(r'// String 7\s+\d+: invokevirtual\s+[^\n]*RegisterPayloadHandlersEvent\.registrar',bytecode),'Final JAR must register protocol 7'
(HERE/'firearms-protocol-bytecode.txt').write_text(bytecode)
tested=json.loads((HERE/'client-mods.json').read_text())
assert len(tested)==15 and next(x for x in tested if x['file']==jar.name)['sha256']==hashlib.sha256(data).hexdigest()
for item in old['mods']:
 if item==row:continue
 assert next(x for x in tested if x['file']==Path(item['file']).name)['sha256']==item['sha256']
assert (ROOT/'.local/carbine-local11/packaged-tests/mods'/jar.name).read_bytes()==data
(HERE/'artifact.json').write_text(json.dumps({
 'file':jar.name,'sha256':hashlib.sha256(data).hexdigest(),'bytes':len(data),
 'changed_entries':changed,'added_entries':added,'removed_entries':removed,'protocol':7,
 'assets_and_data_entries_unchanged':len(resources),'assets_and_data_identical_to_local10':True,
 'all_other_entries_identical_to_local10':True,'other_fourteen_JARs_identical_to_local10':True,
 'client_and_server_test_JAR_identical':True,'test_code_excluded':True},indent=2)+'\n')
print('Camera/network classes, narrow Camera access transformer and protocol 7 verified; all assets/data and other 14 JARs unchanged')
