# 反应堆压力容器与三个接口遮雨修复，local23

2026-11-03，用户授权一起修复压力容器、访问接口、流体接口和红石接口，并检查开启光影是否还漏雨。基线 `179be419`，开始时 `main` 工作区干净。只修改这四种方块的雨雪高度图适配及旧区块兼容，不改反应堆玩法、模型、接口库存或其他模组。

## 最终实现与旧存档

[标签](../../../mods/ic2/src/main/resources/data/minecraft/tags/block/blocks_motion_in_heightmap.json)以 `replace: false` 追加四个 ID。26.3 的 `MOTION_BLOCKING` 高度图及普通雨雪渲染因此识别它们。没有扩大到其他 IC2 方块或其他高度图标签。

只补标签不足以修复已放置的屋顶。本轮先在 local22 的实际客户端创建并保存四种屋顶，换成仅补标签的中间候选后重开同一世界，仍得到高度 150、81 列雨线穿过屋顶的结果，见[中间候选记录](fixed-reopen-vessel.txt)。旧区块存储的高度图没有自动重算。

最终增加[服务端加载校正](../../../mods/ic2/src/main/java/ic2/core/block/reactor/ReactorRoofHeightmaps.java)，从现有 `ChunkEvent.Load` 入口调用：

- 先按区段调色板筛选是否含四种目标方块。没有目标的区段不扫描方块。
- 只扫描当前遮雨高度以上的目标，定向抬高 `MOTION_BLOCKING`，保留更高的已有高度。
- 只有高度实际改变才标记区块待保存。不改方块、方块实体或其他高度图，不请求邻区块，也不发加载票据。
- 已经校正的高度重复加载不变。旧屋顶更新模组并重启后即可生效，不需要拆除重放。

## 构建和回归

设置仓库已有 JDK 25 的 `JAVA_HOME`，复用 `.cache/gradle`。构建前空闲约 30 GiB。

| 命令或场景 | 本轮结果 |
| --- | --- |
| 未补标签时运行 `ic2:reactorroofgametests.*` | [4 项均失败](gametest-old.xml)，石头对照通过，替换为对应 IC2 方块后高度下降 |
| 最终 `./dev gametest ic2 -- '-Pic2TestFilter=ic2:reactorroofgametests.*' '-Pic2TestReport=build/reports/reactor-roof-final.xml' --offline` | [4 项通过](gametest-roof.xml)，覆盖放置、石头替换、模拟旧高度图、加载校正、幂等、保留更高屋顶及拆除恢复 |
| `./dev build ic2 -- --offline` | 完整 assemble 成功 |
| `./dev gametest ic2 -- '-Pic2TestReport=build/reports/full-local23.xml' --offline` | [638 项 IC2 原生回归](gametest-full.xml)，0 失败 |
| `./dev test ic2 -- --offline` | 12 项 JUnit，0 失败，XML 在本目录 |
| `./dev check` | 11049 个 JSON，10 个历史交付模组清单核对通过 |
| `git diff --check`、文档链接检查 | 通过 |

旧版见证针对相同四个高度断言，后续在同四项测试内增加旧高度图和幂等覆盖。完整原生回归来自包含最终旧区块校正的源码。早期仅补标签时的 43 项反应堆报告单独保留为 `gametest-reactor-initial.xml`，不以它代替最终 638 项报告。

## 最终 JAR 的真实客户端验证

隔离目录 `.local/reactor-rain-local23/client`，macOS / Java 25 / Minecraft 26.3 / NeoForge 26.3.0.83。使用当前十模组组合，除 IC2 更新外，其余九个 JAR 沿用此前客户端字节，包括暮色 local6、Iris 1.11.7、Sodium 0.9.3-beta.1 和 TeaCraft 原版 1.4.19。使用此前已验收的 Complementary Reimagined r5.9.3 矿石登记副本，未改光影内容，沿用 `neoforge.disableBlaze3DValidation=true`。

[临时客户端探针](RainClientProbe.java)通过真实集成服务器放置四座 9×9 屋顶，屋顶 Y=154、地面 Y=149，玩家站在其下方；平原群系、白天、正常 `/weather rain`。随后同一世界从 local22 保存退出，升级到最终 JAR 后重开，探针不重新创建屋顶。截图来自实际游戏帧；同步记录客户端和服务端高度、Iris 状态，并调用原版天气提取方法读取雨列边界，没有替换渲染或压低降雨强度。这是自动客户端探针验收，不冒充人工键鼠游玩。

