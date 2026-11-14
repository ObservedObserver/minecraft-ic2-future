"""Validate the tested production JAR and isolate the optic geometry/height change."""
from pathlib import Path
import json,hashlib,zipfile,io
R=Path(__file__).resolve().parents[3];H=Path(__file__).resolve().parent
jar=R/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.19.jar';sha=lambda b:hashlib.sha256(b).hexdigest()
assert jar.read_bytes()==(R/'.local/carbine-local19/after/mods'/jar.name).read_bytes()
assert jar.read_bytes()==(R/'.local/carbine-local19/packaged-tests/mods'/jar.name).read_bytes()
assert '26.3.0-local.19' in (H/'packaged-gametest-output.txt').read_text()
with zipfile.ZipFile(jar) as z:
 assert z.testzip() is None and not any(n.startswith('dev/firearms/test/') or 'carbine_probe' in n for n in z.namelist())
 final={n:z.read(n) for n in z.namelist() if not n.endswith('/')}
base=json.loads((H/'base.lock.json').read_text());old=next(x for x in base['mods'] if x['file'].startswith('mods/firearms-'))
with zipfile.ZipFile(R/'.local/releases'/base['package']) as z,zipfile.ZipFile(io.BytesIO(z.read(base['package'][:-4]+'/'+old['file']))) as oldjar:
 previous={n:oldjar.read(n) for n in oldjar.namelist() if not n.endswith('/')}
 assert set(previous)==set(final)
 changed=[n for n in final if final[n]!=previous[n]]
 expected={'dev/firearms/client/RedDotGeometry.class','dev/firearms/client/ReflexSight.class','dev/firearms/client/CarbineClient.class','META-INF/neoforge.mods.toml','assets/firearms/models/item/red_dot_sight.json','assets/firearms/models/item/service_carbine_red_dot.json'}
 assert set(changed)==expected,changed
 resources=[n for n in final if n.startswith(('assets/','data/')) and n not in expected]
 classes=[n for n in final if n.endswith('.class') and n not in expected]
other=[x for x in json.loads((H/'after-client-mods.json').read_text()) if not x['file'].startswith('firearms-')]
assert {x['file']:x['sha256'] for x in other}=={Path(x['file']).name:x['sha256'] for x in base['mods'] if not x['file'].startswith('mods/firearms-')}
report={'file':jar.name,'sha256':sha(jar.read_bytes()),'bytes':jar.stat().st_size,'protocol':11,'client_used_final_JAR':True,'packaged_tests_used_final_JAR':True,'other_fourteen_JARs_identical_to_local18':True,'previous_assets_data_unchanged':len(resources),'unchanged_class_count':len(classes),'changed_entries':changed,'production_tests_excluded':True}
(H/'artifact.json').write_text(json.dumps(report,indent=2)+'\n');print(report)
