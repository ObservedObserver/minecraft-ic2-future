# 物流 local2：真实按键验收与试玩更新

2026-11-01，源码基线 `647096fe`。本轮按用户要求实际测试上坡、下坡、转弯、Shift＋滚轮，并更新本地试玩服。环境为 macOS / Minecraft 26.3 / NeoForge 26.3.0.83；专服使用 JDK 25.0.5，客户端使用 Mojang 已有 Microsoft JRE 25.0.1。

## 结果与修复

旧版 `LogisticsClient.scroll` 读取 `LocalPlayer.isShiftKeyDown()`。该值来自每 tick 采样的玩家输入，按下 Shift 后立即滚动时仍可能为 false，事件漏到原版快捷栏处理。使用同一原生输入脚本，旧版连续 6 次切走快捷栏，修复版连续 6 次高度 +1 且选中槽不变；最终客户端与最终服务器组合再次通过 6 次。旧版见证客户端只增加一条滚轮入口诊断日志，没有改变判断或运输逻辑。

local2 改读即时 `options.keyShift.isDown()`；方向采用与原版一致的累计滚动轴，纵向非零时优先，否则取横向反号，每次有效回调调整一格。服务端继续限制单步 ±1 和高度 ±16，并新增相对准星目标的高度提示。首批横向 CGEvent 在本机被系统／游戏输入层归一为纵向，不能把它说成在多种硬件上验证了独立横轴。

| 实际验收 | 结果 | 证据 |
| --- | --- | --- |
| 快速 Shift＋滚轮旧版见证 | 6/6 误切快捷栏；日志 shift=false | [旧版重复见证](fast-scroll-old-repeat.json) |
| 同脚本修复版、最终组合 | 各 6/6 高度 +1、槽位不变 | [候选版](fast-scroll-fixed.json)、[最终组合](fast-scroll-final.json) |
| 普通滚轮 | 不按 Shift 时正常切快捷栏 | [结果](plain-wheel-final.json) |
| 扳手上坡→下坡→平面、普通旋转 | 真实 Shift＋右键、右键通过 | [最终状态](wrench-final.json) |
| 两次点击连续铺设、上升三格 | 中速带 3 段上坡和 2 段平带，逐格方向／形状正确 | [起点和高度](up-preview.json)、[铺设结果](up-placement.json) |
| 高处起点、调低三格、确认下降 | 中速带 3 段下坡和 2 段平带，起点保留 | [起点和高度](down-preview.json)、[铺设结果](down-placement.json) |
| 两点 L 形转弯 | 8 格路线，东转南的拐角正确 | [逐格状态](turn-placement-final.json) |
| 上坡、下坡、转角运输 | 每条投 1 煤，源清空、末端收到，各条总计仍为 1 | [运输](transport-final.json)、[全部格库存](conservation-final.json) |
| 保存、更新并重新连接试玩 | 使用同一世界；LogiVerifier 背包和位置更新前后相同 | [更新记录](play-update.json) |

另实际滚动 20 次，服务器高度停在 +16。此项仅核对上限，不据此宣称本轮重测了下限。高度提示已加入服务端和中英资源；短暂提示未取得清晰自动触发截图，不将原版动作栏显示对照当作该提示的端到端证据。

![最终真实线路](routes-final.png)

上坡在后侧，下降在前侧，右侧是 L 形转角；三条末端均有本次投入的煤炭。该场景位于测试专用 98–118 区域，未覆盖玩家原场景。

## 输入与证据来源

CUA 的普通右键和 F2 截图可用，但单独保持 Shift 的接口有限，滚轮接口曾返回 `noWindowsAvailable`。用户明确允许仅向隔离测试客户端使用 macOS 原生按键事件。随后使用 CGEvent 的 Shift flagsChanged、右键及滚轮，走 SDL、Minecraft、NeoForge、客户端网络包和专服实际处理链；没有用 RCON 修改高度或直接调用模组方法冒充按键。

RCON 只准备专用测试角色 LogiKeys、平台、初始测试方块、朝向与手持工具，以及读取最终 NBT／方块状态。运输投料采用 RCON 放入 1 个煤炭，后续由生产 tick 自然运输。截图来自 CUA 观察及游戏 F2。旧版 [转角点击](turn-input.json)、[平面铺设](flat-placement.json) 和截图也保留，用于区分早期测试与最终 local2 验收。

早期固定准星连续切下坡→平面没有命中：蹲下后视线会穿过薄坡道下方。重新瞄准侧边即通过，[早期记录](slope-cycle-old.json) 和 [重瞄结果](slope-flat.json) 保留；没有将它误记为切坡状态机故障。README 已补操作提示。

隔离客户端通过本地 JLI 启动器保持 `local.codex.logistics.inputtest` 应用身份。复现辅助源码为 [事件模板采集](capture-click.c) 与 [原生输入](native-input.swift)：先用 CUA 向该测试窗口右键一次，采集仅此进程的鼠标事件路由；每次重启窗口都须重新采集。模板只用于窗口路由，测试动作仍是系统输入。原始事件模板、诊断 JAR、完整启动 classpath 和运行目录不进入产物。

```sh
clang capture-click.c -framework ApplicationServices -o /tmp/logistics-capture
swiftc native-input.swift -o /tmp/logistics-input
# PID 必须属于隔离的 Logistics Input Test.app
/tmp/logistics-capture "$TEST_PID" /tmp/right-event.bin
# 采集期间通过 CUA 向测试窗口右键一次
LOGI_EVENT_TEMPLATE=/tmp/right-event.bin LOGI_SHIFT_DELAY_US=0 \
  /tmp/logistics-input "$TEST_PID" scroll 1
```

旧版临时探针只有滚轮入口 `System.err.println`。最终 JAR 已检查不含 `LOGI_INPUT`，测试客户端也已换为最终 JAR；构建目录内的临时 local1 探针 JAR 已删除，当前仅保留最终 local2 JAR，避免误取探针。

## 构建与交付

实际运行：

- `./dev build logistics`：完整构建成功。
- `./dev gametest logistics`：22 项 `logistics:*` 全部通过，已核对本轮 [XML](gametest.xml)，不是原版 always_pass。
- `./dev check`：通过，解析 10864 个 JSON，8 模组发布锁未变。
- `python3 tools/logistics_assets.py build` 与 `check --report docs/verification/logistics-input-local2/static-check.json`：通过；[本轮资源报告](static-check.json)。检查脚本不再默认覆盖 local1 历史报告。
- `git diff --check`：通过。

最终 `logistics-neoforge-26.3.0-local.2.jar` 为 156244 字节，SHA-256：

```text
ca21f78a2188c7e7720e75dc8fec4e102906792203fede9687ac1e5490a7a9c1
```

见 [产物信息](artifact.json) 和 [三处运行副本哈希](deployed-hashes.json)。最终包另存 `.local/releases/logistics-neoforge-26.3.0-local.2.jar`。

试玩服继续运行于 `127.0.0.1:25596`，世界 `/tmp/logistics-local1-verify/server/world`。用户试玩客户端已更新并重新连接，运行信息在 `/tmp/logistics-local1-verify/play-processes.json`。专用 LogiKeys 验收客户端收尾后关闭。没有公网发布、修改 IC2／暮色或八模组锁文件。

本轮只验证 macOS 单物流模组的这套输入和线路；不扩大为完整整合包、所有 IC2 机器、其他平台、长时间多人或性能验收。
