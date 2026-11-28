# IC2 local38 批量工作台的漏斗与弹出升级

以下为 local38 的行为。侧面高级漏斗出货已在 [IC2 local39](../batch-crafter-local39/README.md) 修复。

2026-11-28 在综合试玩包修订 6 上复测。批量工作台在配方样板生效后接收原版漏斗投料，普通弹出升级可以手动装入右侧四格。

## 漏斗输入

先在菜单上方的 3×3 样板格排出配方，确认旁边显示成品。漏斗朝工作台放置，按样板给下方的原料槽补货。服务端没有匹配配方时拒收原料。有配方后，每个原料槽只接受代入该位置后仍能匹配配方的物品。断电时照常收料，通电后合成。[原料校验和合成条件](../../../mods/ic2/src/main/java/ic2/core/block/machine/tileentity/TileEntityBatchCrafter.java#L94-L132) · [配方更新](../../../mods/ic2/src/main/java/ic2/core/block/machine/tileentity/TileEntityBatchCrafter.java#L210-L225) · [漏斗侧面入料检查](../../../mods/ic2/src/main/java/ic2/core/block/tileentity/TileEntityInventory.java#L224-L254)

## 弹出升级

把普通「弹出升级」拿在鼠标上，点机器右侧的升级槽。Shift＋点击只调用工作台的原料分配，升级会留在背包里。[升级槽和快捷移动](../../../mods/ic2/src/main/java/ic2/core/block/machine/container/ContainerBatchCrafter.java#L46-L77) · [物品升级条件](../../../mods/ic2/src/main/java/ic2/core/item/upgrade/ItemUpgradeModule.java#L416-L430)

如果顶部用漏斗进料、侧面用箱子收货，先手持升级右击与收货方向相同的方块面，确认物品提示显示该方向，再装进机器。未指定方向时，升级会尝试各面的相邻容器。顶部的原版进料漏斗也能接收工作台主动送出的成品，成品进漏斗后又会被工作台当作不匹配的原料拒收。[选面](../../../mods/ic2/src/main/java/ic2/core/item/upgrade/ItemUpgradeModule.java#L331-L341) · [相邻容器选择](../../../mods/ic2/src/main/java/ic2/core/item/upgrade/ItemUpgradeModule.java#L162-L178) · [每刻弹出](../../../mods/ic2/src/main/java/ic2/core/item/upgrade/ItemUpgradeModule.java#L510-L527)

## 原版漏斗复测

用整包 15 个生产 JAR 和独立测试探针运行四项服务端 GameTest，全部通过。IC2 JAR 的 SHA-256 为 `8ba44e93e5cc8153441faabbc4c035779d1b39992e76b3c34762060618e88081`，与修订 6 完整 ZIP 及发布锁一致。

| 操作 | 观察结果 |
| --- | --- |
| 顶部漏斗内放 4 块橡木木板，再通过菜单排出工作台样板 | 空样板时 4 块全留在漏斗。样板生效后，未通电也能填齐 4 个原料槽。加电后产出 1 个工作台，后来放入的圆石留在漏斗。 |
| 用侧面漏斗进料，下方漏斗取货 | 4 块木板全部进入机器，1 个工作台到达下方漏斗。这个接法无需弹出升级。 |
| Shift＋点击后手动装入普通弹出升级，顶部进料、东侧放箱，方向不限 | Shift＋点击未移动升级，手动装入成功。顶部漏斗收到 1 个成品，东侧箱子为空。 |
| 相同布置，通过升级的右击操作指定向东 | 东侧箱子收到 1 个成品，顶部漏斗和机器成品槽均为空。 |

## 基建高级漏斗复测

同一份 r6 整包的基建扩展 local20 中，玩家说的高速漏斗是菜单里的「高级漏斗」。高级漏斗向工作台投料、从工作台下方抽取，用的是 NeoForge 物品能力。工作台已经在各个面注册该能力，仍按样板检查原料。[高级漏斗推送和抽取](../../../mods/infrastructure/src/main/java/dev/ic2/infrastructure/hopper/AdvancedHopper.java#L95-L172) · [IC2 物品能力](../../../mods/ic2/src/main/java/ic2/forge/Ic2Capabilities.java#L33-L38)

普通弹出升级主动输出时走 IC2 自己的相邻容器查找，能找到原版箱子、漏斗和 IC2 库存。高级漏斗的方块实体通过物品能力公开库存，IC2 这条查找路径没有查询该能力。即使弹出升级的方向正确，正对高级漏斗时成品仍会留在工作台。直接在工作台正下方接高级漏斗即可由漏斗主动取货。[IC2 相邻容器查找](../../../mods/ic2/src/main/java/ic2/forge/EnvItemHandlerForge.java#L26-L67) · [高级漏斗能力注册](../../../mods/infrastructure/src/main/java/dev/ic2/infrastructure/hopper/HopperRegistry.java#L30-L33)

| 接法 | 观察结果 |
| --- | --- |
| 顶部或侧面的高级漏斗朝工作台投料 | 样板为空时各保留 16 块木板。设置有效样板后，未通电也能把 16 块全部分入四格。加电后合成。 |
| 侧面的高级智能漏斗投料，样品设成橡木木板 | 同样送入 16 块，工作台通电后合成。 |
| 工作台正下方的高级漏斗取货 | 漏斗收到 1 个成品，工作台成品槽清空，无需装升级。 |
| 普通弹出升级朝东，东侧接高级漏斗 | 漏斗的物品能力可查，IC2 的相邻容器查找返回空。漏斗未收到成品，成品留在工作台。 |
| 同一台工作台保留朝东的升级，把东侧漏斗换成原版箱子 | 箱子收到该成品，工作台成品槽清空。 |

第二轮服务端 GameTest 共 6 项，包含原版漏斗对照，全部通过。基建扩展 JAR 的 SHA-256 为 `f23b841bcb310ac230eebfdd81314ca96b6054e84c68a5ba662fa55d43e63b03`，测试副本与 r6 完整 ZIP 内的文件逐字节一致。两轮均使用新建测试世界。生产源码和整合包均未改动。
