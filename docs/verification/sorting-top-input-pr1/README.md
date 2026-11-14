# IC2 电动分拣机上方取料 PR 核查

整合包仓库的 PR #1 由 `jojocys` 于 2026-11-01 从 `codex/sorting-top-input` 提交。初始提交为 `feat(ic2): pull sorting inputs from chests above`（`43c480ea`），远端基线为 local17。2026-11-14 加入菜单槽位兼容修复后，PR 合入 GitHub `main`，随后同步到本地 local33。[整合包 PR #1](https://github.com/ObservedObserver/minecraft-ic2-future/pull/1) · [GitHub 合并提交](https://github.com/ObservedObserver/minecraft-ic2-future/commit/5addaeb8e63e455ef65bb1cc138603148e1a59c6)

## 行为与兼容性

- 电动分拣机至少有 20 EU 且缓冲区能放下时，每刻从紧贴正上方的单箱或双箱取 1 件。取料本身免费，成功输出仍扣 20 EU/件。其他五个方向沿用原过滤、整批出货与默认出口规则，漏斗和主动管道仍能供料。[PR 差异](https://github.com/ObservedObserver/minecraft-ic2-future/pull/1/files)
- 上方永久改为输入，旧存档中设为上方的默认出口在加载时改到下方。旧上方过滤样品仍在存档中，分拣时忽略。原先用顶部箱子接货的线路升级后会从这个箱子取料，需先移箱或调整线路。[旧存档迁移及输出逻辑](https://github.com/ObservedObserver/minecraft-ic2-future/blob/43c480eaa2db4888dc5736b14af860464f41c0f2/mods/ic2/src/main/java/ic2/core/block/machine/tileentity/TileEntitySortingMachine.java#L66-L119)
- 原 PR 删除上方 7 个槽，导致后续槽号变化。合并前改为 7 个隐藏且不可操作的占位槽，保留旧菜单的 93 个槽号和其他方向的过滤配置。回归测试使用旧顺序初始化菜单，再点击上方与东侧，确认上方存档规则和鼠标上的物品保留，东侧收到正确的过滤配置。未启动混版客户端和服务端进行联机实测。[菜单兼容修复](https://github.com/ObservedObserver/minecraft-ic2-future/commit/183807031e73b26782f8979970c8b2c1e2fc297f)

## local33 验证

当前完整包 `Minecraft26.3-Mods-TwilightForest-local10.zip` 内的 IC2 local33 与发布锁的 SHA-256 一致。它的分拣机没有主动取料入口。同一份已发布 JAR 在隔离环境重新跑了 665 项 GameTests，全部通过。

PR 的三个生产类、两份语言文件和七项新增用例可直接套用到当前源码。先用 Git 中的 local33 快照验证，22 项原物品路由通过，套补丁后 29 项通过。该快照少了现行发行 JAR 已带的 11 项群系和纳米剑用例。两轮候选 JAR 全量各有一项失败，先是火把花收获，后是区块加载器 `missing own position`。原始报告分别为 `sorter-pr-candidate-jar-full.xml` 和 `sorter-pr-candidate-jar-full-rerun.xml`，失败原因未定位。

另在隔离副本中复制当前工作目录的 IC2 源码和资源，包含已在发行 JAR 中的本地群系和纳米剑改动，再套用同一补丁。构建、12 项 JUnit 和直接加载候选 JAR 的 **672 项 GameTests** 全通过，其中 29 项是物品路由。该候选和发布 JAR 比对，8343 个文件条目逐字节相同，7 个分拣相关条目变化，新增 1 个 GUI 内部类。未采用 PR 针对 local21 的二进制兼容脚本。XML 和构建日志保存在 `.local/sorter-pr-review.TOapDB/`，最终游戏测试报告为 `mods/ic2/build/reports/sorter-pr-current-source-jar-full.xml`。

## 合并验证

- 远端 local17 分支通过构建、JUnit 和 30 项物品路由 GameTests。带菜单兼容修复的本地 local33 候选 JAR 重跑通过 673 项 GameTests，包含 30 项物品路由。首次全量有 3 项风力动能和 1 项无线区块票据测试失败，同一 JAR 重跑全通过，原因未定位。首次与复跑分别保存在 `pr1-local-jar-full.xml` 和 `pr1-local-jar-full-rerun.xml`。
- 十五模组隔离客户端通过原版菜单交互验证上方占位槽不可操作，东侧可设置 4 件一批，分拣后源箱和缓冲均清空，东箱收到 4 件，剩余 920 EU。正常保存并用新 JVM 重开后，再次核对东侧配置、旧上方样品、物品和电量。结果见 `.local/sorter-pr-review.TOapDB/client-v_w2x9rl/` 中的 `filled.txt` 和 `reloaded.txt`。早期两次客户端失败来自探针读取空过滤样品和使用错误鼠标键值，修正探针后通过。
- 本地合并提交 `f1cf7e99` 保留 local33 版本和已有未提交修改，旧版本的实验说明作为历史验证材料归档。合并后在隔离环境重新构建，12 项 JUnit 和 30 项物品路由通过，见 `pr1-postmerge-routing.xml`。仅远程 PR 内容进入 GitHub `main`。本次没有安装或重新打包。
