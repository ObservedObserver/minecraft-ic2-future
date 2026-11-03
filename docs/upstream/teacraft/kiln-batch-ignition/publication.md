# 窑炉 issue 与 PR 发布记录

2026-11-03，用户授权修复、验证并向作者提交。

- 上游基线：`heiheids/tea-craft` 的 `main`，`cc4bc481463ebf3a497dfdec388a810e3e473605`。
- 用户 fork：[ObservedObserver/tea-craft](https://github.com/ObservedObserver/tea-craft)，沿用既有 fork。
- Issue：[窑炉已有燃料时假烧，远离返回后倒计时重新开始 #3](https://github.com/heiheids/tea-craft/issues/3)。
- PR：[fix(neoforge): start pre-fueled kiln batches on the server #4](https://github.com/heiheids/tea-craft/pull/4)。
- 独立工作树：同级 `tea-craft-prs/kiln-batch-ignition`，分支 `codex/fix-kiln-batch-ignition`，跟踪用户 fork 同名分支。
- 提交：2026-11-03，`fix(neoforge): start pre-fueled kiln batches on the server`，`41a17a3f0fcd2d3c8791781ecb18a11044302477`。

发布前查询 kiln issue／PR 为空，并读取完整 issue 列表确认只有既有 #1／#2。使用既有登录的 `gh` 创建 issue，通过 `git` 推送，随后 `gh pr create --base main --head ObservedObserver:codex/fix-kiln-batch-ignition`。正文使用 `--body-file` 保持实际换行，没有修改其他讨论或合并 PR。

GitHub 连接器回读 issue／PR 及全部文件列表，确认 issue open；PR open、非草稿、base main、head repo 与 SHA 正确、5 个文件、正文含 `Closes #3`。四份生产源码／资源与维护工程逐字节核对；第五份为作者可执行的手动回归清单。本地版本、构建参数、GameTest 基础设施、采叶修复和诊断 JAR 没有带入 PR。

上游原始 wrapper Gradle 9.7.1 / Java 25 / NeoForge 26.3.0.67-beta 完整构建通过；覆盖至 26.3.0.83 也完整构建通过。运行证据来自维护环境 NeoForge 26.3.0.83，未混淆编译与运行测试。

实际修复、原生报告、十模组客户端两批产物及两次保存重启证据见 [local2 验证](../../../verification/teacraft-kiln-local2/README.md)。发布的 [issue 正文](issue.md)、[PR 正文](pr.md) 保留本地副本。后续上游合并状态应重新读取，不能沿用本快照。
