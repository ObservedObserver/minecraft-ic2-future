# 盾构机实际模型

本目录是独立建模资产，尚未注册到 IC2。用户授权先用 Web Preview 迭代，每一轮交由独立 Subagent 对照概念稿视觉评审，再决定修改。

## 入口

- [交互预览](../../../../docs/design/tunnel-boring-art/model-preview/index.html)：真实立方体与像素贴图，拖动旋转，前后／侧面／俯视，拆看六款插盒，后位货仓与发电盒替换。
- [Blockbench 工程](TunnelBoringMachine.bbmodel)：`modded_entity` 格式，分组、Box UV 与内嵌贴图，可直接编辑。
- [几何源数据](geometry.json)：由生成器输出，网页和其他导出使用相同立方体。
- [Java 模型层](TunnelBoringModelLayer.java)：`LayerDefinition` / `CubeListBuilder` 部件，不含实体注册、驾驶或采矿逻辑。
- [贴图](tunnel_boring.png)：512×512 PNG，材质区内用少量粗像素色块。

```sh
python3 tools/tunnel_boring_assets.py build
python3 tools/tunnel_boring_assets.py check
python3 -m http.server 8000 --bind 127.0.0.1
```

打开 `http://127.0.0.1:8000/docs/design/tunnel-boring-art/model-preview/index.html`。也可直接打开本地 HTML，几何与贴图内嵌在同目录 `assets.js`，不依赖 CDN。

## 尺寸与约定

16 模型单位为 1 格，几何数据 Y 向上、前方 -Z。驾驶朝向的左侧为 +X。车身外廓宽 44、长 40 单位，即 2.75×2.5 格；包含履带、边框和装车模块，符合 3×3 上限。比概念文档的 2 格宽试排略宽，用于给驾驶位与两侧立体模块留下空间，具体数字没有作为已获确认的玩法限制。

基础前端可见造型宽 48、高 40 单位。整机前后 -28 至 +20、左右 -24 至 +24，占地 3×3 格。前端实体造型高 2.5 格，3×3 开挖断面仍为玩法方案；两者不等同，未来需设计实际作业边界。此轮仅制作基础前端，没有放大车身制作 4×4／5×5 前端。

独立分组 `body`、`head`、`water`、`battery`、`cooling`、`lining`、`cargo`、`generator`。后位两种模块互斥。`pilot` 是原创比例人偶，Blockbench 可见但不导出到 Java。网页单件模式和装车模式使用同一套立方体及 UV。

Blockbench 使用 Box UV。Java 导出遵循 Blockbench modded entity 的 X/Y 方向转换，顶层部件偏移 Y=24；`bakeDefault()` 隐藏发电盒，得到货仓配置。将来切换后位需要同时设置两个分组的可见性。渲染器、实体坐姿、移动碰撞和游戏灯光仍需接入验证。

格式核对参考 Blockbench 官方 [工程 codec](https://github.com/JannisX11/blockbench/blob/master/js/formats/bbmodel.js) 和 [Java 导出器](https://github.com/JannisX11/blockbench/blob/master/js/formats/java/modded_entity.ts)，没有复制其模型或贴图。

## 评审与验证

见 [本轮记录](../../../../docs/verification/tunnel-boring-model-v1/README.md)。网页不是概念画贴片，截图来自实际 WebGL 几何。网页灯光、阴影和比例人偶不等于游戏表现；本轮不加载游戏，也不修改生产资产、模组版本或整合包。
