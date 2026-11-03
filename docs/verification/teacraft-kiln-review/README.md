# TeaCraft 窑炉代码审查与计时重置复现

2026-11-03，开始基线 `26d2b30e`。用户要求继续代码审查，补充现象为离开足够远再返回后发生；不要求用户先提供完整复现条件。本次审查明确找到了组合缺陷，并用已交付生产 JAR 复现了客户端卸载／返回后的倒计时重启。

同日后续已在 `1.4.19-local.2` 完成修复与验证，并提交上游 issue #3／PR #4，见 [local2 记录](../teacraft-kiln-local2/README.md)。以下保留修复前审查时的源码状态、复现和边界。

开工时 IC2 无线配对审计已有未提交源码和测试，本 session 不修改、暂存或提交它们。共享文档的 TeaCraft 部分与无线部分分开处理。当前报告只包含窑炉相关审查、调查用例及证据，生产代码和发布包未改。

## 主要结论

当炉内先有足够燃料，再通过拉坯机放入坯料时，服务端不会启动烧制；客户端打开菜单、接收库存却会自行点火并倒数。界面优先使用客户端计时，所以服务端明确同步的 0 被忽略。走远导致客户端卸载方块实体，返回并重开菜单会再次执行客户端点火，显示重新从 `24:00` 降到 `23:xx`，而服务端从未开始加工。

生产 JAR 实测中，服务端区块始终用原版 `/forceload` 保持运行，客户端卸载得到确认。此缺陷不需要服务端区块卸载。用户现场是否每次均走此路径尚未读取存档确认，但它已经稳定复现了“六个坯料、成品格全空、整组煤、远离再返回重置且不出货”的完整表现。

上一轮[正常对照](../teacraft-kiln-audit/README.md)固定先放坯料、再加燃料；该顺序会正常触发服务端点火。此前“未复现”的结论仅适用于已测顺序，不能据此排除本轮发现的缺陷。

## 审查发现

### P1：已有燃料时接收新一批坯料，服务端不启动

[ClayKilnBlockEntity.addBlank](../../../mods/teacraft/src/main/java/com/heishandashu/teacraft/block/ClayKilnBlockEntity.java) 第 116–118 行只写库存并标记保存。`tickBurning` 只推进已有正计时，不会检查等待加工的坯料。生产点火入口只有燃料槽写入、手持燃料右键和菜单按钮 100。拉坯机 `make`／图样菜单不会触发它们。

两种普通操作都会进入此状态：先向空炉放 64 煤再下六件坯料；上一炉烧完剩 56 煤，取走成品后继续下六件坯料。新增两项原生用例通过真实拉坯机菜单入口各下六单，再推进完整 24000 次注册 ticker，确认仍有六个坯料、无成品、燃料未消费、服务端计时为 0。

菜单虽然定义 `BUTTON_IGNITE=100`，当前 `ClayKilnScreen` 没有创建或发送此点火按钮，不能将它当作玩家已有的正常补救入口。满 64 煤时，手持燃料右键也会在“燃料满”分支提前返回，尚未到 `tryStartBurning`。

修复需要提供可达的服务端批量点火过程。不能简单在 `addBlank` 收到第一件就立即点火，否则 `lit` 锁会拒绝后面五件，将六件一炉破坏成单件。应保留批量下单能力，并覆盖两种燃料／坯料顺序及上一炉余煤的场景。

### P1：客户端接收库存会执行点火，界面忽略服务端的 0

[ClayKilnBlockEntity.setItem](../../../mods/teacraft/src/main/java/com/heishandashu/teacraft/block/ClayKilnBlockEntity.java) 第 411–412 行无端侧限制，燃料足够便调用 `tryStartBurning`；后者同样没有服务端限制，会改 `burnLeft`、`lit` 和本地燃料。`syncToClient` 的服务端判断只限制发包，没有阻止之前的状态变更。

实际游戏调用链是客户端 `ClientPacketListener.handleContainerContent` → `AbstractContainerMenu.initializeContents` → `Slot.set` → 共享的窑炉 `setItem`。菜单按“六坯料、六成品、燃料”的次序写入。服务端还没点火时，客户端最后写燃料就能点燃前面已经写入的坯料。

[ClayKilnScreen.extractLabels](../../../mods/teacraft/src/main/java/com/heishandashu/teacraft/client/ClayKilnScreen.java) 第 155–156 行优先使用本地 `remainingTicks`，只在本地值不大于 0 时才读菜单。因而菜单同步的真实剩余 0 无法纠正本地假倒计时。服务端空闲时 `changed=false`，也不会每秒发送烧制中的方块实体更新来覆盖它。

这会同时制造假火焰、假进度和假燃料扣除。重新打开菜单可纠正煤显示，但不会清掉仍为正数的客户端计时；客户端卸载后，服务端的初始数据再次带来 0，菜单库存初始化又启动一轮假倒计时。

修复应让点火／扣燃料只在服务端发生，并让界面服从服务端菜单数据，包括 0。客户端插值不得成为独立加工状态，也不能通过库存同步反过来启动加工。此项与上一项应一起验证，否则只移除假倒计时仍会留下实际不启动的问题。

### P2：Shift 搬运混用了菜单编号和容器编号

[ClayKilnMenu.quickMoveStack](../../../mods/teacraft/src/main/java/com/heishandashu/teacraft/menu/ClayKilnMenu.java) 第 231–232、247–248 行将容器编号直接作为菜单编号使用。实际对应关系如下：

