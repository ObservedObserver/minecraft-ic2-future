# 无线光束与显示稳定，IC2 local22

2026-11-03，基线 `05a30ca7`，开始时 `main` 工作区干净。用户授权两秒活动保持、无传输后平滑变暗，机座灯与界面同步稳定，四级内核配色，并验证当前光影。没有修改实际输电机制。

## 实现与产物

- 每个上／下游端口独立维护非持久化活动计时。成功传输后保持 40 tick；光束再用 10 tick smoothstep 降为待机暗线。工作灯和界面“供电中”保持 40 tick，不再由瞬时 full/transmitting 反复切换。
- 原始状态、瞬时 EU 数值、缓存、损耗、电网接口与快照结算保留。`transfer(Map<...>)` 与基线源码逐字一致，见 [检查汇总](checks.json)。显示计时不参与输电判定，也不写入 NBT。
- 可用链路显示待机暗线，活动时显示沿发送方向移动的亮点。铜橙 `#ff8a45`、金黄 `#ffd45a`、复合红 `#ff4658`、兰波顿蓝 `#58bfff`。停机、断链、离线等使相应链路消失；中继每条边独立观察。
- 服务端结算后发送附近边的快照，常规每 5 tick 刷新，拓扑变化立即发送。客户端按相机 128 格范围裁剪，不依赖端点在客户端同时加载，不加载沿途区块；每玩家最近 1024 条上限，20 tick 无刷新不保留旧光束。新增通道是可选通道，旧客户端不接收新光束包。
- 使用原生 emissive/OIT 几何提交与深度测试，不改第三方光影。光束纹理可由 `tools/wireless_beam_assets.py` 重建；原 art-v12 模型、铜款、空机座均未改。

完整源码构建 JAR 为 `.local/releases/ic2-neoforge-26.3.0-local.22.jar`，SHA-256：

```text
a20bc6e69f04d05b34b7d90faf69047be16bbe784352fdaa1ac95458e6796cc4
```

构建目录、隔离客户端和本地交付副本字节一致。生产 JAR 不包含 `BeamClientProbe`。没有替换玩家实例、修改旧世界、重打整合包、修改 `pack/mods.lock.json`、托管或推送。

## 本轮自动检查

使用现有 JDK 25，设置 `JAVA_HOME` 后执行，复用仓库 `.cache/gradle`，构建前空闲约 31 GiB。

| 命令 | 本次结果 |
| --- | --- |
| `./dev build ic2 -- --offline` | 完整 assemble 成功 |
| `./dev test ic2 -- --offline` | 12 项 JUnit，0 失败；其中 4 项新增显示时序回归 |
| `./dev gametest ic2 -- '-Pic2TestFilter=ic2:wireless*' --offline` | [34 项无线原生测试](gametest-wireless.xml)，0 失败 |
| `./dev gametest ic2 -- --offline` | [634 项 IC2 原生测试](gametest-full.xml)，0 失败；检查实际 XML 命名空间 |
| `./dev check` | 11048 个 JSON，10 个历史交付模组清单核对通过 |
| `python3 tools/wireless_power_assets.py check` | 21 模型、56 贴图，生产资源与原定稿一致 |
| `python3 tools/wireless_beam_assets.py check` | 新光束纹理与生成源一致 |
| `git diff --check` | 通过 |

新增原生回归覆盖满电与传输逐 tick 交替时两端工作灯和界面稳定、能量守恒、40 tick 到期、停机和解绑即时清除，以及 NBT 重载保留缓存和配对但不恢复旧活动状态。初次测试源码使用了旧版 `getBlockEntity` 重载，编译失败后改用当前 API；上述报告来自修正后的实际运行。没有运行旧 JAR 见证，未声称旧版通过这些新用例。

## 实际客户端与光影

隔离目录 `.local/wireless-beams/client`，Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25，macOS Apple M4 Max。除 IC2 升为最终 local22 外，其余九个生产 JAR 与当前锁定光影包一致，哈希见 [checks.json](checks.json)。使用 Iris 1.11.7、Sodium 0.9.3-beta.1，以及此前已验收的 Complementary Reimagined r5.9.3 矿石登记副本。保留此前开发运行时 `neoforge.disableBlaze3DValidation=true` 设置。

[临时探针源码](BeamClientProbe.java) 创建四对 12 格链路，原生集成服务器照常处理 EU。创意发电机提供上游电力，探针通过接收端现有 `drawEnergy(8)` 接口每两 tick 模拟一次负载，制造真实结算中的 full/transmitting 交替。它没有替换生产输电逻辑。界面通过客户端交互控制器打开，并读取真实菜单同步字段。测试属于自动客户端探针验收，不冒充人工键鼠游玩。

| 场景 | 本次结果与证据 |
| --- | --- |
| 光影开启，四款活动光束 | [白天](shader-day-active.jpg)、[午夜](shader-night-final.jpg)；Iris active=true、fallback=false、error 为空，见 [状态](shader-night-final.txt) |
| 不再消耗电量 | [待机暗线](shader-night-idle.jpg)，服务器 full、active=false、缓存仍为 8192，见 [节点记录](shader-night-idle-server.txt) |
| 石墙遮挡 | [墙体截图](shader-wall.jpg)，后方光束被遮挡；服务端仍在正常传输 |
| GUI 状态与真实瞬时状态 | [供电界面](menu-active.jpg)、[记录](menu-active.txt)中 menu=supplying、port=supplying、raw=full；停止负载后为 [待机界面](menu-idle.jpg) |
| 关闭设备 | [状态](disabled-server.txt)为 disabled、active=false、beam=null |
| 同一世界保存、关闭进程并重启 | [保存前](before-save-server.txt)与[重启后](after-restart-ready-server.txt)逐字相同，8 台缓存、配对和待机状态一致；原生关服保存完成 |
| 关闭光影，普通透明路径 | [画面](vanilla-classic.jpg)、[状态](vanilla-classic.txt)正常 |
| 关闭光影，OIT 开启 | [画面](vanilla-oit.jpg)、[状态](vanilla-oit.txt)正常 |

连续记录 [200 个服务端样本](server-trace.csv)和[220 个客户端样本](client-trace.csv)。稳定活动窗口中，服务端 raw 状态有 58 次 transmitting、57 次 full，但工作灯熄灭样本为 0；客户端活动窗口中亮度下降样本为 0，界面离开 supplying 的样本为 0。停止负载后的强度从 1 经中间值单调降到 0，见 [断言汇总](client-checks.json)。强度 0 表示活动增亮结束，连接暗线仍在。CSV 按 tick 采样，实际渲染还使用帧间插值。服务端 Post 事件读到的 gameTime 已相对结算推进，精确 40 tick 边界由原生回归和 JUnit 验证。

首次重启停在原版实验性世界备份提示，随后探针仅为本次自建测试世界选择继续，未修改存档来跳过校验。启动日志还包含历史 `OnlyIn`、离线身份的 Realms/用户属性请求失败、第三方版本检查网络提示；未将这些称作完全无错误的日志。没有新光束渲染或网络异常。

截图均来自实际客户端。归档 JPEG 仅缩放和压缩；[简洁预览](preview.jpg)仅裁去无关画面，未提亮、调色或生成效果。原 PNG 和大日志保留于忽略目录。验收后客户端已停止，临时探针 JAR 已移出实例。

## 边界

Windows、其他显卡或光影包、超远距离中段视角、1024 条链路压力、多客户端专服画面和崩溃原子写盘未实测。本次独立 GameTest 服务器通过不代表完整整合包独立专服已可用。光束是显示功能，不解决此前记录的完整包专服问题，也没有增加真实方块照明。
