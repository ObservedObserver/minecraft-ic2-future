#!/usr/bin/env python3
"""Deterministic, original cuboid and pixel assets for wireless power art review.

Standard library only. Does not edit/crop generated concept art or production assets.
"""
import argparse
import base64
import hashlib
import json
import math
from itertools import product
import re
from pathlib import Path
import struct
import zipfile
import zlib

ROOT = Path(__file__).resolve().parents[1]
ART = ROOT / 'mods/ic2/art/wireless-power'
RES = ART / 'resources'
ASSETS = RES / 'assets/ic2'
PREVIEW = ROOT / 'docs/design/wireless-power-art/preview'
REPORT = ROOT / 'docs/verification/wireless-power-art-v12-family'
PACK = ROOT / 'mods/ic2/build/wireless-power-art-v12-family.zip'
TIERS = [
    {'id': 'copper', 'zh': '铜绕组', 'en': 'Copper', 'colors': ['#713516', '#bd652a', '#ea984c', '#ffd08a']},
    {'id': 'gold', 'zh': '金绕组', 'en': 'Gold', 'colors': ['#73531c', '#c09632', '#ebc45b', '#ffe29a']},
    {'id': 'composite', 'zh': '复合绕组', 'en': 'Composite', 'colors': ['#292e32', '#40484d', '#657079', '#9da6a9']},
    {'id': 'lapotron', 'zh': '兰波顿谐振', 'en': 'Lapotron Resonance', 'colors': ['#132848', '#1c5199', '#4389da', '#a0d9f1']},
]
FACES = ['down', 'up', 'north', 'south', 'west', 'east']
DISPLAY = {
    'gui': {'rotation': [30,225,0], 'translation': [0,0,0], 'scale': [.82,.82,.82]},
    'ground': {'translation': [0,3,0], 'scale': [.5,.5,.5]},
    'fixed': {'rotation': [0,180,0], 'scale': [.8,.8,.8]},
    'firstperson_righthand': {'rotation': [0,45,0], 'scale': [.5,.5,.5]},
    'thirdperson_righthand': {'rotation': [75,45,0], 'translation': [0,2.5,0], 'scale': [.375,.375,.375]},
}


def write_json(p, value):
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(value, ensure_ascii=False, indent=2) + '\n')


def rgb(hexcode):
    return tuple(bytes.fromhex(hexcode[1:])) + (255,)


def pixels(color, size=16):
    return [[rgb(color) for _ in range(size)] for _ in range(size)]


def rect(p, x0, y0, x1, y1, color):
    for y in range(y0, y1):
        for x in range(x0, x1):
            p[y][x] = rgb(color)


def save_texture(name, frames, ticks=4):
    rows = [row for frame in frames for row in frame]
    width, height = len(rows[0]), len(rows)
    def chunk(kind, data):
        return struct.pack('>I',len(data)) + kind + data + struct.pack('>I',zlib.crc32(kind+data)&0xffffffff)
    raw = b''.join(b'\0'+bytes(c for px in row for c in px) for row in rows)
    out = b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR',struct.pack('>IIBBBBB',width,height,8,6,0,0,0))
    out += chunk(b'IDAT',zlib.compress(raw,9)) + chunk(b'IEND',b'')
    path = ASSETS/'textures/block/wireless_power'/f'{name}.png'
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_bytes(out)
    if len(frames)>1:
        write_json(Path(str(path)+'.mcmeta'), {'animation': {'frametime': ticks, 'width': width, 'height': width, 'interpolate': False}})


def tone(color, amount):
    channels=rgb(color)[:3]
    return '#'+''.join(f'{max(0,min(255,int(c+amount))):02x}' for c in channels)


