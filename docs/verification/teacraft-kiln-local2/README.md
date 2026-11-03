# TeaCraft 窑炉修复 local2

2026-11-03，开始于 `main` 的 `d82b8ff4`，工作树干净。用户授权修复已确认的窑炉假烧／远离返回重置，验证先放煤、上一炉余煤、六件同时烧与远离返回，并提交上游 issue／PR。生产修复已提交于 2026-11-03 的 `fix(teacraft): start pre-fueled kiln batches on the server`，`92b3861b`。

## 最终行为

TeaCraft `1.4.19-local.2` 接通原已定义的服务端菜单按钮 100，界面显示“开始烧制”。炉内先有煤或上一炉有余煤时，玩家通过拉坯机放齐本批坯料，再打开窑炉点击按钮，最多六件一起烧。先放坯料再加入足够燃料仍自动点火。已有卡住的炉子无需拆除或重做坯料，直接用按钮启动。

点火和扣燃料只允许在服务端执行；客户端库存同步不能自行启动计时。火焰、倒计时和空闲状态服从服务端菜单，包括 0，不再用本地正计时覆盖真实空闲状态。保留六坯料、六成品格、每批 8 煤、24000 tick、中英文显示、存档字段和配方。没有在第一件 `addBlank` 时点火并拒绝后面五件。

成熟茶树采叶和剪刀分枝修复保留。Shift 槽位映射与满成品格完成进度丢失仍为独立已知问题，本次未修复，也未带入同一个上游 PR。

## 构建与原生验证

维护工程使用 Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25 / Gradle 9.2.1。复用当前仓库已有 JDK 和缓存，开始时可用空间约 29 GiB。

```sh
JAVA_HOME="$PWD/.local/logistics-art/runtime/jre.bundle/Contents/Home" ./dev build teacraft -- --offline
JAVA_HOME="$PWD/.local/logistics-art/runtime/jre.bundle/Contents/Home" ./dev gametest teacraft -- --offline
JAVA_HOME="$PWD/.local/logistics-art/runtime/jre.bundle/Contents/Home" ./dev gradle teacraft gameTestJar printRuntimeClasspath --offline
```

完整构建成功。[源码原生报告](source-native.xml)实际包含 27 项 `teacraft:*`，0 执行失败；以独立测试 JAR 和最终生产 JAR 启动 `net.neoforged.fml.startup.GameTestServer`，同样 27 项完成，见 [final-native.xml](final-native.xml)。生产 JAR 不含 `src/gameTest` 或诊断探针。

27 项中，13 项茶树交互、11 项窑炉正确行为回归本次执行通过；另三个 `observation` 仍是独立 Shift／满输出缺陷的现状见证，绿色不表示这些独立问题已经修复。

窑炉正确行为覆盖单件／六件和 8／64 煤的四组完整周期，真实世界 ticker、存档数据读回、菜单重开／补煤、先有煤与上一炉余煤通过菜单按钮启动六件、重复点火拒绝、加工中批次锁定、缺坯料／不足 8 煤拒绝、后加煤原自动点火，以及真实 `initializeContents` 在未绑定服务端的实体上不得点火。完整周期显式推进注册 ticker，不冒充等待了现实 20 分钟。

同套 27 项测试运行旧 `1.4.19-local.1` JAR，新增“库存初始化不能点火”用例失败，其余 26 项完成，见 [old-native.xml](old-native.xml)。原生先放煤／余煤测试直接调用原有菜单按钮，旧版已有该服务端方法，所以不能用它们单独证明旧界面有可操作入口。旧生产 JAR 的界面缺失和假烧证据另保留在[原始审查](../teacraft-kiln-review/README.md)。直接 Java 启动首次遗漏必要 `--add-opens`，在类加载阶段退出；补齐标准参数后才得到上述实际 XML。

上游独立工作树还分别完成其原锁定 NeoForge `26.3.0.67-beta` 的 `./gradlew assemble` 和命令行覆盖 `-Pneoforge_version=26.3.0.83 assemble`，均用原 wrapper Gradle 9.7.1 和 Java 25。首次离线缺少 gson 2.10.1，联网补齐依赖后构建成功。没有把平台覆盖参数或构建文件改动提交给作者。运行验收为 NeoForge 26.3.0.83，未宣称在 0.67 实际游玩通过。

## 最终 JAR 的十模组客户端与两次重启

通过既有完整包的 PowerShell 安装入口，将十个生产 JAR、官方 Complementary r5.9.3 及原六矿石适配配置实际安装到空的隔离实例。九个其他模组与当前已交付 local23-r2 清单逐字节一致，仅 TeaCraft 换成 local2。JAR 大小、SHA-256、十模组哈希及检查字段见 [artifact.json](artifact.json)。

独立 [KilnFixProbe.java](KilnFixProbe.java) 建立测试世界和夹具、记录两端数据并保存退出，不替代点火按钮处理。两次点火由 CUA 原生 Tab／Return 激活实际可见按钮，经正常生产网络执行。菜单打开由客户端 `useItemOn` 分发；探针没有直接调用生产点火方法或清零烧制计时。CUA 鼠标点按在本机原版加载提示及新增按钮上均未触发，实际验收使用原生键盘，不冒充真实鼠标通过。

