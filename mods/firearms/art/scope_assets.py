"""Analytic circular lens and original reticle, based on the user's GTA UI reference.

No screenshot pixels are used. A square texture keeps the radius identical on both axes.
"""
import math, struct, zlib, binascii

def generate(root):
    size=1024;raw=bytearray()
    def smooth(a,b,v):
        t=max(0,min(1,(v-a)/(b-a)));return t*t*(3-2*t)
    for y in range(size):
        raw.append(0)
        for x in range(size):
            nx=(x+.5-size/2)/(size/2);ny=(y+.5-size/2)/(size/2);r=math.hypot(nx,ny)
            # Clear center, soft dark edge and opaque outer housing.
            alpha=round(255*(.43*smooth(.57,.96,r)+.57*smooth(.96,.995,r)))
            color=(0,0,0,alpha)
            if r<.97:
                if (abs(nx)<.0018 and abs(ny)>.15) or (abs(ny)<.0018 and abs(nx)>.15):color=(13,18,16,205)
                for n in range(2,9):
                    offset=n*.09;length=.013 if n%2 else .022
                    if abs(abs(ny)-offset)<.002 and abs(nx)<length or abs(abs(nx)-offset)<.002 and abs(ny)<length:color=(13,18,16,205)
                # Split green aiming ring leaves the actual impact point unobstructed.
                if .113<r<.125 and abs(nx)>.034:color=(24,164,25,240)
                if r<.0018:color=(227,233,215,220)
            raw.extend(color)
    def chunk(t,d):return struct.pack('>I',len(d))+t+d+struct.pack('>I',binascii.crc32(t+d)&0xffffffff)
    out=root/'assets/firearms/textures/gui/scope_4x.png';out.parent.mkdir(parents=True,exist_ok=True)
    out.write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',size,size,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw))+chunk(b'IEND',b''))
