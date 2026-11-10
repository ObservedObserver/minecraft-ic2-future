# 夜视仪致盲与暮色光影昼夜判定

2026-11-10，继续核查用户反馈。ICR 按本仓库 IC2 Refactored 理解。结论来自当前源码、NeoForge 26.3.0.83 随构建生成的 Minecraft 源码及 Iris 1.11.7 实际 JAR；没有执行新的客户端复现或修改生产代码。

## 夜视仪没有查询白天或夜晚

`mods/ic2/src/main/java/ic2/core/item/armor/ItemArmorNanoSuit.java:48`：开启并成功消耗 1 EU 后，读取玩家位置所在方块的 `getMaxLocalRawBrightness`，交给 `affectPlayer`。

- 大于 8：移除夜视，施加 100 tick 致盲。
- 小于等于 8：移除致盲，施加 300 tick 夜视。
- 独立夜视仪 `ItemArmorNightVisionGoggles.java:106` 和纳米头盔都使用此逻辑。

变量虽然叫 `skylight`，实际不只是天空光，也包含方块光。代码没有调用时间、isDay、isBrightOutside、Iris 或光影亮度。

锁定 Minecraft 源码来自 `mods/twilightforest/build/moddev/artifacts/minecraft-patched-26.3.0.83-sources.jar`：

| 入口 | 当前实现 |
| --- | --- |
| `LevelReader.java:150` | 单参数查询自动传入当前 `getSkyDarken()` |
| `Level.java:708` | `skyDarken = (int)(15 - SKY_LIGHT_LEVEL)` |
| `LevelLightEngine.java:146` | 返回 `max(方块光, 原始天空光 - skyDarken)` |

暮色维度设 `SKY_LIGHT_LEVEL=9`。晴天、露天原始天空光为 15 时，扣减为 6，得到 9，恰好超过 IC2 阈值 8。因此不需要时间流逝或错误昼夜判断，也能稳定解释露天致盲、走进阴影恢复。火把等光源也可能让方块光超过阈值。天气会修饰天空亮度，不能说所有天气露天恒为 9。具体现场仍需记录脚下光照及其他效果来源。

已有 `ArmorGameTests.nightVisionGogglesRunFromEquippedHelmetSlot` 只断言装备 tick 扣电，没有覆盖暮色光照边界，不能引用其通过作为暮色兼容证据。

## 暮色时钟与昼夜是不同的输入

暮色声明 `has_fixed_time=true`，默认时钟为 `twilightforest:twilight_forest`。世界时钟对象本身为空定义，`ServerClockInstance` 默认 rate=1、未暂停，正常规则下由服务器时钟管理器推进。这说明有计时，不代表天空会昼夜循环。

环境系统只安装该维度指定的时间线。`tags/timeline/in_twilight.json` 仅含 `twilightforest:twilight`，其时间线只有单帧天空色及雾色乘法，没有太阳角、月亮角或天空光昼夜曲线。原生 `Level.isBrightOutside()` 和 `isDarkOutside()` 都要求 `!hasFixedTime()`，所以在此维度都返回 false，不能简单视为原生白天或原生夜晚。

## 当前光影没有把暮色当恒夜

此处限定本地原版 Reimagined r5.9.3 + Iris 1.11.7 + 当前暮色默认资源，无额外数据包/模组覆盖。用户实际 Unbound 或其他版本待确认。

1. 光影仍选 `world0` 主世界路径。
2. Minecraft `EnvironmentAttributes.java:74` 定义 `SUN_ANGLE` 默认值为 0 度。当前暮色资源与代码未设置此属性，指定时间线也不带太阳角变化。
3. Iris `CelestialUniforms.getSunAngle(true)` 读取此角度，加 90 度；输出 uniform 时再除以 360。因此默认 `sunAngle=0.25`，Iris 内部 `isDay()` 为 true。
4. Reimagined `common.glsl:718` 在实时阴影开启时从此角度换算 `timeAngle`，代入得到约 0.25，`noonFactor` 约为 1，是固定的正午分支。`commonFunctions.glsl` 据此构造太阳方向，地形着色再用太阳高度混合昼夜颜色。
5. 实时阴影关闭，即 `SHADOW_QUALITY=-1`，光影改用 `worldTime/24000`。Iris 对固定时间维度在 `WorldTimeUniforms.getWorldDayTime()` 中返回 0，此时光影使用固定 timeAngle=0 的清晨附近分支，也不是恒夜。不同设置路径并不一致。

以上是代码默认路径推导，不是用户现场 uniform 采样。前轮记录中“太阳角尚未确认”的部分由本次默认值和换算核查补充。现场是否有其他覆盖仍须实测。

因此会出现看似矛盾的组合：主世界白天式直射光 + 暮色暗天空生成的弱环境光 + 树冠遮挡。空地明、树下黑，并不要求存在正常昼夜循环。官方 [Iris world uniforms 文档](https://shaders.properties/current/reference/uniforms/world/)说明时间与太阳角是分别传入的参数；本轮具体行为以锁定 JAR 为准。

## 修复方向

夜视仪应修 IC2 的强光判定，光影应修客户端环境兼容，两者分别验证。

对于暮色，可考虑在夜视仪判定中豁免其天然暮光，单独保留人工强光过曝规则；或者由用户选择暮色全面免过曝。这属于明确的兼容/玩法选择，不能把所有固定时间维度都无条件豁免，不能擅自把全球阈值从 8 调到 9。不要为了头盔去降低世界实际光照，那会影响刷怪等玩法。现有夜视逻辑还会无差别移除致盲，后续实现须审视效果来源，避免新增对暮色进度惩罚的清除。

光影侧优先让暮色提供明确、稳定的黄昏太阳/月亮角，或在可选客户端兼容层统一送给 Iris 的时间、太阳/月亮角与阴影方向，再处理环境光可见度。只把 worldTime 改为 18000 不够，启用实时阴影时主路径看的是 sunAngle；直接强制午夜还可能使画面更暗。维度视觉属性或客户端适配均可保留官方光影 ZIP，但需要比较原版天空、光影天空、阴影、雾与重载。

待验收：晴天露天/树下/洞穴/火把旁夜视，主世界昼夜、暮色跨维度往返，独立夜视仪与纳米头盔、致盲来源与电量；光影开/关实时阴影下的实际 sunAngle/worldTime/skyColor，以及长时间停留不发生意外切换。没有把本轮分析记作已修复。
