"""Final package identity, recipe coverage and preserved gun/inventory behavior."""
from pathlib import Path
import json,hashlib,zipfile
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
jar=ROOT/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.8.jar';old=jar.with_name('firearms-neoforge-26.3.0-local.7.jar')
sha=lambda p:hashlib.sha256(p.read_bytes()).hexdigest()
with zipfile.ZipFile(old) as a,zipfile.ZipFile(jar) as b:
 changed=[n for n in a.namelist() if n.endswith('.class') and a.read(n)!=b.read(n)]
 assert set(changed)=={'dev/firearms/Firearms.class','dev/firearms/client/CarbineClient.class','dev/firearms/client/MagazineLoadingModel.class'},changed
 preserved=[n for n in a.namelist() if n.endswith('.class') and n not in changed or n.startswith('assets/firearms/sounds/') and not n.endswith('/') or n in ['assets/firearms/textures/item/carbine.png','assets/firearms/models/item/service_carbine.json','assets/firearms/sounds.json']]
 for n in preserved:assert a.read(n)==b.read(n),n
 for n in a.namelist():
  if n.startswith('data/') and not n.endswith('/') and not n.endswith('/rifle_round.json'):assert a.read(n)==b.read(n),n
 recipes=[n for n in b.namelist() if n.startswith('data/firearms/recipe/') and n.endswith('.json')];assert len(recipes)==11
 for n in recipes:assert n.replace('/recipe/','/advancement/recipes/') in b.namelist()
 assert not any('probe' in n.lower() or '/test/' in n.lower() for n in b.namelist())
for p in [ROOT/'.local/carbine-local8/after/mods'/jar.name,ROOT/'.local/carbine-local8/packaged-tests/mods'/jar.name]:assert sha(p)==sha(jar),p
(HERE/'artifact.json').write_text(json.dumps({'file':jar.name,'sha256':sha(jar),'bytes':jar.stat().st_size,'changed_classes':changed,'preserved_entries':preserved,'unchanged_old_data_except_round_recipe_and_discovery':True,'ordinary_recipes':len(recipes),'client_test_copies_match':True,'production_excludes_tests':True},indent=2)+'\n')
print('Gun, arms, sound and inventory code preserved; final JAR '+sha(jar))
