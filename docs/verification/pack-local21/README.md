# local21 八模组试用包，2026-11-01

用户要求重新打包本地更新用于亲自试用。起始分支 `main`，基线提交 `b4bc6d6e`，工作区干净。本次只组装已实现功能并记录交付，不改生产代码，不额外提升模组版本。

## 交付

- ZIP：`.local/releases/Minecraft26.3-NeoForge-TF-local5-IC2R-local21-TeaCraft1.4.19-JEI-Xaero-IPN.zip`。
- 大小：48,582,128 字节。
- SHA-256：`ca15964c7d7bb94ef40d166a52f09f29648d4c311edc3a4ee46b648fbc2d9c1d`。
- 使用方法：[安装说明](安装说明.md)。完整文件清单及各 JAR 哈希见 [artifact.json](artifact.json)。

IC2 使用当前源码工程 `assemble` 生成的 local21，包含 local18 至 local21 累计更新。暮色 local5 与其他六个模组从已核实 SHA-256 的历史 local17 包按文件白名单取出，七个 JAR 字节均未改变。没有对暮色重新构建或改版本。暮色历史定制版本由文件名、哈希和锁定清单识别，其嵌入 TOML 版本仍为上游的 `4.9`。

保留各模组许可、署名、第三方来源与茶工艺使用说明。ZIP 内仅有八个模组 JAR、许可、说明及清单，不含旧修复日志、外部测试探针、游戏缓存、配置、玩家世界或凭据。IC2 原有源码内的 GameTest 类属于正常构建产物，不额外裁剪 JAR。

## 本轮验证

执行前核实 Temurin JDK 25.0.5，设置 `JAVA_HOME`，复用仓库 `.cache/gradle`，起始空闲空间约 13 GiB。没有复制 JDK、依赖缓存或玩家存档。

| 检查 | 实际结果 |
| --- | --- |
| `./dev check` | 通过，10835 个 JSON，八个模组锁定记录 |
| `./dev build ic2` | assemble 通过，当前源码输入没有变化，任务为 up-to-date |
| `./dev test ic2` | 实际执行 8 项，0 失败、0 错误，见两份 `TEST-*.xml` |
| `./dev gametest ic2` | 实际执行 630 项 `ic2:*`，0 失败；统一入口核实新 XML，见 [gametest.xml](gametest.xml) |
| 生产资源核对 | JAR 中所有打粉机配方与当前源码逐字节一致，版本为 local21 |
| 打包白名单及 CRC | ZIP 和八个 JAR 均通过，恰好八个顶层 JAR，八个模组 ID 无重复 |
| `./dev verify-release .local/releases/Minecraft26.3-NeoForge-TF-local5-IC2R-local21-TeaCraft1.4.19-JEI-Xaero-IPN.zip` | 新清单、ZIP 与八个 JAR 哈希一致 |
| 其他七个模组 | 与历史 local17 锁定清单逐字节一致 |
| `git diff --check` | 通过 |

本轮没有执行完整八模组客户端启动或人工游玩、保存关闭重启、暮色 JUnit 和独立验证。没有新增生产逻辑或持久化变更，已有功能的历史游戏验收见对应 local18、local19、local20、local21 记录，不冒充本轮检查。暮色独立专服已知问题、作物环境与施肥问题保持原状。

## 清单与本地文件

当前交付清单更新为 `pack/mods.lock.json`，历史清单原样保留于 `pack/history/mods-local17.lock.json`。历史 ZIP 不动。本次没有公网发布、局域网托管、推送或修改用户游戏实例。发布标记使用 `pack-local21-trial-2026-11-01`。

原始构建日志和本次打包脚本在忽略目录 `.local/pack-local21`；ZIP 与 SHA-256 旁文件在 `.local/releases`。回归 XML 和简洁产物记录已归档于本目录。没有遗留本任务测试进程。
