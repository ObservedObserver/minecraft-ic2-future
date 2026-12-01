# 已知问题与验证边界

## IC2 区块加载器回归与结构起点

原生回归有一项使用相邻位置的临时区块加载器。若两格刚好分属两个区块，可能报缺少自身位置。local40 用同一用例在区块边缘复现过，local41 最终全套 697 项通过。后续改测试布置时应按实际所属区块构造位置。[local41 验收](verification/crop-breeding-local41/README.md)

## r6 整包的 IC2 GameTest 假玩家限制

IC2 local38 和 local39 在 15 模组环境运行 `ic2:*` 时，均有 129 项因暮色森林的 `sync_quests` 消息不能发给测试客户端而失败，另 1 项未观察到废料盒奖励掉落。IC2 加基建扩展的同一套 675 项回归全部通过。[新旧对照](verification/batch-crafter-local39/README.md)

## 火神机枪整包的专用服务端验证

2026-11-26，火神 local35 安装包内的暮色森林 local10 在独立专用服务端注册网络消息时仍尝试加载客户端类 `ClientLevel`，启动中止。整包验证使用客户端内的集成服务端，枪械模组单独运行时另测了专用服务器。[本次验证](verification/vulcan-local35/README.md)

## 盾构机 7×7 盾头造成车身侧面空气墙，local13 已修复

基建扩展 local12 把车身和盾头的外接长方体当成实心碰撞体，装 7×7 后会挡住车身两侧的空地。local13 按车身和已安装盾头分别碰撞。[旧版复现](verification/boring-collision-local12/README.md) · [修复与验证](verification/boring-collision-local13/README.md)

## IC2 船只持续加速，local35 已修复

IC2 local33 的碳纤维轻艇和带电电力船会在水面持续加速，橡皮艇在蓝冰上也存在同类问题。IC2 local35 将三种船的速度倍率改为划桨推力倍率。整包已测水上转向、松键、断电和旧存档升级，蓝冰由原生 GameTest 覆盖。[旧版复现](verification/ic2-carbon-boat-audit/README.md) · [local35 验证](verification/ic2-boats-local35/README.md)

## 枪械 local20 验证边界

本机完整截图测得 16∶9 镜框宽约 13.8%，与参考图约 13.7% 接近。已检查 30／60 FPS、三种画幅、原生左右手、射击换弹和保存重进。本轮未重复远端多人、Windows 或完整光影测试；保留此前越肩偶发测试及暮色退出配置异常边界。见 [local20](verification/carbine-local20/README.md)。

## 枪械 local19 验证边界

红点镜新轮廓已覆盖十五模组本机、30／60 FPS、三种画面比例、左右手、射击换弹和保存重进。本轮未重复远端多人、Windows 或完整光影测试。首次预览脚本指向旧 JAR 已更正，旧输出分开保留且不计入验收；一次手动靶场命令缺少初始化，修正后完成正式验证，生产逻辑未改。见 [local19](verification/carbine-local19/README.md)。

## 枪械 local18 验证边界

抵肩观察位置已检查裸枪／红点、30／60 FPS、三种屏幕比例与 FOV、原生左右手、后坐换弹及保存重进。本轮只改变第一人称客户端深度，未重复远端多人、Windows 和完整光影测试。既有越肩 48 格测试偶发失败本轮未出现，原因仍未定位；暮色退出配置异常不属于本轮修复。见 [local18](verification/carbine-local18/README.md)。

## 枪械 local17 验证边界

红点镜后置安装已覆盖十五模组双 JVM、左右手、装拆、射击换弹和保存重进。首次既有越肩 48 格测试偶发断言失败，增加测试诊断后同一生产 JAR 全量 91 项通过；生产射线类字节未变，原因尚未定位，原始失败保留。Windows、高延迟及完整光影仍未全验，暮色退出配置异常保留。见 [local17](verification/carbine-local17/README.md)。

## 枪械 local16 红点镜边界

