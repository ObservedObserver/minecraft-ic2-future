# TeaCraft 成熟茶树右键核查

2026-11-03，基线为 `5c93fafd80e44322ed14e0c5df447e48a4b708bd`，开工工作树干净。范围是检查玩家报告的成熟茶树无法右键问题，本轮未修改第三方模组或交付包。

后续用户已授权修复，源码维护版 `1.4.19-local.1` 已恢复入口并完成剪刀对照与保存重启验收，见 [修复记录](../teacraft-harvest-local1/README.md)。以下保留原版 1.4.19 的历史核查结果。

## 结论

TeaCraft 1.4.19 存在空手采叶入口缺陷。`TeaBushBlock.useItemOn` 对非剪刀返回 `InteractionResult.PASS`，但 Minecraft 26.3 的客户端 `MultiPlayerGameMode.performUseItemOn` 和服务端 `ServerPlayerGameMode.useItemOn` 都先调用方块的 `useItemOn`，空手也经过此处。只有返回 `TryEmptyHandInteraction` 且为主手时，才继续调用 `useWithoutItem`。应转入默认采叶的分支需要返回 `TRY_WITH_EMPTY_HAND`，普通 `PASS` 不会转入。

因此成熟 `age=3` 的茶树空手右键无效果，普通手持物也不能转入采叶。已有采叶方法本身可以产生鲜叶、写入产地并将树退回 `age=2`。这不是缺少配方或 IC2 作物架联动的问题。

原版剪刀走单独分枝分支，本次在成熟树上正常获得 2 棵茶苗、耐久消耗 1，树退回 `age=0`。`age=2` 只是成树，仍不可采叶或分枝；骨粉最多催到此阶段。如果玩家在剪刀下也失败，需要继续核对实际实例 JAR、HUD 可采状态、Shift 与交互事件，不能把两种现象都归因于上述 `PASS`。

## 实际运行

目标为 Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25.0.1。使用与当前交付清单一致的 TeaCraft JAR，SHA-256：

```text
7f1cf5386b9244d9c75771aa20ae3f0a584c36a4d32b615917bc59854a231ee4
```

隔离新世界只加载 TeaCraft 和检查探针，不加载 IC2、暮色、Iris、Sodium 或其他第三方模组。探针使用 NeoForge FakePlayer，生存模式、不蹲下，在泥土上预设茶树状态，经真实服务端 `player.gameMode.useItemOn` 分发操作。最后一行单独直接调用 `useWithoutItem` 作为对照。

| 操作 | 树龄变化 | 产物／耐久 | 返回值 |
| --- | --- | --- | --- |
| 成熟树，空手，服务端分发 | 3 → 3 | 无产物 | PASS |
| 成熟树，木棍，服务端分发 | 3 → 3 | 无产物，木棍保留 | PASS |
| 成熟树，剪刀，服务端分发 | 3 → 0 | 2 棵茶苗，消耗 1 耐久 | SUCCESS |
| 成树未可采，剪刀，服务端分发 | 2 → 2 | 无产物，不消耗耐久 | PASS |
| 成熟树，直接调用采叶方法 | 3 → 2 | 本次得到 3 片温带鲜叶 | SUCCESS |

结果见 [result.json](result.json)，完整探针见 [TeaInteractionProbe.java](TeaInteractionProbe.java)。探针在启动事件执行，结果写出后关闭自己创建的专服；不是原生 GameTests 报告，也不是实际鼠标／客户端网络验收。

本次执行 `python3 .local/teacraft-interaction-audit/run.py`，脚本编译探针并以 `net.neoforged.fml.startup.Server --nogui` 启动，退出码为 0。临时启动脚本、完整日志、探针 JAR 和新世界保存在忽略目录 `.local/teacraft-interaction-audit/`。复用当前仓库 IC2 `build/moddev/artifacts` 的合并游戏 JAR、现有依赖 classpath 及 `.local/logistics-art/runtime` 的 JDK；未重新构建 IC2，也未把 IC2 加入测试模组列表。服务器日志含空平坦世界生成设置的 `No key layers` 信息，世界仍完成创建并运行全部五组操作。没有读取或修改玩家世界。

另已执行 JAR SHA-256、`javap -c -p` 字节码复核和游戏源码检查。`git diff --check` 与 JSON 结果静态核对通过。本轮未制作修复版、未改版本号或 `pack/mods.lock.json`，未执行完整整合包客户端、实际输入或保存重启验收。

## 来源与后续修复范围

锁定上游源码 [TeaBushBlock.java](https://github.com/heiheids/tea-craft/blob/cc4bc481463ebf3a497dfdec388a810e3e473605/tea-craft-neoforge-26.3/src/main/java/com/heishandashu/teacraft/block/TeaBushBlock.java) 的右键方法与随包字节码一致。当前 NeoForge 游戏源码来自本仓库缓存 `mods/ic2/build/moddev/artifacts/minecraft-patched-26.3.0.83-sources.jar`，已对照实际运行的合并游戏 JAR 字节码。

后续修复应只调整非剪刀交互的采叶回退，保留剪刀未成熟时的拒绝与成熟分枝行为，并经游戏分发入口回归。不要仅直接调用 `useWithoutItem`，否则会绕过本次缺陷。需要新增第三方源码维护或独立兼容补丁时，单独确定维护形式并验证候选 JAR。
