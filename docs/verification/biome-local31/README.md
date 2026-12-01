# IC2 local31 群系分类修复与完整包

2026-11-10。按用户要求完成根因研究、方案评估、实现与验收。[修复方案](../../design/ic2-biome-types-repair.md) 记录范围、取舍和验证计划；[上轮初查](../ic2-upstream-state-audit/README.md) 保留。

## 根因与修复范围

Refactored 上游 1.21.1 快照已保留旧群系类型枚举及玩法消费者，但平台查询两个方法分别固定返回空集合和 false。26.3 迁移沿用了这个未接通的适配层。作物的加成表并没有丢失，调用也仍在执行，失败点是类型查询始终查不到。

这条公共路径同时影响作物群系水分/养分、食人花在沼泽/山地的生长修正、太阳能蒸馏器冷热周期、蒸汽发生器环境温度基线，以及太阳能发电的沙地天气修正。因此统一修复两个查询，避免只改作物造成各消费者相互矛盾。

IC2 升至 `26.3.0-local.31`。新增 `Ic2BiomeTypes`，统一读取 34 个 `ic2:biome_types/<type>` 私有标签，两种查询使用相同判断；每次读当前 holder 的标签，不缓存群系结果，支持数据包覆盖和重载。默认分类使用锁定 NeoForge 的 `c:` 标签；旧别名明确对应现代名称，MODIFIED 默认空，允许数据包补充。见 [完整映射](classification-map.json)。

暮色故意未加入部分公共分类，因为公共标签可能影响其他模组的生成。本次按其 `BiomeTagGenerator` 注释列表补充可选暮色 ID，全部只写入 IC2 私有标签。没有改暮色源码、公共 `minecraft:`/`c:` 标签或群系生成，没有增加暮色硬依赖。不存在的可选条目不会阻止 IC2 单独加载。

保留原加成表和“取最高值且不低于 0”的聚合规则，不相加、不让原有负数登记突然变成惩罚。保持作物储水、肥料、土层和空气质量算法。蘑菇岛现代公共标签没有 WET，默认恢复养分 +5，湿润不额外加 10；暮色沼泽依据原注释分类为 SWAMP，不猜测额外 WET。完整组合的各项实际数值见 [分类结果](classifications.json)。

