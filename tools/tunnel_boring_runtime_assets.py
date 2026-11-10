#!/usr/bin/env python3
"""Export approved model-v3 without modifying the art source; generate trial recipes and item views."""
import argparse,json,hashlib
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
ART=ROOT/'mods/infrastructure/art/tunnel-boring'
RES=ROOT/'mods/infrastructure/src/main/resources'
JAVA=ROOT/'mods/infrastructure/src/main/java/dev/ic2/infrastructure/boring/client/TunnelBoringModelLayer.java'
NAMES={'boring_machine':('盾构机底盘','Tunnel boring chassis'),'boring_head_3':('3×3 盾头','3×3 boring shield'),'boring_head_4':('4×4 盾头','4×4 boring shield'),'boring_head_5':('5×5 盾头','5×5 boring shield'),'boring_head_7':('7×7 碳纤维盾头','7×7 carbon-fibre boring shield'),'boring_water':('吸水插盒','Dewatering cartridge'),'boring_cooling':('冷凝插盒','Cooling cartridge'),'boring_lining':('管壁施工插盒','Lining cartridge'),'boring_lining_advanced':('扩容管壁施工插盒','Advanced lining cartridge'),'boring_cargo':('扩展货仓插盒','Cargo cartridge'),'boring_generator':('燃料发电插盒','Generator cartridge')}
TEXT={
'entity.ic2_infrastructure.boring_machine':('盾构机装配与货仓','Boring machine'), 'key.ic2_infrastructure.boring_menu':('打开盾构机装配','Boring machine assembly'),
'help':('潜行右击装配，右击驾驶；W 掘进，S 取消自动并倒车，F7 自动驾驶，F8 停车装配。','Sneak-use: assembly. Use: board. W: bore. S: cancel auto/reverse. F7: auto. F8: assembly.'),
'hud':('盾构机 %s EU · %s · 建材 %s · 货仓 %s/%s · %s','Borer %s EU · %s · Lining %s · Cargo %s/%s · %s'),'idle':('已停机','Stopped'),'running':('掘进中','Boring'),
'space':('空间不足，请检查车身、盾头和转向范围','Not enough clearance'),'owner':('只有放置者可以操作','Only the owner may operate'),
'equipment':('请装入盾头、电池和钻头','Install a shield, battery and drill'),'energy':('电量不足','Insufficient energy'),
'rear_seal':('入水前请封好车身四周，并接通干燥矿道','Enclose the existing body tunnel before entering water'),'seal':('前方需要管壁施工模块封闭','Lining required to seal the opening'),'material':('管壁建材不足，请补充所选材料','Insufficient lining material; replenish the selected block'),
'material_invalid':('建材不适用，需完整、不下落的非容器方块','Use a full block without fluids, gravity or a block entity'),
'contact':('前方生物阻挡，盾头作业中','Clearing an obstructing mob'),
'unloaded':('前方区块尚未就绪','Waiting for loaded chunks'),'occupied':('施工空间被实体占用','An entity occupies the work area'),
'protected':('保护区域、容器或不可破坏方块','Protected block, container or forbidden area'),'water':('需要吸水插盒','Dewatering cartridge required'),
'cooling':('需要冷凝插盒','Cooling cartridge required'),'fluid':('不支持此流体','Unsupported fluid'),'drill':('钻头无法开采目标方块','Drill cannot harvest this block'),
'cache':('待处理矿物过多，请先返回并清空货仓','Too many pending blocks; return and empty cargo'),'cargo':('货仓已满','Cargo full'),'floor':('履带前方缺少承重地面','Track support is missing'),'changed':('施工区域已改变，请重新检查','Work area changed'),'blocked':('施工受阻','Work blocked'),
'mode.0':('管壁：关闭','Lining: off'),'mode.1':('管壁：缺口补壁','Lining: gaps'),'mode.2':('管壁：完整衬砌','Lining: full'),
'gear.0':('常速 1×','Normal 1x'),'gear.1':('快速 2×','Fast 2x'),'gear.2':('高速 4×','Turbo 4x'),
'head_broken':('盾头已损坏，请更换新盾头','Shield broken; install a new shield'),'finish_step':('请完成当前移动或退回原位后再转向／换头','Finish or reverse the current step before turning or changing shields'),
'ride':('驾驶','Board'),'turn':('转向','Turn'),'storage':('产物 %s 格 · 缓冲 %s EU','Cargo %s slots · Buffer %s EU'),
}
TEXT.update({
'key.ic2_infrastructure.boring_automatic':('切换盾构机自动驾驶','Toggle boring machine automatic driving'),
'entity.ic2_infrastructure.boring_machine':('盾构机','Boring machine'),
'panel.status':('%s EU · %s','%s EU · %s'),
'status.help':('点击查看需要处理的模块','Open the module requiring attention'),
'tab.0':('整车装配','Assembly'), 'tab.1':('核心货仓','Cargo'), 'tab.2':('管壁材料','Lining'),
'cargo.capacity':('货仓 %s / %s 格','Cargo %s / %s slots'),
'lining.missing':('未安装管壁模块，请到整车装配安装','Install a lining cartridge in Assembly'),
'material.remaining':('余料 %s','Left %s'),
'selection':('材料样本','Material sample'),
'selection.help':('拿起建材点击样本格选择，不消耗物品；右键清除。','Click the sample with a held block to select it without consumption. Right-click to clear.'),
'previous':('上一页','Back'), 'next':('下一页','Next'),
'auto.off':('[ ] 自动前进','[ ] Auto drive'), 'auto.on':('[x] 自动前进','[x] Auto drive'),
'auto.help':('勾选后点击驾驶。车上 F7 开关，S 取消并倒车；下车、界面、失焦或施工受阻后关闭。','Check, then board. F7 toggles; S cancels and reverses. Exiting, screens, lost focus or blocked work turn it off.'),
'auto.running':('自动 · F7 停车','Auto · F7 stop'), 'auto.manual':('手动','Manual'),
})
for key,zh,en in [('head','盾头','Head'),('battery','电池','Cell'),('drill','钻头','Bit'),('water_slot','吸水','Wtr'),('cooling_slot','冷凝','Cool'),('lining_slot','管壁','Wall'),('rear','后位','Rear'),('material_slot','建材','Wall'),('fuel','燃料','Fuel')]:TEXT['slot.'+key]=(zh,en)
def json_bytes(obj):return (json.dumps(obj,ensure_ascii=False,indent=2)+'\n').encode()
def outputs():
 out={};geo=json.loads((ART/'geometry.json').read_text());tex=(ART/'tunnel_boring.png').read_bytes()
 out[JAVA]=(ART/'TunnelBoringModelLayer.java').read_text().replace('Art-stage model layer; not registered.','Approved model-v3 geometry. Runtime copy; do not edit.').replace('package ic2.art.tunnelboring;','package dev.ic2.infrastructure.boring.client;').encode()
 out[RES/'assets/ic2_infrastructure/textures/entity/tunnel_boring.png']=tex
 out[RES/'assets/ic2_infrastructure/textures/item/tunnel_boring.png']=tex
 groups={'boring_machine':['body'],'boring_head_3':['head_3'],'boring_head_4':['head_4'],'boring_head_5':['head_5'],'boring_head_7':['head_7'],'boring_water':['water'],'boring_cooling':['cooling'],'boring_lining':['lining'],'boring_lining_advanced':['lining'],'boring_cargo':['cargo'],'boring_generator':['generator']}
 for name,selected in groups.items():
  cubes=[e for e in geo['cubes'] if e['group'] in selected];a=[min(e['from'][i] for e in cubes) for i in range(3)];b=[max(e['to'][i] for e in cubes) for i in range(3)];scale=14/max(b[i]-a[i] for i in range(3));mid=[(a[i]+b[i])/2 for i in range(3)]
  elements=[{'from':[round(8+(e['from'][i]-mid[i])*scale,5) for i in range(3)],'to':[round(8+(e['to'][i]-mid[i])*scale,5) for i in range(3)],'faces':{f:{'uv':[v/(geo['texture_size'][i%2]/16) for i,v in enumerate(face['uv'])],'texture':'#all'} for f,face in e['faces'].items()}} for e in cubes]
  model={'textures':{'all':'ic2_infrastructure:item/tunnel_boring','particle':'ic2_infrastructure:item/tunnel_boring'},'elements':elements,'display':{'gui':{'rotation':[25,225,0],'translation':[0,0,0],'scale':[.8,.8,.8]},'ground':{'translation':[0,3,0],'scale':[.4,.4,.4]},'fixed':{'scale':[.7,.7,.7]}}}
  out[RES/f'assets/ic2_infrastructure/models/item/{name}.json']=json_bytes(model)
  out[RES/f'assets/ic2_infrastructure/items/{name}.json']=json_bytes({'model':{'type':'minecraft:model','model':f'ic2_infrastructure:item/{name}'}})
 recipes=json.loads((ROOT/'docs/design/tunnel-boring-art/v2/recipes.json').read_text());maps={'common_chassis':'boring_machine','water_module':'boring_water','cooling_module':'boring_cooling','lining_module':'boring_lining','generator_module':'boring_generator','cargo_module':'boring_cargo','head_4':'boring_head_4','head_5':'boring_head_5'}
 for r in recipes['recipes']+[{'id':'head_3','pattern':['III','MHM','III']}]:
  name=maps.get(r['id'],'boring_head_3');key={c:recipes['materials'][c][1].replace('proposal:head_','ic2_infrastructure:boring_head_') for c in sorted(set(''.join(r['pattern']))) if c!=' '}
  out[RES/f'data/ic2_infrastructure/recipe/{name}.json']=json_bytes({'type':'minecraft:crafting_shaped','category':'equipment','pattern':r['pattern'],'key':key,'result':{'id':'ic2_infrastructure:'+name,'count':1}})
 out[RES/'data/ic2_infrastructure/recipe/boring_head_7.json']=json_bytes({'type':'minecraft:crafting_shaped','category':'equipment','pattern':['CCC','CHC','CCC'],'key':{'C':'ic2:carbon_plate','H':'ic2_infrastructure:boring_head_5'},'result':{'id':'ic2_infrastructure:boring_head_7','count':1}})
 out[RES/'data/ic2_infrastructure/recipe/boring_lining_advanced.json']=json_bytes({'type':'minecraft:crafting_shaped','category':'equipment','pattern':['PPP','CLC','PPP'],'key':{'P':'ic2:steel_plate','C':'minecraft:chest','L':'ic2_infrastructure:boring_lining'},'result':{'id':'ic2_infrastructure:boring_lining_advanced','count':1}})
 return out

def run(check):
 out=outputs()
 for p,b in out.items():
  if check:assert p.read_bytes()==b,f'Stale runtime asset: {p}'
  else:p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(b)
 for lang,idx in [('zh_cn',0),('en_us',1)]:
  p=RES/f'assets/ic2_infrastructure/lang/{lang}.json';data=json.loads(p.read_text());expected={f'item.ic2_infrastructure.{k}':v[idx] for k,v in NAMES.items()}
  expected|={(k if k.startswith(('entity.','key.')) else 'boring.ic2_infrastructure.'+k):v[idx] for k,v in TEXT.items()}
  if check:assert all(data.get(k)==v for k,v in expected.items()),lang
  else:data.update(expected);p.write_bytes(json_bytes(data))
 print(f'{"Checked" if check else "Built"} {len(out)} runtime assets from approved model-v3; localization checked.')
if __name__=='__main__':
 p=argparse.ArgumentParser();p.add_argument('command',choices=['build','check']);run(p.parse_args().command=='check')
