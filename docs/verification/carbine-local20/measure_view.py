"""Measure hood width in actual 16:9 client screenshots, without altering the images."""
from pathlib import Path
from PIL import Image
import json
H=Path(__file__).resolve().parent

def measure(path):
 im=Image.open(path).convert('RGB');w,h=im.size;points=[]
 # The upper half of this clear-sky fixture contains the hood and the target.
 # The target is inside the hood, so it does not affect the outer width/top.
 for y in range(int(h*.25),h//2):
  for x in range(w//4,w*3//4):
   r,g,b=im.getpixel((x,y))
   if r<80 and g<90 and b<100:points.append((x,y))
 assert points
 x0=min(x for x,y in points);x1=max(x for x,y in points);y0=min(y for x,y in points)
 return {'image_size':[w,h],'upper_hood_bounds':[x0,y0,x1,h//2],'width_fraction':(x1-x0+1)/w,'symmetric_height_estimate':(h-2*y0)/h}
old=measure(H.parent/'carbine-local19/reflex-1280x720-fov70.png')
new=measure(H/'reflex-1280x720-fov70.png')
assert .13<new['width_fraction']<.15 and new['width_fraction']<old['width_fraction']*.62
result={'local19':old,'local20':new,'reference_approximate_width_fraction':96/700,'comparison':'same 16:9 aspect; full HUD screenshot, no crop or resize'}
(H/'screen-measurements.json').write_text(json.dumps(result,indent=2)+'\n');print(result)
