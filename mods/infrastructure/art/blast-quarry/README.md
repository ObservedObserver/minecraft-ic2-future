# 爆破矿机模型资产

美术评审版 art-v1，未接入游戏。完整清单、尺寸、待定规则和检查记录见[美术说明](../../../../docs/design/blast-quarry/art-v1.md)，[交互查看](../../../../docs/design/blast-quarry/model-preview/index.html)。

- `geometry.json`：全部 10 组、214 个立方体及面 UV。
- `*.bbmodel`：每组独立的 Blockbench free-format 工程，内嵌图集，可编辑。
- `quarry.png`：1024×1024 图集，左半保留旧盾构图集像素供两插盒复用，右上为新模型像素材质。
- `manifest.json`：生成产物 SHA-256。
- `tools/blast_quarry_assets.py`：可重建的几何与贴图源，需要 Python 3 与 Pillow。

```sh
python3 tools/blast_quarry_assets.py build
python3 tools/blast_quarry_assets.py check
```

改模型应改生成器后重建。直接在 Blockbench 编辑后的文件不会自动回写生成器，需要人工合并；执行 build 会覆盖同名导出文件。

坐标单位 16 = 一格；正面 -Z。旧吸水／冷凝插盒仅平移到局部原点，保持尺寸、材质 UV 与立方体划分。未修改盾构旧资产。

当前文件留在 art 目录，不加入生产资源；等待用户评审后再决定注册、渲染、动画和游戏逻辑。
