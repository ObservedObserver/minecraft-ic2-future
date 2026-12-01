# 演唱会唱片：八曲分级 local5

独立 NeoForge 模组，ID `music`，目标 Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25，不依赖 IC2。当前已完成导入、注册、交易与存档兼容架构，以及门票、分级唱片、唱片柜和唱片商的原创像素美术。local5 已包含用户指定的八首曲目，保留此前三首 MyGO!!!!! 并追加五首；已纳入 `Minecraft26.3-Mods-Music-local5.zip` 完整十三模组包。

## 玩法

- 唱片商一级固定出售演唱会门票、唱片机、音符盒，不出售唱片。
- **64 绿宝石 → 1 张演唱会门票；1 张门票 → 1 张 1 级唱片。**
- 村民二级起出售完整曲目单，只包含此模组唱片。高级唱片同样在二级开放，但需要更多门票；唱片等级不等于村民等级。
- 门票在所有唱片商之间通用。价格固定，不受需求、声望、治愈或村庄英雄折扣改变，其他职业不受影响。
- 升级保留已有交易。添加歌曲后，旧唱片商在读取交易时补齐目录；已有商品的使用次数保留，打开菜单或升级不免费补货。
- 唱片柜是职业工作站。暂定 8 块任意木板围绕 1 个音符盒合成，原版配方书可通过原料发现。村民沿用原版工作与补货规则。

为运行架构采用的临时值：唱片机 16 绿宝石，音符盒 4 绿宝石；门票每轮库存 16，设备及每首唱片每轮库存 4；购票给村民 2 职业经验，购买 5 次门票升二级。设备给 1、唱片给 5 职业经验。除用户确认的 64:1 和一级唱片 1 票之外，均可在目录经济参数中调整后重新构建。

local2 已移除全部占位素材：门票采用奶油色票面和青绿撕票联；唱片标签为一级青绿、二级紫色、三级及以上金色；唱片柜为带音符铭牌与唱片陈列的胡桃木柜，四向放置时正面对玩家；唱片商穿青绿马甲、奶油色衬衫并佩戴黑金耳机。正式美术源与提示词见 [art/records](art/records/README.md)。三种标签样式不新增交易等级或改变价格。

## 当前试玩曲目

| 曲目 | 作者/来源署名 | 等级 | 门票 |
| --- | --- | --- | --- |
| swim (Cover) | MyGO!!!!! | 2 | 2 |
| 壱雫空 | MyGO!!!!! | 2 | 2 |
| 春日影 (MyGO!!!!! ver.) | MyGO!!!!! | 3 | 4 |
| 恭喜发财 | 刘德华 | 1 | 1 |
| 突然的陀螺 | 蔚蓝边际 | 1 | 1 |
| 九妹九妹！滔博的大腿！ | 怪盗剧场 | 1 | 1 |
| 富士山下（MyGO完整版） | 夏日枯竭中 | 1 | 1 |
| Stay With Me（凑企鹅翻唱完整版） | 一捆牛仔AllStar | 1 | 1 |

local4 的五首新歌由用户提供的 M4A 直接转为 44.1 kHz 单声道 OGG Vorbis，质量档 5，用于唱片机位置衰减。新增音频总计 23.39 MB → 10.29 MB，减少 56.0%；不裁切、不改变速度，原文件保留。八首音频、ID 与顺序保持不变。local5 按用户确认将 swim 和壱雫空设为二级、各 2 票，春日影设为三级、4 票；其他五首仍为一级、1 票。二级使用紫色标签，三级使用金色标签，旧唱片自动使用更新后的名称与外观。

分级记录见 [local5 验证](../../docs/verification/music-tiers-local5/README.md)。新增记录见 [五曲导入验证](../../docs/verification/music-expansion-local4/README.md)，首批记录见 [MyGO 三曲验证](../../docs/verification/music-mygo-local3/README.md)。

## 文件与职责

