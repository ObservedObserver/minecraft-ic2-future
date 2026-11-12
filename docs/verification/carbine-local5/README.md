# 制式卡宾枪 local5：换弹与后坐表现

2026-11-11。按用户要求继续只打磨卡宾枪，保留 MC 原生手臂。目标是开火响应短促、瞄准连射较稳、换弹有清楚的抓握和就位节奏。这是本项目的手感调校，不是从 GTA5 提取或复刻的动作／后坐参数。

[动作预览](reload-and-recoil.mp4) · [瞄准画面](wide-ads.png) · [左手纤细模型](slim-left.png) · [使用说明](../../../mods/firearms/README.md)

预览来自最终生产 JAR 的实际客户端，按 tick 抽帧、20 FPS、无声、没有补帧。顺序为空仓换弹、腰射连射、瞄准连射、普通换弹。录制客户端分别限制为 60／30 FPS；视频本身不能展示完整 60 FPS 流畅度。

## 换弹

- 手和弹匣共用一个变换，拔出、带到下方、拿回、插入期间不再分别计算两套路径。原生手臂只改握点与朝向，保持模型、皮肤、袖子和统一比例。
- 拔匣在第 6 tick 开始，15 到 22 tick 在画面下方完成旧匣／新匣交换，30 tick 插到位；随后有轻微顶紧和回稳，普通换弹在 41 tick 前回到护木。
- 空仓换弹再移向机柄，40 到 44 tick 拉后，45 tick 释放，46 tick 机柄复位，54 tick 手回到护木。分别保持 44／56 tick 的原有换弹总时长。
- 插入和机柄释放仍对齐既有 30／45 tick 声音节点。服务端库存仍只在最终完成时交换，动画不提前转移弹药。
- 实机初稿拉机柄时前臂遮挡过大，经过两次姿态调整，改为从较低的侧面够到机柄，前臂向外、向远离镜头方向收。短暂操作仍会遮挡部分机匣，未靠缩短或拉伸原版手臂规避。

## 射击与晃动

枪身后退、枪口抬起、镜头短回弹和轻微横向摆动使用各自的阻尼弹簧。输入当下就有短促后退；回弹不反复振荡。瞄准时减弱枪身和镜头冲击，保留原来的每发 0.12°／0.24° 累积上抬，需要玩家压枪。

取消原先由射击直接驱动的镜头侧倾，枪身保留小幅横向变化；每次停火超过 0.3 秒重新开始短连射序列。转向的枪身旋转、呼吸和步行起伏减小，步行幅度平滑过渡，步态相位跟随移动推进。自身上抬不再进入下一 tick 的鼠标晃动计算，避免一次开火又触发额外晃动。

模型、皮肤渲染入口、GTA 声音、伤害、射速、配方、网络协议和存档格式保持。与 local4 比较，32 个 assets／data 文件逐字节一致，变化仅为客户端表现类和版本元数据，见 [产物对照](artifact.json)。

## 已验证

- 最终生产 JAR 加独立测试 JAR，20 项原生 GameTest 全部通过，见 [报告](packaged-gametest.xml)。包含换弹取消、库存守恒、连续射击额度和命中判定。
- [MotionChecks.java](MotionChecks.java) 针对最终 JAR 中的真实表现类，验证 15／30／60／144 FPS 时间分割下弹簧恢复一致、即时冲击、无反向振荡、瞄准减幅、复位、换弹接触点和连续性、30 tick 插入及 45 tick 机柄释放。5441 次采样断言不是 5441 个独立玩法场景。见 [输出](motion-test-output.txt)。
- [实际客户端检查](motion-client-results.json)：60 FPS 腰射与 30 FPS 瞄准连射，发数与实际音源次数一致，无重复空间声，停火后镜头／枪身回弹归零。空仓、普通、左手纤细模型换弹通过；暂停菜单恢复后必须松开再按才能继续开火。
- [原生手臂专项](arms-client-results.json)：普通／纤细皮肤、左右主手、左右袖子独立开关、隐身、取消原生手臂事件；不对称皮肤同时检查实际截图像素。所有测试皮肤和探针都在隔离客户端，不进入生产 JAR。
- 实机与测试服加载的 JAR 校验值一致，测试结束正常保存退出。本轮未再执行保存后 JVM 重进，未改存档格式。

实机脚本首轮读取到旧的录帧结果，提前判断换弹结束导致断言失败；修正为每次录制先删除对应结果、等待新结果写出，再重新完整验证。该失败保留为夹具问题说明，未计入最终通过结果。

产物 `firearms-neoforge-26.3.0-local.5.jar`，160037 字节。SHA-256 `c1a2cd0a3754df4e69f7904111bf2913598f8e60731f1a5ede45b6dd5be163ee`。

复现数值与客户端检查：

```sh
export JAVA_HOME="$PWD/.local/logistics-art/runtime/jre.bundle/Contents/Home"
mkdir -p .local/carbine-local5/motion-tests
"$JAVA_HOME/bin/javac" -cp mods/firearms/build/libs/firearms-neoforge-26.3.0-local.5.jar -d .local/carbine-local5/motion-tests docs/verification/carbine-local5/MotionChecks.java
"$JAVA_HOME/bin/java" -cp mods/firearms/build/libs/firearms-neoforge-26.3.0-local.5.jar:.local/carbine-local5/motion-tests dev.firearms.client.MotionChecks
python3 docs/verification/carbine-local5/final_jar_test.py
python3 docs/verification/carbine-local5/client.py start
python3 docs/verification/carbine-local5/verify_motion.py
python3 docs/verification/carbine-local5/verify_arms.py
```

启动前确认上一次隔离客户端已正常退出；`verify_arms.py` 最后保存并退出。命令是本机 macOS 验证入口，冒号 classpath 分隔符不作为 Windows 验收证据。

这是独立试玩版，未并入正式十四模组包、未修改发布锁或托管页。Windows 物理输入、真实远程联机、光影和整包组合仍未完整验收；最终手感需要用户实际试玩确认。