| 场景 | 实际结果 |
| --- | --- |
| 先放 64 煤，再下六件 | 服务端与客户端都为 0 tick、64 煤，按钮可用，批次未提前锁定 |
| 本地假计时干扰 | 故意仅给客户端 BE 写入 10000 正计时与 lit，菜单仍为 0；界面仍显示可点火，无假火焰／倒计时，见 [authoritative-zero.png](authoritative-zero.png) |
| 可见按钮启动第一批 | 服务端剩 23898 tick，菜单 23899，煤为 56，六件均在烧；再次发送原生菜单请求没有重复扣煤 |
| 远离 512 格、返回 | 客户端实际卸载此 BE；服务端用原版 `/forceload` 持续运行，剩余 tick 从 23898 → 23798 → 23598，煤始终 56，返回见 [returned.png](returned.png) |
| 第一炉中途保存关闭 JVM，再开同一世界 | 剩余 23178 tick、56 煤、六件保留；继续加工未重开一炉 |
| 第一批完成并取出 | 正确产出两个茶杯、两个盖碗、两个壶，保留第一批六件到玩家库存 |
| 直接使用剩余 56 煤下第二批 | 六件全部可加入，计时保持 0，按钮可用；启动后煤为 48 |
| 第二批完成 | 再得六件混合陶瓷，煤仍 48，见 [second-completed.png](second-completed.png) |
| 再次保存关闭 JVM 后重启 | 第二批六件在成品格、第一批六件在玩家库存、48 煤均保留，见 [final-restart.png](final-restart.png) |

原始分阶段数据分别见 [first-result.json](first-result.json)、[resume-result.json](resume-result.json)、[final-result.json](final-result.json)。菜单与服务端相差 1–2 tick 是采样和网络时序。完整加工周期用原版 `/tick sprint 24000` 经过世界调度推进，并非在现实时间等两炉，也没有调用 `finishBurningForTest`。

客户端三次启动、两次真实重启均正常保存退出 JVM。日志有既有 OnlyIn／logoFile 警告、离线 Realms 身份与暮色退出阶段排队回包异常，不作为本轮新增问题，也没有称日志完全无错误。没有操作玩家实例、玩家世界或其他 session 的进程。未执行 Windows、远程多人或 IC2 加载器本体专项运行验证；原版强制加载已覆盖本次远离返回的计时路径。

## 上游发布

已发布 [issue #3](https://github.com/heiheids/tea-craft/issues/3) 和 [PR #4](https://github.com/heiheids/tea-craft/pull/4)。PR 为 open、非草稿，base `main`，head `ObservedObserver:codex/fix-kiln-batch-ignition`，提交为 2026-11-03 的 `fix(neoforge): start pre-fueled kiln batches on the server`，`41a17a3f0fcd2d3c8791781ecb18a11044302477`。

只含 4 个生产文件和 1 个回归说明文档，`Closes #3` 已回读确认。不包含本地版本号、平台配置、采茶 PR #2、诊断模组、其他模组改动或无关窑炉修复。本次 GitHub 集成在先前发布中已确认没有上游写权限，因此使用本机已登录同一账号的 `gh`／`git` 发布，再用 GitHub 连接器回读核对。正文和发布记录见 [贡献目录](../../upstream/teacraft/kiln-batch-ignition/publication.md)。

## 完整本地包与合包交接

优先提供完整十模组快照 `.local/releases/Minecraft26.3-Full-IC2local23-TeaCraftlocal2.zip`，52,516,553 字节，SHA-256：

```text
d286268cbd535c112bbeb531adb17febbd62707684107f8ec0ec4861e46eba09
```

完整清单见 [complete-pack-manifest.json](complete-pack-manifest.json)，验证见 [complete-pack-checks.json](complete-pack-checks.json)。保留全部九个其他生产 JAR、许可、Windows 双击安装入口、光影及原矿石高亮工具。Complementary 不直接打包分发。一个 TeaCraft 版本、无测试探针、无世界或依赖缓存；逐 JAR 哈希、ZIP CRC 与文件清单通过。已从最终 ZIP 解压后的安装入口再次安装到第二个空实例，十个 JAR、光影选择与矿石 ID 均核对成功。

当前另一开发 session 明确负责 IC2 local24 与最终统一包清单，本 session 不修改 `pack/mods.lock.json` 或局域网首页，也不混入尚在验证的 IC2 local24。该完整本地快照采用已交付 IC2 local23，供用户立即整体安装；后续统一 local24 包应取本轮已验证的 TeaCraft local2 JAR 和哈希，再做实际组合核对。历史完整包保持原样。

原始日志、安装实例、测试世界、启动器和构建产物位于忽略目录 `.local/teacraft-kiln-local2/`。保留关键 JSON/XML 与必要探针源码到本目录，未提交 JAR／ZIP／运行世界。
