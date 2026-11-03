# 完整十模组整合包 local23

2026-11-03，基线 `38af3e24`，开始时工作区干净。用户明确要求以后永远优先完整整合包，避免只更新 IC2 却漏掉已完成的茶工艺修复。此偏好已写入 `AGENTS.md` 和发布流程。本次不改模组源码、不重新构建已定稿 JAR，统一打包并验证组合。

## 包含内容与安装

本包一次包含 IC2 `26.3.0-local.23`、TeaCraft `1.4.19-local.1`、暮色 `4.9-local.6`、Iris `1.11.7`、Sodium `0.9.3-beta.1`、JEI `31.16.0.90`、Xaero 小地图 `26.6.1`、世界地图 `1.47.1`、IPN `2.3.8`、libIPN `6.9.0`。

相对此前十模组光影包，只改变 IC2 和 TeaCraft，其余八个 JAR 字节一致。包含 IC2 无线光束、显示稳定、压力容器及三个接口遮雨，以及成熟茶树空手采叶等累计修复。不自动加入尚未纳入整合包的独立物流试玩模组。

按[安装说明](安装说明.md)一次放入完整 `mods` 文件夹，旧实例先将旧 `mods` 整体移出留作备份，避免合并产生重复版本。保留世界、配置和已安装的光影。无需再另下 IC2 或茶工艺补丁。

包内保留所有原许可、署名和来源，TeaCraft 明确标为原非商业许可下的本地维护版。提供已确认的矿石发光安装脚本与说明，Complementary 因许可不直接内嵌；已有光影配置无需重新处理。Windows PowerShell 工具仍只做静态核对，未在 Windows 实机执行。

## 本轮组合验收

隔离目录 `.local/pack-local23/client`，Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25 / macOS，十个生产 JAR 与完整 ZIP 逐字节匹配，另加不进入交付包的[临时探针](PackClientProbe.java)。沿用此前验收环境的 `neoforge.disableBlaze3DValidation=true` 和 Complementary Reimagined r5.9.3 矿石登记副本。

- 通过实际集成服务器的 `ServerPlayerGameMode.useItemOn` 分发成熟茶树空手采叶及剪刀分枝，不直接调用采叶方法。本次得到 1 片鲜叶、2 棵茶苗、剪刀消耗 1 耐久，树龄从成熟依次变为 2、0。
- 四种 9×9 反应堆外壳屋顶在启用光影时均有 81 列雨位于屋顶以上，落到屋顶以下的列数为 0；屋外仍下雨，客户端雨量 1.0。Iris `active=true`、`fallback=false`、无 stored error。
- 关闭光影后红石接口屋顶仍正常遮雨，再开启光影正常保存退出。
- 停止本任务客户端进程，用相同十个 JAR 重开同一世界，鲜叶、茶苗、剪刀耐久和树龄保持，成熟倒计时继续；光影下压力容器高度保持 155，屋顶以下雨列为 0，屋外仍下雨。

见[组合检查汇总](client-checks.json)、[采叶与分枝结果](tea-result.json)、[重启结果](tea-restart.json)，截图和各场景读数保存在本目录。这是自动客户端探针验收，茶树交互从原生服务端入口分发，本轮没有重复人工鼠标输入或生产网络输入测试。

首次准备限定探针必须等到 `TitleScreen`，当前界面下未能自动进入世界；移除该额外条件后，使用此前已验证的加载等待方式建立新世界，后续正常启动和重启。日志仍包含历史 OnlyIn、离线身份请求失败和第三方版本检查警告，未作为完全无错误日志。临时探针已从实例移出，自己的客户端已停止，未动其他 session 的进程或玩家存档。

本轮没有重复跑模组全套构建和回归，使用已交付且哈希一致的最终 JAR。原先 IC2 local23 的 638 项 GameTests / 12 项 JUnit 见[修复记录](../reactor-rain-local23/README.md)，TeaCraft 的 13 项原生交互、实际鼠标及保存重启见[local1 记录](../teacraft-harvest-local1/README.md)。本次组合检查不能替代 Windows、其他光影、完整 Boss 流程或完整整合包独立专服验收。

## 产物与局域网

`.local/releases/Minecraft26.3-Full-local23.zip`，52,510,652 字节，SHA-256：

```text
c6d5178800282672486d058755d3b793a54272a19f10f9f220f76f1761a1e5c2
```

[artifact.json](artifact.json)记录十个 JAR。由[打包脚本](package.py)从此前完整包保留许可与说明，替换两种已验证 JAR 并重新生成 manifest 与所有文件的 SHA256SUMS。ZIP、十个内嵌 JAR 的 CRC 和所有随包文件哈希通过；恰好十个模组，无旧 IC2、旧茶工艺、测试探针、世界、缓存或光影文件。

`./dev verify-release .local/releases/Minecraft26.3-Full-local23.zip` 和解压后 `mods` 目录核对均通过；`./dev check`、链接检查及 `git diff --check` 通过。当前 `pack/mods.lock.json` 更新，原十模组 local21 清单完整归档到 `pack/history/mods-iris-local21.lock.json`，旧 ZIP 不变。

用户只需在浏览器输入 **`192.168.1.5:8778`**，点击首页第一项“最新完整整合包”。[首页源码](lan-index.html)列出全部 7 个现有下载文件，新完整包置顶，单文件仅作附加下载。根页面及全部链接已核对 HTTP 200；通过 LAN 地址实际完整下载整包，字节数与 SHA-256 一致，见[下载校验](lan-download.json)。这证明本机 LAN 接口可用，对端设备未实测。

复用现有服务 PID 25913，仅在 `.local/iris-lan-public` 增加完整 ZIP 和校验旁文件并更新首页；未启动新服务、未公开其他目录或做公网映射。需保持这台 Mac 开机且联网，IP 变化或重启后重新核对。未替用户实际安装或修改玩家世界，未推送或公网发布。
