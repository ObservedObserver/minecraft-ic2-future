# Iris 与 Sodium 客户端启动排查

2026-11-03，基线 `34e08df8`。macOS ARM64、Apple M4 Max、Microsoft Java 25.0.1，Minecraft 26.3、NeoForge 26.3.0.83。使用仓库已有 NeoForge 开发运行时的 merged Minecraft JAR 启动隔离客户端；加载的是已交付 local21 ZIP 中按 `pack/mods.lock.json` 核对 SHA-256 的八个实际 JAR，不加载源码或探针。下载的模组与 Modrinth 的 SHA-512 校验一致。

| 组合 | 实测结果 |
| --- | --- |
| 八模组 + Iris 1.11.7 + Sodium 0.9.2 | 初始化时崩溃，Sodium 的 `LevelExtractorMixin` 找不到四参数 `extractVisibleBlockEntities`。 |
| 只有 Sodium 0.9.2 | 同一注入错误，排除 Iris 和八模组为第一处错误的必要条件。 |
| 八模组 + Iris 1.11.7 + Sodium 0.9.3-beta.1 | 越过第一处错误，但暮色 ASM `HideHeadUnderTrophyTransformer` 报 `Missing native model setupAnim target`，初始化崩溃。 |
| 八模组 + Sodium 0.9.3-beta.1，移除 Iris | 完成资源加载，日志显示模组加载完成。 |
| 七模组 + Iris 1.11.7 + Sodium 0.9.3-beta.1，移除暮色森林 | 完成资源加载，日志显示模组加载完成。 |

`javap -p -s` 核对当前 patched Minecraft JAR 的 `LevelExtractor.extractVisibleBlockEntities` 是三个参数，Sodium 0.9.2 寻找的签名包含第四个 `Frustum`。Sodium 0.9.3-beta.1 的[发布说明](https://modrinth.com/mod/sodium/version/SS023RVV)明确列出修复 NeoForge 26.3.0.65-beta 兼容性并移除该平台专用 Mixin。Iris 1.11.7 的 [Modrinth 版本元数据](https://api.modrinth.com/v2/version/Ag5S66CF)指定 Sodium 0.9.2，beta 组合只是排查用，不能因此视为官方认证组合。

第二处错误发生在暮色对 `ModelFeatureRenderer.prepareModel` 寻找原生 `Model.setupAnim` 调用时。对照表证明同时存在 Iris 和暮色时触发，但尚未完成变换顺序或字节码分析，不能将具体机理定论为某一方单独错误。原始两份崩溃报告及日志在忽略目录 `.local/iris-audit/`。两个成功对照仅依据资源和模组加载日志，未做主菜单操作、进入世界或启用光影包。测试使用本机 macOS 开发运行时，并非 Windows 启动器；无用户 Windows 报错文件，无法断言其报错完全相同。没有更改交付 ZIP、锁定清单、玩家实例或存档。

下载 JAR SHA-256：Iris `2260506334a17ac566ea30169ab491201208f55c1c7212bb987bc0c7c59a8d93`；Sodium 0.9.2 `5514d68728f7d332da26a0809acf633fd2f9bbfe956891c85d3194dcb2aaf590`；Sodium 0.9.3-beta.1 `2d6dc7b223f93ce5c5fcedbddacdeb175c1e65484a5bc115e954465aebc8291f`。
