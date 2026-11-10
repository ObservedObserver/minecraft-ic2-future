# 爆破矿机 local2 验证

2026-11-10。基于 `feat(art): add blast quarry models and interactive review` 的已接受 art-v1 实装到 IC2 Infrastructure local2。只修改扩展及其资源、测试和文档，未改 IC2 生产代码、旧盾构机玩法、冻结美术或完整发行包锁。

## 最终产物

- 生产 JAR：`mods/infrastructure/build/libs/ic2-infrastructure-26.3.0-local.2.jar`，321,908 字节。
- SHA-256：`f361464b839918350dacda4adfb88d5ea084efd7c0d64db5abba97c1ea05551d`。
- 独立更新包：`.local/releases/IC2-Infrastructure-BlastQuarry-local2.zip`，仅包含该 JAR 与 Markdown 使用说明；已解包比对 JAR 字节。
- [产物清单](delivery.json)保存 ZIP 大小、哈希和检查结果；[两种 IC2 版本的最终 JAR 清单](final-jars.json)保存测试使用的精确依赖。

替换旧 `ic2-infrastructure-26.3.0-local.1.jar`，保留原 IC2 与其他模组。不要同时放置两个基础设施版本。完整包与 LAN 首页未在本任务更新。

## 构建和静态检查

使用仓库 JDK 25，Minecraft 26.3、NeoForge 26.3.0.83。

```sh
./dev build infrastructure -- --offline
./dev gametest infrastructure -- --offline
./dev gradle infrastructure gameTestJar --offline
./dev gradle infrastructure runtimeManifest --offline
python3 docs/verification/blast-quarry-local2/jar-tests.py
python3 tools/blast_quarry_assets.py check
python3 tools/blast_quarry_runtime_assets.py check
./dev check
```

已通过：214 个立方体与 10 组美术源一致性、46 个运行资源一致性、四项新配方的原版发现进度，以及全仓 JSON／发行清单检查。`./dev check` 解析 11,407 个 JSON；见 [输出](workspace-check.txt)。生产 JAR 中没有独立测试源集。

## 原生测试

最终为 **101 项扩展 GameTests 全通过**，其中 71 项既有盾构机回归，30 项新爆破矿机测试。分别通过源码运行和最终生产 JAR 运行；最终 JAR 还使用已交付 IC2 local30 重跑同一 101 项。

- [源码报告](gametest-final-source.xml)
- [最终 JAR + IC2 local31](gametest-final-jar-current.xml)
- [最终 JAR + IC2 local30](gametest-final-jar-local30.xml)
- [首轮 95 项报告](gametest-initial.xml)，后续增加真实供电、拆除返还、组装取消、同层复查、人工重启、真实漏斗场景。

新用例覆盖独立 3×3、空气不扣耗材、缺电缺 TNT、余量续用、满仓保留随机掉落、吸水与源／流动岩浆冷凝、外部流体边界、容器和基岩、原生破坏事件取消及回调修改、库存事务回滚、实际漏斗输入输出、5×4 自定义矩形、非整三格边缘、断轨与修复、所有权／距离、组装和拆除材料守恒、逐层开挖、服务端小数位移动／障碍、IC2 真正电网的 18 个低压包以及完整状态序列化。

## 十四生产模组客户端

在 macOS 隔离新存档运行十四个生产模组，附加测试探针共十五个 JAR；精确哈希见 [功能测试清单](client-mods-functional.json)。Iris 和 Sodium 在场，未开启光影包。实际界面、鼠标点击和容器网络输入由 `QuarryClientProbe.java` 驱动，探针不进入交付。

`client-test.py` 首次启动，加载现有隔离测试存档，布置固定测试区域，再用原生 Shift 容器操作装入矿机、TNT、电池和两个插盒，点击组装与开始按钮。没有调用内部工作方法替代客户端验收。

| 场景 | 结果与证据 |
| --- | --- |
| 6×6 轨道组装 | 从玩家铺设的主轨和横梁读出尺寸，横梁收纳成移动结构；[组装快照](assembled.json)、[菜单截图](controller-before-assembly.png)。 |
| 轨道两层开挖 | 收到 72 圆石，消耗 2 TNT，余量 56 格；[结果](rail-complete.json)、[移动截图](rail-working.png)。 |
| 独立两层开挖 | 收到 18 圆石，消耗 1 TNT，余量 46 格；真实 IC2 电池盒共送入 9,984 EU，开挖后 7,680 EU；[结果](solo-complete.json)、[菜单](independent-menu.png)。 |
| 满仓等待 | 新一层故意填满货仓，机器停在批次 3,3，保留地形和耗材；[快照](cargo-wait.json)、[截图](cargo-wait.png)。 |
| 正常保存、关闭 JVM、重启 | 测试先暂停并隔离充电，原生保存退出后启动新 JVM。[退出前](before-restart.json)与[重启后](after-restart.json)全部字段一致，包括两台机器所有槽位、EU、TNT 额度、坐标、所有者与状态。此处验证的是主动暂停后的重启；运行标志和小数坐标序列化另有原生用例。 |
| 重启继续工作 | 用菜单重新开始，清掉整层剩余 36 格，得到 36 圆石，额度 56→20；包含同层重新扫描，不漏掉游标之前的残留方块。[结果](resume-complete.json)、[菜单](restarted-menu.png)。 |

[客户端结果](client-result.txt)记录两个独立 JVM 的通过结果。首次客户端脚本将“退出完成”误当作“命令失败”，原因是探针退出前没有确认消息；游戏本身正常保存退出。修正测试探针后重新完整运行通过，[原失败记录](initial-client-harness-failure.txt)保留。

功能验证后另开一次客户端拍摄外观，给已挖空范围补外围展示地形并清理测试遗留掉落实体，没有改动生产 JAR。下面是原生截图，外围布景不作为开挖数量证据。清单见 [展示实例](client-mods-presentation.json)。

![原生客户端中的矩形作业站与独立矿机](in-game-quarry.png)

## 验收边界

Windows 原生界面、启用光影包、多人长期负载、第三方领地插件组合、最大 64×64 连续施工与崩溃瞬间跨区块原子保存尚未实测。原生专服 GameTest 加载通过，不等同于十四模组完整专服的长期验收。

机器不常载。默认矩形上限 32×32；活动梁为固定控制端渲染的机构，不是可乘坐或承载建筑的独立碰撞实体。流体不会向矩形外扩大清除，外部水源需先隔离。正常退出重启通过，不承诺突然断电时世界区块与库存绝对同时落盘。

玩法、搭建图和试玩参数见[使用与实现](../../design/blast-quarry/implementation.md)。