| 位置 | 职责 |
| --- | --- |
| `catalog/catalog.json` | 唯一曲目与经济参数来源，按数组顺序展示 |
| `catalog/audio/<id>.ogg` | 规范化后的单声道 Vorbis 音频 |
| `art/records`、`../../tools/music_assets.py` | 原始生成图、正式像素纹理、UV 排布与美术同步 |
| `../../tools/music_catalog.py` | 导入转换、输入校验、生成与一致性检查 |
| `src/generated/resources` | 随 JAR 分发的目录、声音、唱片描述、模型、语言及音频 |
| `Catalog.java` | 注册前读取构建目录 |
| `Music.java` | 门票、工作站、职业、POI、声音与独立唱片注册 |
| `RecordTrades.java` | 固定顺序的完整目录、二级门槛、价格与旧交易合并 |
| `mixin` | 在原生交易读取时同步目录，并在同步给客户端前固定本职业价格 |
| `src/gameTest` | 独立测试源集，不进入生产 JAR |

沿用原版村民、交易菜单、网络同步、唱片机和存档编解码，不新增音乐下载服务或客户端 MP3 解码器。运行时不要求 Python、FFmpeg 或外部歌曲目录。客户端和服务端安装同版 JAR，音频由客户端播放。

## 曲目导入

准备音频、曲名、作者、唱片等级；高级唱片另给票价。导入时按等级自动选择正式唱片标签样式。用户提供这些材料即可由维护者导入，无需自行运行命令。

维护命令在仓库根执行：

```sh
python3 tools/music_catalog.py import \
  --audio /absolute/path/song.mp3 \
  --id stable_song_id --title "曲名" --artist "作者" --tier 1

python3 tools/music_catalog.py import \
  --audio /absolute/path/another_song.mp3 \
  --id another_song --title "另一首曲名" --artist "作者" --tier 2 --tickets 4

python3 tools/music_catalog.py build
python3 tools/music_catalog.py check
./dev build music
./dev gametest music
./dev client music
```

示例中的高级唱片 4 票是命令示例，不是已确定的全局二级价格。高级曲目必须明确给票价，当前支持每首 2–64 票；超过 64 会拒绝导入，避免原版单输入槽截断价格。一级固定 1 票。

导入工具需要 FFmpeg / FFprobe。它将输入转换为 44.1 kHz 单声道 OGG Vorbis，记录实际时长与 SHA-256，再生成 `jukebox_song`、`sounds.json` 和物品资源。长音频开启流式读取。生成资源检查会核对格式、单声道、哈希、重复 ID、价格、时长和文件同步；`processResources` 与 `./dev check` 都接入检查。

曲目 ID 采用小写英文字母、数字、下划线，必须以字母开头。ID 一经交付不要更名或删除；它决定唱片与声音注册身份。重复导入同一 ID 会拒绝覆盖；修改曲名、等级或票价可编辑目录再生成。替换既有音频应由维护者明确更新规范音频、时长和哈希，再检查构建，不使用重复导入来暗中覆盖。

## 更新与边界

新增曲目需要重建 JAR 并重启双方。不是运行中把 MP3 拖进文件夹即生效。每张唱片有独立注册 ID，暂不支持通过单独资源包增加新物品注册。

交易按输出物品 ID 匹配旧记录，保持目录顺序，保留使用次数和需求值。价格或库存参数改变时替换该项参数并保留已用次数。删除目录中的曲目会移除商品，但删除物品注册还可能影响旧存档，当前导入工具不提供删除功能。这个职业的交易目录由本模组管理，不承诺兼容其他模组向它插入额外商品。

三级至五级不增加额外商品，也不随机刷新曲目。当前原版滚动界面已用 12 首测试曲目验收；没有无数量上限或上千首曲目的性能承诺。没有歌单、循环播放、随身听或真实演唱会活动。

验证记录见 [架构验证](../../docs/verification/music-architecture-local1/README.md)。完整十三模组的 macOS 组合验证与 LAN 交付见 [完整包验证](../../docs/verification/music-pack-local5/README.md)，Windows 原生仍未验收。local2 美术与回归见 [美术验证](../../docs/verification/music-art-local2/README.md)。
