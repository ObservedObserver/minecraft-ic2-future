# 盾构机 local27 验证与交付

2026-11-05。基线 `2026-11-05, chore(release): host local26 bundle on LAN download page`，定位提交 `3c4421ea`，开工时工作区干净。用户先要求放开管壁建材，随后追加盾头耐久、7×7 碳材料盾头、匀速行走和速度／耗电／额外磨损档位。用户明确选择耐久耗尽后像普通工具一样损坏消失。

## 最终结果

IC2 升级至 `26.3.0-local.27`，行为与试玩值见[当前实现](../../design/tunnel-boring-implementation.md)、[玩家说明](使用说明.md)。

- 删除十方块管壁白名单，改为实际位置检查完整碰撞、无流体、非下落、无方块实体且可存活。原先没有与地层同材质的条件，砖等被拒绝的根因是白名单。缺料与不适用分别提示。
- 四种头耐久为 8,192／32,768／131,072／524,288，尺寸 3／4／5／7。7×7 用周围 8 碳板、中间 5×5 头升级；配方与原版配方书发现同时接入。旧无损伤组件的头按新默认满耐久加载。
- 原子施工后逐 tick 行走一格，整数 anchor 只在行走结束更新。真实服务器位置连续变化，客户端使用原生线性插值。途中停车保存小数进度，重新驾驶不重复施工或付费；反向可退回起点，真实反转另外支付该步档位移动费。途中碰撞检查不擅自挖开新障碍。
- 常速／快速／高速速度与每步 EU 均为 1／2／4 倍，主开挖面每个实际固体磨损为 1／1.5／2，每步向上取整；空走、纯流体清理、倒车、管壁外围替换不磨头。档位变化对下一步生效。最后一刀损坏保留正常施工和掉落，原地停机。

## 实际执行

| 验证 | 本轮结果 |
| --- | --- |
| 旧版见证 | 添加“砖块在深板岩衬砌”的同一回归，旧生产逻辑实际失败，原因 material；[XML](gametest-witness.xml) |
| 完整源码构建 | `./dev build ic2 -- --offline` 通过 |
| JUnit | 12 项，0 失败，本目录 `TEST-*.xml` |
| 盾构专项 | 53 项，0 失败；[XML](gametest-targeted.xml) |
| 全量 IC2 | 704 项，0 失败；[最终 XML](gametest-full.xml) |
| 最终生产 JAR | 隔离 GameTestServer 加载精确 local27 JAR，同一组 53 项通过；[XML](gametest-final-jar.xml)，不是另 53 个不同用例 |
| 生成资源 | 美术与运行两个 check 通过；原 618 立方体、全部旧 UV／UUID 和不透明像素保留；[数据](art-preservation.json) |
| 独立严格视觉复审 | 新 7×7 正面、前后侧、两后位与旧款对照 PASS；[范围与结论](visual-review.md) |
| 仓库检查 | `./dev check`、配方发现覆盖与 `git diff --check` 通过 |

专项同时保留原始 33 用例，新增管壁与行走／耐久／档位测试；原事务回归通过等待真实付费行走完成后断言外部结果。新断言覆盖 49 格实际挖掘、三档成本／磨损、最后一刀损坏、失败不磨头、先挖再走、跨两格等速、暂停、途中反向、障碍、半程保存与恢复不重扣、档位锁定、旧头组件迁移和真实加载的碳板配方。原掉落后完整复核、保护回调、满仓、缺料和模拟路径均保留。

### 全量回归中的测试布局问题

首次全量 702 项中，既有无线测试 `realGridRunsThroughTwoRelaysIntoBatbox` 的“两台中继都转发”断言失败，见[原报告](gametest-full-first.xml)。使用精确已交付 local26 JAR 单独运行同一用例也失败，见[基线报告](wireless-local26-baseline.xml)，其 JAR SHA-256 与当时交付清单一致。

旧测试的 BatBox 在 `(1,1,2)`，同时贴着 R2 和 RX。local24 已允许中继本地输出，R2 可以把电直接送给负载，不必再无线转发最后一跳。仅将测试负载移到 RX 下方 `(0,0,2)`，令原断言真正要求通过两台中继；没有修改无线生产逻辑。修正布局后[该用例独立通过](wireless-fixture-fixed.xml)。

随后全量还在既有 `sameChunkOwnersSurviveValidationAndReleaseIndependently` 的最后票据断言失败一次，见[报告](gametest-full-loading-failure.xml)。该项[独立复核通过](loading-isolated.xml)，相同源码后续完整回归通过。未修改该用例或跳过断言，尚未定位该次全量并发／区块状态的具体来源。后续加入零距离取消和偶数盾头卸下两项边界回归后，全量曾在既有 CropGameTests.cropHarvesterCollectsMatureTorchflowers 的产物断言失败一次，见[原报告](gametest-full-crop-failure.xml)。没有修改作物源码或断言，最终完整 704 项通过。原始失败均保留并登记维护边界。

## 最终十一模组客户端

