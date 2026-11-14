"""Prove the framing patch leaves every resource and other production class intact."""
from pathlib import Path
import json,hashlib,zipfile,io,math
R=Path(__file__).resolve().parents[3];H=Path(__file__).resolve().parent
jar=R/'mods/firearms/build/libs/firearms-neoforge-26.3.0-local.18.jar';sha=lambda b:hashlib.sha256(b).hexdigest()
assert jar.read_bytes()==(R/'.local/carbine-local18/after/mods'/jar.name).read_bytes()
with zipfile.ZipFile(jar) as z:
 assert z.testzip() is None and not any(n.startswith('dev/firearms/test/') or 'carbine_probe' in n for n in z.namelist())
 final={n:z.read(n) for n in z.namelist() if not n.endswith('/')}
base=json.loads((H/'base.lock.json').read_text());old=next(x for x in base['mods'] if x['file'].startswith('mods/firearms-'))
with zipfile.ZipFile(R/'.local/releases'/base['package']) as z,zipfile.ZipFile(io.BytesIO(z.read(base['package'][:-4]+'/'+old['file']))) as oldjar:
 previous={n:oldjar.read(n) for n in oldjar.namelist() if not n.endswith('/')}
 assert set(previous)==set(final)
 changed=[n for n in final if final[n]!=previous[n]]
 assert set(changed)=={'dev/firearms/client/CarbineClient.class','META-INF/neoforge.mods.toml'},changed
 resources=[n for n in final if n.startswith(('assets/','data/'))]
 classes=[n for n in final if n.endswith('.class') and n!='dev/firearms/client/CarbineClient.class']
other=[x for x in json.loads((H/'after-client-mods.json').read_text()) if not x['file'].startswith('firearms-')]
assert {x['file']:x['sha256'] for x in other}=={Path(x['file']).name:x['sha256'] for x in base['mods'] if not x['file'].startswith('mods/firearms-')}
# At full ADS the complete stock group is below the native 70 degree HUD
# frustum or behind the near plane. The geometry itself is still submitted.
stock=[(-.5,-.45,3.7,1,1,4.4),(-.83,-1.5,6.5,1.66,2.2,4),(-.7,.5,6.7,1.4,.35,2.8),(-.9,-2,10.1,1.8,3,.5),(-.86,-1.1,7.1,.035,.75,2)]
frustum={}
for name,dy,dz in [('irons',-.0875,-.27),('reflex',-2.5765*.85/16,-.32)]:
 margins=[]
 for x,y,z,w,h,d in stock:
  # Whole cube below bottom plane if all its vertices are outside that plane.
  values=[dy+yy*.85/16+(-dz-zz*.85/16)*math.tan(math.radians(35)) for yy in [y,y+h] for zz in [z,z+d]]
  assert max(values)<0,(name,values)
  margins.append(max(values))
 frustum[name]=margins
report={'file':jar.name,'sha256':sha(jar.read_bytes()),'bytes':jar.stat().st_size,'protocol':11,'client_used_final_JAR':True,'other_fourteen_JARs_identical_to_local17':True,'previous_assets_data_unchanged':len(resources),'unchanged_class_count':len(classes),'changed_entries':changed,'full_ADS_stock_bottom_plane_margins':frustum,'production_tests_excluded':True}
(H/'artifact.json').write_text(json.dumps(report,indent=2)+'\n');print(report)
