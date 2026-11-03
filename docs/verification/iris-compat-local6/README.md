# 暮色 local6 与 Iris 兼容验证

2026-11-03，从 `00538185` 开始，本轮负责暮色渲染 ASM、对应独立回归、版本与验证记录。用户授权修复完整八模组整合包启用光影并进入游戏的问题。

原始失败及版本哈希见 [启动排查](../iris-sodium-startup/README.md)。Iris 的 MixinExtras WrapMethod 将 `ModelFeatureRenderer.prepareModel` 的原始方法体移入辅助方法，暮色 local5 仅扫描原入口，找不到 `setupAnim` 而中止加载。local6 改为从精确入口沿同类调用及动态方法句柄查找真正包含动画计算的方法体。要求只有一个目标，仍在动画计算后隐藏头部、渲染后恢复，不跳过暮色挂钩。

本轮使用 `.local/iris-audit` 的独立运行目录，复用现有 Java 25 和依赖，不改玩家实例或存档。候选采用 Sodium 0.9.3-beta.1、Iris 1.11.7、Complementary Reimagined r5.9.3。最终 JAR SHA-256 为 `676e35831d49fc5b91e7748a2c5f717ed70afc9d83d295ebf8481078e94bf279`。

## 已执行的自动检查

- `./dev check` 通过，10864 个 JSON；`git diff --check` 通过。
- `./dev build twilightforest` 完整 assemble/shadowJar 通过。初次在线补依赖后，最终候选离线完整构建通过。
- `./dev test twilightforest`，85 项、0 失败。JUnit 下载遇到 TLS 断连，使用临时 Gradle init 将 JUnit/Mockito 定向到 Maven Central，并把已从该地址下载、SHA-1 核对的 launcher JAR 作为本地测试依赖；生产构建文件无变更。
- `./dev test validation`，72 项、0 失败。包含本轮新增的普通包装、动态 lambda bridge、歧义拒绝回归。入口实际先执行暮色 ASM 构建及 runClientData。

字节码确认 Iris 使用 invokedynamic 的 Operation lambda，经 `Object[] -> Void` bridge 调用重命名的原始方法。修复同时沿普通同类调用及 bootstrap 中的同类 Handle 查找，并用 visited 集合防止循环；只修改描述符精确匹配、非静态且唯一包含 setupAnim 的方法体。

开发运行时还复现 `FrontendRenderPass.validateDraw` 的数组越界，去掉暮色仍然出现。源码的 `FrontendGpuDevice.STRICT_VALIDATION` 仅在 `SharedConstants.IS_RUNNING_IN_IDE` 为真时启用；后续客户端测试通过 `-Dneoforge.disableBlaze3DValidation=true` 使用正式客户端默认的非严格校验行为。没有修改 Minecraft 或 Iris JAR，也不把这项开发校验错误归因于暮色。


## 实际世界与光影

自动客户端探针使用原生 `WorldOpenFlows.createFreshLevel` 创建隔离新世界，等玩家进入、渲染稳定后读取 Iris 状态并截图。十个生产模组为原八模组中以 local6 替换暮色 local5，再加入 Iris/Sodium；各 JAR 哈希见 [artifacts.json](artifacts.json)。探针是额外临时 JAR，源码见 [IrisClientProbe.java](IrisClientProbe.java)，没有改变生产逻辑或包内资源。

| 实测场景 | 结果 | 证据 |
| --- | --- | --- |
| 主世界，Complementary r5.9.3 开启 | active=true、fallback=false、无 stored error | [状态](probe-result-300.txt)、[截图](world-300.jpg) |
| 命令切换暮色维度，光影开启 | active=true、fallback=false、无 stored error | [状态](probe-result-900.txt)、[截图](world-900.jpg) |
| 暮色维度关闭光影 | active=false、无 stored error，继续渲染 | [状态](probe-result-1200.txt)、[截图](world-1200.jpg) |
| 原生保存退出 | 四个维度及玩家保存，服务器正常停止 | `.local/iris-audit/world-validation.log` |
| 移除探针，再启动最终十模组候选 | 完成资源和模组加载，未再出现原始 ASM 崩溃 | `.local/iris-audit/fixed.log` |

最后的保存退出出现一条 `travellers_wings_state` 已排队回包读取 configuration 阶段玩家的错误；退出与保存完成，未造成崩溃。此问题与本轮 ASM 修复分开记录，尚未修复。由于客户端控制工具无法绑定临时 Java 窗口，本轮世界与切换测试为自动探针验收，不宣称人工键鼠游玩。没有在 Windows、所有 Boss、战利品帽头部效果、全部透明效果和其他光影包上做完整验收，也没有复测独立专服；原有专服限制保留。截图来自实际渲染，JPEG 仅用于压缩证据体积。

## 使用候选

在 Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25 实例中移除旧暮色 local5 JAR，放入 `twilightforest-26.3-4.9-local.6-universal.jar`，保持其他七个原有模组。加入 [Iris 1.11.7 NeoForge](https://modrinth.com/mod/iris/version/Ag5S66CF) 与 [Sodium 0.9.3-beta.1 NeoForge](https://modrinth.com/mod/sodium/version/SS023RVV)，不要同时保留 Sodium 0.9.2。将 [Complementary Reimagined r5.9.3](https://modrinth.com/shader/complementary-reimagined) 的 ZIP 放入 `shaderpacks`，在游戏的光影设置中选择并启用。Sodium 仍为上游 beta 版本；本记录是对这组具体候选的测试，不扩展到其他版本。

候选 JAR 在 `.local/releases/twilightforest-26.3-4.9-local.6-universal.jar`。本轮不覆盖历史 ZIP 或 `pack/mods.lock.json`；没有重新打包、推送或公网发布。临时探针已从候选实例移除，测试客户端已停止，测试世界保留在忽略目录。
