# 火神机枪 local36 黑色金属涂装

机匣主色为石墨黑（`#373a3f`），弹箱略深（`#303337`）。枪管的钢灰色比机匣亮一档，盖板边缘和螺栓用更亮的冷灰勾出轮廓。金属表面的浅色拉丝直接画在图集里，原版光照下就能看见。弹链沿用原来的红铜色，两道橙色标记仍能指示枪管转动。[美术源文件](../../../mods/firearms/art/vulcan_machine_gun_art.py)

![相同角度和光照下的两版火神机枪，以及新机匣、枪管细节](model-preview.png)

## 游戏画面

在 macOS 的 15 模组客户端放置并操作了最终 JAR 中的火神机枪。空座时能看清四个支脚和六个枪口，上座后能从深色机匣上方看清红铜弹链。两张截图都取自游戏客户端。[放置全景](placed.png) · [第一人称连射](first-person.png)

## 资源与安装

local36 的成品 JAR 与 local35 逐条比对，只有火神图集和模组版本元数据发生变化。两版的 95 个 Java 类、枪械模型、音效与配方逐字节一致。重新运行火神美术生成器得到相同的图集。[材质与 JAR 对照](asset-check.json)

使用 Java 25 执行 `./dev build firearms -- --offline`，`./dev check` 通过。独立 GameTest 服务端以 local36 生产 JAR 和 local35 的测试夹具运行 `firearms:*`，130 项全部通过。[测试报告](gametest.xml)

本地安装包 `Minecraft26.3-Mods-Vulcan-local36-Install.zip` 含 15 个模组，其余 14 个 JAR 与 local35 安装包相同。退出游戏，移出同名旧版，再将包内的 JAR 复制到实例的 `mods` 文件夹。联机协议为 17。[文件与 SHA-256 清单](../../../pack/history/mods-vulcan-local36.lock.json)
