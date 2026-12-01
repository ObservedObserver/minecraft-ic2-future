# 唱片 local5 完整整合包与局域网交付

2026-11-06。将已验收的唱片 local5 加入 Infrastructure-local1 完整包，共 13 个 JAR。IC2 local29、可选 IC2 Infrastructure local1 及其余十个旧 JAR 均与上一完整包字节一致。独立物流继续单独交付。

## 内容与安装

`Minecraft26.3-Mods-Music-local5.zip`：69,970,593 字节，约 70.0 MB / 66.7 MiB。

SHA-256：`1c129c47f5aeee14c11609c77245a3f02f4578023543768ccbe478862e8265fe`。

唱片模组保持 `26.3.0-local.5`，内置八首完整曲目。《swim (Cover)》《壱雫空》二级、各 2 票；《春日影 (MyGO!!!!! ver.)》三级、4 票；其余五首一级、各 1 票。村民二级开放全部曲目，64 绿宝石换 1 门票。原始 [local5 验收](../music-tiers-local5/README.md) 保留。

退出游戏并移出同一模组旧版 JAR，将包内 `mods` 的 13 个 JAR 复制到实例 `mods`。不需要基建载具时可省略扩展 JAR，剩余 12 个照常安装。保留玩家存档与原配置，无 CMD 或额外音频安装步骤。光影单独管理。

包内保留之前所有组件的许可、署名和说明，另加唱片使用说明、曲目来源署名。没有加入开发世界、测试探针或游戏凭据。源码工作树尚未提交，因此发布清单的 source_commit 为 null，另保留上一包基础提交，不把旧提交标成唱片源码提交。

## 文件核对

`package.py` 验证旧 ZIP 整体哈希、全部十二个旧 JAR 和 local5 已验收 JAR，再创建新包。新包通过 ZIP 完整性检查、全部 JAR 内部校验、中文目录干净解压与复制安装检查。详细文件名、大小和哈希见 [release.json](release.json)。

`pack/mods.lock.json` 更新为本包，原清单归档到 `pack/history/mods-infrastructure-local1.lock.json`。旧 ZIP 保持原样。本轮顺便把新清单 mod_count 正确设为 13，旧归档不修改。

## 完整组合客户端验证

`client.py` 从最终 ZIP 直接取出 13 个 JAR，逐个核对哈希，再增加独立验证探针；实际使用列表见 [client-mods.json](client-mods.json)。测试世界隔离在 `.local/music-pack-local5/client`。

- 十三个实际交付 JAR 一起启动，包含 Iris/Sodium、暮色、IC2 与基建扩展；未启用额外光影包。
- 实际唱片商一级提供门票和设备。以 832 绿宝石购买 13 张门票，在二级商人处逐首购买全部八张唱片，按 2、2、4、1、1、1、1、1 共消耗 13 张门票，所有输出与使用次数一致。
- 正常保存、完全退出 JVM 后重启，对照玩家库存、村民经验、全部 11 项交易的价格与使用次数。
- 重启后将三首 MyGO 唱片依次放入原版唱片机，验证 RECORDS 通道、流式音频、开始播放 5 秒后仍活动、取出后停止。其余五首播放保留 local4 的单模组验收范围，本次完整组合不冒称全曲人工试听。

截图与 JSON 在本目录。测试日志仍有已知的离线认证/Realms、IC2 OnlyIn 及暮色 `TravellersWingsStatePacket` 退出时配置阶段回包异常；没有以零错误日志描述结果。Windows、启用光影、多人大规模运行和完整整合包独立专服未验收。

## 局域网

当前 en0 地址为 `192.168.1.6`，复用已有 PID 35428 的 8778 服务和 `.local/packaging-lan/public` 目录，不停止其他历史监听进程。旧文档中的 `10.32.3.188` 已不是本轮入口。

新包和附加唱片 JAR 写入下载目录，首页置顶十三模组完整包，保留原基础包、基建扩展及独立物流入口。更新校验列表，使用 LAN IP、禁用代理执行完整 HTTP GET，核对新 ZIP/唱片 JAR 的字节数和 SHA-256，并验证历史包仍可下载。结果见 [download.json](download.json)，页面见 [index.html](index.html)。

## 复核

```sh
./dev verify-release .local/releases/Minecraft26.3-Mods-Music-local5.zip
./dev verify-release .local/music-pack-local5/干净安装/实例/mods
./dev check
```

打包及托管脚本使用明确的旧锁前置条件，不在已发布的新锁上重复运行。客户端首次验收脚本拒绝覆盖既有隔离世界；重跑前保留或移走该测试世界。
