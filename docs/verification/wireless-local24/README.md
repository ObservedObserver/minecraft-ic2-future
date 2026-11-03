# 无线节点 local24 与完整十模组交付

2026-11-03。开发基线为 `main` / `92b3861b`，开始时只有另一 session 的 TeaCraft local2 验收证据未提交。用户授权修复配对失败卡住、中继本地输出、默认关闭且与电量独立的自身区块常载，并要求完整包。本次没有修改玩家实例或玩家世界。

## 最终行为

- 配对失败清除本次无线选择。上游未加载、位置已无线圈、设备身份被替换分别提示；方向、内核、端口等拒绝也清除选择。下一次点击上游即可重新开始。空气右击或潜行右击有权配置的线圈可取消工具选择，传送机原有功能保持。三台链仍按 A、R、R、B 四次点击。
- 中继作为本地 EU 输出源，可接导线供本站设备，不接受本地输入。沿用内核电压、本地每 tick 最多一包和 8192 EU 共享缓存。接有本地电网时预留一包，先让本地电网取电，再将余量无线转发；没有接线时不预留，断线后释放。预留不增减 EU。当地持续满负荷取电时下游可能减速，不提供公平配额。
- 三种模式均有“本站区块常载”，默认关闭。只选择本机所在区块，不加载沿途或整个工厂；不耗 EU，独立于缓存、内核、红石与输电启停。关闭常载或拆机才撤销本站请求，同区块其他请求仍有效。旧 NBT、拆除重放默认关闭。底层可加载必要的周边依赖，不能将选区为一块等同于只占一块内存。
- 常载复用已有共享票据和持久恢复，并扩展加载时的来源校验以识别线圈。原独立加载器的耗电、选区及共享规则保留。仅放置者通过已打开的本机菜单操作新开关。
- 菜单调整为 320×240，保留缓存、端点、距离、流量、损耗和库存，自动 GUI 缩放下完整显示。配对顺序仍见工具提示及 [使用说明](../../design/wireless-power-implementation.md)。本地输出也使用 40 tick 工作灯保持，既有无线光束计时不变。

代码提交分别为 2026-11-03 的 `feat(ic2): add relay local output and optional node chunk loading` 与 `fix(ic2): reserve relay packets for local cold starts`。最终生产源码提交为 `a5b17782960b3bba9612016476c76bcf05305682`，证据和发布说明另行提交。

## 构建与原生回归

设置 `JAVA_HOME` 为已有 Java 25，复用 `.cache/gradle`。开始可用空间约 29 GiB，没有复制 JDK 或下载整套新依赖。

```sh
./dev gametest ic2 -- assemble test --offline
./dev gametest ic2 -- '-Pic2TestFilter=ic2:wireless*' assemble --offline
./dev check
./dev verify-release .local/releases/Minecraft26.3-Full-local24.zip
git diff --check
```

| 本次检查 | 结果 |
| --- | --- |
| 完整源码构建和 JUnit | 通过，12 项 JUnit，0 失败；本目录保留三份 `TEST-*.xml` |
| 完整 IC2 原生回归 | [651 项，0 失败](native-full.xml) |
| 最终候选无线专项 | [47 项，0 失败](native-wireless.xml) |
| 原有配对调查测试 | 已更新为失败清除、普通重试成功与空气取消的正确断言 |
| 冷启动旧候选见证 | [新增断言在未预留电压包时失败](cold-start-witness.xml)，修复后纳入最终通过报告 |
| 实际产物类核对 | [四处核心类](classes.json) 与实际 GameTest 编译输出逐字节相同 |

新增覆盖空机冷启动、本地满包和每 tick 限额、禁用与输入拒绝、共用缓存及两出口电量守恒、真实原生电网供本地和下游、无玩家的远端空电链持续运行与恢复、默认关闭、单区块选择、共享票据独立释放、拆除与旧 NBT、所有者／菜单权限、加载来源校验。修改共享加载器校验后已执行完整 IC2 回归，原独立加载器测试继续通过。

冷启动审查发现第一候选在空缓存下每次收到少于一个本地电压包，又立即发给无线下游，本地会始终攒不够。修复只对实际接入本地电网的中继保留一包；未接线的多跳测试继续按原时序通过。没有为通过测试取消电压或凭空补电。

## 正式 JAR 的完整客户端

从空目录通过统一安装入口安装全部十模组及官方光影，再临时加入独立诊断模组。没有修改生产逻辑，也没有把诊断模组打进完整包。最终候选 JAR 与本轮 GameTest 输出和 ZIP 内 JAR 一致。探针 [Wireless24Probe.java](Wireless24Probe.java) 通过 `MultiPlayerGameMode.useItemOn`、真实 GUI 按钮和生产网络操作配对及开关；世界夹具、独立计量场景和读取由服务端诊断代码准备。操作为 API 驱动，未冒充人工鼠标或 Windows 测试。

