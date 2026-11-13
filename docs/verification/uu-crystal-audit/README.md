# IC2 local31 模式存储水晶显示 ∞ B

2026-11-13。铱矿石 `ic2:iridium_ore` 默认可扫描、记录和复制。每块消耗 **120 mB UU 物质**。默认定价 `12000` 乘以 `0.00001` 换算为桶。这与原版 IC2 Experimental 的复制表一致。[本包定价](../../../mods/ic2/src/main/java/ic2/core/init/IC2Config.java#L386-L403) · [单位换算](../../../mods/ic2/src/main/java/ic2/core/uu/UuIndex.java#L43-L46) · [IC² Wiki](https://wiki.industrial-craft.net/index.php?title=Tutorial:Replication#Examples)

## 根因

水晶保存物品模式，悬停时在客户端本地查询 UU 价格。UU 价格表只在服务端启动时构建，独立客户端没有收到该价格。查询不到项目时返回 `Double.POSITIVE_INFINITY`，提示直接格式化成 `∞ B`。复制机从服务端价格表读取并扣除实际用量，机器菜单同步服务端的 `patternUu`。仓库的上游基线已经采用相同的构建和查价路径。[水晶提示](../../../mods/ic2/src/main/java/ic2/core/item/ItemCrystalMemory.java#L35-L71) · [价格表启动入口](../../../mods/ic2/src/main/java/ic2/core/event/EventHandler.java#L150-L165) · [查价回退](../../../mods/ic2/src/main/java/ic2/core/uu/UuGraph.java#L76-L81) · [复制机菜单](../../../mods/ic2/src/main/java/ic2/core/block/machine/container/ContainerReplicator.java#L21-L32)

## 复现

使用完整包锁定的 `ic2-neoforge-26.3.0-local.31.jar`，SHA-256 为 `bf358bd0be3ed229f898b4d54d7980e7f2a70d58710793e70b5622817b43178e`。用两份进程在本机连接独立 NeoForge 26.3.0.83 服务端，只加载 IC2 和临时验证探针。探针把扫描机进度推进到最后一 tick，由机器完成扫描并消耗样品，再调用机器的写入、导入与单次复制按钮处理。客户端读取通过真实联机库存同步收到的水晶，并调用原版物品提示入口。复制过程由游戏 tick 执行。

| 检查 | 结果 |
| --- | --- |
| 服务端扫描、写入与导入 | 成功，识别为铱矿石 |
| 客户端原版物品提示文本 | 模式存储水晶 / 物品：铱矿石 / UU物质：∞ B |
| 服务端复制机计算 | 0.12 B |
| 服务端复制结果 | 1 块铱矿石，1,200 tick，UU 从 200 mB 降到 80 mB |

探针与原始日志位于本地 `.local/uu-crystal-audit/`，有效运行目录为 `run-c2jau0t2`。验证覆盖两进程本机联机与默认定价，玩家截图所在实例的实际服务端配置未检查。
