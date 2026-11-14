from pathlib import Path
import json,hashlib,zipfile,io
R=Path(__file__).resolve().parents[3];H=Path(__file__).resolve().parent
jar=R/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.16.jar'
sha=lambda b:hashlib.sha256(b).hexdigest()
for phase in ['after','observer']:
 assert jar.read_bytes()==(R/'.local/carbine-local16'/phase/'mods'/jar.name).read_bytes()
with zipfile.ZipFile(jar) as z:
 assert z.testzip() is None
 assert not any(n.startswith('dev/firearms/test/') or 'carbine_probe' in n for n in z.namelist())
 final={n:z.read(n) for n in z.namelist()}
base=json.loads((H/'base.lock.json').read_text());old=next(x for x in base['mods'] if x['file'].startswith('mods/firearms-'))
with zipfile.ZipFile(R/'.local/releases'/base['package']) as z,zipfile.ZipFile(io.BytesIO(z.read(base['package'][:-4]+'/'+old['file']))) as oldjar:
 changed={'assets/firearms/items/kar98k.json','assets/firearms/items/service_carbine.json','assets/firearms/lang/en_us.json','assets/firearms/lang/zh_cn.json'}
 preserved=[n for n in oldjar.namelist() if n.startswith(('assets/','data/')) and n not in changed]
 assert all(oldjar.read(n)==final[n] for n in preserved)
 classes=['client/CarbineArms','client/CarbineMotion','client/ScopeMotion','client/ScopeOverlay','RifleCycle','Ammunition','GunDefinitions','GunService','ShoulderAim','client/RifleActions','MagazineItem']
 for c in classes:assert oldjar.read('dev/firearms/'+c+'.class')==final['dev/firearms/'+c+'.class'],c
for phase in ['after','observer']:
 other=[x for x in json.loads((H/(phase+'-client-mods.json')).read_text()) if not x['file'].startswith('firearms-')]
 assert {x['file']:x['sha256'] for x in other}=={Path(x['file']).name:x['sha256'] for x in base['mods'] if not x['file'].startswith('mods/firearms-')}
report={'file':jar.name,'sha256':sha(jar.read_bytes()),'bytes':jar.stat().st_size,'protocol':11,'both_clients_used_final_JAR':True,'other_fourteen_JARs_identical_to_local15':True,'previous_assets_data_unchanged':len(preserved),'intentionally_updated_resources':sorted(changed),'unchanged_classes':classes,'production_tests_excluded':True}
(H/'artifact.json').write_text(json.dumps(report,indent=2)+'\n');print(report)
