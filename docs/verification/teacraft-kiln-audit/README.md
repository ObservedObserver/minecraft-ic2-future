# TeaCraft 窑炉计时核查

2026-11-03，基于 `main` 的 `757ffe47`，开始时工作树干净。用户要求研究窑炉反复显示约 `23:xx`、六件一起烧不出成品的原因。已补充确认：成品格全空，燃料一次放一组煤。用户现场的运行 JAR、区块坐标、加载器选区与供电尚未读取，是否目击计时增大、是否曾退出游戏仍待确认。

后续[代码审查与补充复现](../teacraft-kiln-review/README.md)已发现并复现“已有燃料时服务端不点火、客户端库存同步假点火、远离返回后本地倒计时重启”的组合缺陷。本报告保留首次对照的实际范围与结果；其中“未复现”只针对先放坯料再加煤的旧夹具，不能代表已排除此问题。继续维护以补充报告为准。

## 结论与范围

本次没有复现“六件加一组煤导致计时反复重置”。维护源码的原生测试，以及已交付生产 JAR 的隔离客户端均能烧出六件。不能据此认定用户现场正常，也不能将根因直接归为区块卸载。

确认了两件事：界面 `24:00` 表示一个游戏日的时、分，正常 20 TPS 下相当于现实 20 分钟；成品格堵塞另有已复现的完成进度丢失问题，但与用户所述成品格全空不符。

本次只增加调查测试、探针源码和记录，没有修改生产 Java、版本号、配方、计时、交付 JAR 或整合包清单。没有发布新 issue／PR。未操作玩家实例和存档。

## 版本与源码入口

测试环境为 Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25 / macOS。客户端仅安装 TeaCraft 与诊断探针，生产 TeaCraft 为 `1.4.19-local.1`，808388 字节，SHA-256：

```text
087d2c30608cc9f0622808ea006fe3de44a6f4b569ed9300ac0341c3ce8ed510
```

