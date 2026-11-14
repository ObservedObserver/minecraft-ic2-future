"""Compare screen occupancy with the user reference and protect approved view framing."""
from pathlib import Path
import sys,json,subprocess,math,hashlib
R=Path(__file__).resolve().parents[3];H=Path(__file__).resolve().parent
sys.path.insert(0,str(R/'mods/firearms/art'));import red_dot_assets as new
base=json.loads((H/'base.lock.json').read_text());old={'__name__':'baseline'}
exec(subprocess.check_output(['git','show',base['source_commit']+':mods/firearms/art/red_dot_assets.py'],text=True),old)
oldparts=old['cubes']();parts=new.cubes();assert len(parts)==len(oldparts)+4
hood_indices=[i for i,v in enumerate(oldparts) if any(abs(v[2]-(old['MOUNT_Z']+.48+(z-.48)*old['SCALE']))<1e-8 and abs(v[5]-d*old['SCALE'])<1e-8 for z,d in [(.10,.57),(.685,.055),(.035,.055)])]
assert len(hood_indices)==36

def screen_bounds(parts):
 points=[]
 for x,y,z,w,h,d,c,angle in parts:
  a=math.radians(angle);cx=x+w/2;cy=y+h/2
  for dx in [-w/2,w/2]:
   for dy in [-h/2,h/2]:
    px=cx+dx*math.cos(a)-dy*math.sin(a);py=cy+dx*math.sin(a)+dy*math.cos(a)
    for zz in [z,z+d]:
     depth=.32-zz*.85/16
     points.append((.5+px*.85/16/depth/math.tan(math.radians(35))/(16/9)/2,
                    .5-(py-new.APERTURE_Y)*.85/16/depth/math.tan(math.radians(35))/2))
 return [min(v[0] for v in points),min(v[1] for v in points),max(v[0] for v in points),max(v[1] for v in points)]
a=screen_bounds([oldparts[i] for i in hood_indices]);b=screen_bounds([parts[i] for i in hood_indices])
assert .13<b[2]-b[0]<.15 and .17<b[3]-b[1]<.20
assert new.APERTURE_Y==old['APERTURE_Y'] and new.MOUNT_Z==old['MOUNT_Z']
# The saddle and riser must overlap vertically and sit on the rail.
saddle=parts[0];foot,top,left,right=parts[-4:]
assert foot[1]==new.RAIL_Y and top[1]<saddle[1]<top[1]+top[4]
for web in [left,right]:assert web[1]<foot[1]+foot[4] and web[1]+web[4]>top[1]
for n in ['CarbineClient','CarbineArms','CarbineMotion','ReflexSight']:
 p='mods/firearms/src/main/java/dev/firearms/client/'+n+'.java';assert (R/p).read_bytes()==subprocess.check_output(['git','show',base['source_commit']+':'+p])
res=R/'mods/firearms/src/main/resources';mounted=json.loads((res/'assets/firearms/models/item/service_carbine_red_dot.json').read_text())
optics=[e for e in mounted['elements'] if e['faces']['north']['texture']=='#optic'];assert len(optics)==len(parts)
for v,e in zip(parts,optics):
 x,y,z,w,h,d,c,angle=v
 assert all(abs(a-b)<1e-8 for a,b in zip(e['from']+e['to'],[x+8,y+9,z+4,x+w+8,y+h+9,z+d+4]))
 assert e.get('rotation',{}).get('angle',0)==angle and angle in [0,-45,-22.5,22.5,45]
# Re-run the source generator, checking that every written runtime asset is stable.
files=[p for folder in [res,R/'mods/firearms/src/main/java/dev/firearms/client'] for p in folder.rglob('*') if p.is_file()]
hashes={str(p):hashlib.sha256(p.read_bytes()).hexdigest() for p in files}
subprocess.run(['python3',str(R/'mods/firearms/art/red_dot_assets.py')],check=True)
assert hashes=={str(p):hashlib.sha256(p.read_bytes()).hexdigest() for p in files}
reference={'image_pixels':[700,394],'approximate_manual_hood_bounds':[305,159,401,237],'width_fraction':96/700,'height_fraction':78/394}
result={'user_reference':reference,'comparison_aspect':'16:9','projection_hud_fov':70,'old_projected_bounds':a,'new_projected_bounds':b,'old_width_fraction':a[2]-a[0],'old_height_fraction':a[3]-a[1],'new_width_fraction':b[2]-b[0],'new_height_fraction':b[3]-b[1],'optic_scale_relative_to_local19':new.COMPACT_SCALE,'approved_view_sources_and_aperture_height_unchanged':True,'same_first_and_third_person_geometry':True,'riser_connected_to_saddle_and_rail':True,'repeatable_generation':True,'parts':len(parts)}
(H/'geometry-check.json').write_text(json.dumps(result,indent=2)+'\n');print(result)
