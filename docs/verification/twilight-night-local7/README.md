# 暮色 local7：固定夜间视觉参数

2026-11-10。用户授权优先在暮色自身修复错误的白天光照，不修改光影原包，不改 IC2 夜视仪和平衡；复杂或侵入式适配另议。本次基线为 `75547483`，工作树另有 IC2 local31 等未提交内容，不纳入本次提交。

## 改动与适用范围

暮色维度新增两个原版视觉属性：太阳角 180°、月亮角 0°，即太阳在地平线以下、月亮在上方。同步修改数据生成器与生成 JSON，版本升为 `4.9-local.7`。没有新增运行时 Java 挂钩、Mixin、Iris/IC2 依赖，也没有修改官方光影 ZIP。

实际天空光等级仍为 9，天空光衰减、刷怪条件、原生天空/天气渲染、世界时钟及夜视仪规则保留。黑暗森林进度惩罚没有改动。此次不提高全局亮度、不赋予夜视，也不保证所有洞穴都明亮。

原版 Reimagined r5.9.3 开启实时阴影时，经 Iris 1.11.7 读取太阳角，从错误的固定正午切到固定夜间照明。夜间仍有月光和树木投影，目标不是消除所有阴影。

**已知限制：关闭实时阴影，即 SHADOW_QUALITY=-1，Reimagined 改读 worldTime。Iris 1.11.7 对固定时间维度把 worldTime 写死为 0；补视觉角度无法覆盖这一分支。** 没有为此改暮色固定时间标记、强行冻结服务器时钟或注入 Iris，也没有修改光影源代码。当前候选的支持范围是开启实时阴影的路径；不能宣传成所有光影设置已完全修复。若必须支持关闭阴影的模式，应另讨论 Iris 修复或可选兼容层。

## 根因与实际观察

原版角度默认值为 0°。此前暮色只有定制天空，没有声明太阳/月亮角，Iris 输出 sunAngle=0.25，isDay=true。local7 输出 sunAngle=0.75，isDay=false。光影使用主世界夜间公式，避免白天直射光与暮色暗天空环境光的组合。

| 同位置原版光影 | local6 | local7 |
| --- | --- | --- |
| sunAngle / Iris isDay | 0.25 / true | 0.75 / false |
| 逻辑天空衰减 skyDarken | 6 | 6 |
| 观察 | 地面明亮、树影接近黑色 | 夜间色调，树影仍存在但反差减弱 |

| 修复前 | 修复后 |
| --- | --- |
| ![修复前](before-night-shader.png) | ![修复后](after-night-shader.png) |

[关闭光影的旧版画面](before-night-vanilla.png)与[候选画面](after-night-vanilla.png)也已检查，保留原生暮色天空与地面照明。截图未调整曝光或颜色。

十三个生产模组的基线均按当前 Biome-local31 锁逐个校验 SHA-256。候选只替换暮色，另装临时验证探针；探针不进入生产 JAR。对照使用相同种子、同一暮色维度坐标、固定草地方台及树冠，记录原生属性、Iris 状态及截图。场景是隔离测试世界，不是玩家存档；此处人工树冠便于排除地形、相机和遮挡差异。

第一次旧版测试的探针先传送后造平台，玩家落到地面，因此只保留为旧版参数见证，不作为同位置画面对照。修正测试脚本后重新运行旧版场景。初次记录仍留在 `.local/iris-audit/night-before`。

## 验证

- `./dev gradle twilightforest runClientData --offline`：通过；审核输出与旧资源的差异仅为两个视觉角度，再同步该单个 JSON。
- `./dev build twilightforest -- --offline`：完整构建通过。
- `./dev test twilightforest -- --offline -I .local/iris-audit/central-first.gradle`：85 项，0 失败。
- `./dev test validation -- --offline -I .local/iris-audit/central-first.gradle`：72 项，0 失败。
- `./dev check`：11357 个 JSON、13 个已交付模组清单校验通过。
- 十三模组客户端：候选实际进入暮色，原包启用、无 Iris fallback、无 stored error；夜间角度正确。关闭光影及重新启用后角度仍正确，返回主世界恢复主世界角度。暮色 skyDarken 仍为 6。
- 不安装 IC2 的客户端：仅暮色 local7、Iris、Sodium 与测试探针，进入暮色正常，视觉角度为夜间。此轮专门将实时阴影关闭，实测 `worldTime=0` 且呈现[橙色清晨画面](no-shadows.png)，确认这一限制真实存在，而非仅凭源码猜测。此图不是通过的夜间画面。

原始参数见 `before-night-shader.txt`、`after-night-shader.txt`、`after-night-reloaded.txt`、`after-overworld-return.txt` 和 `no-shadows-night-shader.txt`。各轮实际 JAR 列表及哈希单独保存。生产外层 JAR 的运行类字节未变，嵌入 ASM 的差异仅版本 manifest，详见 `artifacts.json`。

构建使用仓库已有 Java 25，命令需设置相应 JAVA_HOME。首次未设置时入口正确拒绝 Java 21，随后用已有 Java 25 完成。JUnit 使用既有 Maven Central/本地 launcher 临时配置，无生产构建文件变更。日志、测试计数与产物哈希保存在本目录。

保存退出仍记录此前已知的 `travellers_wings_state` configuration 阶段访问玩家异常，旧版和候选均有；保存和退出完成，不宣称日志完全无错误。本次未修该独立问题。

## 产物与安装

构建产物为 `mods/twilightforest/build/libs/twilightforest-26.3-4.9-local.7-universal.jar`，另提供 `.local/releases/twilightforest-26.3-4.9-local.7-universal.jar`。退出游戏，移出旧暮色 JAR，放入此 universal JAR。官方光影 ZIP 保持不变，Reimagined 的实时阴影保持开启。此改动在维度数据中，联机时由服务器提供，不能把它宣传成旧服务器上仅客户端换 JAR 就会生效的补丁。

没有更新完整整合包或 `pack/mods.lock.json`，已交付 local31 包保持原样。未测试 Windows、用户实际 Unbound/其他版本、全部自然群系、Boss/进度流程及多人长期运行；当前仍保留暮色专服既有问题，不宣称完整包专服已可用。
