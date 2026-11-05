# 打包模组 local2：自动化、像素材质和界面

日期：2026-11-04。基线 `5522b7ca`，Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25。用户授权新增漏斗打包／拆包工作站，并指定 Claude Opus 5.5 重做像素材质与 UI。当前功能说明见[模组 README](../../../mods/packaging/README.md)与[自动化设计](../../design/packaging/automation.md)。

## 本次实现

新增无电打包台与拆包台。打包台顶部进物资、侧面进空壳、底部出封箱；木壳 8 组、铁壳 16 组满批自动封装，尾料可手动封箱。拆包台先把一箱全部转为散装缓冲，壳消耗，前一箱排完才打开下一箱。堵塞等待、精确组件匹配、事务回滚、拆除掉落与保存均保留物品数量。

机器菜单独立于默认玩家背包，打包台只有“立即封箱”和“取回”；内部物品有只读样本预览。手持菜单删掉数字输入和增减控件，选物品后直接封装容量内的最大数量。木箱、铁箱和工作站为新的 16×16 像素贴图，12×12 大标签与展示框图标比例保留。

## Claude 子代理

通过本机 Claude Code 2.1.296 的自定义 `packaging_artist` subagent，在独立 worktree 运行 `--model claude-opus-5-5`。请求实际返回 canonical model `claude-opus-5-5`、provider `firstParty`；见[调用记录](../../design/packaging/art-v3/model.json)。子代理交付确定性 Pillow 生成器、两个界面类和[美术说明](../../design/packaging/art-v3/README.md)，没有运行构建或游戏。主任务负责合入、当前 API 适配、只读样本预览、翻译、功能实现和以下验收。

## 构建与原生回归

完整源码构建通过，`./dev gametest packaging` 执行 **56 项 packaging 用例**。最后加入只读样本后重新构建生产 JAR 与测试 JAR，以独立 NeoForge GameTestServer 再执行同一组，**56 通过、0 失败**，见[最终生产 JAR XML](gametest-final-jar.xml)。这些不是 112 个不同用例。

原有 32 项保留；新增 24 项覆盖两档满箱、16 堆叠物品、尾料、完整拆包、三面能力、嵌套事务回滚、组件区分、缺壳、堵塞恢复、下一箱排队、缓冲上限、背包不足取回、序列化、破坏守恒、比较器原生入口、真实原版漏斗、Shift 槽位、只读样本不可取、过期菜单和两种配方。生产 JAR 不含测试和探针。

```sh
./dev build packaging
./dev gametest packaging
./dev gradle packaging assemble gameTestJar packagingRuntimeManifest \
  -I "$PWD/docs/verification/packaging-local2/runtime.init.gradle" \
  -Dpackaging.runtime.output="$PWD/.local/packaging-local2/runtime.json"
python3 docs/verification/packaging-local2/jar-tests.py
python3 tools/packaging_assets.py check
./dev check
git diff --check
```

脚本复用了本机 Java 25；其他环境需调整 JDK 路径。资源检查为 50 文件、19 贴图；模型每面仅一个立方体面，无叠加面。`./dev check` 同时检查全仓 JSON 和锁定清单。

最终 JAR 测试第一次抓到了旧 local1 测试 JAR 残留：只执行 32 项，数量断言拒绝通过。脚本已改为精确复制 local2 生产与测试 JAR，并清理本任务测试目录中旧包装 JAR，重跑为 56。其他过程中修正了旧 `codec()` override、事务 API、比较器新签名和测试探针 resize API；不将失败构建算成通过。

## 完整十一模组客户端

在全新隔离实例直接复制 11 个 JAR，未借助安装脚本、资源包或模组配置。只设置测试语言、窗口和视距；临时客户端探针不进入发行包。macOS ARM64 实际 Minecraft 客户端加载 Iris、Sodium、JEI、IPN、IC2、暮色等完整组合。当前截图为默认渲染、未启用光影。

