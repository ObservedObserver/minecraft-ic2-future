# 卡宾枪 local11 越肩瞄准验证

2026-11-13。Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25，基线为本目录 `base.lock.json` 记录的 local10 十五模组完整包。

最终生产 JAR 的 66 项原生测试通过，包含 13 项新增肩射与姿势测试。实际十五模组客户端完成 28 项主场景记录、两个俯仰极限与压缩镜头补查，以及正常保存后的新 JVM 重进。原生手臂、枪声和全部 96 个 assets/data 文件与 local10 逐字节一致；其余十四个生产 JAR 保持原样。

## 实际结果

| 检查 | 结果与证据 |
| --- | --- |
| 最终 JAR 原生规则 | [66 项 XML](packaged-gametest.xml)，0 失败；近中远 2／16／48 格目标、64 格范围、墙角、无效参数、射速共用、姿势超时与不加载新地形 |
| 右键进入／松开 | [逐帧分析](frame-review.json)，30 FPS 采样间隔中位数约 33 ms，60 FPS 约 17 ms；进入与退出均单调过渡，最终偏移一致，人物不遮中心准星 |
| 镜头碰撞 | 后墙、约 0.95／1.16／1.48 格的中间距离、侧墙、低顶和窄空间均未进入实体方块；压缩到人物范围时正确隐藏本地人物 |
| 近距离射击 | 牛身体与头部高度各命中，单发健康值 100 → 96.5；牛无爆头倍率，此项只验证准星校正 |
| 墙角 | 镜头准星看到牛，但角色射线被墙挡住；受阻提示可见，射击后目标仍为 100 健康值 |
| 第一人称与换弹 | 实际射击、R 换弹与弹药总量通过；第三人称按住瞄准换弹时镜头放低，结束后恢复 |
| 状态恢复 | F5 正面／第一人称、菜单、切物品、旁观和坐乘均清除偏移；左主手和纤细皮肤可用 |
| 俯仰极限 | [补充记录](edge-results.json)：正上／下方各接受 8 发，各采样 121 帧，渲染与射击意图俯仰差最大约 0.000013° |
| 旧存档与重启 | local10 存档原有弹匣 3 发和散弹 61 发在任何夹具修改前对照通过；本轮实际逐颗装弹后正常保存，新 JVM 仍保留 3＋61；镜头状态清空 |
| 光影 | 本机实际开启既有 Complementary Reimagined r5.9.3，确认越肩取景、人物与准星显示；不代表所有光影场景已验收 |

主结果为 [camera-results.json](camera-results.json)，正常重启为 [restart-results.json](restart-results.json)。[产物比较](artifact.json) 检查协议 7、唯一相机位置访问转换，以及测试探针未进入生产包。

![越肩瞄准](aim-60fps.png)

![墙角受阻仍可看见目标](target-corner.png)

![本机光影下的越肩画面](shader-aim.png)

## 保留的首次失败

首次实机执行在光影截图异步写入未完成时读取 PNG，验证脚本报错，见 [原始输出](initial-screenshot-timing/client-output.txt)。同次 JVM 的探针早于两个新增压缩夹具编译，首次对应两项不计入覆盖。改为等待图片完整解码，保留首次记录，正常退出后重新复制 local10 存档并启动最新探针，完整重跑通过。生产 JAR 未因该验证问题修改。

本轮没有替换原生皮肤或修改制造、弹药、耐久、伤害、后坐参数；只新增后方第三人称相机、眼睛射线向准星目标校正和远端持续举枪状态。

`CarbineProbe.java` 保留此前制造、补弹、换弹、皮肤和保存命令，另加摄像机观测与固定场景。探针单独编译成测试 JAR，不进入生产模组或发布包。读取真实 `Camera.position()`、朝向、眼睛位置、镜头到玩家的距离、准星射线、遮挡状态和最终开火特效；帧采样发生在 `RenderFrameEvent.Post`。F5、射击、使用和 R 通过原版键盘分发入口触发。截图记录屏幕中央 9×9 像素，并已查看越肩、墙角和光影画面。

## 实机执行顺序

先生成最终 local11 生产 JAR、GameTest JAR 和 `mods/firearms/build/runtime.json`。隔离实例在 `.local/carbine-local11/after`，从 local10 隔离实例复制存档。首次运行必须保留该副本，验证脚本会在任何 `setup` 前检查弹匣 3 发、散弹 61 发和其他保存字段。重复执行全套脚本前，应重新复制原 local10 存档，不能拿被本轮夹具改写的存档冒充升级验证。

