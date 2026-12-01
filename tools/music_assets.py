#!/usr/bin/env python3
"""Package canonical music artwork; build/check require only Python's standard library."""
import argparse
import json
from pathlib import Path
import struct

ROOT = Path(__file__).resolve().parents[1]
ART = ROOT / 'mods/music/art/records'


def resources():
    result = {}
    expected = {'item/live_ticket.png', 'item/record_standard.png', 'item/record_premium.png', 'item/record_collector.png',
                'block/cabinet_front.png', 'block/cabinet_side.png', 'block/cabinet_top.png', 'block/cabinet_back.png',
                'entity/villager/profession/record_merchant.png'}
    actual = {p.relative_to(ART/'textures').as_posix() for p in (ART/'textures').rglob('*.png')}
    if actual != expected:
        raise ValueError('Music artwork missing or unexpected: '+str(actual ^ expected))
    for name in sorted(expected):
        data = (ART/'textures'/name).read_bytes()
        size = (64,64) if name.startswith('entity/') else (32,32)
        if data[:8] != b'\x89PNG\r\n\x1a\n' or struct.unpack('>II',data[16:24]) != size:
            raise ValueError('Incorrect Minecraft texture size: '+name)
        result['assets/music/textures/'+name] = data
    result['assets/music/textures/entity/villager/profession/record_merchant.png.mcmeta'] = (
        json.dumps({'villager':{'hat':'partial'}},indent=2)+'\n').encode()
    return result


def disc_texture(tier):
    return 'music:item/record_'+('standard' if tier == 1 else 'premium' if tier == 2 else 'collector')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('command',choices=['build','check'])
    args=parser.parse_args()
    import music_catalog
    music_catalog.build(check=args.command=='check')
    print('Music art '+args.command+': 9 custom textures; no vanilla placeholder textures')


if __name__=='__main__':
    main()
