"""Check common optic geometry and the retained shoulder/rail coordinates."""
from pathlib import Path
import sys,json,subprocess,math,hashlib
R=Path(__file__).resolve().parents[3];H=Path(__file__).resolve().parent
sys.path.insert(0,str(R/'mods/firearms/art'));import red_dot_assets as new
base=json.loads((H/'base.lock.json').read_text());old={"__name__":"baseline"}
exec(subprocess.check_output(['git','show',base['source_commit']+':mods/firearms/art/red_dot_assets.py'],text=True),old)
oldparts=old['cubes']();parts=new.cubes();assert len(parts)==len(oldparts)
def hood(parts):
 return [v for v in parts if any(abs(v[2]-(new.MOUNT_Z+.48+(z-.48)*new.SCALE))<1e-8 and abs(v[5]-d*new.SCALE)<1e-8 for z,d in [(.10,.57),(.685,.055),(.035,.055)])]
def bounds(parts):
 vertices=[]
 for x,y,z,w,h,d,c,angle in parts:
  a=math.radians(angle);cx=x+w/2;cy=y+h/2
  for dx in [-w/2,w/2]:
   for dy in [-h/2,h/2]:vertices.append((cx+dx*math.cos(a)-dy*math.sin(a),cy+dx*math.sin(a)+dy*math.cos(a)))
 return [min(v[0] for v in vertices),min(v[1] for v in vertices),max(v[0] for v in vertices),max(v[1] for v in vertices)]
a=bounds(hood(oldparts));b=bounds(hood(parts));assert len(hood(parts))==36
width=(b[2]-b[0])/(a[2]-a[0]);height=(b[3]-b[1])/(a[3]-a[1]);ratio=(b[2]-b[0])/(b[3]-b[1]);assert .84<width<.87 and .73<height<.77 and 1.30<ratio<1.36
assert new.MOUNT_Z==old['MOUNT_Z'] and new.SCALE==old['SCALE']
assert abs((b[1]+b[3])/2-new.APERTURE_Y)<1e-6
# Parse the generated mounted JSON back into physical bounds/rotation.
res=R/'mods/firearms/src/main/resources';mounted=json.loads((res/'assets/firearms/models/item/service_carbine_red_dot.json').read_text())
optics=[e for e in mounted['elements'] if e['faces']['north']['texture']=='#optic'];assert len(optics)==len(parts)
for v,e in zip(parts,optics):
 x,y,z,w,h,d,c,angle=v
 assert all(abs(a-b)<1e-8 for a,b in zip(e['from']+e['to'],[x+8,y+9,z+4,x+w+8,y+h+9,z+d+4]))
 assert e.get('rotation',{}).get('angle',0)==angle and angle in [0,-45,-22.5,22.5,45]
# Source hashes protect approved view depth, recoil and arm setup.
for n in ['CarbineClient','CarbineArms','CarbineMotion']:
 p='mods/firearms/src/main/java/dev/firearms/client/'+n+'.java';assert (R/p).read_bytes()==subprocess.check_output(['git','show',base['source_commit']+':'+p])
# New aperture height still puts the closest/highest stock face below the HUD bottom plane.
stock_margin=-new.APERTURE_Y*.85/16+.55*.85/16+(.32-3.7*.85/16)*math.tan(math.radians(35));assert stock_margin<-.008
out={'hood_old_bounds':a,'hood_new_bounds':b,'width_ratio':width,'height_ratio':height,'hood_aspect_ratio':ratio,'aperture_y':new.APERTURE_Y,'stock_bottom_plane_margin':stock_margin,'mount_z':new.MOUNT_Z,'same_first_and_third_person_geometry':True,'approved_view_depth_recoil_and_arms_sources_unchanged':True,'parts':len(parts)}
(H/'geometry-check.json').write_text(json.dumps(out,indent=2)+'\n');print(out)
