"""New editable vector icon artwork; rasterizes SVG with librsvg. Preview only."""
from pathlib import Path
import subprocess,html,json,zipfile
H=Path(__file__).resolve().parent;(H/'svg').mkdir(exist_ok=True);(H/'icons').mkdir(exist_ok=True)
DEFS='''<defs>
<linearGradient id="steel" x1="0" y1="0" x2="0.22" y2="1"><stop stop-color="#84959f"/><stop offset=".16" stop-color="#4c606d"/><stop offset=".48" stop-color="#30414e"/><stop offset=".8" stop-color="#1f2b35"/><stop offset="1" stop-color="#374855"/></linearGradient>
<linearGradient id="silver" x1="0" y1="0" x2=".25" y2="1"><stop stop-color="#d6dfdc"/><stop offset=".2" stop-color="#91a3aa"/><stop offset=".46" stop-color="#536874"/><stop offset=".72" stop-color="#8497a1"/><stop offset="1" stop-color="#293d4b"/></linearGradient>
<linearGradient id="polymer" x1="0" y1="0" x2=".6" y2="1"><stop stop-color="#4c5d68"/><stop offset=".4" stop-color="#2b3944"/><stop offset="1" stop-color="#17212b"/></linearGradient>
<linearGradient id="wood" x1="0" y1="0" x2=".2" y2="1"><stop stop-color="#ce9c62"/><stop offset=".22" stop-color="#aa7142"/><stop offset=".58" stop-color="#85502f"/><stop offset="1" stop-color="#4f3025"/></linearGradient>
<radialGradient id="glass" cx=".27" cy=".2" r=".85"><stop stop-color="#d6fff1"/><stop offset=".25" stop-color="#6bc5c8"/><stop offset=".62" stop-color="#247d8e"/><stop offset="1" stop-color="#103b52"/></radialGradient>
<radialGradient id="knob" cx=".35" cy=".2" r=".8"><stop stop-color="#a1b4bf"/><stop offset=".3" stop-color="#516773"/><stop offset="1" stop-color="#17242e"/></radialGradient>
<mask id="receiver-hole" maskUnits="userSpaceOnUse" x="-50" y="-50" width="400" height="300"><rect x="-50" y="-50" width="400" height="300" fill="white"/><path d="M 29 52 H 48 V 61 Q 48 64 43 64 H 29 Z" fill="black"/></mask>
<mask id="bolt-hole" maskUnits="userSpaceOnUse" x="-50" y="-50" width="400" height="300"><rect x="-50" y="-50" width="400" height="300" fill="white"/><path d="M 42 65 H 82 V 80 Q 82 84 76 84 H 46 Q 41 84 41 79 Z" fill="black"/></mask>
<mask id="stock-hole" maskUnits="userSpaceOnUse" x="-50" y="-50" width="400" height="300"><rect x="-50" y="-50" width="400" height="300" fill="white"/><path d="M 28 77 H 58 L 45 85 L 35 107 H 28 Z" fill="black"/></mask>
<mask id="furniture-hole" maskUnits="userSpaceOnUse" x="-50" y="-50" width="400" height="300"><rect x="-50" y="-50" width="400" height="300" fill="white"/><path d="M 88 70 H 170 L 123 115 H 88 Z" fill="black"/></mask>
<mask id="reflex-hole" maskUnits="userSpaceOnUse" x="-50" y="-50" width="400" height="300"><rect x="-50" y="-50" width="400" height="300" fill="white"/><path d="M 118 49 Q 124 40 138 40 H 185 Q 199 41 206 57 L 210 98 Q 210 110 201 117 H 123 Q 112 110 112 99 V 64 Z" fill="black"/></mask>
</defs>''' 
def path(d,fill='url(#steel)',stroke='#15222d',w=2):return f'<path d="{d}" fill="{fill}" stroke="{stroke}" stroke-width="{w}" stroke-linecap="round" stroke-linejoin="round"/>'
def rect(x,y,w,h,fill='url(#steel)',r=2,stroke='#172630',sw=1.5):return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}"/>'
def ellipse(x,y,rx,ry,fill,stroke='#172630',sw=1.5):return f'<ellipse cx="{x}" cy="{y}" rx="{rx}" ry="{ry}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}"/>'
def line(d,c='#b2c1c7',w=1):return path(d,'none',c,w)
def group(s,trans):return f'<g transform="{trans}">{s}</g>'
def mask(s,ident):return f'<g mask="url(#{ident})">{s}</g>'
def screw(x,y,r=2):return ellipse(x,y,r,r,'#728692',sw=.8)+line(f'M {x-r*.6} {y} h {r*1.2}','#182c3b',.9)
def rail(x,y,n=15,step=5):
 return rect(x,y+3,n*step,6,'#263945',1)+''.join(rect(x+i*step,y,step-1,4,'#657985',.5,sw=.6) for i in range(n))

