# 98K local14：圆形瞄准镜与拉栓同步

2026-11-13。按用户提供的 GTA 截图重新绘制圆形镜面、边缘暗角、刻度和绿色分段瞄准环。第一人称开镜、退镜和回镜使用连续阻尼过渡；开枪后伸手抬栓、后拉抽壳、推栓、锁闭共用 24 tick 时间线。原生手臂、已有枪声、制造、弹药、耐久、射速与伤害保持。玩法见 [98K 说明](../../design/firearms-98k.md)。

## 验证结果

- 最终生产 JAR 的 85 项原生 GameTest 通过，测试包独立，未进入生产 JAR。ShotVisual 序列化覆盖新增的栓动标记和射击序号。报告见 `packaged-gametest.xml`。
- 十五模组客户端实际输入录制，30／60 FPS 均通过。四段机械声音分别在开火后 6／12／18／20 tick 触发，各一次。第 12 tick 之前没有弹壳，第 12 tick 抽壳声与唯一弹壳同帧段出现；持续按右键自动回镜，正常 24 tick 节拍保持。音频事件采集与画面每帧采样见 `cycle30-final-*`、`cycle60-final-*`。截图序列为每游戏 tick 抽帧，不宣称每张都是 60 FPS 视频帧。
- 10 tick 人工延迟 ShotVisual 回执时，伸手阶段等待，随后完成抽壳，不额外生成弹壳；切槽取消后续机械声及抛壳。见 `late-confirmation-*`、`switch-cancel-*`。这是本地回执延迟注入，不替代真实远程网络测试。
- 第一人称右手普通、左手纤细模型及独立袖子开关走原生 RenderArmEvent。记录了皮肤、模型、手臂立方体宽度与袖子状态。背后第三人称越肩仍可用，见 `client-results.json` 与左右手截图。
- 16:9、16:10、4:3 实机截图保持镜面等比例，截图中顶部和底部可裁切大圆，绿色中心环不变形。遮罩绘制后结束 GUI stratum，HUD 与 Xaero 小地图完整显示在其上方。
- 卡宾枪对照仍立即抛壳，没有触发狙击机械声。R 逐发装满 5 发，背包 40→35；显式保存后新 JVM 核对 36 槽物品 ID、数量、名称、余弹、耐久、optic 与插匣状态。见 `pre-restart-inventory.json`、`client-results.json`、`restart-results.json`。
- 最终 JAR 的纯数值检查覆盖 15／30／60／144 FPS、快速反向输入、栓柄未解锁时不能后拉，以及时间线结束回到持枪姿态。见 `ScopeChecks.java` 与 `motion-checks.txt`。
- 生产 JAR 与实机加载 JAR 完全同字节，153 个旧 assets/data 条目除声音事件列表外全部保留，伤害参数类同字节。其他十四个 JAR 与 local13 完整包一致。见 `artifact.json`、`client-mods.json`。

![圆形镜面与完整 HUD](scope-1280x720.png)

![抽壳与原生右手](98k-case-flight.png)

## 实现和过程记录

`RifleCycle` 统一栓柄升起、纵向移动、主手接触与抬枪姿态；`RifleActions` 按射手和射击序号维护短期表现，只在服务端确认后播放机械声、生成弹壳，切槽／失焦／世界切换时清理。迟到确认不会补播已跳过的整段动作。机械音效是四段原创合成素材，不是新增 GTA 录音。

镜面由 `art/scope_assets.py` 解析生成，没有复制用户截图像素。截图参考原路径为 `/Users/observedobserver/Documents/Codex/2026-11-13/19/outputs/Windows 截图 2026-11-13/屏幕截图 2026-11-14 122304.png`。`ScopeOverlay` 用正方形贴图和相同的水平／垂直缩放保证圆形，`ScopeMotion` 使用带速度连续性的阻尼过渡。

初次构建未设置 JAVA_HOME，入口直接拒绝，随后指定现有 Java 25 完整构建。初版观察探针尝试 GLFW 改窗口尺寸，当前 MC 已改 SDL，探针编译失败；改用原生 Window.setWindowed 后通过，没有将此探针错误作为生产代码问题。第一轮截图暴露小地图被遮罩覆盖和弹壳太大，最终增加 stratum 边界并单独缩小 98K 弹壳，重新完成上述实机检查。

重进观察脚本第一次在客户端启动前读到了上一进程留下的 ready 标记，请求随后被启动清理而超时；确认新 JVM 实际 ready 后重跑通过，并将 ready 的清理前移到启动入口。原超时保存在 `restart-first-output.txt`，没有修改生产代码或重置存档。

## 边界

固定 4 倍镜，暂无画中画、变倍、调零或镜片折射。完整拉栓动作在第一人称，第三人称仍用原生举枪姿态；其他射手的机械声音与延迟抛壳使用客户端表现事件，真实远程多人未实测。Windows 和完整光影组合未新增验收。

本轮日志仍有已有的暮色 `TravellersWingsStatePacket` 在退出配置阶段读取玩家异常，发生在服务器保存之后；新 JVM 保存内容另行核对。离线验证账号还有 Realms 鉴权和外部更新查询告警。没有修改暮色或其他模组，也不宣称整包退出日志无异常。

## 完整包

`Minecraft26.3-Mods-Firearms-local14.zip`，15 个生产 JAR，仅替换 firearms。旧枪、配件、弹药和保存组件保持，协议升级为 9，两端同更。源码提交、大小与哈希见 `release.json`，完整 HTTP 下载与旧包保留结果见 `download.json`。安装见 [说明](installation.md)。

完整包大小 80,490,322 字节，SHA-256 `5ca568986a5a324565711c4d8ee8358bf3cf2f85d0b0f456912650cbf3254726`。中文路径解压及 15 个 JAR 复制校验通过。
