# 唱片模组美术 art-v1

2026-11-06，生产版本 music local2。四类美术均使用自有资源，移除纸、原版 cat 唱片、唱片机侧面和透明职业贴图占位。

## 视觉设计

- 演唱会门票：奶油色票面、青绿撕票联、黄铜边缘、音符和红色印记，32×32。
- 唱片：黑胶沟纹、音符中心标签。一级青绿、二级紫色、三级及以上金色，均为 32×32。颜色仅表达档次，不引入新等级、价格或曲目。
- 唱片柜：深胡桃木、黄铜固定件、青绿音符牌、两层唱片封套、底部抽屉，顶部有黑胶展示。前、侧、顶、背面各 32×32，完整方块模型。四向放置，正面对玩家。
- 唱片商：青绿马甲、奶油色衬衫、黄铜扣和黑金耳机。64×64 职业覆盖纹理，保留原版村民脸、鼻子与下身，按真实村民 UV 排列。

## 来源与生成

使用内置 imagegen 工具生成，未使用 CLI/API 备用模式。提示词与输入说明见 [prompt-set.md](prompt-set.md)。`source` 保存四张原始生成图，全部已复制到仓库。村民参考图仅用于核对原版 UV 坐标，不作为运行依赖。

`textures` 是游戏像素尺寸的正式美术源，生产资源由 `tools/music_catalog.py` 调用 `tools/music_assets.py` 同步到 `src/generated/resources`。物品和柜面按最近邻取样；`merchant-uv.json` 定义生成服装面板到原版模型的 UV 排布。转换不绘制额外像素、不调色、不模糊，排除未使用区域中的生成边缘杂点。九张纹理的导出可逐字节复现，校验清单为 `texture-sha256.json`。

仓库根目录命令：

```sh
# 仅当修改 source 或 UV 排布后重导出，需要 ImageMagick。
python3 tools/music_art_export.py
python3 tools/music_assets.py build
python3 tools/music_assets.py check
./dev build music
```

普通构建和一致性检查仅依赖 Python 标准库，不调用生成服务或 ImageMagick。后续导入歌曲自动选择这些正式唱片纹理，空目录 JAR 也包含全部美术，不注册虚构歌曲。各曲目未来可以再扩展专属封面，目前同档次共享标签样式。

游戏检查与截图见 [local2 验证](../../../../docs/verification/music-art-local2/README.md)。
