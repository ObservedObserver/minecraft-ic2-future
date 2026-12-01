# MyGO 三曲压缩导入 local3

2026-11-06。按用户提供的本地 MyGO.m3u8，仅导入编号 01、08、14，顺序保持。三首暂定一级、每张 1 门票，二级唱片商提供全部三首。64 绿宝石换 1 门票、升级、库存与美术规则不变。

## 音频处理

播放列表来自 `/Users/observedobserver/Downloads/MyGO_BV1vtJ8z5E2Z/MyGO.m3u8`。FFprobe 核对表明实际为 AAC LC、48 kHz、双声道，约 202–211 kbps，并非 ALAC 无损。原目录的来源说明也注明无损指上传音源，下载文件为 AAC。

使用现有导入器一次转换为 OGG Vorbis，`-q:a 5 -ac 1 -ar 44100`。单声道用于原版唱片机的位置衰减；流式读取避免整首常驻解码内存。无 MP3 中间文件，不裁切、不改速度、不额外归一化。最终约 83–84 kbps。原文件 SHA-256 前后相同。

| 编号 | 曲名 | 时长 | 原文件 | OGG |
| --- | --- | --- | --- | --- |
| 01 | swim (Cover) | 209.557 秒 | 5.57 MB | 2.20 MB |
| 08 | 壱雫空 | 189.589 秒 | 4.99 MB | 2.00 MB |
| 14 | 春日影 (MyGO!!!!! ver.) | 256.619 秒 | 6.54 MB | 2.67 MB |

以上为十进制 MB。合计 17.10 MB → 6.86 MB，减少 59.87%。每首时长差小于 0.001 秒，三首 OGG 全长解码检查通过。详细格式、大小与 SHA-256 见 [audio-import.json](audio-import.json)。

## 产物

- 模组：`mods/music/build/libs/music-neoforge-26.3.0-local.3.jar`，6.91 MB。
- SHA-256：`7b4d8fb8301c36c23bd74091c5efff75a0a1329ec1bba18907ef93086a267dad`。
- 稳定 ID：`mygo_swim_cover`、`mygo_hitoshizuku`、`mygo_haruhikage`。
- JAR 内仅包含指定三首 OGG，逐个匹配目录哈希，没有合成测试曲、无损原文件或测试代码。
- 客户端与服务端使用同版 JAR；运行不再依赖下载目录、FFmpeg 或 Python。

这是独立唱片模组试玩产物，未改完整整合包、锁定清单或 LAN 发布目录。

## 验证

- 构建 `assemble gameTestJar runtimeManifest --offline` 通过。
- 最终生产 JAR 的 12 项 `music:*` 原生 GameTests 全部通过，见 [production-jar.xml](production-jar.xml) 和 [jar-checks.json](jar-checks.json)。
- 8 项导入工具测试通过；`./dev check` 解析 11307 个 JSON，配方发现与目录一致性检查通过。
- macOS 原生客户端打开实际唱片商菜单。购买 5 张门票升二级，出现 3 个基础交易与全部 3 首曲目。逐首点击购买，得到正确独立唱片，各扣 1 张门票，最终剩 2 票。
- 正常保存、完全退出 JVM 后重启，3 张唱片、2 张门票、商人经验与每项交易使用次数全部一致，见 [before-restart.json](before-restart.json)、[after-restart.json](after-restart.json)。
- 重启后逐首通过原生 `useItemOn` 放入唱片机。客户端收到对应声音事件，5 秒后声音引擎仍为 active，通道为 `RECORDS` 且 stream 为 true；每首取出后 active 为 false。六份 `audio-*-true/false.json` 与三份 `play-*.json` 保留证据。
- [完整曲目菜单](full-catalogue.png)、[重启后菜单](reloaded-catalogue.png)、[swim 播放](playing-mygo_swim_cover.png)、[壱雫空播放](playing-mygo_hitoshizuku.png)、[春日影播放](playing-mygo_haruhikage.png)。

## 范围与过程记录

实际游戏验证覆盖三首的交易、保存重启、声音资源解析及开始/取出停止；音频文件做了全长解码，但没有人工全曲听音质，也没有等待每首在游戏里自然播完。未验 Windows、光影或完整整合包联动。

验证探针首次编译因 lambda 参数与外部 event 同名失败，改名后通过；不涉及生产代码。旧验证脚本的 simulationDistance=3 被当前游戏拒绝并回退默认值，脚本现修正为 5。离线身份产生用户资料/Realms 认证错误，不影响本地验证。日志保存在 `.local/music-mygo-local3`；没有音乐资源缺失或解码错误。

复核命令：

```sh
python3 tools/music_catalog.py check
./dev build music
# 先生成 runtimeManifest 与 gameTestJar，再运行最终 JAR 验证。
python3 docs/verification/music-mygo-local3/verify.py
python3 docs/verification/music-mygo-local3/client.py
```

最后两个命令需设置 JAVA_HOME。客户端脚本使用 `.local/music-mygo-local3/client` 的隔离世界，重跑完整首次购买流程应另建隔离目录或先移走该测试世界，不接触玩家存档。
