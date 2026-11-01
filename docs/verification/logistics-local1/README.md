# 独立物流 local1 验证 · 2026-11-01

基线 `10bfdbdf`，用户授权继续模组功能开发。Minecraft 26.3、NeoForge 26.3.0.83、编译 Java 25。JAR、大小和 SHA-256 见 [artifact.json](artifact.json)。本版为独立试玩模组，未修改 IC2／暮色源码或 `pack/mods.lock.json`。

## 已执行

- `./dev build logistics`：完整源码构建成功。
- `./dev gametest logistics`：22 项 `logistics:*` 原生测试通过，0 失败，见 [XML](gametest.xml)。统一入口检查实际报告命名空间，排除了仅执行原版 always_pass 的假通过。
- `python3 tools/logistics_assets.py build/check`：57 个方块模型、42 张贴图、15 条动画、1440 个模型面检查通过，见 [资源结果](static-check.json)。另有工具图标、活动臂模型入口与中英功能文本。原生客户端资源加载未记录物流模型／贴图缺失。
- `./dev check`：10864 个 JSON 解析通过，历史八模组锁定清单保持不变。
- `git diff --check`：通过。

原生测试包括三档主干优先、侧带等候与空位接入、实际方块 tick 运输、事务回滚与单槽容量、四方向斜坡连接、熔炉面向库存、精确物品组件过滤、目标塞满不扣源、NBT 保存、红石暂停、拆除不重复掉落、不同平面／高度路线连通性。工具测试调用 `ServerPlayer.gameMode.useItemOn`，验证扳手选择箱子与熔炉接口、实际生存铺设扣料、障碍／缺料拒绝及批量放置事件取消后的完整回滚。

## 最终候选 JAR 专服与重启

独立运行目录 `/tmp/logistics-local1-verify`，仅本机回环地址。服务端与客户端 `mods` 中 JAR 的 SHA-256 均与 [产物记录](artifact.json) 一致；未使用开发输出目录替换生产类。

在新的平坦世界搭建两条带：主路箱子 → 分拣器 → 平带 → 上坡 → 高架平带 → 下坡 → 平带 → 分拣器 → 目标箱，侧路箱子经分拣器和垂直带汇入。两箱分别放入 16 铁锭、16 铜锭。另设红石暂停的高速带保存铁镐（耐久损耗 17）与钻石，以及带精确铁镐过滤、指定双端接口的高速分拣器。

执行 `save-all flush` 与正常 `stop`，等待进程关闭，再以同一 JAR 重启。重启后核对：

- 暂停带上的铁镐组件、钻石和时钟保留。
- 分拣器来源、目标、访问面、过滤组件保留；冷却继续随实际 tick 运行，不能把恢复后冷却变化误认为保存失败。
- 原两箱均为空，目标箱恰好包含 16 铁锭和 16 铜锭，无剩余在途物品或数量差额。

客户端进入后再次供给同样的 32 个物品，目标箱累计 32 铁锭＋32 铜锭，两个来源箱和全部 11 格运输带均为空，见 [最终守恒核对](final-conservation.json)。

完整命令和响应见 [关服前](before-restart.json)、[重启后](after-restart.json)。测试使用正常保存关闭，不证明强制断电时多区块原子写盘，也未验证卸载边界。

## 客户端与未完成验收

以 Mojang 运行时 Java 25.0.1 启动相同 JAR 的原生客户端，成功完成 NeoForge 握手并进入上述独立服务器。加载三档资源、带上物品与活动臂渲染；将玩家定位到线路并装备带起点数据的铺设器，期间未出现物流异常。连接与场景设置见 [日志摘录](client-server-excerpt.txt)、[场景命令](client-scene.json)。离线测试身份出现的认证／Realms 警告不属于物流异常；开发运行时另有原版 `minecraft:end_of_frame` 后处理提示。

**尚未完成窗口截图视觉评审、真实鼠标与 Shift＋滚轮操作验收。** CUA 无法可靠绑定该 JVM 的 SDL 窗口，重复绑定发生超时，因此没有把“客户端进入世界、无异常”扩大为“画面和全部操作已人工验收”。两种工具的右键行为有原生服务端入口测试，但不能代替客户端键鼠验收。

初次将运行目录放在仓库文稿路径时，本机文件操作出现阻塞，服务端 watchdog 栈停在原版保存的系统 `unlink`；随后改用独立临时运行目录，完成正常保存重启。没有改系统权限、清共享缓存或操作玩家旧世界。

未执行完整八模组、IC2 所有机器、第三方特殊库存、Windows、多人长期压力、大规模传送带性能、跨区块卸载重载和 OIT 两种设置下的专项视觉验收。与 IC2 的兼容基于其公开标准库存能力；当前实际机器验证对象为原版箱子和熔炉。

## 复现入口

```sh
# JAVA_HOME 指向已有 JDK 25
./dev build logistics
./dev gametest logistics
./dev gradle logistics runGameTestServer logisticsRuntimeManifest \
  -I "$PWD/docs/verification/logistics-local1/runtime.init.gradle" \
  -Dlogistics.runtime.output="$PWD/.local/logistics-local1/runtime.json"
```

`launch.py server/client` 使用该运行时清单和运行目录内 `mods` 的候选 JAR，不加载源码目录。`LOGISTICS_VERIFY_RUN` 可指定新测试目录；默认 `.local/logistics-local1`。客户端默认连接本机 25596，运行目录须事先配置本地测试服务端、资源目录及测试身份。RCON 只用于本次隔离场景，不在模组中加入调试命令或生产探针。重现世界 fixture 可使用上述 JSON 中的命令，必须在新建测试世界执行。
