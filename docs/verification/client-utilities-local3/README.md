# Client Utilities local3 自由攻击视角

右 Shift → 参数 → 攻击设置 → 攻击视角。默认“自由”，近处符合条件的怪物即使在侧面或身后也可命中。启用“跟随目标”可以恢复旧版自动转向。旧配置里的 `rotate` 无法区分默认开启与玩家主动开启，因此两种旧值都升级为“自由”。新版的明确选择由 `faceTarget` 保存，其他设置沿用。

参考用户提供的 Meteor Client 26.3-17。它的 KillAura 在 `None` 模式直接交给原生攻击入口处理。助手沿用自己的碰撞箱采样、遮挡判断、冷却及目标保护。在自由模式下不向玩家写入目标角度，也不发送额外转向数据。原版按当前朝向产生横扫表现和方向性击退。[Meteor KillAura 对应版本源码](https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/systems/modules/combat/KillAura.java)

## 实机验证

macOS，Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25。隔离客户端加载完整包对应的 15 个生产 JAR。测试探针通过原生入口触发操作，读取集成服务端血量和客户端、服务端朝向。

- 14 项 JUnit 通过，覆盖旧配置和新配置的默认值、显式跟随保存重读。
- 13 项视角专项通过。无遮挡、半砖脚口、顶置铁活板门、侧缝和幼年僵尸脚口均从背对目标的角度命中，抽样检查的客户端与服务端角度均为偏航 165°、俯仰 7°。战斗中改变朝向后保持新角度。完整墙、超距、命名生物和宠物场景未造成伤害。主动开启隔墙可命中，切到跟随会转向露出的脚部。
- 20 项功能回归通过，含纳米剑真实扣电、进食优先及恢复攻击、自然咬钩与重抛。10 项菜单与输入测试通过，含右 Shift、攻击视角按钮、GUI 缩放及重绑使用键。
- 正常保存退出并用新 JVM 打开同一测试存档，设置和库存保留，自动功能关闭。再次开启自动攻击，背对半砖脚口仍能命中。

首次专项脚本的传送命令以服务端命令源坐标为基准，另有偏航 180° 被原版规范化为 −180° 的断言问题。修正测试夹具后原生产 JAR 通过。第二次退出的日志仍记录暮色旅行者之翼已有的配置阶段异常，随后游戏关闭，保存重读已在此前通过。完整记录及复验脚本保存在本地 `.local/client-utilities-local3/`。Windows 物理输入、远程服务器及完整光影未验收。

## 安装

退出游戏，解压 `Minecraft26.3-Mods-Utilities-local3.zip`，移出同名模组旧 JAR，将包内 15 个 JAR 复制到实例的 `mods`。服务端可沿用当前版本。其余十四个 JAR 与暮色 local10 完整包逐字节一致，旧锁归档至 `pack/history/mods-twilightforest-local10.lock.json`。中文路径安装、新旧完整 ZIP 和单独助手 JAR 的局域网下载哈希已核对。[完整包下载](http://192.168.1.6:8778/Minecraft26.3-Mods-Utilities-local3.zip)