def action():
 s=path('M 3 17 L 13 7 H 88 L 101 16 V 39 L 84 47 H 17 L 3 37 Z')
 s+=path('M 14 9 H 86 L 93 15 H 10 Z','#83959d',w=.7)+rail(8,2,16,5)
 s+=rect(31,20,46,15,'#0d1821',2)+path('M 34 22 H 73 V 25 H 36 V 31 H 34 Z','#9cabb0',w=0)
 s+=rect(39,25,32,7,'#2c414e',1,sw=.6)+rect(78,21,14,11,'url(#silver)',2,sw=1)
 s+=path('M 8 41 H 84 V 67 L 69 72 L 55 51 H 28 L 23 66 H 10 L 2 58 Z','url(#polymer)')
 s+=path('M 57 51 H 82 V 64 L 69 68 Z','url(#steel)',w=1)+line('M 61 53 H 79 V 62','#788f9b')
 s+=path('M 25 49 H 53 L 52 64 Q 51 68 45 68 H 29 Q 24 68 23 62 Z','#17232b',w=1)
 s+=path('M 29 52 H 48 V 61 Q 48 64 43 64 H 29 Z','#d9ddd7',stroke='none',w=0)
 s+=path('M 39 50 Q 34 57 38 61','none','#445965',2)
 s+=screw(15,31)+screw(55,45)+screw(14,51)+line('M 8 37 H 25 M 82 38 H 93','#8d9da4',1)
 s+=path('M 91 15 L 102 10 L 108 16 L 102 27 L 96 26 Z','url(#steel)',w=1.3)
 return mask(s,"receiver-hole")+path("M 39 50 Q 34 57 38 61","none","#445965",2)

def bolt_action():
 s=path('M 10 25 Q 13 10 27 10 H 129 Q 142 13 144 25 V 45 Q 139 56 128 57 H 25 Q 11 56 10 45 Z','url(#silver)')
 s+=path('M 12 25 Q 16 15 28 15 H 131 L 140 22 H 28 L 18 30 Z','#b9c8cb',w=0)
 s+=rect(40,23,62,24,'#14232e',3)+path('M 44 25 H 98 V 31 H 47 V 42 H 44 Z','#536d7c',w=0)
 s+=path('M 49 32 H 100 V 42 H 49 Z','url(#silver)',w=.8)+line('M 52 33 H 98','#d5dedc',1.2)
 s+=ellipse(14,35,7,15,'#253c4b')+ellipse(13,35,3.2,10,'#121e28',sw=.7)
 s+=rect(111,12,9,44,'url(#steel)',2)+line('M 112 16 V 50','#a4b8c1',1.4)
 s+=path('M 124 35 Q 143 39 148 52 L 151 71','none','#142632',9)
 s+=path('M 123 32 Q 141 35 145 48 L 148 67','none','#a1b7c1',4)
 s+=ellipse(150,73,11,10,'url(#knob)')
 s+=path('M 36 56 H 105 L 106 64 H 90 L 88 85 Q 87 91 79 91 H 44 Q 35 90 35 82 Z','url(#steel)')
 s+=path('M 42 65 H 82 V 80 Q 82 84 76 84 H 46 Q 41 84 41 79 Z','#d9ddd7',stroke='none',w=0)
 s+=path('M 65 60 Q 57 70 62 77','none','#526b79',3)
 s+=screw(31,51)+screw(100,52)+line('M 28 19 H 38 M 124 19 H 132','#eef3e9',1)
 return mask(s,"bolt-hole")+path("M 65 60 Q 57 70 62 77","none","#526b79",3)

