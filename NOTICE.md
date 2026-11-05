# 来源与许可

本仓库把两个已有模组的迁移源码放在同一个 Git 仓库中维护，不改变原作者署名或原许可。

- IC2 Refactored：`mods/ic2/LICENSE`，GNU AGPL v3；来源与基线提交见 `docs/provenance/upstream.json`。
- The Twilight Forest：`mods/twilightforest/LICENSE`，GNU LGPL 2.1；资源另见 `mods/twilightforest/ASSET_LICENSE`。
- 独立验证工程和迁移脚本随对应模组的维护工作归档；引用的原模组代码继续遵守其原许可。
- Tea Craft 茶工艺：`mods/teacraft/LICENSE`，原作者 bilibili 黑山大叔的自定义非商业许可；本地修改自 [heiheids/tea-craft](https://github.com/heiheids/tea-craft)，基线与文件哈希见 `docs/provenance/teacraft.json`，不代表原作者背书。
- 打包模组：`mods/packaging` 为本仓库原创的独立模组与程序生成贴图，目前标记为 All Rights Reserved；不改变其他模组的许可。Gradle wrapper 保留其原有声明。
- JEI、Xaero、IPN 等未作为本仓库源码引入；已交付版本及来源记录在 `pack/mods.lock.json`。它们的 JAR、许可和安装说明仍保留在原交付整合包内。

仓库没有统一覆盖所有内容的根 LICENSE。构建工具、依赖和第三方模组不因记录于此而变更许可。
