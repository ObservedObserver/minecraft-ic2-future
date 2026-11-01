# 特斯拉远程输电线圈美术资源

当前为 `art-v3-band`。用户认可概念图，并要求初版尽量还原其中的材质。资源采用单格机座、三道方形绕组、可拆内核、米白绝缘件与顶部谐振帽。铜、金、复合、兰波顿四种内核沿用概念配色。

[打开交互预览](../../../../docs/design/wireless-power-art/preview/index.html)，可查看四级总览、单台装置、拆装和独立内核，并切换发送／接收、工作／停机，拖动旋转和滚轮缩放。[概念图](../../../../docs/design/wireless-power-art/v1/README.md)保留作造型参考。

本目录是 IC2 美术暂存区，没有加入生产资源目录。尚无新方块注册、内核槽、配对、电量计算、配方或可玩的更新 JAR。21 套物品模型定义用于评审各外观，不代表要注册 21 种功能机器。

## 当前资源

- 21 个 Minecraft 原生立方体模型：空机座 1 个、独立内核 4 个、四级的发送／接收与工作／停机组合 16 个。
- 31 张原创像素贴图。金属和面板主要为 64px；绕组、端口、标记、水晶及灯为 32px。4 张状态灯含 4 帧动画，每帧 5 tick。
- 一个待接入的方块状态定义，预留 `core=none/copper/gold/composite/lapotron`、`mode=tx/rx`、`active` 和四向 `facing`，共 80 个组合。空内核状态统一使用暗灯空机座。
- 中英文名称、三维物品显示变换和资源清单。

所有装配几何位于 `[0,16]` 坐标内，最高点为 15.8/16 格。机座主轮廓宽深为 12.8/16 格，顶面高 6/16 格。内核自 6.15 延伸至 15.8 格坐标。绕组外宽 6.8/16 格，每道高 1.45/16 格，径向厚度为 0.5/16 格，层间留出 0.8/16 格黑色间隔。前面板箭头区分发送与接收，指示灯位于正面观察者右侧。后部端口和内核一至四道标记用于识别接口与等级。

材料由可编辑代码绘制，未把概念图裁剪或投影成贴图。第三轮依据用户纠正收细内芯、减薄绕线并提高带面宽厚比，采用对比更明显的 32px 色块，同时加厚和缩紧机座。铜芯保留米白绝缘件，金芯采用黑色端部，复合芯采用竖向红水晶，兰波顿保留淡青绝缘件和相邻两面的蓝水晶。显示效果仍需用户评议。

## 重建与校验

在仓库根目录执行：

```sh
python3 tools/wireless_power_assets.py build
python3 tools/wireless_power_assets.py check
node --check docs/design/wireless-power-art/preview/viewer.js
./dev check
```

修改 [生成器](../../../../tools/wireless_power_assets.py)后重建。`resources` 和预览页的 `assets.js` 是导出文件，直接修改会被覆盖。生成器只写本目录的资源、独立预览数据、验证记录和 `mods/ic2/build/wireless-power-art-v3.zip`。依赖 Python 标准库，不需要图片处理库。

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

网页直接渲染交付 JSON 与 PNG；预览环境采用正交相机，另有接触阴影和简化面光照，不表示游戏里存在同样的投影。宽屏总览为一排四台，窄屏为两行两列。拆装抬升只用于查看结构，没有实现内核装卸动画。状态灯是普通贴图动画，不承诺夜间全亮；端点电弧和声音尚未制作。

[本轮验证与游戏实拍](../../../../docs/verification/wireless-power-art-v3/README.md)保留本轮薄绕组、厚机座调整的证据；[上一轮记录](../../../../docs/verification/wireless-power-art-v2/README.md)仍保留原截图。后续接入 Java 时仍须验证实际方块朝向、状态同步、碰撞、区块保存与资源重载。电压、距离、损耗和配方继续以[玩法草案](../../../../docs/design/wireless-power.md)中的待定事项为准。
