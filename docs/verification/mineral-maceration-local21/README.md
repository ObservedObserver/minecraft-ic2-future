# IC2 local21 废石与紫水晶打粉验证

日期：2026-11-01。起始基线 `a841f2cf`，IC2 26.3.0-local.20，工作区初始干净。用户授权按讨论扩展废石和紫水晶配方，暂不扩展方解石。本次属于新增玩法，不把此前缺少这些配方记为迁移缺陷。

## 最终行为

| 输入 | 打粉机输出 |
| --- | --- |
| 深板岩圆石、凝灰岩、玄武岩、平滑玄武岩、黑石、花岗岩、闪长岩、安山岩，各 1 | 石粉 1 |
| 紫水晶碎片 1 | 二氧化硅粉 1 |
| 紫水晶块 1 | 二氧化硅粉 4 |

完整深板岩继续通过既有配方变成深板岩圆石，再打成石粉。普通石头到原石、原石/砂岩到沙子的路径保留。石粉沿用现有建筑泡沫粉用途。

紫水晶块的旧打粉配方删除，避免与新结果竞争。同样四个碎片直接打粉或先压成一个块再打粉，均产四个二氧化硅粉；压块仍需要另一次加工。允许在打粉机阶段取得二氧化硅粉，保留四黏土粉热离心得一二氧化硅粉的旧路线。二氧化硅粉继续使用既有模式存储水晶配方。

范围采用明确物品 ID，不增加所有石头标签入口，不开放方解石、紫水晶母岩或砖/台阶/楼梯等加工建材。无新物品、机器逻辑、NBT 或存档格式变化。升级后紫水晶块打粉的产物会改变。

## 实现与实际调用入口

生产改动仅为 `mods/ic2/src/main/resources/data/ic2/recipe/macerator` 中十条新配方和一条旧配方删除，以及版本升级为 local21。`TileEntityMacerator` 通过 `InvSlotProcessableGeneric` 使用 `Recipes.macerator` 的实际加载结果；没有绕过机器库存与处理流程添加产物。

新测试位于 `MineralMacerationGameTests.java`，接入 `Ic2GameTests` 注册入口。测试从完整源码和处理后的资源启动 NeoForge 原生 GameTestServer，使用真实打粉机、充电电池和服务器 tick 处理。期望物品和数量采用独立常量。

## 本次执行

所有 Gradle 命令执行前设置了已实际核验可用的 Temurin JDK 25.0.5 的 `JAVA_HOME`，使用仓库 `.cache/gradle`。构建前可用磁盘约 13 GiB，没有复制 JDK 或依赖缓存。

| 命令 / 检查 | 结果 |
| --- | --- |
| `./dev gametest ic2 -- '-Pic2TestFilter=ic2:mineralmacerationgametests.amethystblockproducesfoursilica'`，应用新配方前 | 1 项按预期失败，实际得到 4 紫水晶碎片，而不是二氧化硅粉。见 [旧版见证](old-recipe-witness.xml) |
| `./dev gametest ic2 -- '-Pic2TestFilter=ic2:mineralmacerationgametests.*'`，local21 配方 | 15 项、0 失败；统一入口核验 XML 中确有 15 项 `ic2:*` 测试。见 [结果 XML](gametest.xml) |
| `./dev check` | 通过，解析 10835 个 JSON，八模组历史锁定清单通过 |
| `./dev build ic2` | 完整源码工程 assemble 成功 |
| JAR 内资源核对 | 十条新配方与源码逐字节一致，旧紫水晶块配方不存在，元数据版本为 local21 |
| `git diff --check` | 通过 |

15 项测试包括：八种废石各连续处理两块的精确产量和输入消耗；完整深板岩连续两步加工；四个碎片和一个块分别产四粉；输出槽仅余三格时保留块、余四格时一次产四粉；缺电保留输入；所有新增输入及完整深板岩的配方唯一性；方解石、紫水晶母岩和深板岩砖未开放；原石/砂岩制沙、滴水石块产锥、黏土粉离心和四碎片压块配方保留。

## 产物

- JAR：`mods/ic2/build/libs/ic2-neoforge-26.3.0-local.21.jar`
- 大小：8,870,518 字节。
- SHA-256：`240878e16276fafdf5aaec1b6cb36e6a08bedc2915f66a332ee57ab904c81913`
- 机器可读核对记录：[artifact.json](artifact.json)。

GameTests 加载的是当前源码的编译类和资源目录，不是假称从最终 JAR 启动的客户端验收；随后检查了 JAR 内所有本轮生产配方与测试资源一致。没有执行人工客户端/JEI 显示验收、完整八模组联动、保存重启、全量 GameTests 或 JUnit。本次仅改变配方，不涉及机器状态与持久化逻辑，采用专项实际加工验收。未修改玩家存档、历史 `pack/mods.lock.json`，未制作整合包或启动下载服务。

原始日志保留于本机 `/tmp/ic2-minerals-old-witness.log`、`/tmp/ic2-minerals-new-tests.log`、`/tmp/ic2-minerals-build.log`，不提交大日志。历史报告未覆盖。
