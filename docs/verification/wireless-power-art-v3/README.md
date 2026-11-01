# 无线输电美术 art-v3 验证

2026-10-31。用户明确要求内核更纤细、绕线更薄且带面宽厚比更大、像素明暗对比更强，底座更厚更紧凑。上一版加厚绕组和降低底座的方向已纠正。

## 模型与材质变化

| 项目 | art-v2 | art-v3 |
| --- | --- | --- |
| 机座主轮廓宽、深 | 14.4 | 12.8 |
| 机座顶面高度 | 4.9 | 6.0 |
| 内芯柱宽 | 6.6 | 5.9 |
| 绕组外宽 | 7.9 | 6.8 |
| 单道绕组高度，含收边 | 1.8 | 1.45 |
| 绕组带面宽高比 | 4.39 | 4.69 |
| 绕组径向厚度 | 0.7 | 0.5 |
| 整机最高点 | 15.2 | 15.8 |

表中尺寸使用 Minecraft 模型坐标，16 单位为一格。整体内核收细，带面相对于厚度更宽，并非把整圈直径扩大。机座加高约 22%，宽深缩小约 11%，同步收紧前面板；侧面采用一个较大的百叶散热口和次级通风孔。内核最高点仍在单格内。

绕组贴图由 64px 改为 32px，正面可见条带为 32×8 像素。使用明确的暗边、中间色和高光色块，避免低对比碎纹；铜色采用深铜、亮橙和浅金高光。四级共享新比例，保留各自绝缘件和水晶设计。

![铜芯放大](copper-detail.png)

[四级总览](overview.png) · [游戏实拍](in-game.png) · [上一轮铜芯](../wireless-power-art-v2/copper-detail.png) · [原概念图](../../design/wireless-power-art/v1/concept-board.png)

## 本轮验收

执行以下命令通过：

```sh
python3 tools/wireless_power_assets.py build
python3 tools/wireless_power_assets.py check
node --check docs/design/wireless-power-art/preview/viewer.js
./dev check
git diff --check
```

[静态校验](static-check.json)覆盖 21 个模型、31 张贴图、4 张动画、80 个状态和 9060 个面，全部几何位于单格内；网页数据与实际资源逐项一致。工作区检查解析 10673 个 JSON，并核对 8 个锁定模组。浏览器检查铜芯放大与四级总览，捕获的 warning/error 日志为空。

将最终 ZIP 复制到本任务隔离实例已经启用的 `wireless-power-art-v1.zip` 路径，重启 Minecraft 26.3 原版客户端，在既有测试世界检查四级发送工作、接收停机与独立内核的物品展示实体。实际加载副本和 `mods/ic2/build/wireless-power-art-v3.zip` 的 SHA-256 相同：

```text
85b2f13555dd93dded69e4bed49d8465779a8a88b48caa214e4adc7c263eac05
```

[运行摘要](runtime-check.json)及[日志摘录](client-log-excerpt.txt)保留哈希、加载和正常保存退出证据。完整日志在 `.local/wireless-power-art/logs/`。未发现本资源的模型或贴图加载错误；离线认证和既有渲染警告不算作零错误客户端结论。

未改 Java 或生产注册，没有执行 Gradle、JUnit 或 GameTests。本轮只验收美术资源及原版物品展示，不代表输电、方块碰撞、容器、NeoForge 或完整整合包验证通过。网页仍使用正交相机、简化光照和环境阴影，与游戏照明有差别。资源还原程度继续由用户评议。
