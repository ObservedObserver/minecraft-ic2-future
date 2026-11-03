# TeaCraft 窑炉修复与上游贡献

2026-11-03。开始基线 `d82b8ff4`，`main` 工作树干净。用户授权修复窑炉，验证先放煤、上一炉余煤、六件一炉、远离返回，并提交上游 issue／PR。

范围为 `mods/teacraft` 的窑炉服务端点火、客户端显示及独立 GameTests；上游独立工作树 `../tea-craft-prs/kiln-batch-ignition`，分支 `codex/fix-kiln-batch-ignition`。不改采叶 PR、其他模组或玩家存档。Shift 槽位及满成品格进度丢失为独立问题，不夹入此 PR。

实现选择：接通既有菜单按钮 100，在客户端界面显示服务端“开始烧制”按钮；已有煤时允许填齐一批后点火，后加煤保留原自动点火。禁止客户端及未绑定世界的实体点火，界面仅显示菜单权威计时，包括 0。保留六坯料、8 煤和 24000 tick，不在第一件入炉时锁定批次。

验证计划为真实菜单按钮及重复点火、缺煤、两种放入顺序、余煤、六件物品与保存数据，再以最终 JAR 验证客户端按钮网络、远离／返回、保存退出和重新打开世界。上游最新 `main` 回读仍为 `cc4bc481463ebf3a497dfdec388a810e3e473605`，kiln issue／PR 查询为空。既有源码审查与旧版客户端证据保留在 `docs/verification/teacraft-kiln-review`。

新验证和临时产物分别放 `docs/verification/teacraft-kiln-local2/`、`.local/teacraft-kiln-local2/`。生产版本拟为 `1.4.19-local.2`；交付默认完整整合包。发布清单在候选验证完成前保持历史值。
