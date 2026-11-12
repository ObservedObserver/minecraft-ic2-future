"""Production package identity and preserved carbine assets/classes."""
from pathlib import Path
import hashlib,json,zipfile
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
jar=ROOT/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.6.jar'
old=jar.with_name('firearms-neoforge-26.3.0-local.5.jar')
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
with zipfile.ZipFile(old) as a,zipfile.ZipFile(jar) as b:
    preserved=[n for n in a.namelist() if n.startswith('assets/firearms/') and not n.startswith('assets/firearms/lang/') or n.startswith(('dev/firearms/client/CarbineMotion','dev/firearms/client/CarbineReloadPose','dev/firearms/client/CarbineGeometry','dev/firearms/client/CarbineModel','dev/firearms/ReloadTimeline'))]
    preserved=[n for n in preserved if not n.endswith('/')]
    for n in preserved:assert a.read(n)==b.read(n),n
    assert not any('test/' in n.lower() or 'probe' in n.lower() or n.endswith('.java') for n in b.namelist()),'production includes test files'
    assert 'data/firearms/recipe/service_carbine.json' not in b.namelist()
    recipes=[n for n in b.namelist() if n.startswith('data/firearms/recipe/') and n.endswith('.json')];assert len(recipes)==8
    for n in recipes:assert n.replace('/recipe/','/advancement/recipes/') in b.namelist()
for copy in [ROOT/'.local/carbine-local6/after/mods'/jar.name,ROOT/'.local/carbine-local6/packaged-tests/mods'/jar.name]:assert sha(copy)==sha(jar),copy
out={'file':jar.name,'sha256':sha(jar),'bytes':jar.stat().st_size,'preserved_vs_local5':preserved,'native_recipe_count':len(recipes),'production_excludes_tests':True,'client_and_test_copies_match':True}
(HERE/'artifact.json').write_text(json.dumps(out,indent=2)+'\n');print(json.dumps({k:v for k,v in out.items() if k!='preserved_vs_local5'},indent=2))