当前红点镜只装卡宾枪，4 倍镜只装 98K。红点镜没有变倍、亮度／颜色设置或减后坐属性；保持原有轻微开镜聚焦，镜框中间不绘制染色玻璃层。已用十五模组、双独立 JVM 回环联机检查模型同步与射击表现，Windows、高延迟远程和完整光影仍未全验。既有暮色退出配置异常保留，正常保存重进另验。见 [local16](verification/carbine-local16/README.md)。

## 枪械 local15 的验证边界

第三人称拉栓已覆盖左右主手及两个独立 JVM 的十五模组实际回环联机。当前固定右肩／4 倍镜，无变倍或画中画；尚无第三人称逐发装填／卡宾枪完整换弹。远端切到另一把同型号枪时，持物同步不提供槽位变化标识，取消时间可能与本地不同。Windows、异地高延迟与全部光影组合未全验；既有暮色退出配置阶段异常仍在，正常保存重进另验。见 [local15](verification/kar98k-local15/README.md)。

## 枪械 local14 的验证边界

98K 已完成圆形镜面、平滑开镜和第一人称拉栓／抛壳／机械声音同步。仍是固定 4 倍，无画中画、变倍或调零；第三人称仍用举枪姿态，尚无完整拉栓骨骼动画。本机十五模组 30／60 FPS、三种画幅、原生左右手／袖子和保存重进通过，10 tick 延迟注入不是实际多人测试。Windows、真实远程和完整光影组合未全验；已有暮色退出网络异常仍见日志。见 [local14](verification/kar98k-local14/README.md)。

## 枪械 local13 内测边界

98K 首版仅固定 4 倍镜、方形遮罩，无画中画／调零／变倍；第三人称继承举枪，未同步完整拉栓／逐发装填，抛壳仍用开火时点。其他配件和卡宾枪装镜未开放。爆头沿用类人生物标签，不将所有生物上部自动视作头。两次十五模组客户端退出有暮色 TravellersWingsStatePacket 配置阶段异常，发生于服务器保存后，随后 JVM 关闭；重进数据对照通过，原始日志保留，本轮未修改暮色。Windows、真实多人、完整光影和全部姿态组合仍需验证。见 [记录](verification/kar98k-local13/README.md)。

## IC2 联机水晶显示 ∞ B，local32 已修复

local32 服务端会在登录时发送 UU 价格，旧水晶无需重新扫描。新客户端连接 local31 服务端时，水晶显示“暂无 UU 物质价格”，仍可在复制机界面查看价格。见 [local32 验证](verification/uu-local32/README.md)和 [local31 复现](verification/uu-crystal-audit/README.md)。

## 卡宾枪 local12 口径边界

当前只有普通 5.56×45 mm，保留原有 30 发弹匣与全部成本；新口径、钻石等特殊弹头、弹种混装和专用配方选择尚未实现。枪与弹匣只保存普通弹数量，未来添加弹种必须连同退匣、选择和命中一并扩展，不能仅把新弹头塞入标准配方。首次测试误指旧版本与语言重载遮罩截图均保留记录，正确目标 73 项测试及补拍／重进检查通过；未因验证工具问题改动生产逻辑。Windows、真实远程多人和完整光影沿用既有边界。见 [local12](verification/carbine-local12/README.md)。

## 卡宾枪 local11 第三人称边界

首版固定右肩，只接管背后第三人称的持枪瞄准；正面自拍、坐乘、游泳／爬行、鞘翅等回退。保留原生模型，受墙体挤压挡住准星时隐藏本地人物；尚无渐隐、自由环绕、换肩、掩体吸附或完整第三人称换弹。左主手枪身可能被身体挡住更多；枪模型尚无贴墙抬枪，但实际子弹不能穿墙。正常射击仍从眼睛判定，非动画枪口。30／60 FPS 检查为静止过渡，光影仅本机 Complementary 开放场景；Windows、远程延迟／远端姿势、全部移动与姿态组合未穷举。首次异步截图读取失败保留，修正脚本后完整重跑通过。见 [记录](verification/carbine-local11/README.md)。

