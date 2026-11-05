# 整合包发布流程

用户已明确要求以后优先交付完整整合包。每次交付应汇总已集成模组中已完成并验收的更新，统一打包，不默认让用户逐个替换 JAR。独立 JAR 只作附加下载或用户明确要求时提供。下载首页将最新完整包置顶，保留简短的 IP 与端口入口。

`pack/mods.lock.json` 记录 2026-11-04 的完整十一模组包 Packaging-local1：原 local24 十个 JAR 不变，新增打包模组 `26.3.0-local.1`。完整包位于 `.local/releases/Minecraft26.3-Full-Packaging-local1.zip`，大标签、客户端封拆箱、保存重启、最终 ZIP 干净安装及哈希见[交付记录](verification/packaging-local1/README.md)。旧 local24 清单归档为 `pack/history/mods-full-local24.lock.json`。

安装器根据清单 `mod_count` 核对完整数量与唯一文件路径，兼容旧十模组清单；当前包双击入口统一安装十一个模组和光影适配。本轮仅本地交付，未启动或改写此前局域网服务。

2026-11-03 的历史包在 `.local/releases/Minecraft26.3-Full-local24.zip`，无线功能、实际客户端与保存重启、干净安装和下载校验见 [local24 交付记录](verification/wireless-local24/README.md)。此前 r2 的安装验证见 [r2 记录](verification/pack-local23-glow/README.md)，其清单归档为 `pack/history/mods-full-local23-r2.lock.json`，旧 ZIP 保持原样。不含启动器或游戏本体。Windows 用户解压后双击 `安装整合包.cmd` 并选择实际实例目录，统一安装十个模组、官方光影及六种矿石的高亮适配。旧 `mods` 和本次修改的光影配置自动备份，保留世界和其他配置。Complementary 不内嵌再分发，由安装入口从官方取得并在本机生成适配副本。

完整交付验证必须从解压包的安装入口执行，检查最后选中的光影、矿石 ID 和有效选项，再启动该安装结果。不能用已经适配过的光影目录证明新交付包安装完整。r1 清单归档为 `pack/history/mods-full-local23-r1.lock.json`。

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

此前十模组包按当时授权范围提供局域网下载，服务状态以对应交付记录和现场检查为准，不作为源码构建依赖。Windows 光影脚本仅下载固定版本官方文件，没有推送或公网发布。
