# local26 局域网下载

2026-11-05，用户授权托管最新完整包。基线为 `2026-11-05, chore(release): package recipe discovery fixes in local26`，定位提交 `5867d83a`，开工时工作区干净。本次只更新下载页和托管记录，不改生产 JAR、ZIP 或锁定清单。

下载首页：[http://192.168.1.6:8778/](http://192.168.1.6:8778/)。首页将完整十一模组 `Minecraft26.3-Mods-RecipeBook-local26.zip` 置顶，同时提供独立物流 local4 JAR 与 SHA-256 文件。只需输入 IP 与端口即可点选下载，不要求手输文件名。安装为移出同模组旧版后复制全部 11 个 JAR，无 CMD。

现场 `en0` 为 `192.168.1.6`。复用现有 PID 35428、绑定 `192.168.1.6:8778` 的静态下载服务，公共目录 `.local/packaging-lan/public`，未重启或停止其他进程。新产物使用硬链接，首页原子替换。保留已经公开的旧版产物以兼容旧链接，首页只推荐最新完整包；页面源见 [index.html](index.html)。服务日志、当前产物信息仍在 `.local/packaging-lan/http.log`、`server.json`。

先执行 `./dev verify-release .local/releases/Minecraft26.3-Mods-RecipeBook-local26.zip`，全部 11 个 JAR 和 ZIP 校验通过。随后关闭 HTTP 客户端代理，通过本机 LAN 地址完整下载首页全部链接，均为 HTTP 200：

| 产物 | 完整下载字节数 | SHA-256 |
| --- | ---: | --- |
| 完整十一模组包 local26 | 52,771,264 | `660722ec86ed160821c87604e181f6de5ae0dad96dd2d3f788b877582ab83c37` |
| 独立物流 local4 | 169,917 | `4b4e3b7357b52b0f0d53b58850c44be3a5cc5c75b9d4b6d0f05d87b2f4a735e9` |

包和独立 JAR 的下载字节、哈希与已验收产物一致，校验文件也包含相同值。详细请求和实际核查时间见 [download.json](download.json)。

验证来自提供服务的 Mac，经 LAN IP 访问；Windows 对端尚未操作。提供下载的电脑需保持开机并连接同一局域网，IP 变更后重新核实地址。没有修改路由器、系统防火墙或公网端口映射。游戏功能验证沿用 [local26 记录](../recipe-discovery-local26/README.md)，本轮不重复运行游戏测试。
