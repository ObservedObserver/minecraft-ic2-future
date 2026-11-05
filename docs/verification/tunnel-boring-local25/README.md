# IC2 local25 盾构机首版验证

2026-11-05；基线 `42ab667b`，工作区开始时干净。用户确认 model-v3 并授权进入游戏，随后选择可调整试玩数值。实际行为见[使用与实现](../../design/tunnel-boring-implementation.md)。

## 实现与审查

在 IC2 中增加玩家驾驶实体、服务端输入租约、装配菜单、3／4／5 实体盾头、电池／钻头、吸水／冷凝／管壁及后位货仓／发电插盒，九种配方。模型和纹理从已批准美术源导出，未修改原资产。

独立 `boring_gameplay_review` 三轮 FAIL 后第四轮 PASS。修复了实体点击范围、拆回缓冲保存、菜单短整数溢出、开放前方延迟进水、邻块更新、下车顶入屋顶、封闭小水袋、时运缓存重抽、建材续料、后方接缝、事件与掉落回调的库存／世界复核、前盖实体占位。最终结论为源码未见剩余阻断，不等于任意第三方回调已兼容。

独立 `strict_vehicle_review` 首轮因截图 HUD 遮挡、裁切和机位过低而 FAIL；补拍后 PASS。真实查看三档完整前视、高位后视和模块近景，确认车身固定、盾头大小递进、模块顶面与外侧特征保留、没有可见缺贴图／明显错位／穿面。该结论覆盖货仓配置的静态画面与菜单，不包含发电盒配置和动态闪烁。

## 本轮执行结果

| 验证 | 结果 |
| --- | --- |
| 完整源码构建 | `./dev build ic2 -- --offline` 通过 |
| JUnit | 12 项，0 失败；本目录三个 `TEST-*.xml` |
| 盾构机专项 | 33 项，0 失败；[XML](gametest-targeted.xml) |
| 全量 IC2 原生回归 | 684 项，0 失败；[XML](gametest-full.xml) |
| 最终生产 JAR 独立原生服务端 | 同一组 33 项通过；[XML](gametest-final-jar.xml)，不是另 33 个不同用例 |
| 资产同步 | 31 个生成资源与中英文文本一致；生成器排序配方键，保证跨进程确定性 |
| 仓库检查 | `./dev check`，11,111 个 JSON、11 个锁定模组；交付后再核对新清单 |

专项覆盖尺寸与实际掉落、无电／满仓、容器／基岩、事件取消、铱精准模式、输入过期／下车、缺环境模块、流体 tick 后封闭、前盖、缺料、岩浆源与采掘等级、原生保存、后位锁定、玩家交互、含水袋、砂砾掉落、货仓建材续料、电池吞吐、菜单能量、拆回缓冲、所有权、换头净空、时运缓存保存、低顶下车、回调修改资源／支撑／产物与前盖占位。

全量首次运行在既有 `CropGameTests.cropmatronHydratesNearbyFarmland` 读取 dirt 的 moisture 属性时异常退出，未算通过；相同源码完整重跑 684 项通过，没有跳过作物套件或修改断言。此随机状态风险登记在[已知问题](../../known-issues.md)，不归因于盾构机。

复现最终 JAR 用例：

```sh
export JAVA_HOME=/path/to/jdk-25
./dev build ic2 -- --offline
./dev gradle ic2 boringRuntimeManifest --offline --no-configuration-cache \
  -I "$PWD/docs/verification/tunnel-boring-local25/runtime.init.gradle" \
  -Dboring.runtime.output="$PWD/.local/tbm-dev/runtime.json"
python3 docs/verification/tunnel-boring-local25/jar-tests.py
python3 tools/tunnel_boring_runtime_assets.py check
```

`jar-tests.py` 只加载精确 local25 JAR，过滤 `ic2:boringmachinegametests.*` 并断言 XML 数量。运行依赖本机已配置的锁定 NeoForge 缓存。客户端探针源码、编译工具与控制器归档于本目录；探针需复制到 `.local/tbm-dev/BoringClientProbe.java` 后从仓库根运行 `client-tools.py build`，不进入发行包。

## 实际客户端

macOS ARM64，Minecraft 26.3／NeoForge 26.3.0.83／Java 25，隔离世界 `BoringDevelopment`。完整十一模组为当前锁定包的十个未改 JAR 加本次 IC2 local25；包括 Iris、Sodium、JEI、IPN 和暮色，未启用光影。

测试探针构造场景、注入物资、切视角、记录服务端状态和截图；实际 **W** 持续驾驶、释放、**F8** 装配按键通过 native CUA 输入。不是人工玩家长时间试玩。早期单模组发现按键编码用了旧 GLFW 数值，修为当前 `InputConstants`；完整组合发现 B 与 Xaero 路标冲突，最终默认 F8。

- 干燥石层：按住前进，正常扣电并将圆石、钻石收入货仓；见[前](drive-start.json)／[后](drive-end.json)。该阶段使用最终功能代码、默认键改 F8 前的候选 JAR。
- 最终 JAR 水域场景：四层干燥封闭起步段，最前方一层石壁，外侧放水。按住 W 连续前进 **5 格**，内部 0 个含水格；192 块石砖剩 128，货仓另有 9 圆石，缓冲 65,536 EU、电池 110,764 EU。见[施工前](sea-release-before.json)／[施工后](sea-release-after.json)。F8 正常停车下车并打开装配。
- 提前把水直接放到未封闭入口并等待流动时，机器提示补好车身周围并拒绝施工；没有用立即执行的测试掩盖自然流入。正确起步方式须保留封闭前壁。
- 正常保存、退出完整 JVM，再启动同一最终 JAR：三台机器 UUID、位置、盾头、所有槽位、能量、模式、前封板和内部干燥状态逐项一致。见[保存前](before-restart.json)／[重启后](after-restart.json)。继续空闲观察仍完全一致，见[延后记录](after-restart-idle.json)，没有自动恢复驾驶。

![三档盾头](shields-front-clean.png)

![模块顶侧面](modules-close-clean.png)

[高位整车](modules-rear-clean.png) · [中文装配与物品纹理](menu-final.png) · [施工后货仓](sea-menu.png) · [实际干燥隧道](sea-tunnel.png)

## 交付与边界

完整包为 `Minecraft26.3-Mods-Boring-local25.zip`，只复制 `mods` 中 11 个 JAR；移出同模组旧版，无 CMD。除 IC2 外十个 JAR 字节保持原包不变，旧包不修改。哈希与干净解压核对见 [release.json](release.json)。源码提交与包清单记录在发布提交中。本轮本地交付，不推送或新开公网／局域网服务。

Windows、多人长期运行、任意第三方保护／战利品回调、发电盒的实机组合、启用光影后的新模型、动态闪烁与崩溃跨区块原子保存未验收。后位发电已有实现与独立源码审查，但本轮真实驾驶采用电池＋货仓。原有暮色独立专服问题仍存在，IC2 GameTestServer 通过不代表完整包独立专服通过。当前步进运动、无旋转刀盘动画、无 XP 收集和大盾头第一人称遮挡为首版限制。