def carbine():
 s=path('M 16 64 H 62 L 73 72 V 87 L 55 92 L 42 119 H 17 Z','url(#polymer)')
 s+=path('M 28 77 H 58 L 45 85 L 35 107 H 28 Z','#e4e5dc',stroke='#182b39',w=1.4)
 s+=rect(13,66,6,53,'#182630',2)+line('M 18 70 V 111','#70838d',1)+line('M 22 68 H 57','#80949f',1.4)
 s+=rect(63,68,39,12,'url(#steel)',2)+''.join(line(f'M {x} 71 v 6','#293b49',1) for x in [69,76,83])
 s+=path('M 113 109 L 133 115 L 124 149 Q 120 154 113 150 L 101 144 Z','url(#polymer)')
 for y in [125,130,135,140]:s+=line(f'M {111-(y-125)*.25} {y} l 12 4','#617480',.7)
 s+=path('M 151 109 L 178 112 Q 174 140 158 162 L 139 153 Q 151 130 151 109 Z','url(#steel)')
 for x in [155,162,169]:s+=path(f'M {x} 118 Q {x-1} 136 {x-11} 151','none','#152934',2)+path(f'M {x+2} 118 Q {x+1} 136 {x-9} 151','none','#7f929c',.9)
 s+=path('M 140 152 L 159 161 L 156 166 L 137 157 Z','#172833',w=1)
 s+=group(action(),'translate(91 59) scale(.85)')
 s+=path('M 181 66 H 249 L 253 73 V 90 L 243 98 H 184 Z','url(#steel)')+rail(183,60,13,5)
 s+=line('M 187 70 H 246','#a4b5bb',1.3)+line('M 188 94 H 241','#617884',1)
 for x in [190,205,220,235]:s+=rect(x,77,10,5,'#122430',1,sw=.6)+rect(x,87,9,3,'#14252e',1,sw=.4)
 s+=rect(253,74,43,7,'url(#silver)',1)+rect(291,70,17,14,'url(#steel)',1.2)
 for x in [295,300]:s+=line(f'M {x} 73 v 7','#12202a',2)
 s+=path('M 238 63 V 52 H 244 V 63','none','#233947',3)+path('M 103 58 V 49 H 110 V 58','none','#2e4552',3)
 return group(mask(s,'stock-hole'),'rotate(-12 160 104)')

def wood_shape():
 s=path('M 13 89 Q 37 87 57 92 Q 72 94 88 84 L 106 76 H 243 Q 249 77 246 86 L 237 92 H 113 Q 96 96 86 108 L 64 112 Q 49 121 42 143 L 14 143 Z','url(#wood)')
 s+=line('M 20 94 Q 42 92 58 98 Q 77 97 94 88 L 108 81 H 236','#e1b17a',1.7)
 for off in [0,5,10]:s+=path(f'M 24 {106+off} Q 39 {100+off} 51 {106+off} Q 62 {110+off} 74 {101+off}','none','#6d432d',.8)
 s+=path('M 19 136 Q 30 125 40 125 Q 43 128 30 136 M 109 86 Q 161 90 222 85','none','#4e3027',1)
 s+=path('M 16 89 L 21 91 V 140 L 14 143 L 11 140 V 94 Z','url(#steel)',w=1)
 s+=ellipse(33,105,3,3,'#736b59',sw=.8)
 return s

def rifle():
 s=wood_shape()
 s+=rect(222,71,81,5,'url(#steel)',.7)+rect(299,69,7,9,'#263641',1)
 s+=path('M 95 72 Q 104 65 111 66 H 170 L 174 72 V 82 H 98 Z','url(#steel)',w=1.4)
 s+=line('M 105 68 H 168','#a9b9bf',1.7)+rect(118,70,29,9,'#152731',1,sw=1)+line('M 121 72 H 143','#728e9c',1)
 s+=rect(169,70,55,6,'url(#steel)',1)+path('M 153 75 Q 168 77 166 88 L 166 96','none','#1d2f3b',4)+path('M 153 73 Q 165 74 164 87 L 164 94','none','#9eafb8',2)+ellipse(166,97,5,5,'url(#knob)')
 s+=path('M 93 94 Q 87 111 98 114 H 114 Q 122 112 122 95','none','#253944',3)+path('M 109 95 Q 103 103 107 108','none','#253944',2)
 for x in [188,235]:s+=path(f'M {x} 76 h 5 v 15 h -5 Z','url(#steel)',w=1)+line(f'M {x+1} 78 v 11','#a8b6b7',.7)
 s+=path('M 190 71 V 62 L 199 59 H 209 V 65 H 201 V 71','url(#steel)',w=1)+path('M 287 71 V 64 H 291 V 71','url(#steel)',w=1)
 s+=line('M 224 72 H 298','#9eafb4',.8)
 return group(s,'rotate(-12 160 100)')

