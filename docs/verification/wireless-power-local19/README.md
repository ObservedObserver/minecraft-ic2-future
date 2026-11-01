# 无线输电 local19 验证

完成于 2026-11-01。基线 `d6610cd8`，用户确认四款 art-v12 定稿并授权完整开发，四级数值明确按草案试玩后调整。功能和配方见 [使用与实现](../../design/wireless-power-implementation.md)。本次没有修改玩家存档或既有特斯拉线圈用途。

## 本次结果

| 检查 | 命令或入口 | 结果 |
| --- | --- | --- |
| 完整源码构建 | `./dev build ic2`；最终合并运行 `./dev gametest ic2 -- assemble test` | 通过，生成 local19 JAR |
| JUnit | 同上 `test` | 8 项通过，见 `TEST-*.xml` |
| 原生完整回归 | `./dev gametest ic2 -- assemble test` | 605 项 IC2 用例，0 失败，见 [完整 XML](full-gametest.xml) |
| 无线专项 | 从最终完整报告筛选 | 20 项通过，见 [专项 XML](wireless.xml) |
| 实际客户端 | 候选 JAR + 独立验证探针，经生产交互控制器、槽位操作和 GUI 点击发包 | 装核、收发切换、两点配对、真实电网供电、缓存保护与确认清空通过 |
| 真实保存重启 | 独立专服 `save-all flush`、`stop`、重新启动相同 JAR | 链接、双方身份、内核、模式和小数电量保留，启用后正常续传 |
| 静态资源与仓库 | `./dev check`、`python3 tools/wireless_power_assets.py check`、`git diff --check` | 通过；10,826 个 JSON 解析，美术 21 模型、56 贴图、80 状态组合 |
| 生产资产与产物 | 逐字节比较冻结美术及 JAR 条目 | 82 个模型、贴图及方块状态文件与 art-v12 相同；8,158 个编译类／资源条目与候选 JAR 相同 |

[产物清单](artifact.json)记录服务器、客户端和构建目录三份 JAR 的相同 SHA-256。候选文件为 `mods/ic2/build/libs/ic2-neoforge-26.3.0-local.19.jar`，8,845,169 字节，SHA-256：

```text
49495823f587ec25d4365c107878c641ffd2c1b8c3eacf1a3a5ba209f9fc52cb
```

## 测试覆盖和修正

20 项无线回归覆盖四级功率与损耗、满／部分接收空间、小数守恒、缺核／红石／关闭／等级不符暂停、替换与重新配对失效、收发方向、电压包和 tick 输出限额、带电模式锁定、保存加载、掉落保电、工具配对与双方权限、真实电网链路、五个合成配方及带电水晶拒绝、过压、原生掉落数量、关闭和二次确认、已加载但不运行的远端、距离与模式检查，以及方块原生交互让配对工具继续执行。

第一轮发现 `shouldTickBlocksAt(long)` 需要区块位置编码，误传方块编码会令传输始终停机。修复为 `ChunkPos.pack(pos)` 后验证通过；保留 [首次失败报告](first-run.xml)。

实际客户端发现通用机器右击先打开界面，吞掉频率变送器的 `Item.useOn`。新设备在手持该工具时返回 `PASS`，其余正常配置仍开 GUI。增加原生交互回归并重跑完整 605 项。保留 [客户端首次失败](client-pair-first-failure.json)，最终通过结果见 `pair.json`。

## 真实客户端与重启证据

隔离目录是 `.local/wireless-power/`。使用当前 Gradle 导出的类路径和正式候选 JAR，排除主工程的 exploded classes。客户端额外安装独立 `wireless-client-probe.jar`，源码为 [WirelessClientProbe.java](WirelessClientProbe.java)，未打入生产 IC2 JAR。探针通过实际 `MultiPlayerGameMode.useItemOn`、`handleContainerInput` 和 GUI 点击操作生产协议，服务端数据从 RCON 读取。控制脚本见 [verify.py](verify.py)。本地离线服务器仅监听 127.0.0.1，测试凭据只在忽略目录，未归档。

- `gui_tx.json` / `gui_rx.json`：原生右击打开中文 GUI，移动铜核入槽，接收端通过 GUI 切换模式。
- `pair.json`：手持频率变送器依次点击两端，界面不抢走工具交互；创世发电机输入发送端，远端电池盒获得 EU。界面同步实际电量与损耗，带电点击模式按钮保持 TX。
- `gui_state.json`：通过 GUI 关闭设备，移出再插回内核，电量不变；第一次清空点击不扣电，第二次点击才清零。
- `before_restart.json` / `after_restart.json`：两个端点分别保存 123.125 和 456.75 EU，关服后重新启动，电量、身份和链接仍相同。启用后发送端归零，接收端变为约 555.25 EU，增量 98.5 EU，等于 123.125 × 80%。[重启结论](restart-result.json)保留实际浮点数与容差。

最初的重启脚本用 NBT 十进制字符串匹配 `555.25d`，实际为 `555.2500000000001d`；改为 1e-8 EU 误差比较，并对已经采集的原始前后记录重新核对身份及电量通过。此处是测试断言问题，没有为它改变生产输电计算。

原生模型及贴图在实际客户端已显示，中文 GUI 无缺字或标签溢出。游戏实拍见 [四款整机](in-game-family.png)、[铜款近景](in-game-copper.png)和[工作界面](in-game-gui.png)。截图使用实际方块，不是物品展示实体或网页模型。

测试启动时关闭了 NeoForge 的既有模组警告弹窗，以便自动连接；日志仍保留 OnlyIn／logoFile 历史警告。离线验证账号会产生 Realms 授权提示，未作为功能通过依据。

## 范围和复现

运行命令先设置本机 JDK 25 的 `JAVA_HOME`。运行清单导出见 [runtime.init.gradle](runtime.init.gradle)，启动脚本见 [launch.py](launch.py)；它们依赖当前工作树和导出的运行清单，不以历史绝对路径作为构建依赖。测试顺序为 `setup → gui_tx → gui_rx → pair → gui_state → before_restart → stop → 重启服务器 → after_restart`，展示截图在此后拍摄，不能先用展示场景覆盖保存夹具。

仅验证 IC2 单模组环境，未重跑完整八模组联动、第三方保护插件、Windows、第三方光影或长期多人负载。正常保存重启通过，不等于两区块具备断电崩溃事务原子性。未改变历史已交付 `pack/mods.lock.json`，未制作新整合包 ZIP 或远端发布。

原始日志、隔离世界及测试用 JAR 留在忽略目录 `.local/wireless-power/`；仓库只保存源码、必要资源、紧凑结果和截图。测试进程收尾后停止，既有网页美术 Dev Server 不受影响。
