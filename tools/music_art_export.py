#!/usr/bin/env python3
"""Engine-format export only: nearest-neighbour sampling, atlas splitting and UV packing.

Creative source artwork is generated with imagegen; this tool does not draw or recolour it.
Requires ImageMagick, only for re-exporting the archived source PNGs.
"""
import json
from pathlib import Path
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
ART = ROOT / 'mods/music/art/records'


def convert(*args):
    subprocess.run(['magick', *map(str, args[:-1]), '-strip', str(args[-1])], check=True)


def main():
    out = ART / 'textures'
    for folder in ['item', 'block', 'entity/villager/profession']:
        (out/folder).mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix='music-art-export-') as tmp:
        tmp = Path(tmp)
        convert(ART/'source/ticket.png', '-filter', 'point', '-resize', '32x32!', 'PNG32:'+str(out/'item/live_ticket.png'))
        convert(ART/'source/records.png', '-filter', 'point', '-resize', '96x32!', tmp/'records.png')
        for i, name in enumerate(['standard','premium','collector']):
            convert(tmp/'records.png', '-crop', f'32x32+{i*32}+0', '+repage', 'PNG32:'+str(out/f'item/record_{name}.png'))
        convert(ART/'source/cabinet.png', '-filter', 'point', '-resize', '64x64!', tmp/'cabinet.png')
        for name,x,y in [('front',0,0),('side',32,0),('top',0,32),('back',32,32)]:
            convert(tmp/'cabinet.png','-crop',f'32x32+{x}+{y}','+repage','PNG32:'+str(out/f'block/cabinet_{name}.png'))
        convert(ART/'source/merchant.png','-filter','point','-resize','64x64!',tmp/'merchant.png')
        # The generated panel sheet is packed to the actual VillagerModel cube UV rectangles.
        # Only panel interiors are used: no unused canvas pixels can land on a face/nose/legs.
        atlas = tmp/'uv.png'
        convert('-size','64x64','xc:none','PNG32:'+str(atlas))
        for panel in json.loads((ART/'merchant-uv.json').read_text())['panels']:
            x,y,w,h=panel['source'];tx,ty,tw,th=panel['target']
            crop=tmp/'panel.png'
            convert(tmp/'merchant.png','-crop',f'{w}x{h}+{x}+{y}','+repage','-filter','point','-resize',f'{tw}x{th}!',crop)
            convert(atlas,crop,'-geometry',f'+{tx}+{ty}','-compose','Over','-composite','PNG32:'+str(atlas))
        convert(atlas,'PNG32:'+str(out/'entity/villager/profession/record_merchant.png'))
    print('Exported 9 original textures for the Minecraft pixel grid and villager UVs')


if __name__ == '__main__':
    main()
