# 原版配方书解锁补齐 local26

2026-11-05，基线为 `2026-11-05, chore(release): package IC2 local25 boring machine trial`，定位提交 `38462c07`，开工时工作区干净。用户授权系统补齐解锁遗漏、整体构建并重新打包。

## 最终改动

| 模组 | 当前版本 | 新增发现进度 |
| --- | --- | ---: |
| IC2 | 26.3.0-local.26 | 134 |
| TeaCraft | 1.4.19-local.3 | 13 |
| 打包模组 | 26.3.0-local.3 | 4 |
| 独立物流 | 26.3.0-local.4 | 8 |
| 暮色森林 | 4.9-local.6 | 0 |

共 159 个配方。完整十一模组包包含其中 151 个修复，独立物流的 8 个仍单独交付，没有自动加入整合包。IC2 不仅包括无线与盾构，还覆盖旧配方、原矿压块／拆块与三种原矿冶炼的遗漏。完整 ID 见[清单](expected-recipes.json)。

缺陷是配方已注册，但没有取得材料时授予配方的 advancement。JEI 可显示这些配方，原版配方书却通常要等玩家先合成一次才能记录。本次在 `advancement/recipes/discovery` 增加原料发现条件，每一种物品或标签原料都是独立 OR 条件。一次取得相关原料即可发现，不要求集齐一整份材料。保留 `recipe_unlocked` 条件和原版 `minecraft:recipes/root` 父进度。已有解锁规则原样保留。

流体合成原料使用对应的原版水／岩浆桶与 IC2 流体单元发现。实际合成仍按原来的流体能力、数量和组件规则匹配，未改配方。没有修改机器加工配方、隐藏配方或特殊动态合成。暮色专用拆解类型虽然继承了 `ShapedRecipe` 的虚假木棍显示，但普通合成入口 `matches` 永远返回 false，不能据此给它添加原版配方书发现条件。

`tools/recipe_discovery.py build/check` 扫描五个维护工程的 main／generated 资源，拒绝重复资源 ID、过时生成文件与缺失材料条件，已接入 `./dev check`。新类型仍须人工核查真实 RecipeType、`isSpecial` 和 display，不能仅凭名称分类。

## 本次实际验证

| 检查 | 本轮结果与证据 |
| --- | --- |
| 全仓库完整构建 | `./dev build all -- --offline` 通过，六工程包含暮色 universal 与独立验证工程 assemble |
| 静态检查 | `./dev check` 通过，11,270 个 JSON、11 个锁定模组；[静态范围](audit.json) |
| 新旧 JAR 内容比较 | 四个维护模组的 Java 类、原配方与既有资源字节不变；只新增进度及目录条目，另有版本元数据变化；[差异](jar-diff.json) |
| 旧版缺陷见证 | 159 个配方、395 组从实际已加载配方输入选出的材料，原版库存通知后全部仍未学会；[结果](witness.json) |
| 新版原生触发 | 同一 159 个配方、395 组材料全部解锁；每组先清空、撤销进度与配方，再用无关屏障物品确认不误解锁；[结果](fixed.json) |
| 客户端同步 | 159 个预期 display ID 全部出现在真实客户端配方集合；[结果](fixed-client.json) |
| 加载后覆盖审计 | 12 生产模组测试组合中的 950 个原版类型、可学习且有 display 的维护模组配方，均有非自解锁的奖励进度；[结果](fixed-coverage.json) |
| 正常保存、退出完整 JVM、重启 | 移除独立物流，使用精确最终 11 个生产 JAR；151 个解锁全部保留，客户端收到全部 151 个 display；[服务端](restart.json)、[客户端](restart-client.json) |
| 最终组合覆盖 | 942 个实际已加载、具有原版类型和 display 的可学习配方没有缺失奖励进度；[结果](restart-coverage.json) |
| 交付校验 | ZIP 完整性、各 JAR SHA-256、中文目录干净解压与复制、11 个 JAR 和实际重启客户端逐字节一致；[发布记录](release.json) |

客户端为 macOS ARM64、Minecraft 26.3／NeoForge 26.3.0.83／Java 25，包含 Iris、Sodium、JEI、IPN、暮色等当前锁定模组，未启用光影。旧版对照及修复阶段临时加入物流形成 12 个生产模组，另有不进入发行包的探针；最终重启阶段为精确 11 个生产模组加同一临时探针。测试物资通过真实玩家库存的 `inventoryMenu.broadcastChanges`，由原版监听器触发 `inventory_changed`、进度奖励和配方同步包，没有直接调用授予配方的方法来制造成功。服务端 API 撤销仅用于恢复独立用例起点。

这是自动客户端探针验证，检查了实际客户端配方集合和原生事件，没有声称逐页人工点击全部配方书条目。没有改 Java 功能代码，因此未为数据资源变更重跑无关机器全量 GameTests 或 JUnit；新旧配方、Java 类的字节比较及本轮加载与行为测试用于验证范围。

启动日志仍有已有的 OnlyIn／logoFile 警告。退出时也出现了既有暮色 `travellers_wings_state` 在 configuration 阶段访问玩家的异常，三阶段均完成保存与正常 JVM 退出；未把日志写为零错误，未顺带修复暮色网络。Windows 原生、启用光影和完整包独立专服未验收。早期探针的启动提示、测试用户名长度与覆盖审计范围调整属于测试工具修订，不改变生产功能；上表使用最终成功运行。

## 复现与交付

```sh
export JAVA_HOME=/path/to/jdk-25
python3 tools/recipe_discovery.py check
./dev check
./dev build all -- --offline
mkdir -p .local/recipe-discovery
./dev gradle ic2 discoveryRuntimeManifest --offline --no-configuration-cache \
  -I "$PWD/docs/verification/recipe-discovery-local26/runtime.init.gradle" \
  -Ddiscovery.runtime.output="$PWD/.local/recipe-discovery/runtime.json"
python3 docs/verification/recipe-discovery-local26/client-test.py
```

客户端复现需要已解析的锁定 NeoForge 运行依赖、本机 JDK，以及历史 Boring-local25 ZIP 和物流 local3 JAR 作为旧版见证输入；它们不参与生产源码构建。脚本只操作 `.local/recipe-discovery` 的隔离配置／模组／世界；加载警告保留日志，但在该隔离配置中关闭启动警告确认页，隔离世界通过正常世界数据标志记住实验性提示，便于自动重启。原始日志和世界留在忽略目录。

完整包为 `.local/releases/Minecraft26.3-Mods-RecipeBook-local26.zip`。把其中 `mods` 内全部 11 个 JAR 复制进实例，移出同模组旧版。无需 CMD、PowerShell、附加数据包或配置。不含启动器、游戏本体或光影，保留旧存档。旧材料可重新拾取或移动以触发发现；配方书“仅显示可合成”筛选继续生效。用户说明见[使用说明](使用说明.md)。

旧清单保存在 `pack/history/mods-boring-local25.lock.json`，旧包保持原样。新包仅替换 IC2、TeaCraft、打包三个 JAR，其余八个 JAR 与旧包字节一致，许可与说明随包保留。独立物流 local4 JAR 另存 `.local/releases/logistics-neoforge-26.3.0-local.4.jar`。本次构建先作本地交付，没有推送；随后按用户新授权更新局域网下载服务，见[独立托管记录](../recipe-discovery-local26-lan/README.md)。
