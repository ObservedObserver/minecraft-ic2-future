# IC2 矿石登记发光夜景预览

2026-11-03，基线 `b1a2a604`，起始工作区干净。用户授权先测试最简单的登记方案，要求开启光影并调到晚上后展示效果。本轮不修改 IC2 源码、JAR、游戏逻辑光照或交付包，不制作 labPBR 发光贴图。

采用既有 Iris local6 客户端验证的十模组 JAR、Minecraft 26.3、NeoForge 26.3.0.83、Java 25、本机 macOS。隔离目录 `.local/iris-audit/ore-preview`。使用临时 [原生客户端探针](OrePreviewProbe.java) 创建新世界、执行建墙和时间命令、固定摄像机、切换光影并截图。保持此前开发运行时的 `neoforge.disableBlaze3DValidation=true` 设置；这是自动探针验收，不冒充人工键鼠操作。

## 唯一适配变更

将 IC2 六个注册矿石 ID 加入 Complementary Reimagined r5.9.3 的 `block.10024`。补丁见 [ore-ids.patch](ore-ids.patch)。逐文件核对两个光影目录，仅 `shaders/block.properties` 有差异，没有修改 GLSL、贴图或发光强度公式。两个配置都采用 IntegratedPBR+、Enable Glowing Ores=ON、Ore Glow Strength=1.00，即 `RP_MODE=1`、`GLOWING_ORE_MASTER=2`、`GLOWING_ORE_MULT=1.00`。

## 实际对照

| 项目 | 核对结果 |
| --- | --- |
| 时间 | 两图均为 18000，已执行 midnight 并关闭时间推进 |
| 光影状态 | 两图均 active=true、fallback=false、stored error 为空，见 [登记前](before.txt)／[登记后](after.txt) |
| 摄像机 | 同一世界、位置 11.5 / 103 / 20.5，yaw=180、pitch=0、FOV=70 |
| 展示顺序 | 左至右：IC2 铅、锡、铀，原版铁、红石、石头；上排普通版、下排深板岩版 |
| 画面结果 | 登记前 IC2 矿石暗；登记后六种矿粒明显发亮，铅／锡白亮、铀绿色；石头对照仍较暗，原版矿石效果保留 |

[登记前截图](before.jpg) · [登记后截图](after.jpg)。均为实际客户端渲染，仅缩放与 JPEG 压缩用于文档展示，没有提亮、调色或生成效果。原 PNG 和运行日志保留于上述忽略目录。

第一轮对照曾沿用上次运行保存的光影选择，不能作为登记前证据；最终探针明确先切回未修改的原光影，重新创建 `IC2OrePreview3` 完成两图对照，以上状态与截图均来自最终这一轮。

结论：这组贴图和本版光影下，简单登记方案已达到矿粒夜间可见的目标，可以优先采用。只验证了固定视角的六种矿石方块，没有宣称手持／掉落物、全部材质包、Windows 或所有距离均已验证。不增加真实方块光照，也未修改已交付 LAN ZIP。改动仅在隔离本机光影副本，未重新分发第三方光影包；本轮保留自己的 ID 补丁供后续接入使用。
