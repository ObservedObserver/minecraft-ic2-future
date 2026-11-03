# fix(neoforge): restore mature tea bush harvesting

NeoForge 26.3 中，即使主手为空，玩家右键也会先进入方块的 `useItemOn`。茶树对非剪刀返回 `PASS`，使原版跳过后续的 `useWithoutItem`，成熟树因而无法采叶。

将这个分支改为 `TRY_WITH_EMPTY_HAND`，恢复原生采叶回退。剪刀成熟分枝和未成熟拒绝分支保持原样，产物数量、鲜叶产地、成熟时间及存档格式不变。

## 验证

- 既有本地 NeoForge 26.3 维护工程中，13 项原生交互回归通过。
- 同套测试加载原版 1.4.19，3 项采叶用例失败，其他 10 项通过。
- 已用修复 JAR 在 macOS 十模组客户端实际鼠标采叶、剪刀分枝，并完成保存关闭重启核对。
- 本贡献分支已检查最小差异与 `git diff --check`。本轮没有在作者原构建坐标下重新构建或运行游戏；上述运行记录来自已验证的本地维护工程，尚未把测试基础设施移入本 PR。

仅修改 `tea-craft-neoforge-26.3` 的 `TeaBushBlock.java`，不改变其他加载器工程或发布版本号。

Closes #1
