# IC2 上游来源与同类风险初查

2026-11-10。用户询问纳米剑缺陷是否来自高版本移植上游，以及是否可能有其他机制遗漏。本轮只做来源核对和限定范围源码检查，没有修改生产代码、重打包、运行新的游戏测试或检查上游最新发布。

## 来源

`docs/provenance/upstream.json` 记录本仓库使用 `neo-industrial-mc/IC2R` 的上游提交 `417fddb1fd23b926accc02b380cd658121f5c9e1`，来源说明为 2026-08-10 `fix(wrench): match personal safe mining speed`。仓库 `upstream-baselines` 保存导入的上游源码快照，不包含完整上游提交图。

该快照 `gradle.properties` 为 Minecraft 1.21.1、NeoForge 21.1.234、模组 21.1.0。快照已经同时包含以下代码：

- `Ic2Capabilities.register` 的物品状态 provider 每次创建 `new NanoSaberStateImpl(stack)`。
- `NanoSaberStateImpl.energyTick` 只存在 provider 实例字段中，getter/setter 不读写物品数据。
- `AbstractItemNanoSaber.inventoryTick` 分别重新查询 getter/setter，以 16/64 tick 为待机扣电条件。

NeoForge 官方 [1.21.1 ItemCapability 源码](https://raw.githubusercontent.com/neoforged/NeoForge/1.21.1/src/main/java/net/neoforged/neoforge/capabilities/ItemCapability.java) 的 `getCapability` 也直接调用 provider，并没有在这里缓存返回对象。这支持根因已存在于所采用的高版本 Refactored 上游的判断，而不是仅由我们后续迁移到 26.3 引入。

没有实际启动旧上游发布 JAR，也没有复测经典旧版 IC2，因此不能把本结论扩展为“所有旧版肯定没问题”或“上游目前最新版仍然有问题”。

## 同类问题初查

| 范围 | 源码证据 | 结论边界 |
| --- | --- | --- |
| 当前所有自定义 `ItemCapability.create` 与物品能力注册 | 自定义状态能力只有纳米剑；另一种物品能力为流体容器。当前流体通过 `ItemAccess` 读写物品资源，方块流体包装器访问真实 tank | 未发现第二个相同的“每次创建 provider，唯一有效计时却只存在 provider 字段里”的用法，不代表完整流体事务验收 |
| 电池、夜视镜、纳米/量子护甲与辐射物品的背包更新入口 | 已接入当前 `inventoryTick(ServerLevel, Entity, EquipmentSlot)`；夜视切换计时写回物品，电池调度使用世界时间 | 没有因纳米剑问题而认定这些机制也坏了；本轮没有逐项动态测试 |
| 直接对临时 NBT 返回值链式 `put/remove` 的旧写法 | 全 Java 搜索未发现 `getOrCreateNbtData(...).put/remove` 或 `getTag(...).put/remove` 的直接链式用法 | 搜索仅覆盖直接表达式，不能替代局部变量数据流审计 |
| 作物群系水分/养分加成 | 当前与上游快照的 `EnvProxyForge.getBiomeTypes` 均固定返回空集合；`Ic2Crops.getHumidityBiomeBonus/getNutrientBiomeBonus` 只循环这个集合 | 两种加成在该平台路径上恒为 0。这是先前已记录的适配缺口，非本轮新实机复现；不是纳米剑计时机制的同一个缺陷 |

作物相关既有问题见 `docs/known-issues.md` 的“IC2 作物环境与分析仪”。没有自动修复群系规则，也没有用旧版群系攻略替代现代版本的环境定义。

## 后续审计的重点

“能启动、能开机、能攻击”不足以证明完整机制正常。纳米剑原有 6 项测试没有检查开机后的待机更新，local30 新增 5 项后才覆盖该缺口。上一轮 656 项全量通过，仅代表已覆盖的行为通过。

进一步审计应优先覆盖持续耗电与定时功能、状态在重新查询/换槽/保存重启后的保留、现代原生入口是否真正调用旧处理方法，以及固定返回空集合/false 的平台占位实现。每项区分：上游已存在、26.3 迁移引入、尚未证明的问题。只有源码证据和可复现测试相互印证后才调整玩法或发布修复。
