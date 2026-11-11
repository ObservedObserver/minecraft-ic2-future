# 爆破矿机 local4：基岩缝、出货与界面

2026-11-10。Infrastructure `26.3.0-local.4`，Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25。基线提交 `9657b806`。此次只修改基建扩展的爆破矿机，盾构机、美术几何、配方、其他模组生产代码未改。

## 行为

- 原版基岩保留且不计费，完成其余方块后继续下降；整层基岩也不终止。其他不可破坏方块、容器、权限拒绝仍拦截整批。
- 27 格产物缓冲保留。自动出货默认关闭，可选六个世界方向，每 4 tick 最多 64 件，尊重相邻库存侧面规则，不加载区块；暂停开采也出货。不消耗额外 EU，堵塞保留余货，缓冲不足时整批等待。
- 九格废料样本与开关默认空／关闭。样本是单件标记，点击复制不扣实物，无法取出或拆机掉落。仅匹配 ID 和完整组件的新掉落会被丢弃，正常计费，不删除现有库存，不强制识别矿石。
- UI 分开采／出货两页。独立矿机隐藏安装槽及组装按钮，控制端保留“安装矿机”。服务器拒绝隐藏槽和无权用户操作。设置与样本保存，旧存档默认关闭新增功能。

完整操作见[使用说明](../../design/blast-quarry/implementation.md)。

## 原生回归

[源码报告](gametest-source.xml)与[最终生产 JAR 报告](gametest-final-jar-current.xml)均 **130 项通过**，含既有 120 项及新增 10 项。旧“基岩拦截”断言按新授权改为屏障拦截，保留容器与整批原子性检查。新增用例验证独立／轨道基岩缝、整层基岩下方矿物、部分容量与堵塞恢复、关闭／错误方向、熔炉侧面限制、废料默认关闭及组件匹配、满仓过滤与矿物等待、样本各类点击不能复制实物、隐藏槽拒绝，以及新设置的保存和旧数据默认值。

最终 JAR 用完整包中的 IC2 local31，哈希见 [final-jars.json](final-jars.json)和[交付产物](delivery.json)。测试源集不进入生产 JAR。资源同步与[全仓检查](workspace-check.txt)通过，未重跑 IC2 全量测试，因为本次未修改 IC2 生产逻辑。

执行：

```sh
./dev gametest infrastructure -- --offline
./dev build infrastructure -- --offline
./dev gradle infrastructure gameTestJar runtimeManifest --offline
python3 docs/verification/quarry-operations-local4/jar-tests.py
python3 docs/verification/quarry-operations-local4/client-test.py
python3 tools/blast_quarry_runtime_assets.py check
python3 tools/tunnel_boring_runtime_assets.py check
./dev check
```

初次编译误用了旧 API 名 `ClickType`，按当前源码改成 `ContainerInput` 后通过；初次最终 JAR 脚本复制时误将 IC2 local31 路径替换成 local41，未启动测试，纠正为完整包中的 local31 后执行上述最终报告。没有把这两次工具失败计为测试通过。

## 完整十四模组客户端及 JVM 重启

macOS 隔离新世界，十四个生产模组与单独验证探针。生产依赖全部取自 Infrastructure-local3 完整包，仅替换扩展 local4；[清单](client-mods-functional.json)。Iris / Sodium 在场，未启用光影包。探针布置场景，然后通过实际 GUI 鼠标按钮和原生容器网络输入进行配置、开挖；不直接调用开采函数替代运行。

- [独立界面](independent-menu.png)隐藏安装槽、组装按钮；[控制端](controller-installation.png)实际 Shift 安装爆破矿机。
- [出货页](output-settings.png)经鼠标点击选择东侧，复制圆石样本后手中原有 32 件仍完整，开启过滤。仓内原有 12 圆石在暂停开采时正常送入东侧箱子，不被删除。
- 独立 3×3 共三层，其中两格基岩、下方一格钻石矿：保留两格基岩，清理 25 格普通方块；24 圆石新产物被过滤，1 钻石入外箱，原有 12 圆石仍在。费用 3,200 EU，剩余 39 格爆破额度。[实际结果](bedrock-complete.json)
- 将缓冲和外箱填满后，下一批石头与钻石矿正确显示[产物堵塞](output-blocked.png)，无额外 TNT／EU 支出。[前](before-blocked-work.json)与[后](blocked-work.json)
- 停机，正常退出至菜单并关闭 JVM，启动第二个 JVM。[退出前](before-restart.json)与[重启后](after-restart.json)完整快照相等，包括所有库存、EU、额度、出货方向、开关、样本和当前位置。[恢复界面](restored-settings.png)
- 清空外箱、重新点击开始后完成原批次，仅扣 9 格额度与 1,152 EU，全部 1,728 个已有泥土在机内及外箱合计不变，钻石正常收集出货。[续行结果](resumed-complete.json)

两个进程均正常退出，见[客户端结果](client-result.txt)。本轮离线测试账号产生既有 Realms 登录错误及 Xaero 版本检查超时，未观察到此前暮色退出包异常；不能由此宣称该历史问题已修复。

## 边界

未验证 Windows 原生界面、光影包、远程多人长期负载、所有第三方库存或崩溃瞬间跨区块原子保存。支持遵守 NeoForge 事务协议和侧面能力的库存。实际 JVM 重启验收为正常保存退出，非强杀。没有新增无限仓库或自动虚空所有废石；废料清单由玩家显式指定。