| 内容 | 容器槽号 | 菜单槽号 |
| --- | --- | --- |
| 坯料 | 1–6 | 0–5 |
| 成品 | 7–12 | 6–11 |
| 燃料 | 0 | 12 |
| 玩家背包 | 玩家自己的编号 | 13 起 |

经 `menu.clicked(..., ContainerInput.QUICK_MOVE, ...)` 复现：背包中的煤被尝试送入菜单槽 0，也就是不可放入的第一个坯料格，因此搬入失败；第一个成品菜单槽 6 被错误拦为坯料，无法 Shift 取出，而第二个成品槽 7 可正常搬出。原版点击分发先检查 `mayPickup`，故不能把直接调用 `quickMoveStack` 对坯料槽 0 的风险夸大成已证实的玩家绕过。

此问题与计时重置根因独立，后续应单独修复编号映射并补实际点击回归。

### P2：成品格满时完成进度丢失

上一轮已复现。`tickBurning` 将某件计时归 0 后调用 `moveToOutput`，满槽直接返回，但不会保留“已烧好等待输出”的状态；腾空后不重试，再点火会重新计时并再收 8 煤。与本轮空成品格复现无关，不能拿它替代主要根因。修复及 PR 宜与主要缺陷分开。

## 生产 JAR 的完整复现

同一已交付 `1.4.19-local.1`，Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25 / macOS。JAR 为 808388 字节，SHA-256：

```text
087d2c30608cc9f0622808ea006fe3de44a6f4b569ed9300ac0341c3ce8ed510
```

只安装该生产模组与独立诊断探针，新隔离世界，不接触玩家存档。探针源码见 [KilnReloadProbe.java](KilnReloadProbe.java)，产物信息见 [artifact.json](artifact.json)。

1. 先给空炉 64 煤，再经相邻拉坯机的生产 `make` 方法下六个茶杯坯料，右侧全空。fixture 不直接改计时，不调用测试完成方法。
2. `/forceload add 0 0` 保持服务端窑炉区块运行。
3. 使用真实客户端交互分发与生产网络开菜单，记录两端计时和库存。
4. 关菜单、再打开；之后传送到 512 格外，确认客户端 `getBlockEntity` 返回空，再传送回来并重开菜单。
5. 用原版 `/tick sprint 2400` 额外推进服务端 tick，确认仍未加工，而非仅等待时间不足。

| 阶段 | 客户端 tick | 菜单权威 tick | 服务端 tick | 客户端煤 | 服务端煤 | 坯料／成品 |
| --- | ---: | ---: | ---: | ---: | ---: | --- |
| 初次打开 | 23900 | 0 | 0 | 56 | 64 | 6／0 |
| 近处关后再开 | 23700 | 0 | 0 | 64 | 64 | 6／0 |
| 512 格外 | 客户端已卸载 | 无菜单 | 0 | 无 | 64 | 6／0 |
| 返回并重开 | 23900 | 0 | 0 | 56 | 64 | 6／0 |
| 额外推进 2400 tick 后 | 23800 | 无菜单 | 0 | 56 | 64 | 6／0 |
| 最后重开 | 23700 | 0 | 0 | 64 | 64 | 6／0 |

从 `23700` 回升到 `23900` 是客户端重载后重置；原始服务端游戏时间在 [client-result.json](client-result.json) 中从 301 持续推进到 3354，而六件始终不加工。截图 [first-open.png](first-open.png)、[returned.png](returned.png) 与 [still-not-burning.png](still-not-burning.png) 可见假火焰、`23:xx` 及空成品区。截图与 JSON 非同帧，可能有约 1 游戏分钟的文字差异。

这不是人工鼠标操作，菜单通过客户端 API 发出生产交互。未做完整十模组 IC2 加载器联动，但原版强制加载的对照已证明该缺陷不依赖服务端卸载。未做 Windows、网络丢包或真实退出重启测试；这些不影响本次已得到的两端状态矛盾证据。测试客户端已正常保存并退出 JVM。

## 本次原生测试与检查

```sh
JAVA_HOME="$PWD/.local/logistics-art/runtime/jre.bundle/Contents/Home" ./dev gametest teacraft -- --offline
```

新增四项调查见证到 [TeaKilnAuditTests.java](../../../mods/teacraft/src/gameTest/java/com/heishandashu/teacraft/test/TeaKilnAuditTests.java)：先放燃料后下单、上一炉剩煤再下单、Shift 煤搬入、Shift 第一个成品取出。它们断言并记录了现有错误行为；绿色表示缺陷按描述复现，不表示正确功能通过。后续修复要改成正确行为断言。

本次 [native.xml](native.xml) 实际含 25 项 `teacraft:*`，0 测试执行失败；原先 21 项也重新运行。测试均处于独立 `src/gameTest`，不进入生产 JAR。未以“测试全绿”推断代码没有问题。

## 后续修复边界

主要修复需要同时覆盖服务端批量点火、客户端禁止点火和权威同步，保持六件一炉、8 煤收费及原有时长。验证应包含全新炉、余煤炉、两种放入顺序、实际客户端远离／返回和保存重启。不可直接在第一件 `addBlank` 时点火而拒绝后续五件。

Shift 槽位和成品满槽属于独立缺陷，分别补回归，避免把多个不相关修复塞入一个上游 PR。本次只完成审查与复现，没有修改生产行为、升级版本、重打整合包或提交上游 issue／PR。