## 卡宾枪 local10 弹匣显示范围

独立弹匣和手装已与枪上几何一致，空匣不再固定显示铜色顶块；本轮仍不按余弹数量显示顶端子弹，余弹以提示为准。工作台弹匣是固定装饰。原有射击、第三人称动画与联机验证边界沿用 local9。首次工作台混用图集问题已修正，见 [记录](verification/carbine-local10/README.md)。

## 卡宾枪 local9 验证边界

十五模组中已验证原版灰色菜单、五项图标、第一人称枪托、第三人称举枪、弹痕／抛壳／曳光、后坐与原生左右手。曳光只是表现，实际命中仍为即时射线；弹壳是不可捡取粒子，弹痕有数量和时间上限。远端玩家有效开火会同步举枪，但仅按右键未开火的远端瞄准状态尚未单独同步，完整第三人称换弹／压弹仍未加入。Windows、真实远程多人和启用光影未完整验收。见 [本轮范围](verification/carbine-local9/README.md)。

## 制式卡宾枪 local8 弹药边界

铜色弹壳／普通弹头／火药份已独立制作，已有标准弹与弹匣继续使用。仅有普通弹头，暂不提供钻石弹头、多弹种混装或穿甲效果；未来扩展需同步弹匣类型与服务端命中。金属感由像素高光与原生光照实现，没有 PBR。装弹台上的弹药依旧固定陈列。

51 项测试、真实菜单合成和新组件保存重进通过。协议 5，联机两端需更新；Windows、真实远程多人、光影完整包尚未验收。见 [本轮证据](verification/carbine-local8/README.md)。

## 制式卡宾枪 local7 工作台美术边界

两个工作台已替换为立体军械台／压装台，正面随放置方向、主体轮廓和界面已配套。台面枪械、料斗弹药和样例弹匣是固定装饰，不反映实时库存；压装架尚无机械运行动画，未新增工作音效。旧方块按北向显示，库存不清空，新增状态要求客户端与服务端一起升级至协议 4。

48 项测试及实机多角度、热重载、生存操作和正常保存重进通过；光影／十四模组、Windows 与远程多人仍未验。当前图与证据见 [local7](verification/carbine-local7/README.md)，下节 local6 的简洁方块外观描述为历史状态。

## 制式卡宾枪 local6 生存内测边界

制造、补给和维修已接通，正常保存后 JVM 重进及 46 项最终 JAR 测试通过。原有 local5 第一人称手感保留；手装弹匣新增逐颗动作，继续使用原生宽／窄手臂。第三人称尚无同步换弹／压弹动画；工作台是简洁像素模型，枪械工作台不支持漏斗自动组枪／维修，自动补给仅在快速装弹台。

配方与耐久为本轮试玩值：2,000 发耐久、每包恢复 500、手装每颗 12 tick、材料齐备后机器 10 tick。旧枪按满耐久升级，协议 3，两端需更新。Windows、真实远程多人、光影及十四模组组合未验；枪声素材和其他既有边界继续见下节及 [local6 记录](verification/carbine-local6/README.md)。

## 制式卡宾枪 local5 的验证边界

local5 调整手／弹匣接触路径、原生前臂朝向和分轴后坐；30／60 FPS 实机与原生皮肤专项通过。动作和后坐为本项目调校，并非 GTA 原版数据。local4 已接入用户提供的 GTA 程序化步枪单发，机械声仍为原创合成；尚未确认所选采样就是 GTA 制式卡宾枪最终混音，听感需用户试玩。local3 已改用原生玩家手臂，普通／纤细皮肤、独立袖子开关和左右手设置已实机验证；第三人称仍暂无同步换弹动作。画面中的插匣不代表库存提前交换，动作结束前取消仍保留原物品。