```sh
python3 docs/verification/carbine-local11/final_jar_test.py
python3 docs/verification/carbine-local11/client.py start
python3 docs/verification/carbine-local11/verify_camera.py
```

等待客户端正常退出后，在新 JVM 验证保存重进。

```sh
python3 docs/verification/carbine-local11/client.py start
python3 docs/verification/carbine-local11/verify_restart.py
python3 docs/verification/carbine-local11/client.py quit
python3 docs/verification/carbine-local11/check_artifact.py
```

`verify_camera.py` 检查进入后方第三人称、右键瞄准和释放，记录 30 与 60 FPS 的逐帧坐标；检查后墙、不同压缩距离、侧墙、天花板和窄空间；检查近处牛的身体与头部高度是否由准星射中，并检查完全遮挡和墙角不能隔墙伤害。牛不在爆头白名单中，这两项只检查准星与命中，不检查爆头倍率。

另检查 F5 前后视角、菜单、切物品、旁观和坐乘时清理镜头状态，左主手与纤细皮肤，第一人称实际射击及原生 R 换弹，以及后方视角持续按住瞄准时换弹放低、完成后恢复。最后通过实际持用弹匣补弹，正常保存退出，再检查新 JVM 的弹药、弹匣和镜头重置状态。

可选光影测试只复制已有本地 Complementary 文件，不联网下载，也不纳入交付 ZIP。在首次执行主脚本前准备。

```sh
python3 docs/verification/carbine-local11/prepare_shader.py
CAMERA_SHADERS=1 python3 docs/verification/carbine-local11/verify_camera.py
```

局部测试不代替 Windows 物理输入、真实远程多人、全部姿态和完整光影兼容性验收。失焦、死亡／重生与换维度的全部实机组合尚未穷举；服务端状态清理与不支持姿态已有原生规则检查。远端静态举枪有网络状态逻辑与原生测试，尚未做第二台电脑观察。首版固定右肩，不含自由环绕、掩体吸附或完整第三人称换弹。左主手模式的枪身在右肩镜头下可能被身体挡住更多，但准星可见；贴墙时枪模型仍可能进入墙面，实际命中受遮挡检查限制。

## 产物与交付脚本

`check_artifact.py` 限定变更为摄像机、射线、举枪同步及相关入口类；要求新增窄范围 `Camera.setPosition(Vec3)` 访问转换、协议 7，并逐项比较全部 assets/data 与 local10 的字节。客户端受测十五个 JAR、服务端受测 firearms JAR 与候选最终 JAR 必须匹配，其余十四个模组必须与旧锁一致。

通过验证并提交完整 `mods/firearms` 源码后才可打包。`package.py` 检查该目录无未提交或未跟踪文件，保存 HEAD 对应源码 ZIP，输出候选锁，并检查中文路径解压与十五个 JAR 复制。它不更新当前包锁或 LAN。

```sh
python3 docs/verification/carbine-local11/package.py
python3 docs/verification/carbine-local11/publish.py
```

`publish.py` 使用现有 LAN 目录和服务，保留 local10 下载，校验新旧完整 HTTP GET 后将旧锁归档为 `pack/history/mods-firearms-local10.lock.json`，再替换当前包锁。发布结果以本目录 `release.json`、`download.json` 和最终包锁为准。

## 完整包交付

[局域网下载首页](http://192.168.1.6:8778/) · [完整 local11 ZIP](http://192.168.1.6:8778/Minecraft26.3-Mods-Firearms-local11.zip)。包内 15 个生产 JAR，只更新 firearms；旧 local10 完整包保留。中文路径解压／复制与新旧完整 HTTP GET 校验通过。

- 包名：`Minecraft26.3-Mods-Firearms-local11.zip`
- 大小：71973132 字节
- SHA-256：`b343a33998d3248c88aacfe2e9d11b6866c9b2365833f59624621275a6740062`
- 源码：2026-11-13，`feat(firearms): add over-shoulder aiming with authoritative shots`，提交 `192943e040b3bf35dbe647db6fedb2cf6790d6a7`。随包源码 ZIP 从该提交导出。
- 锁定清单：`pack/mods.lock.json`；旧锁归档 `pack/history/mods-firearms-local10.lock.json`。

仅本次私人局域网内测。现有 GTA 声音来源记录随包保留；不包含测试探针、测试存档、启动器、游戏本体或光影包。
