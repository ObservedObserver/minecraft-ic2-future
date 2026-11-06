# IC2 Infrastructure 拆分

用户授权从 IC2 拆出盾构机，接受旧 ic2:boring_* 车辆／物品／车内物资不迁移，指定英文名 IC2 Infrastructure。后续工程载具进入该扩展。

基线 main，2026-11-05 `chore(release): package and host boring storage local28`，62d41bfc；开工干净。负责 mods/ic2 的盾构入口移除、新 mods/infrastructure、盾构生成器、构建入口和对应文档／验证。过程中出现的 docs/design/chemical-industry-gameplay.md 不属于本 session，不改动或提交。

已完成独立工程、注册／资源／配置拆分，IC2 local29 与扩展 local1 编译；651 本体游戏测试、71 扩展源码和最终 JAR 测试、12 JUnit；十二模组真实客户端 UI／输入／170 槽与半程 JVM 重启，旧存档单独 IC2／加扩展、卸扩展加载对照。完整证据见 [验证记录](../verification/infrastructure-local1/README.md)。美术源仅搬迁，几何和像素未改。

隔离运行、日志与测试世界在 .local/infrastructure-refactor，没有操作用户存档。下载服务复用既有 192.168.1.6:8778，不停止其他 session 服务；完整包与发布状态以 pack/mods.lock.json 和验证记录为准。