本地延迟 8 tick 应用枪械回执的检查不能代替真实远程多人网络测试。Windows 物理输入、光影、十四模组完整组合和暮色 Boss 未完整验收。仍是独立试玩模组，正式包及既有专服边界不变。见 [local5 验证](verification/carbine-local5/README.md)与 [local4 枪声来源](verification/carbine-local4/README.md)。

## Client Utilities local2 的验证边界

刷怪塔半砖／活板门砍脚口、幼年生物与侧缝已通过实际伤害验证；隔墙攻击默认关闭，服务器仍决定是否接受命中。可见点为有限采样，极窄或特殊形状口子未自动找到时可先手动瞄准露出部位。Windows 原生物理输入／失焦、远程反作弊与延迟、高密度刷怪长期负载、全部模组食品与暮色多部件 Boss 未完整验收。原生输入分发测试不等同于操作系统物理输入。详见 [local2 验证](verification/client-utilities-local2/README.md)。

## 2026-11-10：暮色退出阶段的旅行者之翼网络包

盾构机 local3 十四模组客户端验证完成后，第二次正常退出时出现 `twilightforest:travellers_wings_state` 调用 `ClientPayloadContext.player()` 的异常：`Cannot retrieve the client player during the configuration phase`。当时世界已保存，进程退出码 0；此前半程重启与续行断言通过。本轮未修改暮色网络代码，也未定位其复现条件。日志见[记录](verification/boring-contact-local3/twilight-exit-warning.txt)，不能将客户端功能验证通过表述为整个整合环境无日志异常。

## IC2 纳米剑待机耗电，local30 已修复

2026-11-09 在 local29 确认能力对象每次重建导致计时归零，开机待机不耗电。2026-11-10 在 local30 将计时保存到物品组件，恢复快捷栏每 16 tick/64 EU、背包每 64 tick/16 EU。656 项原生回归、12 项 JUnit、最终十三模组客户端自然 tick、实际使用网络包及完整 JVM 保存重启通过。Windows 原生与多人长期运行未验。见 [修复与交付](verification/nanosaber-local30/README.md)，原始 [核查证据](verification/nanosaber-idle-audit/README.md) 保留。

## IC2 Infrastructure local1 拆分边界

盾构机已独立为 IC2 Infrastructure，依赖 IC2 local29。按用户确认不迁移旧 `ic2:boring_*` 车辆、物品及车内物资，旧版本取出需要保留的电池／钻头／材料后再升级。其他 IC2 注册与普通已铺管壁保持；旧世界单独 IC2、加扩展及卸扩展加载已实测，见[验证](verification/infrastructure-local1/README.md)。旧盾构自定义配置不自动复制，新配置为 `ic2_infrastructure-local.toml`。本轮 651 本体、71 扩展最终 JAR、12 JUnit 和十二模组 UI／保存重启通过。Windows、光影和多人长期压力未验；下文 local28 的“旧车可升级”仅指拆分前的历史升级。


## 盾构机 local28 验证边界

三 Tab、独立扩容仓库及有人自动驾驶已实现，721 全量／70 最终 JAR 专项／12 JUnit 和十一模组客户端旧版升级、真实界面与半程 JVM 重启通过，见[本轮记录](verification/boring-storage-local28/README.md)。Windows 原生、启用光影、多人长期运行及异常崩溃原子保存未实测；没有潜影盒自动打包。旧车可正常升级，但新增仓储槽不能回退给不认识这些槽位的旧版 JAR。

既有无线 `sameChunkOwnersSurviveValidationAndReleaseIndependently` 最后区块票据断言在本轮首次全量再次失败；独立及随后同源码 721 项通过，未修改该用例或无线生产逻辑。原失败保留，具体并发／区块状态来源仍未定位。

## 盾构机 local27 与本轮回归边界

管壁、耐久、七格盾头与连续行走已实现，见[说明](design/tunnel-boring-implementation.md)和[验证](verification/boring-lining-local27/README.md)。704 项全量、53 项最终 JAR 专项及十一模组半程保存重启通过。Windows、启用光影、多人长期运行、七格长距离跨区块与异常崩溃原子性未验收，仍没有履带／刀盘旋转动画。

