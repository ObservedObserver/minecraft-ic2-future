"""Constrain this art update to its intended final-JAR entries."""
from pathlib import Path
import hashlib,io,json,subprocess,zipfile
ROOT=Path(__file__).resolve().parents[3];HERE=Path(__file__).resolve().parent
old=json.loads((HERE/'base.lock.json').read_text());row=next(x for x in old['mods'] if '/firearms-' in x['file'])
with zipfile.ZipFile(ROOT/'.local/releases'/old['package']) as z:before=z.read(old['package'][:-4]+'/'+row['file'])
jar=ROOT/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.10.jar';data=jar.read_bytes()
with zipfile.ZipFile(io.BytesIO(before)) as a,zipfile.ZipFile(io.BytesIO(data)) as b:
 oldfiles={x:a.read(x) for x in a.namelist() if not x.endswith('/')};newfiles={x:b.read(x) for x in b.namelist() if not x.endswith('/')}
 changed=sorted(x for x in oldfiles if oldfiles[x]!=newfiles.get(x));added=sorted(set(newfiles)-set(oldfiles));removed=sorted(set(oldfiles)-set(newfiles))
 expected=['META-INF/neoforge.mods.toml','assets/firearms/models/block/gunsmith_bench.json','assets/firearms/models/block/magazine_loader.json','assets/firearms/models/item/carbine_magazine.json','dev/firearms/client/MagazineLoadingModel.class','dev/firearms/client/CarbineClient.class']
 assert changed==sorted(expected),(changed,expected)
 assert added==['assets/firearms/textures/block/workshop/magazine.png','dev/firearms/client/MagazineGeometry.class'] and not removed,(added,removed)
 assert newfiles['assets/firearms/textures/block/workshop/magazine.png']==oldfiles['assets/firearms/textures/item/carbine.png']
 assert not any('carbine_probe' in x or x.startswith('dev/firearms/test/') for x in newfiles)
 tested=json.loads((HERE/'client-mods.json').read_text());assert next(x for x in tested if x['file']==jar.name)['sha256']==hashlib.sha256(data).hexdigest()
assert (ROOT/'.local/carbine-local10/packaged-tests/mods'/jar.name).read_bytes()==data
(HERE/'artifact.json').write_text(json.dumps({'file':jar.name,'sha256':hashlib.sha256(data).hexdigest(),'bytes':len(data),'changed_entries':changed,'added_entries':added,'all_other_entries_identical_to_local9':True,'client_and_server_test_JAR_identical':True,'test_code_excluded':True},indent=2)+'\n')
print('Only magazine art classes/models and version metadata changed; all other production entries identical')
