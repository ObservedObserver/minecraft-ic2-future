# 采叶 issue 与 PR 发布记录

2026-11-03，用户明确授权创建 fork，并向 TeaCraft 上游提交成熟茶树右键采叶的 issue 和 PR。

| 项目 | 已回读核实的结果 |
| --- | --- |
| Fork | [ObservedObserver/tea-craft](https://github.com/ObservedObserver/tea-craft)，parent 为 `heiheids/tea-craft` |
| Issue | [heiheids/tea-craft#1](https://github.com/heiheids/tea-craft/issues/1)，open，作者为 `ObservedObserver` |
| PR | [heiheids/tea-craft#2](https://github.com/heiheids/tea-craft/pull/2)，open、非草稿 |
| PR base | `heiheids/tea-craft:main`，本次基线为 `cc4bc481463ebf3a497dfdec388a810e3e473605` |
| PR head | `ObservedObserver/tea-craft:codex/fix-mature-bush-harvest` |
| 提交 | 2026-11-03，`fix(neoforge): restore mature tea bush harvesting`，`3c6b16f127aafcb939d5f668a5f7ab539515da16` |
| 实际差异 | 仅 `tea-craft-neoforge-26.3/src/main/java/com/heishandashu/teacraft/block/TeaBushBlock.java`，新增 2 行、删除 1 行 |
| Issue 关联 | PR 正文包含 `Closes #1` |
| 后续维护 | 已允许上游维护者修改该 PR 分支，未合并或关闭 PR |

提交前通过 GitHub 连接器复核作者 `main` 未变化，并检索 issue／PR，没有发现重复内容。已有本地工作树干净，最小差异检查通过。

使用 `gh repo fork heiheids/tea-craft --clone=false --remote=false` 创建 fork。确认 fork 关系后，将独立仓库原 `origin` 改名为 `upstream`，新增用户 fork 为 `origin`，执行 `git fetch upstream`，再从修复工作树推送 `HEAD:codex/fix-mature-bush-harvest`。该分支现跟踪用户 fork 的同名分支，原 `main` 保持干净。

GitHub 连接器未提供 fork 或 Git push 工具；其 `create_issue` 请求返回 `403 Resource not accessible by integration`，没有创建 issue。因此后续写入使用已登录同一 `ObservedObserver` 账号的 `gh issue create` 和 `gh pr create` 完成，正文通过文件传入。发布后通过连接器 GET 回读 fork、issue、PR 和 changed files，确认上述状态与唯一文件差异。

[issue 正文](issue.md) 和 [PR 正文](pr.md) 保留已发布副本。正文没有本机绝对路径或虚构公开验证链接，并明确 13 项运行回归来自既有本地维护工程，本次没有在作者原构建坐标下重新构建／运行游戏，也没有将整合包配置带入 PR。

本次仅发布上游贡献，未修改生产 JAR、整合包清单、玩家实例或存档，未重新打包。本地记录执行链接检查和 `git diff --check`。