全量过程中既有 `WirelessLoadingGameTests.sameChunkOwnersSurviveValidationAndReleaseIndependently` 的最后原生票据断言失败一次；该项独立和相同源码后续完整 702 项通过，未定位当次并发／区块状态来源，未跳过或修改断言。另一个无线链测试的负载同时贴着中继与接收端，旧 local26 JAR 也会失败；本轮只纠正测试负载位置，没有修改无线生产逻辑。另一次全量在既有作物收获火把花产物断言失败，相同作物源码和断言在最终完整704项通过；具体来源未定位，报告亦保留。本轮原始失败报告均保留在验证目录。

## 盾构机 local25 首版边界

已实现的玩法及本轮验收见[说明](design/tunnel-boring-implementation.md)与[验证](verification/tunnel-boring-local25/README.md)。当前按格移动，无连续履带／刀盘动画和 XP 收集；大盾头遮挡第一人称。水域施工要求封闭干燥起步段及未打开的前壁，不能直接在已经进水的岸边启动。发电盒实机组合、Windows、启用光影、多人长期压力及任意第三方事件副作用仍未验收，不承诺跨区块崩溃原子保存。

2026-11-05 全量原生回归首次在既有 `CropGameTests.cropmatronHydratesNearbyFarmland` 第 1115 行读取已变为 dirt 的方块 moisture 属性而崩溃；相同源码重跑 684 项通过。尚未定位随机状态来源，本轮未改作物逻辑或通过跳过该测试来取得成功。

## Windows CMD 安装入口不可用反馈

2026-11-04 用户确认此前在 Windows 测试 CMD 无法执行。具体失败原因尚未定位；按用户要求改为直接复制全部 JAR 到实例 `mods` 文件夹，停止推荐脚本入口。此前 macOS PowerShell 检查不代表 Windows 可用。模组自身没有脚本前置，光影单独可选。见[交付调整](verification/manual-mods-install/README.md)。

## 打包模组 local2 验证边界

56 项最终 JAR 原生回归与当前十一模组客户端手持封拆箱、工作站漏斗批量封拆、菜单和保存重启通过，防嵌套已覆盖原版潜影盒、收纳袋和当前 IC2 便携储物箱。其他第三方容器若绕过标准能力／插槽规则，需要独立适配。本轮新材质启用光影的效果、Windows 原生界面、多人长期压力、大仓库帧率与跨区块崩溃原子性未验证；专属拆箱粒子和音效尚未加入。完整包依然受下述暮色独立专服问题限制。见[local2 验证](verification/packaging-local2/README.md)。

## 完整包 r1 的矿石高亮安装遗漏

local23-r1 把矿石适配工具附在 ZIP 中，但主要安装流程仅复制 `mods`；矿石高亮依赖光影 ID 登记与 Iris 选择，因而不会随着 JAR 安装自动生效。此前组合验收复用了已配好的光影，不能证明新包干净安装完整。r2 已用 Windows 统一安装入口接通全部步骤，实际执行 PowerShell 安装、升级与失败回滚，并启动干净安装结果验证六种矿石夜景。Windows PowerShell 5.1 的双击／选目录界面和 Windows 渲染仍未实机验证。见 [r2 记录](verification/pack-local23-glow/README.md)。

## IC2 压力容器雨线穿透

local22 及此前版本的核反应堆压力容器和访问、流体、红石接口遗漏 26.3 的 `minecraft:blocks_motion_in_heightmap` 标签。2026-11-03 已在 local23 补齐，并定向校正旧区块保存的高度图。当前 Complementary 光影下四种旧屋顶及保存重启已验证，普通/OIT 路径也通过。最新[完整整合包](verification/pack-local23/README.md)已包含修复，旧包仍有此缺陷。见[local23 验证](verification/reactor-rain-local23/README.md)及[原始核查](verification/reactor-vessel-rain-audit/README.md)。其他光影、Windows 和其他 IC2 方块未由本次验收覆盖。

