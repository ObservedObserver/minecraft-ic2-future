from pathlib import Path
import json,hashlib,zipfile,io,shutil
R=Path(__file__).resolve().parents[3];H=Path(__file__).resolve().parent
jar=R/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.13.jar';tested=R/'.local/kar98k-local13/after/mods'/jar.name
sha=lambda b:hashlib.sha256(b).hexdigest()
with zipfile.ZipFile(jar) as a,zipfile.ZipFile(tested) as b:
 assert set(a.namelist())==set(b.namelist())
 changed=[n for n in a.namelist() if a.read(n)!=b.read(n)]
 assert changed==['THIRD_PARTY_AUDIO.md'],changed
 assert not any(n.startswith('dev/firearms/test/') or 'carbine_probe' in n for n in a.namelist())
 final={n:a.read(n) for n in a.namelist()}
base=json.loads((H/'base.lock.json').read_text());old=next(x for x in base['mods'] if x['file'].startswith('mods/firearms-'))
with zipfile.ZipFile(R/'.local/releases'/base['package']) as z,zipfile.ZipFile(io.BytesIO(z.read(base['package'][:-4]+'/'+old['file']))) as oldjar:
 preserved=[n for n in oldjar.namelist() if n.startswith(('assets/','data/')) and not n.startswith('assets/firearms/lang/') and n!='assets/firearms/sounds.json']
 assert all(oldjar.read(n)==final[n] for n in preserved)
other=[x for x in json.loads((H/'client-mods.json').read_text()) if not x['file'].startswith('firearms-')]
assert {x['file']:x['sha256'] for x in other}=={Path(x['file']).name:x['sha256'] for x in base['mods'] if not x['file'].startswith('mods/firearms-')}
report={'file':jar.name,'sha256':sha(jar.read_bytes()),'bytes':jar.stat().st_size,'protocol':8,'tested_client_sha256':sha(tested.read_bytes()),'final_vs_client_only_notice_changed':changed,'all_runtime_entries_match_client':True,'other_fourteen_JARs_identical_to_base':True,'legacy_non_language_resources_unchanged':len(preserved),'production_tests_excluded':True}
(H/'artifact.json').write_text(json.dumps(report,indent=2)+'\n');print(report)
log=Path((R/'.local/kar98k-local13/latest-log-after.txt').read_text());shutil.copy2(log,H/'restart-client-log.txt')
