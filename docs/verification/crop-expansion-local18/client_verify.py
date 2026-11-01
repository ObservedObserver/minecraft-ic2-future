#!/usr/bin/env python3
"""Drive the disposable client verifier against the local candidate server."""
import argparse
import json
from pathlib import Path
import time
from server_roundtrip import CROPS, Rcon


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('client_dir', type=Path)
    parser.add_argument('--player', default='CropVerifier')
    args = parser.parse_args()
    probe = args.client_dir / 'probe'
    rcon = Rcon()
    results = []
    prefix = str(time.time_ns())
    player = args.player

    def run(command):
        response = rcon.send(command)
        results.append({'command': command, 'result': response})
        return response

    def action(name, **fields):
        identifier = prefix + '-' + name
        target = probe / (identifier + '.json')
        request = probe / 'next.json'
        request.write_text(json.dumps({'id': identifier, **fields}))
        request.replace(probe / 'request.json')
        deadline = time.monotonic() + 25
        while not target.exists() and time.monotonic() < deadline:
            time.sleep(.1)
        if not target.exists():
            raise AssertionError('Client did not respond to ' + name)
        result = json.loads(target.read_text())
        results.append({'action': name, 'response': result})
        if not result['ok']:
            raise AssertionError(f'Client interaction failed: {name}: {result}')

    run('tick unfreeze')
    run('time set noon')
    run('weather clear')
    run(f'gamemode survival {player}')
    run('fill -2 63 2 22 63 18 minecraft:stone')
    run('fill 0 62 4 20 62 4 minecraft:stone')
    run('fill 0 63 4 20 63 4 minecraft:farmland[moisture=7]')
    for index, (name, maximum) in enumerate(CROPS):
        run(f'setblock {index} 64 4 ic2:crop_stick[crossing_base=false]')
        run(f'tp {player} {index+.5} 65 6.5 180 50')
        run(f'item replace entity {player} hotbar.0 with minecraft:{name} 2')
        action('plant-'+name, x=index, y=64, z=4,
               expectedBlock=f'ic2:{name}_crop', expectedCount=1, expectedAge=0)
        run(f'execute if block {index} 64 4 ic2:{name}_crop[age=0] '
            f'if data block {index} 64 4 {{cropOwner:"ic2",cropId:"{name}"}} run say verified-{name}')
    # Exercise a flower harvest through the production client interaction controller/network.
    run(f'tp {player} 11.5 65 6.5 180 50')
    run('kill @e[type=minecraft:item]')
    run(f'item replace entity {player} hotbar.0 with minecraft:air')
    for attempt in range(10):
        run('setblock 11 64 4 ic2:golden_dandelion_crop[age=3]')
        run('data merge block 11 64 4 {statGrowth:1b,statGain:31b,statResistance:1b,currentAge:3b}')
        action(f'harvest-golden-dandelion-{attempt}', x=11, y=64, z=4,
               expectedBlock='ic2:golden_dandelion_crop', expectedCount=0, expectedAge=2)
        response = run('execute as @e[type=minecraft:item,x=11,y=64,z=4,distance=..2,nbt={Item:{id:"minecraft:golden_dandelion"}}] run data get entity @s Item.id')
        if 'minecraft:golden_dandelion' in response:
            break
    else:
        raise AssertionError('Actual client harvest did not produce a golden dandelion entity')
    run(f'gamemode creative {player}')
    run(f'tp {player} 9.5 65 16.5 180 8')
    action('screenshot', screenshot=True)
    print(json.dumps({'planting_cases': len(CROPS), 'results': results}, indent=2))


if __name__ == '__main__':
    main()