## 暮色森林独立服务器启动

local5 的 `RegistrationEvents.setupPackets` 存在客户端 `ClientLevel` 类引用，在此前独立专服验证中可复现。加装或移除茶工艺均能触发，因此不能归因于茶工艺。当前完整八模组交付按客户端与集成服务器使用，不宣称支持独立专服。本次只整理仓库，没有顺手修改网络注册。

## 暮色森林高度图与世界生成

local8 修复黑暗森林只生成叶盖、缺少树干的问题。local9 修复荆棘起点落在死岩内部的问题，改读地表高度并避开最终城堡部件。两个修复都作用于新生成区块。最终高原边缘可见荆棘变化。[对照记录](verification/twilight-thorns-local9/README.md)

## 极光宫殿与冰雪女王

雪怪洞窟普通雪怪和极光宫殿三类小怪在本机集成服务器实测均可自然刷新，顶层会生成女王。local10 修复女王在场时退出的冰盾同步报错。[退出与重进验证](verification/twilight-queen-local10/README.md)

冰霜光束的方块遮挡和战斗阶段重进行为有源码疑点，未做完整击杀回归。[雪地关卡核对](verification/twilight-thorns-local9/README.md)

## 暮色刷怪笼处理器

此前审计定位到 `SpawnerProcessor` 对缺失属性列表、已有 SpawnData 以及旧 scale 属性名称的条件分支风险。尚未证明当前随包模板在自然生成中必定触发，也未在 local5 交付中列为完成修复。后续修改前应重新复现，并分别检查空实体、已有实体、普通蜘蛛和已有缩放属性。

## IC2 分拣器的输入与目标容器

local37 的 D 标记现在代表输入面，升级旧线路后要核对方向并重设白名单。旧样品与缓冲库存照原存档读取。箱子、双箱和木桶已有回归，茶工艺大容量茶盒等其他模组的专用存储尚未逐项验证。[分拣机验收](verification/sorting-local37/README.md)

## IC2 作物架的支持范围

local18 已补齐原版树苗、竹子、浆果、下界菌和花卉等 19 种作物，具体清单与验证见 [local18 记录](verification/crop-expansion-local18/README.md)。装饰灌木、层孔菇、橡胶树、暮色树苗、茶工艺茶树，以及尚未设计的特殊水生/附着植物仍未开放。种植入口仍按物品明确登记，不会自动支持所有新植物；后续版本必须检查清单覆盖。此前 local17 的遗漏与静态证据保留在 [历史排查](verification/crop-support-audit/README.md)，不能把其缺失清单当作 local18 当前状态。

## IC2 作物环境与分析仪

群系类型查询已于 2026-11-10 在 IC2 local31 修复，恢复原有群系加成和相关冷热查询，保留最高非负加成规则。662 项全量、12 项 JUnit、十三模组客户端与显式原生保存后 JVM 重启及数据包重载验证见 [local31 交付](verification/biome-local31/README.md)。

其余 2026-11-01 源码核查问题仍保留：泥土养分扫描从正下方开始，正常耕地会提前终止，垫土层不能加养分；空气检查实际只扫描包含自身的偏向一侧 2×2。分析仪中文水分上限标成 100，实际为 200；“杂草”一项实际是除草剂储量。手动施肥在储量已达 100、拒绝加肥时仍消耗肥料，监管机无此消耗问题。

以上其余问题是此前源码证据，本轮未修复或逐项客户端复现。杂交、水肥储量和遗传属性的现有规则、公式与操作说明见 [作物机制核查](verification/crop-mechanics-audit/README.md)。群系以 local31 实际标签映射为准；垫泥土仍不能按旧版攻略解释。

## 无线输电运行边界

