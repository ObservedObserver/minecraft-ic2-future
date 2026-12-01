# 一颗兰波顿水晶的备料清单

按 2026 年 11 月 27 日综合试玩包的 IC2 local38 配方计算。假设手头没有半成品，已有可用的打粉机、压缩机、金属成型机和提取机。

| 基础材料 | 数量 | 用途 |
| --- | ---: | --- |
| 钻石 | 4 | 全部磨成钻石粉，做能量水晶 |
| 红石粉 | 17 | 能量水晶用 5，普通电路板用 4，高级电路板用 8 |
| 青金石 | 10 | 6 个磨成青金石粉，4 个直接做高级电路板 |
| 荧石粉 | 4 | 每块高级电路板用 2 |
| 铁锭 | 2 | 压成 2 块铁板 |
| 铜锭 | 4 | 用金属成型机挤压成 12 根铜质导线 |
| 粘性树脂 | 4 | 用提取机做出 12 个橡胶，给导线做绝缘 |

## 按这个顺序做

1. 把 4 颗钻石打成粉，和 5 个红石粉合成 9 个能量水晶粉。把 9 个粉一起送进压缩机，得到 1 颗能量水晶。[能量水晶粉配方](../../mods/ic2/src/main/resources/data/ic2/recipe/shaped/energium_dust.json) · [压缩配方](../../mods/ic2/src/main/resources/data/ic2/recipe/compressor/energium_dust_to_energy_crystal.json)
2. 用 12 根铜质导线和 12 个橡胶做 12 根绝缘铜质导线。加上 2 块铁板、4 个红石粉，合成 2 块电路板。[铜线挤压配方](../../mods/ic2/src/main/resources/data/ic2/recipe/metal_former_extruding/copper_ingot_to_copper_cable.json) · [树脂提取配方](../../mods/ic2/src/main/resources/data/ic2/recipe/extractor/resin_to_rubber.json) · [电路板配方](../../mods/ic2/src/main/resources/data/ic2/recipe/shaped/circuit.json)
3. 用 2 块电路板、8 个红石粉、4 个青金石和 4 个荧石粉，合成 2 块高级电路板。[高级电路板配方](../../mods/ic2/src/main/resources/data/ic2/recipe/shaped/advanced_circuit.json)
4. 把另外 6 个青金石磨成粉，铺满工作台的左右两列。中央放能量水晶，中间列的上、下各放一块高级电路板，得到 1 颗兰波顿水晶。[青金石打粉配方](../../mods/ic2/src/main/resources/data/ic2/recipe/macerator/lapis_lazuli_to_lapis_dust.json) · [兰波顿水晶配方](../../mods/ic2/src/main/resources/data/ic2/recipe/shaped/lapotron_crystal.json)

手工剪铜线时，改备 6 个铜锭，用锻造锤做成 6 张铜板，再用板材切割剪刀剪成 12 根铜质导线。树脂用熔炉烧时，改备 12 个粘性树脂。已有橡胶的话，可以直接拿 12 个橡胶。[手工剪线配方](../../mods/ic2/src/main/resources/data/ic2/recipe/shapeless/copper_cable.json) · [树脂熔炼配方](../../mods/ic2/src/main/resources/data/ic2/recipe/smelting/rubber.json)

配方已与玩家安装包中 IC2 local38 的运行 JAR 核对，JAR 的 SHA-256 与整合包清单一致。[整合包清单](../../pack/mods.lock.json)
