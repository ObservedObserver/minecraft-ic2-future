# IC2 local35 船只操控修复

完整包 `Minecraft26.3-Mods-IC2-Boats-local35.zip` 适用于 Minecraft 26.3、NeoForge 26.3.0.83 和 Java 25。退出游戏，解压后把 `mods` 中的 15 个 JAR 复制到实例的 `mods` 文件夹，移出同模组的旧版本。联机房主和加入者都更新 IC2。已装 Firearms-local31 整包时，只需替换 IC2。[局域网下载首页](http://192.168.1.6:8778/) · [文件校验值](bundle.json)

## 修了什么

旧实现每刻给已有速度乘倍率。碳纤维轻艇在静水的净倍率约为 1.035，带电电力船约为 1.35。原有惯性就能推动船继续加速。已交付的 local33 电力船在短水道起步后约半秒达到 59.8 格/秒，探针随即结束测试。橡皮艇在静水的净倍率约为 0.945，但原版蓝冰摩擦系数为 0.989，乘 1.05 后也会加速。无电电力船的旧倍率还会强行削掉已有速度。[此前碳纤维轻艇复现](../ic2-carbon-boat-audit/README.md)

三种船现共用原版划桨入口上的推力修正。橡皮艇的推力是原版的 1.05 倍，碳纤维轻艇 1.15 倍，带电电力船 1.5 倍，无电电力船 0.25 倍。水面和冰面的自然滑行按原版计算。电力船继续从乘客穿戴且能输出电量的装备取电，每刻由服务端扣 4 EU 并同步动力状态。余额不足 4 EU 时进入慢速划行，保留余额。沿用物品与实体 ID 和船只存档格式。[推力入口](../../../mods/ic2/src/main/java/ic2/mixin/BoatPaddleThrustMixin.java) · [电力船](../../../mods/ic2/src/main/java/ic2/core/entity/boat/ElectricBoatEntity.java)

## IC2 Experimental 1.12.2 的速度

碳纤维轻艇在静水里与木船同速。IC2 官方 Wiki 介绍的卖点是船身耐用，MC 百科也明确记载它与木船同速。[IC2 官方 Wiki](https://wiki.industrial-craft.net/index.php?title=Boats#Carbon_Fibre_Canoe) · [MC 百科](https://www.mcmod.cn/item/4674.html)

用 `javap -p -c` 对照了三个 IC2 Experimental 官方发布包。三个包的 `EntityBoatCarbon` 和 `EntityIC2Boat` 类逐字节相同。轻艇沿用基础船的 `getAccelerationFactor()`，倍率为 `1.0`。再与 Mojang 的 Minecraft 1.12.2 客户端木船对照，两者静水水平速度都每刻乘 `0.9`，直划增加约 `0.04 格/刻`，换算得到的稳态速度均约 `8.0 格/秒`，按 20 TPS 计算。这里的 1.12.2 速度来自字节码推算。[2.8.66](https://www.curseforge.com/minecraft/mc-mods/industrial-craft/files/2541777) · [2.8.221](https://www.curseforge.com/minecraft/mc-mods/industrial-craft/files/3078604) · [2.8.222](https://www.curseforge.com/minecraft/mc-mods/industrial-craft/files/3838713)

整合包采用的社区版 IC2R 基线已有 `1.15`。local35 把这个倍率应用到划桨推力，因此下方实测的 `9.2 格/秒` 比 1.12.2 同版本木船的基准快 15%。[社区版基线源码](https://github.com/neo-industrial-mc/IC2R/blob/417fddb1fd23b926accc02b380cd658121f5c9e1/src/main/java/ic2/core/entity/boat/CarbonBoatEntity.java#L43-L47)

## 整包实测

从最终完整 ZIP 取出 15 个 JAR，在 macOS 单机跑同一条两格深水道。测试通过原版按键状态划船，直行 100 刻、向右划行 12 刻、松键滑行 20 刻，然后倒划 24 刻。速度按 20 TPS 的实际位移换算，方向相对起步朝向。

| 船 | 直行速度 | 转向结束时移动方向偏转 | 松键前 → 20 刻后 |
| --- | ---: | ---: | ---: |
| 原版橡木船 | 8.0 格/秒 | 21.2° | 7.5 → 0.9 格/秒 |
| IC2 橡皮艇 | 8.4 格/秒 | 21.2° | 7.9 → 1.0 格/秒 |
| IC2 碳纤维轻艇 | 9.2 格/秒 | 21.2° | 8.6 → 1.1 格/秒 |
| IC2 电力船，有电 | 12.0 格/秒 | 21.2° | 11.3 → 1.4 格/秒 |
| IC2 电力船，无电 | 2.0 格/秒 | 21.2° | 1.9 → 0.2 格/秒 |

断电试验用只剩 183 EU 的电池背包。仍按 4 EU 的单位取电，余 3 EU 时转为慢速。在继续按前进的情况下，船逐步降到约 2 格/秒。所有船都能倒划。用旧 local33 在世界放下三种有名字的船并正常退出，升级后从新 JVM 载入同一存档，三条船的实体、UUID 和名字均恢复。首轮最终包的带电船在水道中途短暂受阻。清理测试水道中的生物并关闭刷新后，同一整包重跑六组通过。[关键采样与实机文件](observations.json)

## 回归与包内容

最终 JAR 通过 12 项 JUnit 和 678 项原生 GameTests，含三种船的静水滑行、电力船断电、橡皮艇蓝冰滑行。完整回归首轮火把花收割断言偶发失败，同一发布 JAR 重跑全部通过。更早的候选全量测试中，高级采矿机白名单断言也曾偶发失败。两项都保留了原断言。[最终原生报告](gametest.xml)

基于已验收的 Firearms-local31 整包，其余 14 个生产 JAR 逐字节相同。新版 IC2 保留旧包随附源码中的群系和纳米剑修复，合入仓库已验证的充电护甲叠加、分拣机顶部取货以及本轮船只修复。完整 Gradle 构建使用已交付 local33 源码档案补齐这些已发布改动。local35 版本号写入随包源码，活动工作区仍保留其他任务的 local34 构建设置。[IC2 JAR 条目对照](jar-diff.json)

中文路径解压并复制 15 个 JAR 后逐一核对哈希，局域网完整下载 103,255,089 字节，哈希与发布包一致。各轮客户端和原生测试服务端均已退出，测试世界与验收副本已清理，逐刻记录和探针源码保留在 `.local/ic2-boats-local35/`。

本轮覆盖原生测试服务端和 macOS 整包单机。Windows、远程多人和实际新区块生成未实测。既有暮色旅行者之翼配置阶段异常仍在部分退出日志出现。