local23 的频率变送器保留不可用上游选择、反复“未加载”的问题已在 local24 修复。失败清除选择，空气右击可取消，并区分端点未加载、已移除及已替换。三台链仍需 A → R → R → B 四次点击。当前中继支持本地 EU 输出，底座提供默认关闭、不耗电的自身区块常载，断电不会撤销。651 项原生回归、47 项无线专项、12 项 JUnit，以及当前完整十模组客户端、中文菜单、实际接线与保存重启通过，见 [local24 验证](verification/wireless-local24/README.md)。历史缺陷见 [配对核查](verification/wireless-pairing-audit/README.md)。

local22 已增加光束、40 tick 活动保持和界面/工作灯防闪烁，不改变下述输电边界。当前十模组 macOS 客户端的光影、菜单同步、普通保存重启已在本轮验证；Windows、其他光影、超远中段视角和大规模光束性能未实测。具体范围见 [local22 记录](verification/wireless-beams-local22/README.md)。

local20 使用同维度、同级内核、单向链路，中继支持一个上游和一个下游。未提供跨维度、单台一对多或团队共享权限。local24 可选自身区块常载，中继可给本地负载供电；整座工厂不会随底座自动加载。关闭区块模拟会暂停传输，属于设计行为。普通关服保存可保留链接与缓存，但没有跨区块崩溃事务日志，不承诺强制中断或磁盘故障时双方同时写盘。第三方领地保护、Windows 和长期多人压力测试尚未执行。详见 [实现与使用](design/wireless-power-implementation.md)。

## TeaCraft 随包说明偏差

