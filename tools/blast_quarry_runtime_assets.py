#!/usr/bin/env python3
"""Export approved quarry cuboids unchanged to block/item models; no art regeneration."""
import argparse,json
from pathlib import Path
R=Path(__file__).resolve().parents[1];ART=R/'mods/infrastructure/art/blast-quarry';RES=R/'mods/infrastructure/src/main/resources';NS='ic2_infrastructure'
def jb(x):return (json.dumps(x,ensure_ascii=False,indent=2)+'\n').encode()
def outputs():
 geo=json.loads((ART/'geometry.json').read_text());out={RES/f'assets/{NS}/textures/block/quarry.png':(ART/'quarry.png').read_bytes()};transforms={}
 def model(group,scale=1,mid=(0,0,0),shift=(8,0,8)):
  return {'textures':{'all':f'{NS}:block/quarry','particle':f'{NS}:block/quarry'},'elements':[{'from':[round((c['from'][i]-mid[i])*scale+shift[i],5) for i in range(3)],'to':[round((c['to'][i]-mid[i])*scale+shift[i],5) for i in range(3)],'faces':{f:{'uv':[v/64 for v in face['uv']],'texture':'#all'} for f,face in c['faces'].items()}} for c in geo['cubes'] if c['group']==group]}
 for g in geo['parts']:
  cubes=[c for c in geo['cubes'] if c['group']==g];lo=[min(c['from'][i] for c in cubes) for i in range(3)];hi=[max(c['to'][i] for c in cubes) for i in range(3)];mid=[(a+b)/2 for a,b in zip(lo,hi)];s=14/max(b-a for a,b in zip(lo,hi));transforms[g]=[s,*[m/16 for m in mid]]
  out[RES/f'assets/{NS}/models/item/quarry_{g}.json']=jb(model(g,s,mid,(8,8,8)))
  out[RES/f'assets/{NS}/items/quarry_visual_{g}.json']=jb({'model':{'type':'minecraft:model','model':f'{NS}:item/quarry_{g}'}})
 names={'blast_miner':('miner','爆破矿机','Blast Miner'),'quarry_controller':('controller','爆破轨道控制端','Quarry Controller'),'quarry_rail':('rail','爆破主轨','Quarry Rail'),'quarry_beam':('beam','爆破横梁段','Quarry Beam')}
 for name,(g,zh,en) in names.items():
  m=model(g);m['display']={'gui':{'rotation':[25,225,0],'scale':[.75,.75,.75]},'ground':{'scale':[.3,.3,.3],'translation':[0,3,0]}}
  out[RES/f'assets/{NS}/models/block/{name}.json']=jb(m)
  variants={f'facing={d}':{'model':f'{NS}:block/{name}','y':a} for d,a in [('north',0),('east',90),('south',180),('west',270)]} if name in ['blast_miner','quarry_controller'] else {'axis=x':{'model':f'{NS}:block/{name}','y':0 if g=='rail' else 90},'axis=z':{'model':f'{NS}:block/{name}','y':90 if g=='rail' else 0}}
  out[RES/f'assets/{NS}/blockstates/{name}.json']=jb({'variants':variants})
  out[RES/f'assets/{NS}/items/{name}.json']=jb({'model':{'type':'minecraft:model','model':f'{NS}:block/{name}'}})
  out[RES/f'data/{NS}/loot_table/blocks/{name}.json']=jb({'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':f'{NS}:{name}'}]}]})
 recipes={
 'blast_miner':(['ITI','CMC','IPI'],{'I':'minecraft:iron_ingot','T':'minecraft:tnt','C':'ic2:circuit','M':'ic2:machine','P':'minecraft:iron_pickaxe'},1),
 'quarry_controller':(['ICI','RMR','IHI'],{'I':'minecraft:iron_ingot','C':'ic2:circuit','R':f'{NS}:quarry_rail','M':'ic2:machine','H':'minecraft:chest'},1),
 'quarry_rail':(['III','CRC','III'],{'I':'minecraft:iron_ingot','C':'minecraft:copper_ingot','R':'minecraft:redstone'},8),
 'quarry_beam':(['III','CRC'],{'I':'minecraft:iron_ingot','C':'minecraft:copper_ingot','R':'minecraft:redstone'},6)}
 for name,(pattern,key,count) in recipes.items():out[RES/f'data/{NS}/recipe/{name}.json']=jb({'type':'minecraft:crafting_shaped','category':'equipment','pattern':pattern,'key':key,'result':{'id':f'{NS}:{name}','count':count}})
 text={'energy':('%s EU | 余量 %s 格','%s EU | %s blocks'), 'assembly_help':('在控制端旁铺一直列主轨，再从第一格主轨垂直拐出一列横梁。L 形可朝任意一侧。沿轨端续铺会自动对齐；潜行可手选方向。两边各 3–32 格，装入爆破矿机后点组装。', 'Lay a straight main rail beside the controller, then turn from its first block to lay a perpendicular beam. The L can face any way. Track ends align automatically; sneak to choose the axis yourself. Build 3–32 blocks on each side, insert a Blast Miner and assemble.'), 'start':('开始','Start'),'stop':('暂停','Pause'),'assemble':('组装轨道','Assemble'),'battery':('电池','Cell'),'water':('吸水','Water'),'cooling':('冷凝','Cool'),'core':('安装矿机','Miner'),'depth':('Y %s → %s','Y %s → %s')}
 text.update({'tab.work': ('开采与库存', 'Mining'), 'tab.output': ('出货与废料', 'Output'), 'power': ('电量：%s EU', 'Energy: %s EU'), 'credits': ('剩余爆破额度：可挖 %s 块', 'Blast credit: %s blocks'), 'buffer': ('产物缓冲仓 · 27 格', 'Product buffer · 27 slots'), 'output.title': ('自动出货 · 点击切换方向', 'Auto output · click to change side'), 'output.off': ('自动出货：关闭', 'Auto output: off'), 'output.side': ('自动出货：%s', 'Auto output: %s'), 'output_help': ('每 4 tick 最多送出 64 件，送入所选方向的相邻库存；暂停开采也可出货。轨道模式从固定控制端出货，满仓或无容器时保留产物。', 'Moves up to 64 items every 4 ticks into adjacent storage, even when mining is paused. Rail mode outputs from the controller. Items stay buffered if blocked.'), 'discard.off': ('废料丢弃：关闭（保留全部产物）', 'Discard waste: off (keep all drops)'), 'discard.on': ('废料丢弃：开启（仅匹配下方样本）', 'Discard waste: on (samples below)'), 'discard_help': ('仅丢弃今后开采产生、与样本物品及组件完全一致的产物。照常消耗 TNT 和电力；不删除已有库存。样本不会消耗或返还实物。', 'Discards only NEW drops matching sample items and components. Normal TNT and power costs apply. Existing inventory is never deleted. Samples are not physical items.'), 'samples': ('废料样本 · 仅作标记，不存物品', 'Waste samples · markers only'), 'samples.add': ('拿起物品后左击格子：设置样本，不消耗', 'Hold item, click slot: copy sample for free'), 'samples.clear': ('右击或空手左击：清除样本', 'Right-click or click empty-handed: clear'), 'samples.scope': ('只丢弃新产物；已有库存保持不变', 'New drops only; stored items stay safe'), 'manual_output': ('底部仍可用漏斗或主动管道抽取产物', 'Bottom port also supports extraction'), 'depth_help':('每批最多挖三层，整层空气会直接跳过。暂停时可调整停止高度，该层也会清理。基岩保留。', 'Each blast covers up to three layers. Entirely empty layers are skipped. Pause to change the lowest layer, inclusive. Bedrock stays.'), 'direction.down': ('下方', 'Down'), 'direction.up': ('上方', 'Up'), 'direction.north': ('北侧', 'North'), 'direction.south': ('南侧', 'South'), 'direction.west': ('西侧', 'West'), 'direction.east': ('东侧', 'East')})
 statuses={'idle':('已暂停','Paused'),'running':('作业中','Working'),'energy':('等待电力','Waiting for power'),'tnt':('等待 TNT','Waiting for TNT'),'cargo':('产物堵塞：请清仓或连接出货','Output blocked: unload or connect storage'),'water':('需要吸水插盒','Install water cartridge'),'cooling':('需要冷凝插盒','Install cooling cartridge'),'fluid':('不支持此流体','Unsupported fluid'),'protected':('破坏权限被拒绝','Breaking this block was denied'),'occupied':('施工空间有生物','Living entity in work area'),'unloaded':('等待区块加载','Waiting for chunks'),'changed':('现场改变，等待重试','World changed; retrying'),'track':('轨道缺失或方向错误','Check rail layout'),'core':('请安装矿机并组装','Install miner and assemble'),'complete':('已到停止高度','Target depth reached'),'inflow':('边界有流体，请先封边','Seal external fluid boundary'),'blocked':('移动空间受阻','Movement obstructed')}
 text.update({
  'size': ('尺寸已锁定 %s×%s', 'Locked size %s×%s'),
  'unassembled': ('待组装轨道', 'Unassembled'),
  'failure_position': ('X %s，Y %s，Z %s', 'X %s, Y %s, Z %s'),
  'resize_help': ('已组装的尺寸固定。要改尺寸，拆下控制端，回收矿机和横梁，再按新尺寸重新组装。', 'The assembled size is fixed. Break the controller to recover the miner and beams, then reassemble the new layout.'),
  'tab.supply': ('补给', 'Supplies'),
  'preset.keep': ('保留%s', 'Keep %s'),
  'preset.selected': ('丢弃%s', 'Skip %s'),
  'preset.paused': ('已选%s', 'Set %s'),
  'preset.help': ('点击加入或移除废料样本。加入时开启过滤。样本栏满时先清除一格。', 'Click to add or remove a waste sample. Adding one enables filtering. Clear a sample if all slots are full.'),
  'supply.tnt': ('TNT  %s', 'TNT  %s'),
  'supply.blocks': ('建材  %s', 'Blocks  %s'),
  'supply.hoppers': ('顶部与四侧接收 TNT 和密封建材。', 'Top and sides accept TNT and seal blocks.'),
  'lining.slot': ('建材', 'Blocks'),
  'lining.off': ('遇水补壁：关', 'Lining: off'),
  'lining.on': ('遇水补壁：开', 'Lining: on'),
  'lining_help': ('暂停时切换。使用补给页里的石砖、玻璃等完整方块封住侧水。装入吸水插盒可抽掉开挖区内的积水。', 'Toggle while paused. Stock full blocks such as stone bricks or glass in Supplies to seal side leaks. Install a water cartridge to drain water inside the excavation.'),
 })
 statuses.update({
  'main_axis': ('主轨方向错误', 'Main rail points the wrong way'),
  'beam_axis': ('横梁方向错误', 'Crossbeam points the wrong way'),
  'main_gap': ('主轨缺失或断开', 'Main rail missing or interrupted'),
  'beam_gap': ('横梁缺失或断开', 'Crossbeam missing or interrupted'),
  'track_limit': ('轨道超过长度上限', 'Track exceeds the length limit'),
  'block_entity': ('开挖面有容器或其他带数据的方块', 'A container or a block with data is in the way'),
  'unbreakable': ('目标方块无法破坏', 'This block cannot be broken'),
  'wrong_tool': ('矿机工具无法开采此方块', 'Quarry tool cannot mine this block'),
  'moving': ('滑座移动中', 'Moving the mining head'),
  'lining_material': ('管壁建材不足', 'More lining blocks required'),
  'lining_invalid': ('管壁需要石砖等完整密封方块', 'Use full, waterproof lining blocks'),
  'lining_blocked': ('侧水缺口有方块，请手动隔水', 'Seal the obstructed water breach by hand'),
  'lining_denied': ('此处无法铺设管壁', 'Lining placement was denied'),
  'water_above': ('上方有水倒灌，请封住漏口', 'Water entering from above; seal the leak'),
  'track_ambiguous': ('发现多个 L 形，请只保留一组主轨和横梁', 'Multiple L shapes. Keep one layout.'),
 })
 for lang,idx in [('zh_cn',0),('en_us',1)]:
  path=RES/f'assets/{NS}/lang/{lang}.json';data=json.loads(path.read_text());data.update({f'block.{NS}.{k}':v[idx+1] for k,v in names.items()});data.update({'quarry.'+k:v[idx] for k,v in text.items()});data.update({'quarry.status.'+k:v[idx] for k,v in statuses.items()});out[path]=jb(data)
 for tag in ['mineable/pickaxe','needs_stone_tool']:
  path=RES/f'data/minecraft/tags/block/{tag}.json';data=json.loads(path.read_text()) if path.exists() else {'replace':False,'values':[]};data['values']=list(dict.fromkeys(data['values']+[f'{NS}:{k}' for k in names]));out[path]=jb(data)
 # Renderer uses the exact inverse of the item-model normalization.
 java='package dev.ic2.infrastructure.quarry.client;\nfinal class QuarryTransforms {\n static double[] get(String part) { return switch(part) {\n'
 for g,t in transforms.items():java+=' case "'+g+'" -> new double[]{'+','.join(str(v) for v in t)+'};\n'
 java+=' default -> throw new IllegalArgumentException(part);\n }; }\n}\n';out[R/'mods/infrastructure/src/main/java/dev/ic2/infrastructure/quarry/client/QuarryTransforms.java']=java.encode()
 return out
if __name__=='__main__':
 p=argparse.ArgumentParser();p.add_argument('command',choices=['build','check']);a=p.parse_args();out=outputs()
 for path,b in out.items():
  if a.command=='build':path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(b)
  else:assert path.exists() and path.read_bytes()==b,str(path)
 print(a.command,len(out),'runtime assets')
