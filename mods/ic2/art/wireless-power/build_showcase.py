#!/usr/bin/env python3
"""Optional display scene. Run ONLY in a new isolated creative review world."""
import json
from pathlib import Path

ROOT=Path(__file__).resolve().parents[4]
OUT=ROOT/'mods/ic2/build/wireless-power-art-showcase'
OUT.mkdir(parents=True,exist_ok=True)
(OUT/'pack.mcmeta').write_text(json.dumps({'pack':{'min_format':[121,0],'max_format':[121,0],'description':'Wireless power art-only review scene'}}))
commands=['kill @e[type=minecraft:item_display,tag=wireless_art]',
          'fill -7 200 -3 8 205 8 minecraft:air',
          'fill -7 199 -3 8 199 8 minecraft:smooth_stone',
          'time set noon','weather clear','gamemode creative @s']
for i,tier in enumerate(['copper','gold','composite','lapotron']):
    for z,kind in [(0,'tx_active'),(3,'rx_idle'),(6,'core')]:
        model=f'ic2:wireless_power_{tier}_{kind}'
        nbt='{Tags:["wireless_art"],item:{id:"minecraft:paper",count:1,components:{"minecraft:item_model":"'+model+'"}},item_display:"none",transformation:{translation:[0.5f,0.5f,0.5f],scale:[1f,1f,1f],left_rotation:[0f,1f,0f,0f],right_rotation:[0f,0f,0f,1f]}}'
        commands.append(f'summon minecraft:item_display {-4+i*3} 200 {z} {nbt}')
    commands.append(f'give @s minecraft:paper[minecraft:item_model="ic2:wireless_power_{tier}_tx_active"]')
    commands.append(f'give @s minecraft:paper[minecraft:item_model="ic2:wireless_power_{tier}_core"]')
commands+=['give @s minecraft:paper[minecraft:item_model="ic2:wireless_power_empty"]','gamemode spectator @s','tp @s 1.5 203 -6 0 24']
fn=OUT/'data/wireless_review/function/setup.mcfunction';fn.parent.mkdir(parents=True,exist_ok=True)
fn.write_text('\n'.join(commands)+'\n')
print(OUT)
