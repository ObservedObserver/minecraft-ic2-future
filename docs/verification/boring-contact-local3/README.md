# 盾构机实体处理 local3 验证

2026-11-10。基于 `feat(infrastructure): add TNT powered blast quarry`，仅调整 Infrastructure 的盾构机实体阻挡规则。基岩保护、施工事务、付费连续移动、盾头磨损、密封要求及爆破矿机规则保留。

## 交付

生产 JAR `ic2-infrastructure-26.3.0-local.3.jar`，326,372 字节，SHA-256：

```text
e36848767c5b7df7f00a4302422bce9cef7c583b065c9ff97b1ca25fb35770ae
```

独立更新包 `.local/releases/IC2-Infrastructure-Contact-local3.zip` 包含一个扩展 JAR 和 Markdown 说明；解压后的 JAR 与测试使用的产物字节一致。见[交付清单](delivery.json)。保留 IC2 和其他模组，替换旧 Infrastructure JAR；本任务没有改完整包锁、LAN 服务或其他模组生产代码。

## 原生回归和旧版对照

最终 **120 项扩展 GameTests 全通过**，包括既有 101 项和新增 19 项实体处理测试。分别执行源码、最终生产 JAR + IC2 local31、最终生产 JAR + 已交付 IC2 local30。

- [源码 120 项](gametest-final-source.xml)
- [最终 JAR + local31 的 120 项](gametest-final-jar-current.xml)
- [最终 JAR + local30 的 120 项](gametest-final-jar-local30.xml)
- [旧 Infrastructure local2 的对照](gametest-final-jar-old-local2.xml)：同一套 19 项新增测试，8 项按预期失败，证明旧版会被掉落物／鱼卡住且没有接触攻击。
- [测试产物哈希与对照结果](final-jars.json)

新用例检查掉落物／经验球不挡施工及移动、开挖面鱼与前盖鱼、命名鱼、离线主人宠物与驯服马、玩家保护优先、攻击限频、自动驾驶连续攻击后继续、目标离开后不追击、攻击事件取消、伤害事件取消与 EU 返还、回调中命名目标、基岩／保护方块拒绝先于攻击、缺电／满仓不攻击、半程遇生物保留已付费进度、松键／下车停止、回调重入不能重复攻击、矿车仍阻挡、冷却保存而驾驶命令不恢复。

首轮连续攻击测试失败记录见[初次报告](gametest-first.xml)和[带状态的复查](gametest-cooldown-failure.xml)。复查显示第一次伤害后健康为 6，自动驾驶关闭、状态 occupied。查当前原生受伤实现后确认第二击碰到 `damageCooldownTime`，不能把原版短暂无敌帧当作保护事件拒绝。现在提前等待原生伤害间隔，不跳过无敌帧；真正的攻击／伤害取消仍停车。修正后全部通过。连续攻击用例固定生物击退抗性来验证留在原地的连续受伤，另有目标主动移出范围后停止追击的用例。

运行命令：

```sh
./dev build infrastructure -- --offline
./dev gametest infrastructure -- --offline
./dev gradle infrastructure gameTestJar --offline
python3 docs/verification/boring-contact-local3/jar-tests.py
python3 tools/tunnel_boring_runtime_assets.py check
python3 tools/blast_quarry_runtime_assets.py check
./dev check
```

JDK 25、Minecraft 26.3、NeoForge 26.3.0.83。盾构机 36 个运行资源和爆破矿机 46 个运行资源同步检查通过，几何和贴图未修改。全仓检查通过，见[输出](workspace-check.txt)。测试源集不进入生产 JAR。

## 完整客户端、真实驾驶与 JVM 重启

macOS 隔离存档，十四个生产模组加一个验证探针，精确依赖见[客户端清单](client-mods.json)。Iris／Sodium 在场，未启用光影包。通过真实菜单点击“自动前进”“驾驶”，使用生产客户端心跳及网络输入驱动车辆；探针不调用内部施工函数代替驾驶。

测试世界构造封闭干燥起步隧道、前壁和相邻水域，生成两条原生鳕鱼分别占据接下来两步的前盖位置；关闭鱼的 AI 以固定障碍位置，保留原生生命、受伤、死亡和掉落逻辑。额外放置物品实体和经验球。达到指定位置后探针主动停车，便于逐项核对。

| 场景 | 结果 |
| --- | --- |
| 两条命名鱼 | 两条鱼均保留 3 点生命；原生攻击次数 0，EU 与电池电量不变，车辆不动，自动驾驶关闭，提示 occupied。见[状态](named-fish-stop.json)与[界面](named-fish-protected.png)。 |
| 两条普通鱼 | 触发两次原生伤害，两条鱼正常死亡；车辆从 Z=0 连续完成至 Z=-2，两步均成功密封。产物与经验不再卡车，隧道保持干燥，前盖为付费石砖。见[状态](underwater-two-steps.json)与[实机画面](underwater-fish-cleared.png)。 |
| 第三步付费后半程停车 | 保存于第 11/40 移动 tick，真实坐标 `(0.5,101,-1.775)`，盾头磨损 27、材料 287、电池 85,740 EU。见[退出前](before-restart.json)。 |
| 正常退出并启动新 JVM | 身份、坐标、锚点、库存全部 170 槽、EU、电池电量、移动进度、磨损、建材均与退出前一致；未恢复驾驶或自动指令。见[重启后](after-restart.json)。 |
| 重启后重新驾驶 | 完成第三步到 Z=-3，盾头磨损仍 27、材料仍 287、电池仍 85,740 EU；没有重复扣费、挖掘或磨损。见[完成快照](resumed-third-step.json)。 |

[客户端结果](client-result.txt)记录两个独立 JVM 的通过结果。画面用于确认实际客户端和 HUD，场景在封闭隧道内较暗；数量、血量、费用和密封状态以服务端快照及断言核对。

首轮客户端夹具忘记设置起步前壁，等待玩家装配时水自然流入，机器正确报 `rear_seal`。该场景没有放宽防水逻辑，而是补齐已有玩法要求的封闭起步段后重跑；[原状态](open-entry-state.json)和[中止记录](client-open-entry-failure.txt)保留。

最终第二次退出时，在世界保存完成后观察到暮色 `travellers_wings_state` 客户端包访问已退出的玩家而报错，进程正常退出；见[原日志片段](twilight-exit-warning.txt)。这是未在本任务修复的跨模组退出阶段问题，已记入已知问题。不能据本轮通过宣称整合环境没有任何日志异常。

## 边界

Windows、启用光影包、多人长期负载、所有第三方宠物／保护模组和所有生物种类未实测。宠物保护依赖标准驯服标记、归属接口或名称；自定义模组若完全不暴露这些信息，需单独适配。攻击走原生事件和伤害结算，不保证各种生物一定逃跑，也不绕过伤害免疫。

本轮检查正常 JVM 保存重启，不扩展为崩溃瞬间的跨区块原子存档保证。仍不常载、不寻路、不可无人自动驾驶，也不取消海底的密封起步要求。

使用、参数与具体判定见[实体处理说明](../../design/boring-contact.md)。
