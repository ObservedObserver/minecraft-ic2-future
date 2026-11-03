# 核反应堆压力容器遮雨核查

2026-11-03，用户询问下雨时站在 IC2“核反应堆压力容器”下方仍能看到雨，属于 bug 还是特性。按中文资源中对应的 `ic2:reactor_vessel` 核查。基线为 `main` 上的 `15dd7716`，开始时工作区干净，源码版本 `26.3.0-local.22`。本轮只调查，没有修复、提高版本、替换玩家 JAR 或改动存档。

## 结论与根因

这是 26.3 高度图标签适配遗漏，不能解释为压力容器故意漏雨。压力容器注册为普通完整 `Block`，模型继承 `block/cube_all`，没有特殊透雨逻辑。

当前锁定 Minecraft 26.3 / NeoForge 26.3.0.83 中，`Heightmap.Types.MOTION_BLOCKING` 使用 `minecraft:blocks_motion_in_heightmap` 标签或非空流体判断高度，不再仅凭实心碰撞形状识别方块。原版 `WeatherEffectRenderer` 用此高度作为雨雪列的下限。IC2 的压力容器及访问、流体、红石接口均未进入该标签，原生测试中屋顶被高度图忽略。

实际淋雨另有天空光检查。`Level.precipitationAt` 先检查 `canSeeSky`，再检查高度图；`canSeeSky` 使用天空光亮度。测试中的不透明完整屋顶仍挡住天空光，因此 `isRainingAt` 为 `false`。不能把雨线穿模直接等同于角色被判定淋雨。

源码定位：

- [方块注册](../../../mods/ic2/src/main/java/ic2/core/ref/Ic2Blocks.java)，`REACTOR_VESSEL` 及三个接口。
- [模型](../../../mods/ic2/src/main/resources/assets/ic2/models/block/generator/reactor/reactor_vessel.json)和[方块状态](../../../mods/ic2/src/main/resources/assets/ic2/blockstates/reactor_vessel.json)。
- 锁定依赖的源码归档 `mods/ic2/build/moddev/artifacts/minecraft-patched-26.3.0.83-sources.jar` 内，`Heightmap.java:150`、`WeatherEffectRenderer.java:83`、`Level.java:938`、`BlockAndLightGetter.java:17`。
- 上游快照 `upstream-baselines` 中的压力容器也是普通完整方块；本地没有新增透雨设计。

## 本轮原生对照

临时接入[探针](RainHeightmapAudit.java)到现有 `Ic2GameTests` 注册列表，按真实世界放置路径依次搭建 3×3 屋顶，比较空气、石头与四种 IC2 壳体。屋顶 Y=31，采样 Y=29，每次放置后等待 20 tick。测试区域明确改为平原并开启降雨，空气对照必须实际收到雨。屋顶设在测试模板上方，避免模板顶部干扰。

| 屋顶 | 高度图高度 | 命中遮雨高度图标签 | 可见天空 | 实际淋雨判定 |
| --- | --- | --- | --- | --- |
| 空气 | 13 | 否 | 是 | 是 |
| 石头 | 32 | 是 | 否 | 否 |
| 压力容器 | 13 | 否 | 否 | 否 |
| 访问接口 | 13 | 否 | 否 | 否 |
| 流体接口 | 13 | 否 | 否 | 否 |
| 红石接口 | 13 | 否 | 否 | 否 |

四种 IC2 方块与石头的 `solidRender` 均为 `true`。原始行见[观测结果](observations.txt)，[XML](gametest.xml)包含 1 项 `ic2:rainheightmapaudit.compareroofheightmapandrain`，0 失败。这项通过表示成功复现缺失标签及其判定差异，不代表问题已修复。

设置现有仓库本地 JDK 25 的 `JAVA_HOME` 后执行：

```sh
./dev gametest ic2 -- '-Pic2TestFilter=ic2:rainheightmapaudit.*' '-Pic2TestReport=build/reports/reactor-rain-audit.xml' --offline
./dev gradle ic2 compileJava --offline
git diff --check
```

第一条在临时接入探针后运行；第二条在移除探针及其注册后运行，清除临时编译类。首次探针编译使用旧版天气方法位置失败，改为当前 `MinecraftServer.setWeatherParameters`；首次场景受模板上方方块影响，抬高后又因测试群系不下雨而未通过空气对照，最终明确设置平原才得到上述有效结果。失败日志与完整最终日志保留于忽略目录 `.local/reactor-vessel-rain-audit`。

未重新构建生产 JAR。核查了现有 local21、local22 JAR，均没有高度图标签资源；现有 local22 SHA-256 仍为：

```text
a20bc6e69f04d05b34b7d90faf69047be16bbe784352fdaa1ac95458e6796cc4
```

## 验证边界与后续方向

本轮实际运行原生服务器对照，并沿锁定客户端渲染源码核查；没有启动客户端拍摄雨线，也没有测试 Iris 或 Complementary 的具体画面。用户正在使用的 JAR 哈希尚未取得，不能把本地版本核查写成已核对用户安装文件。机械淋雨结论限上述屋顶中心采样，不泛化到屋檐边缘或任意模组方块。

后续修复应补齐应当遮雨的方块标签，并验证普通渲染及当前光影；不能用全局关闭雨雪渲染掩盖遗漏，也不能把电缆、植物等所有 IC2 方块一律当作完整屋顶。本轮未实施此修复。
