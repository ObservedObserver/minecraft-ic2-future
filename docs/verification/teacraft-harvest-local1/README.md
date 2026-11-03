# TeaCraft 成熟茶树右键修复 local1

2026-11-03。开始于 `main` 的 `bb0e7555`，工作树干净。用户授权修复成熟树右键采茶，并验证剪刀分枝不受影响。未修改玩家实例、玩家世界、其他模组或历史交付清单。

## 最终修改

TeaCraft `1.4.19-local.1` 的唯一生产 Java 行为改动在 `TeaBushBlock.useItemOn`：非剪刀返回值由 `PASS` 改为 `TRY_WITH_EMPTY_HAND`。Minecraft 客户端与服务端都先经过此方法，即使空手也是如此；此返回值让主手继续进入 `useWithoutItem` 采叶方法。

成熟剪刀分枝与未成熟剪刀拒绝分支原样保留。采叶数量、鲜叶产地组件、成熟时间、配方、注册 ID、存档字段均未改动。已有成熟树可直接使用修复入口，无需重新种植或生成世界。

为避免以覆盖旧 JAR 代替完整维护，正式引入锁定上游 `cc4bc481463ebf3a497dfdec388a810e3e473605` 的 NeoForge 26.3 工程到 `mods/teacraft`，来源逐文件哈希见 [teacraft.json](../../provenance/teacraft.json)。使用仓库统一 Gradle 9.2.1、Java 25 与 NeoForge 26.3.0.83 完整编译。保留原作者与自定义非商业许可，并修正上游模组元数据误标为 MIT 的许可文本，生产 JAR 内附 LICENSE。

与原交付 JAR 比较，289 个源资源全部存在，除模组元数据的版本／平台下界／许可文本外，其余 288 个资源字节一致。上游其他生产 Java 文件字节保持原样。原工程的工具脚本不作为当前构建依赖。`./dev` 增加 teacraft 工程及测试报告保护；静态 JSON 检查支持上游已有的 UTF-8 BOM，不改资源字节。

目录级 `.gitattributes` 接受上游 CRLF；未改动的上游 `TeaSelfCheck.java` 原有 13 处行末空格保留并单独标注，不以全树格式化改变来源字节。新增代码和文档仍检查行末空白。

## 验证

设置本仓库现有 JDK 25 为 `JAVA_HOME`，使用默认共享 `.cache/gradle`。开始时约有 31 GiB 空闲空间。

| 层次 | 实际命令／入口 | 结果 |
| --- | --- | --- |
| 完整源码构建 | `./dev build teacraft -- --offline`；随后 `./dev gradle teacraft assemble gameTestJar printRuntimeClasspath --offline` | 成功，最终候选含许可，无新增测试模组类 |
| 原生回归 | `./dev gametest teacraft -- --offline` | XML 中 13 项 `teacraft:*`，0 失败 |
| 同套旧版见证 | 将原哈希一致的 1.4.19 JAR 与单独的 gameTest JAR 放入隔离目录，运行 `net.neoforged.fml.startup.GameTestServer --tests teacraft:* --report …` | 3 个采叶用例失败，其余 10 项通过，见 [old-native.xml](old-native.xml) |
| 最终 JAR 回归 | 同一原生测试入口，仅替换 TeaCraft 为最终 local1 JAR | 13 项全通过，见 [final-native.xml](final-native.xml) |
| 真实客户端输入 | 最终候选替换原十模组搭配中的 TeaCraft，CUA 鼠标右键游戏窗口，经过客户端预测与生产网络 | 成熟树空手得到 3 片鲜叶，树龄 3 → 2；再将测试树设回成熟，剪刀右键得到 2 棵苗，树龄 3 → 0，剪刀消耗 1 耐久 |
| 保存关闭重启 | 自动正常保存退出并关闭 JVM，再启动同候选，打开同世界核对 | 3 片鲜叶、2 棵苗、剪刀 1 点损伤、幼苗树龄均保留；倒计时从 134399 继续到 134258 |
| 静态检查 | `./dev check`；`git diff --check`；JAR 资源／哈希与报告核对 | 通过，静态检查解析 11048 个 JSON |

13 项原生用例位于独立 `src/gameTest`，不打入生产 JAR。全部经 `ServerPlayerGameMode.useItemOn` 分发，覆盖成熟空手、手持木棍、背包满时采叶掉落、主副手剪刀、背包满时分枝掉落、剪刀最后一点耐久、三个未成熟阶段的空手和剪刀行为。检查实际产物、鲜叶产地组件、原手持物／填充物保留、重新计时及立即重复点击不复制、不额外扣耐久。

## 客户端证据与边界

实际测试使用 Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25.0.1 / macOS，包含 IC2 local21、暮色 local6、Iris 1.11.7、Sodium 0.9.3-beta.1、JEI、Xaero 两模组、IPN 与 libIPN。十个生产 JAR 的字节与哈希见 [artifact.json](artifact.json)，只有 TeaCraft 相对历史交付改变。没有额外安装 Complementary，本轮验证采叶交互，不作光影验收结论。

测试探针 [TeaClientProbe.java](TeaClientProbe.java) 只负责建立隔离场景、记录服务端产物和状态、保存退出与重载检查；没有替代生产交互方法。两次右键由 CUA 实际鼠标输入发出。树的成熟状态由探针预设，未重新等待自然成熟一整轮。产物与倒计时见 [client-result.json](client-result.json) 和 [restart-result.json](restart-result.json)。最终客户端截图原件保留在 `.local/teacraft-harvest-local1/client-input/screenshots/`，报告保留成熟 HUD 的 [harvest-ready.png](harvest-ready.png)。

验收准备曾因直接 Java 启动缺少可定位的 macOS 应用窗口而超时；改用标准 jpackage 启动器。早期探针在加载提示处理期间打开世界，出现锁失效；改为等待标题界面后再创建新隔离世界。第一轮操作探针装备剪刀时覆盖了快捷栏鲜叶，这属于测试夹具问题；已改为先移到背包再装备，并用新世界重跑两次鼠标操作及保存重启。上述准备过程不作为最终验收通过证据，未修改生产逻辑或玩家存档。原始日志、失败报告和临时世界均在本任务忽略目录内。

未执行 Windows、远程多人、长期游玩、茶叶全部加工链回归；未把 TeaCraft 单模组专服回归解释为完整整合包专服可用，也未宣称完整整合环境日志没有已有异常。未运行无关 IC2／暮色全套测试。

## 交付

修复版为 `.local/releases/teacraft-harvest-local1/tea-craft-neoforge-26.3-1.4.19-local.1.jar`，808388 字节。

```text
087d2c30608cc9f0622808ea006fe3de44a6f4b569ed9300ac0341c3ce8ed510
```

同目录附安装说明、原许可与 SHA256SUMS。退出游戏，将旧 TeaCraft JAR 移出实例 `mods`，再放入修复版，同一实例只留一个 TeaCraft。历史整合包 ZIP 与 `pack/mods.lock.json` 未改变，未推送或托管。本任务创建的客户端及专服已关闭，新增探针未进入交付 JAR。
