from pathlib import Path
import json,hashlib,zipfile,io
R=Path(__file__).resolve().parents[3];H=Path(__file__).resolve().parent
jar=R/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.14.jar';tested=R/'.local/kar98k-local14/after/mods'/jar.name
sha=lambda b:hashlib.sha256(b).hexdigest()
assert jar.read_bytes()==tested.read_bytes(), 'Final client must use the delivered JAR'
with zipfile.ZipFile(jar) as z:
 assert z.testzip() is None
 assert not any(n.startswith('dev/firearms/test/') or 'carbine_probe' in n for n in z.namelist())
 final={n:z.read(n) for n in z.namelist()}
base=json.loads((H/'base.lock.json').read_text());old=next(x for x in base['mods'] if x['file'].startswith('mods/firearms-'))
with zipfile.ZipFile(R/'.local/releases'/base['package']) as z,zipfile.ZipFile(io.BytesIO(z.read(base['package'][:-4]+'/'+old['file']))) as oldjar:
 preserved=[n for n in oldjar.namelist() if n.startswith(('assets/','data/')) and n!='assets/firearms/sounds.json']
 assert all(oldjar.read(n)==final[n] for n in preserved)
 assert oldjar.read('dev/firearms/GunDefinitions.class')==final['dev/firearms/GunDefinitions.class']
other=[x for x in json.loads((H/'client-mods.json').read_text()) if not x['file'].startswith('firearms-')]
assert {x['file']:x['sha256'] for x in other}=={Path(x['file']).name:x['sha256'] for x in base['mods'] if not x['file'].startswith('mods/firearms-')}
report={'file':jar.name,'sha256':sha(jar.read_bytes()),'bytes':jar.stat().st_size,'protocol':9,'tested_client_sha256':sha(tested.read_bytes()),'all_runtime_entries_match_client':True,'exact_client_JAR_match':True,'other_fourteen_JARs_identical_to_base':True,'old_assets_and_data_except_sound_event_list_unchanged':len(preserved),'damage_profiles_identical':True,'production_tests_excluded':True}
(H/'artifact.json').write_text(json.dumps(report,indent=2)+'\n');print(report)
