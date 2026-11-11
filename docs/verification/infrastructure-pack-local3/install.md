# Minecraft 26.3 基建试玩整合包

使用 Minecraft 26.3、NeoForge 26.3.0.83 和 Java 25。

1. 退出游戏并备份要测试的存档。
2. 解压 ZIP，将实例 `mods` 中同模组的旧版 JAR 移出，尤其是旧的 `ic2-infrastructure`。
3. 将解压后 `mods` 中的 14 个 JAR 复制到实例 `mods`，然后启动游戏。直接复制即可。

IC2 Infrastructure local3 包含独立 3×3 和矩形轨道爆破矿机，以及盾构机实体处理更新。爆破矿机需要 TNT 和 IC2 低压电。盾构机前进时遇到阻挡的普通生物会停车并间歇攻击，玩家、命名生物及宠物仍受保护。试玩细节见随包的 `爆破矿机使用说明.md` 和 `盾构机实体处理.md`。

右 Shift 打开生活与战斗助手，自动钓鱼、攻击和吃饭默认关闭。保留暮色 local7 夜间补丁、IC2 local31 群系及纳米剑修复、八首唱片和原有客户端模组。独立物流仍单独提供，光影可按原设置使用。

基建扩展和客户端助手可按需省略，每省略一个少一个 JAR。试玩爆破矿机或盾构机时请保留基建扩展。从拆分前的 IC2 内置盾构版升级时，先取回旧车中的物资。旧 `ic2:boring_*` 车辆、模块及车内物资不会迁移。

本包的完整游戏验证使用 macOS 客户端的集成服务器。暮色仍有独立专服启动的已知问题。

## 基建扩展源码

`sources/ic2-infrastructure-local3-source.zip` 含已交付扩展的源码、资源、构建脚本和许可。源码归档按仓库布局解压。单独构建扩展时，在相邻的 `mods/ic2/gradle.properties` 中设 `mod_version=26.3.0-local.31`，将随包的 `ic2-neoforge-26.3.0-local.31.jar` 放到 `mods/ic2/build/libs/`，然后使用 Java 25 在 `mods/infrastructure` 执行 `./gradlew assemble`。
