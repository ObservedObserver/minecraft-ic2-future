# 完整模组包直接复制安装

2026-11-04。用户确认旧 CMD 在 Windows 无法执行，要求使用复制 JAR 到实例 `mods` 的标准流程。以此前干净工作树的 Packaging-local1 交付为基线，本轮只调整打包与说明，不修改模组源码、不重新编译。

当前完整包为 `.local/releases/Minecraft26.3-Mods-Packaging-local1.zip`。解压后把 `mods` 内全部 11 个 JAR 复制到已安装 Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25 的实例 `mods` 文件夹，移出同一模组旧版，避免重复加载。无需运行脚本或复制额外配置、数据包、资源包。

如果其他模组已经是上一份完整包的版本，只需增加 `.local/releases/packaging-neoforge-26.3.0-local.1.jar`。打包模组的配方、模型、中文语言、组件与可选 IC2 兼容均在 JAR 内，强制依赖只有对应游戏和 NeoForge。

旧安装脚本在模组部分只是校验、备份和复制 JAR；额外写入的是光影文件、Iris 选择与矿石高亮选项。模组玩法不依赖这些配置。新包不含 CMD、PowerShell、启动器或光影安装入口，保留 JAR、许可、来源和简短使用说明。Iris 与 Sodium 的 JAR 仍随完整包保留，既有光影可以继续使用；复制 JAR 本身不会安装 Complementary 或配置矿石高亮。

本轮实际检查：

- 从已锁定旧 ZIP 提取所有 JAR，逐一核对大小、SHA-256 和 ZIP/JAR 完整性；11 份 JAR 与上一包字节一致。
- 解压最终新 ZIP，把其中全部 JAR 复制到空 `copy-only-instance/mods`。该实例只有 11 个 JAR，没有运行安装器或复制任何配置。再次使用 `./dev verify-release` 校验此目录与最终 ZIP。
- 检查打包模组 JAR 的依赖声明、中文资源和配方，以及没有测试探针或测试注册。
- 保留此前[实际十一模组客户端与 32 项回归](../packaging-local1/README.md)作为同一批二进制的功能证据；本轮没有重新启动游戏。旧 CMD 的 Windows 失败根因未调查或修复，不再以它作为安装前置。

复现重打包及复制核对：`python3 docs/verification/manual-mods-install/repackage.py`。哈希与结果见 [result.json](result.json)。当前 `pack/mods.lock.json` 指向新包，旧脚本版清单在 `pack/history/mods-packaging-local1-installer.lock.json`，旧 ZIP 未覆盖。未推送远端或改变下载服务。
