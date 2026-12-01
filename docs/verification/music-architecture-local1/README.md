# 唱片模组技术架构 local1 验证

日期：2026-11-06。基线为 `main`，2026-11-05 `chore(release): package IC2 Infrastructure local1 with optional installation`，提交 `b5344229`。本次新增 `mods/music`、目录导入工具和文档，接入统一构建及配方发现审计。已有 `docs/design/chemical-industry-gameplay.md` 未修改。

## 结果

- Java 25 / Minecraft 26.3 / NeoForge 26.3.0.83 编译通过，生产 JAR 正式曲目为空，不含测试类或测试曲。
- 8 项 Python 导入测试通过：空目录、实际立体声 MP3 转单声道 Vorbis、高级票价、重复/非法 ID、失败不改目录、哈希与生成资源失配。
- 开发运行 12 项 `music:*` 原生测试通过；最终空目录生产 JAR 与导入 12 首合成测试音频的隔离 JAR，各通过同样 12 项。报告为 [生产 JAR](production-jar.xml)、[导入测试 JAR](fixture-jar.xml)，[哈希与用例数](jar-checks.json)。两组是相同用例对不同产物的验证，不是 24 种独立用例。
- 隔离 macOS 客户端实际交易按钮、滚动列表、原生容器网络购买及正常 JVM 保存重启通过。

原生用例覆盖一级三项、二级完整 12 项测试目录、三级至五级保持目录、同价商品准确选择、添加曲目与改价保留库存、交易 NBT 编解码、原生菜单购票及升级、英雄固定价、普通农民不变、POI 注册、原生补货和付款不足不扣款。服务层的多曲目测试用普通物品作为输出夹具；另外的隔离导入 JAR 实际注册 12 张自定义唱片并加载歌曲 Codec，客户端购买的是这些真实测试唱片。

## 客户端和保存重启

测试 JAR 的 Java 类与生产 JAR 相同，只在私有验证目录中替换生成资源为 12 首合成正弦测试音频。前 10 首为一级 1 票，后 2 首为二级 4 票。音频经过与将来正式曲目相同的 MP3 导入转换流程。测试 JAR、探针和世界都在忽略目录 `.local/music-architecture`，未加入生产目录或整合包。

玩家开局持有 5 组绿宝石，真实点击一级购票交易及输出槽 5 次。结果为村民升到二级、手上保留 5 张门票、目录共有 15 项，包含 3 项基础交易与 12 首测试曲。[购票后快照](purchased-tickets.json)。

滚动到底部并点击最后一首二级唱片，花费 4 票得到 `music:disc_fixture_11`，剩余 1 票，对应交易使用次数为 1。正常退出 JVM 再启动同一隔离世界，村民等级、职业经验、全部交易价格与使用次数、玩家库存逐项一致：[保存前](before-restart.json)、[重启后](after-restart.json)。

重启后将购买的唱片通过原生 `useItemOn` 放入原版唱片机，交互成功且方块实体持有正确唱片：[插入结果](play.json)。这验证资源加载和唱片机接受路径；没有用人耳验收正式音频的听感、响度或完整播放时长。

![一级三项交易](novice.png)

![完整目录滚动到底部](full-catalogue.png)

[重启后目录截图](reloaded-catalogue.png)。纸图标、原版唱片图标和工作站贴图均为技术架构占位，不是最终美术验收。

## 复现

```sh
export JAVA_HOME=/path/to/jdk-25
python3 tools/music_catalog.py check
python3 -m unittest discover -s tools -p test_music_catalog.py -v
./dev check
./dev build music -- --offline
./dev gametest music -- --offline
./dev gradle music assemble gameTestJar runtimeManifest --offline
python3 docs/verification/music-architecture-local1/verify.py
python3 docs/verification/music-architecture-local1/client.py
```

客户端脚本使用自己的固定测试世界，首次运行要求 `.local/music-architecture/client/saves/MusicVerification` 不存在；再次完整跑初始购票流程应由维护者移走此脚本创建的测试世界，不操作玩家世界。Java 路径由环境变量提供，不依赖旧任务绝对路径。

首次测试编译使用了旧 `ClickType` 名称，改为当前 `ContainerInput` 后编译及 12 项运行通过。开发中检查发现原版折扣逻辑在方法末尾已经发包，因此生产实现改为在本职业入口直接处理固定价与同步，避免只在末尾恢复服务端价格。

## 验收边界

正式曲目待提供，最终美术、高级票价表、完整十三模组整合包、Windows 客户端和多人长期运行未验收。职业 POI 注册通过，客户端测试商人由探针直接设置职业，尚未实测无业村民自行寻路并认领工作站。没有随机抽卡、播放列表、循环播放或远程音乐下载。

日志有离线账号的认证/Realms 错误、macOS 着色器提示，以及 `minecraft:end_of_frame` 后处理提示；未发现本模组缺失音频或模型报错，不宣称零警告。没有修改用户存档、既有模组版本、发布锁或 LAN 下载服务。
