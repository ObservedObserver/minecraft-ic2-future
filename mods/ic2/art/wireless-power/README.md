# 特斯拉远程输电线圈美术资源

当前为 `art-v12-family`，用户已确认四款全部定稿，生产模型与贴图沿用本目录生成结果。详见[设计风格说明](../../../../docs/design/wireless-power-art/style-guide.md)。用户认可概念图，并要求初版尽量还原其中的材质。资源采用单格机座、三道方形绕组、可拆内核、米白绝缘件与顶部谐振帽。铜、金、复合、兰波顿四种内核沿用概念配色。

[打开交互预览](../../../../docs/design/wireless-power-art/preview/index.html)，默认查看四款总览，也可查看四级总览、单台装置、拆装和独立内核，并切换发送／接收、工作／停机，拖动旋转和滚轮缩放。[概念图](../../../../docs/design/wireless-power-art/v1/README.md)保留作造型参考。

本目录保留可重复生成的美术源及评审包，模型与贴图已接入 IC2 local19 生产资源。玩法和验收见[实现说明](../../../../docs/design/wireless-power-implementation.md)。21 套物品模型定义用于评审各外观，不代表要注册 21 种功能机器。

## 当前资源

- 21 个 Minecraft 原生立方体模型：空机座 1 个、独立内核 4 个、四级的发送／接收与工作／停机组合 16 个。
- 56 张原创像素贴图。包含 13 张铜款专用材质，包含三道分别绘制的铜带、磁芯、陶瓷夹块、立柱与机座。铜带使用 64px 图集中的 64×16 面，主要色块仍保持低密度；其他三级同样使用 64×16 面片，每款具有三道绕组与一张斜面贴图。4 张状态灯含 4 帧动画，每帧 5 tick。
- 一个已接入的方块状态定义，包含 `core=none/copper/gold/composite/lapotron`、`mode=tx/rx`、`active` 和四向 `facing`，共 80 个组合。空内核状态统一使用暗灯空机座。
- 中英文名称、三维物品显示变换和资源清单。

四款共用铜款定稿结构。所有装配几何位于 `[0,16]` 坐标内。铜款机座宽深 12.8/16 格，顶面高 6.5/16 格。顶盖宽深 7.92/16 格，最高约 15.736/16 格。每道铜带为四角带 45° 转折面的八边轮廓，外宽 6.3/16 格，内侧总高约 1.675/16 格，外缘高约 1.468/16 格；上表面的四条直边向外下倾 22.5°，45° 转角通过细分封口，保留内收下沿。绕组段黑色颈部宽 4.9/16 格，每圈另有宽 5.3/16 格的承托环，形成逐层内收的截面。铜带相对颈部每侧外凸 0.7/16 格；圈间净高约 0.693/16 格。磁芯两端保留黑色中柱和四角陶瓷夹块。

材质由可编辑代码绘制，未把概念图裁剪或投影成贴图。三道铜带使用 64px 图集内的 64×16 面片，仅用于容纳窄高光，色块数量仍保持很少。参考图先从嵌入 ICC 转为 sRGB 取色，再在同一浏览器截图中对比亮面和暗面。倒角采用真实 45° 元素，使用单列取样避免窄角面挤入整张贴图。铁灰机座、顶盖、立柱和磁芯也使用独立贴图。用户提供的铜款截图原样保存在预览 reference 目录，仅作并排参考。四款均已定稿。

## 重建与校验

在仓库根目录执行：

```sh
python3 tools/wireless_power_assets.py build
python3 tools/wireless_power_assets.py check
node --check docs/design/wireless-power-art/preview/viewer.js
./dev check
```

修改 [生成器](../../../../tools/wireless_power_assets.py)后重建。`resources` 和预览页的 `assets.js` 是导出文件，直接修改会被覆盖。生成器只写本目录的资源、独立预览数据、验证记录和 `mods/ic2/build/wireless-power-art-v12-family.zip`。依赖 Python 标准库，不需要图片处理库。

[manifest.json](manifest.json)记录当前资源包 SHA-256。ZIP 与 manifest 均标记当前美术版本；不提交 ZIP、客户端或测试世界。包仅含 IC2 命名空间下的新资源，不替换原有特斯拉线圈。

## 在隔离客户端查看

把生成的 ZIP 放进一个独立 Minecraft 26.3 创造测试实例的 `resourcepacks` 并启用。可用原版物品模型组件查看：

```mcfunction
give @s minecraft:paper[minecraft:item_model="ic2:wireless_power_copper_tx_active"]
give @s minecraft:paper[minecraft:item_model="ic2:wireless_power_lapotron_rx_idle"]
give @s minecraft:paper[minecraft:item_model="ic2:wireless_power_composite_core"]
give @s minecraft:paper[minecraft:item_model="ic2:wireless_power_empty"]
```

物品本身仍是原版纸，展示的是新模型；资源包不会注册可放置机器。

可选展示台由 `python3 mods/ic2/art/wireless-power/build_showcase.py` 生成到 `mods/ic2/build/wireless-power-art-showcase`。复制该目录到新建测试世界的 `datapacks`，执行 `reload`。先执行 `gamemode spectator @s` 和 `tp @s 1.5 203 -6 0 24`，待附近区块可见后执行 `function wireless_review:setup`。场景会清理 `-7 200 -3` 至 `8 205 8`，并在 y=199 铺设展示台，只用于新建隔离世界。它展示物品展示实体，并会切换玩家到旁观模式，不验证实体方块放置或碰撞。

## 预览与验收边界

网页直接渲染交付 JSON 与 PNG；预览环境采用正交相机，另有接触阴影和简化面光照，不表示游戏里存在同样的投影。默认显示四款总览；逐款视图提供相应概念参考，铜款近景仍保留原始特写。脚本 URL 使用内容哈希，避免刷新后混用旧渲染脚本。拆装抬升只用于查看结构，没有实现内核装卸动画。状态灯是普通贴图动画，不承诺夜间全亮；端点电弧和声音尚未制作。

[本轮静态记录](../../../../docs/verification/wireless-power-art-v12-family/README.md)记录铜款冻结核对、四款外观与状态切换复核，仅经网页评审；[art-v4-copper 记录](../../../../docs/verification/wireless-power-art-v4-copper/README.md)保留上一轮游戏实拍，[art-v3 记录](../../../../docs/verification/wireless-power-art-v3/README.md)保留原截图。local19 已接入功能方块，当前电压、距离、损耗、配方及验收范围见[实现说明](../../../../docs/design/wireless-power-implementation.md)与[游戏验证记录](../../../../docs/verification/wireless-power-local19/README.md)。
