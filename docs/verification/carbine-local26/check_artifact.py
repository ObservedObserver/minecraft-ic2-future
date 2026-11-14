from pathlib import Path
import json,hashlib,zipfile,io
h=Path(__file__).resolve().parent;ROOT=h.parents[2]
old=json.loads((h/'base.lock.json').read_text());p=ROOT/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.26.jar'
with zipfile.ZipFile(ROOT/'.local/releases'/old['package']) as z:
 r=next(r for r in old['mods'] if r['file'].startswith('mods/firearms-'));b=z.read(old['package'][:-4]+'/'+r['file'])
with zipfile.ZipFile(io.BytesIO(b)) as a,zipfile.ZipFile(p) as z:
 changes=[n for n in sorted(set(a.namelist())|set(z.namelist())) if not n.endswith('/') and (n not in a.namelist() or n not in z.namelist() or a.read(n)!=z.read(n))]
 assert set(changes)=={'META-INF/neoforge.mods.toml','dev/firearms/client/ReflexSight.class','dev/firearms/client/ReflexSight$Dot.class','dev/firearms/client/ReflexProjection.class'},changes
(h/'jar-comparison.json').write_text(json.dumps({'baseline':old['package'],'changed_entries':changes,'all_assets_data_identical':True,'all_server_classes_identical':True},indent=2)+'\n')
tested=json.loads((h/'after-client-mods.json').read_text());assert next(x['sha256'] for x in tested if x['file']==p.name)==hashlib.sha256(p.read_bytes()).hexdigest()
a={Path(r['file']).name:r['sha256'] for r in old['mods'] if not r['file'].startswith('mods/firearms-')};b={r['file']:r['sha256'] for r in tested if not r['file'].startswith('firearms-')};assert a==b
(h/'artifact.json').write_text(json.dumps({'sha256':hashlib.sha256(p.read_bytes()).hexdigest(),'protocol':12,'client_used_final_JAR':True,'other_fourteen_JARs_identical_to_local25':True},indent=2)+'\n')
print('Only reticle client classes and version changed; all assets and server classes preserved')
