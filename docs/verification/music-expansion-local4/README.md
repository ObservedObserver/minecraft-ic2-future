# 五首新增曲目：local4

2026-11-06。按用户指定顺序追加五首，保留原有三首 MyGO，曲目总数为 8。全部沿用一级、每张 1 门票，村民二级提供完整曲目单。没有改动价格、补货、升级或美术逻辑。

## 压缩与来源

五个文件均为用户 Downloads 目录中的 AAC 双声道 M4A。文件名与音频标签的曲名、署名一致，导入保留这些文字。使用现有导入器直接转为 44.1 kHz、单声道 OGG Vorbis，质量档 5。单声道用于唱片机位置衰减，游戏内按流式音频读取。没有中间 MP3 编码，不剪裁、不变速、不额外归一化。

| 曲目 | 作者/来源署名 | 时长 | 源文件 | OGG |
| --- | --- | --- | --- | --- |
| 恭喜发财 | 刘德华 | 197.077 秒 | 5.42 MB | 2.11 MB |
| 突然的陀螺 | 蔚蓝边际 | 143.406 秒 | 3.48 MB | 1.48 MB |
| 九妹九妹！滔博的大腿！ | 怪盗剧场 | 93.653 秒 | 2.23 MB | 1.00 MB |
| 富士山下（MyGO完整版） | 夏日枯竭中 | 244.947 秒 | 6.33 MB | 2.58 MB |
| Stay With Me（凑企鹅翻唱完整版） | 一捆牛仔AllStar | 290.875 秒 | 5.93 MB | 3.12 MB |

新增五首合计 23.39 MB → 10.29 MB，减少 56.02%。八首音频合计 17.15 MB。以上为十进制 MB。五首压缩文件全长解码通过，与源时长差均小于 0.001 秒。原文件哈希前后相同，详见 [audio-import.json](audio-import.json)。

## 产物与兼容

- `mods/music/build/libs/music-neoforge-26.3.0-local.4.jar`，17.17 MB。
- SHA-256：`36470b973c5cdd418db2fe03990a361d2c560249cb9425078f9561c10fbf561b`。
- JAR 包含全部 8 首，旧 3 首的 ID、标题、作者、价格、时长及音频字节全部保留。
- 对比 local3，22 个旧 Java 类、音频及 PNG 资源文件字节相同，见 [preservation-checks.json](preservation-checks.json)。
- 客户端和服务端均替换为同版 JAR。运行不需要 Downloads 原文件、Python 或 FFmpeg。
- 本次只更新独立唱片模组，没有改完整整合包、发布锁或 LAN 下载目录。

## 验证记录

构建 `assemble gameTestJar runtimeManifest --offline` 通过。最终 JAR 的 12 项 `music:*` 原生测试全部通过，见 [production-jar.xml](production-jar.xml) 与 [jar-checks.json](jar-checks.json)。全仓检查解析 11322 个 JSON，目录生成与配方发现覆盖检查通过。

客户端验证使用上一轮 local3 隔离测试存档的副本，不接触玩家存档。进入 local4 后，旧商人的 6 项交易自动扩为 11 项，即 3 个基础交易加 8 首唱片；前 6 项的价格与使用次数完全保留，新 5 首使用次数为零，村民等级和经验也保留。见 [upgraded.json](upgraded.json)。

验证脚本通过实际交易菜单滚动和点击，购买 3 张门票，加上旧存档剩余的 2 张，逐首换得新增的 5 张唱片。每首扣 1 票，最后门票用完；旧曲目使用次数未改变。

客户端保存、完全退出 JVM 并重启后，再核对库存、商人经验与所有交易项。逐首将购得的新唱片放入原版唱片机，检查声音事件、流式读取和 RECORDS 音量通道；五首均在播放 5 秒后仍为 active，取出后为 inactive，全部通过。10 份 `audio-*.json` 和 5 份 `play-*.json` 保留结果。保存前后对照见 [before-restart.json](before-restart.json)、[after-restart.json](after-restart.json)，实际菜单见 [顶部](catalogue-top.png) 与 [底部](catalogue-bottom.png)。

## 复核与边界

```sh
python3 tools/music_catalog.py check
./dev gradle music assemble gameTestJar runtimeManifest --offline
python3 docs/verification/music-expansion-local4/verify.py
python3 docs/verification/music-expansion-local4/client.py
```

需要 JAVA_HOME 指向 Java 25。客户端脚本依赖 `.local/music-mygo-local3/client/saves/MusicVerification` 历史测试世界作为升级输入。它复制到新的 `.local/music-expansion-local4/client`，若目标世界已存在会拒绝覆盖；重跑前需保留并移走上次测试副本。

全长解码不等于人工音质试听。游戏验证覆盖开始与取出停止，没有等待每首自然播放结束。Windows、光影、完整整合包和多人长期运行未验证。离线测试账号仍有用户资料/Realms 认证错误，不作为模组音频故障；原始客户端日志保存在 `.local/music-expansion-local4`。


首次客户端验证在第三首《九妹九妹！滔博的大腿！》播放期间，系统默认设备从内置扬声器切至蓝牙耳机，游戏日志记录声音引擎重新初始化，随后 active 断言失败。该次购买及重启核对已通过，前两首播放/停止通过。首轮日志与 JSON 保存在 [first-attempt](first-attempt)，没有删除失败记录。测试客户端随后指定 `MacBook Pro Speakers` 输出重新验证，未修改系统默认设备、生产模组或测试断言。
