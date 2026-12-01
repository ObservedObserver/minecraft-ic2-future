# 开发、测试与构建

## 枪械 local20 红点镜占屏验收

`COMPACT_SCALE` 围绕固定瞄线中心缩放镜框和镜体，窄支座维持与导轨接触。后续尺寸调整必须用相同画幅的完整实机截图对照参考图，不能只报告模型缩放百分比。`measure_view.py` 测量靶场天空背景下外框宽度，`check_geometry.py` 核对投影、接触点和同源坐标。见 [local20](verification/carbine-local20/README.md)。

## 枪械 local19 红点镜轮廓参数

`HOOD_CENTRE_Y`、两轴直线段半长与圆角半径共同定义镜框轮廓，`APERTURE_Y` 随中心高度生成。保持圆角角度为原版支持的旋转值，并同步支脚接触点。缩小镜框时保持 local18 抵肩深度及后段安装位置；生成器复核坐标一致性及枪托投影下边界。见 [local19](verification/carbine-local19/README.md)。

## 枪械 local18 第一人称观察位置

`CarbineClient` 分开声明腰射、机瞄和红点抵肩深度，沿既有 aim 值插值。瞄具高度和眼睛距离必须同时校准，不能为了让第一人称显示枪托而把整枪推远。完整 stock 组仍参与渲染，瞄准时自然落在手部投影下边界外。原生手部投影固定 70 度，不随世界 FOV 设置一起变化。见 [实机与产物核对](verification/carbine-local18/README.md)。

## 枪械 local17 红点镜安装坐标

`red_dot_assets.MOUNT_Z` 统一第一人称与物品模型的纵向安装位置；独立配件模型居中时要减去安装偏移。镜框中心高度仍由生成器统一提供。`model_assets.rear_sight_cubes()` 供两种表示识别原照门，第一人称拆成独立 `rear_sight` 组，装镜时不绘制；裸枪 JSON 几何逐字节保持。不能仅移动第一人称镜体，造成远端安装位置不同。见 [local17](verification/carbine-local17/README.md)。

## 枪械 local16 红点镜维护

`Attachments` 区分光学配件类型与倍率，卡宾枪只装红点、98K 只装 4 倍镜。装拆保留物品组件，未知 optic ID 不覆盖。原版组件选择器精确匹配 ID，避免任意组件触发镜体模型。`art/red_dot_assets.py` 同源生成第一人称和物品几何，镜框采用原版允许的旋转盒体。`RedDotGeometry.APERTURE_Y` 与配件缩放一起生成，`ReflexSight` 用它对齐中心；不能只缩小模型而遗漏开镜高度。独立图集不改枪身与原生手臂。见 [设计](design/firearms-red-dot.md)及[验收](verification/carbine-local16/README.md)。

## 枪械 local15 第三人称维护

`RifleThirdPerson` 独立渲染同源枪模，在 RenderPlayer.Pre 清除原静态持物提交，操作手拉栓时枪身保持固定握点，渲染层退出前恢复原生手臂 pose。`RifleActions.age` 按射手共用动作／声音／抽壳相位，不另开计时器。相机偏移须同时改共享 `ShoulderAim`，维持眼睛遮挡和射程限制；`GunDefinitions.spread` 为两种服务端射击入口共用散布规则。烟雾仅作有界短期表现。见 [local15](verification/kar98k-local15/README.md)。

## 枪械 local14 动作与镜面维护

`RifleCycle` 的解锁、纵向移动、手部接触与声音节点共用 tick 相位。`RifleActions` 按 ShotVisual 的动作标记和序号接通服务端确认，不能在客户端预测时直接生成弹壳。新回执迟到时从伸手阶段恢复，拒绝／切槽／界面／失焦／换世界清理，动画不能改库存。镜面用等比例正方形纹理，`ScopeOverlay` 结束自身 GUI stratum，否则现代 GUI 批次排序会让后续 Xaero HUD 被遮挡。生成源 `art/scope_assets.py` 与 `audio_assets.py`，原生手臂入口保持。见 [local14 验证](verification/kar98k-local14/README.md)。

## 枪械 local13 多枪与 optic

`GunDefinitions.Profile` 共用容量、射速、伤害、射程和栓动标记；`Attachments.Optic` 共用配件 ID 与倍率，`firearms:optic` 保存装镜类型，无镜旧物品没有新增默认组件。98K 在服务器每 18 tick 校验原枪与供弹槽快照后扣一颗、写一颗，随后重新建立下一颗快照；取消不回滚已完成颗。不得把卡宾枪原子换匣误改为此逻辑。`kar98k_assets.py` 与 `kar98k_model.py` 接入总生成器，声音源取仓库内备份选样，构建不访问 LAN。见 [设计](design/firearms-98k.md)及[验证](verification/kar98k-local13/README.md)。

