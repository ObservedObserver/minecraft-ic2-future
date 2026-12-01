# MyGO 唱片分级 local5

2026-11-06。按用户明确确认修改三首等级，并采用二级 2 票、三级 4 票。

| 曲目 | 等级 | 门票 | 标签 |
| --- | --- | --- | --- |
| swim (Cover) | 2 | 2 | 紫色 |
| 壱雫空 | 2 | 2 | 紫色 |
| 春日影 (MyGO!!!!! ver.) | 3 | 4 | 金色 |

其余五首保持一级、1 票、青绿色标签。唱片商二级仍开放全部八首，唱片等级没有变成村民等级门槛。旧唱片的注册 ID 不变，显示名称和物品模型随资源更新。

## 产物与范围

`mods/music/build/libs/music-neoforge-26.3.0-local.5.jar`，17.17 MB。

SHA-256：`a7fcd6bcb817fa893081d12c4562582e42ca794e860f9d00644973d4c6c876b6`。

对比 local4，仅七个 JAR 条目变化：版本元数据、曲目目录、两种语言文件和三首唱片模型。八首音频、所有 Java 类、PNG 纹理、声音事件和唱片机歌曲定义字节保持一致，详见 [artifact-checks.json](artifact-checks.json)。没有重新压缩歌曲，也没有改完整包、发布锁或 LAN。

## 验证

- 构建通过，最终生产 JAR 的 12 项原生 `music:*` 回归通过，见 [production-jar.xml](production-jar.xml)、[jar-checks.json](jar-checks.json)。
- JAR 目录断言三首等级/价格为 2/2、2/2、3/4，并核对紫色/金色模型映射；其余五首字段不变。
- 全仓静态检查通过，解析 11322 个 JSON，目录生成和配方发现覆盖一致。
- 客户端使用 local4 测试世界的副本。旧二级唱片商的三首售价更新为 2、2、4，全部 11 项交易的已用次数和原等级/经验保留。
- 测试探针提供 8 张门票，通过实际原版菜单依次购买三首，确认恰好耗尽 8 张、输出正确唱片，并只将对应三项使用次数各加一。
- 正常保存并完整重启 JVM，库存、商人经验、交易价格和使用次数完全一致，见 [保存前](before-restart.json) 与 [重启后](after-restart.json)。实际交易菜单中的紫色/金色唱片和 2/2/4 票价见 [截图](tiers-before-purchase.png)。

原生客户端证据与脚本位于本目录；实际运行日志在 `.local/music-tiers-local5`。此轮不重复音频播放测试，因为音频文件、声音配置和所有 Java 类字节均未变；播放验收沿用 local3/local4 的明确范围。Windows、光影和完整整合包未在本轮验证。

## 复核

```sh
python3 tools/music_catalog.py check
./dev gradle music assemble gameTestJar runtimeManifest --offline
python3 docs/verification/music-tiers-local5/verify.py
python3 docs/verification/music-tiers-local5/client.py
```

设置 JAVA_HOME 为 Java 25。客户端脚本从 `.local/music-expansion-local4/client/saves/MusicVerification` 复制旧测试存档，目标世界已存在时拒绝覆盖。重跑前保存并移走本轮测试副本，不修改玩家存档。
