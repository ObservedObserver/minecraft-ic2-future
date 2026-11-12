# 制式卡宾枪 local7：工作台美术重做

2026-11-12。将 local6 的两个通用金属箱外观改为独立军械维护台和弹匣压装台，保留单方块占地。玩法、枪械手感、原生手臂和声音继续沿用 local6。

![实际游戏中的两种工作台](workshops-detail.png)

[俯视细节](workshops-top.png) · [背面](workshops-south.png) · [枪械工作台界面](bench-screen.png) · [装弹台界面](loader-screen.png) · [美术规范](../../design/firearms-art/workshops.md)

以上均为实际 Minecraft 客户端截图，无光影、未加后期效果。图中的三条顶部弹药、样例弹匣和台面枪械为固定装饰，不跟随库存变化，也不产出额外物品。

## 外观变化

- 枪械工作台：46 个长方体部件，增加维修垫、简化卡宾枪、台钳、工具盒、螺丝刀、零件槽、双抽屉和柜板。
- 快速装弹台：49 个部件，开放压装架、导杆、压头、顶部弹药料斗、接料盘、机械手柄及四侧弹匣入口。
- 12 张共用 32×32 像素材质，橄榄灰护板、深色骨架、冷灰钢材、少量黄铜和暗绿维修垫。移除旧六张简单方块贴图。
- 菜单同步配色，原有槽位位置、操作按钮和加工时长保持。
- 新放置方块正面朝玩家，支持四向外观；选框和碰撞采用主体包络，避免继续套用完整立方体。设置非完整遮挡，减少对相邻方块面的错误裁切。

旧方块不需要拆除重放：无朝向的存储状态读取为北向，方块实体仍保存原有库存。旋转不改变上／下及四侧漏斗规则。新增方块状态后协议升至 4，联机两端需更新。

## 本轮验证

- 最终生产 JAR 加独立测试 JAR，[48 项原生用例](packaged-gametest.xml)通过：local6 的 46 项，以及朝向／轮廓／旋转不丢库存、旋转后世界方向端口与加工两项。旧无朝向状态使用当前版本的原生 BlockState Codec 解码。
- [实机多方向检查](art-client-results.json)：正面、东南西朝向、俯视、手持物品、两种菜单；资源重载后模型仍正常。实机检查模型轮廓与材质加载，主体碰撞由原生用例覆盖。
- [生存操作](survival-client-results.json)：真实菜单按钮和 Shift 取出、组枪、维修、原生按键逐颗补弹、原版漏斗进出、耐久耗尽停火与正常保存。
- [服务端逐颗结算记录](manual-server-credits.json)：连续装填间隔为 12 tick，每次增加一发。客户端声音到达时刻允许有网络／调度偏差，不能将其当成服务端结算时钟。
- [正常退出后新 JVM 重进](restart-results.json)：工作台、漏斗、枪的磨损／余弹与维修后的名称保持。没有通过重新给予物品代替存档恢复。
- [产物对照](artifact.json)：78 个既有条目逐字节一致，包括全部 data、枪声、手臂／射击／换弹类、库存与加工类。既有生产类变化限于 `WorkshopBlock`、`WorkshopScreen` 和注册协议号所在的 `Firearms`；生产 JAR 不含探针或测试代码。
- [资源重生成检查](asset-check.json)：总生成器输出无差异；专用 `workshop_assets.py check` 检查材质、模型、方块状态和物品入口。

测试期间纠正了三个夹具问题，未修改生产枪械规则来绕过它们：旧状态样本误用早期版本 `Name` 字段，当前原生格式为 `id`；物品外观测试留下第二个快捷栏槽，生存脚本补充切回第一槽；声音包到达客户端出现 11／13 tick 间隔，改为增加独立服务端观察，核对真实 12 tick 结算，声音只核对播放次数。失败证据在 `fixture-*` 文件中，修正后重新完整验证。离线测试身份的 Realms 校验错误不代表在线账号验证。

## 复现与边界

```sh
export JAVA_HOME="$PWD/.local/logistics-art/runtime/jre.bundle/Contents/Home"
python3 mods/firearms/art/workshop_assets.py check
./dev gradle firearms build gameTestJar runtimeManifest
python3 docs/verification/carbine-local7/final_jar_test.py
python3 docs/verification/carbine-local7/client.py start
python3 docs/verification/carbine-local7/verify_art.py
python3 docs/verification/carbine-local7/verify_survival.py
# 等待客户端正常退出后，再启动同一世界；对照前不能运行清场 setup。
python3 docs/verification/carbine-local7/client.py start
python3 docs/verification/carbine-local7/verify_restart.py
python3 docs/verification/carbine-local7/client.py quit
python3 docs/verification/carbine-local7/check_artifact.py
```

验证环境是 macOS、Minecraft 26.3、NeoForge 26.3.0.83、Java 25，使用最终生产 JAR 与独立观察探针。Windows、真实远程多人、光影及十四模组完整组合未验。本轮不宣称新增机械运行动画、库存实时陈列或工作音效，第三人称枪械动作边界保持。正式整合包、发布锁与 LAN 首页不变。

## 产物

`firearms-neoforge-26.3.0-local.7.jar`，204585 字节。SHA-256：`916474f23d61c912ac0351ca373f4b352d8fcf7b170b789c24db85de41fd9490`。客户端与测试服副本一致。退出游戏后移出旧版 firearms JAR，将新版复制到实例 mods；不需要安装脚本。