## 卡宾枪 local12 口径与保存兼容

`Ammunition` 由现有物品定义查询口径、弹头类型和弹匣家族；手装、机器装填与换弹统一使用其兼容入口。保持 `rifle_round`、`cartridge_case`、`standard_projectile`、`carbine_magazine`、`service_carbine` 的 ID，不新增每叠物品组件，旧余弹解释为普通 5.56。语言同时维护 `build_assets.py`、`ammunition_assets.py` 与生成 JSON。火药份保持通用。未来新增口径要有独立成本，不能重复注册相同无序输入；优先在既有工作台增加配方选择。未来新弹头须保存弹种并在换弹完成时原子交换；当前 30 发组件范围与 UI 也不是任意容量接口。真实旧版夹具先在 local11 正常保存，再升级对照，不能仅用新代码构造旧数据替代。见 [设计](design/firearms-ammunition/standard-round.md)和[验证](verification/carbine-local12/README.md)。

## 卡宾枪 local11 越肩相机维护

`ShoulderCamera` 在 CalculateDetachedCameraDistanceEvent 中更新真实相机并将后退距离归零，必须早于视锥／光影提取；ComputeCameraAngles 中仅更新角度与过渡。`ShoulderAim` 共用八角镜头碰撞、区块边界和相机中心目标几何。客户端只传序号／瞄准／过渡量／角度，服务端校验并从自己的眼睛复算；开火前发送原生当前转向，避免同 tick 旧朝向。后坐不被准星校正抵消。Camera.setPosition(Vec3) 的窄范围 AT 保持校验。远端举枪为 5 tick 心跳、15 tick 过期，非持久状态。见 [local11](verification/carbine-local11/README.md)。

## 卡宾枪 local10 弹匣资产维护

`art/magazine_assets.py` 保存枪上既有十部件几何，独立物品和手装追加唇口并按比例派生；`MagazineGeometry.java` 为生成文件。手持整体取景略上移和侧转，不改变原生手臂或压弹轨迹。工作台共用轮廓，材质必须复制到方块图集路径，保持与枪械图集逐字节一致；MC 26.3 不允许方块混用物品图集。总生成器和工作台独立检查均同步。见 [local10](verification/carbine-local10/README.md)。

## 卡宾枪 local9 表现维护

五项组件图标由 `art/component_icons.py` 管理，特效贴图由 `art/shot_effect_assets.py` 管理，两者均接入总生成器。原生双臂举枪使用 `CarbineThirdPerson` 与 `META-INF/enumextensions.json`，保留 mods TOML 的枚举声明。射击特效只在服务端有效开火后广播 `ShotVisual`，客户端不得自行判命中；痕迹／弹壳／曳光最多 128／96／32 个，随世界清理，不持久保存。协议 6。

后坐持续上抬腰射／瞄准为 0.72°／0.42° 每发，枪身与镜头弹簧分离，自己的上抬不回送鼠标晃动。第一人称枪托已恢复，整枪位置前移。见 [local9 验证](verification/carbine-local9/README.md)。

## 制式卡宾枪 local8 弹药维护

`art/ammunition_assets.py` 通过总生成器维护新弹药、弹壳／弹头模型、独立手装图集及四项分件配方／发现进度。铜色取自当前原版铜锭，记录见 [local8](verification/carbine-local8/README.md)。不要通过修改共享枪械纹理给子弹换色；工作台黄铜扣件与弹药颜色分开。

`rifle_round` 成品 ID 不变，新增 `cartridge_case`／`standard_projectile`／`powder_charge`，协议 5。普通配方总数 11；一铜锭保留原版九铜粒，弹壳用两铜锭批量配方。标准弹配方只接受普通弹头，未来弹种需要独立成品和弹匣记录设计，不能通配所有弹头导致效果丢失。原有射击／库存类字节保持；组件只在原版合成时消费。

## 制式卡宾枪 local7 工作台美术维护

`python3 mods/firearms/art/workshop_assets.py build/check` 管理两套方块几何、12 张共享贴图和四向 blockstate，并由总资源生成器调用。不要恢复 local6 六张立方体贴图或只改生成 JSON。模型保持在单格内，前面为北向，旋转时端口仍按世界上／下／所有水平侧面处理。`WorkshopBlock` 的主体碰撞要随几何更新；原有存档缺少 facing 时读取默认北向。

