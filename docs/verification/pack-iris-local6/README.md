# 十模组 Iris 兼容包局域网交付

2026-11-03，从 `4eead11a` 开始，工作区干净。用户要求把已修复光影兼容问题的完整整合包托管到局域网。本轮仅打包、校验、启动下载服务并更新交付文档，没有改模组源码或重跑游戏测试。

## 产物

`.local/releases/Minecraft26.3-IC2local21-TFlocal6-Iris.zip`，52,441,308 字节。SHA-256 为 `5ad2aab250357a2ee578cea2c855a2e7aee7b2e00ad1fffebf118115f559381d`。各 JAR 与光影来源见 [artifact.json](artifact.json)，用户说明见 [安装说明](安装说明.md)。

本包十个 JAR 与 [local6 实际客户端验收](../iris-compat-local6/README.md) 的候选字节一致。其中 IC2 local21 及其他六个原有模组与历史八模组包哈希相同，暮色替换为 local6，再加入 Iris 1.11.7、Sodium 0.9.3-beta.1。不含测试探针、开发依赖、缓存、世界、凭据或独立物流模组。保留历史包内各许可、来源及 TeaCraft 说明，补充 Iris LGPL/GPL 条款和来源、Sodium 随包许可。

Complementary Reimagined r5.9.3 的 `License.txt` 第 1.2.d 条不允许直接文件上传再分发，因此 ZIP 不内嵌光影。提供固定 Modrinth 官方下载页面及 [Windows PowerShell 脚本](Install-Shader.ps1)。脚本只操作用户明确指定实例中的 shaderpacks 和 Iris 选择配置，直接下载官方 CDN 文件并校验 SHA-256，拒绝覆盖内容不同的同名 ZIP。此脚本本轮只做静态核对，本机没有 PowerShell，未宣称 Windows 实测。

## 本轮校验

- `./dev check` 通过，10864 个资源 JSON、10 个模组锁定记录。工具原先将数量写死为 8，现改为读取清单数量，保留非空及文件名唯一检查。
- `./dev verify-release .local/releases/Minecraft26.3-IC2local21-TFlocal6-Iris.zip` 通过，10 个 JAR 与更新清单匹配。
- ZIP 和每个 JAR 的 CRC、大小、SHA-256 核对通过；ZIP 中 `SHA256SUMS.txt` 的所有文件逐项核对通过。
- 核对恰好十个顶层模组 JAR，没有旧暮色、旧 Sodium 或探针。
- `git diff --check` 通过。
- 本轮不重复执行构建、JUnit、客户端或保存重启。此前实际世界光影验收及 Windows／专服限制继续见 local6 记录。

## 局域网服务

绑定本机当前 LAN 地址 `192.168.1.5:8778`，下载地址为 <http://192.168.1.5:8778/Minecraft26.3-IC2local21-TFlocal6-Iris.zip>。服务只开放 `.local/iris-lan-public`，其中有 ZIP、SHA-256 旁文件和下载首页，没有开放源码仓库或测试目录。

本机通过上述 LAN 地址实际完整 HTTP 下载，HTTP 200、Content-Length 及实际下载字节均为 52,441,308，SHA-256 一致，见 [lan-download.json](lan-download.json)。这证明服务正在本机 LAN 接口工作，尚未从 Windows 对端实测连通。

服务 PID、启动地址和目录在 `.local/iris-lan-build/server.json`，访问日志在同目录 `http.log`。本次启动 PID 为 25913，使用独立进程组保持服务运行。需保持此 Mac 开机且网络连接正常；IP 变化或重启后重新核对。没有停止或改动其他已有服务，没有做公网发布或端口映射。

历史 local21 清单原样保存在 `pack/history/mods-local21.lock.json`，当前 `pack/mods.lock.json` 更新为本次十模组包。历史 ZIP 保留。
