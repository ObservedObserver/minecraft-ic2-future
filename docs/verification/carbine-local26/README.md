# 红点光影坐标修复 local26

修复用户实测的红点随左右转向漂移、站定瞄准也看不到的问题。原因是 Iris 的手持渲染姿态已在相机坐标中，而旧代码把世界方向直接转换到该姿态。原版手持姿态包含逆相机旋转，所以同一段代码在原版正常，在光影下依赖世界朝向。

## 修正

`ReflexProjection` 将当前 model-view 和枪的 pose 合并，再以世界相机旋转转换实际瞄准方向。用世界投影和手持 FOV 的比例补偿两种视野，避免转向时红点投影与射击中心方向不一致。不判断光影名称，不依赖 Iris API。

红点仍是镜片平面上的模型，仍按镜片内侧椭圆裁剪；不会退回到屏幕上固定画红点。原生手臂、枪械晃动、模型与纹理、声音、GUI 图标、伤害、散布、射程、保存和协议 12 均保持。红点表示散布前的射击中心方向，不预测每发随机落点。

## 验证

- 最终生产 JAR 构建通过，108 项原生 GameTests 通过，见 packaged-gametest.xml。
- 最终 JAR 842 项投影检查通过：原版和 Iris 坐标路径、不同朝向／俯仰／左右手／FOV、世界与手持屏幕点一致、镜片外和背向拒绝。
- 十五个生产 JAR 加独立测试探针，在 macOS 实际客户端录制。旧 local25 与新 local26 都检查东西南北与上下俯仰。旧版光影朝南没有点，朝北有点；新版六个视角均可见。原版渲染也做六方向对照。
- 新版光影连续转向、快速转向、瞄准走动、连射、左主手各记录 25 tick。截图每条件选取三个样本，见 motion-contact-sheet.png；全部原始帧保留在 .local/carbine-local26/after/screenshots，完整单图也归档到 .local/carbine-local26/document-captures。走动速度 0.03，瞄准阻止奔跑；连射扣弹且命中靶牛。
- 正常保存，退出 JVM 后重启，逐槽对比枪、弹药、瞄具和磨损；见 client-results.json 和 restart-results.json。
- 产物比较只有版本元数据、ReflexSight 及其嵌套类、ReflexProjection 改变。所有 assets/data 和服务端类字节一致，其他十四个生产 JAR 与 local25 一致。

测试光影为整合包已有的 ComplementaryReimagined_r5.9.3-IC2OreGlow.zip，Iris 1.11.7。用户仅确认开启光影，未提供具体名称。该光影的曝光／泛光会把点芯提亮到近白色，周围带红光；本轮未改既有发光材质。未新增 Windows、其他光影和真实远程多人验收。测试探针不会进入交付包。

![六方向原版与光影对照](direction-comparison.png)

![旧版朝南缺失](before-shader-south.png)
![新版朝南正常](after-shader-south.png)
![转向走动连射及左手](motion-contact-sheet.png)

## 使用

完整包为 `.local/releases/Minecraft26.3-Mods-Firearms-local26.zip`。退出游戏后移出旧版同名模组，复制全部 15 个 JAR；也可仅替换 firearms local26。旧存档无需迁移。安装说明见 installation.md；交付校验见 release.json 和 download.json。