方块状态新增朝向，协议升级至 4；其余枪械机制、物品组件与工作台库存逻辑未改。实机预览与相关验证脚本见 [local7](verification/carbine-local7/README.md)。客户端声音接收 tick 可能有调度抖动，逐发节拍应核对服务端结算 tick，不能拿接收间隔断言服务端射速改变。

## 制式卡宾枪 local6 生存维护

`CarbineItem` 使用注册组件 `firearms:wear`，只在服务端有效射击扣耐久，不使用会销毁枪的原版 damage 机制；旧枪缺失组件时视为新枪。`WorkshopEntity` 用五个真实槽保存库存，组装／维修及补弹在服务端一次结算，不能让客户端动画改库存。快速装弹台通过 `WorldlyContainerWrapper` 暴露顶部 0、水平侧面 1、底部 4；输入与输出必须保留类型和方向限制，事务模拟不可提前扣货。

`MagazineItem` 首颗等待完整 12 tick，按住连续装填、松开重计；`MagazineLoadingModel` 仅表现逐颗取弹压入，手臂仍走原生入口。制作资产在 `art/survival_assets.py`，经总生成器调用；八项普通配方维护发现进度。最终组枪在自有工作台，不保留旧普通枪械合成配方，弹匣配方不能再与铁桶重合。

协议 3，客户端与服务端需一起升级。最终 JAR、实际配方／漏斗／菜单、保存重进和原有手感验证入口见 [local6](verification/carbine-local6/README.md)。新的保存验收必须先对照重启前结果，再运行会清空测试世界的 setup。

## 制式卡宾枪 local5 动作维护

`CarbineMotion` 负责以秒为单位的表现弹簧，`CarbineReloadPose` 同源提供弹匣变换与手部接触点。动画不能改库存，服务端仍在 44／56 tick 结束时交换；30 tick 插匣、45 tick 机柄释放与 `ReloadTimeline` 对齐。原生手臂允许调整握点和前臂朝向，不改皮肤／网格比例。后坐产生的玩家俯仰不能再进入鼠标晃动输入。

最终 JAR 的纯数值检查在 `docs/verification/carbine-local5/MotionChecks.java`，实际按键、双手皮肤和录帧检查同目录；20 FPS 抽帧视频不能表述成 60 FPS 录屏。音频素材已在 local4 接入，重新生成依赖仓库内选择表，不依赖用户 LAN 在线。

## 制式卡宾枪 local3 原生手臂约定

枪械手臂必须沿用当前玩家的原版 `AvatarRenderer`，不能只把玩家皮肤贴到自制手部几何上。`CarbineArms` 负责原生手臂入口和握枪姿态，`CarbineModel.supportGrip` 提供换弹握点；生成器只生成枪械部件。枪械主手镜像须在手臂局部撤销，避免镜像皮肤 UV。保留 `RenderArmEvent`，隐身不画手臂。

原版 `renderHand` 会同时写入两个袖子的可见性，双臂延迟绘制共用模型；提交后需分别恢复左右袖子设置。验证时不能只看事件参数，要检查两侧独立开关下的实际像素。验证探针中的测试皮肤与皮肤切换仅限隔离客户端，不进入生产 JAR。见 [local3](verification/carbine-local3/README.md)。

## 制式卡宾枪 local2 的美术与音效入口

独立工程 `mods/firearms`，使用既有 `./dev build/gametest/client firearms`。`python3 mods/firearms/art/build_assets.py` 从 `model_assets.py` 同源生成物品几何、纹理和第一人称 `CarbineGeometry.java`，从 `audio_assets.py` 生成占位音效或导入 `art/audio-source` 素材；不要只改生成文件。换弹动作在 `CarbineModel`，声音时间点在 `ReloadTimeline`，表现预测和镜头在 `CarbineClient`。生成需要 FFmpeg，运行无需额外音频软件。

测试源码独立，客户端探针见 `docs/verification/carbine-local2`，不进生产 JAR。网络协议 2；实际库存在服务端完成时原子交换，不能让动画骨骼直接增减物品。用户的枪声素材稍后接入。更多见 [模块说明](../mods/firearms/README.md)。

## Client Utilities local2 的攻击验证

攻击选点共用遮挡、距离与转向，按真实方块碰撞形状检查；默认关闭隔墙，开启后还须同时符合隔墙与总距离。维护时保留命名／宠物／好友等过滤和原生武器路径。`./dev build client-utilities`、`./dev test client-utilities`；砍脚口／侧缝／完整墙后需真实客户端服务端伤害对照，不能仅以挥手或眼睛连线判断通过。此次 12 项 JUnit 与十四模组实际测试及独立探针见 [local2 记录](verification/client-utilities-local2/README.md)，探针不得进入生产 JAR。

