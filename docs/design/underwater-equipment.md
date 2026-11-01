# IC2 水下作业装备核查

日期：2026-11-01。状态：源码调查与扩展建议，未授权实现新功能。

本轮起始工作树干净，分支为 `main`，基线为 `39573478`，IC2 源码版本为 `26.3.0-local.21`。未核对玩家实际使用的 JAR；以下结论针对当前仓库源码。

## 结论

IC2 有后期水下呼吸能力，但早中期的耗材式潜水路线没有接通。量子头盔能耗电补气；防化头盔、压缩空气单元及其制造配方都存在，当前却没有让它们共同供气的逻辑。

防化头盔的英文名称是 `Scuba Helmet`，中文名称是“防化头盔”。这解释了为何中文物品列表不容易找到“潜水装备”，但仅改译名不会获得呼吸能力。仓库保存的 `upstream-baselines` 中，`ItemArmorHazmat` 同样没有补气实现，因此不能把此事直接归因于本仓库的 26.3 迁移，也没有据此证明所有历史 IC2 版本都缺少该功能。

## 当前已有能力

| 物品或设备 | 当前源码行为 | 水下用途与边界 |
| --- | --- | --- |
| 量子头盔 | 穿在头部时，空气值低于玩家最大空气值且有足够电力，就消耗 1000 EU 增加 200 空气值 | 无需整套量子甲或空气单元；补气需要电力。属于后期装备 |
| 防化头盔 | 注册为 `ItemArmorHazmat`；本类与父类没有补气或消耗气瓶逻辑 | 当前不能据其英文名称认定能潜水；防化伤害过滤只列火、电、辐射，不含溺水 |
| 压缩空气单元 | 空单元经压缩机加工得到；手持使用直接返回 PASS，且禁止放置空气流体 | 是已有工业耗材，当前没有手动或配合头盔的呼吸用途 |
| 氧气单元与电解机 | 电解机能产氧气，氧气可供高炉使用 | 没有找到把氧气接入玩家呼吸的实现 |
| 电钻、钻石电钻、铱钻 | 眼睛在水中且水下采掘属性不足 1 时，工具速度乘 3；离地时再乘 3 | 缓解水下与悬浮挖掘惩罚，不应称为完全消除惩罚 |
| 量子护腿 | 加速分支允许水中触发，并在相应条件下提供向前及跳跃上浮加速 | 有后期水中机动能力；本轮未实测客户端手感 |
| 夜视镜、纳米头盔、量子头盔 | 有耗电夜视逻辑 | 能辅助暗处作业，不提供统一的潜水视觉系统；当前夜视逻辑在环境亮度大于 8 时会改为失明 |
| 泵 | 抽取容器或世界流体，也能配合采矿机处理液体 | 是工程辅助设备，不提供个人呼吸，也不能仅凭存在泵就保证能排干开放海域 |

量子头盔合成需要纳米头盔、防化头盔、铱材料、兰波顿水晶、防爆玻璃和高级电路。防化头盔本身只需 4 橡胶、1 玻璃、1 铁栏杆和 1 橙色染料。两者之间有明显的装备门槛差距。

## 值得补的部分

建议优先评估让现有防化头盔使用压缩空气单元，形成“空单元 → 压缩机充气 → 携带气源 → 头盔按需补气 → 返还空单元”的早期路线。已有物品、配方和工业设备可以复用，不必先增加一套全新潜水甲。

这是拟议功能，耗气速度、单元续航、触发阈值和是否需要胸部装备均未定。若决定开发，需要明确空单元返还位置及背包满时的行为，避免吞容器、复制物品或每 tick 连续耗气。空气与纯氧不要默认互通；是否支持氧气、是否给予不同续航，属于独立平衡选择。

若还希望中期形成专门的水下作业体验，可再评估带有限气量的背负气瓶或电动呼吸器，以及改善水中机动、采掘和视野的装备。它们应保留补气或充电的准备成本，让量子头盔仍有免携带气瓶的后期便利。首版是否值得做，取决于玩家在量子装备之前是否经常进行海底采矿、建造和遗迹探索。

本次优先建议是先补基础供气。推进器、脚蹼、独立面罩和大型制氧链并非完成这个缺口的必要条件。盾构机吸水、冷凝与海底隧道仍是另一个尚未实现的设计，不能算作现有水下能力。

## 源码证据与验证边界

检查了注册、装备继承链、空气单元使用入口、全源码呼吸相关调用、合成资源和已有测试源码。本轮没有构建、运行 GameTests 或启动游戏；既有测试源码不等于本轮通过记录。未改生产代码、版本或交付清单。

- [量子装备补气与水中加速](../../mods/ic2/src/main/java/ic2/core/item/armor/ItemArmorQuantumSuit.java)
- [防化装备](../../mods/ic2/src/main/java/ic2/core/item/armor/ItemArmorHazmat.java)、[工具护甲父类](../../mods/ic2/src/main/java/ic2/core/item/armor/ItemArmorUtility.java)、[装备兼容层](../../mods/ic2/src/main/java/ic2/compat/ArmorItem.java)
- [物品注册](../../mods/ic2/src/main/java/ic2/core/ref/Ic2Items.java)、[英文名称](../../mods/ic2/src/main/resources/assets/ic2/lang/en_us.json)、[中文名称](../../mods/ic2/src/main/resources/assets/ic2/lang/zh_cn.json)
- [空气单元使用与流体处理](../../mods/ic2/src/main/java/ic2/core/item/ItemClassicCell.java)、[压缩空气配方](../../mods/ic2/src/main/resources/data/ic2/recipe/compressor/empty_cell_to_air_cell.json)
- [防化头盔配方](../../mods/ic2/src/main/resources/data/ic2/recipe/shaped/hazmat_helmet.json)、[量子头盔配方](../../mods/ic2/src/main/resources/data/ic2/recipe/shaped/quantum_helmet.json)
- [电钻](../../mods/ic2/src/main/java/ic2/core/item/tool/ItemDrill.java)、[夜视效果](../../mods/ic2/src/main/java/ic2/core/item/armor/ItemArmorNanoSuit.java)、[泵](../../mods/ic2/src/main/java/ic2/core/block/machine/tileentity/TileEntityPump.java)
- [电解机](../../mods/ic2/src/main/java/ic2/core/block/machine/tileentity/TileEntityElectrolyzer.java)、[高炉](../../mods/ic2/src/main/java/ic2/core/block/machine/tileentity/TileEntityBlastFurnace.java)
- [已有量子装备测试](../../mods/ic2/src/main/java/ic2/core/gametest/QuantumSuitGameTests.java)、[已有空气单元测试](../../mods/ic2/src/main/java/ic2/core/gametest/AirCellGameTests.java)

若后续实现，验收需覆盖真实水下佩戴、缺气与缺电、取下装备、容器返还与满背包、多人服务端结算，以及携带气量保存重启。现有量子补气测试直接调用装备 tick，空气单元测试只验证不能放置，不能代替新潜水路线的完整验收。
