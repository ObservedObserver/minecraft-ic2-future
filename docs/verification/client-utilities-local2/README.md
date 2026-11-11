# Client Utilities local2：砍脚口与可选隔墙攻击

2026-11-10。生产版本 `26.3.0-local.2`，Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25。完整包为 `Minecraft26.3-Mods-Utilities-local2.zip`，在 Infrastructure-local4 上只替换客户端助手，其余 13 个生产 JAR 逐字节不变。

## 使用与判定

只露出脚的刷怪塔无需开启隔墙。原 local1 通过玩家眼睛到怪物眼睛的连线筛选，头部被挡就被排除；local2 在实际碰撞箱内检查脚部、身体、侧面和当前准星相交位置，按方块真实碰撞形状检查遮挡，并转向选中的同一个点。半砖与活板门的空隙不会被当成整块墙。

右 Shift → 参数 → 攻击设置…：新增“隔墙攻击”，默认关闭，旧配置缺少该字段时也关闭；“隔墙距离”默认 3.5 格，可设 0–4.5 格，仍受总攻击距离限制。总距离默认 3 格时，隔墙距离设 3.5 格也不会扩大总范围。先找可见位置，只有开启隔墙且距离许可才使用被遮挡的位置。

宠物、好友、队友、命名生物等既有筛选不变；使用原生攻击包、冷却、武器伤害和 IC2 耗电，不改服务器规则。参数保存，自动功能的开启状态不保存。极窄或特殊形状开口采用有限点采样，未自动找到时可以先把准星对准露出的身体。

## 验证结果

| 验证 | 结果与证据 |
| --- | --- |
| 构建、JUnit | 成功，12 项，0 失败／错误；[junit.xml](junit.xml)，含旧配置默认关闭、开关保存及非法距离规范化 |
| 旧生产 JAR 对照 | 5 项：无遮挡正常打死，半砖脚口、活板门口、侧缝和完整墙后均不攻击；[before.json](before.json) |
| 新生产 JAR 几何专项 | 17 项通过；[geometry.json](geometry.json) |
| 既有功能回归 | 20 项通过；钓鱼自然咬钩／掉落／重抛、主副手吃饭、黑名单、手动打断、纳米剑真实扣电、进食优先与恢复；[scenarios.json](scenarios.json) |
| 菜单与输入分发 | 9 项通过；原生键盘事件、控件点击、隔墙开关和距离保存、GUI scale 6 布局、重绑定使用键；[ui-events.json](ui-events.json) |
| JVM 正常保存重启 | 参数与物品保持，自动功能全部关闭，无自动持键；[restart-check.json](restart-check.json)。重启后再次验证关闭隔墙仍能命中脚口：[restart-feet.json](restart-feet.json) |
| 干净安装与发布 | 中文路径解压复制 14 个 JAR、完整 ZIP 与新旧包 HTTP GET 哈希校验通过；[release.json](release.json)、[download.json](download.json) |

专项包含成年／幼年僵尸脚口、半砖、顶置铁活板门、侧缝、关闭自动转向、默认墙后拒绝、主动隔墙、隔墙距离与总距离分别限制、宠物／命名保护、关闭隔墙立即停止、菜单暂停与关闭菜单恢复。可见场景同时断言“眼睛连线被挡”“实际转向点可见”和真实服务端掉血；隔墙正例断言转向点被挡仍由原生攻击造成服务端伤害。

测试在 macOS 的真实十四模组客户端与集成服务器中执行，生产 JAR 列表在 [client-mods-after.json](client-mods-after.json)，与发布逐个一致。独立测试探针只用于创建隔离场景、触发真实输入入口和读取状态，不进入生产包，不修改伤害或攻击判断。夹具代码为 [UtilitiesProbe.java](UtilitiesProbe.java)，执行脚本随此目录保留。没有使用玩家存档。

![半砖脚口命中后的怪物受伤画面](feet-hit.png)

![隔墙攻击设置](wall-settings.png)

![较大 GUI 缩放布局](settings-scaled.png)

## 交付

- [局域网下载首页](http://192.168.1.6:8778/)已置顶本包，复用原服务。
- [完整十四模组包](http://192.168.1.6:8778/Minecraft26.3-Mods-Utilities-local2.zip)。退出游戏、备份存档、移出同模组旧版，将包内 14 个 JAR 复制到实例 mods，无 CMD。助手与基建扩展分别可省略。
- [助手单独 JAR](http://192.168.1.6:8778/client-utilities-neoforge-26.3.0-local.2.jar)。原 Infrastructure-local4 其余 13 个模组可继续使用。
- 完整包包含对应提交的助手源码和 GPL 许可；源提交、生产 JAR 与 ZIP 哈希见 [artifact.json](artifact.json) 和 [release.json](release.json)。旧锁完整归档到 `pack/history/mods-infrastructure-local4.lock.json`。

## 验证边界

未完整验收 Windows 原生键鼠、操作系统物理输入／失焦、远程联机延迟及反作弊差异、高密度刷怪长期负载、所有模组食品与暮色多部件 Boss。客户端允许尝试攻击不保证每个服务器接受命中。未对完整包专服作新承诺。

日志仍有 IC2 `@OnlyIn` 兼容提示、离线测试身份的认证／Realms 错误、地图在线版本检查超时及可选模组类未安装提示，不能称为无日志异常。摘录在 [log-observations.txt](log-observations.txt)；本轮正常退出与保存证据保留，未扩修其他模组。测试采用游戏原生事件分发，不等同于操作系统物理键鼠验收。
