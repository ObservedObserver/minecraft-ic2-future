# 卡宾枪 local8 十五模组局域网内测包

2026-11-13，按用户要求将最新卡宾枪并入完整包并在既有局域网服务提供下载。没有改动生产源码，也没有重新构建其他模组。

## 下载与安装

[局域网首页](http://192.168.1.6:8778/) · [完整十五模组 ZIP](http://192.168.1.6:8778/Minecraft26.3-Mods-Firearms-local8.zip)

文件为 `Minecraft26.3-Mods-Firearms-local8.zip`，71,832,436 字节，约 68.5 MiB。SHA-256：`8482b9df0f74f069851d79869e51076d0324280cbf3b0ca52dae00f9f88e85ca`。

需要 Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25。退出游戏、备份存档、移出同模组旧 JAR，将包内 mods 的 15 个 JAR 复制进实例 mods。不用 CMD、PowerShell 或安装器；不含启动器、游戏本体、玩家存档或光影包。见随包 [安装说明](安装说明.md)。

## 内容与来源

- 在 Utilities-local2 上加入 `firearms-neoforge-26.3.0-local.8.jar`。其余 14 个 JAR 与 [前一清单](base.lock.json)逐字节一致，包括 IC2 local31、基建 local4、暮色 local7、唱片 local5、助手 local2、地图与背包整理。独立物流仍另外提供。
- 枪械使用此前通过 51 项 GameTest 的同一最终 JAR，SHA-256 `25cf63837982fa971ae2b476b75b0c6a5e614844c08fecfd545354c818ca23a0`。本轮没有重新执行那 51 项，新增的是十五模组组合实机验证。
- 枪械来源为 2026-11-12 的 `feat(firearms): add modular ammunition crafting and copper models`，提交 `d70d2cd843fd83eeace7befefe36f6a142110773`。随包包含该提交的枪械源码、音频来源说明和原包所有许可／来源文件；不混入其他未提交开发代码。
- 前一交付锁归档为 `pack/history/mods-utilities-local2.lock.json`；新锁对应本包。发布数据见 [release.json](release.json)，包内清单不含 ZIP 自身哈希，仓库发布锁含完整 ZIP 哈希。

## 本轮验证

| 项目 | 结果与证据 |
| --- | --- |
| 组合启动 | 十五个生产 JAR 与最终包逐个匹配；[client-mods.json](client-mods.json)。另加独立观察探针，仅用于隔离验证，不进入交付 |
| 分件合成 | 原版菜单三组各 32 个组件，原生 Shift 取出恰好 32 发，输入全部消耗；[native-crafting-results.json](native-crafting-results.json) |
| 换弹与射击 | 原生 R 键成功换入 30 发；瞄准射击后余 24 发、消耗 6 耐久，目标生命由 100 降至 79；[shooting.json](shooting.json) |
| 制造、补给、维修 | 真实菜单组枪、输出堵塞不扣料、维修保留名称和余弹、逐颗补弹与连点拒绝加速、原版漏斗装匣、耗尽停火均通过；[survival-client-results.json](survival-client-results.json) |
| 逐发结算 | 服务端每 12 tick 增加一发、总量守恒；[manual-server-credits.json](manual-server-credits.json) |
| 正常保存重启 | 退出进程后新 JVM 打开同一隔离世界，组件、枪磨损／余弹、维修名称、工作台和漏斗库存保持；[restart-results.json](restart-results.json) |
| 打包检查 | 15 个 JAR、ZIP 完整性、中文路径解压复制和与客户端产物一致性通过；[release.json](release.json) |
| LAN 下载 | 从本机 LAN IP 完整 HTTP GET 新包并校验长度与 SHA-256；旧 Utilities-local2 包同样可下载且哈希保持；[download.json](download.json)。未从另一台设备代替用户实测 |

![十五模组环境中的射击](firing.png)

首次压弹检查的录制窗口只有 70 tick，墙钟等待与客户端请求调度使第六发发生在录制结束后，导致“录到的声音数等于最终弹数”断言失败。服务端记录六次间隔均为 12 tick，6＋58＝64，总量没有异常。保留 [原失败](initial-capture-failure.txt)、[六次结算](initial-manual-credits.json)和[五次录音](initial-manual-loading-sounds.json)。将测试录制窗口改为 120 tick，保持按键与生产实现不变，重新完整执行生存流程通过；没有放宽每发间隔、库存守恒或声音数量断言。

## 复现与边界

`client.py start` 启动隔离实例，依次运行 `verify_ammunition.py`、`verify_shooting.py`、`verify_survival.py`。等待进程正常退出，再运行 `client.py start` 和 `verify_restart.py`，最后 `client.py quit`。`package.py` 仅组装锁定产物，已存在同名 ZIP 时拒绝覆盖；`publish.py` 复用现有 LAN 服务并核对完整下载。

macOS 客户端与集成服务器完成上述检查，Iris/Sodium 已加载但未启用光影包。未验证 Windows 原生输入、另一台电脑访问、真实远程多人、暮色完整 Boss 和专服。本轮不能代替用户实际手感反馈。已知第三人称换弹／压弹动画未同步，暮色专服及退出阶段网络异常等历史边界仍保留。

日志见 [组合客户端](client-log.txt)及[重启客户端](restart-client-log.txt)。仍有 IC2 `@OnlyIn` 兼容提示、离线测试账号的认证／Realms 错误、图形链接提示与可选兼容类提示，不能称为无日志异常。音频仅用于用户授权的局域网内测，不做公网发布。