| 屋顶 | local22 光影，屋顶下雨列 | 最终版光影，屋顶下雨列 | 最终截图 |
| --- | --- | --- | --- |
| 压力容器 | 81 | 0 | [截图](final-vessel-shader.jpg) |
| 访问接口 | 81 | 0 | [截图](final-hatch-shader.jpg) |
| 流体接口 | 81 | 0 | [截图](final-fluid-shader.jpg) |
| 红石接口 | 81 | 0 | [截图](final-redstone-shader.jpg) |

每座完整屋顶对应 81 列雨。最终版高度从 150 升至 155，雨列下限不再低于屋顶上表面。四个最终光影样本都为 `active=true`、`fallback=false`、`error=Optional.empty`、降雨强度 1.0；屋顶下实际淋雨为否，屋外为是。屋外保留正常雨线，未全局隐藏降雨。完整读数和断言见 [checks.json](checks.json)。旧版截图在本目录 `old-*-rain.jpg`。

另外关闭光影，在压力容器下分别验证普通透明和 OIT 路径，雨列均为 0、屋外仍下雨，见[普通路径](final-vessel-classic.jpg)及 [OIT 路径](final-vessel-oit.jpg)。重新开启光影后正常保存、退出、停止本任务客户端进程，再用同一最终 JAR 重开相同世界，重新开启降雨，三个接口的旧屋顶仍为 0 列穿透，压力容器中心的客户端和服务端高度也保持 155。

重启核查中，一块压力容器屋顶实际变为空气，出现一列雨线。通过原生 `/execute unless block` 和 `/execute if block ... minecraft:air` 确认缺口位于 `-18 154 1`，不是完整方块漏挡；同时曾观察到角色位置改变。补回后又出现一格实际缺口，最终将本测试角色切换到观察者模式，补齐测试屋顶，重复采样稳定为 0。保留[缺口记录](restart-vessel-rain.txt)和[完整屋顶记录](restart-vessel-stable.txt)，不把物理缺口隐藏为修复通过，也不将其归因于高度图。重启后四种完整屋顶的结果为 `restart-*-shader.txt` 及 `restart-vessel-stable.txt`。

首次探针编译误用旧相机方法名，已按锁定 API 改为 `mainCamera()`。初次强制设置服务器雨量绕过了客户端天气过渡，雨量为 0 的截图未作为验收结果；有效样本全部确认客户端雨量 1.0。日志仍有历史 `OnlyIn` 警告、离线身份的用户信息/Realms 请求失败、第三方版本检查超时及光影未使用属性警告，未称作无错误日志；没有本次新增的遮雨渲染异常。

截图归档仅缩小至 1280×800 并压缩为 JPEG，未调色或生成画面。原 PNG、世界和大日志保留于忽略目录；临时探针不进入生产 JAR，验收后从隔离实例移出并停止本任务客户端。没有操作其他 session 的客户端、服务器或玩家世界。

## 交付与边界

本地替换文件 `.local/releases/ic2-neoforge-26.3.0-local.23.jar`，SHA-256：

```text
b0bf96a3a3fff659b9bd717e8937c772832127bc01f6107caa4a1258cf9d9601
```

构建目录、实际验收客户端和交付副本三者字节一致，JAR 含四个标签项及加载校正类，不含 `rainverification` 探针。退出游戏后移除旧 IC2 JAR，只保留这一版并重新启动。保留现有其他模组及光影。没有替换玩家安装、重打整合包、更新 `pack/mods.lock.json`、公网发布或推送。

2026-11-03 随后按用户要求提供[局域网下载](http://192.168.1.5:8778/ic2-neoforge-26.3.0-local.23.jar)。复用已核实的现有服务 PID 25913，只在其 `.local/iris-lan-public` 目录添加本 JAR 和 SHA-256 旁文件，没有启动新进程或修改其他下载文件。经此 LAN 地址完整 HTTP 下载，200、Content-Length 与下载字节数均为 8,894,790，SHA-256 与最终候选一致，见 [lan-download.json](lan-download.json)。本机 LAN 接口已验证，对端设备尚未实测。保持此 Mac 开机且网络连接正常，IP 变化或重启后需重新核对地址。

用户随后要求不输入长文件名即可下载，已更新[下载首页](http://192.168.1.5:8778/)，将 local23 放在第一项，并列出公开目录现有全部 5 个下载文件，保留旧整合包和矿石更新。只需输入 `192.168.1.5:8778` 后点击第一项。首页源码归档为 [lan-index.html](lan-index.html)，实际通过 LAN 地址核对首页字节及全部 5 个下载链接的 HTTP 200；服务进程未变，未扩大公开目录。

Windows、其他光影、其他 IC2 方块及大量反应堆区块的性能未实测。服务器原生测试通过不代表完整整合包独立专服问题已解决。本次只校正相关高度图，不承诺降级回旧 JAR 后已保存高度图的行为。
