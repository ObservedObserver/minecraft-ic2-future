# 7×7 盾构机车身侧面的空气墙

2026-11-23 在修订 6 的 IC2 Infrastructure local12 确认。静止盾构机换上 7×7 盾头后，玩家会在盾头后方、车身侧面的空地撞停。拆下盾头后，这台车仍会挡住同一条路线。

## 原生移动对照

在有平整地板的空场地，让同一个生存模式测试玩家从东侧靠近一台朝北的静止盾构机，路线对准车身中段。终点离车身中线 2.5 格，离车身外缘 1 格，整条路线都在盾头后方。探针通过原版 `ServerPlayer.move(MoverType.PLAYER, …)` 请求位移，读取最终玩家坐标和水平碰撞标志。

| 同一台车的测试场景 | 请求位移 | 实际位移 | 水平碰撞 |
| --- | ---: | ---: | --- |
| 3×3，走向车身侧面的空地 | 2.000 格 | 2.000 格 | 无 |
| 3×3，走向实体车身 | 2.500 格 | 0.700 格 | 有 |
| 7×7，走向同一处空地 | 2.000 格 | 0.700 格 | 有 |
| 7×7，从正面走向盾头侧翼 | 1.100 格 | 0.450 格 | 有 |
| 拆下 7×7，走向同一处空地 | 2.000 格 | 0.700 格 | 有 |

GameTestServer 加载了与修订 6 锁文件哈希一致的基建扩展 local12 和 IC2 local37 JAR。在隔离运行目录，用原有基建 GameTest JAR 的场地和车辆夹具，临时编译并注册 [复现探针](BoringCollisionProbe.java)。单独运行 `--tests ic2_infrastructure:boringcollisionprobe.sevenwideheadblocksemptyspacebesidechassis`，一项测试通过，包含五组坐标与碰撞断言。[读数和 JAR 校验值](native-results.txt)

## 根因

`shapes()` 分别定义了宽 3 格、高 2.3125 格的车身和位于最前方、厚 0.5 格的盾头。施工和行走预检使用这两个独立的盒子。玩家移动走另一条路径，原版 `EntityGetter.getEntityCollisions()` 会把盾构机的 `getBoundingBox()` 转成实心碰撞形状。[盾构机实体源码](../../../mods/infrastructure/src/main/java/dev/ic2/infrastructure/boring/BoringMachineEntity.java)

盾构机的 `makeBoundingBox()` 用 `AABB.minmax()` 返回车身与盾头的外接长方体。7×7 盾头把车身那一段也撑到 7 格宽、7 格高，左右各多出 2 格空气碰撞。卸盾时 `syncParts()` 保留最近盾头的尺寸以维持安装对齐，渲染按装配标记隐藏盾头，但 `makeBoundingBox()` 仍按原尺寸计算。

本轮复现覆盖服务端原生位移，未进行 Windows 客户端按键试玩。生产源码及安装包未修改。探针和读数已归档，临时测试世界与构建目录已清理。
