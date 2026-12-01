"""Render the player handout from the same layer map as the block validator."""
from pathlib import Path
import os
from math import atan2, cos, sin
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[3]
OUT = ROOT / 'docs/guides/ic2-fusion'
MAP = ROOT / 'mods/fusion/src/main/resources/assets/ic2_fusion/ring.txt'
FONT = os.environ.get('FUSION_GUIDE_FONT', '/System/Library/Fonts/Hiragino Sans GB.ttc')
INK, MUTED, BG = '#183236', '#476167', '#f6f7f3'
BLUE, HOT, GAS = '#2a788e', '#ab5532', '#776388'

def font(size):
    return ImageFont.truetype(FONT, size)

def canvas(w, h, title, subtitle):
    image = Image.new('RGB', (w, h), BG)
    d = ImageDraw.Draw(image)
    d.text((36, 22), title, font=font(36), fill=INK)
    d.text((38, 79), subtitle, font=font(20), fill=MUTED)
    return image, d

def box(d, xy, text, color=INK):
    x,y,X,Y=xy
    d.rounded_rectangle(xy,9,fill='#ffffff',outline=color,width=3)
    d.text(((x+X)//2,(y+Y)//2),text,font=font(22),fill=color,anchor='mm')

def arrow(d, points, color=INK):
    d.line(points, fill=color, width=4)
    a,b=points[-2:];theta=atan2(b[1]-a[1],b[0]-a[0])
    d.polygon([b]+[(b[0]-14*cos(theta+v),b[1]-14*sin(theta+v)) for v in (0.5,-0.5)],fill=color)

def ring():
    blocks={'V':('#657882','壳板'),'C':('#af6733','线圈'),'G':('#407e91','普通玻璃'),
            'B':('#977527','取热包层'),'-':('#e4eee9','真空格'),'.':('#f6f7f3','井或外围')}
    image,d=canvas(1380,690,'环堆分层图','每格 1 个方块。三幅图方向相同，下边是面板侧；第 1 层贴地，第 5 层封顶。')
    layers=MAP.read_text().strip().split('\n\n')
    for k,(index,label) in enumerate([(0,'第 1、5 层'),(1,'第 2、4 层'),(2,'第 3 层')]):
        ox,oy=46+455*k,171
        d.text((ox,122),label,font=font(26),fill=INK)
        for row,line in enumerate(layers[index].splitlines()):
            for col,letter in enumerate(line):
                x,y=ox+col*37,oy+row*37
                d.rectangle((x,y,x+35,y+35),fill=blocks[letter][0],outline='#cbd5d4')
                if letter!='.':
                    d.text((x+18,y+17),letter,font=font(18),fill=INK if letter=='-' else 'white',anchor='mm')
        if index==2:
            for col,letter,color in [(2,'冷',BLUE),(4,'台',INK),(6,'热',HOT)]:
                x,y=ox+col*37,oy+9*37
                d.rectangle((x,y,x+35,y+35),fill=color)
                d.text((x+18,y+16),letter,font=font(19),fill='white',anchor='mm')
            x,y=ox+4*37,oy+10*37
            d.rectangle((x,y,x+35,y+35),fill=GAS)
            d.text((x+18,y+16),'氢',font=font(19),fill='white',anchor='mm')
    for k,(letter,(color,label)) in enumerate(blocks.items()):
        x=42+k*220
        d.rectangle((x,608,x+28,636),fill=color,outline='#bac7c6')
        d.text((x+37,606),f'{letter}  {label}',font=font(20),fill=INK)
    image.save(OUT/'ring-layers.png')

def fuel():
    img,d=canvas(1250,710,'燃料车间','箭头表示物料传送。电解机的上下储存器必须贴面；浓缩塔、电解机、整备台分别接 EU。')
    box(d,(48,175,255,235),'蒸馏水罐',BLUE)
    box(d,(315,175,535,235),'重水浓缩塔')
    box(d,(598,175,790,235),'重水罐',BLUE)
    box(d,(875,175,1140,235),'IC2 电解机')
    box(d,(875,300,1140,360),'氘气罐',BLUE)
    box(d,(48,445,255,505),'锂粉＋空棒')
    box(d,(315,445,535,505),'罐装 → 锂棒')
    box(d,(598,445,790,505),'裂变堆 → 氚棒')
    box(d,(875,445,1140,505),'燃料整备台')
    box(d,(875,578,1140,638),'氘氚燃料盒',HOT)
    for a,b in [((256,205),(313,205)),((536,205),(596,205)),((791,205),(873,205)),
                ((1008,236),(1008,298)),((1008,361),(1008,443)),((256,475),(313,475)),
                ((536,475),(596,475)),((791,475),(873,475)),((1008,506),(1008,576))]:
        arrow(d,[a,b],BLUE if a[1] in (205,236,361) else INK)
    d.text((49,275),'塔下方进蒸馏水，上方出重水。',font=font(22),fill=MUTED)
    d.text((49,320),'电解机上方另贴氧罐，可送高炉。',font=font(22),fill=MUTED)
    d.text((49,575),'整备台背贴氘罐，手放或漏斗送入空盒。',font=font(22),fill=MUTED)
    d.text((49,618),'一根氚棒可装 40 盒；首炉先备 8 盒。',font=font(22),fill=MUTED)
    img.save(OUT/'fuel-works.png')

def cooling():
    img,d=canvas(1310,700,'两条回路怎样接','上排搬运反应堆冷却液。下排搬运锅炉用水与蒸汽。两台换热机各装满 10 个热传导器。')
    box(d,(42,172,245,240),'控制台',INK)
    box(d,(365,172,550,240),'右侧热罐',HOT)
    box(d,(683,172,987,240),'流体热交换机 × 2',HOT)
    box(d,(365,292,550,360),'左侧冷罐',BLUE)
    arrow(d,[(246,205),(363,205)],HOT);arrow(d,[(551,205),(681,205)],HOT)
    arrow(d,[(770,241),(770,325),(552,325)],BLUE)
    arrow(d,[(364,325),(143,325),(143,242)],BLUE)
    arrow(d,[(923,241),(923,395),(159,395),(159,465)],HOT)
    d.text((476,358),'换热面贴锅炉，输送 HU',font=font(20),fill=HOT)
    box(d,(42,467,275,531),'蒸汽机')
    box(d,(365,467,588,531),'一级蒸汽动能机')
    box(d,(685,467,909,531),'二级蒸汽动能机')
    box(d,(1033,467,1266,531),'冷凝机',BLUE)
    for start,end in [(276,362),(589,682),(910,1030)]: arrow(d,[(start,499),(end,499)])
    for x in [476,797]:
        arrow(d,[(x,532),(x,569)],INK);d.text((x,588),'动能面 → 动能发电机',font=font(19),fill=INK,anchor='mm')
    arrow(d,[(1148,532),(1148,639),(158,639),(158,533)],BLUE)
    d.text((357,646),'蒸馏水回锅炉，两级动能机里的冷凝水也要送回',font=font(20),fill=BLUE)
    img.save(OUT/'cooling-loop.png')

if __name__=='__main__':
    OUT.mkdir(parents=True,exist_ok=True)
    ring()
    fuel()
    cooling()