探针通过真实 `useItem/useItemOn`、屏幕鼠标处理和生产网络菜单事件操作，不是人工鼠标验收。机器物资注入／构造测试场景由服务端探针完成；自动化场景的搬运、封装和拆包由真实漏斗与游戏 tick 执行。

| 检查 | 结果 |
| --- | --- |
| 手持木／铁箱 | 670 圆石封 512、余 158；铁箱封 1,024。两档拆回原总数。满背包拒绝，腾出空间恢复。见 [木箱](packed-0.json)、[铁箱](packed-1.json)、[容量不足](full-rejected.json) |
| 机器实际点击 | 23 煤经普通鼠标槽位放入，等待、点尾料封箱、拿出封箱、投进拆包台，恢复 23 煤，只消耗一壳；再验证取回。见[收集](station-collected.json)、[封箱](station-tail.json)、[循环后](station-cycle.json)、[取回](station-reclaimed.json) |
| 连续漏斗 | 顶部箱子 512 圆石、侧面 2 空木壳，成品箱得到一箱 512，机器留 1 壳。拆包线按序处理 1,024 煤和 65 泥土，均完整进入下方箱子。见[最终数量](automation-drained.json) |
| 真正保存与 JVM 重启 | 打包缓冲 123 个改名煤及 2 铁壳；拆包缓冲 960 煤、出口 64 煤、排队中 65 泥土封箱；正常退出并重新启动后逐项一致。见[保存前](before-restart.json)、[重启后](after-restart.json)。随后通过按钮取回 123 煤，名称保持，见[取回](restart-reclaim.json) |
| UI／资源 | 中文 GUI scale 2/3/4、中英文机器菜单与物品预览检查；大标签仍与原版展示框接近。资源重载截图等待加载遮罩结束 |

连续测试使用原生 `tick sprint 18000` 加速，但没有替换漏斗搬运代码。脚本最初因中文结束消息匹配错误等待超时；改为观察本轮日志新增内容后重跑通过。新增样本预览后，使用最终 JAR 重跑手持、机器点击、连续漏斗和一次保存退出／重启；所有归档机器记录对应最终版本。

![新版打包台界面](station-collected.png)

![机器与新版货箱](stations-art.png)

[手持简化界面](pack-menu-0.png) · [拆包堵塞提示](station-blocked.png) · [英文界面](station-english.png) · [漏斗场景](hopper-automation.png) · [标签对照](labels-frame-comparison.png) · [缩放 2](station-scale-2.png) · [缩放 4](station-scale-4.png)

## 交付与边界

完整包 `Minecraft26.3-Mods-Packaging-local2.zip`，独立选项 `packaging-neoforge-26.3.0-local.2.jar`。安装只需复制 `mods` 内全部 JAR，移出同一模组旧版。完整包保留其他十个 JAR 的字节与许可，未加入独立物流试玩模组，不要求 CMD、PowerShell 或附加资源。光影继续单独管理。

[交付记录](release.json)记录字节数、SHA-256、源码提交、11 个最终安装文件，以及与客户端／原生测试的 JAR 一致性。最终 ZIP 重新解压、复制到空中文路径实例，仅 11 个 JAR；探针、测试 JAR、存档和构建缓存均不入包。旧清单归档 `pack/history/mods-packaging-local1.lock.json`。本轮本地交付，不开启局域网服务、不推送远端。

Windows 原生客户端未测；本轮未测启用光影后的新材质。多人长期压力、任意第三方管道／保护插件、大仓库性能及跨区块崩溃原子性仍未承诺。没有修改旧货箱组件格式，新增工作站支持正常保存；工作站拆除掉出剩余物资，不能带内容搬运。专属拆箱粒子和音效尚未加入。完整包仍受既有暮色独立专服问题限制，单模组原生服务器测试不能代表完整包专服通过。未重跑无关 IC2／暮色完整回归。
