# TeaCraft 上游贡献工作流

2026-11-03 建立。适用于持续报告问题、提交多个独立修复，并将已验证修复用于本整合包。

## 当前已经准备好的内容

| 用途 | 位置／状态 |
| --- | --- |
| 整合包维护与交付 | 当前 `minecraft26-modpack` 仓库，TeaCraft 在 `mods/teacraft` |
| 独立上游 Git 仓库 | 本机同级 `../tea-craft`，已有完整 Git 历史，当前 `main` 干净 |
| 第一个 PR 的工作树 | 同级 `../tea-craft-prs/harvest-right-click` |
| 第一个修复分支 | `codex/fix-mature-bush-harvest`，基于上游 `main` |
| 第一个修复提交 | 2026-11-03，`fix(neoforge): restore mature tea bush harvesting`，`3c6b16f` |
| 线上 fork | [ObservedObserver/tea-craft](https://github.com/ObservedObserver/tea-craft)，已创建 |
| 首个 issue | [#1：成熟茶树空手右键无法采叶](https://github.com/heiheids/tea-craft/issues/1)，open |
| 首个 PR | [#2：restore mature tea bush harvesting](https://github.com/heiheids/tea-craft/pull/2)，open、非草稿，关联 #1 |

工作树是独立的工作目录，与 `tea-craft` 共享 Git 历史和远端配置。它不会切换原 `main` 的文件，也不需要复制依赖、JDK 或世界。不要把 PR 工作树放入整合包的 `mods` 目录。

本机 `tea-craft` 的 `origin` 现指向用户 fork `ObservedObserver/tea-craft`，`upstream` 指向作者仓库 `heiheids/tea-craft`。首个修复分支已推送，跟踪 `origin/codex/fix-mature-bush-harvest`；原 `main` 的文件保持干净。整合包修复已另行提取为只修改上游单文件的提交。

## 上游核查快照

- [上游仓库](https://github.com/heiheids/tea-craft) 默认分支为 `main`，最新提交为 `cc4bc481463ebf3a497dfdec388a810e3e473605`，与整合包导入基线一致。
- 仓库包含 `tea-craft-fabric-26.3`、`tea-craft-neoforge-26.3`、`tea-craft-neoforge-1.21.1` 三个工程。它们是目录，不是三个 Git 分支。
- 完整文件树中未发现 `CONTRIBUTING`、`AGENTS.md`、issue／PR 模板或 GitHub Actions。可按现有代码风格提交小改动，并给出明确复现与验证。
- 首次发布前检索未找到既有 issue 或 PR；随后已发布上述 #1 和 #2。后续新问题仍需重新查重。
- 原许可为作者的自定义非商业许可，保留 LICENSE、署名和原仓库链接。

采叶缺陷在提交时仍存在于 NeoForge 26.3 的 `main`。Fabric 26.3 的相邻分支也返回 `PASS`，是待单独验证的同类风险。NeoForge 1.21.1 使用不同的 `ItemInteractionResult`，不能对三套源码批量替换。已提交的第一个 PR 只覆盖已经验证的 NeoForge 26.3。

## 已完成的 fork 配置与首次发布

2026-11-03 用户明确授权后，已为 `heiheids/tea-craft` 建立 `ObservedObserver/tea-craft` fork，推送首个修复分支，发布 issue #1 与 PR #2。GitHub 连接器没有 fork 工具，且创建 issue 返回 integration 403，因此使用本机同一账号的 `gh`／`git` 完成发布，再通过连接器回读核对。详细结果见 [发布记录](harvest-right-click/publication.md)。

以下本地配置已经在独立 `tea-craft` 仓库执行，保留为配置记录，不需重复改名。

```sh
git remote rename origin upstream
git remote add origin https://github.com/ObservedObserver/tea-craft.git
git fetch upstream
```

`upstream` 用于获取作者更新，`origin` 用于推送自己的修复。远端配置由所有工作树共享，后续操作前可用 `git remote -v` 核对目的地。

首份已发布内容的本地副本与补丁：

- [issue 正文](harvest-right-click/issue.md)
- [PR 正文](harvest-right-click/pr.md)
- [修复补丁](harvest-right-click/fix.patch)
- [既有验证记录](../../verification/teacraft-harvest-local1/README.md)

后续发布先查重、建立 issue 和修复分支，再推送分支并以作者 `main` 为 base 创建 PR。PR 使用实际 issue 编号关联，不预填虚构编号。以下为首个分支已经完成的推送命令。

```sh
# 首个分支的已执行命令，后续提交可继续推送同一分支
git push -u origin HEAD:codex/fix-mature-bush-harvest
```

## 后续每个问题的处理顺序

2026-11-03 的第二个独立贡献已完成：窑炉假烧／远离返回重置 [issue #3](https://github.com/heiheids/tea-craft/issues/3) 和 [PR #4](https://github.com/heiheids/tea-craft/pull/4)，分支 `codex/fix-kiln-batch-ignition`，工作树同级 `../tea-craft-prs/kiln-batch-ignition`。PR 基于作者 `main`，与采叶修复无依赖，含四个生产文件及一个手动回归说明，不包含构建参数或本地版本。上游锁定 0.67-beta 和覆盖至 0.83 的完整构建、本地 27 项原生用例及真实客户端运行证据见[发布记录](kiln-batch-ignition/publication.md)。

1. 先记录实际版本、加载器、JAR 哈希、游戏配置、复现操作及期望结果。使用 [问题记录模板](bug-template.md)。
2. 在作者当前 `main` 核对是否仍有问题，并搜索已有 issue／PR。区分上游缺陷、整合包定制和模组冲突。
3. 为独立根因新建 issue 和从 `upstream/main` 出发的修复分支。多个现象若确实共享根因，可以放在同一个 issue／PR；无关问题分别提交。
4. 修复真实调用入口，添加适合上游现有工程的回归。验证库存、耐久、状态和保存等实际结果，并尽量做旧版失败对照。
5. 用候选产物实测对应版本和加载器。静态发现其他端相似代码时，标注待验证，不冒充跨端通过。
6. PR 只包含本问题的源码、必要回归和简短说明。整合包版本号、NeoForge 升级、wrapper、许可元数据修正与无关资源调整，单独提出，不能夹带进本次采叶修复。
7. 记录 issue／PR 链接、上游基线、修复提交、已执行的测试及待验证项。作者合并后，重新 fetch，核对最终合并内容，再同步到整合包维护目录。

配置 fork 后，新问题可以这样建立工作树：

以下示例中的 `next-bug` 需换成已确认问题的简短名称。

```sh
# 在独立 tea-craft 仓库中
git fetch upstream
git worktree add -b codex/fix-next-bug ../tea-craft-prs/next-bug upstream/main
```

每个新 PR 默认从作者最新 `main` 起步，不从前一个尚未合并的修复分支起步。确实依赖另一个 PR 时，在描述中说明依赖关系，优先等前置合并后再更新。

PR 仍在审查时，在同一工作树追加小提交响应作者意见。不要重建同名 PR；不要对用户已有分支执行 reset、clean 或未经要求的强推。作者选择 squash merge 时，后续以远端实际提交与最终文件为准，不仅凭本地提交 SHA 判断是否集成。

## 与整合包的同步边界

上游工作树用于通用修复，整合包仓库负责本地平台坐标、组合测试、版本号与打包。第一份采叶 PR 只改 `TeaBushBlock.java`，不把整合包首次导入源码的整批提交 cherry-pick 到作者仓库。

上游尚未合并时，可以把已验证修复同步进 `mods/teacraft` 并记录其来源。同步应按补丁核对，保留整合包已有定制和回归，不能整目录覆盖。不要把作者仓库的完整历史合并到整合包根目录。

整合包中的 13 项 GameTests 和客户端记录可以作为 PR 的验证证据；它们不等于作者当前 checkout 自带或本轮重新执行的测试。若作者要求把测试纳入其仓库，可单独移植到其现有自检机制，或提出测试基础设施改动。

本轮已完成 fork、分支推送、issue 和 PR 发布，并回读确认。没有重新构建或执行游戏；PR 明确区分既有维护工程的运行证据与贡献分支本次的静态检查。
