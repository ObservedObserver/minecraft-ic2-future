# TeaCraft 窑炉修复与上游贡献

2026-11-03。开始基线 `d82b8ff4`，`main` 工作树干净。用户授权修复窑炉，验证先放煤、上一炉余煤、六件一炉、远离返回，并提交上游 issue／PR。

范围为 `mods/teacraft` 的窑炉服务端点火、客户端显示及独立 GameTests；上游独立工作树 `../tea-craft-prs/kiln-batch-ignition`，分支 `codex/fix-kiln-batch-ignition`。不改采叶 PR、其他模组或玩家存档。Shift 槽位及满成品格进度丢失为独立问题，不夹入此 PR。

实现选择：接通既有菜单按钮 100，在客户端界面显示服务端“开始烧制”按钮；已有煤时允许填齐一批后点火，后加煤保留原自动点火。禁止客户端及未绑定世界的实体点火，界面仅显示菜单权威计时，包括 0。保留六坯料、8 煤和 24000 tick，不在第一件入炉时锁定批次。

验证计划为真实菜单按钮及重复点火、缺煤、两种放入顺序、余煤、六件物品与保存数据，再以最终 JAR 验证客户端按钮网络、远离／返回、保存退出和重新打开世界。上游最新 `main` 回读仍为 `cc4bc481463ebf3a497dfdec388a810e3e473605`，kiln issue／PR 查询为空。既有源码审查与旧版客户端证据保留在 `docs/verification/teacraft-kiln-review`。

新验证和临时产物分别放 `docs/verification/teacraft-kiln-local2/`、`.local/teacraft-kiln-local2/`。生产版本拟为 `1.4.19-local.2`；交付默认完整整合包。发布清单在候选验证完成前保持历史值。

实现已提交于 2026-11-03 的 `fix(teacraft): start pre-fueled kiln batches on the server`，`92b3861b`。27 项源码 GameTests 与最终 JAR GameTests 通过，同套 local1 JAR 在新增“库存同步不能点火”回归失败。完整十模组候选由既有 Windows 安装脚本实际安装到隔离实例，当前正在验证最终 JAR 的真实界面输入和两次 JVM 重启。

发现另一 session 的 `docs/sessions/2026-11-03-wireless-local24.md` 明确负责 IC2 local24 与最终完整包清单。此处不修改 `pack/mods.lock.json` 或局域网首页，不占用其发布名；本轮准备包含已交付 IC2 local23 和 TeaCraft local2 的独立完整本地快照，验收报告及候选哈希供该 session 合包时使用。IC2 未提交的 local24 修改不属于本轮，不暂存或运行其工程。

## 已完成与合包交接

最终候选 `mods/teacraft/build/libs/tea-craft-neoforge-26.3-1.4.19-local.2.jar`，809245 字节，SHA-256 `f972b7f093fcaab348444818238ee1e8e0a5b66c74ad3e721d3991c560b86a20`。源码／最终 JAR 各 27 项原生用例完成；旧 JAR 在新增库存初始化回归失败。三个 Shift／满输出 `observation` 仍记录独立缺陷，不表示相关功能已修复。

最终 JAR 的十模组客户端已完成原生界面键盘点火，两批各六件，煤 64 → 56 → 48，远离客户端卸载再返回不重置，第一炉中途与第二炉完成后的两次真实 JVM 重启均通过。诊断探针不在生产 JAR 或完整包中，全部测试进程已自行正常关闭。正式报告、XML、JSON 与源码在 `docs/verification/teacraft-kiln-local2/`。

已发布上游 [issue #3](https://github.com/heiheids/tea-craft/issues/3)／[PR #4](https://github.com/heiheids/tea-craft/pull/4)，五文件，open、非草稿，`Closes #3`。上游提交为 2026-11-03 的 `fix(neoforge): start pre-fueled kiln batches on the server`，`41a17a3f0fcd2d3c8791781ecb18a11044302477`；原始锁定 0.67-beta 与覆盖到 0.83 的完整上游构建均成功。原生运行和客户端验收为 0.83。

完整本地快照为 `.local/releases/Minecraft26.3-Full-IC2local23-TeaCraftlocal2.zip`，SHA-256 `d286268cbd535c112bbeb531adb17febbd62707684107f8ec0ec4861e46eba09`。最终 ZIP 解压后重新安装到空实例，十 JAR 哈希、光影选择和六矿石登记已核对。没有改当前统一包锁和 LAN 首页；后续 local24 合包取上述 TeaCraft JAR 并按实际组合验收，不将本记录解释为已验证 IC2 local24。
