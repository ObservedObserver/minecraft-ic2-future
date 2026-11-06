# IC2 Infrastructure local1 拆分验证

2026-11-05。基线为当日 `chore(release): package and host boring storage local28`，定位 `62d41bfc`。开工时 main 工作区干净。用户授权将盾构机改为依赖 IC2 的独立可选模组，并明确接受旧车及相关物品不迁移；随后指定英文名为 IC2 Infrastructure，供后续工程载具扩展。

## 最终改动

IC2 升至 `26.3.0-local.29`，扩展初版为 `26.3.0-local.1`。新工程 `mods/infrastructure`，模组 ID `ic2_infrastructure`，独立 JAR `ic2-infrastructure-26.3.0-local.1.jar`。

从 IC2 移出 11 个物品、实体、菜单、客户端注册／按键／tick、驾驶网络、配方和原料发现、文本、配置、模型、贴图与盾构机测试。扩展有独立创造分类，服务端与客户端均要求匹配 IC2。只将 IC2 作为外部依赖，不打包 IC2 类；IC2 没有对扩展的反向引用。新配置为 `config/ic2_infrastructure-local.toml`，试玩值不变，旧自定义值不自动复制。

几何、UV、像素和玩法未重做。保留 local28 的三 Tab、170 槽、材料样本、持续行走、耐久、三档速度、有人自动驾驶及停止保护。模型源移至扩展目录，两个生成工具和配方书检查均更新。新测试源集独立，不进入生产 JAR。

旧 `ic2:boring_*` 内容不转换到 `ic2_infrastructure:boring_*`。旧车、模块及车内物资会丢失；IC2 的其他物品、机器、数据和普通管壁不改名。移除扩展同样会失去扩展车辆及其中物资。玩家操作与安装见[使用说明](使用说明.md)。

## 构建和隔离检查

| 检查 | 本轮结果 |
| --- | --- |
| IC2 与扩展源码编译、生产 JAR、独立测试 JAR | 通过 |
| IC2 单独运行全部 GameTests | 651 项，0 失败，[报告](gametest-core.xml) |
| IC2 JUnit | 12 项，0 失败，本目录 3 份 TEST XML |
| 扩展源码 GameTests | 71 项，0 失败，[报告](gametest-addon.xml) |
| 精确最终生产 JAR + 独立测试 JAR | 71 项，0 失败，[报告](gametest-final-jar.xml) |
| 缺 IC2／搭配旧 local28 | 均被加载器明确拒绝，[依赖记录](dependency-checks.json) |
| 无关源码与资源审计 | 8,015 个 IC2 文件及 2,786 条非盾构翻译保留；注册文件只删除盾构条目 |
| 美术审计 | 5 个建模源文件逐字节保留，两个生产贴图字节相同；两个生成器检查通过 |
| 生产 JAR 边界 | IC2 无遗留盾构类／资源；扩展无 IC2 内嵌类及测试类／测试结构；11 条配方齐全 |

上述内容审计可由 [audit.py](audit.py) 重跑，哈希见[输出](extraction-audit.json)。原有 70 项盾构测试随实现移动，新加注册归属与外部 IC2 工具联动检查。原来“无组件盾头”的解码用例改用新命名空间，测试名称不再声称兼容旧 IC2 ID。没有放宽事务、库存、能源或驾驶断言。

## 实际客户端和保存

使用精确生产 JAR，另十个模组来自已交付 local28 的同字节文件，组成十二模组客户端，包含暮色、JEI、Iris／Sodium、IPN。macOS ARM64，未启用光影。临时探针不进入生产或交付包。

真实菜单点击、容器网络、生产 F7／F8 按键处理与失焦事件均通过。两个完整施工格耗尽 32 砖后自动停止；补料保持停止，F7 才恢复；F7 停止、失焦停止及回焦不恢复、满仓停止和点击状态跳转均通过。完整退出 JVM，在 12/40 tick 的已付费行走中保存，重启后 170 槽物品、材料样本、EU／电池、耐久、位置、锚点与行走进度逐项一致，并保持停机。[保存前](before-restart.json)、[重启后](after-restart.json)。

![整车装配](assembly-tab.png)

[扩展内整车实机截图](addon-vehicle.png) · [管壁页](lining-tab.png) · [货仓第二页](cargo-tab-page-two.png) · [重启后管壁第二页](reloaded-lining-page-two.png)

## 旧存档与可选安装

使用同一份无扩展类引用的探针，先由精确 IC2 local28 建立并保存旧世界，包含旧盾构车、车内 7 钻石、背包旧盾头、带自定义名和 43,210 EU 的能量水晶、铱钻头、23 碳板、充电电池、发电机、打粉机、木质储物箱及普通砖墙。随后分别复制该世界，用 local29 单独运行、local29 + 扩展运行。

两种情况下，529 个非盾构 IC2 物品 ID 清单完全一致，四组物品的完整序列化组件、电量、三台机器及其方块实体类型、砖墙均与旧版快照一致。旧盾构实体与背包旧盾头被移除，符合不迁移约定；日志出现对应旧 ID 的跳过／未知配方提示。没有用映射所有 IC2 ID 或重写整个世界的迁移代码。

- [旧版快照](world-legacy.json)
- [仅 IC2 local29](world-core-only.json)
- [IC2 + 扩展](world-with-addon.json)

另复制十二模组客户端保存的世界，保留其他十一模组并移除扩展，再正常启动、打开并保存退出；扩展车辆消失，世界可继续打开。[卸载快照](world-removed-addon.json)。没有操作用户实际测试存档。

## 复现与边界

```sh
export JAVA_HOME=/path/to/jdk-25
./dev check
./dev build infrastructure -- --offline
./dev test ic2 -- --offline
./dev gametest ic2 -- --offline
./dev gametest infrastructure -- --offline
./dev gradle infrastructure gameTestJar runtimeManifest --offline
python3 tools/tunnel_boring_assets.py check
python3 tools/tunnel_boring_runtime_assets.py check
python3 docs/verification/infrastructure-local1/audit.py
python3 docs/verification/infrastructure-local1/jar-tests.py
python3 docs/verification/infrastructure-local1/client-test.py
python3 docs/verification/infrastructure-local1/world-test.py
```

开发运行和日志位于忽略的 `.local/infrastructure-refactor`。客户端脚本从历史完整包取其他已锁定模组；常规源码构建不依赖这些历史产物。首次运行需要先构建 runtimeManifest。旧存档对照使用隔离副本。

初次源码编译按 26.3 实际 API 修正了菜单注册和 LOCAL 配置类型。验证工具曾因遗漏 tick 监听而停在标题页，修正后完成四种保存对照；临时截图代码也移除了旧版 Options 字段。这些工具调整没有改变车辆生产逻辑或测试断言。

日志仍有既有 IC2 OnlyIn、离线认证／Realms、最小化窗口渲染提示及暮色退出时配置阶段回包异常，不能称为零错误日志。Windows 原生、启用光影、多人网络长期运行、崩溃原子写盘未实测；暮色独立专服问题未修复。IC2 本体与扩展的无界面 GameTest 服务进程通过，不代表完整整合包独立专服可用。
