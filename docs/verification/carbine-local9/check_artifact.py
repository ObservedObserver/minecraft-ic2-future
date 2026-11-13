from pathlib import Path
import json,zipfile,hashlib
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
sha=lambda b:hashlib.sha256(b).hexdigest()
jar=ROOT/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.9.jar'
old=ROOT/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.8.jar'
with zipfile.ZipFile(old) as a,zipfile.ZipFile(jar) as b:
 keep=[n for n in a.namelist() if (n.startswith('data/') or n.startswith('assets/firearms/sounds/') or n in ['assets/firearms/sounds.json','assets/firearms/textures/item/carbine.png']) and not n.endswith('/')]
 for n in keep:assert a.read(n)==b.read(n),n
 for name in ['CarbineArms','CarbineReloadPose','CarbineGeometry','WorkshopEntity','WorkshopMenu','MagazineItem','CarbineItem','GunInput']:
  prefix='dev/firearms/'+('client/' if name.startswith('Carbine') and name!='CarbineItem' else '')+name
  for n in a.namelist():
   if n==prefix+'.class' or n.startswith(prefix+'$'):assert a.read(n)==b.read(n),n
 assert b.testzip() is None and not any('/test/' in n or 'carbine_probe' in n for n in b.namelist())
 assert 'META-INF/enumextensions.json' in b.namelist()
for p in [ROOT/'.local/carbine-local9/after/mods'/jar.name,ROOT/'.local/carbine-local9/packaged-tests/mods'/jar.name]:assert sha(p.read_bytes())==sha(jar.read_bytes())
(HERE/'artifact.json').write_text(json.dumps({'file':jar.name,'sha256':sha(jar.read_bytes()),'bytes':jar.stat().st_size,'recipe_damage_data_sounds_native_arms_reload_inventory_preserved':True,'client_and_server_test_JAR_identical':True,'test_code_excluded':True},indent=2)+'\n')
print('Final JAR copies identical; all recipes/sounds/nativearms/reload/inventory classes retained.')