def scope():
 s=rect(103,108,33,27,'url(#steel)',3)+rect(189,108,33,27,'url(#steel)',3)+rect(95,130,50,12,'url(#steel)',2)+rect(182,130,48,12,'url(#steel)',2)
 s+=rect(78,73,164,44,'url(#steel)',5)+rect(104,70,10,49,'url(#polymer)',2)+rect(190,68,10,51,'url(#polymer)',2)
 s+=path('M 205 73 L 239 54 H 273 V 122 H 239 L 205 114 Z','url(#steel)',w=2)+ellipse(270,88,24,35,'#243947',sw=2)
 s+=ellipse(271,88,19,29,'url(#silver)',sw=1)+ellipse(273,88,15,25,'url(#glass)',sw=1)
 s+=path('M 264 72 Q 269 65 276 70 L 266 87 Q 260 84 264 72 Z','#c5f5eb',stroke='none',w=0)+path('M 272 106 Q 283 101 281 88','none','#6bd1d4',1.5)
 s+=rect(60,69,45,52,'url(#polymer)',5)+ellipse(62,95,10,24,'#243843',sw=2)+ellipse(60,95,6,18,'#162b38',sw=1)
 for x in [73,79,85,91]:s+=line(f'M {x} 74 v 42','#667c89',1)
 s+=rect(144,53,30,24,'url(#steel)',3)+ellipse(159,53,16,5,'url(#silver)',sw=1)+ellipse(161,97,14,14,'url(#knob)')
 s+=line('M 113 80 H 137 M 179 80 H 190','#9fb4bd',2)+screw(119,134)+screw(204,134)
 return group(s,'rotate(-22 160 100)')

def reflex():
 s=path('M 102 128 H 207 L 232 145 V 162 H 106 L 87 150 Z','url(#polymer)')+path('M 101 133 H 205 L 222 146 H 110 Z','url(#silver)',w=1)
 s+=path('M 108 44 Q 118 28 136 28 H 189 Q 208 30 217 52 L 222 98 Q 222 118 205 130 H 119 Q 99 122 99 101 V 63 Q 100 52 108 44 Z','url(#steel)',w=3)
 s+=path('M 118 49 Q 124 40 138 40 H 185 Q 199 41 206 57 L 210 98 Q 210 110 201 117 H 123 Q 112 110 112 99 V 64 Z','#ffffff',stroke='#111f2a',w=3).replace('fill="#ffffff"','fill="#b0d8d5" fill-opacity=".12"')
 s+=line('M 106 62 Q 109 34 136 32 H 187','#b9c8c9',2)+line('M 116 58 Q 120 45 136 44','#9bc0bf',1.2)
 s+=ellipse(162,79,2.4,2.4,'#f2644f',stroke='none')+rect(207,111,27,18,'url(#steel)',3)+ellipse(231,120,5,7,'url(#knob)',sw=1)
 s+=rect(120,126,72,15,'url(#polymer)',2)+screw(107,148,3)+screw(208,150,3)
 return mask(s,"reflex-hole")+ellipse(162,79,2.4,2.4,"#f2644f",stroke="none")+line("M 117 61 Q 121 46 138 44","#9ebbbc",1.3)

