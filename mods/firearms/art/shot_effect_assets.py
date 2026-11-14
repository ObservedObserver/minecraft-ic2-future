"""Original pixel sprites for bounded, client-only shot feedback."""
from pathlib import Path
import json
from PIL import Image,ImageDraw
ROOT=Path(__file__).resolve().parents[1]/'src/main/resources/assets/firearms'
def build():
    out=ROOT/'textures/particle';out.mkdir(parents=True,exist_ok=True)
    definitions=ROOT/'particles';definitions.mkdir(exist_ok=True)
    mark=Image.new('RGBA',(16,16));d=ImageDraw.Draw(mark)
    d.polygon([(5,2),(10,2),(13,5),(14,9),(11,13),(6,14),(2,10),(2,5)],fill=(56,48,42,85))
    d.polygon([(6,4),(10,4),(12,7),(11,11),(7,12),(4,9),(4,6)],fill=(26,24,22,200))
    d.rectangle((6,6,9,9),fill=(12,12,12,240));d.line((2,3,5,6),fill=(36,31,27,140));d.line((11,10,14,13),fill=(36,31,27,120))
    casing=Image.new('RGBA',(16,16));d=ImageDraw.Draw(casing)
    d.rectangle((5,2,10,13),fill='#6d3421');d.rectangle((6,3,9,12),fill='#c15a36');d.line((6,3,6,12),fill='#fc9982');d.line((9,3,9,12),fill='#8e422b');d.rectangle((4,13,11,14),fill='#e77c56');d.line((5,2,10,2),fill='#e77c56')
    trace=Image.new('RGBA',(8,8));d=ImageDraw.Draw(trace)
    d.rectangle((1,2,6,5),fill=(239,190,117,45));d.rectangle((2,3,5,4),fill=(255,230,178,145));d.rectangle((3,3,4,4),fill=(255,247,222,235))
    smoke=Image.new('RGBA',(16,16))
    for y in range(16):
        for x in range(16):
            radius=((x-7.5)**2+(y-7.5)**2)**.5/7.5
            smoke.putpixel((x,y),(210,215,218,round(160*max(0,1-radius)**1.6)))
    for name,image in [('impact_mark',mark),('ejected_casing',casing),('shot_trace',trace),('shot_smoke',smoke)]:
        image.save(out/(name+'.png'))
        (definitions/(name+'.json')).write_text(json.dumps({'textures':['firearms:'+name]},indent=2)+'\n')
if __name__=='__main__':build()
