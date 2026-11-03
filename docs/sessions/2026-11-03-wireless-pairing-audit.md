# 无线中继配对核查交接

## 目标与范围

用户要求核查中继不会配对、失败后反复“未加载”的问题。基线 `main` / `26d2b30e`，工作树开始时干净。本次负责新的 `WirelessPairingGameTests`、对应测试注册与核查文档，没有其他 session 修改混入。

用户明确不要追问现场参数，后续优先自己构造对照。本次按调查处理，未扩展玩法、未改生产配对逻辑或交付包。没有接触玩家存档。

## 已完成

- 通过原生 `ServerPlayer.gameMode.useItemOn` 验证 A → R → R → B 四次点击的两段配对与实际输电。
- 复现工具持有失效／未加载的上游选择时连续普通右击仍失败，对空右击不清除。
- 验证潜行右击可清除工具选择，同一中继和接收端恢复，无需拆机，且保留已配对的上游。
- 已交付 IC2 local23 的三处相关类与本次编译结果逐字节一致。
- 详细入口、结果、JAR 哈希与边界见 [核查记录](../verification/wireless-pairing-audit/README.md)。

## 本次验证

| 项目 | 实际执行 | 结果 |
| --- | --- | --- |
| 编译与无线原生回归 | `JAVA_HOME="$PWD/.local/logistics-art/runtime/jre.bundle/Contents/Home" ./dev gametest ic2 -- '-Pic2TestFilter=ic2:wireless*' --offline` | 38 项，0 失败，包含新增 4 项 |
| 交付 JAR 核对 | Python `zipfile` 对比三份 `.class` 与实际编译输出，SHA-256 核对原包 JAR | 一致 |
| 静态检查 | `./dev check`、`git diff --check`、本次 Markdown 相对链接检查 | 通过，解析 11049 个 JSON，锁定 10 个已交付模组 |
| 局部格式化 | `spotlessJavaApply`，`spotlessIdeHook` 指定新增测试文件绝对路径 | 已格式化单文件；首次传相对路径被跳过，改绝对路径后完成 |

没有启动独立客户端、服务器或下载服务；GameTest 进程已正常退出。运行世界和原始日志在既有忽略目录内，不清理共享缓存。没有新建发布包或外部发布。

收尾发现另一 session 正在修改 `mods/teacraft/src/gameTest/java/com/heishandashu/teacraft/test/TeaKilnAuditTests.java` 和 `docs/verification/teacraft-kiln-review/`，不属于本次范围，不暂存或提交。提交只包含本次 IC2 测试、对应核查证据和文档；提交 ID 可通过本文件的 Git 历史取得。

## 后续维护注意

待修复的是工具失败选择恢复及提示。`selection_offline` 同时覆盖区块未加载与方块实体缺失；普通空气右击目前仅清理传送机选择。不要引入自动区块加载来掩盖工具恢复问题，也不要破坏成功配对后清空选择或中继独立上下游规则。

本次两项含 `Audit` 的测试见证保留失败选择的现状，后续修改恢复策略时应更新，不应保留错误作为兼容要求。完整客户端输入／网络和真实卸载重载尚未验收。