官方依据：[NeoForge 标签说明](https://docs.neoforged.net/docs/resources/server/tags/)，实际标签 JSON 和定义以本地锁定的 26.3.0.83 JAR 为准。另对照 [Forge 1.12 BiomeDictionary](https://raw.githubusercontent.com/MinecraftForge/MinecraftForge/1.12.x/src/main/java/net/minecraftforge/common/BiomeDictionary.java)：旧类型之间只有明确声明的层级关系，不能因现代地貌名字就推断所有旧分类或套用旧版气候阈值。

## 测试与实际结果

| 检查 | 本轮证据 |
| --- | --- |
| 旧占位实现运行新增 6 项 | 5 失败、1 通过，[修复前 XML](gametest-before.xml) |
| 修复后群系专项 | 6 项、0 失败，[XML](gametest-targeted.xml) |
| IC2 单独运行全量原生测试 | 662 项、0 失败，[XML](gametest-full.xml)，包含 local30 纳米剑回归 |
| 完整 assemble 与 JUnit | 生产构建通过，12 项、0 失败，见本目录 3 份 TEST XML |
| 最终 JAR 内容审计 | 39 个预期变化条目：版本、4 个类、34 个私有分类资源；其他所有条目字节相同，纳米剑修复类字节不变，[检查](jar-checks.json) |
| 十三模组最终 JAR 一起启动 | local31 与十二个旧 JAR 同时加载，无额外光影包，[列表](client-mods.json) |
| 原版与暮色实际注册群系 | 共 13 个样本的类型及加成均符合映射；确认暮色没有被加入公共 FOREST/SWAMP 标签，[结果](classifications.json) |
| 真实消费者查询 | 沙漠/普通平原/雪原蒸馏周期 36/72/144 tick，蒸汽环境基线 45/25/0，[结果](machines.json) |
| 实际天空与天气路径 | 晴天 1.0，雷雨下沙漠 1.0、平原 0.47265625，沙地恢复原有天气豁免，[结果](solar-weather.json) |
| 实际作物与 JVM 保存重启 | 沼泽小麦环境水分 12、养分 10，正常保存并完全退出 JVM，重启后的已存缓存及重新计算均一致，[前](before-restart.json)、[后](after-restart.json)、[重算](after-recompute.json) |
| 数据包覆盖与两次实时重载 | 私有 WET 标签临时 replace 为空后，沼泽作物水分 12→2；禁用临时包后恢复 12，养分保持 10，[覆盖](override.json)、[恢复](restoredtags.json) |
| 安装与下载 | 13 个 JAR、ZIP 完整性、中文路径干净解压/复制、LAN 完整下载字节与 SHA-256 通过，[发布](release.json)、[HTTP](download.json) |

原生专项同步驱动实际作物方块和平台查询，覆盖最高非负规则、现代群系、新旧类型别名、未知无标签 holder、不缓存查询、实际作物的群系与库存贡献，以及相关消费者。原有作物测试大量用相对差值抵消群系影响，不能发现“所有群系均为 0”的缺陷；新增测试检查明确的群系绝对加成。

客户端验证使用最终生产 JAR 和临时外部探针，没有修改生产逻辑。冷热验证调用实际机器的周期查询与实际蒸汽环境温度入口；未把它描述为长时间完整蒸馏/蒸汽产出测试。蒸馏器的内部周期仍按既有规则在加载时确定，更新时正常退出并重新加载机器即可；运行中用数据包改分类，已有蒸馏器需重新加载，不额外改其周期缓存规则。热蒸汽发生器的现存热量也不会因分类改变而直接清零。

## 验证过程中的失败与边界

初始测试夹具用单个 quart 柱修改群系，受原版平滑采样影响，不保证该方块最终采到指定类型；后来改用原生 `fillbiome` 覆盖完整周边体积，并断言实际读取的群系。初始蘑菇岛湿润期望也在核对锁定公共标签后改为 0，养分仍为 5。初始与首轮修复报告分别保留在 `gametest-before-initial-fixture.xml`、`gametest-first-fix.xml`；最终修复前/后对照使用同一套修正后的夹具与期望。

客户端最初用空作物架做存档比较，但空架按现有实现不保存作物环境字段，故改为实际种植的小麦。之后仍观察到首次快速准备/退出后恢复到准备前区块状态；未定位这个早期保存时序现象，也未修改作物生产保存逻辑。脚本曾尝试 `save-all`，核对原版源码才确认该命令只在独立服务器注册，不能证明集成服务器完成保存。

最终验证在隔离世界中等待实际作物稳定存在后，标记其区块并调用原生 `MinecraftServer.saveEverything(false, true, true)` 确认保存完成，再正常关闭并完全退出 JVM。实际磁盘 MCA 中已核对到小麦实体及 12/10 环境字段，重启后先比较已存值，再重新计算，均保持一致。保留 [保存确认](save-confirmation.json)、[保存前实体](prequit-live.json) 和 [重启诊断](restart-diagnostic.json)。这是显式原生 flush 后的持久化验证，不声称未确认的早期退出路径也已修好。失败日志与私有测试世界留在 `.local/biome-local31`。

macOS ARM64、Iris/Sodium，未启用额外光影。日志仍有既有离线 Realms 认证、地图版本检查超时、IC2 OnlyIn/旧元数据及缺失 compostables 数据映射类型提示，以及暮色退出配置阶段回包异常，不称零错误日志。Windows 原生、多人长期负载、完整整合包独立专服未验收；暮色专服已知问题未修复。其他作物已知问题仍独立记录。

## 完整包交付

`Minecraft26.3-Mods-Biome-local31.zip`，69,986,314 字节。

SHA-256：`e907d1bc4ab238ee4fe3c8c1f43131658687eef61ae2f8b0ad47dfbfec6fe51b`。

IC2 local31，另外十二个 JAR 与 NanoSaber-local30 字节相同，保留纳米剑修复、八首唱片、可选基建扩展、全部许可与署名。独立物流仍单独交付。退出游戏，移出同模组旧版，将全部 13 个 JAR 复制到实例 mods；省略可选基建扩展时为 12 个，无 CMD。

当前锁已更新，前一锁归档 `pack/history/mods-nanosaber-local30.lock.json`，旧 ZIP 不改。源码未提交，清单 source_commit 为 null，保留之前基线，不以旧提交冒充本次源码。新包在 [192.168.1.6:8778](http://192.168.1.6:8778/) 置顶，复用既有 PID 25558 的服务，未停止或替换其他服务。

## 重跑入口

```sh
export JAVA_HOME="$PWD/.local/logistics-art/runtime/jre.bundle/Contents/Home"
./dev gametest ic2 -- '-Pic2TestFilter=ic2:biometypegametests.*'
./dev gradle ic2 assemble test --offline
./dev gametest ic2 -- --offline
./dev verify-release .local/releases/Minecraft26.3-Mods-Biome-local31.zip
./dev verify-release .local/biome-local31/干净安装/实例/mods
./dev check
```

本目录 `client.py`、`package.py` 和 `host.py` 仅为本轮验证/交付工具，不是普通源码构建依赖。默认客户端脚本拒绝覆盖已有隔离世界；`restart` 只重启同一验证世界，`recovery` 只重新准备本任务的私有世界。打包/托管脚本带旧锁及候选文件前置条件，不能在新锁上直接重复执行。运行依赖可由 `mods/music/build/runtime.json` 的锁定 26.3.0.83 清单取得。探针不包含在生产或交付 JAR 中。
