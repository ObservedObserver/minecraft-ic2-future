# 茶工艺 Tea Craft 本地维护版

本工程修改自 [heiheids/tea-craft](https://github.com/heiheids/tea-craft) 的 `cc4bc481463ebf3a497dfdec388a810e3e473605`，只引入其 `tea-craft-neoforge-26.3` 分支目录。原作者为 [bilibili 黑山大叔](https://space.bilibili.com/19428259)，原自定义非商业许可见 [LICENSE](LICENSE)。这是本整合包的本地衍生维护版，不代表原作者发布或背书。导入文件哈希见 [来源记录](../../docs/provenance/teacraft.json)。

当前版本 `1.4.19-local.3`，目标 Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25。保留成熟茶树空手采叶修复、原剪刀分枝规则和 local2 的窑炉服务端批量点火与权威倒计时修复。local3 为全部 13 个合成配方补齐原版配方书发现条件，取得任一种相关原料即可解锁，见[验证](../../docs/verification/recipe-discovery-local26/README.md)。采叶数量、产地、成熟时间、配方、注册 ID、存档字段以及窑炉每批 8 煤／24000 tick 的规则保持。

炉内先放煤或上一炉有余煤时，通过拉坯机放齐所需坯料，再打开窑炉点击“开始烧制”，最多六件同时开始。先放坯料再加足燃料仍自动点火。客户端接收库存不再自行点火，火焰与倒计时跟随服务端菜单，包括停止状态。已经卡住的旧炉子可直接使用按钮恢复，无需拆除或重做坯料。

设置 JDK 25 的 `JAVA_HOME` 后，在仓库根目录执行：

```sh
./dev build teacraft
./dev gametest teacraft
./dev client teacraft
```

产物为 `build/libs/tea-craft-neoforge-26.3-1.4.19-local.2.jar`。放入实例时移除旧 TeaCraft JAR，一个实例只留一个版本。保留其他模组与玩家存档。

交互回归放在独立 `src/gameTest`，通过真实 `ServerPlayerGameMode.useItemOn` 检查采叶、分枝、耐久、产地、背包满、重复点击、未成熟状态及重新计时。它们不会进入生产 JAR。测试 XML 为 `build/reports/gametest.xml`；统一入口检查 `teacraft:*` 测试及失败情况。

窑炉回归另覆盖预存燃料、余煤、六件混合产物、原自动点火、缺煤、重复点火及保存数据。带 `observation` 的 Shift 槽位与满成品格用例仍是独立已知缺陷的调查见证，不表示相应问题已修复。真实十模组客户端与保存重启证据见 [local2 验证](../../docs/verification/teacraft-kiln-local2/README.md)。

持续贡献给作者时，使用 [上游贡献流程](../../docs/upstream/teacraft/README.md) 中的独立 Git 仓库和逐问题工作树；当前目录继续用于整合包组合维护。