## 环境

目标是 Minecraft 26.3、NeoForge 26.3.0.83、JDK 25。各工程使用各自已提交的 Gradle 9.2.1 wrapper；不需要全局安装 Gradle。

设置 `JAVA_HOME` 为 JDK 根目录，并确保 Python 3 可用。`./dev` 只用 Python 标准库。Windows 可直接执行 `python tools/project.py ...`，也可以进入对应工程运行 `gradlew.bat`。

默认依赖缓存位于仓库 `.cache/gradle`，各模组共享它。首次构建需要网络和数 GB 临时空间，建议至少保留 8 GiB 空闲空间。可以把 `GRADLE_USER_HOME` 设到其他磁盘，缓存和游戏测试世界均不提交 Git。

## 日常命令

```sh
./dev check
./dev build ic2
./dev build infrastructure
./dev gametest infrastructure
./dev build twilightforest
./dev test ic2
./dev test twilightforest
./dev test validation
./dev gametest ic2
./dev client ic2
./dev client twilightforest
./dev build teacraft
./dev gametest teacraft
./dev build packaging
./dev gametest packaging
./dev build music
./dev gametest music
```

`build all` 按顺序组装 IC2、IC2 Infrastructure、物流、打包、唱片、茶工艺、暮色森林和独立验证工程。IC2 使用 `assemble`；暮色森林使用 `assemble shadowJar`，交付应取带 `universal` 的 JAR，因为它包含 ASM 子包和迁移所需依赖。各模组 Gradle 工程保持独立，避免合并模组 ID、映射环境及资源处理流程。

`test all` 按顺序运行各工程的 JUnit 任务，打包与茶工艺当前没有 JUnit 用例，其交互回归使用 GameTests。独立验证工程先构建暮色森林的 ASM 类并执行 `runClientData`，再加载真实迁移代码，检查数据生成输出与随包资源一致；不依赖旧任务目录残留的生成文件。

`gametest ic2` 使用带命名空间的 `ic2:*` 选择器执行原生游戏测试，并将 XML 写到 `mods/ic2/build/reports/gametest.xml`。入口还检查报告确实含有 IC2 测试，避免只运行原版 `always_pass` 就误报通过。这些测试与 `src/test` 下的 JUnit 是不同的一组；单独运行 JUnit 不能替代它们。

打包模组 `gametest packaging` 运行独立测试源集，检查 `packaging:*` 报告；生产 JAR 不包含这些测试。贴图与模型使用 `python3 tools/packaging_assets.py build/check` 生成和复核。

额外参数原样传给 Gradle：

```sh
./dev test twilightforest -- --tests '*OitRenderRegressionTests'
./dev gametest ic2 -- '-Pic2TestFilter=ic2:itemroutinggametests.*'
./dev gradle ic2 tasks
./dev gradle twilightforest runClientData
```

JAR 输出：

- `mods/ic2/build/libs/ic2-neoforge-<mod_version>.jar`
- `mods/twilightforest/build/libs/twilightforest-26.3-<mod_version>-universal.jar`

## 修改和数据生成

普通配方需要同时维护原版配方书的解锁进度。`python3 tools/recipe_discovery.py build` 为缺少已有解锁进度的公开配方生成“取得任一种原料即发现”的资源；`python3 tools/recipe_discovery.py check` 核对覆盖与同源内容，已纳入 `./dev check`。该工具保留已有解锁规则，不给机器加工、隐藏配方或特殊动态配方强加原版配方书入口。流体原料的发现使用明确的水／岩浆桶与对应 IC2 流体单元，不改变配方实际的流体能力匹配。新增配方类型时应检查该工具的范围并通过原生加载验证。

直接修改 `mods/<模组>/src`。IC2 的原生回归在 `src/main/java/ic2/core/gametest`，保持与现有运行注册方式一致。暮色森林 ASM 在 `src/asm`，由 `asm/` 子工程打包。

必要的 `src/generated/resources` 已提交。修改数据生成逻辑后，执行相应数据生成任务并审核结果，不能只改生成器而漏掉实际随包数据。暮色森林当前 `runClientData` 默认输出到 `build/generated-port-resources`，这是迁移时为保护资源设置的行为。将预期变更审核并同步回 `src/generated/resources` 后再提交，不能直接用输出目录覆盖整个资源树。

不要对两个模组一次性运行全树格式化。已有迁移差异较大，格式化会掩盖实质改动。需要格式化时限制到本次修改的文件。

查看相对上游快照的累计差异：

