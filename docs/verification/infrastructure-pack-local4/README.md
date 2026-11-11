# Infrastructure local4 完整整合包

2026-11-10。完整包 `Minecraft26.3-Mods-Infrastructure-local4.zip`，共 14 个生产 JAR，71,294,698 字节，SHA-256 `e6bbaf198788f85a5f82ae1eeda0385950431e86d08f04077c04523522f72898`。

[局域网下载首页](http://192.168.1.6:8778/) · [完整包](http://192.168.1.6:8778/Minecraft26.3-Mods-Infrastructure-local4.zip) · [安装说明](install.md)

本次从最新已验收的 Infrastructure-local3 完整包升级基建扩展至 local4，其他 13 个生产 JAR 字节不变，包括 IC2 local31、暮色 local7、客户端助手 local1、唱片 local5、打包 local3、TeaCraft local.3 及既有辅助模组。各工程的当前版本已核对，未把其他 Session 尚未验收的工作树差异当成新版重新构建。独立物流仍单独交付。

local4 支持跳过原版基岩继续清缝、六向主动出货、默认关闭的废料样本清单和两页界面。源提交 `4e1c033f`，扩展源码与许可随包提供。130 项源码与最终 JAR 回归，完整十四模组的 GUI／物品输入、基岩下方矿物收集、堵塞守恒和正常 JVM 保存重启通过。见 [功能验收](../quarry-operations-local4/README.md)。

[打包脚本](package.py)验证以下内容：

- 14 个 JAR 与本轮实际客户端清单逐一一致，13 个继承模组与上包哈希一致。
- ZIP 及各 JAR 可完整读取，测试探针不在包内，无玩家存档、CMD 或 PowerShell。
- 解压到中文路径并将 14 个 JAR 复制到干净实例 mods，数量及哈希一致。
- `./dev verify-release` 通过，见 [结果](release-check.txt)。

复用已有 LAN 服务，将新包放在首页首个下载位置；旧包和独立物流链接保留。实际通过 LAN 地址完整下载新旧完整包、单独 JAR、校验文件与首页，逐字节一致。见 [HTTP 验证](download.json)、[托管脚本](publish-local.py)与[首页快照](index.html)。前一锁原样归档 `pack/history/mods-infrastructure-local3.lock.json`。

Windows 原生界面、远程多人长期运行、全部第三方库存及强杀时的跨区块原子保存未验收；暮色独立专服既有边界未改变。本机 LAN 下载通过不等于已经验证其他玩家设备的网络连通。
