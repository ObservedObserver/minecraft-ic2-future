# ICR 扩展制冰机

2026-11-27 · 玩法提案

在基建工业扩展 `mods/infrastructure` 里加一台低压制冰机。ICR 泵负责取水，制冰机把水冻成原版冰块，底部漏斗负责收货。泵和制冰机各自接低压电。玩家有现成的水路时，可以直接接到制冰机上。 [扩展工程说明](../development.md#ic2-基建工业扩展)

## 供水和出货

```text
                  泵和制冰机各自接低压电

水池 ──抽水──→ ICR 泵 ──流体弹出升级──→ 制冰机
                                         ↓ 冰块
                                        漏斗 → 箱子
```

把泵朝向水源，制冰机放在泵侧面。把「流体弹出升级」设为朝制冰机送水，再装进泵里。泵把抽到的水存进 8,000 mB 的内罐，升级把水推入制冰机。泵会抽走水源方块。要长期运行，供水端可用能补回源方块的水池，例如常规规则下的 2×2 水池，或接已有的供水系统。 [泵取水和内罐](../../mods/ic2/src/main/java/ic2/core/block/machine/tileentity/TileEntityPump.java) · [水源抽取](../../mods/ic2/src/main/java/ic2/core/util/LiquidUtil.java) · [流体弹出升级](../../mods/ic2/src/main/java/ic2/core/item/upgrade/ItemUpgradeModule.java)

- 制冰机背面和左右侧接水，只收 `minecraft:water`。ICR 流体储存器装上朝向制冰机的流体弹出升级，也能作为供水端。采用整合包已有的 NeoForge 流体能力接口，给可推送流体的管路留同样的入口。 [ICR 流体能力](../../mods/ic2/src/main/java/ic2/forge/Ic2Capabilities.java) · [储罐弹出升级测试源码](../../mods/ic2/src/main/java/ic2/core/gametest/UpgradeGameTests.java)
- 底部开放成品槽给漏斗抽取，成品也能从菜单取走。后面可以接箱子，或用漏斗把冰块送进压缩机。箱子堵满时，漏斗和成品槽会依次装满，制冰机随后停工。取走冰块后自动续产。
- 刚摆下机器时，可以手持水桶潜行右键灌一桶。整桶能装下时才交换空桶，便于早期试机。接好泵后，水路直接进内罐。

ICR 压缩机已经有相邻泵供水的专用逻辑，输入槽空时会从泵里取水做雪球。制冰机走和储罐相同的流体接口，一套进水口就能接泵、储罐和输水管。 [压缩机的相邻泵逻辑](../../mods/ic2/src/main/java/ic2/core/block/machine/tileentity/TileEntityCompressor.java)

## 产量和配方

| 项目 | 首版建议 |
| --- | --- |
| 每批 | 1,000 mB 水 → 1 个普通冰块 `minecraft:ice` |
| 用时 | 120 游戏刻，20 TPS 时为 6 秒 |
| 电力 | ICR 低压 Tier 1，工作时 4 EU/t，每块 480 EU |
| 容量 | 4,000 mB 水、1 格成品最多 64 块冰、960 EU 缓冲 |
| 合成材料 | 1 个基础机械外壳、1 块电路板、2 个热传导器、2 块铜板 |

供水、供电和收货都跟上时，单机每分钟出 10 块冰。按当前 ICR 压缩机配方，2 块普通冰能压成 1 块浮冰，9 块浮冰能压成 1 块蓝冰。制冰机的定位是让修冰路、做蓝冰和做盾构机冷却插盒的玩家有一条稳定的供货线。合成材料也都能在第一块冰产出前备齐。 [冰块压浮冰](../../mods/ic2/src/main/resources/data/ic2/recipe/compressor/ice_to_packed_ice.json) · [浮冰压蓝冰](../../mods/ic2/src/main/resources/data/ic2/recipe/compressor/packed_ice_to_blue_ice.json) · [盾构机冷却插盒](../../mods/infrastructure/src/main/resources/data/ic2_infrastructure/recipe/boring_cooling.json)

## 停机与验收

菜单显示储水量、冻结进度、成品和当前状态。服务端每次推进前检查水量、成品空间及缓冲电量。条件不足时暂停并保留进度，暂停期间不扣电。最后一刻一起结算 1,000 mB 水、当刻电费和 1 块冰。保存水量、EU、进度和成品，区块重载后按原进度继续。

首轮实机先搭一条「2×2 水池 → 实际带升级的 ICR 泵 → 制冰机 → 原版漏斗 → 箱子」产线。验证泵抽走的水能补回、首块冰进入箱子、箱子和内部成品槽堵满后停工、清出空间后自动续产。再用储罐推送零散水量，检查不足 1,000 mB 时等待、到量后开工，岩浆和冷却液会被拒收。最后在冻结中途耗尽缓冲电并保存重进，恢复供电后核对只扣一桶水、只产一块冰。高级漏斗也用底部抽取做一轮对照。

本页依据当前仓库的 IC2 local38 和基建扩展 local17 源码编写。端口、配方和产量是提案值，整条产线待实现后验证。
