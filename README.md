# Minecraft 26.3 模组维护仓库

本整合包系列的源码仓库，集中维护 IC2 Refactored 和暮色森林的 Minecraft 26.3 / NeoForge 26.3.0.83 移植。初始维护基线为 IC2 local17、暮色森林 local5，使用 Java 25。

最新完整十一模组包 `Minecraft26.3-Mods-RecipeBook-local26.zip` 更新 IC2 至 local26、TeaCraft 至 1.4.19-local.3、打包模组至 local3，补齐 151 个配方的材料解锁条件，获得相关材料即可在原版配方书发现。其余八个 JAR 与 Boring-local25 包相同，盾构机等累计功能保留。解压后把 `mods` 内全部 JAR 复制到实例 `mods` 文件夹，移出同模组旧版；不需要 CMD，光影单独管理。见[本次修复与验证](docs/verification/recipe-discovery-local26/README.md)。独立物流 local4 另补齐 8 个配方，仍单独交付。历史[盾构机包](docs/verification/tunnel-boring-local25/README.md)、[Packaging-local2](docs/verification/packaging-local2/README.md) 和 [local24](docs/verification/wireless-local24/README.md) 保留。后续默认优先交付完整包。

局域网下载首页：[192.168.1.6:8778](http://192.168.1.6:8778/)，最新完整包置顶；现场下载核对见[托管记录](docs/verification/recipe-discovery-local26-lan/README.md)。提供下载的电脑需保持开机和局域网连接。

IC2、暮色森林、独立物流、打包模组和 TeaCraft 维护版的源码、必要资源及测试直接提交在本仓库中，没有子模块，也不依赖原 Codex 任务目录。此前发布的 JAR 与整合包 ZIP 通过版本清单和 SHA-256 追踪，不放进 Git。

```text
mods/ic2/                  IC2 全部源码、资源、GameTests、JUnit 与 Gradle 工程
mods/twilightforest/        暮色森林全部源码、资源、ASM 子工程与 JUnit
validation/twilightforest/  密度、地形、资源及原生 ASM 挂钩独立验证工程
mods/logistics/            独立物流 local4 试玩模组：传送带、分拣器、连续铺设
mods/packaging/            一次性单品货箱 local3：漏斗打包／拆包台、木铁箱与大标签
mods/teacraft/             TeaCraft 1.4.19-local.2：成熟茶树采叶与窑炉批量点火修复
tools/project.py           统一构建与检查入口
tools/migration-archive/    一次性迁移脚本档案，不作为日常构建步骤
pack/mods.lock.json        已交付整合包版本、来源与哈希
docs/history/              历次修复报告与关键验证记录
docs/provenance/           上游基线、导入时的逐文件哈希与来源
```

安装 JDK 25 并设置 `JAVA_HOME` 后，在仓库根目录执行：

```sh
./dev check
./dev build all
./dev test all
./dev gametest ic2
```

首次 Gradle 构建会下载依赖。默认缓存集中在 `.cache/gradle`，可用 `GRADLE_USER_HOME` 改到其他磁盘。输出分别在各工程 `build/` 下。

入口文档：

新 agent session 先读 [AGENTS.md](AGENTS.md)，其中包含累计定制、开发验收流程和多 session 协作约定。跨会话任务可使用 [交接模板](docs/session-template.md)。

- [开发、测试与构建](docs/development.md)
- [累计修改与版本](docs/changes.md)
- [已知问题与验证边界](docs/known-issues.md)
- [整合包发布流程](docs/releases.md)
- [仓库整理与核对结果](docs/consolidation.md)
- [物流模组试玩与美术资源](mods/logistics/README.md)
- [特斯拉远程输电线圈：local19 使用与实现](docs/design/wireless-power-implementation.md)
- [打包模组：自动化与使用](mods/packaging/README.md)
- [原作者与许可](NOTICE.md)

旧任务目录继续保留作历史资料；后续维护以本仓库为准。这里只创建了本地 Git 仓库，没有配置推送目标。
