# IC2 local30 纳米剑待机修复与完整包

2026-11-10。修复前的 [local29 核查](../nanosaber-idle-audit/README.md) 保留。本轮在 main 的既有工作树上只修改纳米剑状态、专项测试和 IC2 版本；音乐等其他未提交工作不纳入本次源码修改或 Git 提交。

## 修复

IC2 升至 `26.3.0-local.30`。`NanoSaberStateImpl` 将待机计时从临时 provider 字段移到当前物品的 `CUSTOM_DATA.nanoSaberEnergyTick`，通过现有 `StackUtil` 组件写入接口更新。能力每次重新查询、物品复制和保存加载后均可继续读取。计时按 64 tick 循环，避免长期累计溢出；周期归零与开关/低电量关闭时移除该键。旧物品缺键按 0 处理，不需要重新合成。

未改开关、原攻击与待机消耗代码：快捷栏含手持每 16 tick 扣 64 EU，背包每 64 tick 扣 16 EU。正常 20 TPS 下约为 80/5 EU 每秒，关闭不扣待机电，普通命中 400 EU，容量 160000 EU。其他攻击护甲及采掘规则保持。

## 验证

| 检查 | 结果与证据 |
| --- | --- |
| 修复前运行新增回归 | 新增 5 项均失败，原有 6 项通过，[原始 XML](gametest-before.xml) |
| 修复后纳米剑专项 | 11 项、0 失败，[XML](gametest-targeted.xml) |
| IC2 全量原生游戏测试 | 656 项、0 失败，[XML](gametest-full.xml) |
| 完整 assemble 与 JUnit | 构建通过、12 项、0 失败，见本目录 3 份 TEST XML |
| 最终 JAR 对照 | 与 local29 仅状态类、专项测试类及版本元数据 3 个条目变化，其他条目字节相同；测试的类与最终 JAR 相同，[检查](jar-checks.json) |
| 完整十三模组客户端 | 最终 local30 JAR 与十二个原样 JAR 一起启动，[列表](client-mods.json) |
| 实际保存、完全退出 JVM、重启 | 开机、123456 EU、计时 15 全部恢复，下一 tick 扣 64 EU，[保存前](before-restart.json)、[重启后](after-restart.json)、[恢复运行](measure-restored.json) |
| ZIP、中文路径解压/复制安装 | 13 个 JAR 哈希和内部完整性通过，[发布记录](release.json) |
| LAN 完整 HTTP 下载 | 完整包、附加 JAR 及历史包均下载核对字节与哈希，[下载记录](download.json) |

新增的永久回归覆盖原版 `Inventory.tick` → `ItemStack.inventoryTick` → 真实物品入口，快捷栏 0/1/8、背包 9/35 的扣费边界和重复周期，关机/重新开机、缺电关闭、换槽与双剑独立、能力重新查询、复制及物品 Codec 序列化。GameTests 同步驱动背包更新；以下客户端检查另外使用正常服务器 tick。

客户端临时探针首先经 `MultiPlayerGameMode.useItem` 发送实际使用网络包，确认服务端纳米剑开机，[结果](native-use.json)。随后分别在手持槽 0、未选快捷栏槽 1、背包槽 9 连续运行 128 个自然玩家 tick，记录电量 159488、159488、159968，即分别扣 512、512、32 EU。客户端存在时也没有双倍扣费。见 [手持](measure-0.json)、[未选中](measure-1.json)、[背包](measure-9.json)。

为在保存时精确保留半个计费周期，将开机剑连同计时 15 存入隔离世界的普通箱子，正常保存退出并结束整个 JVM。重启后先比较箱中物品，再放回玩家手持，观察下一自然 tick 扣电。没有通过直接设置重启后的计时来冒充恢复，也没有操作玩家的实际存档。验证探针只放在私有客户端目录，未混入交付包。

macOS ARM64、包含 Iris/Sodium，未启用额外光影。日志仍有既有离线 Realms 认证、地图版本检查超时、IC2 OnlyIn/旧元数据警告，以及暮色 `travellers_wings_state` 退出配置阶段回包异常。两个客户端 JVM 均正常保存并以 0 退出；不称零错误日志。Windows 原生、多人大规模运行和完整包独立专服未验，未修复暮色已知专服问题。

## 交付

完整包 `Minecraft26.3-Mods-NanoSaber-local30.zip`，69,974,620 字节。

SHA-256：`32a7c877f0df081c4774c661c452d76f8ef2519af742836d5066930eae76542d`。

IC2 local30，另外十二个 JAR 与 Music-local5 包逐字节相同，保留八首唱片、可选基建扩展及各组件许可/署名。独立物流不自动加入。退出游戏，移出实例中同模组旧版，将包中全部 13 个 JAR 复制到 `mods`；省略可选基建扩展则为 12 个，无 CMD。源码未提交，清单 `source_commit` 为 null，未把旧提交冒充本次源码提交。

当前锁已更新，原锁归档 `pack/history/mods-music-local5.lock.json`，旧 ZIP 原样保留。新包已在 [192.168.1.6:8778 下载首页](http://192.168.1.6:8778/) 置顶，另提供 IC2 local30 单独下载。现场原端口无监听，因此为同一公共目录启动本任务的服务；PID 和当前地址在忽略目录 `.local/packaging-lan/server.json`，没有停止其他服务。

## 重跑入口

```sh
export JAVA_HOME="$PWD/.local/logistics-art/runtime/jre.bundle/Contents/Home"
./dev gametest ic2 -- '-Pic2TestFilter=ic2:nanosabergametests.*'
./dev gradle ic2 assemble test --offline
./dev gametest ic2 -- --offline
./dev verify-release .local/releases/Minecraft26.3-Mods-NanoSaber-local30.zip
./dev verify-release .local/nanosaber-local30/干净安装/实例/mods
./dev check
```

`client.py`、`package.py` 和 `host.py` 是本轮验收/交付脚本，带前置条件，拒绝覆盖隔离世界、旧锁或既有候选包；不是普通构建依赖。客户端验证可使用 `mods/music/build/runtime.json` 的锁定 26.3.0.83 运行依赖，常规源码构建不需要这些交付脚本。完整运行日志留在忽略目录 `.local/nanosaber-local30`。
