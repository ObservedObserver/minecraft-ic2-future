"""Standalone draft sprites. Does not write to game assets or build inputs."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
import math,json
HERE=Path(__file__).resolve().parent
OUT=HERE/'icons';OUT.mkdir(exist_ok=True)
S=['#1c2329','#303c45','#485964','#71818a','#a6b6bc','#e0e7dd']
W=['#36251f','#59362a','#855039','#b3794d','#d49e68','#efc68b']
G=['#143b44','#205c66','#388c94','#72c4c5','#d8f4e9']
def blank(size=(32,32)):
 im=Image.new('RGBA',size);return im,ImageDraw.Draw(im)
def poly(d,xy,c):d.polygon(xy,fill=c)
def line(d,xy,c,w=1):d.line(xy,fill=c,width=w)
def box(d,xy,c):d.rectangle(xy,fill=c)
def fit(im,angle=0):
 if angle:im=im.rotate(angle,resample=Image.Resampling.NEAREST,expand=True)
 b=im.getbbox();im=im.crop(b);scale=min(28/im.width,28/im.height);im=im.resize((round(im.width*scale),round(im.height*scale)),Image.Resampling.NEAREST)
 out=Image.new('RGBA',(32,32));out.alpha_composite(im,((32-im.width)//2,(32-im.height)//2));return out

def scope():
 im,d=blank()
 # Twin rail clamps and adjustment wheel distinguish a mounted optic from a spyglass.
 poly(d,[(9,24),(12,21),(16,25),(12,29),(9,29),(7,27)],S[0])
 poly(d,[(11,24),(13,23),(14,25),(11,27),(9,27)],S[3])
 poly(d,[(18,17),(21,14),(25,18),(21,22),(18,22),(16,20)],S[0])
 line(d,[(18,20),(21,20),(23,18)],S[3],2)
 poly(d,[(6,18),(18,6),(24,12),(12,24)],S[0])
 poly(d,[(7,18),(18,7),(22,11),(11,22)],S[2])
 line(d,[(8,17),(18,7)],S[4],2)
 line(d,[(11,20),(21,10)],S[1],2)
 # Knob perched above the centre of the tube.
 poly(d,[(9,12),(9,8),(12,5),(16,9),(13,12)],S[0])
 poly(d,[(10,8),(12,6),(15,9),(13,10)],S[3])
 line(d,[(10,8),(12,6),(14,8)],S[5])
 # Flared objective with stepped rim, large readable glass.
 poly(d,[(17,5),(20,2),(26,2),(30,6),(30,11),(27,14),(22,14),(17,9)],S[0])
 poly(d,[(20,3),(25,3),(29,7),(29,10),(26,13),(22,13),(18,9),(18,6)],S[3])
 poly(d,[(22,4),(25,4),(28,7),(28,10),(26,12),(23,12),(20,9),(20,6)],G[0])
 poly(d,[(22,5),(25,5),(27,7),(27,9),(25,11),(23,11),(21,9),(21,7)],G[2])
 poly(d,[(22,5),(25,5),(26,6),(23,9),(21,8),(21,7)],G[3])
 box(d,(22,5,24,6),G[4]);line(d,[(25,10),(26,9)],G[1])
 line(d,[(19,5),(21,3),(25,3)],S[5])
 # Short rubber ocular end.
 poly(d,[(3,19),(7,16),(14,23),(11,27),(8,29),(2,23)],S[0])
 poly(d,[(4,20),(7,18),(12,23),(10,26),(8,27),(3,22)],S[2])
 line(d,[(4,20),(7,18),(10,21)],S[4]);line(d,[(5,23),(8,26),(10,24)],S[1],2)
 return im

def red_dot():
 im,d=blank()
 # Narrow shoe with clear frame aperture; deliberately no filled lens panel.
 poly(d,[(6,22),(23,22),(28,26),(28,29),(8,29),(3,25)],S[0])
 poly(d,[(6,23),(23,23),(26,26),(8,26)],S[3]);box(d,(8,27,26,28),S[1])
 poly(d,[(7,5),(10,2),(22,2),(26,5),(28,9),(28,18),(24,23),(8,23),(4,19),(4,9)],S[0])
 poly(d,[(8,6),(11,3),(22,3),(25,6),(26,10),(26,18),(23,21),(9,21),(6,18),(6,10)],S[3])
 poly(d,[(9,7),(12,5),(21,5),(23,7),(24,10),(24,17),(22,19),(10,19),(8,17),(8,10)],S[0])
 poly(d,[(10,8),(12,6),(21,6),(22,8),(23,10),(23,16),(21,18),(11,18),(9,16),(9,10)],(0,0,0,0))
 line(d,[(9,5),(11,3),(21,3)],S[5]);line(d,[(6,10),(6,16)],S[4])
 box(d,(7,21,23,24),S[1]);line(d,[(9,21),(22,21)],S[4]);box(d,(25,17,29,21),S[0]);box(d,(27,18,28,20),S[3])
 box(d,(15,11,16,12),'#f67b64');d.point((15,11),fill='#fff0c7')
 return im

def carbine():
 im,d=blank((48,24))
 # Full silhouette, deliberately thickened at item scale.
 poly(d,[(1,8),(10,8),(12,9),(17,9),(17,6),(32,6),(32,7),(39,7),(39,8),(46,8),(46,11),(39,11),(38,13),(29,13),(28,19),(25,22),(21,21),(24,13),(19,13),(18,15),(16,15),(15,20),(11,18),(12,13),(8,12),(6,17),(1,17)],S[0])
 poly(d,[(2,9),(9,9),(10,11),(7,11),(5,15),(2,15)],S[2]);line(d,[(2,9),(8,9)],S[4]);box(d,(2,11,3,16),S[1])
 box(d,(10,9,17,10),S[3]);box(d,(17,7,31,11),S[2]);line(d,[(18,7),(30,7)],S[4])
 box(d,(19,9,24,10),S[0]);box(d,(20,9,23,9),S[3]);box(d,(27,8,37,11),S[2]);line(d,[(28,8),(37,8)],S[4])
 for x in (29,32,35):box(d,(x,10,x+1,11),S[0])
 line(d,[(38,9),(45,9)],S[3]);box(d,(44,8,46,10),S[1]);d.point((45,8),fill=S[4])
 poly(d,[(24,13),(28,13),(27,18),(25,20),(22,20)],S[3]);line(d,[(25,14),(24,19)],S[1]);line(d,[(27,14),(26,18)],S[1])
 poly(d,[(13,13),(16,14),(14,18),(12,17)],S[2]);line(d,[(13,14),(14,15)],S[4])
 for x in range(18,31,3):box(d,(x,5,x+1,6),S[0]);d.point((x,5),fill=S[3])
 box(d,(31,4,32,6),S[0]);box(d,(37,5,38,7),S[0])
 return fit(im,37)

def rifle():
 im,d=blank((48,22))
 poly(d,[(1,11),(10,11),(15,9),(32,9),(32,7),(46,7),(46,10),(34,10),(33,13),(18,14),(16,17),(12,17),(10,15),(7,16),(6,20),(1,20)],W[0])
 poly(d,[(2,12),(9,12),(15,10),(32,10),(31,12),(17,13),(13,15),(9,14),(5,18),(2,18)],W[2])
 line(d,[(2,12),(9,12),(15,10),(30,10)],W[4]);line(d,[(3,16),(7,14),(10,14)],W[3]);line(d,[(2,19),(5,19)],W[1])
 box(d,(1,12,2,19),S[1]);box(d,(16,8,31,9),S[0]);line(d,[(17,8),(30,8)],S[3]);box(d,(32,8,45,9),S[2]);line(d,[(33,8),(44,8)],S[4]);box(d,(45,7,46,9),S[0])
 line(d,[(19,10),(21,12),(23,12)],S[0],2);box(d,(22,12,24,14),S[1]);d.point((23,12),fill=S[4]);box(d,(29,9,30,12),S[1]);d.point((29,9),fill=S[4])
 line(d,[(13,14),(13,16),(16,16),(17,14)],S[0]);box(d,(37,6,38,7),S[0]);box(d,(43,6,44,7),S[0])
 return fit(im,37)

def stock():
 im,d=blank((41,23))
 poly(d,[(2,10),(12,10),(18,6),(38,6),(39,8),(36,12),(21,12),(16,15),(11,15),(8,20),(2,20),(0,18),(0,12)],W[0])
 poly(d,[(3,11),(12,11),(18,7),(37,7),(35,10),(20,10),(15,13),(10,13),(7,18),(3,18)],W[2])
 line(d,[(3,11),(12,11),(18,7),(36,7)],W[4]);line(d,[(5,13),(11,13)],W[3]);line(d,[(4,15),(8,15),(6,17)],W[3])
 line(d,[(18,9),(34,9)],W[0],2);line(d,[(19,8),(35,8)],W[5]);line(d,[(18,11),(32,11)],W[1])
 box(d,(1,12,2,18),S[2]);line(d,[(1,12),(1,17)],S[4]);d.point((15,11),fill=W[5]);d.point((6,12),fill=W[4])
 return fit(im,30)

def furniture():
 im,d=blank()
 poly(d,[(2,4),(24,4),(27,6),(27,10),(21,10),(16,13),(11,21),(3,21),(1,19),(1,6)],S[0])
 poly(d,[(4,5),(23,5),(25,7),(25,8),(20,8),(15,11),(9,19),(4,19)],S[2]);line(d,[(4,5),(22,5)],S[4])
 poly(d,[(8,10),(17,9),(10,17),(8,17)],S[0]);poly(d,[(9,11),(14,11),(10,15),(9,15)],(0,0,0,0))
 box(d,(2,7,4,19),S[1]);line(d,[(2,7),(2,18)],S[3]);line(d,[(6,7),(18,7)],S[3]);box(d,(24,6,26,8),S[3])
 poly(d,[(20,16),(25,15),(29,19),(26,28),(23,30),(17,28),(17,25),(20,20)],S[0])
 poly(d,[(21,17),(24,17),(27,20),(24,27),(22,28),(19,26),(22,20)],S[2]);line(d,[(21,17),(24,17),(26,19)],S[4])
 for y in (21,24):line(d,[(21,y),(25,y+1)],S[1]);line(d,[(20,27),(23,28)],S[3])
 return im

def receiver():
 im,d=blank()
 poly(d,[(2,10),(6,8),(6,5),(25,5),(25,8),(29,10),(29,18),(24,20),(24,26),(18,28),(14,22),(7,21),(7,25),(3,25),(1,22)],S[0])
 box(d,(7,7,24,10),S[3]);line(d,[(8,7),(23,7)],S[5])
 poly(d,[(3,11),(8,10),(25,10),(27,12),(27,17),(22,18),(18,20),(7,19),(3,17)],S[2]);line(d,[(4,11),(24,11)],S[4])
 box(d,(11,12,22,16),S[0]);box(d,(12,13,20,14),S[1]);line(d,[(12,13),(20,13)],S[3]);box(d,(22,12,25,14),S[3])
 poly(d,[(18,20),(22,19),(22,24),(19,25),(16,21)],S[3]);line(d,[(19,21),(21,20)],S[4]);box(d,(4,20,6,23),(0,0,0,0))
 for x in range(7,25,4):box(d,(x,3,x+1,5),S[0]);box(d,(x,3,x+1,3),S[4])
 d.point((7,15),fill=S[5]);d.point((25,16),fill=S[0]);return im

def bolt():
 im,d=blank()
 poly(d,[(3,20),(20,3),(24,3),(28,7),(28,11),(11,28),(6,28),(2,24)],S[0])
 poly(d,[(4,20),(20,4),(23,4),(26,7),(26,10),(10,26),(7,26),(4,23)],S[3])
 line(d,[(5,20),(21,4)],S[5],2);line(d,[(8,24),(25,7)],S[2],2)
 poly(d,[(12,13),(17,8),(22,13),(17,18)],S[0]);line(d,[(14,13),(17,10),(20,13)],S[4]);line(d,[(15,14),(18,11)],S[1],2)
 line(d,[(15,20),(23,24),(26,23)],S[0],4);line(d,[(16,20),(23,23),(26,22)],S[4],2)
 poly(d,[(25,20),(28,20),(30,22),(30,25),(28,27),(25,27),(23,25),(23,23)],S[0]);poly(d,[(25,21),(28,21),(29,23),(27,25),(25,25),(24,23)],S[2]);box(d,(25,21,27,22),S[5])
 line(d,[(5,23),(8,26)],S[5]);return im

def barrel():
 im,d=blank()
 poly(d,[(2,23),(6,18),(9,18),(20,7),(20,4),(24,1),(29,6),(29,9),(26,12),(23,12),(12,23),(12,27),(7,31),(2,27)],S[0])
 poly(d,[(4,23),(7,20),(10,20),(23,7),(26,10),(11,24),(10,27),(7,29),(4,26)],S[2]);line(d,[(6,23),(24,5)],S[4],2);line(d,[(9,25),(26,8)],S[1],2)
 poly(d,[(23,2),(26,3),(28,6),(28,8),(26,10),(23,8),(21,5)],S[3]);line(d,[(23,2),(26,3),(28,5)],S[5]);poly(d,[(24,4),(26,5),(27,7),(26,8),(24,7),(23,5)],S[0])
 for x,y in [(12,18),(16,14)]:line(d,[(x-2,y-1),(x+2,y+3)],S[0],3);line(d,[(x-2,y-2),(x+1,y+1)],S[3])
 line(d,[(3,24),(7,28),(10,25)],S[3]);return im

def magazine(long=False):
 im,d=blank()
 # Preserve thickness in the small icon; length and bend distinguish capacity.
 if long:
  pts=[(10,2),(22,5),(22,12),(21,18),(18,24),(14,29),(10,30),(3,25),(7,20),(10,14)]
  inner=[(11,4),(20,6),(20,12),(19,17),(16,23),(12,27),(6,24),(9,20),(12,14)]
 else:
  pts=[(9,5),(22,8),(22,14),(20,20),(16,26),(12,28),(4,24),(7,20),(9,14)]
  inner=[(10,7),(20,9),(20,14),(18,20),(14,25),(7,23),(9,20),(11,14)]
 poly(d,pts,S[0]);poly(d,inner,S[2]);line(d,inner[:3],S[4]);
 if long:
  for off in (0,4):line(d,[(13+off,8),(13+off,14),(11+off,20),(8+off,24)],S[0],2);line(d,[(14+off,8),(14+off,14),(12+off,20),(9+off,24)],S[3])
  poly(d,[(4,24),(13,28),(15,27),(15,29),(11,31),(2,26)],S[0]);line(d,[(4,24),(12,28)],S[3])
  poly(d,[(10,2),(22,5),(21,7),(10,4)],S[1]);line(d,[(12,3),(19,5)],S[4])
 else:
  for off in (0,4):line(d,[(12+off,10),(12+off,15),(10+off,21)],S[0],2);line(d,[(13+off,10),(13+off,15),(11+off,21)],S[3])
  poly(d,[(5,23),(13,26),(16,25),(16,27),(12,29),(3,25)],S[0]);line(d,[(5,23),(13,26)],S[3]);line(d,[(10,5),(20,8)],S[4])
 return im

def drum():
 im,d=blank()
 poly(d,[(12,1),(20,1),(22,4),(22,10),(26,13),(29,17),(29,24),(25,29),(8,29),(3,24),(3,16),(8,11),(12,10)],S[0])
 box(d,(13,3,20,11),S[2]);line(d,[(14,3),(19,3)],S[4]);box(d,(15,5,16,9),S[1]);line(d,[(19,5),(19,10)],S[3])
 poly(d,[(10,11),(22,11),(27,16),(27,23),(23,27),(9,27),(5,23),(5,17)],S[3]);poly(d,[(11,13),(21,13),(25,17),(25,22),(22,25),(10,25),(7,22),(7,18)],S[1])
 line(d,[(6,17),(10,12),(21,12),(25,15)],S[5]);line(d,[(6,18),(6,22),(10,26)],S[2])
 poly(d,[(13,16),(19,16),(22,19),(22,21),(19,24),(13,24),(10,21),(10,19)],S[0]);poly(d,[(14,17),(18,17),(20,19),(20,21),(18,22),(14,22),(12,20)],S[2]);line(d,[(14,17),(18,17)],S[4]);box(d,(15,19,17,20),S[0])
 for x,y in [(10,15),(22,15),(8,21),(23,22)]:d.point((x,y),fill=S[4])
 return im

items=[('scope_4x','四倍镜',scope()),('red_dot_sight','红点瞄准镜',red_dot()),('service_carbine','制式卡宾枪',carbine()),('kar98k','98K',rifle()),('wood_stock','步枪木托',stock()),('furniture','握持组件',furniture()),('receiver','机匣组件',receiver()),('bolt_receiver','栓动机匣',bolt()),('barrel_assembly','枪管组件',barrel()),('carbine_magazine','标准弹匣 · 30',magazine()),('extended_magazine','加长弹匣 · 45',magazine(True)),('drum_magazine','弹鼓 · 100',drum())]
fontpath='/System/Library/Fonts/STHeiti Medium.ttc'
def font(n):return ImageFont.truetype(fontpath,n)
def text(d,pos,s,n,c):d.text(pos,s,font=font(n),fill=c)
def centered(d,cx,y,s,n,c):d.text((cx,y),s,font=font(n),fill=c,anchor='mt')
board=Image.new('RGB',(1376,1296),'#eeeae2');d=ImageDraw.Draw(board)
text(d,(48,33),'枪械物品图标',34,'#25363d');text(d,(49,81),'第一版 / 独立像素绘制 / 仅供预览',18,'#677279')
text(d,(1110,44),'ICON STUDY 01',17,'#677279');line(d,[(48,116),(1328,116)],'#c8c7bf',2)
for i,(ident,label,im) in enumerate(items):
 im.save(OUT/f'{ident}.png')
 x=48+(i%4)*328;y=140+(i//4)*368;w=296
 box(d,(x,y,x+w,y+340),'#deddd6');box(d,(x+1,y+1,x+w-1,y+339),'#e7e6df')
 text(d,(x+15,y+12),f'{i+1:02d}',15,'#8d938f')
 # Actual authored 32px bitmap; nearest-neighbor 5x enlargement only.
 board.paste(im.resize((160,160),Image.Resampling.NEAREST),(x+68,y+31),im.resize((160,160),Image.Resampling.NEAREST))
 centered(d,x+148,y+207,label,21,'#293940')
 for sx,size,title in [(x+63,32,'32 × 32'),(x+157,64,'显示 2×')]:
  sy=y+249;slot=size+8
  box(d,(sx,sy,sx+slot-1,sy+slot-1),'#f5f5ec');box(d,(sx,sy,sx+slot-2,sy+slot-2),'#747671');box(d,(sx+3,sy+3,sx+slot-3,sy+slot-3),'#b5b6ad')
  icon=im.resize((size,size),Image.Resampling.NEAREST);board.paste(icon,(sx+4,sy+4),icon)
  centered(d,sx+slot//2,sy+slot+8,title,13,'#707a79')
text(d,(48,1260),'大图放大 5×；下方为同一张透明贴图的原尺寸与 2× 显示。未改游戏资源。',17,'#677279')
board.save(HERE/'preview-board-v1.png')
# A dedicated comparison: locked vanilla spyglass plus newly drawn scope and reflex.
focus=Image.new('RGB',(1040,390),'#e7e6df');fd=ImageDraw.Draw(focus)
for i,(title,path) in enumerate([('原版望远镜 · 风格参照',HERE/'reference/spyglass.png'),('四倍镜 · 独立图标',OUT/'scope_4x.png'),('红点镜 · 独立图标',OUT/'red_dot_sight.png')]):
 sprite=Image.open(path).convert('RGBA');img=sprite.resize((192,192),Image.Resampling.NEAREST);focus.paste(img,(76+i*340,42),img);centered(fd,172+i*340,265,title,20,'#293940')
 size=sprite.width;focus.paste(sprite,(156+i*340,315),sprite)
focus.save(HERE/'optic-comparison-v1.png')
(HERE/'manifest.json').write_text(json.dumps([{'id':ident,'label':label,'file':f'icons/{ident}.png','size':[32,32]} for ident,label,_ in items],ensure_ascii=False,indent=2)+'\n')
print(HERE/'preview-board-v1.png')
