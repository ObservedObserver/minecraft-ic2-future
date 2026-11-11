# Infrastructure local3 完整试玩包

2026-11-10。Minecraft 26.3、NeoForge 26.3.0.83、Java 25。完整包 `Minecraft26.3-Mods-Infrastructure-local3.zip`，共 14 个生产 JAR。文件大小 71,281,353 字节，SHA-256 为 `a91f5f2748399c717266b45d99f99387e99d7e0ef5eee388842d1b04a8f4fd35`。通过既有服务托管，历史包仍可下载。 [局域网首页](http://192.168.1.6:8778/) · [直接下载](http://192.168.1.6:8778/Minecraft26.3-Mods-Infrastructure-local3.zip)

从 Utilities-local1 更新 IC2 Infrastructure 至 local3。爆破矿机支持独立 3×3 与矩形轨道开挖。盾构机前进时可处理阻挡的普通生物，并继续保护玩家、命名生物和宠物。其余 13 个 JAR 字节与上个完整包一致，包含 IC2 local31、暮色 local7、助手 local1、唱片 local5、打包 local3 和 TeaCraft local.3。独立物流沿用单独下载。 [安装说明](install.md) · [爆破矿机搭建](../../design/blast-quarry/implementation.md) · [盾构机实体处理](../../design/boring-contact.md)

- 包内 14 个生产 JAR 与此前 local3 客户端的清单逐一匹配。该次实机用单独探针验证了命名鱼保护、普通鱼阻挡解除、两格水下推进、11/40 半程保存重启及续行。扩展最终 JAR 已与 IC2 local31 跑过 120 项原生测试。 [实机与回归记录](../boring-contact-local3/README.md)
- 本次重打包检查了 ZIP 和各 JAR 完整性、中文路径解压、复制到干净 `mods` 的文件数量和哈希。扩展的许可证和 `77270ec4` 对应源码随包提供，测试探针不随包分发。用解压后的源码和包内 IC2 local31 构建成功，所得扩展 JAR 的 139 个文件条目与发版 JAR 内容逐一一致。 [打包脚本](package.py)
- 从 LAN 地址完整下载新旧整合包和独立扩展更新包，校对字节数与 SHA-256，确认首页首个下载链接指向新包。 [HTTP 验证](download.json)

前一锁原样归档为 `pack/history/mods-utilities-local1.lock.json`。本轮没有重跑游戏流程，Windows 原生和其他局域网设备的访问由玩家实测。暮色独立专服启动及退出阶段网络包异常仍见[已知问题](../../known-issues.md)。
