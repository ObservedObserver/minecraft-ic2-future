# 纳米剑开机耗电核查

2026-11-09，核查当前 IC2 `26.3.0-local.29`。本轮仅核查，不修改生产逻辑、不重新交付 JAR。

## 结论

确认开机待机耗电失效。普通攻击耗电仍正常，不能据此推断纳米剑全部耗电功能失效。

源码原有规则没有删除：

| 行为 | 原有规则 | 本轮证据 |
| --- | --- | --- |
| 开机，快捷栏槽 0–8，含手持与未选中 | 每 16 tick 扣 64 EU，正常 20 TPS 下约 80 EU/秒 | 原版背包更新入口复现不扣电 |
| 开机，背包槽 9 及以后 | 每 64 tick 扣 16 EU，约 5 EU/秒 | 背包槽 9 复现不扣电 |
| 普通攻击命中 | 400 EU/次 | 既有攻击专项通过 |
| 破坏硬度非零的方块 | 10 EU/次 | 本轮只核对继承的 `ItemElectricTool.mineBlock` 源码 |

满电容量 160000 EU。若待机正常，单算待机、不补电，快捷栏约 33 分 20 秒耗尽，背包约 8 小时 53 分 20 秒。这是源码数值的理论换算，不是当前实际续航。攻击纳米/量子护甲另有额外消耗，不适用普通命中数值。

## 原因与交付产物

- `AbstractItemNanoSaber.inventoryTick` 通过 `NanoSaberCapabilities.getEnergyTick/setEnergyTick` 累计计时，达到 16/64 tick 才扣电。
- 每次 getter/setter 都重新查询 `ItemStack.getCapability`；锁定 NeoForge 26.3.0.83 的 `ItemCapability.getCapability` 每次调用注册 provider。
- `Ic2Capabilities.register` 的 provider 每次 `new NanoSaberStateImpl(stack)`。
- `NanoSaberStateImpl.energyTick` 仅存在于新对象的 Java 字段中，没有放在物品组件里。写入的对象随即丢弃，下次读仍为 0；循环内局部计时始终为 1，因此不会进入待机扣电分支。
- 开关状态 `active` 存在物品数据里，所以仍可正常开机。攻击直接扣电，不依赖待机计时。

已交付 local29 JAR 的 SHA-256 为 `fa4b8aa2d62a8df8e62b816ed0dad7aa5f6956e50dc80bb69d25bd18c0879439`，与当前 `pack/mods.lock.json` 相符。其状态对象字段及 provider 创建方式的字节码也相符，见 [产物字节码](local29-state-bytecode.txt)。本轮运行测试使用当前源码，未声称对交付 JAR 做了动态注入测试。

上游快照中已经有相同的临时字段和 provider 创建方式；不能将本问题直接归因为这次 26.3 迁移，也没有在本轮运行旧上游版本。

## 原生验证

使用仓库 `.local/logistics-art/runtime/jre.bundle/Contents/Home` 的 Java 25：

```sh
JAVA_HOME="$PWD/.local/logistics-art/runtime/jre.bundle/Contents/Home" ./dev gametest ic2 -- '-Pic2TestFilter=ic2:nanosabergametests.*'
```

共 8 项通过，包含原有 6 项及临时加入的 2 项问题复现测试：

1. 同一物品，保留第一次查询的 provider 可读到写入的 15；第二次查询获得不同对象，计时为 0。
2. 生存模式 `ServerPlayer`，无供电护甲，满电纳米剑开机后，分别放槽 0、1、9。各调用 128 次原版 `Inventory.tick()`，经 `ItemStack.inventoryTick` 到实际物品更新入口，均仍为 160000 EU，重新读取的计时均为 0。正常应分别扣除 512、512、32 EU。

128 次调用是同步驱动原生更新入口，不是等待 128 个服务器自然 tick，也不是客户端手工实测。原有命中测试直接调用物品 `hurtEnemy`，验证一次扣 400 EU；未在本轮模拟完整玩家攻击输入。

这是断言当前错误行为的审计测试，通过表示问题已复现，不表示修复成功。临时测试运行后已从源码移除，避免把错误行为固定为常规回归；保留 [测试片段](temporary-tests.java.txt)、[XML](gametest.xml) 与 [日志](gametest.log)。生产源码、版本、锁及 JAR 保持不变。没有运行完整回归或游戏客户端，也没有修改玩家存档。