| 场景 | 实际结果与证据 |
| --- | --- |
| 默认状态 | 三种模式均默认不常载，见 [default-off.json](default-off.json) |
| 不可用上游后普通重试 | 生产网络提示失败并清空选择，随后四次点击接成两跳，见 [offline-cleared.json](offline-cleared.json)、[paired.json](paired.json) |
| 空气取消 | 见 [air-cleared.json](air-cleared.json) |
| 三种模式常载按钮 | 实际菜单同步开关为真，每台选择数为 1，见 `toggle-0/1/2.json` |
| 铜线本地供电与下游 | A 初始 1024 EU，R/B 为零，本地电池盒预置 39936 EU；通过铜线补足 64 EU 到 40000，R 留 32，B 得 578.56，见 [local-output.json](local-output.json) |
| 中文菜单与夜景 | [完整菜单](relay-menu.png)、[光影夜景与六矿石](night-site.png)，Iris active=true、fallback=false、stored error 为空 |
| 玩家远离 | 玩家在 4096 格外，客户端已没有三台方块实体，服务端均仍 ticking；见 [distant-outage.json](distant-outage.json) |
| 实际 JVM 保存退出与重启 | 设备身份、模式、上下游、开关、缓存与累计损耗逐字段一致；见 [重启前](before-restart.json)、[重启后](after-restart.json) |
| 恢复工作 | 比较完保存值后，重新设置独立的 32 EU 场景并启用节点，移除本地负载，末端得到 20.48 EU，见 [power-restored.json](power-restored.json) |
| 关闭全部常载 | 三台选择数归零，实际 IC2 票据已释放，见 [loading-off.json](loading-off.json) |

本地接线计量守恒：新增的 1024 EU = 本地 64 + 预留 32 + 末端 578.56 + 起点无线损耗 204.8 + 中继无线损耗 144.64。没有把预置电池盒的 39936 EU 当作中继产出。

为稳定逐字段保存比对，重启夹具先将三台设为停机并保存独立的小数缓存 123.125、45.5、7.75 EU，常载保持开启。重启时玩家仍在远处，节点已由票据恢复；随后独立恢复场景重新启用设备。真正“运行但缓存全空，重新来电无需更改设置”的条件由原生远端空电链测试覆盖，不混淆这两种夹具。

初始诊断账号名超过 16 字符导致握手失败，修正后重跑。初始高菜单在自动缩放下裁切，布局压紧后重新构建，再从空目录安装最终候选完成上述验收。原始失败日志与中间计量 JSON 保留在忽略目录，未算入最终通过；已停止使用的两份冗余中间实例已清理。

客户端两次最终启动均正常保存并退出 JVM。仍有既有 OnlyIn／logoFile、离线身份与暮色 `travellers_wings_state` 退出排队回包异常，未称日志完全无错误。本次未执行 Windows 原生、远程多人、第三方保护、长期性能压力、其他光影和完整 Boss 流程；完整独立专服的暮色客户端类问题也未修复。没有以集成服务器验收宣称专服支持。

## 完整包、安装与下载

完整包为 `.local/releases/Minecraft26.3-Full-local24.zip`，52,530,683 字节，SHA-256：

```text
21410f3f0c830d4a0d02b5c710bab2855bdc89598b909d439c177ee164e1894d
```

IC2 `mods/ic2-neoforge-26.3.0-local.24.jar`，8,910,138 字节，SHA-256 `b40fed452c53cb8384e84d2b34ba83c1a84694c70661fdd23d2abc7977a52185`。TeaCraft local2 为 `f972b7f093fcaab348444818238ee1e8e0a5b66c74ad3e721d3991c560b86a20`，与另一 session 的 [local2 已验收产物](../teacraft-kiln-local2/README.md) 一致，包含已完成的采叶与窑炉修复。其 27 项原生测试及三次真实客户端启动是该记录的验收，不冒充本轮重跑。其余八个 JAR 版本及字节保持原交付，未加入独立物流试玩模组。详细文件清单见 [artifact.json](artifact.json)。

保留许可、Windows 双击入口、模组备份及失败回滚、官方 Complementary 获取和六矿石适配。光影源码／ZIP 不随包再分发。新包只有十个生产模组，没有诊断探针、世界、缓存或凭据。SHA256SUMS、全部 JAR CRC 与 ZIP CRC 已核对。

最终 ZIP 解压后，通过其 `安装整合包.cmd` 所调用的 PowerShell 脚本安装到第二个空目录，再执行重复安装及旧 r2 升级；检查十个 JAR、光影选择、矿石 ID、旧模组备份和世界哨兵不变。结果见 [installer-checks.json](installer-checks.json)。输出生产 JAR 与实际启动的干净候选逐字节一致。PowerShell 运行在 macOS，Windows 双击／目录选择与显卡仍未实机验收。

当前清单已更新，旧 r2 清单归档为 `pack/history/mods-full-local23-r2.lock.json`，旧 ZIP 不变。局域网 [下载首页](http://192.168.1.5:8778/) 已把 local24 完整包置顶；沿用既有绑定服务，不操作其他 session 的进程。全部首页链接 HTTP 200，并从实际 LAN 地址完整下载核对 52,530,683 字节及 SHA-256，见 [lan-download.json](lan-download.json)。未执行 Windows 对端下载。

最终诊断探针已从实例移除，验收 JVM 已退出。正式包、最后一次干净安装结果和关键证据保留。中间运行文件只在 `.local/wireless-local24/`，没有改变玩家存档或共享缓存。
