# 盾构机实际模型 model-v1

> 历史记录：用户随后明确否定本版还原度。当前模型已由 [model-v2 严格迭代](../tunnel-boring-model-v2/README.md) 替代；下列旧评审结论不代表用户验收。

日期：2026-11-05。基线 `b2cdebf6`。用户要求尽量还原装车概念稿，先 Web Preview、每轮独立 Subagent 视觉评审；本轮没有加载游戏。

## 交付

[可旋转预览](../../design/tunnel-boring-art/model-preview/index.html) · [模型说明](../../../mods/ic2/art/tunnel-boring/README.md) · [Blockbench 工程](../../../mods/ic2/art/tunnel-boring/TunnelBoringMachine.bbmodel)

最终几何版本 `model-v1-r5`：162 个立方体，其中 14 个为不导出 Java 的比例人偶；其余 148 个分为车身、基础前端与六个插盒。装车时货仓／发电盒互斥。PNG 图集为 512×512。网页、Blockbench 与 Java 导出均来自 `tools/tunnel_boring_assets.py`。

实际车身含模块宽 2.75、长 2.5 格；含基础前端的占地为 3×3。前端可见造型宽 3、高 2.5 格，规划的开挖断面仍待实现，不能将造型当成采矿覆盖证明。

## 逐轮独立视觉评审

| 轮次 | 评审结果 | 修改与证据 |
| --- | --- | --- |
| 1 | 不通过 | 刀块薄、履带金标共面闪烁、炉口朝内、海绵外侧与冰纹不足。[报告](round-1/review.md) |
| 2 | 不通过 | 履带与模块识别改善；四角仍有共面破面，银色隔热板隐藏。[报告](round-2/review.md) |
| 3 | 通过 | 分段边框与内缩刀块消除破面，隔热板移到炉口外侧。[报告](round-3/review.md) |
| 4 | 通过 | Blockbench 导入后将亚像素厚度薄片向内部加厚，消除 21 项 Box UV 警告；复核外观。[报告](round-4/review.md) |
| 5 | 通过 | 跨部件检查发现座椅与后位相交，收紧靠背与座垫后沿，复核布局与遮挡。[报告](round-5/review.md) |

前三轮由不同独立 Subagent 评审，第四、五轮由第三位评审者重新看新截图复核；均独立于实际建模。每轮保留截图、评审文本与当时产物哈希，最终截图在 `round-5`。视觉通过表示适合交给用户评议，不代表与生成草图逐像素一致。

## 实际检查

- `python3 tools/tunnel_boring_assets.py build` 与 `check` 通过。核对源与输出一致、Box UV 最小尺寸、UV 范围、两种装车配置占地，以及可见共面重叠的定向检测。共面检测使用重叠区域中心采样，不能当作任意几何交叠的完整证明。
- Blockbench Web 实际通过 Open Model 导入最终 `.bbmodel`。162 个立方体、9 组、512×512 贴图，贴图错误 0、验证警告 0、错误 0；发电盒默认隐藏，人偶不导出。官方 Java 导出能生成含 `LayerDefinition` 的文本。见 [导入结果](blockbench-check.json) 与 [界面截图](blockbench-import.png)。仓库 Java 层尚未编译。
- Playwright 打开本机 HTTP 预览，检查六种单件和整机选择、后位替换，1580 / 390 宽无横向溢出，未捕获页面脚本异常。查看前后、侧面、俯视及发电盒近景；结果见 [网页检查](preview-check.json)。第一轮 favicon 404 后加入内联空图标，非模型加载失败。
- 模型两侧显示使用真实实体结构和同一份 UV，未用概念画贴片代替几何。Blockbench 本身的渲染也已目视核对。
- 策划 HTML 新增实际预览入口，重建通过，保留 8 张配方提案。Markdown／HTML 本地链接、JSON、JavaScript 语法和 `git diff --check` 通过。
- [最终清单](manifest.json)记录交付文件哈希；每轮清单是历史版本，不自动随最终文件更新。

## 尚未验证

按用户要求没有运行游戏或 Gradle。模型尚未接入实体、动画、移动碰撞、驾驶位挂点和 Minecraft 渲染管线；未验证游戏光照、实际乘坐、第三方光影或网络同步。没有制作 4×4／5×5 前端实体，没有实现采矿、流体处理、库存或能源。Java 文件为独立模型层，不在生产编译路径中。

本轮 HTTP 服务只绑定 `127.0.0.1:61446`，为用户查看预览保留；不对公网或局域网开放。临时浏览器日志与脚本在 `.local/tbm-model`。未修改玩家存档、生产版本或整合包。
