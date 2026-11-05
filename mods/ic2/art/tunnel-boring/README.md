# 盾构机实际模型

本目录是盾构机的建模源，运行资源通过 `tools/tunnel_boring_runtime_assets.py` 同源导出。local25 已接入游戏，local27 新增 7×7 碳纤维盾头。模型变更保留独立严格视觉复审；本轮新增盾头已由独立 Subagent 实际查看正面、前后侧与两种后位配置后通过，运行验收另见[local27 记录](../../../../docs/verification/boring-lining-local27/README.md)。

## 入口

- [交互预览](../../../../docs/design/tunnel-boring-art/model-preview/index.html)：真实立方体与像素贴图，拖动旋转，前后／侧面／俯视，拆看六款插盒，后位货仓与发电盒替换。
- [Blockbench 工程](TunnelBoringMachine.bbmodel)：`modded_entity` 格式，分组、Box UV 与内嵌贴图，可直接编辑。
- [几何源数据](geometry.json)：由生成器输出，网页和其他导出使用相同立方体。
- [Java 模型层](TunnelBoringModelLayer.java)：`LayerDefinition` / `CubeListBuilder` 部件，不含实体注册、驾驶或采矿逻辑。
- [贴图](tunnel_boring.png)：512×1024 PNG，按原生 Box UV 尺寸打包，粗像素区分金属、海绵、冰体和炉火。扩图集保留原有 UV 坐标和全部旧不透明像素。

```sh
python3 tools/tunnel_boring_assets.py build
python3 tools/tunnel_boring_assets.py check
python3 -m http.server 8000 --bind 127.0.0.1
```

打开 `http://127.0.0.1:8000/docs/design/tunnel-boring-art/model-preview/index.html`。也可直接打开本地 HTML，几何与贴图内嵌在同目录 `assets.js`，不依赖 CDN。

## 尺寸与约定

16 模型单位为 1 格，Y 向上、前方 -Z；驾驶朝向左侧为 -X。当前 `model-v3-heads-r1` 车身外廓宽 48、长 41 单位（3×2.5625 格），包含履带、护颊和装车模块。local27 在该基线上只增加七格盾头，运行碰撞与真实尺寸一致。

用户已明确盾头档位就是实体宽高。当前 3／4／5／7 四种均为独立模型，使用同一车身安装平面 Z=-20，厚度 8 单位。预览底边 Y=0 对齐、横向居中；4×4 偶数断面在运行时横向半格对齐。7×7 为 112×112 单位的碳色新盾头，旧 618 个立方体的几何、材质、UV 与 UUID 均保留。

| 盾头组 | 实际宽×高 | 模型单位范围 X / Y |
| --- | --- | --- |
| `head_3` | 3×3 格，48×48 单位 | -24…24 / 0…48 |
| `head_4` | 4×4 格，64×64 单位 | -32…32 / 0…64 |
| `head_5` | 5×5 格，80×80 单位 | -40…40 / 0…80 |
| `head_7` | 7×7 格，112×112 单位 | -56…56 / 0…112 |

四款前后均为 -28…-20。整车含头长 49 单位；宽度由所选盾头决定。车身自身含插盒仍为 48×41 单位，不随档位放大。盾头增大会遮挡正面驾驶位，这是当前几何的真实表现；不再为露出人物而把盾头压矮。采矿范围、装配和驾驶已接入游戏。

冷凝座抬高 5 单位以露出冰芯端面；后舱使用连成整体的侧颊，货仓把手向车尾，发电双槽延伸至朝外壳面。单独模式与安装模式没有两套形体。
独立分组 `body`、`head_3`、`head_4`、`head_5`、`water`、`battery`、`cooling`、`lining`、`cargo`、`generator`。后位两种模块互斥。`pilot` 是原创比例人偶，Blockbench 可见但不导出到 Java。网页单件模式和装车模式使用同一套立方体及 UV。

生成器将重叠实体切成不相交的整数立方体，方孔与槽口直接切入壳体；导出 686 个原生立方体，包含 32 个不导出的人偶立方体。`check` 同时核对产物哈希及网页/Blockbench 同源数据。

Blockbench 使用 Box UV。Java 导出遵循 Blockbench modded entity 的 X/Y 方向转换，顶层部件偏移 Y=24；`bakeDefault()` 隐藏发电盒，并调用 `selectHead(root, 3)`，得到 3×3 盾头与货仓配置。调用 `selectHead(root, 4/5/7)` 可互斥切换其他三款模型；仅调用 `create().bakeRoot()` 不会应用默认隐藏状态。运行渲染器按后位物品互斥设置两组可见性。实际客户端和碰撞验证见当前交付记录。

格式核对参考 Blockbench 官方 [工程 codec](https://github.com/JannisX11/blockbench/blob/master/js/formats/bbmodel.js) 和 [Java 导出器](https://github.com/JannisX11/blockbench/blob/master/js/formats/java/modded_entity.ts)，没有复制其模型或贴图。

## 评审与验证

盾头尺寸修正与两轮独立复审见 [当前记录](../../../../docs/verification/tunnel-boring-head-sizes/README.md)。原外壳与插盒还原见 [严格迭代记录](../../../../docs/verification/tunnel-boring-model-v2/README.md)。用户否定 model-v1 的还原度后，本轮重构外形并完成四轮双评审；当时整车及六款插盒通过；本次按新尺寸要求替换盾头，其他 414 个立方体的形体、材质类型与位置保持一致。网页不是概念画贴片，截图来自实际 WebGL 几何。网页灯光、阴影和比例人偶不等于游戏表现；这段模型阶段历史记录当时不加载游戏；local27 的运行与产物验收见本页顶部链接。