def grain(color, size=64, seed=1, strength=1):
    """Clustered, hand-art-directed pixel patches; no isolated random white dots."""
    out=pixels(color,size)
    def noise(x,y,k):
        n=(x*374761393+y*668265263+k*1442695041)&0xffffffff
        n=((n^(n>>13))*1274126177)&0xffffffff
        return ((n^(n>>16))%21)-10
    for y in range(size):
        for x in range(size):
            # Stepped clusters read as worked metal at game distance.
            n=noise(x//8,y//8,seed)*.7+noise(x//3,y//3,seed+4)*.38
            out[y][x]=rgb(tone(color,n*strength))
    return out


def bevel(p,x0,y0,x1,y1,light,shadow,width=2):
    rect(p,x0,y0,x1,y0+width,light);rect(p,x0,y0,x0+width,y1,light)
    rect(p,x0,y1-width,x1,y1,shadow);rect(p,x1-width,y0,x1,y1,shadow)


def textures():
    for name,color,strength in [('frame','#999b9d',2.7),('dark','#252729',.7),
                                ('insulator','#ccc5a9',.7),('edge','#bdc0c3',.8),
                                ('post','#909295',.9),('cap','#a6a8aa',2.2)]:
        p=grain(color,64,seed=len(name)*7,strength=strength)
        if name in ('frame','post','cap'):
            # Thin long seams and alternating metal strips, not black checkerboard.
            for x in (0,16,48,63):
                for y in range(64):p[y][x]=rgb(tone(color,16 if x in (0,48) else -14))
        if name=='post':
            for y in range(64):
                for x in range(64):
                    v=(x%12)
                    if v<2:p[y][x]=rgb(tone(color,27))
                    elif v>9:p[y][x]=rgb(tone(color,-21))
        save_texture(name,[p])
    save_texture('ceramic_cyan',[grain('#a8d3d6',32,8,.5)])
    side=grain('#949790',64,17,1)
    bevel(side,0,0,64,24,'#cbd0c7','#535b57',2)
    # One recessed louver panel with small secondary vent holes, as in the concept.
    rect(side,39,5,57,22,'#404449')
    bevel(side,39,5,57,22,'#686e73','#c0c2c3',1)
    for y in (7,12,17):
        rect(side,41,y,55,y+3,'#24282c')
        rect(side,41,y+3,55,y+4,'#73787b')
    for x in (20,28):
        for y in (6,12,18):
            rect(side,x,y,x+4,y+3,'#54585c')
            rect(side,x,y+3,x+4,y+4,'#b8babc')
    for x in (5,58):
        rect(side,x,4,x+2,6,'#626b66');rect(side,x,6,x+2,7,'#bac1b6')
    save_texture('side',[side])
    socket=grain('#3b4140',32,2,.7)
    bevel(socket,1,1,31,31,'#adb7b1','#202927',2)
    rect(socket,6,6,26,26,'#222b29');bevel(socket,6,6,26,26,'#151e1b','#718078',2)
    rect(socket,12,12,20,20,'#b77c43');bevel(socket,12,12,20,20,'#e5ab69','#6c482c',1)
    save_texture('socket',[socket])
    for role in ('tx','rx'):
        panel=grain('#343a39',64,7,.45)
        bevel(panel,0,0,64,28,'#1a211f','#6f7972',2)
        # A compact broad arrow resembles the original concept faceplate.
        coords=[(x,y) for x in range(16,36) for y in range(11,17)]
        coords += [(36+d,y) for d in range(7) for y in range(7+d,21-d)]
        for x,y in coords:
            panel[y][x if role=='tx' else 63-x]=rgb('#a6afa8' if y<15 else '#89948e')
        save_texture('panel_'+role,[panel])
    for n,t in enumerate(TIERS):
        # Deliberately coarse 32x8 band face: discrete shadow/midtone/glint
        # clusters, not low-contrast noise or a continuous wood-like stripe.
        palettes=[
            ['#672607','#9c3b09','#ec6b17','#f88723','#ffad48','#ffd280'],
            ['#775016','#aa7815','#d99b13','#efbd2e','#ffdb61','#fff09b'],
            ['#111315','#222528','#303438','#44484c','#62666a','#85898b'],
            ['#061a42','#073780','#0758bf','#087aef','#35a3ff','#8ed6ff'],
        ]
        shade,deep,body,mid,light,glint=palettes[n]
        winding=pixels(body,32)
        # Hard clusters have unequal widths and cross row boundaries.
        bands=[(0,4,mid),(4,8,light),(8,14,body),(14,18,mid),
               (18,23,body),(23,28,deep),(28,32,body)]
        for x0,x1,color in bands:rect(winding,x0,2,x1,6,color)
        rect(winding,0,0,32,1,mid)
        rect(winding,0,1,32,2,light)
        rect(winding,0,6,32,7,deep)
        rect(winding,0,7,32,8,shade)
        rect(winding,4,2,6,5,glint)
        rect(winding,6,3,9,6,mid)
        rect(winding,14,2,19,4,light)
        rect(winding,19,3,22,5,mid)
        rect(winding,26,2,30,4,body)
        rect(winding,0,2,2,6,light)
        rect(winding,30,3,32,7,deep)
        if n==2:
            # Carbon keeps broad facets; avoid speckle on its narrow band.
            rect(winding,4,2,9,5,mid)
            rect(winding,14,3,19,5,body)
        for y in range(10,32):
            for x in range(32):
                winding[y][x]=rgb([body,mid,light,mid][(x//5+y//4)%4])
        save_texture(t['id']+'/winding',[winding])
        badge=grain('#313a37',32,6,.4)
        for i in range(n+1):rect(badge,4+i*6,8,7+i*6,24,t['colors'][2])
        save_texture(t['id']+'/badge',[badge])
        def lamp(color):
            frame=grain('#333b37',32,12,.4)
            bevel(frame,3,2,29,30,'#778079','#19201d',2)
            rect(frame,7,6,25,26,color)
            rect(frame,8,7,11,24,tone(color,25));rect(frame,11,7,23,10,tone(color,15))
            rect(frame,22,11,25,26,tone(color,-30));rect(frame,11,23,22,26,tone(color,-20))
            rect(frame,11,11,20,21,tone(color,49))
            return frame
        save_texture(t['id']+'/lamp_idle',[lamp('#4c5343')])
        lightcolor=['#df8a27','#e3bd32','#ce3230','#3bbacf'][n]
        save_texture(t['id']+'/lamp_active',[lamp(tone(lightcolor,a)) for a in (0,14,25,14)],5)
        crystal=grain('#13304c' if n==3 else '#57272d',32,15,.5)
        bevel(crystal,1,1,31,31,'#9dd5ef' if n==3 else '#ff9b89','#092039' if n==3 else '#5e2025',2)
        color='#1768c5' if n==3 else '#c93639'
        rect(crystal,4,3,28,29,color)
        rect(crystal,5,4,9,24,'#8ddffb' if n==3 else '#ff9b92')
        rect(crystal,9,5,25,8,'#419fee' if n==3 else '#eb6664')
        rect(crystal,23,10,28,29,'#104989' if n==3 else '#8c252e')
        rect(crystal,10,10,19,24,'#207ede' if n==3 else '#e4494b')
        save_texture(t['id']+'/crystal',[crystal])


def box(name, lo, hi, material='frame', overrides=None):
    x,y,z=lo;X,Y,Z=hi
    uv={'up':[x,z,X,Z],'down':[x,16-Z,X,16-z],
        'north':[16-X,16-Y,16-x,16-y],'south':[x,16-Y,X,16-y],
        'west':[z,16-Y,Z,16-y],'east':[16-Z,16-Y,16-z,16-y]}
    faces={f:{'texture':'#'+material,'uv':uv[f]} for f in FACES}
    if material in ('winding','binding'):
        faces['up']['uv']=[0,5,16,16]
        faces['down']['uv']=[0,5,16,16]
        for f in ('north','south','west','east'): faces[f]['uv']=[0,0,16,4]
    if '_shoulder_' in name or '_lower_shoulder_' in name or '_upper_shoulder_' in name:
        strip=[0,0,16,.5] if '_upper_' in name else [0,3.5,16,4]
        for f in ('north','south','west','east'): faces[f]['uv']=strip
    if overrides:faces.update(overrides)
    return {'name':name,'from':lo,'to':hi,'faces':faces}


def ring(name,y,material,height=1.5,outer=4,inner=5):
    return [box(name+'_front',[outer,y,outer],[16-outer,y+height,inner],material),
            box(name+'_back',[outer,y,16-inner],[16-outer,y+height,16-outer],material),
            box(name+'_left',[outer,y,inner],[inner,y+height,16-inner],material),
            box(name+'_right',[16-inner,y,inner],[16-outer,y+height,16-inner],material)]


def base(role='tx'):
    e=[box('foot',[.8,0,.8],[15.2,.6,15.2],'dark'),
       box('chassis',[1,.6,1],[15,5.4,15],'frame',{
           f:{'texture':'#side','uv':[0,0,16,6]} for f in ('west','east')}),
       box('bottom_trim',[.8,.45,.8],[15.2,.9,15.2],'edge'),
       box('deck_rim',[.8,5.4,.8],[15.2,5.9,15.2],'edge'),
       box('deck_inset',[2,5.9,2],[14,6,14],'frame'),
       box('core_socket',[4.5,6,4.5],[11.5,6.15,11.5],'dark'),
       box('left_post',[1.65,5.9,6.3],[3.2,12.65,9.3],'post'),
       box('right_post',[12.8,5.9,6.3],[14.35,12.65,9.3],'post'),
       box('left_post_cap',[1.55,12.65,6.2],[3.3,12.9,9.4],'edge'),
       box('right_post_cap',[12.7,12.65,6.2],[14.45,12.9,9.4],'edge'),
       box('panel_bezel',[3.1,1.1,.7],[12.9,4.8,1],'dark'),
       box('front_panel',[5.3,1.45,.6],[12.5,4.4,.7],'dark',{'north':{'texture':'#panel','uv':[0,0,16,7]}}),
       box('status_lamp',[3.6,1.8,.5],[4.9,4,.7],'dark',{'north':{'texture':'#lamp','uv':[0,0,16,16]}}),
       box('rear_port',[6,1.1,15],[10,4.8,15.5],'dark',{'south':{'texture':'#socket','uv':[0,0,16,16]}})]
    # Framing pieces bring back the thick corner armor visible in the concept.
    for x in (.8,14.5):
        for z in (.8,14.5):e.append(box(f'corner_{x}_{z}',[x,.8,z],[x+.7,5.4,z+.7],'edge'))
    for x in (1.4,13.9):
        e.append(box('front_fastener_'+str(x),[x,4.6,.75],[x+.5,5.05,1],'dark'))
    for part in e:
        for key in ('from','to'):
            if part['name'].startswith(('left_post','right_post')):
                if part[key][1]<6: part[key][1]=5.9
                # Square cross-section rather than deep slabs.
                part[key][2]=7 if key=='from' else 8.75
                if part['name'].startswith('left_post'): part[key][0]=1 if key=='from' else 2.5
                else: part[key][0]=13.5 if key=='from' else 15
            # Compact footprint, retaining the full six-unit chassis height.
            part[key][0]=8+(part[key][0]-8)*(12.8/14.4)
            part[key][2]=8+(part[key][2]-8)*(12.8/14.4)
    return e


def core(t):
    # Thin, wide tape bands around a slender spindle, on a compact thick chassis.
    tier=t['id']
    end_material={'copper':'insulator','lapotron':'ceramic_cyan'}.get(tier,'dark')
    e=[box('bottom_insulator',[5.25,6.15,5.25],[10.75,6.85,10.75],end_material),
       box('ferrite_spindle',[5.05,6.85,5.05],[10.95,13.2,10.95],'dark'),
       box('upper_stem',[5.5,13.2,5.5],[10.5,14.65,10.5],'dark'),
       box('upper_insulator',[5.2,13.2,5.2],[10.8,14.65,10.8],end_material)]
    for i,y in enumerate((7,9.25,11.5)):
        e+=ring(f'winding_{i+1}',y+.1,'winding',1.25,4.6,5.1)
        e+=ring(f'winding_{i+1}_lower_shoulder',y,'winding',.1,4.7,5.1)
        e+=ring(f'winding_{i+1}_upper_shoulder',y+1.35,'winding',.1,4.7,5.1)
        if tier=='composite':
            e+=ring(f'copper_binding_{i}',y+1.49,'binding',.25,4.8,5.1)
    e+=ring('resonator_cap',14.7,'cap',.95,3.6,5.5)
    e+=ring('cap_lower_lip',14.6,'edge',.1,3.7,5.5)
    e+=ring('cap_top_bevel',15.65,'edge',.15,3.7,5.5)
    e.append(box('cap_socket',[5.5,14.55,5.5],[10.5,15,10.5],'dark'))
    e.append(box('tier_badge',[6,6.9,11.35],[10,8.2,11.5],'dark',{'south':{'texture':'#badge','uv':[0,0,16,16]}}))
    if tier=='composite':
        e.append(box('crystal_bezel',[6.3,8.4,4.2],[9.7,12.05,4.6],'dark'))
        e.append(box('energy_crystal',[6.7,8.75,3.95],[9.3,11.7,4.2],'dark',{'north':{'texture':'#crystal','uv':[0,0,16,16]}}))
    if tier=='lapotron':
        e.append(box('lapotron_front_bezel',[9.1,6.95,4.2],[11.25,9.7,4.65],'dark'))
        e.append(box('lapotron_front_crystal',[9.4,7.25,3.95],[10.95,9.4,4.2],'dark',{'north':{'texture':'#crystal','uv':[0,0,16,16]}}))
        e.append(box('lapotron_side_bezel',[4.2,6.95,6.3],[4.65,9.7,8.45],'dark'))
        e.append(box('lapotron_side_crystal',[3.95,7.25,6.6],[4.2,9.4,8.15],'dark',{'west':{'texture':'#crystal','uv':[0,0,16,16]}}))
    return e


def copper_textures():
    """Copper-only face atlases; retain all other tiers as the previous proposal."""
    metal=grain('#989a9c',64,41,2.1)
    for x,y,w,h,c in [(3,3,7,9,'#babbbc'),(13,9,6,12,'#85888b'),(24,2,9,5,'#b3b5b6'),
                       (36,8,7,12,'#797d80'),(45,2,9,9,'#aaadaf'),(55,14,6,10,'#85898c')]:
        rect(metal,x,y,x+w,y+h,c)
    save_texture('copper/housing',[metal])
    edge=grain('#afb1b2',64,13,1.8)
    rect(edge,0,0,64,2,'#d4d4d1');rect(edge,0,2,2,64,'#c6c7c5')
    save_texture('copper/armor',[edge])
    ferrite=grain('#252629',32,32,.9)
    rect(ferrite,1,0,3,32,'#393a3d');rect(ferrite,4,2,13,30,'#292b2e')
    rect(ferrite,14,0,17,32,'#181a1d');rect(ferrite,28,0,32,32,'#15171a')
    for y in (8,22):rect(ferrite,3,y,29,y+2,'#1b1d20')
    save_texture('copper/ferrite',[ferrite])
    ceramic=pixels('#b7ad92',32)
    for x,y,w,h,c in [(0,0,32,3,'#e4dcc4'),(0,3,4,29,'#d1c8ad'),(5,3,11,12,'#d9ceb1'),
                      (17,3,10,7,'#c7bca0'),(5,17,9,10,'#c1b799'),(16,12,12,14,'#cfc3a5'),
                      (26,12,6,20,'#9e947d'),(3,28,23,4,'#a69c84')]:rect(ceramic,x,y,x+w,y+h,c)
    save_texture('copper/ceramic',[ceramic])
    post=grain('#85888c',64,24,1.1)
    rect(post,0,0,16,2,'#bec0c1');rect(post,0,2,2,64,'#c3c4c3')
    rect(post,3,3,6,64,'#a8aaab');rect(post,7,5,12,62,'#777b80')
    rect(post,12,2,16,64,'#65696e');rect(post,4,10,7,31,'#9da0a2')
    rect(post,0,46,16,52,'#575c62');rect(post,0,46,3,52,'#84898d')
    rect(post,4,54,11,63,'#747a7e');rect(post,0,63,16,64,'#454a4f')
    save_texture('copper/post',[post])
    cap=grain('#979a9d',64,83,2.2)
    for x,y,w,h,c in [(0,0,64,2,'#d0d0cb'),(0,2,3,12,'#b8b9b7'),(8,2,8,9,'#9c9e9e'),
                      (19,2,5,11,'#808487'),(30,2,8,5,'#aeb0af'),(44,2,4,12,'#767c80'),
                      (54,2,5,8,'#aaadae'),(0,13,64,3,'#676c70')]:rect(cap,x,y,x+w,y+h,c)
    save_texture('copper/cap',[cap])
    side=grain('#8f9294',64,61,2)
    rect(side,0,0,64,2,'#babdbc');rect(side,0,22,64,24,'#555c60')
    rect(side,41,5,56,21,'#51575b')
    for y in (6,11,16):
        rect(side,42,y,55,y+3,'#252b30');rect(side,42,y+3,55,y+4,'#767b7e')
    for x in (19,28):
        for y in (6,12,18):rect(side,x,y,x+4,y+3,'#555a5f')
    save_texture('copper/side',[side])
    for role in ('tx','rx'):
        panel=grain('#303438',64,66,.8)
        bevel(panel,0,0,64,32,'#15191d','#53595d',2)
        rect(panel,3,3,61,5,'#41474c');rect(panel,59,4,61,29,'#242a2e')
        points=[(x,y) for x in range(15,37) for y in range(13,20)]
        points += [(37+d,y) for d in range(9) for y in range(8+d,25-d)]
        for x,y in points:panel[y][x if role=='tx' else 63-x]=rgb('#a9adae' if y<17 else '#8f9598')
        save_texture('copper/panel_'+role,[panel])
    # sRGB approximation of the reference, reviewed at matched close-up scale.
    # Large clusters only; the 64px atlas gives the single glint a narrow edge.
    patches=[[(3,3,13,4,'#f45400'),(16,5,9,5,'#ff7100'),(26,2,6,5,'#ff7b00'),
              (34,4,12,4,'#f55800'),(46,3,15,6,'#f45100'),(5,9,12,5,'#ff7100'),
              (21,10,18,5,'#ff5900'),(42,10,9,5,'#ff7100'),(53,10,9,4,'#f34e00')],
             [(3,3,12,5,'#f55300'),(17,2,12,4,'#ff7400'),(30,4,8,6,'#ff7100'),
              (40,2,14,5,'#f65300'),(55,6,7,7,'#ff7100'),(7,9,16,6,'#ff6e00'),
              (25,11,14,4,'#f54e00'),(42,9,10,5,'#ff7600')],
             [(3,3,15,4,'#ff7100'),(19,5,9,5,'#f45300'),(30,2,7,5,'#ff7600'),
              (39,4,13,5,'#f85500'),(54,3,8,5,'#ff7100'),(5,10,13,5,'#f95600'),
              (21,11,18,4,'#ff7100'),(43,10,17,5,'#ff5900')]]
    for i in range(3):
        face=pixels('#ff6500',64)
        rect(face,0,2,64,4,'#e95100')
        for x,y,w,h,c in patches[i]:rect(face,x,y,x+w,y+h,c)
        rect(face,0,0,64,1,'#ffac33')
        rect(face,0,1,64,2,'#ff8b15')
        rect(face,0,15,64,16,'#cf3900')
        for y in range(16):
            for x in range(64):
                r,g,b=face[y][x][:3]
                # Final side balance checked against the reference in the same
                # browser capture, including the renderer's face lighting.
                side_r,side_g=(.65,.49) if 2<=y<6 else (.78,.60)
                face[y+16][x]=rgb('#%02x%02x%02x'%(int(r*side_r),int(g*side_g),int(b*.35)))
                face[y+32][x]=rgb('#%02x%02x%02x'%(int(r*.74),int(g*.59),int(b*.5)))
        save_texture(f'copper/band_{i+1}',[face])
        variant_band_textures(i,face)
    # Constant top tone also prevents a painted seam where cuboid tiles meet.
    save_texture('copper/band_top',[pixels('#d33e00',32)])


def variant_band_textures(index,copper):
    # Reuse the approved large pixel clusters, with material-specific palettes.
    palettes={
        'gold':('#b77a0d','#eab51b','#ffe787','#be8a10'),
        'composite':('#262a2d','#3b4044','#73797e','#303538'),
        'lapotron':('#06378b','#075ee5','#54c5ff','#0849aa'),
    }
    for tier,(low,base,high,top) in palettes.items():
        atlas=pixels(base,64)
        for y in range(16):
            for x in range(64):
                r,g,b=copper[y][x][:3]
                value=(g-101)/71+(r-255)/255
                a,bcol=(rgb(base),rgb(high)) if value>=0 else (rgb(base),rgb(low))
                weight=min(1,abs(value))
                color=tuple(round(a[k]+(bcol[k]-a[k])*weight) for k in range(3))
                if tier=='composite' and y in (0,1,15):
                    color=rgb('#cf804b' if y<2 else '#9c4e2b')[:3]
                atlas[y][x]=color+(255,)
                shadow=.72 if 2<=y<6 else .84
                atlas[y+16][x]=tuple(round(c*shadow) for c in color)+(255,)
                atlas[y+32][x]=tuple(round(c*.76) for c in color)+(255,)
        save_texture(f'{tier}/band_{index+1}',[atlas])
        if index==0:save_texture(tier+'/band_top',[pixels(top,32)])


def family_core(t):
    parts=copper_core()
    if t['id']=='copper':return parts
    for part in parts:part['name']=part['name'].replace('copper_tape',t['id']+'_tape')
    if t['id']=='composite':
        parts.append(box('energy_module_mount',[6.75,9.1,4.45],[9.25,11.65,4.95],'dark'))
        parts.append(box('energy_module_red',[7.15,9.5,4.25],[8.85,11.3,4.46],'crystal',
                         {'north':{'texture':'#crystal','uv':[0,0,16,16]}}))
    elif t['id']=='lapotron':
        parts.append(box('resonator_front_mount',[9.75,7.0,4.35],[11.1,9.4,4.95],'dark'))
        parts.append(box('resonator_front_blue',[9.97,7.3,4.15],[10.88,9.13,4.36],'crystal',
                         {'north':{'texture':'#crystal','uv':[0,0,16,16]}}))
        parts.append(box('resonator_side_mount',[4.35,7.0,8.55],[4.95,9.4,10.05],'dark'))
        parts.append(box('resonator_side_blue',[4.15,7.3,8.78],[4.36,9.13,9.82],'crystal',
                         {'west':{'texture':'#crystal','uv':[0,0,16,16]}}))
    return parts


def copper_base(role='tx'):
    # A recessed grey plinth; a black foot read as a heavy outline under the base.
    e=[box('foot',[1.75,0,1.75],[14.25,.45,14.25],'frame'),
       box('chassis',[1.8,.45,1.8],[14.2,5.6,14.2],'frame',
           {f:{'texture':'#side','uv':[0,0,16,6]} for f in ('west','east')}),
       box('bottom_trim',[1.6,.35,1.6],[14.4,.75,14.4],'edge'),
       box('socket_floor',[4.4,5.6,4.4],[11.6,5.65,11.6],'dark')]
    e+=ring('deck_rim',5.6,'edge',.4,1.6,4.4)
    e+=ring('socket_recess',5.65,'dark',.18,4.4,4.8)
    for x in (1.6,12.95):
        e.append(box(f'front_armor_{x}',[x,.7,1.55],[x+1.45,5.6,1.8],'frame'))
        e.append(box(f'front_bolt_{x}',[x+.45,4.45,1.5],[x+.95,5.0,1.55],'dark'))
    e.append(box('front_header',[3.05,4.5,1.55],[12.95,5.6,1.8],'edge'))
    e.append(box('panel_bezel',[3.65,1.0,1.5],[12.35,4.5,1.8],'dark'))
    e.append(box('arrow_panel',[5.65,1.2,1.45],[12.1,4.25,1.5],'dark',{'north':{'texture':'#panel','uv':[0,0,16,8]}}))
    e.append(box('lamp_panel',[3.9,1.2,1.45],[5.55,4.25,1.5],'dark'))
    e.append(box('status_lamp',[4.05,1.8,1.4],[5.4,3.75,1.45],'dark',{'north':{'texture':'#lamp','uv':[0,0,16,16]}}))
    e.append(box('rear_port',[6,1.2,14.2],[10,4.5,14.6],'dark',{'south':{'texture':'#socket','uv':[0,0,16,16]}}))
    for label,x,z in [('left',1.8,8.3),('right',12.55,4.5)]:
        e.append(box(label+'_post',[x,6,z],[x+1.65,13.3,z+1.65],'post',
            {f:{'texture':'#post','uv':[0,0,4,16]} for f in ('north','south','west','east')}))
        # Solid posts with a flat lighter top; the concept shows no tube opening.
        e.append(box(label+'_post_top',[x,13.3,z],[x+1.65,13.45,z+1.65],'edge'))
    for part in e:
        for key in ('from','to'):
            y=part[key][1]
            part[key][1]=y*6.5/6 if y<=6 else y+.15
    return e


def copper_core():
    # The reference shows a dark exposed center at each end, held between two
    # ceramic cheeks. Do not enclose that magnetic core in a white sleeve.
    # Ceramic clamps sit on all four corners, so every visible face reads
    # cream / recessed black core / cream as in the copper close-up.
    e=[box('magnetic_spindle',[5.75,6.05,5.75],[10.25,14.55,10.25],'dark')]
    for end,y,Y in [('lower',6.05,6.6),('upper',13.65,14.55)]:
        for xs,x,X in [('w',5.3,6.8),('e',9.2,10.7)]:
            for zs,z,Z in [('n',5.3,6.8),('s',9.2,10.7)]:
                e.append(box(f'{end}_{zs}{xs}_ceramic',[x,y,z],[X,Y,Z],'insulator',
                    {f:{'texture':'#insulator','uv':[0,0,16,16]} for f in FACES}))
    # Recess the magnetic neck so each copper turn wraps a visibly smaller core.
    e.append(box('winding_former',[5.55,6.6,5.55],[10.45,13.65,10.45],'dark'))

    def octagonal_layer(name,y,h,lo,hi,c,front,side,corner,top):
        # Cross and corner diamonds expose only the outside of the octagon.
        def part(label,a,b,faces,rotation=None):
            item={'name':name+'_'+label,'from':a,'to':b,'faces':{**top,**faces}}
            if rotation:item['rotation']=rotation
            e.append(item)
        part('center',[lo+c,y,lo],[hi-c,y+h,hi],{'north':front,'south':front})
        part('west',[lo,y,lo+c],[lo+c,y+h,hi-c],{'west':side})
        part('east',[hi-c,y,lo+c],[hi,y+h,hi-c],{'east':side})
        r=c/(2**.5)
        for label,x,z,face in [('nw',lo+c,lo+c,'north'),('ne',hi-c,lo+c,'east'),
                               ('se',hi-c,hi-c,'south'),('sw',lo+c,hi-c,'west')]:
            part(label,[x-r,y,z-r],[x+r,y+h,z+r],{face:corner},
                 {'origin':[x,y,z],'axis':'y','angle':45,'rescale':False})

    for i,y in enumerate((6.65,9.15,11.65)):
        top={f:{'texture':'#band_top','uv':[0,0,16,16]} for f in ('up','down')}
        # Narrower turns leave more exposed magnetic neck between them.
        for label,dy,h,inset,v0,v1 in [('lower_return',0,.15,.10,3.5,4),
                                      ('body',.15,1.40,0,0,4)]:
            front={'texture':f'#band_{i+1}','uv':[0,v0,16,v1]}
            side={'texture':f'#band_{i+1}','uv':[0,4+v0,16,4+v1]}
            corner={'texture':f'#band_{i+1}','uv':[8,8+v0,8.25,8+v1]}
            octagonal_layer(f'copper_tape_{i}_{label}',y+dy,h,4.85+inset,11.15-inset,
                            .38,front,side,corner,top)
        # The top rises towards the core. Four real 22.5-degree planes cover
        # the straight edges; tiny inset octagons close the diagonal corners,
        # which cannot use compound rotations in native block model elements.
        run=.5
        rise=run*math.tan(math.pi/8)/.947
        crest=y+1.55
        slopeface={'texture':'#band_top','uv':[0,0,16,16]}
        for k in range(1,17):
            inset=run*k/16
            cut=.38-inset*(2-math.sqrt(2))
            octagonal_layer(f'copper_tape_{i}_slope_fill_{k}',crest+rise*(k-1)/16,
                            rise/16,4.85+inset,11.15-inset,cut,
                            slopeface,slopeface,slopeface,top)
        inner_cut=.38-run*(2-math.sqrt(2))
        start=4.85+run+inner_cut
        end=16-start
        length=run/math.cos(math.pi/8)
        for label,lo,hi,origin,axis,angle in [
            ('north',[start,crest-.01,4.85],[end,crest,4.85+length],[8,crest,4.85],'x',-22.5),
            ('south',[start,crest-.01,11.15-length],[end,crest,11.15],[8,crest,11.15],'x',22.5),
            ('west',[4.85,crest-.01,start],[4.85+length,crest,end],[4.85,crest,8],'z',22.5),
            ('east',[11.15-length,crest-.01,start],[11.15,crest,end],[11.15,crest,8],'z',-22.5)]:
            e.append({'name':f'copper_tape_{i}_incline_{label}','from':lo,'to':hi,
                      'faces':{'up':slopeface},
                      'rotation':{'origin':origin,'axis':axis,'angle':angle,'rescale':False}})
        # A darker seating collar sits inside each turn; the neck between the
        # collars is narrower again, producing a nested copper / ferrite profile.
        dark={'texture':'#dark','uv':[0,5,16,7]}
        darktop={f:{'texture':'#dark','uv':[8,8,8,8]} for f in ('up','down')}
        octagonal_layer(f'ferrite_seat_{i}',y-.16,.34,5.35,10.65,.25,
                        dark,dark,dark,darktop)
    for part in ring('resonator_cap',14.55,'cap',1.15,3.6,5.75):
        for f in ('north','south','west','east'):part['faces'][f]={'texture':'#cap','uv':[0,0,16,4]}
        e.append(part)
    e+=ring('cap_inner_rim',15.65,'dark',.1,5.6,5.85)
    e.append(box('cap_socket',[5.75,14.5,5.75],[10.25,15.05,10.25],'dark'))
    # Reduce the complete cap footprint by 10%, including its recessed opening.
    for part in e:
        if part['name'].startswith(('resonator_cap','cap_inner_rim','cap_socket')):
            for key in ('from','to'):
                for axis in (0,2):part[key][axis]=8+(part[key][axis]-8)*.9
    # Badge fills the rear recess between the lower clamps instead of floating.
    e.append(box('tier_badge',[6.8,6.15,10.25],[9.2,6.75,10.75],'dark',{'south':{'texture':'#badge','uv':[0,0,16,16]}}))
    for part in e:
        for key in ('from','to'):part[key][1]=6.55+(part[key][1]-6.05)*.947
        if 'rotation' in part:part['rotation']['origin'][1]=6.55+(part['rotation']['origin'][1]-6.05)*.947
    return e


def model(elements,t=TIERS[0],role='tx',active=False):
    names=['frame','dark','insulator','side','socket','edge','post','cap','ceramic_cyan']
    tex={n:'ic2:block/wireless_power/'+n for n in names}
    tex.update({n:'ic2:block/wireless_power/'+t['id']+'/'+n for n in ['winding','badge','crystal']})
    tex.update(panel='ic2:block/wireless_power/panel_'+role,
               lamp='ic2:block/wireless_power/'+t['id']+'/lamp_'+('active' if active else 'idle'),
               binding='ic2:block/wireless_power/copper/winding',particle=tex['frame'])
    if t['id']=='copper':
        for key,path in {'frame':'housing','edge':'armor','dark':'ferrite','insulator':'ceramic','post':'post','cap':'cap','side':'side','panel':'panel_'+role}.items():
            tex[key]='ic2:block/wireless_power/copper/'+path
        for key in ('band_1','band_2','band_3','band_top'):tex[key]='ic2:block/wireless_power/copper/'+key
        tex['particle']=tex['frame']
    else:
        # All grades share the approved chassis, ferrite and cap materials.
        for key,path in {'frame':'housing','edge':'armor','dark':'ferrite','post':'post','cap':'cap','side':'side','panel':'panel_'+role}.items():
            tex[key]='ic2:block/wireless_power/copper/'+path
        for key in ('band_1','band_2','band_3','band_top'):
            tex[key]='ic2:block/wireless_power/'+t['id']+'/'+key
        tex['insulator']=tex['ceramic_cyan'] if t['id']=='lapotron' else tex['dark']
        tex['particle']=tex['frame']
    return {'parent':'minecraft:block/block','ambientocclusion':True,'textures':tex,'elements':elements,'display':DISPLAY}


def build():
    textures(); copper_textures(); models={}; items=[];zh={};en={}
    models['empty']=model(copper_base())
    for t in TIERS:
        models[t['id']+'/core']=model(family_core(t),t)
        for role in ('tx','rx'):
            for state in ('idle','active'):
                models[f'{t["id"]}/{role}_{state}']=model(copper_base(role)+family_core(t),t,role,state=='active')
    for key,m in models.items():
        write_json(ASSETS/'models/block/wireless_power'/f'{key}.json',m)
        ident='wireless_power_'+key.replace('/','_')
        ref='ic2:block/wireless_power/'+key
        write_json(ASSETS/'items'/f'{ident}.json',{'model':{'type':'minecraft:model','model':ref}})
        items.append({'id':'ic2:'+ident,'model':ref,'key':key})
        if key=='empty':zname,ename='远程输电机座','Remote Power Chassis'
        else:
            tier,kind=key.split('/');t=next(t for t in TIERS if t['id']==tier)
            zname=t['zh']+('内核' if kind=='core' else '输电线圈 · '+('发送' if kind.startswith('tx') else '接收')+' · '+('工作' if kind.endswith('active') else '停机'))
            ename=t['en']+(' Core' if kind=='core' else ' Remote Power Coil '+kind)
        zh['item.ic2.'+ident]=zname;en['item.ic2.'+ident]=ename
    write_json(ASSETS/'lang/zh_cn.json',zh);write_json(ASSETS/'lang/en_us.json',en)
    # Separate art staging namespace paths: ready for a future core/mode/active/facing block.
    variants={}
    for core_id in ['none']+[t['id'] for t in TIERS]:
        for role in ('tx','rx'):
            for active in (False,True):
                for i,facing in enumerate(('north','east','south','west')):
                    key='empty' if core_id=='none' else f'{core_id}/{role}_'+('active' if active else 'idle')
                    variants[f'active={str(active).lower()},core={core_id},facing={facing},mode={role}']={'model':'ic2:block/wireless_power/'+key,'y':i*90}
    write_json(ASSETS/'blockstates/wireless_power_coil.json',{'variants':variants})
    write_json(RES/'pack.mcmeta',{'pack':{'min_format':[97,1],'max_format':[97,1],'description':'IC2 wireless power art v12 family - model review only'}})
    PACK.parent.mkdir(parents=True,exist_ok=True)
    with zipfile.ZipFile(PACK,'w',zipfile.ZIP_DEFLATED) as archive:
        for p in sorted(RES.rglob('*')):
            if p.is_file():
                info=zipfile.ZipInfo(p.relative_to(RES).as_posix(),(2026,10,31,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED
                archive.writestr(info,p.read_bytes())
    texdata={}
    for p in sorted((ASSETS/'textures').rglob('*.png')):
        meta=Path(str(p)+'.mcmeta')
        ref='ic2:'+p.relative_to(ASSETS/'textures').with_suffix('').as_posix()
        texdata[ref]={'url':'data:image/png;base64,'+base64.b64encode(p.read_bytes()).decode(),'animation':json.loads(meta.read_text())['animation'] if meta.exists() else None}
    PREVIEW.mkdir(parents=True,exist_ok=True)
    payload={'tiers':TIERS,'models':models,'textures':texdata,'items':items}
    (PREVIEW/'assets.js').write_text('window.WIRELESS_ASSETS = '+json.dumps(payload,ensure_ascii=False,separators=(',',':'))+';\n')
    # The embedded browser may retain a fresh script across page reloads.
    # Content hashes keep the camera and resources on the same revision.
    html_path=PREVIEW/'index.html'
    html=html_path.read_text()
    for script in ('assets.js','viewer.js'):
        digest=hashlib.sha256((PREVIEW/script).read_bytes()).hexdigest()[:12]
        html=re.sub(r'src="'+re.escape(script)+r'(?:\?v=[^" ]*)?"',f'src="{script}?v={digest}"',html)
    html_path.write_text(html)
    write_json(ART/'manifest.json',{'revision':'art-v12-family','gameplay_implemented':False,'items':items,'models':len(models),'textures':len(texdata),'resource_pack':str(PACK.relative_to(ROOT)),'resource_pack_sha256':hashlib.sha256(PACK.read_bytes()).hexdigest()})
    print(f'Built {len(models)} models, {len(texdata)} textures, {len(items)} item definitions')


def check():
    models=list((ASSETS/'models').rglob('*.json'));pngs=list((ASSETS/'textures').rglob('*.png'))
    assert len(models)==21 and len(pngs)==56
    faces=0
    for p in models:
        m=json.loads(p.read_text());names=set()
        for ref in m['textures'].values():assert (ASSETS/'textures'/(ref.split(':')[1]+'.png')).is_file(),(p,ref)
        for e in m['elements']:
            assert e['name'] not in names,(p,e['name'])
            names.add(e['name'])
            assert all(0<=a<b<=16 for a,b in zip(e['from'],e['to'])),(p,e['name'])
            if 'rotation' in e:
                rotation=e['rotation'];axis=rotation['axis'];angle=rotation['angle']
                assert axis in ('x','y','z') and angle in (-45,-22.5,0,22.5,45)
                assert not rotation.get('rescale',False), 'Bounds check requires unscaled rotations'
                origin=rotation['origin'];i,j={'x':(1,2),'y':(2,0),'z':(0,1)}[axis]
                c,s=math.cos(math.radians(angle)),math.sin(math.radians(angle))
                for point in product(*zip(e['from'],e['to'])):
                    point=[v-o for v,o in zip(point,origin)];u,v=point[i],point[j]
                    point[i],point[j]=u*c-v*s,u*s+v*c
                    assert all(-1e-8<=v+o<=16+1e-8 for v,o in zip(point,origin)),(p,e['name'])
            for f,d in e['faces'].items():
                assert f in FACES and d['texture'][1:] in m['textures'],p
                assert len(d['uv'])==4 and all(0<=v<=16 for v in d['uv']),p
                faces+=1
    animated=0
    for p in pngs:
        data=p.read_bytes();assert data[:8]==b'\x89PNG\r\n\x1a\n'
        w,h=struct.unpack('>II',data[16:24]);assert w in (16,32,64) and h in (w,4*w)
        # Check complete PNG chunks, CRCs and decompressed RGBA byte count.
        pos=8;compressed=b''
        while pos<len(data):
            n=struct.unpack('>I',data[pos:pos+4])[0];kind=data[pos+4:pos+8];body=data[pos+8:pos+8+n]
            assert zlib.crc32(kind+body)&0xffffffff==struct.unpack('>I',data[pos+8+n:pos+12+n])[0]
            if kind==b'IDAT':compressed+=body
            pos+=12+n
        assert len(zlib.decompress(compressed))==h*(1+w*4)
        meta=Path(str(p)+'.mcmeta');assert meta.exists()==(h>w)
        if meta.exists():
            a=json.loads(meta.read_text())['animation'];assert a['width']==w and a['height']==w and a['frametime']>0
            animated+=1
    variants=json.loads((ASSETS/'blockstates/wireless_power_coil.json').read_text())['variants']
    assert len(variants)==80
    for v in variants.values():assert (ASSETS/'models'/(v['model'].split(':')[1]+'.json')).exists()
    for item in (ASSETS/'items').glob('*.json'):
        ref=json.loads(item.read_text())['model']['model'];assert (ASSETS/'models'/(ref.split(':')[1]+'.json')).is_file()
    for language in ['en_us','zh_cn']:
        labels=json.loads((ASSETS/'lang'/f'{language}.json').read_text())
        for item in (ASSETS/'items').glob('*.json'):assert 'item.ic2.'+item.stem in labels
    # Verify preview geometry and image bytes match delivered resources, not stale substitutes.
    payload=json.loads((PREVIEW/'assets.js').read_text().removeprefix('window.WIRELESS_ASSETS = ').rstrip(';\n'))
    for key,m in payload['models'].items():assert m==json.loads((ASSETS/'models/block/wireless_power'/f'{key}.json').read_text())
    for ref,t in payload['textures'].items():assert base64.b64decode(t['url'].split(',')[1])==(ASSETS/'textures'/(ref.split(':')[1]+'.png')).read_bytes()
    manifest=json.loads((ART/'manifest.json').read_text());assert hashlib.sha256(PACK.read_bytes()).hexdigest()==manifest['resource_pack_sha256']
    with zipfile.ZipFile(PACK) as archive:
        assert archive.testzip() is None
        for path in RES.rglob('*'):
            if path.is_file():assert archive.read(path.relative_to(RES).as_posix())==path.read_bytes()
        assert not any(n.startswith('assets/minecraft/') for n in archive.namelist())
    report={'status':'passed','models':len(models),'textures':len(pngs),'animated_textures':animated,'model_faces':faces,'state_variants':len(variants),'bounds':'All elements inside 0..16 on all axes','preview_matches_resources':True,'resource_pack_sha256':manifest['resource_pack_sha256'],'scope':'Static assets, not in-game validation'}
    write_json(REPORT/'static-check.json',report);print(json.dumps(report,ensure_ascii=False))


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__);parser.add_argument('command',choices=['build','check'])
    (build if parser.parse_args().command=='build' else check)()
