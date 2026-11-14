# local25 独立 GUI 物品图标

2026-11-14。用户确认 v2 后，原样接入十二张 128×128 透明 PNG，仅改变 GUI 显示。持枪／第三人称／地面／展示框均使用原模型选择分支，包括已安装瞄具和不同弹匣。枪械图标是固定枪型缩略图，不新增配置变体图标，具体配置仍查提示与手持模型。

美术源与批准的 PNG 保存于 mods/firearms/art/inventory-icons。inventory_icons.py 生成 GUI 模型和 display_context 选择器，总生成器已在最后接入；重复执行不会套叠选择器。模式参考本地锁定原版 spyglass 的 GUI／手持分离实现。

check_artifact.py 验证最终 JAR 与已交付 local24 只差十二个 GUI 选择包装、十二个平面模型、十二张批准 PNG 和版本元数据。全部生产 class、非 GUI 模型、音频、配方和其他资源保持。

见 installation.md；运行图、测试与交付结果随本目录保存。未新增 Windows、光影或真实远程多人专项。

## 验证

- 最终 JAR 108 项原生 GameTests 通过。
- 十五模组实机确认物品栏与制造台正确使用新图标，见 inventory-icons.png / workbench-icons.png；原生按键射击两把枪与滚轮调焦通过，见 client-results.json。
- 两把枪的第一／第三人称持枪截图见 held-carbine.png / held-rifle-third.png。

- 正常保存后重启 JVM，枪、瞄具、弹药、耐久及移速恢复检查通过，见 restart-results.json。
- 完整十五模组包仅更新 firearms，其余十四个 JAR 保持 local24 字节。中文路径解压复制、完整 HTTP 下载哈希及旧包保留通过，见 release.json / download.json。旧锁为 pack/history/mods-firearms-local24.lock.json。