2026-11-03 确认的窑炉假烧／远离返回重置已在源码 `1.4.19-local.2` 修复：预存煤或上一炉余煤时，放齐本批坯料，再点击新增可见的“开始烧制”按钮，由服务端启动整批；后加煤保留自动点火。客户端库存同步不再点火，界面服从权威 0。最终 JAR 的十模组客户端验证两炉六件、64 → 56 → 48 煤、远离返回与两次 JVM 重启。历史 local1 JAR 仍有此缺陷。见[local2 验证](verification/teacraft-kiln-local2/README.md)，上游 [issue #3](https://github.com/heiheids/tea-craft/issues/3)／[PR #4](https://github.com/heiheids/tea-craft/pull/4) 已提交。Shift 煤无法搬入、第一个成品无法 Shift 取出的槽位编号问题，以及成品格满后丢失完成进度、腾空不重试仍未修复，继续独立处理。原始证据见[代码审查](verification/teacraft-kiln-review/README.md)。

历史交付 TeaCraft 1.4.19 的成熟茶树空手采叶存在入口缺陷：非剪刀交互返回 `PASS`，当前游戏不会继续调用采叶方法。2026-11-03 已在源码维护版 `1.4.19-local.1` 修复，剪刀分枝保持原逻辑。最新[完整整合包](verification/pack-local23/README.md)已纳入修复并与 IC2 local23 一起验证交互和保存重启，历史包保持原样。原始复现见 [交互核查](verification/teacraft-interaction-audit/README.md)，修复证据见 [local1 验证](verification/teacraft-harvest-local1/README.md)。

TeaCraft 1.4.19 随包说明称茶苗不能合成，但锁定 JAR 实际含有“1 片任意产地鲜茶叶 + 1 个泥土 → 1 棵茶树”的无序配方。说明还称保温篝火必须点燃，实际字节码只检查附近篝火方块标签。2026-11-01 已做资源与字节码核对，未运行本轮游戏测试，也未修改第三方说明或重打包。获取、扩种与产地机制见 [核查记录](verification/teacraft-acquisition/README.md)。

## 验证记录的含义

初始维护基线已有 IC2 577 项原生 GameTests、22 项分拣器针对性测试及八模组客户端自动验证；暮色 local5 历史记录为自身 85 项测试与独立验证 69 项。它们是此前交付的历史证据，不等于每次后续提交都已重新执行这些检查。

IC2 local17 客户端探针还完成真实界面配置、漏斗供料和跨区块输出；独立服务器探针完成实际保存、关闭、重启后的物品、电量与规则核对。隔离客户端缺少原版外部资源索引，因此声音与完整本地化不在该次验收范围。

旧异常地形不会因源码整理自动重新生成。没有修改玩家存档。Windows、第三方光影、完整 Boss/进度流程和长期多人负载不能用上述自动测试替代。

## 独立物流 local1 试玩边界

固定先 X 后 Z 的两点铺设器尚不支持自动绕障、覆盖升级和拖拽撤销。带上物品按离散位置显示，机械臂动作是已完成事务的反馈。速度／配方未定案；未完成完整八模组、全部 IC2 机器、跨区块卸载重载、长期多人及规模性能验证。异常中断的跨区块库存写盘不保证原子性。macOS 隔离客户端的上下坡、转弯及 Shift＋滚轮已实际验收，见 [local2 记录](verification/logistics-input-local2/README.md)；其他平台与完整整合环境仍未验收。切换坡向后，原准星可能落在斜面下方，需要重新对准带面或侧边。

传送带侧面共面闪烁已在 local3 修复，见 [模型验收](verification/logistics-side-local3/README.md)。本轮未测试第三方光影或其他显卡平台。

## Iris / Sodium 客户端兼容性

2026-11-03 已在暮色 local6 修复 Iris 1.11.7 包装 `prepareModel` 后导致暮色渲染 ASM 找不到原始方法体的问题。完整十模组 macOS 隔离客户端使用 Sodium 0.9.3-beta.1 与 Complementary Reimagined r5.9.3，在主世界及暮色维度完成光影开启和关闭对照。Sodium 0.9.2 与 NeoForge 26.3.0.83 的签名冲突仍存在，不能沿用。Windows、其他光影包及完整 Boss/透明渲染流程尚未验收，见 [local6 验证](verification/iris-compat-local6/README.md)。

本轮正常保存退出时，暮色 `travellers_wings_state` 的排队回包曾在 configuration 阶段访问玩家并记录异常，保存和退出完成，尚未修复。不要将此项日志写成完全无错误的验收。


## 暮色光影昼夜参数与实时阴影，2026-11-10

暮色 local7 已补齐原版太阳/月亮角，修复 Reimagined r5.9.3 + Iris 1.11.7 开启实时阴影时误用正午照明的问题。关闭实时阴影后该光影改读 worldTime，而 Iris 对固定时间维度返回 0，仍落在清晨附近，尚未覆盖。未为此加入侵入式适配。Unbound、其他版本和 Windows 尚未实测。现有退出网络异常、专服问题和 IC2 夜视仪光照大于 8 致盲规则继续保留。见 [local7 记录](verification/twilight-night-local7/README.md)。

## Client Utilities local1 验证边界

自动钓鱼、攻击、吃饭和内置菜单已实现，9 JUnit、20 个十四模组实机场景、8 项游戏事件派发/菜单记录及保存重启通过。水面浮动提前收竿与重绑定使用键被松开问题已修复。尚未完整验证操作系统物理键鼠及失焦/回焦、Windows 原生、远程/高延迟/低 TPS、玩家好友/PvP/团队实战、全部模组食物、暮色多部件 Boss、开光影时的助手画面和长期无人值守。自动选竿若切到主手，攻击需要玩家选回武器；同时准备两者可主手武器、副手钓竿。无 X-Ray。见 [验证](verification/client-utilities-local1/README.md)。

## 制式卡宾枪 local1 的原型边界

独立单枪原型已做原生测试和 macOS 客户端验证，尚未并入十四模组正式包。声音是原创合成占位，装填是整体枪身动作，没有独立手臂与弹匣动画；远程预测、Windows 物理输入、多人、光影、第三人称／左手与暮色 Boss 适配未完整验收。当前有限射程即时命中和简化头部白名单不等于最终弹道系统。见 [详情](../mods/firearms/README.md)。
