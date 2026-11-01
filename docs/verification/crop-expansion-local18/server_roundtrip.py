#!/usr/bin/env python3
"""Exercise a disposable candidate-JAR server over localhost RCON.

Pass setup, verify or stop; use CROP_RCON_PASSWORD and optionally CROP_RCON_PORT.
This script intentionally has its own expected list, independent of crop registration code.
"""
import argparse
import json
import os
import socket
import struct

CROPS = [
    ('poplar_sapling', 4), ('mangrove_propagule', 4), ('azalea', 4),
    ('flowering_azalea', 4), ('bamboo', 3), ('sweet_berries', 3), ('glow_berries', 3),
    ('crimson_fungus', 4), ('warped_fungus', 4), ('open_eyeblossom', 3),
    ('closed_eyeblossom', 3), ('golden_dandelion', 3), ('sunflower', 3), ('lilac', 3),
    ('peony', 3), ('rose_bush', 3), ('pink_petals', 3), ('wildflowers', 3),
    ('cactus_flower', 3),
]


class Rcon:
    def __init__(self):
        self.socket = socket.create_connection(('127.0.0.1', int(os.environ.get('CROP_RCON_PORT', 25595))), 10)
        self.socket.settimeout(10)
        self.send(os.environ['CROP_RCON_PASSWORD'], 3)

    def read(self, size):
        data = b''
        while len(data) < size:
            chunk = self.socket.recv(size-len(data))
            if not chunk:
                raise EOFError('RCON closed')
            data += chunk
        return data

    def send(self, command, kind=2):
        payload = struct.pack('<ii', 18, kind) + command.encode() + b'\0\0'
        self.socket.sendall(struct.pack('<i', len(payload)) + payload)
        length, = struct.unpack('<i', self.read(4))
        response = self.read(length)
        request_id, = struct.unpack('<i', response[:4])
        if request_id != 18:
            raise RuntimeError('RCON authentication or request failed')
        return response[8:-2].decode()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('mode', choices=['setup', 'verify', 'stop'])
    args = parser.parse_args()
    rcon = Rcon()
    results = []

    def run(command):
        result = rcon.send(command)
        results.append({'command': command, 'result': result})
        return result

    if args.mode == 'stop':
        run('save-all flush')
        try:
            run('stop')
        except EOFError:
            pass
    else:
        run('tick freeze')
        run('forceload add 0 0 31 15')
        if args.mode == 'setup':
            run('fill 0 62 0 20 62 1 minecraft:stone')
            run('fill 0 63 0 20 63 1 minecraft:farmland[moisture=7]')
            run('setblock 0 65 3 minecraft:barrel')
            for index, (name, age) in enumerate(CROPS):
                run(f'setblock {index} 64 0 ic2:{name}_crop[age={age}]')
                run(f'data merge block {index} 64 0 '
                    f'{{cropOwner:"ic2",cropId:"{name}",currentAge:{age}b,'
                    'statGrowth:7b,statGain:11b,statResistance:13b,scanLevel:4b}')
                run(f'item replace block 0 65 3 container.{index} with '
                    f'ic2:crop_seed_bag[minecraft:custom_data={{owner:"ic2",id:"{name}",'
                    'growth:7b,gain:11b,resistance:13b,scan:4b}]')
            run('save-all flush')
        for index, (name, age) in enumerate(CROPS):
            result = run(f'execute if block {index} 64 0 ic2:{name}_crop[age={age}] '
                         f'if data block {index} 64 0 {{cropOwner:"ic2",cropId:"{name}",'
                         f'currentAge:{age}b,statGrowth:7b,statGain:11b,statResistance:13b}} '
                         'run data get block 0 65 3 Items[' + str(index) + '].components."minecraft:custom_data"')
            if name not in result or '7b' not in result or '11b' not in result or '13b' not in result:
                raise AssertionError(f'Persisted crop or seed bag failed: {name}: {result}')
    print(json.dumps({'phase': args.mode, 'crop_count': len(CROPS), 'results': results}, indent=2))


if __name__ == '__main__':
    main()
