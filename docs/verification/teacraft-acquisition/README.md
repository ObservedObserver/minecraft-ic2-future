# TeaCraft 茶苗、采叶与老存档获取核查

核查日期：2026-11-01。仓库基线提交 `c5b6ba94`，开工工作树干净。本次只核查并记录，不修改模组或玩家存档。

2026-11-03 补充：下文“空手右键采叶”描述的是方法内预期行为。实际随包 1.4.19 的右键分发被 `useItemOn` 的 `PASS` 截断，成熟树空手无法采叶；成熟树剪刀分枝已在隔离服务端验证正常。见 [交互缺陷核查](../teacraft-interaction-audit/README.md)。

## 版本与证据

从当前 `.local/releases/` 的 local21 八模组 ZIP 中提取 TeaCraft，确认 `tea-craft-neoforge-26.3-1.4.19.jar` 的 SHA-256 为 `7f1cf5386b9244d9c75771aa20ae3f0a584c36a4d32b615917bc59854a231ee4`，与 `pack/mods.lock.json` 一致。上游锁定提交为 `cc4bc481463ebf3a497dfdec388a810e3e473605`。

读取锁定提交的 NeoForge 26.3 源码，并使用 `javap -c -p -classpath <随包 JAR> <类名>` 检查 `TeaBushBlock`、`ZombieSpawnEquipment`、`TeaOrigin`、`TeaClimate`、`TeaConfig` 等实际字节码。配方和物品标签直接读取随包 JAR，副本见本目录。

这是资源与字节码静态核查，没有运行本轮客户端、配方加载测试或自然刷怪统计，也没有读取用户实际运行实例的配置与 JAR。以下数值使用随包默认配置。

## 茶苗获取

1. 新进入世界、主手为空的僵尸可能被赋予茶树物品。死亡时仍手持茶树，会在死亡掉落事件中补出一棵。此过程不依赖新地形生成，老存档可以通过新刷出的僵尸获取。磁盘重载的已有僵尸不会重新抽取装备。
2. **1 片任意产地的鲜茶叶 + 1 个普通泥土，无序合成 1 棵茶树。** 五种 `fresh_leaf_*` 都属于 `#teacraft:fresh_leaves`，不使用加工后的茶叶。
3. 剪刀右键可采摘的成熟茶树，获得 2 棵新苗，原树保留但退回幼苗，剪刀消耗 1 耐久。空手采叶后要重新等成熟，不能立即再分枝。

僵尸抽取逻辑是困难 `0.05 × 4/6`，其它难度 `0.01 × 4/6`，但另有主手必须为空的限制，因此不能把 3.33% / 0.67% 当作所有僵尸的无条件实测掉率。无需反复刷僵尸扩种，已有一棵后可采叶合苗或剪刀分枝。

随包 JAR 没有世界生成或群系修改器资源，注册入口也没有野生茶树生成路径；本版无需去新区域寻找野生茶树。

## 种植与采叶

直接种在泥土、草方块、砂土、缠根泥土、灰化土或耕地上。默认禁止沙漠及恶地，搬泥土过去也不能解除群系限制。IC2 作物架未适配茶树。

同一种苗可产出五档鲜叶，采摘时按所在群系的基准温度决定，不按僵尸掉落地点决定，也不按单纯海拔高低决定。

| 鲜叶产地 | 群系基准温度 | 常用种植地点举例 | 品质 | 附近需要篝火 |
| --- | --- | --- | --- | --- |
| 热带 | ≥ 1.10 | 热带草原 | 1 | 否 |
| 亚热带 | ≥ 0.85 且 < 1.10 | 丛林、竹林 | 2 | 否 |
| 温带 | ≥ 0.55 且 < 0.85 | 平原、森林 | 3 | 否 |
| 寒带 | ≥ 0.15 且 < 0.55 | 针叶林、草甸 | 4 | 是 |
| 极寒 | < 0.15 | 雪原、积雪山坡 | 5 | 是 |

地点举例来自锁定源码说明，当前核查未另起运行实例枚举群系注册表。具体站位可用 F3 查看群系；模组群系同样按基准温度分档。

寒带和极寒的篝火检查覆盖茶树坐标 X/Y/Z 各 ±2 的区域，接受普通和灵魂篝火。本版实际代码只检查 `#minecraft:campfires`，**没有检查点燃状态**。实用搭法是紧挨茶树放一座篝火，温度档和品质不会因此改变。

成熟需默认 3 至 8 个游戏日，按群系温度插值，正常 20 TPS 下相当于约 60 至 160 分钟游戏运行时间。采叶与分枝都会重新开始整轮计时。骨粉最多推进到成树，不能跳过可采摘倒计时；看顶端嫩绿小叶或准星提示判断可采状态。

空手右键成熟树，每次默认获得 1 至 3 片鲜叶，树退回成树并继续下一轮。绿茶、红茶、凤凰单丛是鲜叶后续不同加工路线，共用这批鲜叶，不需要分别寻找三种苗。

## 随包说明的两处偏差

- 随包 README 和中文详细说明称“茶树种无法合成”，但实际 JAR 包含有效格式的普通无序合成资源 `data/teacraft/recipe/tea_bush.json`。以 JAR 配方为准。本次未修改第三方随包文档或重打包。
- 中文详细说明称篝火必须点燃，实际 `hasCampfireNearby` 只检查方块标签。此结论已用随包字节码复核，未改生产行为。

## 上游定位

- [茶苗配方](https://github.com/heiheids/tea-craft/blob/cc4bc481463ebf3a497dfdec388a810e3e473605/tea-craft-neoforge-26.3/src/main/resources/data/teacraft/recipe/tea_bush.json)
- [鲜叶标签](https://github.com/heiheids/tea-craft/blob/cc4bc481463ebf3a497dfdec388a810e3e473605/tea-craft-neoforge-26.3/src/main/resources/data/teacraft/tags/item/fresh_leaves.json)
- [僵尸装备与掉落](https://github.com/heiheids/tea-craft/blob/cc4bc481463ebf3a497dfdec388a810e3e473605/tea-craft-neoforge-26.3/src/main/java/com/heishandashu/teacraft/world/ZombieSpawnEquipment.java)
- [种植、篝火、采摘与分枝](https://github.com/heiheids/tea-craft/blob/cc4bc481463ebf3a497dfdec388a810e3e473605/tea-craft-neoforge-26.3/src/main/java/com/heishandashu/teacraft/block/TeaBushBlock.java)
- [产地分档](https://github.com/heiheids/tea-craft/blob/cc4bc481463ebf3a497dfdec388a810e3e473605/tea-craft-neoforge-26.3/src/main/java/com/heishandashu/teacraft/core/TeaOrigin.java)
- [生长默认值](https://github.com/heiheids/tea-craft/blob/cc4bc481463ebf3a497dfdec388a810e3e473605/tea-craft-neoforge-26.3/src/main/java/com/heishandashu/teacraft/config/TeaConfig.java)

## 本次检查

- 随包 JAR 哈希与锁定清单一致。
- 茶苗配方和鲜叶标签 JSON 读取成功，五种鲜叶均列入标签。
- 关键源码与随包字节码对应；本目录保留配方和标签快照。
- `git diff --check` 通过。
- 未执行游戏测试；未修改第三方源码、整合包清单或玩家存档。
