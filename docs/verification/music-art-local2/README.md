# 唱片模组 local2 美术验收

日期：2026-11-06。范围：替换门票、唱片、唱片柜和唱片商四类占位美术；新增唱片柜四向放置。未修改门票价格、曲目购买规则、其他模组或发布锁。正式曲目仍为空。

## 成品与接入

使用内置 imagegen 制作四张原创源图，归档在 [美术目录](../../../mods/music/art/records/README.md)，[完整提示词](../../../mods/music/art/records/prompt-set.md) 一同保存。游戏使用 9 张纹理：32×32 门票、3 张分级唱片、4 张柜面，以及 64×64 职业覆盖图。

ImageMagick 只做最近邻尺寸转换、图集切分和村民 UV 面板排布，转换规则可重复执行。原图未经覆盖，规范尺寸纹理重复导出 SHA-256 完全一致。普通构建与 `music_assets.py check` 只用 Python 标准库。

- 门票为音符票券，带青绿撕票联、黄铜边和红色印记。
- 一级、二级、三级及以上唱片分别用青绿、紫、金标签；正式导入流程自动选择，未注册虚构曲目。
- 唱片柜有陈列正面、木板侧面、顶部黑胶和背板。四向旋转可见，保持完整碰撞和原职业 POI。
- 唱片商有衬衫、马甲和耳机，面部、鼻子和下身保留原版。实机检查正面、背面及耳机侧面，无生成画布杂点落到脸上。

![门票和唱片纹理的最近邻展示](items.png)

![实际游戏展示](showroom.png)

[商人正面](merchant-front.png) · [商人背面](merchant-back.png) · [一级交易](novice.png) · [唱片交易](full-catalogue.png)。物品展示框与村民、方块均来自实际客户端，不是概念渲染。

## 验证结果

- `./dev build music` 通过，版本 `26.3.0-local.2`。
- 8 项导入回归通过，新增美术不破坏空目录与 MP3 导入。
- 最终空目录生产 JAR 和包含 12 首合成测试曲目的隔离 JAR，各通过 12 项 `music:*` 原生用例。[生产](production-jar.xml)、[测试曲目](fixture-jar.xml)、[JAR 哈希](jar-checks.json)。这是两种产物运行同一组用例，不是 24 种独立用例。
- 工作站用例增加四向 POI 注册与旋转断言。所有方向保持唱片商工作站身份。
- macOS 实际原版菜单点击购票 5 次后升二级并保留 5 票；12 首唱片全部可见，最后一首以 4 票购买后剩 1 票，正确获得测试唱片。三级金色测试唱片的 4 票仅为夹具定价，不代表正式三级票价表。
- 正常 JVM 保存退出再启动，等级、职业经验、交易使用次数与库存逐项一致：[保存前](before-restart.json)、[重启后](after-restart.json)。[购票结果](purchased-tickets.json)、[原版唱片机插入结果](play.json)。

隔离测试 JAR 与最终生产 JAR 的 Java 类一致，仅替换生成目录与音频资源。测试歌曲是生成的短正弦音，未加入正式曲目单或生产 JAR。

## 复现

```sh
export JAVA_HOME=/path/to/jdk-25
python3 tools/music_art_export.py
python3 tools/music_assets.py build
python3 tools/music_assets.py check
python3 -m unittest discover -s tools -p test_music_catalog.py -v
./dev check
./dev gradle music assemble gameTestJar runtimeManifest --offline
python3 docs/verification/music-art-local2/verify.py
python3 docs/verification/music-art-local2/client.py
# 已存在本脚本测试世界时，仅重新拍摄展示场景：
python3 docs/verification/music-art-local2/client.py --art-only
```

完整客户端流程要求自己的 `.local/music-art-local2/client/saves/MusicVerification` 尚不存在；重复流程先移走这个探针创建的世界，不操作用户存档。探针与测试 JAR 不进入生产产物。

## 限制与过程记录

生成的村民图没有完全遵守原版 UV 坐标，初始画布边缘还有生成杂点，因此没有直接缩小后交付；通过有效面板排布，再以实机正背面检查确认。截图探针最初用了已移除的 `Options.hideGui`，按当前 26.3 `Gui.hud.toggle()` 修正，只影响截图工具。

Windows、光影、其他村民生物群系服装组合、僵尸村民外观、完整整合包和多人长期运行未验收。本轮村民由测试探针设置职业，未新增自动认领工作站的寻路验收。日志保留离线认证/Realms 错误及已有渲染提示，未发现音乐模组的缺失模型或贴图报错。未发布完整包或更改 LAN 服务。
