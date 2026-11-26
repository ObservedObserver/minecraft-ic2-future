# 盾构机清除蜘蛛网

旧盾构机用电钻的掉落判定决定能否挖掘。蜘蛛网需要合适的工具才会掉落，钻头因此把整步判成受阻。local15 用钻头的采掘等级检查等级限制，允许盾头清除同等级内需要其他工具的方块。钻头匹配时正常收料，清除蜘蛛网时照常扣电和计算盾头磨损。

普通电钻遇到黑曜石仍然停机。方块实体、不可破坏方块和保护事件仍参与整步预检。[开挖实现](../../../mods/infrastructure/src/main/java/dev/ic2/infrastructure/boring/BoringWork.java)

## 回归

- Java 25、NeoForge 26.3.0.83 和 IC2 local38。用同一份测试 JAR 加载 local13 与 local15 生产 JAR。local13 的蜘蛛网开挖、封板两项失败，原因均为 `drill`。local15 的 157 项全部通过，覆盖原有容器、基岩、保护事件、冷凝岩浆、入水和交通碰撞。含既有开发改动的工作树独立运行 `./dev gametest infrastructure -- --offline`，160 项通过。[旧版结果](old-native.xml) · [修复版结果](native.xml)
- `./dev check` 通过，解析 11,586 份 JSON。发布候选由修复提交的干净源码构建，编译使用已锁定的 IC2 local37，运行与整包使用已验收的 local38。发布版本由 Gradle 参数设为 local15，对应源码归档中也记录 local15。

## 同一台旧车升级

在 macOS 上，以 15 个生产模组启动中文客户端。测试探针通过客户端发送真实的驾驶包，用 local13 建立测试存档，再换成安装包中的 local15 进入同一存档。修复版通过普通电钻清除蜘蛛网和旁边的石头，前进一格。正常保存退出后用新进程重开，读回同一台车和施工结果。[探针](BoringClearancePlaytest.java) · [存档结果和实际加载的 JAR 哈希](client.json)

| 阶段 | 车辆 Z 坐标 | 电量 | 盾头磨损 | 蜘蛛网 | 仓内圆石 |
| --- | ---: | ---: | ---: | --- | ---: |
| local13 前进受阻 | 8 | 65,536 EU | 0 | 保留 | 0 |
| local15 向北完成一步 | 7 | 65,356 EU | 2 | 已清除 | 1 |
| local15 保存重进 | 7 | 65,356 EU | 2 | 已清除 | 1 |

实机验证范围为 macOS 单人客户端和集成服务端，使用布置的矿道场景。Windows 启动与远程联机本轮未实测。

## 本地安装包

`Minecraft26.3-Mods-BoringClearance-local15-Install.zip` 包含 15 个生产 JAR、安装说明、许可和校验清单。退出游戏后移出同名模组的旧 JAR，将安装包中的 `mods` 全部复制到实例。联机双方使用同版模组。

整包基于 local13 安装包，合入此修复及此前已单独验收的 IC2 local38 和枪械 local34。验证了安装 ZIP、中文路径解压、15 个 JAR 及维护包的 8 份源码归档。该本地候选使用独立锁定清单。[文件和校验值](../../../pack/history/mods-boring-clearance-local15.lock.json)
