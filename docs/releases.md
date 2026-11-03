# 整合包发布流程

用户已明确要求以后优先交付完整整合包。每次交付应汇总已集成模组中已完成并验收的更新，统一打包，不默认让用户逐个替换 JAR。独立 JAR 只作附加下载或用户明确要求时提供。下载首页将最新完整包置顶，保留简短的 IP 与端口入口。

`pack/mods.lock.json` 记录当前完整十模组包：IC2 local23、TeaCraft 1.4.19-local.1、暮色 local6、Iris 1.11.7、Sodium 0.9.3-beta.1，其他五个模组保持原版本。来源、大小和 SHA-256 均锁定。

2026-11-03 最新包在 `.local/releases/Minecraft26.3-Full-local23.zip`，安装、组合客户端和下载验证见 [交付记录](verification/pack-local23/README.md)。这是统一安装全部十个模组的 ZIP，不含启动器或游戏本体。旧实例整体备份旧 `mods`，放入包内完整 `mods`，不逐个挑选 JAR、不合并旧版本。Complementary 通过随包 `Install-IC2OreGlow.ps1` 从官方下载安装并保留已确认矿石发光设置，不内嵌再分发。

此前十模组 local21 光影包保持原样，旧锁定清单为 `pack/history/mods-iris-local21.lock.json`，原交付记录见 [local21 光影包](verification/pack-iris-local6/README.md)。

2026-11-01 八模组 local21 包及清单保留，清单为 `pack/history/mods-local21.lock.json`，历史记录见 [local21 打包](verification/pack-local21/README.md)。

此前 local17 清单保留于 `pack/history/mods-local17.lock.json`，原包不变。

历史 local17 ZIP 为：

```text
Minecraft26.3-NeoForge-TF-local5-IC2R-local17-TeaCraft1.4.19-JEI-Xaero-IPN.zip
SHA-256: 914877e2e8b1ff423e3d37b272b5c86ad0aa8f7270411eec6b3cd289ddaa8506
```

完整原交付文件仍留在旧任务输出目录；其位置见 `provenance/local-deliveries.json`，该文件只是迁移时的定位记录。对当前清单对应的包，可以运行：

```sh
./dev verify-release /path/to/extracted-pack/mods
./dev verify-release /path/to/the-current-delivery.zip
```

这会按当前 `pack/mods.lock.json` 核对当前清单中的 JAR 的内容哈希和 JAR 完整性，并核对 ZIP 整体哈希，不需要网络。历史 local17 包需按归档清单另行核对，不能直接用当前清单验证。重新编译会因编译器、条目顺序、元数据或时间戳产生不同哈希，不能要求新构建与历史增量构建逐字节相同。

后续发布顺序：

1. 发布新代码时，在相应 `mods/*/gradle.properties` 中提高本地版本号，完成代码和回归测试。仅重新打包已定版产物时沿用模组版本，以包名或发布标记区分交付。
2. 完整构建并按修改范围执行 JUnit、IC2 GameTests、隔离客户端和保存重启检查。
3. 收集 IC2 JAR、暮色 `universal` JAR 与确定版本的其他模组。一个模组只保留一个版本。
4. 更新锁定清单、哈希、版本变更说明和实际验证结果，保留各模组的许可证与来源。
5. 检查 ZIP 内容，不带测试探针、开发世界、玩家存档或凭据。新发布提交完成后创建版本 tag。

当前十模组包按已授权范围提供局域网下载，服务状态以对应交付记录和现场检查为准，不作为源码构建依赖。Windows 光影脚本仅下载固定版本官方文件，没有推送或公网发布。