macOS ARM64、Minecraft 26.3／NeoForge 26.3.0.83／Java 25，精确候选 local27 JAR 与当前 local26 包的另外十个 JAR，另有不进入交付的临时探针。包含 Iris、Sodium、JEI、IPN、暮色等，未启用光影。

通过 `handleContainerInput` 的真实三次拾取／交换网络请求，将玩家背包的砖、混凝土、木板放入管壁槽；通过原菜单按钮切完整衬砌、驾驶和档位。生产 `BoringInput` 网络事件驱动开挖。先用半砖验证实际停机、不扣物资／耐久，并在[真实 HUD](invalid-material-hud.png)看到独立的不适用提示。随后分别在深板岩环境实际放置 32 块砖、16 块红色混凝土、32 块橡木板，并正常取得原岩掉落，见各 `*-before.json`、`*-after.json`。

7×7 高速在真实客户端产生 81 个非零小数位移样本，方向单调，最大单 tick 约 `0.027303049957481562` 格，平均移动样本 `0.017957899305555556` 格；见[原始轨迹](seven-trajectory.json)、[统计](trajectory-summary.json)。这不是只看 renderer 的假滑动，原生回归独立验证服务器的每 tick 等速和连续网格边界。

在 7×7 第二格途中停机，下车并退出完整 JVM。保存时位置 `(0.5,101,-0.9545454545454546)`，anchor `(0,101,-1)`，进度 `25/55`，高速档，磨损 `196/524288`，缓冲 43,744 EU、电池 159,552 EU。重启后 UUID、位置、anchor、所有 36 槽、耐久、EU、档位、进度逐项一致，仍停机且没有驾驶者，见[保存前](before-restart.json)、[重启后](after-restart.json)。

![实际七格盾头与砖砌管壁](seven-final-model.png)

[中文装配和高速档位](assembly-seven.png) · [砖块装配](assembly-bricks.png)

探针模拟容器输入并发送生产驾驶包，没有声称使用物理 W 键或人工长时间驾驶。生产失焦保护保持；自动探针在隔离客户端最后优先级发送租约，避免后台窗口的正常停止包干扰材料／运动测试。初期探针的未同步传送、重复按钮请求、拍摄被岩壁遮挡等问题已修正，最终上表采用成功运行与可见截图。截图模式单独打开已保存世界拍摄，不修改生产 JAR或机内资源。

启动仍有原有 OnlyIn／logoFile 等警告，退出仍出现已知暮色 configuration 阶段访问玩家的排队回包异常。正常保存与 JVM 退出成功，未宣称零错误日志。

## 复现

```sh
export JAVA_HOME=/path/to/jdk-25
./dev check
python3 tools/tunnel_boring_assets.py check
python3 tools/tunnel_boring_runtime_assets.py check
./dev build ic2 -- --offline
./dev test ic2 -- --offline
./dev gametest ic2 -- --offline '-Pic2TestFilter=ic2:boringmachinegametests.*'
./dev gametest ic2 -- --offline
./dev gradle ic2 liningRuntimeManifest --offline --no-configuration-cache \
  -I "$PWD/docs/verification/boring-lining-local27/runtime.init.gradle" \
  -Dlining.runtime.output="$PWD/.local/boring-lining/runtime.json"
python3 docs/verification/boring-lining-local27/jar-tests.py
python3 docs/verification/boring-lining-local27/client-test.py
```

客户端工具需要已解析的锁定运行依赖与历史 local26 ZIP，以收集另外十个已交付 JAR；生产源码构建不依赖旧工作区绝对路径。运行世界、完整日志和测试服务位于忽略的 `.local/boring-lining`。

## 交付与边界

完整包 `Minecraft26.3-Mods-Boring-local27.zip`，只替换 IC2，另外十个 JAR 与 local26 字节相同。按标准流程复制全部 11 个 JAR，移出旧版，无 CMD。旧清单归档 `pack/history/mods-recipebook-local26.lock.json`；ZIP、干净解压、最终客户端 JAR 对照与 SHA-256 见[交付记录](release.json)。

随后复用 `192.168.1.6:8778` 的既有下载监听器，将新包硬链接到 `.local/packaging-lan/public` 并原子更新首页，最新完整包置顶。通过 LAN IP、关闭代理完整下载 52,800,732 字节，HTTP 200，SHA-256 为 `5ac535db607de3679ad891f8a709625d13d33ac704f70f617faf909f5d8a7c31`，与交付 ZIP 一致。首页、独立物流与校验文件的全部链接也为 HTTP 200；[下载记录](download.json)、[页面源](index.html)。入口为 [192.168.1.6:8778](http://192.168.1.6:8778/)，服务 Mac 需保持开机联网，Windows 对端未操作。没有修改公网端口映射或系统防火墙。

Windows 原生、启用光影、多人长期压力、7×7 长距离跨区块与异常崩溃原子保存未验收。原有完整包暮色独立专服问题仍在；独立 IC2 GameTestServer 通过不能替代完整包专服验证。未新增履带或刀盘旋转动画，平滑的是车辆真实移动。电池槽支持范围沿用上一版，没有顺带开放快捷栏充电型电池。
