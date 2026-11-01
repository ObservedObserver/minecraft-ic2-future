# 无线输电线圈 art-v2 验证

2026-10-31。用户认为上一版线圈的材质、设计与长短粗细比例仍未还原概念图，本轮修改实际导出模型与贴图，并调整预览视角。

## 对照与修改

原模型机座顶面高 6/16 格，内核高 9.15/16 格，绕组宽 8.2/16 格。当前机座顶面为 4.9/16 格，内核高 10.18/16 格，绕组宽 7.9/16 格。每道绕组由 1.5/16 增厚至 1.8/16 格，包含上下收边，三道绕组间保留 0.55/16 格的深色结构。顶盖宽 9.7/16 格，比绕组更宽。

绕组正面使用独立条带 UV，顶部使用另一片色块区域；薄收边只取亮边或暗边，避免把整张正面纹理压成细线。铜色提高饱和度，减少碎斑及连续横纹，保留较大的反光色块。铜芯采用米白绝缘件，金芯和复合芯采用黑色端部；复合芯红水晶改为竖向，兰波顿采用淡青绝缘件和相邻两面的竖向蓝水晶。移开立柱，减少对绕组的遮挡。

网页改为较低俯角的正交视角，增大单台显示，并加入可展开的原概念图。这里的比例来自对概念图的视觉判断，不宣称是概念图的精确三视图还原。网页光照、环境阴影与游戏渲染仍有差别。

![本轮四级预览](overview.png)

[铜芯放大图](copper-detail.png) · [游戏实拍](in-game.png) · [上一轮截图](../wireless-power-art-v1/overview.png) · [原概念图](../../design/wireless-power-art/v1/concept-board.png)

## 验证

执行 `python3 tools/wireless_power_assets.py build`、`python3 tools/wireless_power_assets.py check`、`node --check docs/design/wireless-power-art/preview/viewer.js`、`./dev check` 与 `git diff --check`，均通过。共 21 个模型、31 张贴图、4 张动画贴图、80 个状态组合、9060 个面，全部几何位于单格范围内。网页数据与资源文件逐项一致。工作区检查解析 10673 个 JSON，并核对 8 个锁定模组。

浏览器检查四级总览、铜芯放大、兰波顿拆装；捕获的 warning/error 记录为空。实际使用 Minecraft 26.3 原版隔离客户端加载最终资源包，重启既有展示世界检查四级发送工作、接收停机与独立内核的物品展示实体。资源包复制到该实例已启用的旧文件名 `wireless-power-art-v1.zip`，内容是 v2，按哈希核对。没有改变生产 IC2 注册或发布包。

最终构建包为 `mods/ic2/build/wireless-power-art-v2.zip`，SHA-256：

```text
9d686a3246d27f54d8af7d29ac90f247a88738c620d44c018e4dbdf53fd50f82
```

[静态结果](static-check.json)和[运行摘要](runtime-check.json)记录资源数量与实际加载副本哈希。[日志摘录](client-log-excerpt.txt)保留加载、版本及退出记录。完整运行日志仍在 `.local/wireless-power-art/logs/`。离线环境会出现账号属性和 Realms 认证错误，渲染器有既存着色器及后处理警告；本次没有发现无线输电资源的模型或贴图加载错误。

本轮没有执行 Gradle 构建或 GameTests。验收范围是美术资源与原版物品展示，未验证机器方块放置、碰撞、NeoForge 注册、容器、EU 传输或完整整合包。客户端验证结束后正常保存并退出。