def furniture():
 s=path('M 55 45 H 205 L 222 54 V 79 L 174 83 L 129 137 H 57 L 45 126 V 61 Z','url(#polymer)',w=3)
 s+=path('M 88 70 H 170 L 123 115 H 88 Z','#e0e4dd',w=2)
 s+=line('M 61 51 H 198 L 211 58','#a4b4bc',2)+rect(46,62,12,69,'#1d2933',3)+line('M 53 66 V 124','#576d78',1)
 s+=rect(178,62,43,13,'url(#silver)',2)+screw(71,62,3)+screw(124,121,3)
 s+=path('M 217 106 L 250 115 L 260 128 L 239 178 Q 233 184 221 181 L 198 172 L 205 152 L 214 129 L 208 121 Z','url(#polymer)',w=2.5)
 s+=line('M 221 112 L 244 121 L 249 130','#91a3ae',2)
 for y in [136,145,154,163]:s+=line(f'M {220-(y-136)*.3} {y} l 23 8','#617884',1)
 return mask(s,"furniture-hole")

def stock():
 s=wood_shape()+path('M 104 79 H 240 L 237 85 H 109 L 97 91 Z','#402e28',stroke='none',w=0)+line('M 109 80 H 239','#e7b780',1.5)
 return group(s,'translate(2 -8) rotate(-14 160 100)')

def barrel():
 s=rect(53,76,226,17,'url(#silver)',2)+rect(49,70,54,30,'url(#steel)',3)+ellipse(51,85,7,15,'url(#silver)')+ellipse(50,85,3,9,'#152a37')
 s+=path('M 89 71 H 112 L 119 76 V 93 L 112 99 H 89 Z','url(#steel)',w=1.5)
 for x in [95,103,111]:s+=line(f'M {x} 73 v 23','#91a6af',1)
 s+=rect(184,72,16,25,'url(#steel)',2)+path('M 188 72 V 62 H 195 V 72','url(#steel)',w=1.5)+rect(266,72,20,24,'url(#steel)',2)+ellipse(285,84,6,12,'url(#silver)')+ellipse(286,84,3,8,'#122532',sw=1)
 s+=line('M 121 79 H 181 M 202 79 H 260','#d0dad7',1.5)
 return group(s,'translate(0 13) rotate(-27 160 100)')

def magazine(long=False):
 if long:
  d='M 126 21 L 197 38 Q 202 79 187 115 Q 177 148 152 177 L 91 150 Q 115 124 121 91 Q 130 59 126 21 Z'
  s=path(d,'url(#steel)',w=3)+path('M 129 23 L 194 39 L 194 49 L 128 34 Z','url(#silver)',w=1)
  for x in [139,153,167,181]:s+=path(f'M {x} {45+(x-139)*.23} Q {x+3} 97 {x-29} 146','none','#122836',5)+path(f'M {x+3} {45+(x-139)*.23} Q {x+6} 97 {x-26} 146','none','#8099a6',1.7)
  s+=path('M 92 147 L 155 174 L 151 182 L 85 154 Z','url(#polymer)',w=2)
 else:
  s=path('M 125 39 L 195 55 Q 196 91 183 119 Q 173 140 153 158 L 99 134 Q 123 104 125 76 Z','url(#steel)',w=3)
  s+=path('M 128 41 L 192 56 L 192 65 L 127 52 Z','url(#silver)',w=1)
  for x in [139,153,167,181]:s+=path(f'M {x} {62+(x-139)*.23} Q {x-1} 103 {x-21} 133','none','#122836',5)+path(f'M {x+3} {62+(x-139)*.23} Q {x+2} 103 {x-18} 133','none','#8099a6',1.7)
  s+=path('M 99 131 L 155 155 L 152 164 L 93 139 Z','url(#polymer)',w=2)
 return s

def drum():
 s=rect(135,24,52,64,'url(#steel)',4,sw=2)+rect(146,32,12,34,'#263d4b',2)+line('M 139 29 H 181','#c0cdce',2)
 s+=ellipse(163,125,66,58,'#21343f',sw=3)+ellipse(157,122,62,56,'url(#steel)',sw=2)+ellipse(157,122,51,45,'#2b4352',sw=2)
 s+=path('M 109 108 Q 115 77 150 74 Q 178 73 198 91','none','#b6c6c8',2.5)
 s+=ellipse(157,123,31,28,'url(#polymer)',sw=2)+ellipse(157,123,15,13,'url(#silver)',sw=2)+rect(150,119,14,8,'#203441',2)
 for a in [0,60,120,180,240,300]:
  import math
  s+=screw(157+44*math.cos(math.radians(a)),123+38*math.sin(math.radians(a)),2.5)
 return s

