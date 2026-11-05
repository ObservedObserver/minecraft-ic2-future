# 盾构机 model-v2 严格还原度迭代

> 历史还原度记录：用户随后明确盾头规格必须等于实体宽高，旧矮头已由 [model-v3 三档盾头](../tunnel-boring-head-sizes/README.md) 替换。以下尺寸和截图记录当时版本，不是当前盾头规格。

2026-11-05；基线 `1cf13ddf`。用户明确否定 model-v1 的还原度，要求整体车型和每款模块重新严格评审，每轮不过继续修改。原概念图片保持不变。

[实际预览](../../design/tunnel-boring-art/model-preview/index.html) · [Blockbench 工程](../../../mods/ic2/art/tunnel-boring/TunnelBoringMachine.bbmodel) · [资源说明](../../../mods/ic2/art/tunnel-boring/README.md)

## 最终结果

`model-v2-r4`：两位独立 Subagent 分别对照原始装车稿与插盒稿，第四轮整车及全部六款模块通过。每轮重新查看当轮截图及原参考，评审形体比例、构件关系、材质与装车遮挡；没有沿用旧轮的通过结论，也未让评审修改模型。

重做前端高度、暗色工作面和灰色厚刀块；履带加宽并露出顶肩，后平台改为连续安装窝。六款外壳恢复各自的长浅槽、宽抱箍双芯、粗肋冰芯、紧叠板材、盖沿与方锁、内凹火膛和散热槽。海绵有实际方孔；冰体、金属和火焰分别制纹理。冷凝安装座提高 5 个单位，发电槽延续到外向面，解决装车后主特征被遮挡的问题。

车身含履带、插盒为 **48×41 模型单位（3×2.5625 格）**，符合 3×3 上限；基础前端加入后总占地 48×49（3×3.0625 格）。前端可见造型宽 42、高 29（2.625×1.8125 格）。前端允许单独延伸，不能把模型尺寸当成尚未实现的开挖范围。

477 个原生立方体中，32 个为比例人偶、445 个为机器及两种互斥后位。默认货仓配置显示 386 个机器立方体，发电配置 395 个；人偶不进入 Java 导出。内部切割使用整数立方体，并导出普通 Box UV，不依赖网页专属网格。512×512 贴图、Blockbench、Java 模型层和 Web Preview 使用同源几何。

## 每轮独立评审

| 轮次 | 整车 | 六款模块 | 主要结论 |
| --- | --- | --- | --- |
| 基线 | [FAIL](baseline/vehicle-review.md) | [全 FAIL](baseline/modules-review.md) | 比例、壳体关系及材质明显偏离原稿 |
| 1 | [FAIL](round-1/vehicle-review.md) | [FAIL](round-1/modules-review.md) | 大轮廓改善；履带、刀块、材质与模块细节仍不足 |
| 2 | [FAIL](round-2/vehicle-review.md) | [1 PASS / 5 FAIL](round-2/modules-review.md) | 主要整车形体成立；冷凝与发电装车遮挡、后安装窝未解决 |
| 3 | [PASS](round-3/vehicle-review.md) | [4 PASS / 2 FAIL](round-3/modules-review.md) | 剩货仓细条锁扣、发电外挂槽框 |
| 4 | [PASS](round-4/vehicle-review.md) | [6 PASS](round-4/modules-review.md) | 方金锁与壳内凹槽修正；全量复核无剩余视觉阻塞项 |

每轮目录保留真实 WebGL 截图与报告。最终 [整车前视](round-4/front.png)、[后视](round-4/rear.png)、[冷凝侧](round-4/cold.png)、[发电装车](round-4/generator-installed.png) 与六款单件并排图均来自同一最终模型。概念图在旁栏显示，未贴到几何上充当模型。

## 实际验证

- `python3 tools/tunnel_boring_assets.py build`、`check` 通过。检查生成器与几何一致、每个原生 Box UV 尺寸至少 1、UV 不越界、两种配置的 3×3 车身范围、所有可见机器立方体无正体积相交、共面重叠定向检测、Blockbench 几何/UV 与网页数据及 PNG 一致、产物哈希一致。共面检测仍是中心采样，不是任意网格的全面证明。
- **Blockbench Web 5.2.2 实际 Open Model 导入最终文件**：477 个立方体、9 组、512×512 纹理；纹理错误 0、验证警告 0、验证错误 0；发电组默认隐藏，人偶不导出。官方 Java 导出产生含 `LayerDefinition` 的文本。[状态](blockbench-check.json) / [界面截图](blockbench-import.png)。没有编译仓库中的 Java 模型层。
- Playwright 实际打开本机 HTTP 网页；六款单件切换、后位互斥、人偶/前端/边界开关、鼠标旋转与滚轮缩放、重置均完成。1580 与 390 宽无横向溢出，页面异常 0、WebGL 错误 0。[结果](preview-check.json) / [完整网页](preview-final.png)。
- JavaScript 语法、本地文档链接、JSON 与 `git diff --check` 检查通过。最终四项资源 SHA-256 在 [manifest.json](manifest.json)。本轮只保存最终产物哈希；各历史轮次以截图及报告为证据。

没有加载 Minecraft、运行 Gradle 或改动生产资源/模组版本/整合包。游戏渲染、碰撞、坐姿、动画、性能及驾驶采矿逻辑仍待接入；没有实现 4×4/5×5 前端。独立视觉评审通过不替代用户对最终造型的确认。

本地预览服务 `http://127.0.0.1:61446/docs/design/tunnel-boring-art/model-preview/index.html` 继续保留，只绑定本机。工具日志存于 `.local/tbm-model-v2`。
