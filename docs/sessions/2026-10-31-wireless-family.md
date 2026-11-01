# 无线输电四款美术扩展

- 基线：`06285b01`，`fix(ic2): slope copper winding tops and expose more magnetic core`。
- 用户确认 art-v11 铜款定稿，授权总结风格并扩展另外三款。
- 负责范围：`tools/wireless_power_assets.py`、`mods/ic2/art/wireless-power`、无线输电预览与 art-v12 证据、风格文档；同步 AGENTS 无线输电段与 changes 新记录。
- 同一 checkout 已存在作物扩展修改，尤其 `gradle.properties`、crop/ref/game-test 源码与生产资源；不触碰、不暂存，不运行 Gradle。
- 完成：四款共用结构、三套绕组材质、红/蓝水晶识别件、四款总览、逐款概念对照。铜款和空机座 25 文件字节不变。
- 验证及资源包哈希：[art-v12 报告](../verification/wireless-power-art-v12-family/README.md)。
- 状态：铜款定稿，另外三款完成扩展待评议；游戏显示和输电功能尚未验收/实现。
- Dev Server 沿用已有 `127.0.0.1:8767`，未启动或停止其他进程。浏览器检查临时页在交付时关闭，用户页刷新为四款总览。