见 [artifact.json](artifact.json)。本次回读[作者 main](https://github.com/heiheids/tea-craft/tree/cc4bc481463ebf3a497dfdec388a810e3e473605) 仍为原导入基线。以下四个文件与本机独立上游 clone 的原文件逐字节相同：

- [ClayKilnBlockEntity.java](../../../mods/teacraft/src/main/java/com/heishandashu/teacraft/block/ClayKilnBlockEntity.java)：`BURN_TICKS=24000`，`tryStartBurning` 仅在所有计时均非正数时开始，一批消耗 8 个燃料；每个坯料同时递减。
- [ClayKilnBlock.java](../../../mods/teacraft/src/main/java/com/heishandashu/teacraft/block/ClayKilnBlock.java)：服务端 ticker 推进加工，客户端 ticker 只递减显示。
- [ClayKilnMenu.java](../../../mods/teacraft/src/main/java/com/heishandashu/teacraft/menu/ClayKilnMenu.java)：容器数据同步剩余 tick，菜单打开本身不重新点火。
- [ClayKilnScreen.java](../../../mods/teacraft/src/main/java/com/heishandashu/teacraft/client/ClayKilnScreen.java)：显示优先取客户端方块实体，其次取菜单同步值；将 24000 tick 映射为 `24:00`，没有标注单位。

源码注释仍有“200 tick / 10 秒”等过时内容，实际运行常量是 24000，不能据注释推断烧制时间。`23:xx` 在正常 TPS 下只覆盖刚开始约 50 秒，持续反复停在此范围仍值得调查。

## 本次执行的原生测试

```sh
JAVA_HOME="$PWD/.local/logistics-art/runtime/jre.bundle/Contents/Home" ./dev gametest teacraft -- --offline
```

复用已存在的 JDK 25 和共享 Gradle 缓存，开始时可用空间约 29 GiB。首次新增测试因 ticker 泛型编译错误未运行；显式使用 `ClayKilnBlockEntity.TYPE` 后重跑成功。最终 XML 中 21 项 `teacraft:*`，0 失败，见 [native.xml](native.xml)。原采茶 13 项此次也实际执行通过。

新增 [TeaKilnAuditTests.java](../../../mods/teacraft/src/gameTest/java/com/heishandashu/teacraft/test/TeaKilnAuditTests.java) 的 8 项：

| 检查 | 结果与覆盖边界 |
| --- | --- |
| 1 件、6 件分别配 8 煤、64 煤，共四组 | 经过方块注册的生产 ticker 完整推进 24000 次，每步计时严格减一，产物与独立快照一致，只扣 8 煤；六件含茶杯、盖碗、壶 |
| 原生世界调度 | 六件、64 煤，真实运行 80 个服务端 tick，恰好递减 80，燃料仍 56 |
| 保存数据读回 | 六件推进 4321 tick 后，经 `saveWithFullMetadata` / `BlockEntity.loadStatic` 得到 19679 剩余 tick；库存、点火状态、煤保留，继续完成六件。属于序列化测试，不是 JVM 重启 |
| 重开菜单、重复点火、补燃料 | 服务端菜单重复构造、广播、关闭与重复点火，随后补煤，进度不回升并完成六件。真实客户端网络另见下节 |
| 成品格满的观察用例 | 全满时烧到 0，坯料仍在而点火状态关闭；取走成品后不会恢复输出；重新点火又扣 8 煤并重开完整 24000 tick |

完整周期的四组与序列化测试显式调用注册 ticker，不能把它们称为等待了现实 20 分钟。`kiln_full_output_observation` 是当前缺陷的调查见证，绿色表示复现了所记录缺陷；后续修复应改为正确完成／等待输出的断言，不能保留旧错误作为兼容要求。

## 已交付 JAR 的客户端对照

隔离新世界，放六个茶杯坯料、64 煤，右侧全空。探针只负责夹具和记录，通过 `MultiPlayerGameMode.useItemOn` 发出交互并经过生产网络打开界面，没有直接在客户端构造菜单，也没有改生产计时。交互由 API 发起，不是人工鼠标操作。

玩家位于炉旁，反复关闭／打开菜单；使用原版 `/forceload add 0 0` 保持窑炉区块运行，传送到 512 格外再回来。记录客户端方块实体、菜单和服务端，见 [client-result.json](client-result.json)：

| 阶段 | 服务端剩余 tick | 菜单剩余 tick | 服务端时钟 | 煤 | 坯料／成品 |
| --- | ---: | ---: | --- | ---: | --- |
| 第一次打开 | 23800 | 23801 | 23:48 | 56 | 6／0 |
| 关闭后再开 | 23600 | 23601 | 23:36 | 56 | 6／0 |
| 人在远处，客户端已无此方块实体 | 23500 | 无菜单 | 23:30 | 56 | 6／0 |
| 回到炉旁再开 | 23300 | 23301 | 23:18 | 56 | 6／0 |
| 完成 | 0 | 0 | 00:00 | 56 | 0／6 |

客户端方块实体在四次可读取时均与相应服务端采样一致；菜单相差 1 tick 是采样／网络时序。截图和 JSON 非同一帧，首张截图显示 `23:49`。用 [first-open.png](first-open.png) 和 [finished.png](finished.png) 核对了真实窑炉界面的六件坯料、56 煤和最终六格成品。

回到炉旁后执行 `/tick sprint 24000`，由真实世界调度完成剩余加工，未调用 `finishBurningForTest`、未直接清零计时。原版报告加速约 1517 TPS。此操作验证完整游戏刻周期，未模拟现实等待、长期低 TPS 或网络卡顿。

探针源码为 [KilnClientProbe.java](KilnClientProbe.java)，只临时编译进忽略目录下的独立诊断 JAR。原始日志、新测试世界和临时启动器在 `.local/teacraft-kiln-audit/`，复用现有运行时和依赖；本次客户端已正常保存、关闭 JVM。没有把测试探针交付给玩家。

## 区块加载能解释什么

读取本工程实际 NeoForge 26.3.0.83 patched sources：`LevelChunk.isTicking` 要求区块达到 `BLOCK_TICKING` 且 `ServerLevel.areEntitiesLoaded` 为真，才能调用方块实体 ticker。窑炉不按现实时间补进度；没有运行 tick 时保持剩余值，正常保存读回也保持该值。

当前 IC2 [加载器实体](../../../mods/ic2/src/main/java/ic2/core/block/machine/tileentity/TileEntityChunkLoader.java) 与 [票据逻辑](../../../mods/ic2/src/main/java/ic2/core/ChunkLoaderLogic.java) 使用模拟／加载票据，持续供电时可让选定区块运行。加载器自身所在区块必选，最多 9 个选定区块，其他区块需要在界面选择。默认每个选定区块每 tick 消耗 1 EU，实际以配置为准。加载器“在附近”不证明炉子所在区块已选中、持续有票据和电量。本次没有实测玩家现场的 IC2 设备。

整台游戏停止或暂停也会停止计时，区块加载器不能让关闭的单人世界运行。当前原版专服 `pause-when-empty-seconds` 默认 60，无玩家达到阈值时服务器会暂停世界 tick；若玩家实际使用专服，需核对自身配置和日志，不能凭默认值认定现场原因。

## 现场下一步取证

先保留这台炉子的状态，不拆炉、撤销坯料或重新补燃料来制造新一轮。需要区分玩家在同一局内离开、退出世界后回来，以及是否实际目击数字增大。

有命令权限时，在窑炉实际坐标执行以下读取，间隔约 10 秒再读一次，同时记下界面数字和煤数量：

```text
/data get block X Y Z burn0
```

本次现场填满六格，因此 `burn0` 对应第一件。正常 20 TPS 时 10 秒约减少 200。然后核对离开时的服务端读数和回来时读数：

| 观察 | 可支持的判断 |
| --- | --- |
| 服务端减少，界面回到更大值 | 客户端显示／同步问题，需记录两端数据 |
| 人在炉旁减少，远离后基本不减 | 优先查实际区块模拟、加载器选区和供电 |
| 服务端读数增大 | 确有重新计时；若煤同时再少 8，优先追重复点火；否则追数据重载／回滚 |
| 服务端到 0、坯料仍在且成品格空 | 与本次正常对照不同，需抓全部库存、六个 `burnN`、`lit` 及加载 JAR |

以上是取证分流，不是已证实的现场根因。未进行用户存档复现、完整十模组 IC2 加载器联动、Windows 或真实退出重启的窑炉验收。应取得现场证据后再决定是否修复／向作者提交此问题。