items=[('scope_4x','四倍镜',scope()),('red_dot_sight','红点瞄准镜',reflex()),('service_carbine','制式卡宾枪',carbine()),('kar98k','98K',rifle()),('wood_stock','步枪木托',stock()),('furniture','握持组件',furniture()),('receiver','机匣组件',group(action(),'translate(53 44) scale(1.85)')),('bolt_receiver','栓动机匣',group(bolt_action(),'translate(25 30) scale(1.7)')),('barrel_assembly','枪管组件',barrel()),('carbine_magazine','标准弹匣 · 30',magazine()),('extended_magazine','加长弹匣 · 45',magazine(True)),('drum_magazine','弹鼓 · 100',drum())]
def svg(body,w,h,vb=None):return f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="{vb or f"0 0 {w} {h}"}">{DEFS}{body}</svg>'
def label(x,y,s,size=20,color='#263940',anchor='start'):return f'<text x="{x}" y="{y}" font-family="Arial Unicode MS, sans-serif" font-size="{size}" fill="{color}" text-anchor="{anchor}">{html.escape(s)}</text>'
def render(file,w=None,h=None):
 args=['rsvg-convert',str(file),'-o',str(file.with_suffix('.png'))]
 if w:args+=['-w',str(w),'-h',str(h)]
 subprocess.run(args,check=True)
for ident,name,art in items:
 # True square transparent production candidates composed from the new smooth source.
 p=H/'svg'/f'{ident}.svg';p.write_text(svg(group(art,'translate(0 60)'),320,320));
 for size in [128]:
  subprocess.run(['rsvg-convert',str(p),'-w',str(size),'-h',str(size),'-o',str(H/'icons'/f'{ident}.png')],check=True)

body=rect(0,0,1440,1250,'#efede6',0,stroke='none')+label(45,55,'枪械物品图标 · 精修第二版',30)+label(47,88,'平滑轮廓 / 材质明暗 / 同图小尺寸对照',17,'#6d7c7e')+line('M 45 111 H 1395','#c8cdc6')
for i,(ident,name,art) in enumerate(items):
 x=44+(i%4)*350;y=134+(i//4)*355
 body+=rect(x,y,322,330,'#e2e3db',7,stroke='#d1d7cf',sw=1)+label(x+15,y+24,f'{i+1:02}',13,'#8a9695')
 body+=group(art,f'translate({x+2} {y+31})')
 body+=label(x+161,y+238,name,21,anchor='middle')
 # Both small previews use identical source, rasterized smoothly at display resolution.
 for size,sx in [(32,x+98),(64,x+179)]:
  body+=rect(sx-4,y+254,size+8,size+8,'#bcc3bb',1,stroke='#89968f',sw=1)
  body+=group(art,f'translate({sx} {y+254+size*.1875}) scale({size/320})')
 body+=label(x+114,y+309,'32',12,'#74817c',anchor='middle')
body+=label(46,1230,'仅图标预览，尚未接入游戏。两把枪与机匣在下一张放大展示。',16,'#74817c')
p=H/'preview-board-v2.svg';p.write_text(svg(body,1440,1250));render(p)

body=rect(0,0,1440,940,'#efede6',0,stroke='none')+label(45,55,'两把枪与机匣 · 轮廓精修',31)+label(47,88,'枪身中段与独立组件采用相同的外形语言',17,'#74817c')
for j,idx in enumerate([2,3,6,7]):
 ident,name,art=items[idx];x=44+j%2*700;y=125+j//2*395
 body+=rect(x,y,674,365,'#e0e3da',8,stroke='#cbd3ca',sw=1)
 body+=group(art,f'translate({x+65} {y+1}) scale(1.7)')
 body+=label(x+25,y+338,name,26)
body+=label(47,925,'上排看完整枪形；下排看机匣的导轨、抛壳窗、扳机护圈与枪栓。',17,'#74817c')
p=H/'guns-and-actions-v2.svg';p.write_text(svg(body,1440,940));render(p)
(H/'manifest.json').write_text(json.dumps([{'id':i,'label':n,'png':f'icons/{i}.png','svg':f'svg/{i}.svg','size':[128,128]}for i,n,a in items],ensure_ascii=False,indent=2)+'\n')
print(H/'guns-and-actions-v2.png');print(H/'preview-board-v2.png')
