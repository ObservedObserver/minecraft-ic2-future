# 盾构机 7×7 侧面碰撞修复

2026-11-23，IC2 Infrastructure local13 修复了大盾头后方的空气墙。车身和已安装盾头分别参与实体移动碰撞。卸盾后仍保留底盘对齐用的尺寸，盾头碰撞随装配状态消失。客户端和服务端用同一套规则，联机协议升至 4。[旧版复现](../boring-collision-local12/README.md)

## 核心改动

实体查询仍使用能包住整台车的外接箱，实际移动检查分别使用宽 3 格的底盘和前部 0.5 格厚的盾头。按车辆当前位置、朝向与已同步的装配状态生成碰撞形状。碰撞查询也能找到中心落在邻区块或下方区段的 7×7 盾头。[实体实现](../../../mods/infrastructure/src/main/java/dev/ic2/infrastructure/boring/BoringMachineEntity.java) · [碰撞查询](../../../mods/infrastructure/src/main/java/dev/ic2/infrastructure/mixin/BoringCollisionMixin.java)

## 原生测试

Java 25 和 NeoForge 26.3.0.83 下，使用修订 6 锁定的 IC2 local37 JAR 离线构建基建扩展。以最终 local13 生产 JAR 加载 GameTestServer，155 项全部通过。新增三项覆盖车身侧面、真实车身与盾头阻挡、卸盾、跨区块和垂直区段的盾头、旋转、非整格位置及乘客排除。同一组新增用例在 local12 上全部触发预期失败。既有 7×7 入水专项复测缺吸水模块与缺建材的整步回滚。[local13 报告](native.xml) · [local12 对照](old-native.xml)

## 同一旧车升级

在 macOS 隔离实例运行完整 15 模组。探针调用生存玩家的原生移动，测量客户端与集成服务端的实际位移。旧版的 2 格侧面路线只能走 0.7 格，升级后两端均走满 2 格。正面的实体盾头仍能挡人，卸下后两端同步释放该处空间。[探针](BoringCollisionPlaytest.java) · [逐阶段读数和加载的 JAR 哈希](client.json)

同一旧车升级后，从已进水的敞口起步。分别取下吸水模块或只留 1 块建材，施工停在原位，水源、库存、电量和盾头耐久保留。补齐后由原有驾驶输入包启动，探针在服务端每刻续上相同输入。连续两格共产生 436 个等长的行走刻，前方封板和侧壁落地，旧入口仍有水。

正常保存并重启游戏后，读回同一车辆 UUID、锚点 Z=2、161 块石砖、47,816 EU 和前方封板。再次测量时两端仍可走完整条侧面路线。

早期试跑分别遇到探针用户名超出登录限制、客户端空闲心跳打断探针输入。修正夹具后使用相同生产 JAR 重跑。本轮实机覆盖 macOS 单机与集成服务端。

## 本地安装包

`Minecraft26.3-Mods-BoringCollision-local13-Install.zip` 含 15 个生产 JAR。退出游戏，移出实例里同模组的旧 JAR，再将包内 `mods` 全部复制到实例。联机双方使用 local13。原存档可直接载入。

基础为修订 6，其余 14 个 JAR 逐字节一致。对应维护包 `Minecraft26.3-Mods-BoringCollision-local13.zip` 提供八份源码归档。完整维护包校验、安装 ZIP 校验、中文路径解压和复制到空实例均通过。测试世界和探针 JAR 没有打进整包。[文件大小及校验值](package.json)
