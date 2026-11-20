# 客户端助手的生物高亮

local4 已实现。右 Shift → 功能打开「生物高亮」，右 Shift → 参数 → 高亮距离可按整格输入 1–128。旧配置默认 32 格，保存半径后立即生效。实现使用独立的单色模型遮罩，各部件重合处只填色一次。相机的世界画面完成后合成，手持物随后正常绘制。[使用说明](../../mods/client-utilities/README.md) · [实机记录](../verification/client-utilities-local4/README.md)

## 初始研究

2026-11-19。基于 Minecraft 26.3、NeoForge 26.3.0.83 和助手 local3 的静态可行性研究。

可以在右 Shift 助手中增加独立的「生物高亮」开关。瞄向一堵实心墙时，玩家可以看见墙后附近生物的半透明剪影，分辨头、身体和四肢；生物走出墙后，同一层颜色继续贴合它的动作。客户端只处理服务端已经同步到当前世界的实体。这个范围足以支持单机和联机的本地显示，无需服务端为生物添加发光效果。

## 本地 JAR 里的对应功能

下载目录中的 `meteor-client-26.3-17.jar` 与[此前研究](../verification/meteor-client-study/README.md)的 SHA-256 一致，为 `9767e91e773ac5dfb27fdd29e5378e1ce41007dedd432db3a4223b3affb62e7f`。它使用 Fabric。最接近需求的是 ESP 的 Shader 模式。这个版本默认选玩家，支持按实体类型选目标，同时绘制边缘和内部填色，默认填充透明度参数为 0.30（即 30% 不透明度）。[对应版本的 ESP 源码](https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/systems/modules/render/ESP.java)

本次检查了 JAR 内的 `EntityOutlineShader` 字节码和 `assets/meteor-client/shaders/post-process/outline.fsh`。上游把选中实体当前帧的模型交给独立绘制队列，画到单独的图像。像素程序对模型内部乘以填充不透明度，对轮廓外附近的像素计算描边，最后叠回画面。这解释了为什么手脚能跟着动画移动，身体内部也能显色。[模型提交](https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/mixin/LevelRendererMixin.java) · [画面合成](https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/utils/render/postprocess/PostProcessShaders.java)

## 在整合包里怎么接

- **开关和目标。** 复用助手已有的功能页、「全部关闭」和退出世界时的清理逻辑。首版建议默认关，打开后以玩家为中心显示 32 格内的怪物、动物和村民，排除玩家。32 格是建议的试玩半径。显示条件单独判断，以便自动攻击关闭时仍能看见生物。[助手菜单](../../mods/client-utilities/src/main/java/dev/clientutilities/UtilitiesScreen.java) · [开关管理](../../mods/client-utilities/src/main/java/dev/clientutilities/Controller.java)
- **模型和遮挡。** 优先试用当前版的实体渲染状态，按距离和视野筛选，把本帧模型画进助手自己的遮罩。遮罩使用独立深度，让墙后的模型也能写入，同时保留生物自身和相互之间的前后关系。合成时只给遮罩覆盖的身体加色，可再加细边。仓库的暮色渲染器已有提取状态和按相机位置提交模型的实例。独立遮罩的绘制目标与合成时机仍需做原型验证。[暮色多部件渲染器](../../mods/twilightforest/src/main/java/twilightforest/client/MultipartRenderDispatcher.java)
- **工作量。** 菜单和筛选改动小，整体评估为中等。成本集中在模型绘制与光影合成，无需重建地形网格。开启时按距离筛选后再提交模型，关闭时跳过遮罩绘制。暮色的独立部件有自己的提交路径，单画 Boss 主体可能漏掉娜迦身体或冰雪女王的冰盾。[整包渲染依赖](../../pack/mods.lock.json) · [冰盾验证记录](../verification/twilight-queen-local10/README.md)

## 原型怎样判断通过

先让一只僵尸和一只牛在实心墙后移动，只开启生物高亮。用同机位核对完全遮挡、走到墙边、走出墙面三个时刻的内部填色和四肢姿势。再检查半径内外、关开功能、原版发光实体与换世界，确认高亮能立即清除且原版描边正常。最后在整包中对照光影关闭和 Iris + Complementary 开启的画面，检查暮色多部件生物，并在同一密集刷怪场景比较开关前后的帧耗时。

本次已核对本地文件、上游固定版本和仓库入口，尚未构建试玩 JAR 或做画面与性能实测。
