# 茶工艺 Tea Craft 本地维护版

本工程修改自 [heiheids/tea-craft](https://github.com/heiheids/tea-craft) 的 `cc4bc481463ebf3a497dfdec388a810e3e473605`，只引入其 `tea-craft-neoforge-26.3` 分支目录。原作者为 [bilibili 黑山大叔](https://space.bilibili.com/19428259)，原自定义非商业许可见 [LICENSE](LICENSE)。这是本整合包的本地衍生维护版，不代表原作者发布或背书。导入文件哈希见 [来源记录](../../docs/provenance/teacraft.json)。

当前版本 `1.4.19-local.1`，目标 Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25。修复成熟茶树空手右键无法采叶：非剪刀的 `useItemOn` 返回 `TRY_WITH_EMPTY_HAND`，使原版继续进入采叶方法。剪刀成熟分枝与未成熟拒绝逻辑保持原样；不改采叶数量、产地、成熟时间、配方、注册 ID 或存档字段。

设置 JDK 25 的 `JAVA_HOME` 后，在仓库根目录执行：

```sh
./dev build teacraft
./dev gametest teacraft
./dev client teacraft
```

产物为 `build/libs/tea-craft-neoforge-26.3-1.4.19-local.1.jar`。放入实例时移除旧 TeaCraft JAR，一个实例只留一个版本。保留其他模组与玩家存档。

交互回归放在独立 `src/gameTest`，通过真实 `ServerPlayerGameMode.useItemOn` 检查采叶、分枝、耐久、产地、背包满、重复点击、未成熟状态及重新计时。它们不会进入生产 JAR。测试 XML 为 `build/reports/gametest.xml`；统一入口检查 `teacraft:*` 测试及失败情况。

持续贡献给作者时，使用 [上游贡献流程](../../docs/upstream/teacraft/README.md) 中的独立 Git 仓库和逐问题工作树；当前目录继续用于整合包组合维护。
