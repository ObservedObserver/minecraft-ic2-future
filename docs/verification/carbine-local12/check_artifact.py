"""Verify the exact local12 JAR and preserve all IDs, payloads, art, recipes and previous 14 mods."""
from pathlib import Path
import hashlib,io,json,os,re,subprocess,zipfile
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
sha=lambda b:hashlib.sha256(b).hexdigest()
old=json.loads((HERE/'base.lock.json').read_text());assert old['mod_count']==15 and old['package']=='Minecraft26.3-Mods-Firearms-local11.zip'
row=next(x for x in old['mods'] if '/firearms-' in x['file']);previous=ROOT/'.local/releases'/old['package'];assert sha(previous.read_bytes())==old['package_sha256']
with zipfile.ZipFile(previous) as z:before=z.read(old['package'][:-4]+'/'+row['file'])
assert sha(before)==row['sha256']
jar=ROOT/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.12.jar';data=jar.read_bytes()
with zipfile.ZipFile(io.BytesIO(before)) as a,zipfile.ZipFile(io.BytesIO(data)) as b:
 oldfiles={n:a.read(n) for n in a.namelist() if not n.endswith('/')};newfiles={n:b.read(n) for n in b.namelist() if not n.endswith('/')}
 changed=sorted(n for n in oldfiles if oldfiles[n]!=newfiles.get(n));added=sorted(set(newfiles)-set(oldfiles));removed=sorted(set(oldfiles)-set(newfiles))
 expected_changed={'META-INF/neoforge.mods.toml','dev/firearms/MagazineItem.class','dev/firearms/WorkshopEntity.class','dev/firearms/GunService.class','dev/firearms/client/CarbineClient.class','assets/firearms/lang/zh_cn.json','assets/firearms/lang/en_us.json'}
 assert set(changed)==expected_changed,(changed,expected_changed)
 assert set(added)=={'dev/firearms/Ammunition.class','dev/firearms/Ammunition$CartridgeSpec.class','dev/firearms/Ammunition$MagazineSpec.class'} and not removed,(added,removed)
 assert oldfiles['dev/firearms/Firearms.class']==newfiles['dev/firearms/Firearms.class'],'Item/component registries and protocol registration must be unchanged'
 stable_resources={n:v for n,v in oldfiles.items() if n.startswith(('assets/','data/')) and '/lang/' not in n}
 assert stable_resources=={n:v for n,v in newfiles.items() if n.startswith(('assets/','data/')) and '/lang/' not in n},'No model, texture, sound, recipe or advancement changes'
 names={'item.firearms.rifle_round','item.firearms.cartridge_case','item.firearms.standard_projectile'}
 translations={'caliber.firearms.556x45','tooltip.firearms.caliber','tooltip.firearms.powder_portion'}
 for locale in ['zh_cn','en_us']:
  path=f'assets/firearms/lang/{locale}.json';oldlang=json.loads(oldfiles[path]);newlang=json.loads(newfiles[path])
  assert {k for k in oldlang if oldlang[k]!=newlang.get(k)}==names
  assert set(newlang)-set(oldlang)==translations
 assert 'version="26.3.0-local.12"' in newfiles['META-INF/neoforge.mods.toml'].decode()
 assert not any('carbine_probe' in n or n.startswith('dev/firearms/test/') for n in newfiles)
java=Path(os.environ.get('JAVA_HOME',str(ROOT/'.local/logistics-art/runtime/jre.bundle/Contents/Home')))/'bin'
bytecode=subprocess.check_output([str(java/'javap'),'-classpath',str(jar),'-p','-c','dev.firearms.Firearms'],text=True)
assert re.search(r'// String 7\s+\d+: invokevirtual\s+[^\n]*RegisterPayloadHandlersEvent\.registrar',bytecode)
tested=json.loads((HERE/'client-mods.json').read_text());assert len(tested)==15 and next(x for x in tested if x['file']==jar.name)['sha256']==sha(data)
baseline=json.loads((HERE/'baseline-client-mods.json').read_text());assert {Path(x['file']).name:x['sha256'] for x in old['mods']}=={x['file']:x['sha256'] for x in baseline}
for item in old['mods']:
 if item!=row:assert next(x for x in tested if x['file']==Path(item['file']).name)['sha256']==item['sha256']
assert (ROOT/'.local/carbine-local12/packaged-tests/mods'/jar.name).read_bytes()==data
(HERE/'artifact.json').write_text(json.dumps({'file':jar.name,'sha256':sha(data),'bytes':len(data),'changed_entries':changed,'added_entries':added,'removed_entries':removed,'protocol':7,'non_language_resources_identical_to_local11':True,'non_language_resource_entries_unchanged':len(stable_resources),'item_and_component_registration_class_identical':True,'all_other_entries_identical_to_local11':True,'other_fourteen_JARs_identical_to_local11':True,'baseline_uses_exact_released_local11_JARs':True,'client_and_server_test_JAR_identical':True,'test_code_excluded':True},indent=2)+'\n')
print('Stable registry/payload identities, only calibre code + 2 language files changed; all art/recipes and other 14 JARs identical')