```sh
git diff upstream-baselines -- mods/ic2
git diff upstream-baselines -- mods/twilightforest
git log --oneline -- mods/ic2
```

`upstream-baselines` 对应两个原仓库 HEAD 的源码快照，并未合并上游的完整提交图。具体原提交、日期和说明保存在来源记录中；本仓库自己的后续提交可以正常按文件追踪。

## 验证层次

1. `check` 检查仓库布局、资源 JSON 和版本清单。
2. 完整源码编译与 JUnit 检查链接、资源和已覆盖的行为。
3. IC2 原生 GameTests 验证实际游戏 API 与机器执行路径。
4. 隔离客户端验证界面、输入网络、渲染和完整八模组联动。已有自动客户端探针属于历史验证，不会自动包含在普通 `runClient` 中。
5. 涉及物品、能量、过滤配置或区块票据时，需要真实保存、关闭并重新启动。

历史报告里有旧绝对路径，它们只用于来源追溯；当前构建入口和各 Gradle 工程应使用仓库相对路径。`tools/migration-archive` 不是可重复执行的升级工具，不能将其作为构建前置任务。

## 独立物流试玩工程

`./dev build logistics` 生成独立 JAR；`./dev gametest logistics` 运行并校验 `logistics:*` 原生测试报告；`./dev client logistics` 启动隔离开发客户端。美术重建仍用 `python3 tools/logistics_assets.py build/check`。功能、默认参数和验收范围见 [物流说明](../mods/logistics/README.md)。

## 茶工艺维护工程

`./dev build teacraft` 完整编译 TeaCraft 本地维护版；`./dev gametest teacraft` 加载独立 `src/gameTest` 测试模组并检查 `teacraft:*` XML 报告；`./dev client teacraft` 启动隔离开发客户端。生产 JAR 不含该测试源码集。来源、许可和安装方式见 [TeaCraft 说明](../mods/teacraft/README.md)。

持续向 TeaCraft 作者报告问题和提交 PR 时，使用独立上游仓库与每个修复自己的工作树，见 [上游贡献流程](upstream/teacraft/README.md)。整合包首次源码导入提交不直接提交给作者；通用修复验证后按补丁同步回本目录。

## IC2 基建工业扩展

`mods/infrastructure` 为独立的 IC2 Infrastructure 工程，模组 ID 为 `ic2_infrastructure`。`./dev build/gametest/client infrastructure` 会先构建 IC2，然后引用其当前版本 JAR；扩展不内嵌 IC2，IC2 不反向引用扩展。`gametest infrastructure` 必须检查 `ic2_infrastructure:*` 报告，测试源码集不进入生产 JAR。

盾构机模型和贴图源已移至 `mods/infrastructure/art/tunnel-boring`，原有两个美术生成命令不变。普通配方发现工具也覆盖该工程。拆分后的 IC2 单独回归与扩展回归分别执行；旧内置盾构机不迁移，但 IC2 其他注册与数据必须保留。

## 独立唱片架构

`mods/music` 支持空曲目单，门票与唱片商可独立运行。`python3 tools/music_catalog.py import/build/check` 管理音频导入和生成资源；`./dev build music`、`./dev gametest music`、`./dev client music` 为统一入口。导入需要 FFmpeg/FFprobe，游戏运行不需要。价格、稳定曲目 ID 和升级约定见 [说明](../mods/music/README.md)。local5 已包含八首分级曲目，并纳入完整十三模组包，见 [完整包验收](verification/music-pack-local5/README.md)。

## 可选客户端助手

工程 `mods/client-utilities`，统一入口为 `./dev build client-utilities`、`./dev test client-utilities`、`./dev client client-utilities`，目标仍为 Java 25 / NeoForge 26.3.0.83。没有服务端 GameTest 入口；纯状态与配置用 JUnit，实际行为必须在客户端走正常网络交互验收。独立临时探针与十四模组客户端复现脚本在 [验证目录](verification/client-utilities-local1/README.md)，不打进生产 JAR。浮漂咬钩只读同步状态，动作统一调度；使用键与选槽归属不能由各功能分别维护。

## 独立单枪试玩工程

`mods/firearms` 的入口为 `./dev build firearms`、`./dev gametest firearms`、`./dev client firearms`。资源源为 `mods/firearms/art/build_assets.py`，生成需要 FFmpeg。原生用例检查 `firearms:*`，独立客户端探针不进生产 JAR；运行探针前用 `./dev gradle firearms runtimeManifest` 生成其自身运行依赖清单。当前尚未并入正式整合包，见 [使用与限制](../mods/firearms/README.md)。
