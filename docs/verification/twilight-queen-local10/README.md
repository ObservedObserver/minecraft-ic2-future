# 暮色森林 local10 冰雪女王退出时的冰盾同步

local9 曾在女王在场时保存退出，客户端卸载玩家后继续处理冰盾位置消息，记录 `Cannot retrieve the client player during the configuration phase`。测试存档正常保存。[原始日志](local9-exit-log.txt)

local10 只把这类部件同步消息应用到当前连接的客户端世界。世界已经卸载，或消息来自上一条连接时直接丢弃。连接正常时仍用原有实体编号与同步格式查找部件。首次打包发现增量构建会保留旧的模组版本元数据，已将版本登记为资源构建的输入，最终 JAR 内外均为 `4.9-local.10`。

## 实机验证

在 macOS 运行 Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25 和全部 15 个生产模组。复制 local9 验证存档，读回极光宫殿中尚未击杀的女王，使用暂停菜单调用的原生保存退出入口。探针在玩家和世界卸载后再次向原处理器送一条冰盾同步消息，以固定复现时机。重进时另用旧连接送一条带当前女王实体编号的消息，检查冰盾目标位置保持。正常冰盾更新通过实际接收的插值状态计数。

- [local9 对照](before.json)
- [local10 保存退出与重进](after.json)
- [local10 全新进程重进](restart.json)

最终 JAR 连续两次保存退出，再用全新客户端打开同一存档并退出。三次均回到主菜单，女王 UUID 和生命值一致，七块冰盾继续收到同步，迟到消息未记录异常。暮色 85 项测试及独立验证 72 项通过。

检查范围是冰雪女王在场时的同步、退出及重进。完整战斗、真实远端多人、Windows 和全部光影未重新验收。游戏存档与测试探针均不在发布包里。

## 安装

退出游戏并解压 `Minecraft26.3-Mods-TwilightForest-local10.zip`，移出同名模组的旧 JAR，把包内 15 个 JAR 复制到实例的 `mods`。旧存档可直接打开。其余十四个模组和 local9 完整包逐字节一致。

已核对中文路径解压、十五个 JAR 的完整性与哈希，以及新旧 ZIP 的完整局域网下载。旧锁归档为 `pack/history/mods-twilightforest-local9.lock.json`。[局域网下载](http://192.168.1.6:8778/Minecraft26.3-Mods-TwilightForest-local10.zip)
