# Agent 开发与维护约定

## 2026-12-01 聚变扩展 local2 控制台与整炉电账

控制台从服务端同步实收 EU、冷端净回补、包层积热及最近一次停机。调整配方、注入或换热时，在 IC2 local41 上由零进度锂棒育成氚棒，烧完实际装出的 40 盒，核对两个蒸汽发电储能箱、各供电箱余额和同期裂变对照。更换美术时同步复核七种方块及玩家教程的正常／超温两张实机图。[玩家手册](docs/guides/ic2-fusion/README.md) · [电账和回归](docs/verification/fusion-local2/README.md)

## 2026-12-01 IC2 local41 作物架杂交

纯旧田用 1.12.2 Experimental 的 52 张卡做候选，定向配方检查当轮入选亲本及空架中心的环境。水渠在耕地层，培养床在架下第二格。修改后复跑旧田权重矩阵、菌岩原版随机刻、分析仪和交易袋种、64 格实收及旧世界升级。[迭代验收](docs/verification/crop-breeding-local41/README.md)

## 2026-12-01 IC2 local40 多电源共线

计算线损时沿当前供电端到接收端的导线寻路。调整电网时保留空 MFSU 支线对照，验证 2048 EU 单包到达后仍为 2048，同时复测真正超压与同刻多包。[接线与回归](docs/verification/ev-network-local40/README.md)

## 2026-11-28 IC2 批量工作台向高级漏斗出货 local39

物品弹出升级保留原来的容器查找，并在需要时按相邻面查询 NeoForge 物品能力。事务按实际接收量同时提交两端库存。调整时复测定向出货、筛选、满仓、部分接收及旧存档。[整包实机与回归](docs/verification/batch-crafter-local39/README.md)

## 2026-11-27 爆破矿机自主排液 local20

选区内的水和岩浆由矿机直接清理。施工时，液源生成检查使用目标格坐标，流动回灌只在已挖格拦截。外缘依据实际液源决定是否补壁。调整时复测池水在外缘留下尾水、池子跨滑轨批次、邻区无限水源、暂停恢复与旧存档。[实机与综合试玩包修订 6](docs/verification/quarry-void-local20/README.md)

## 2026-11-27 爆破矿机隔水、补给与筛选 local19

沿开挖区外缘追查来水，先补壁再挖。吸水插盒会处理回流进工作区的水，普通水流的等级变化不作地形更换。顶部和四侧可用漏斗补 TNT 和建材，底部出产物。补给仓保留旧槽位，废料样本只筛选新掉落。调整时复测 72 处补壁、跨堆扣料、长水柱分批抽水、旧存档和现有产物保留。[实机与回归](docs/verification/quarry-water-local19/README.md) · [综合试玩包修订 5](docs/verification/playtest-2026-11-27-r5/README.md)

## 2026-11-27 爆破矿机滑轨与三层开挖 local18

控制端按实铺的 L 形锁定主轨与横梁方向，沿轨端续放自动对轴。空层快进先检查外围来水。每批三层共用预检、补壁、掉落和扣费。调整时复测八种 L 形、客户端连续滑行、第三层保护回滚，以及旧存档的半层进度。[实机与回归](docs/verification/quarry-motion-local18/README.md)

## 2026-11-27 枪械 local39 固定机枪枪身交互

两种机枪的枪身选取按当前转轴计算。调整时检查枪管伸出底座的部分、前方有玻璃或实体、实际操作距离，以及第一人称和 F5 下的座柱、托架与枪身。[实机与回归](docs/verification/mounted-interaction-local39/README.md)

## 2026-11-27 枪械 local38 火神机枪弹箱供弹

普通弹药箱 27 格，大型弹药箱 54 格。旧箱沿用原方块实体 ID 和槽位。火神每刻先用枪上余弹，再从有权打开的水平相邻箱里按实际发数扣弹。空链和名称留在原槽。改动时核对同一刻跨链、两台火神共用一箱，以及重型机枪原有的 60 刻换链。[供弹与存档验证](docs/verification/vulcan-feed-local38/README.md)

## 2026-11-27 枪械 local37 火神枪座

火神的第一人称和 F5 视角共用方块上的转盘中心。托架绕转盘水平旋转，机身绕托架两侧的轴销俯仰。改动模型或渲染时，分别在连续转向、抬枪、压枪和切换视角时检查轴销及枪口特效的位置。[修复与验收](docs/verification/vulcan-mount-local37/README.md)

## 2026-11-27 综合试玩包

本包采用枪械 local36、基建 local17 和 IC2 local38。复核交付时按整包清单核对两个 ZIP 中的 15 个运行 JAR，以及维护包里的 8 份源码。物流 local4 继续单独分发。[版本清单与局域网交付记录](docs/verification/combined-2026-11-27/README.md)

## 2026-11-26 枪械 local35 火神机枪

火神与重型机枪共用枪座、150 发弹链和换链流程。服务端每刻至多结算四发火神弹，每批回执驱动两种视角的转管、进给和循环声。调整时核对不足四发、空台外露弹节、F5 和开火方与旁观方的枪口位置。[验证记录](docs/verification/vulcan-local35/README.md)

## 2026-11-26 盾构机提速与等电 local17

按盾头宽度计算新步用时。自动等电保留输入租约，重新预检后才扣电施工。HUD 和装配页同步本步费用与实际差额，联机协议 5。调整时复测 7×7 高速续行、真缺 1 EU、缓冲上限和重载停机。[实机和回归](docs/verification/boring-drive-local17/README.md)

## 2026-11-26 盾构机按进水风险封板 local16

在计划外圈和挖空面上反查来水路径。确认干燥时只铺外圈，水路连通、区块未加载或超出检查范围时先封后挖。调整时用同一台车复测干洞到水池、玻璃扣料、保护回调及重载干燥情况。[同车验证](docs/verification/boring-water-risk-local16/README.md)

## 2026-11-26 盾构机清障 local15

盾构机按钻头等级检查施工限制。工具类型只影响需要正确工具的方块掉落，蜘蛛网可清除。修改时复测开挖面、封板、黑曜石和保护事件。[旧版对照与验证](docs/verification/boring-clearance-local15/README.md)

## 2026-11-23 盾构机碰撞 local13

盾构机的外接箱用于实体查询，玩家移动用车身与已装盾头各自的实体形状。调整时复测 7×7 车身侧面、卸盾、转向、非整格位置和跨区块及垂直区段的盾头边缘。联机两端用同一版本，协议 4。[碰撞与旧车验证](docs/verification/boring-collision-local13/README.md)

## 2026-11-21 盾构机敞口入水 local12

吸水模块处理开挖面的水，启用管壁时先补新断面和前方封板。不得用车身四周是否干燥、旧矿道是否封闭决定能否前进。修改时用同一台 7×7 旧车复测进水起步、逐刻行走和保存重进，并核对缺模块、缺建材的整步回滚。[整包验证](docs/verification/boring-water-local12/README.md)

## 2026-11-21 综合试玩包修订 5

IC2 local37 合入分拣机可选 D 输入、逐面白名单和可保存的逐件输出批次。修改时用真实菜单与旧存档校验 D 的同步、满仓、余量与扣电；构建沿用修订 4 的已验收 IC2 快照。[合包与验收](docs/verification/sorting-local37/README.md)

## 2026-11-20 综合试玩包修订 4

基建扩展 local11 同时收录盾构机顶灯与爆破矿机遇水补壁。合包以已验收的源码快照为准，按模组记录 JAR、源码归档和校验值。IC2、唱片、打包和茶工艺重新构建核对，整包同一存档验证两个功能及重进。[合包与验收](docs/verification/playtest-2026-11-20-r4/README.md)

## 2026-11-20 爆破矿机遇水补壁 local10（本地试玩）

滑轨补壁以锁定矩形的外缘为准。每批先提交对应外缘的墙，再打开开挖面；选区内水由吸水插盒处理。修改时复跑中间水坑、边缘进水及再降一层，同步核对墙外水源、放置权限与建材存档。[测试存档与验证](docs/verification/quarry-lining-local10/README.md)

## 2026-11-20 盾构机顶灯 local9（本地试玩）

盾构机顶灯位置按起点和当前轴向坐标取模。修改时核对空灯位补货、折返、4×4 固定中列、两种管壁模式及共享灯槽的库存保护。[实机与回归](docs/verification/boring-roof-lights-local9/README.md)

## 2026-11-20 综合试玩包修订 3

基建扩展 local8 校验主轨与横梁方向及紧接后续同类轨道的单格断口。失败位置通过方块实体更新和存档同步，不改已组装长宽。调整诊断时同时核对实际菜单、停机保存重进、清障续挖和旧版雪地与盾构机专项。[整包与验收](docs/verification/playtest-2026-11-20-r3/README.md)

## 2026-11-20 综合试玩包修订 2

IC2 local36 合回海晶碎片冷却液与海晶砂粒荧石粉配方。基建扩展 local6 在开启管壁时检查附近流体能否触及即将打开的断面。修改时保留同一台 7×7 盾构机隔墙通过、打开缺口后停机的对照，以及实际水域连续施工回归。[整包与验收](docs/verification/playtest-2026-11-20-r2/README.md)

## 2026-11-20 综合试玩包

11 月 20 日综合试玩包共 15 个模组，合入枪械 local32、IC2 local35、基建 local5 和助手 local4。已核对局域网主页下载、中文路径复制及整包存档重进。[完整包与验收](docs/verification/combined-2026-11-20/README.md)

## 2026-11-20 枪械 local32 喷火枪玻璃罐（本地试玩）

枪与散罐共用八棱玻璃罐模型，液面读取罐内实际余量。改握点时分别复核第一人称左右主手、旁观者握姿和近景火流起点。固定相机下比对满罐、半罐、空罐与卸罐。[动图与双客户端记录](docs/verification/flamethrower-local32/README.md)

## 2026-11-20 IC2 local35 船只操控

橡皮艇、碳纤维轻艇和电力船的倍率只作用于原版划桨推力，水阻和冰面摩擦走原版。带电的电力船由服务端每刻扣 4 EU 并同步带电状态。后续改动用原版船对照持续划动、转向、松键和冰面滑行，检查断电后减速和旧船重载。[整包与回归](docs/verification/ic2-boats-local35/README.md)

## 2026-11-20 枪械 local31 喷火枪（本地试玩）

火流从枪口向前 8 格、末端宽 4 格，按目标碰撞箱核对遮挡。燃料罐每颗火焰弹存 60 刻、上限 180 刻。枪内保存完整罐物品，换罐和卸罐需保留余量和名称。修改时复核门边与全遮挡、三目标、抗火、水墙、燃料更新时的第一人称持枪姿态。[试玩与验证](docs/verification/flamethrower-local31/README.md)

## 2026-11-19 客户端助手 local4 生物高亮（本地试玩）

高亮半径独立保存，默认 32 格，菜单支持 1–128 格整格输入。世界画面完成后合成独立模型遮罩，暮色部件沿用本帧的部件渲染器。调整绘制阶段时，用整包对照实心墙后不同距离的生物、原版发光和开关光影。[实机记录](docs/verification/client-utilities-local4/README.md)

## 2026-11-19 基建扩展 local5 高级漏斗（本地试玩）

主线每次出货先查正下方的样品，部分接收时保留余量，外部抽取也要尊重分拣口。用错峰的计划刻驱动搬运，空线休眠，堵塞退避。调整调度时复跑 512 个漏斗的空闲、满仓和满速对照，同时核对实际送达数量。[验证记录](docs/verification/advanced-hoppers-local5/README.md)

## 2026-11-18 当前交付 · 重型机枪 local30 联机表现

开火确认带机枪座实体 ID，协议升至 14。机枪台与物品模型的弹药共用标准弹的红铜色板，抛壳起点按当前视角的机匣位置变换。修改时复核开火方和旁观方的渲染。双客户端联机实录、113 项 GameTests 及整包记录见 [交付验证](docs/verification/heavy-machine-gun-local30/README.md)。

## 2026-11-18 历史交付 · 重型机枪 local29 连射表现

客户端按服务端射击确认推进弹链和枪身后坐，通过独立模型保持弹箱稳定。静止时使用完整模型，协议沿用 13。30／60 FPS 第一人称实录、113 项原生测试及整包下载核对见 [交付记录](docs/verification/heavy-machine-gun-local29/README.md)。

## 2026-11-18 历史交付：重型机枪 local28 美术

完整包 `Minecraft26.3-Mods-Firearms-local28.zip` 更新枪械模组。固定底座、可转动上半部和物品栏套件共用美术源 `mods/firearms/art/heavy_machine_gun_art.py`。修改部件时，物品栏套件须同时平移几何和旋转原点。与 local27 比对的 75 个生产类字节一致，协议 13。实机对照、113 项原生测试及完整包校验见 [交付记录](docs/verification/heavy-machine-gun-local28/README.md)。

## 2026-11-18 枪械 local27 固定机枪台

机枪台持有一条 150 发弹链。骑乘实体只同步余弹显示，每次射击由方块实体核对当前乘客、扣弹并控制射速。弹链共用装弹台和手装逻辑，独立的供弹类型防止卡宾枪装入弹链。协议 13。独立 JAR、113 项原生用例、十五模组输入与保存重启见 [验证记录](docs/verification/heavy-machine-gun-local27/README.md)。

## 2026-11-14 历史交付：Client Utilities local3 自由攻击视角

完整包 `Minecraft26.3-Mods-Utilities-local3.zip` 只更新客户端助手，其余十四个 JAR 与暮色森林 local10 一致。默认自由视角，旧 `rotate` 配置也升级为自由，可在攻击设置切换“跟随目标”。保留砍脚口采样、原版攻击和手动暂停。14 项 JUnit、13 项视角专项、20 项功能回归、10 项菜单与输入测试、保存重进和完整 LAN 下载通过。见 [验证与安装](docs/verification/client-utilities-local3/README.md)。

## 2026-11-14 历史交付：暮色森林 local10 冰盾同步

完整包 `Minecraft26.3-Mods-TwilightForest-local10.zip` 只替换暮色森林。部件同步在客户端世界仍存在、消息属于当前连接时应用。旧存档、七块冰盾实时更新、连续退出重进与新 JVM 保存重进通过。资源构建显式跟踪版本，避免增量构建保留旧模组元数据。[验证与安装](docs/verification/twilight-queen-local10/README.md)。

## 2026-11-14 历史交付：暮色森林 local9 地表荆棘

完整包 `Minecraft26.3-Mods-TwilightForest-local9.zip` 只换暮色，其余十四个 JAR 与 local8 整合包一致。荆棘读取 `WORLD_SURFACE_WG`，各分枝与附属落块避让最终城堡部件所在区块；邻区引用超出当前生成范围时跳过该目标。两组种子四座城堡的落点、所有部件、城堡材料和主堡下方死岩一致，高原边缘新增荆棘。雪怪洞窟和极光宫殿刷怪实测通过，女王在场退出有冰盾同步异常留档。旧锁 `pack/history/mods-twilightforest-local8.lock.json`；[验证与安装](docs/verification/twilight-thorns-local9/README.md)。

## 2026-11-14 历史交付：暮色森林 local8 黑暗森林树干修复

完整包 `Minecraft26.3-Mods-TwilightForest-local8.zip` 只替换暮色森林，另外十四个 JAR 与 Firearms-local26 一致。补厚暮色橡树叶的 `blocks_motion_in_heightmap` 标签，使水深过滤器通过叶盖下的干地。旧世界已生成区块保持原样。85 项暮色、72 项独立验证、十五模组同种子新世界／保存重进／旧世界副本及完整 HTTP 下载通过。荆棘之地死岩同类漏标已隔离复现，待验证最终高原影响。旧锁 `pack/history/mods-firearms-local26.lock.json`；[验证与安装](docs/verification/twilight-trees-local8/README.md)。

## 2026-11-13 历史交付：枪械 local20 红点镜占屏比例

枪械 local20 按参考图占屏比例将整套红点镜缩至 local19 的 60%。16∶9 实机外框从 23.4% 屏宽降至 13.8%，参考图人工估计约 13.7%。围绕原瞄线中心缩放，APERTURE_Y、抵肩距离、红点与原生手臂保持；四部件窄导轨支座连接缩小的镜体，79 部件同源生成。91 项最终 JAR、十五模组 30／60 FPS、三种画幅、左右手、射击换弹、旧世界库存与保存重进通过。仅 RedDotGeometry、两个模型 JSON 和版本元数据变化，其他 60 个生产类、137 个资源字节保持。协议 11，完整包 Minecraft26.3-Mods-Firearms-local20.zip 仅更新 firearms，其他十四个 JAR 与 local19 一致；旧锁 pack/history/mods-firearms-local19.lock.json。LAN 仍 http://192.168.1.6:8778/。Windows、远端多人与完整光影未新增验收。见 [参考与实机对照](docs/verification/carbine-local20/README.md)。

## 2026-11-13 历史交付：枪械 local19 红点镜轮廓

枪械 local19 按参考图把红点镜做扁并缩小：外框宽度约为 local18 的 85.5%、高度 74.9%，宽高比 1.33∶1，边框与支脚同步调整。镜框中心高度重新对齐，抵肩深度、安装位置、原生手臂与玩法保持。75 个部件同源生成第一／第三人称和物品模型。91 项最终 JAR、十五模组 30／60 FPS、不同画面比例、左右手、连射换弹与保存重进通过。137 个其他资源和 58 个其他生产类与 local18 字节相同；两处客户端类仅内联镜框高度常量变化。协议 11，完整包 Minecraft26.3-Mods-Firearms-local19.zip 只替换 firearms，其余十四个 JAR 保留；旧锁 pack/history/mods-firearms-local18.lock.json，LAN 仍 http://192.168.1.6:8778/。本轮未新增 Windows、远端多人或完整光影验收。见 [验证交付](docs/verification/carbine-local19/README.md)。

## 2026-11-13 历史交付：枪械 local18 第一人称抵肩瞄准

枪械 local18 修正卡宾枪第一人称抵肩观察位置：机瞄和红点瞄准时收回整枪，视线越过枪托，松开与换弹沿原有过渡回到持枪位置。完整几何、原生手臂、后坐和玩法保持。仅 CarbineClient 与版本元数据改变，139 个资源和其他 60 个生产类与 local17 字节一致。91 项最终 JAR、十五模组 30／60 FPS、不同屏幕比例与 FOV、原生左右手、连射换弹和保存重进通过。完整包 Minecraft26.3-Mods-Firearms-local18.zip 仅替换 firearms，其余十四个 JAR 保留；协议 11。旧锁 pack/history/mods-firearms-local17.lock.json，LAN 仍 http://192.168.1.6:8778/。本轮未重复远端多人、Windows 或完整光影验证。见 [验证交付](docs/verification/carbine-local18/README.md)。

## 2026-11-13 历史交付：枪械 local17 红点镜后置安装

枪械 local17 将红点镜移到机匣后段、握把上方，镜体按新安装距离缩小，开镜高度同步计算。第一人称与物品模型共用 MOUNT_Z，独立配件图标抵消安装位移；原后照门拆成独立组，装镜时隐藏、裸枪恢复。原生手臂、声音、后坐和全部玩法类保持，协议仍为 11。最终 91 项、十五模组双 JVM、原生合成／装拆／维修／射击／换弹及保存重进通过；首次旧越肩 48 格用例偶发失败留档，补诊断后同生产 JAR 全量通过，原因未定位。完整包 Minecraft26.3-Mods-Firearms-local17.zip 仅替换 firearms，其余十四个与 local16 字节一致，旧锁 pack/history/mods-firearms-local16.lock.json；LAN 仍 http://192.168.1.6:8778/。Windows、高延迟与完整光影未全验，暮色退出配置异常仍保留。见 [验证交付](docs/verification/carbine-local17/README.md)。

## 2026-11-13 历史交付：枪械 local16 卡宾枪红点镜

枪械 local16 为卡宾枪新增可装卸 1 倍红点镜，两铁锭＋玻璃板＋红石粉合成，枪械工作台装拆。按参考图细化薄镜框、倒角与夹座，并依反馈将配件缩小到初次精修版的 68%；同源开镜中心高度同步调整，枪身不缩放。白点渐变为红点，通透视野，保留原生手臂、射击规则和旧库存。4 倍镜仍只用于 98K，未知 optic ID 不覆盖，物品模型按组件精确值选择。协议 11，两端同更。91 项最终 JAR、十五模组双 JVM 回环联机、真实合成／装拆／维修／换弹和保存重进通过。完整包 Minecraft26.3-Mods-Firearms-local16.zip 只替换 firearms，其他十四个 JAR 与 local15 一致，旧锁 pack/history/mods-firearms-local15.lock.json；LAN 仍 http://192.168.1.6:8778/。Windows、远程高延迟与完整光影未全验，既有暮色退出配置异常仍保留。见 [验证交付](docs/verification/carbine-local16/README.md)与[设计](docs/design/firearms-red-dot.md)。

## 2026-11-13 历史交付：枪械 local15 第三人称拉栓

枪械 local15 补齐 98K 第三人称原生双臂拉栓，旁观者枪栓、机械声与延迟抛壳共用 RifleCycle。越肩人物靠左下，机瞄与镜内保留中心白点；瞄准散布缩小、腰射增大，新增淡烟轨迹并修正视觉枪口起点。保持伤害、后坐弹簧、库存、制造及第一人称原生手臂。协议 10，两端同更。86 项最终 JAR、十五模组双 JVM 回环联机、30／60 FPS 单机、镜头碰撞、左右手和保存重进通过。完整包 Minecraft26.3-Mods-Firearms-local15.zip 仅替换 firearms，其他十四个 JAR 与 local14 一致，旧锁 pack/history/mods-firearms-local14.lock.json；LAN 仍 http://192.168.1.6:8778/。新增玩家渲染层须清除原静态枪提交并恢复操作手姿态，不能让整枪随拉栓手漂移。淡烟最多 24 条／48 面片，切世界清空。固定右肩与 4 倍镜；Windows、异地延迟和完整光影未全验，暮色退出配置异常仍在。见 [验证交付](docs/verification/kar98k-local15/README.md)。

## 2026-11-13 历史交付：枪械 local14 开镜与拉栓

枪械 local14 按用户 GTA 截图改为圆形镜面、柔和暗角、绿色分段环与平滑开镜。开枪后退镜拉栓，持续右键自动回镜；第 6／12／18／20 tick 的抬栓／抽壳／推栓／锁闭声音共用动作时间线，第 12 tick 才抛壳。保持 MC 原生手臂，迟到确认等待、切槽取消，表现不扣物品。协议 9，两端同更。85 项最终 JAR、30／60 FPS 十五模组实机、三种画幅、延迟注入、左右手皮肤／袖子及保存重进通过。完整包 `Minecraft26.3-Mods-Firearms-local14.zip` 仅更新 firearms，其他十四个 JAR 与 local13 一致；旧锁 `pack/history/mods-firearms-local13.lock.json`，LAN 仍 http://192.168.1.6:8778/。镜面在最底层并结束 GUI stratum，防止 Xaero HUD 被批次排序遮住。`RifleCycle`／`RifleActions` 统一第一人称动作与服务端确认的特效；仍无画中画、变倍和完整第三人称拉栓。暮色退出异常仍在，Windows、真实远程和完整光影未全验。见 [验证交付](docs/verification/kar98k-local14/README.md)。

## 2026-11-13 历史交付：枪械 local13 98K 与瞄准镜

枪械 local13 新增 98K、7.92×57 mm 分件弹药和可装卸 4 倍镜。5 发内置弹仓，R 每 18 tick 补一发，单击射击、24 tick 拉栓间隔；已完成颗保留，未完成颗可取消。卡宾枪基础身体伤害 7，98K 24，爆头统一三倍，继续原版护甲和类人生物标签判定。原生手臂与旧 5.56 库存保留，协议 8，两端同更。85 项最终 JAR、十五模组实际按键／合成／工作台与正常保存重进对照通过。完整包 `Minecraft26.3-Mods-Firearms-local13.zip` 仅替换 firearms，其余十四个 JAR 与 FluidCells-local33 一致。旧锁 `pack/history/mods-fluidcells-local33.lock.json`，LAN 仍 http://192.168.1.6:8778/。`GunDefinitions` 定义枪械参数，`Attachments` 管理 optic 类型与倍率；新弹药不允许进入旧弹匣，98K 不使用可拆匣。美术源 `kar98k_model.py`，本地狙击素材已随必要源文件保存。首版固定倍率方形视窗，无画中画／变倍／远端完整拉栓。两次退出有暮色配置阶段玩家读取异常，服务器保存及新 JVM 数据对照通过，日志保留；Windows、真实远程与完整光影未全验。见 [验证交付](docs/verification/kar98k-local13/README.md)及[玩法](docs/design/firearms-98k.md)。

## 2026-11-13 历史交付：IC2 local33 流体单元尾量灌装

完整包 `Minecraft26.3-Mods-FluidCells-local33.zip` 仅替换 IC2，其他十四个 JAR 与 UU-local32 一致。流体单元可一次装入 1–1000 mB，仍按实际存量整只排空。部分灌装复用 `Fluid` 保存数据，满单元保留旧 ID。储罐批量处理必须分别结算不同组件的成品。665 项最终 JAR 原生测试、干净复制与下载核对见 [local33 验证](docs/verification/fluid-cells-local33/README.md)。

## 2026-11-13 历史交付：IC2 local32 水晶联机价格

完整包 `Minecraft26.3-Mods-UU-local32.zip` 仅替换 IC2，其余十四个 JAR 与 Firearms-local12 字节一致。模式水晶提示使用登录时同步的服务端 UU 价格，退出清除。保留原模式物品组件与复制结算。默认 120 mB、自定义 180 mB、旧水晶、混版回退、十五模组单机、662 项最终 JAR 原生测试与完整 HTTP 下载通过。旧锁 `pack/history/mods-firearms-local12.lock.json`，LAN 仍 http://192.168.1.6:8778/。见 [local32 验收](docs/verification/uu-local32/README.md)。

## 2026-11-13 历史交付：卡宾枪 local12 口径兼容

卡宾枪 local12 将现有标准弹、铜弹壳和普通弹头明确为 5.56×45 mm；保留全部物品 ID 与保存组件，旧散弹、预装弹匣和枪内余弹直接继续使用，新旧同类物品可堆叠。手装、快速装弹台和换弹共用兼容查询。通用火药份、配方产量、伤害、射击手感与原生手臂保持，协议仍为 7。73 项最终 JAR 原生测试、真实 local11 保存升级与使用、正常 JVM 保存重进通过。94 个非语言 assets/data 文件及其他十四个 JAR 与 local11 字节一致。`Ammunition` 分开定义口径、弹头类型与弹匣规格，不给旧物品追加组件。当前仅普通 5.56；其他口径、钻石弹头与混装未实现，未来须同步扩展弹种保存和原子换弹，不能只改配方。完整包 `Minecraft26.3-Mods-Firearms-local12.zip`，旧锁 `pack/history/mods-firearms-local11.lock.json`；中文路径复制和新旧完整 HTTP 下载通过，LAN 仍 http://192.168.1.6:8778/。Windows、真实远程多人及完整光影未新增验收。见 [验证交付](docs/verification/carbine-local12/README.md)。

## 2026-11-13 历史交付：卡宾枪 local11 越肩瞄准

卡宾枪 local11 增加右键越肩瞄准、持续中心准星、后方／侧墙／低顶镜头避让，以及远端持续举枪同步。服务端重建镜头瞄准点，再从玩家眼睛检查射线，保留 64 格射程与原有散布／伤害／后坐／弹药规则。协议 7，两端同更。66 项最终 JAR、十五模组实机、30／60 FPS 过渡、墙角受阻、换弹、极限俯仰、旧存档与正常 JVM 重进通过。全部 96 个 assets/data 和其余十四个 JAR 与 local10 字节一致。真实 Camera 在视锥准备前移动，只开放 setPosition(Vec3)；近墙压缩时可隐藏本地人物，原生模型／手臂保持。固定右肩，无自由环绕／掩体吸附／完整第三人称换弹；左主手枪身可见面积较少，模型尚无贴墙抬枪。旧锁 `pack/history/mods-firearms-local10.lock.json`；LAN 仍 http://192.168.1.6:8778/。本机 Complementary 越肩画面通过，Windows／真实远程多人未完整验。见 [验证交付](docs/verification/carbine-local11/README.md)。

## 2026-11-13 历史交付：卡宾枪 local10 弹匣统一

卡宾枪 local10 将独立弹匣、手持补弹和工作台陈列统一到枪上弹匣的弯曲匣体、侧筋、深色底板与金属配色。共享源 `mods/firearms/art/magazine_assets.py`，枪上几何与原生手臂、动作节拍、玩法规则保持；协议沿用 6。53 项最终 JAR、十五模组实机、旧存档与正常保存重进通过。完整包仅替换 firearms，其余十四个 JAR 与 local9 相同。旧锁 `pack/history/mods-firearms-local9.lock.json`；LAN 仍 http://192.168.1.6:8778/。工作台必须用方块图集副本 `textures/block/workshop/magazine.png`，不能直接混用物品图集，否则 26.3 拒绝整个模型。原始失败与最终检查见 [验证交付](docs/verification/carbine-local10/README.md)。

## 2026-11-13 历史交付：卡宾枪 local9 表现优化

卡宾枪 local9 改原版灰色工作台 UI、五项组件像素图标，恢复第一人称枪托并调整近景位置；原生双臂第三人称举枪、服务端确认的墙面弹痕／抛壳／曳光和更强基础后坐。制造、伤害、库存和声音保持，协议 6。53 项最终 JAR、弹簧检查、十五模组实机与正常保存重进通过。完整包仅更新 firearms，其余十四个 JAR 原样；旧锁 `pack/history/mods-firearms-local8.lock.json`，LAN 首页仍 http://192.168.1.6:8778/。见 [验证与交付](docs/verification/carbine-local9/README.md)。`component_icons.py` 和 `shot_effect_assets.py` 纳入总生成器；第三人称通过原生枚举扩展，不能删除对应声明。特效不生成物品、切世界清除并限制数量；远端仅瞄准不射击、完整第三人称换弹仍未同步。

## 2026-11-13 历史交付：卡宾枪 local8 完整内测包

2026-11-13，完整包 `Minecraft26.3-Mods-Firearms-local8.zip` 新增卡宾枪 local8，共 15 个生产 JAR，原 Utilities-local2 的 14 个逐字节保留。原生合成、R 换弹／射击、组枪／维修／逐发与漏斗补给、正常 JVM 保存重进、中文路径复制和完整 HTTP 下载校验通过。仅本次局域网内测；Windows、远程多人及光影未完整验收。旧锁 `pack/history/mods-utilities-local2.lock.json`，LAN 首页仍 http://192.168.1.6:8778/。见 [交付记录](docs/verification/firearms-pack-local8/README.md)。首次压弹测试窗口早于最后一颗结束，扩展录制窗口后完整通过，原失败保留；生产代码未改。

## 2026-11-12 独立开发：制式卡宾枪 local8 弹药组件

按用户要求参考当前 MC 铜锭取样，采用红铜主体／深棕阴影／窄浅铜高光，散装弹药、弹壳和弹头改八棱截面；同步手装及装弹台弹药，枪身与原生手臂贴图不改。源为 `art/ammunition_assets.py`，总生成器调用；手装使用独立图集，不改 `carbine.png`。

新增 `cartridge_case`、`standard_projectile`、`powder_charge`。两铜锭→64 弹壳，铜锭＋铁锭→32 普通弹头，一火药→32 火药份，各一组件→一发标准弹。避免一铜锭配方覆盖原版铜粒；旧直接制弹配方移除，`rifle_round` ID 和已有弹药／弹匣保留。十一项普通配方均有发现规则，原料不能直接装匣。材料与产量是游戏抽象，未来钻石弹头尚未实现；不能仅把新弹头塞入标准配方而宣称支持弹种，后续需设计弹匣类型记录。

协议 5；51 项最终 JAR、真实原版菜单 32 次批量合成、铜色实机、逐发结算及组件／库存正常 JVM 保存重进通过。见 [local8](docs/verification/carbine-local8/README.md)与[设计](docs/design/firearms-ammunition/standard-round.md)。保留枪械机制、声音、耐久与加工逻辑；仍独立内测，正式包和 LAN 不改。

## 2026-11-12 独立开发：制式卡宾枪 local7 工作台美术

按用户反馈重做两个简陋箱体：枪械工作台为维修垫／台钳／工具盒／双抽屉军械台，快速装弹台为开放压装架／顶部弹药料斗／四侧弹匣入口。共用 12 张 32×32 原创像素材质，46／49 个部件，源为 `mods/firearms/art/workshop_assets.py`，`build/check` 与总生成器同步。菜单配套改色，陈列枪与弹药均固定装饰，不随库存变化，不产出物品。

`WorkshopBlock` 新增四向放置、旋转、主体轮廓和非完整遮挡；旧无朝向状态按北向加载，旋转保留原方块实体，世界上下／四侧端口保持。新增方块状态要求两端更新，协议 4。枪、手臂、声音、配方、库存／加工类字节保留。48 项最终 JAR 测试、实机多方向／菜单／热重载、完整生存操作与 JVM 保存重进见 [local7](docs/verification/carbine-local7/README.md)。仍独立内测，不改正式包和 LAN 页。

## 2026-11-12 独立开发：制式卡宾枪 local6 生存内测

用户授权单枪制造、补给、耐久维修；枪与三个组件不用木板，枪械工作台必须消耗机匣／枪管／握持组件和燧石各 1。工作台自身可用原版工作台。八项普通配方均有原版发现进度；原三铁弹匣与铁桶冲突，已改两铁一铜。

主手弹匣长按右键每 12 tick 装一颗，首颗也等待，松开取消未完成颗，连点不能加速；`MagazineLoadingModel` 配合原生手臂逐颗压入。快速装弹台上进散弹药、四侧进弹匣、下出成品，凑足 30 发缺额后 10 tick 自动装满，不足则等或按钮补现有数量。枪械工作台手动组装／维修，无电、不常载，拆除掉库存。2,000 发耐久只在有效射击扣 1，耗尽保留枪与余弹；维修包恢复 500，保留名称和插匣状态。旧枪默认满耐久，协议 3。

46 项最终 JAR 原生测试、实际配方／菜单／漏斗／慢装／维修、正常保存后 JVM 重进、30／60 FPS 原有射击和宽窄／左右手专项通过，见 [验证](docs/verification/carbine-local6/README.md)与[规则](docs/design/firearms-survival-beta.md)。原有枪械几何、后坐与换弹类和声音字节保留；新增装弹不改变原生皮肤规则。仍独立本地内测，正式十四模组包、锁和 LAN 页不变。

## 2026-11-11 独立开发：制式卡宾枪 local5 动作与后坐

用户要求继续打磨换弹／晃动／后坐并保留 MC 原生手臂。`CarbineReloadPose` 统一弹匣和手的接触点，含插匣轻顿、空仓机柄动作；原生前臂只调整朝向。`CarbineMotion` 分离枪身后退、抬枪、镜头和横向回弹，减小瞄准／步行晃动，取消射击镜头侧倾，自身后坐不再反馈为鼠标晃动。44／56 tick 换弹、30／45 tick 声音节点、服务端最终交换保持。

20 项最终 JAR GameTest、不同帧率弹簧／轨迹检查、实机 30／60 FPS 连射和完整原生皮肤／袖子／左右手专项通过。32 个 assets／data 文件与 local4 字节一致，服务器类不改，见 [验证与预览](docs/verification/carbine-local5/README.md)。仅独立本地试玩；GTA 风格是调校目标，不宣称使用原版动作或后坐参数。

## 2026-11-11 独立开发：制式卡宾枪 local4 枪声

用户提供 `192.168.1.2:8765` 的 GTA 武器音频服务，已选程序化步枪 `_1`／`_5` 两个完整单发接入，来源见 `mods/firearms/art/audio-source/provenance.json`，处理／等权选择见 `selection.json`。空间声由第一份低通派生，机械声仍为合成。未确认这些采样是 GTA 制式卡宾枪最终混音，不能宣称完全还原。素材属于原权利人，当前仅本地试玩，未公开发布。

全部 13 个生产 class、原生手臂、模型和配方与 local3 字节一致。20 项最终 JAR 测试、实际两变体播放／十发不重复／换弹取消、解码及叠加余量检查通过，见 [local4](docs/verification/carbine-local4/README.md)。不依赖 LAN 在线构建，旧第三个开火占位已删除，正式整包和发布锁未改。

## 2026-11-11 独立开发：制式卡宾枪 local3

用户明确要求使用 MC 原生玩家手臂。local3 删除自制手套／袖口，改为 `CarbineArms` 调用当前玩家的 `AvatarRenderer` 左右手入口，沿用皮肤、普通／纤细模型、独立袖子开关、主手设置、隐身和 `RenderArmEvent`。手部动作只调整握点、旋转及统一近景缩放，后续不要自行恢复自制手套／袖口。

原版双手提交会共用模型并覆盖两侧袖子可见性，必须在提交双手后恢复各自设置；不对称皮肤的截图像素检查已覆盖。20 项最终 JAR 原生测试和原生手臂实机检查通过，见 [local3](docs/verification/carbine-local3/README.md)。声音、普通类字节与运行资源沿用 local2，尚未并入十四模组包；第三人称换弹和光影／真实远程多人仍未完整验收。

## 2026-11-11 独立开发：制式卡宾枪 local2

`mods/firearms` 单枪试玩版更新模型、独立双手／弹匣／拉机柄动作、按帧后坐弹簧、转向与走动惯性、分段机械声和本地开火表现预测。服务端继续控制命中与扣弹；3 tick 持续射速，1 tick 到包容差不能增加累计额度。换弹库存仍在完成时原子交换，动画插匣不提前转移物品。协议 2，联机两端需匹配。

20 项最终生产 JAR 原生测试、客户端连射／取消／左手／菜单／延迟回执注入、最终 JAR 实机及正常 JVM 保存重启通过，见 [local2](docs/verification/carbine-local2/README.md)。用户稍后提供枪声，当前为原创合成占位，入口 `mods/firearms/art/audio-source`。第三人称换弹、玩家皮肤手臂、真实远程联机、Windows 与光影整包未验。仍独立交付，不改当前十四模组完整包、发布锁或 LAN 页。

## 2026-11-10 当前交付：Client Utilities local2

最新完整包 `Minecraft26.3-Mods-Utilities-local2.zip` 有 14 个生产 JAR，仅更新助手；其他 13 个与 Infrastructure-local4 逐字节一致。自动攻击从眼睛连线改为实际碰撞箱多点可见性，修复半砖／活板门砍脚口与侧缝；转向、距离和遮挡共用选点。右 Shift → 参数 → 攻击设置新增默认关闭的隔墙攻击与独立距离，仍受总距离、武器与原生服务端判定限制，保护筛选不变。旧配置默认不隔墙，仅参数保存，重进世界自动功能关闭。

12 项 JUnit、旧 JAR 5 项对照、新 JAR 17 项几何专项、20 项既有功能场景、9 项原生输入／菜单记录、真实 JVM 保存重启、中文路径复制和完整 HTTP 下载通过。有限采样不能保证所有极窄开口，可先手动瞄准露出部位；Windows 物理输入、远程联机及长期高密度负载未完整验收。旧锁 `pack/history/mods-infrastructure-local4.lock.json`，LAN 首页仍 http://192.168.1.6:8778/。见 [使用](mods/client-utilities/README.md)与[验证交付](docs/verification/client-utilities-local2/README.md)。

## 2026-11-10 历史交付：IC2 Infrastructure local4

此前完整包为 `Minecraft26.3-Mods-Infrastructure-local4.zip`，14 个生产 JAR。基建扩展 local4 增加基岩缝清理、定向出货、废料样本和两页 UI，其他 13 个 JAR 与 Infrastructure-local3 逐字节一致。130 项源码／最终 JAR 与十四模组 GUI、物品守恒和正常 JVM 保存重启通过。旧锁归档 `pack/history/mods-infrastructure-local3.lock.json`，LAN 首页仍 http://192.168.1.6:8778/，完整下载和中文路径复制检查通过。见 [功能](docs/verification/quarry-operations-local4/README.md)与[交付](docs/verification/infrastructure-pack-local4/README.md)。

## 2026-11-10 历史交付：IC2 Infrastructure local3

此前完整包为 `Minecraft26.3-Mods-Infrastructure-local3.zip`，14 个生产 JAR。可选基建扩展升级至 local3，包含爆破矿机和盾构机实体处理，其余 13 个 JAR 沿用 Utilities-local1。整包与 local3 客户端验证的生产 JAR 逐个一致。前一锁归档为 `pack/history/mods-utilities-local1.lock.json`，局域网首页仍为 http://192.168.1.6:8778/。见 [交付记录](docs/verification/infrastructure-pack-local3/README.md)。

## 2026-11-10 历史交付：Client Utilities local1

完整包 `Minecraft26.3-Mods-Utilities-local1.zip` 有 14 个生产 JAR，新增可选客户端助手，同时纳入已验收的暮色 local7 夜间补丁，其他 12 个与 Biome-local31 字节一致。助手与 IC2 Infrastructure 分别可省略。详细记录见 [验收](docs/verification/client-utilities-local1/README.md)。

工程 `mods/client-utilities`，`./dev build/test/client client-utilities`。右 Shift 中文菜单，只含钓鱼/攻击/吃饭，X-Ray 暂缓。仅客户端、不依赖 IC2、无自定义协议；纳米剑用 ID 白名单，走原生冷却、伤害和耗电。默认关闭，只保存参数；吃饭优先，手动切槽后不得恢复旧槽；GUI/失焦/坐乘暂停，死亡/重连/换世界关闭。钓鱼超时必须计连续离水，不能把浮漂出生时间当离水时长；NeoForge 键盘事件晚于原版设键状态，取消自动持键时必须保留玩家新按下的使用键。

最终 9 项 JUnit、20 个十四模组真实交互场景、8 项游戏键鼠事件分发/菜单记录、保存重启和干净复制/HTTP 校验通过。测试探针不进生产 JAR，源码和 GPL 许可随包提供。操作系统物理键鼠/失焦专项、Windows、远程联机、所有模组食品与暮色多部件 Boss 未完整验收；不改变暮色专服既有边界。

本仓库维护 Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25 的整合包系列。重点是 IC2 Refactored 和暮色森林的定制源码。新 session 从本文件开始，延续已经确认的玩法与验证流程；用户本轮明确要求优先于这里的默认约定。

## 开工时先确认

1. 阅读 [README](README.md)、[开发说明](docs/development.md)、[累计修改](docs/changes.md) 和 [已知问题](docs/known-issues.md)。涉及发布时再读 [发布流程](docs/releases.md) 与 `pack/mods.lock.json`。
2. 检查当前分支、`git status --short` 和近期相关提交，确认用户目标、已有未提交修改及本 session 的范围。已有修改不自动属于自己，不覆盖、不回滚、不顺手提交。
3. 实际源码在 `mods/ic2`、`mods/twilightforest`，独立迁移验证在 `validation/twilightforest`。它们是同一仓库中的普通目录，不是子模块。
4. 使用当前源码、锁定版本的 API、实际调用入口和产物核实问题。旧任务绝对路径只是历史定位记录，不能成为当前构建依赖。`tools/migration-archive` 是一次性迁移脚本档案，不再对当前源码重跑。
5. 仓库整理时的已验证基线是 IC2 local17、暮色森林 local5。之后的当前版本以各模组 `gradle.properties`、Git 历史及最新验证记录为准；`pack/mods.lock.json` 记录已交付包，可能落后于开发中的源码。

最新完整包为 `Minecraft26.3-Mods-Biome-local31.zip`，IC2 local31 用 34 个私有群系标签接通旧平台分类，恢复作物群系加成及食人花/蒸馏器/蒸汽/太阳能的既有群系判断。暮色可选分类按原注释列表只加到 IC2 私有标签，不改公共标签或其他模组生成；加成仍取最高非负值，原有负数不突然生效，不改水肥库存/土层/空气规则。662 全量、6 专项、12 JUnit、十三模组客户端、显式原生保存 flush 后 JVM 重启与数据包重载、干净安装和 HTTP 校验见 [local31 记录](docs/verification/biome-local31/README.md)，早期存档夹具失败与边界保留。纳米剑修复保留；其余十二个 JAR 与 NanoSaber-local30 字节相同，13 个复制、可选省略扩展则 12 个，八首唱片保留，独立物流仍另交。旧锁 `pack/history/mods-nanosaber-local30.lock.json`，LAN 首页仍 http://192.168.1.6:8778/。

此前完整包为 `Minecraft26.3-Mods-NanoSaber-local30.zip`，IC2 local30 修复纳米剑开机待机计时丢失，恢复快捷栏 64 EU/16 tick、背包 16 EU/64 tick；关闭不扣待机电，原攻击和容量保持。计时随物品保存，旧剑直接兼容。656 全量、11 专项、12 JUnit、十三模组客户端自然 tick／使用网络包与 JVM 保存重启，以及干净复制安装和完整 HTTP 下载校验见 [local30 交付](docs/verification/nanosaber-local30/README.md)。其余十二个 JAR 与 Music-local5 字节一致，13 个全复制、可选省略基建扩展则 12 个；八首唱片保留，独立物流仍单独交付。当前锁更新，旧锁为 `pack/history/mods-music-local5.lock.json`，LAN 首页仍为 http://192.168.1.6:8778/。

此前完整包为 `Minecraft26.3-Mods-Music-local5.zip`，在 Infrastructure-local1 的十二个原样 JAR 上加入独立唱片 local5，共 13 个，省略可选基建扩展则为 12 个。曲目共八首；swim、壱雫空二级各 2 票，春日影三级 4 票，其他五首一级 1 票。64 绿宝石换一门票，唱片商二级开放全部曲目。当前锁已更新，前一锁归档 `pack/history/mods-infrastructure-local1.lock.json`。十三模组实机购买/保存重启/三首播放、干净安装及完整 HTTP 下载校验见 [交付](docs/verification/music-pack-local5/README.md)。当前 LAN 地址已回到 http://192.168.1.6:8778/，新包置顶，复用既有服务；旧 10.32.3.188 地址不再作为当前入口。独立物流仍单独交付。

当前开发已将盾构机拆分为 **IC2 Infrastructure**，工程 `mods/infrastructure`，模组 ID `ic2_infrastructure`，IC2 当前 local31 + 扩展 local1，拆分首版为 IC2 local29。用户明确接受旧 `ic2:boring_*` 车辆、模块及车内物资不迁移，其他 IC2 注册、数据和普通已铺管壁必须保留。扩展为可选安装，但安装时客户端与服务端都依赖新版 IC2。所有后续基建载具在该扩展中开发，不再向 IC2 本体加入盾构机入口。美术源现为 `mods/infrastructure/art/tunnel-boring`，生成命令不变，冻结几何与像素不改。`./dev build/gametest/client infrastructure` 先构建 IC2；独立测试源集不进生产 JAR。玩法继续保留下文 local28 约束。见[说明](mods/infrastructure/README.md)与[拆分验证](docs/verification/infrastructure-local1/README.md)。

此前完整包 `Minecraft26.3-Mods-Infrastructure-local1.zip` 包含 IC2 local29、可选扩展 local1 和其他十个原样 JAR。复制 12 个 JAR，省略扩展则为 11 个。当前锁已更新，local28 锁原样归档；651 本体、71 扩展最终 JAR、12 JUnit、十二模组真实 UI／半程重启、旧存档与卸扩展验证，以及 LAN 完整 HTTP 下载校验见[拆分交付](docs/verification/infrastructure-local1/README.md)。当前 LAN 地址为 http://10.32.3.188:8778/，新完整包已置顶。旧 192.168.1.6 地址因本机换网已不可取回；未停止旧服务，在当前地址启动本任务服务。

2026-11-05 此前完整包为 `Minecraft26.3-Mods-Boring-local28.zip`，IC2 local28 增加三 Tab、独立扩容仓库和有人自动驾驶，其余十个 JAR 保持 local27 字节。完整 11 个 JAR 直接复制，旧版移出，无 CMD。721 全量、70 最终 JAR 专项、12 JUnit、实际十一模组 UI／输入／旧车升级／170 槽与半程保存重启，以及完整 HTTP 下载校验见[local28 验证交付](docs/verification/boring-storage-local28/README.md)。当前锁对应本包，旧锁为 `pack/history/mods-boring-local27.lock.json`；[LAN 首页](http://192.168.1.6:8778/)已置顶 local28。

此前完整包为 `Minecraft26.3-Mods-Boring-local27.zip`，IC2 local27 增加完整管壁建材、递增盾头耐久、碳板七格盾头、真实连续行走和三档速度／耗电／磨损。其余十个 JAR 保持 local26 字节，独立物流仍单独交付。直接复制全部 11 个 JAR，移出旧版，不用 CMD。当前锁对应本包，旧锁为 `pack/history/mods-recipebook-local26.lock.json`；验证与局域网 HTTP 交付见[local27 记录](docs/verification/boring-lining-local27/README.md)，[下载首页](http://192.168.1.6:8778/)完整包置顶。

此前配方书包为 `Minecraft26.3-Mods-RecipeBook-local26.zip`，IC2 local26／TeaCraft 1.4.19-local.3／打包 local3 补齐 151 个配方的原料发现条件；独立物流 local4 另补齐 8 个。历史[验证](docs/verification/recipe-discovery-local26/README.md)及[托管](docs/verification/recipe-discovery-local26-lan/README.md)保留。

普通公开配方同时维护原版配方书解锁进度。`python3 tools/recipe_discovery.py build/check` 管理缺失的原料发现资源，`./dev check` 已接入覆盖检查；保留已有规则，机器加工、隐藏与特殊动态配方按实际 RecipeType、`isSpecial` 和 display 入口判定，不因 JEI 可见就强行登记。暮色 `UncraftingRecipe` 继承了虚假的木棍 display，但类型为专用拆解配方，原版合成入口不能执行，不把它当作普通配方书遗漏。新配方类型须扩展审计并实际加载验证。此次只增加进度与版本元数据，Java 类和原配方文件字节不变。

此前完整包为 `Minecraft26.3-Mods-Boring-local25.zip`，IC2 local25 盾构机首版；其他十个 JAR 保持 Packaging-local2 包字节。旧清单在 `pack/history/mods-boring-local25.lock.json`，见[盾构机验证交付](docs/verification/tunnel-boring-local25/README.md)。

2026-11-04 的完整包为 `Minecraft26.3-Mods-Packaging-local2.zip`，按用户要求直接复制全部 JAR 到 `mods`，不使用 CMD。打包模组 local2 增加无电打包／拆包台、漏斗自动化和 Claude Opus 5.5 重做的像素材质／简化 UI，共十一个模组，其他十个 JAR 保持 local1 包字节。`pack/history/mods-packaging-local2.lock.json` 对应此包，见[local2 验证交付](docs/verification/packaging-local2/README.md)。旧复制包清单归档 `pack/history/mods-packaging-local1.lock.json`，旧脚本版清单在 `pack/history/mods-packaging-local1-installer.lock.json`。local24 十模组清单归档 `pack/history/mods-full-local24.lock.json`，旧 ZIP 不变。local24 包含 IC2 local24 / TeaCraft 1.4.19-local.2 / 暮色 local6，以及其余七个固定版本模组；无线修复和完整包验证见 [local24 记录](docs/verification/wireless-local24/README.md)。

此前完整十模组包为 local23-r2，统一纳入 IC2 local23 / TeaCraft 1.4.19-local.1 / 暮色 local6 / Iris 1.11.7 / Sodium 0.9.3-beta.1，此包清单已归档至 `pack/history/mods-full-local23-r2.lock.json`。r2 增加 Windows 双击统一安装入口，安装十个模组并从官方取得、适配和启用矿石高亮光影，不再仅随包附一个需另跑的工具。见 [r2 交付与干净安装验证](docs/verification/pack-local23-glow/README.md)，组合玩法见 [r1 记录](docs/verification/pack-local23/README.md)。原 r1 及其他历史清单保留于 `pack/history`。PowerShell 安装逻辑和干净实例夜景已在 macOS 实测，Windows 原生界面与显卡、完整 Boss 流程仍未实测。

## 已完成的定制与修复

这些是需要保留的累计工作，不要因为上游默认行为不同就删除。完整文件差异可用 `git diff upstream-baselines -- mods/ic2` 或对应暮色目录查看。`upstream-baselines` 保存的是上游源码快照，未导入完整上游提交图，也没有虚构早期逐版本提交。

### IC2

| 阶段 | 已落地的工作与维护重点 |
| --- | --- |
| 26.3 迁移及 local1 至 local6 | Java/NeoForge API、注册、现代物品组件与 NBT、资源/配方、界面和原生挂钩迁移；树脂橡胶互通及本地化等累计修复。 |
| local7 | 辐射伤害及同类效果、方块、实体原生入口审计与修复。重点防范旧方法保留却不再被原版调用。 |
| local8 | 铱碎片相对旧方案概率翻倍、每次数量翻倍，补充古城等高版本原版战利品入口。当前各表具体数值以资源为准。 |
| local9 | 修复蒸汽机通过手持流体容器注水的路径。 |
| local10 | 暮色森林不同档次箱子及相关 Boss/奖励入口支持铱碎片，包含可选联动和奖励缓冲路径。 |
| local11 | 木质储物箱破坏、携带、放置后保留内容；苍白橡树树苗支持 IC2 作物架。 |
| local12 | 木炭允许 1:1 打成煤粉。这是用户确认的平衡性选择。 |
| local13 | 修复蒸馏水等 IC2 流体的移动、漂浮、跳跃及气体行为，不能把所有流体一律当作水。 |
| local14 | 砂岩提取 9 个硝石粉；硝石粉、煤粉、硫磺粉各 1 合成 3 火药；扩展蛤蛤粉原料及暮色硫磺互通。 |
| local15 | 修复作物架下耕地被踩坏及相关碰撞穿地问题。 |
| local16 | 区块加载器界面坐标、区块选择、票据生命周期和保存等修复。 |
| local17 | 分拣器目标跨槽容量、默认出口过滤、现代组件匹配、规则/物品/能量保存通知，以及稀疏规则重载。 |
| local18 | 补齐杨树、红树、两种杜鹃、竹子、浆果、下界菌及花卉等 19 种原版作物；原版花卉产植物本体。 |
| local21 | 深板岩圆石、凝灰岩、玄武岩、平滑玄武岩、黑石、花岗岩、闪长岩、安山岩各 1 打成 1 石粉；紫水晶碎片／块各 1 打成 1／4 二氧化硅粉。 |
| local24 | 配对失败清除选择与空气取消；中继可本地 EU 输出；所有模式可选自身区块常载，默认关闭、不耗电、断电保持。 |

配方细节已确认：发酵蛛眼打粉得 4 蛤蛤粉，河豚得 2，4 腐肉得 1；保留其他已有配方。配方、标签及数量以 `mods/ic2/src/main/resources/data` 的当前实现为最终核对对象，不用聊天记忆覆盖源码。

local21 废石与紫水晶配方是用户确认的扩展：完整深板岩保留先打成深板岩圆石的路径，原石和砂岩仍产沙子；紫水晶块打粉改为二氧化硅粉，替换旧的碎片产物，不能并存两条相同输入的打粉配方。紫水晶碎片压成块仍消耗 4 个，直接打粉与压块后打粉产量一致。允许通过打粉机取得二氧化硅粉，原黏土粉热离心配方保留。方解石暂不扩展，不自动将砖、台阶、楼梯等加工建材或所有石头标签纳入。验证见 [local21 记录](docs/verification/mineral-maceration-local21/README.md)。

已确认的玩法边界：

- IC2 local37 起，电动分拣机的 D 选择主动输入面。输入面与五个输出面分别按样品白名单工作，空行禁用传输；输出达到样品数量才开始逐件发货，每面每刻最多 1 件，每件耗 20 EU。修改时复核六行槽位索引、堵塞期间的在途批次、旧存档重进和两端同更。
- 分拣匹配要区分名称、药水、耐久等现代组件，同时保留 IC2 对旧 `CUSTOM_DATA` 里充电量等动态键的既有豁免。模拟传输不能改库存或扣电。
- 鞘翅与背包合并尚未实现；现有附加配方明确禁止鞘翅，只接受电力喷气背包、连接部件和允许的胸甲。普通喷气背包实际使用沼气。
- 询问、讨论或审计不等于已经实现新玩法。橡胶树产出慢等讨论不能自动记成已证实并修复的 bug；查对应证据后再作判断。
- 作物扩展当前只覆盖本轮确认的原版植物，不包含橡胶树、暮色树苗或茶工艺茶树。原版花卉收获花本体，IC2 自有特殊染料作物保留原产物；新菌类仅绯红菌和诡异菌，基础每批 1 菌柄，独立 25% 返菌体、10% 出菌光体。新作物必须补齐 `maintains_farmland` 与采掘工具标签，并用原版植物清单检查漏登。装饰灌木、层孔菇及特殊水生/附着植物没有随本次开放。

IC2 的版本资料在 [docs/history/ic2](docs/history/ic2)，总索引见 [docs/changes.md](docs/changes.md)。

无线输电在 IC2 local19 接入，原始讨论保留于 [草案](docs/design/wireless-power.md)，当前行为以 [实现说明](docs/design/wireless-power-implementation.md) 和源码为准。用户已确认 art-v12 四款美术定稿、授权完整开发，并明确先采用草案数值试玩：铜／金／复合／兰波顿距离 128／512／2048／8192 格，发送 32／128／512／2048 EU/t，损耗 20%／15%／10%／5%，电压等级 1–4。距离、吞吐和损耗在 `balance.wirelessPower` 配置，调整后重启。

local20 增加单台中继，通用机座在 TX/RX/RELAY 三态间切换；中继最多一个上游、一个下游，纯无线转发，不接本地 EU 电网。集中向多个区域供电仍用多台发送线圈，不做单台分流、余电均衡或支路配额。频率变送器先点上游再点下游，成功后清除选择；占用端口须先解除，重复同一连接幂等，上下游可独立解绑。配对限同维度、同级，拒绝自连和闭环。设计见 [中继方案](docs/design/wireless-power-distribution.md)。

2026-11-03 配对核查确认三台链需 A → R → R → B 四次点击。local23 的工具保留不可用源选择问题已在 local24 修复，失败自动清除选择，空气右击和潜行右击均可取消，不改已有链接。未加载、已不存在和已替换分别提示。历史 [核查](docs/verification/wireless-pairing-audit/README.md) 保留，当前测试已更新为恢复断言。

local24 按用户新授权开放中继本地输出，不接受本地输入。接有本地电网时在原缓存中预留一个完整电压包，避免冷启动时被无线下游持续抢空；本地电网先结算，余量再转发。没有本地连接时不预留，断线后释放，不新增缓存、不复制 EU。无线收发额度、损耗与电压等级保持原值，不承诺两出口公平分配。所接机器仍需匹配电压。

local24 全部底座模式增加默认关闭的自身区块常载。只请求本机区块的模拟票据，复用共享计数和持久恢复；不耗 EU，与电量、内核、红石及输电启停独立，断电保持，关闭常载开关或拆除才释放本机请求。旧 NBT、拆除重放默认关闭。正常 JVM 保存重启、远处持续运行和来电恢复已验证。底层周边依赖不等于额外可选工厂覆盖，不加载连线沿途；跨区块电源和负载仍需单独覆盖。独立加载器的原供电规则保留。651 项原生回归、47 项无线专项、12 项 JUnit 和完整十模组客户端证据见 [local24 验证](docs/verification/wireless-local24/README.md)。用户不愿提供现场诊断参数时，优先自行构造对照，不把未加载提示直接等同于现场区块卸载。

机座缓存固定 8192 EU，换核保留缓存，带电禁止切换模式；关闭后两次确认可丢弃余电。中继新收入只能下一 tick 转发，快照空余容量不包含同 tick 新腾出的空间。收、发功率分别限额，每跳扣一次发送损耗；末端按完整电压包输出。服务端在本地电网结算后统一处理，双方变化都通知保存。索引只保存连接和撤销信息，不保存电量、不加载区块；未加载祖先参与防环，旧 NBT 不能复活已解除链接。local19 一对一数据自动迁移，拆除重放保持电量但生成新身份，旧双设备中继站继续有效。

无线节点必须处于运行区块，不自动发加载票据。查询 `shouldTickBlocksAt` 传 `ChunkPos.pack(pos)`，不能传方块位置 `asLong()`。local20 当时按用户要求不自动加载，使用独立供电的 IC2 加载器；local24 已按新授权提供上述默认关闭的自身区块常载，中继也可给本地加载器输出。只有放置者可配置，同时检查原版权限。升级合成拒绝带电水晶。普通保存重启已验证，仍不承诺跨区块和连接索引的崩溃原子写盘。local20 的 615 项原生回归、30 项无线专项、8 项 JUnit 及真实三跳线路、保存重启证据见 [验证记录](docs/verification/wireless-relay-local20/README.md)，不能沿用历史数字代替后续测试。


无线输电美术源在 `mods/ic2/art/wireless-power`，生产资源在 `mods/ic2/src/main/resources/assets/ic2`；1 种功能方块与 4 种内核物品，不把评审的 21 套展示物品全注册为机器。风格见 [美术规范](docs/design/wireless-power-art/style-guide.md)：厚紧凑机座、纤细黑轴、三层嵌套绕组、45° 转角、内高外低 22.5° 上表面、可见黑轴间隔、少量粗像素色块和窄高光。铜款与空机座字节冻结，扩展款不反向改铜款。`python3 tools/wireless_power_assets.py build/check` 管理美术源，后续变动应检查生产资源是否同步。美术迭代仍优先 Dev Server，自查明显偏差后再交付；功能验收使用实际游戏。local19 的本次检查范围见 [验证记录](docs/verification/wireless-power-local19/README.md)。

local22 按用户确认增加无线连接光束：铜橙、金黄、复合红、兰波顿蓝。每条边传输后保持 40 tick，再用 10 tick 平滑降为待机暗线；机座灯和 GUI 的“供电中”保持 40 tick，上下游独立计时。满缓存间歇补电不应使显示逐 tick 闪烁。原始状态和瞬时流量仍可诊断，活动计时仅用于显示、不得影响 EU 结算或写入 NBT；停机、断链、离线等清除对应活动。客户端绘制相机 128 格内的线段，不依赖两端同时在客户端加载，不加载沿途区块。光束纹理由 `python3 tools/wireless_beam_assets.py build/check` 管理，不改 art-v12 冻结模型。12 项 JUnit、634 项原生回归及当前光影客户端、GUI、保存重启记录见 [local22 验证](docs/verification/wireless-beams-local22/README.md)，历史整合包清单仍为 local21。

local23 修复压力容器及访问／流体／红石三个接口漏雨，限定补入 `minecraft:blocks_motion_in_heightmap`。旧区块保存的高度图不会因补标签自动重算，因此服务端加载含这四种方块的区块时，按区段调色板筛选，定向抬高被遗漏的雨雪高度并通知保存；不改方块或方块实体，不降低已有高度，不加载邻块。不能只测试新放置屋顶就宣称旧存档已修复。638 项原生回归、12 项 JUnit 和当前 Complementary 光影下旧世界升级、保存重启证据见 [local23 验证](docs/verification/reactor-rain-local23/README.md)。不扩展到其他方块或所有高度图，历史整合包清单仍为 local21。

IC2 矿石光影于 2026-11-03 确认采用简单登记方案：Complementary Reimagined r5.9.3 的模组矿石列表加入普通／深板岩铅、锡、铀六个 ID，IntegratedPBR+、发光开启、强度 1.00。不增加真实光照，不制作额外发光贴图；后续未经确认不扩大到其他物品。夜景证据及本地安装小更新见 `docs/verification/ic2-ore-glow-preview`、`docs/verification/ic2-ore-glow-release`。

### 暮色森林

| 阶段 | 已落地的工作与维护重点 |
| --- | --- |
| 26.3 迁移及 local1 至 local3 | 世界生成、注册、资源 Codec、渲染、网络、ASM 目标、装备效果等累计迁移。 |
| local4 | 补足结构地形密度贡献；恢复黑暗森林冠层/冰川覆盖挂钩；修正皇帝布帛可见度签名及无拘无束黏液反弹挂钩。 |
| local6 | 兼容 Iris 对 `prepareModel` 的包装：ASM 沿普通调用和 invokedynamic 方法句柄查找唯一原始渲染体，保留动画后隐藏头部、渲染后恢复。已验证 Iris 1.11.7 / Sodium 0.9.3-beta.1 的 macOS 主世界和暮色光影，详见 `docs/verification/iris-compat-local6`。Sodium 0.9.2 与当前 NeoForge 有签名冲突。 |
| local5 | 补齐 OIT 透明管线、红线材质、保护屏障/天气渲染；修复空心树、沼泽空心树、倒木、营地的原生结构定位路径。 |

修改时保留这些约束：结构密度贡献不能重复叠加，地表估计仍使用预期基础地形；覆盖层写入不能越过允许的区块边界；ASM 要检查精确签名、唯一注入点、调用顺序和堆栈；透明管线要分别验证改进透明渲染开启和关闭的路径。

已知问题没有因仓库整理而消失：local5 独立专服仍有 `RegistrationEvents.setupPackets` 引用客户端类的问题；`SpawnerProcessor` 的属性列表、SpawnData 和 scale 分支仍有条件风险。不要把 IC2 单模组专服测试通过写成完整整合包专服可用。详见 [已知问题](docs/known-issues.md) 和 [local5 记录](docs/history/twilightforest/local5)。

### 其他整合内容

打包模组 `mods/packaging` 已实现 local2，见[使用](mods/packaging/README.md)、[自动化方案](docs/design/packaging/automation.md)、[验证](docs/verification/packaging-local2/README.md)。木箱 8 组、普通箱子 + 4 铁粒；铁箱 16 组、空木箱 + 8 铁锭，沿用已接受的试玩值。只装同 ID、完整组件相同的可堆叠物品，拆包消耗整个外壳，不补装、不直接部分取物、不升级封箱。空壳 64 堆叠，封箱 1；放置货箱与正常拆除保留内容，货箱本身无 ticking 或库存能力。大标签 12×12，图标使用展示框 FIXED 与 0.5 缩放、正面外侧取光、32 格外停止绘制。生产资源由 `python3 tools/packaging_assets.py build/check` 调用 `tools/packaging_art_v2.py` 管理，当前 art-v3 由用户指定 Claude Opus 5.5 实际子代理设计，主任务集成验证；历史概念图不能反向覆盖生产资源。

local2 增加无电打包台／拆包台。打包顶部物资、四侧空壳、底部封箱；按壳满 8／16 组自动封装，手动“立即封箱”处理尾料，“取回”只在背包能装下全部未封物资时执行。拆包上面／四侧进封箱、下面出散装物品；一次消耗一壳并将全量转为散装缓冲，上一箱完全排空前不拆下一箱，出口堵塞等待。16 组内部缓冲与普通输入／空壳／输出槽分别保存，事务模拟回滚不能扣货或壳。工作站拆除掉出剩余内容，不带内容搬运、不常载、不主动抽邻箱。比较器读取散装缓冲，打包按壳容量、无壳／拆包按 16 组；不含已封成品。工作站不另加红石运行模式，可锁住漏斗控制。菜单末尾槽 39 是不可取的单件样本，不能暴露超大堆叠。默认玩家背包不变；手持界面已简化为选物品后封最大数量，无数字输入控件。

打包模组独立运行不依赖 IC2；拒绝将便携容器打包，也禁止封箱进入原版潜影盒、收纳袋。可选 IC2 Mixin 仅拦截其储物箱 `InvSlot.accepts` 中的封箱，原有容量、配方、普通物品与带内容搬运保留；不能据此宣称所有第三方容器已适配。构建 `./dev build packaging`，原生回归 `./dev gametest packaging`（`packaging:*`）；`src/gameTest` 不进入生产 JAR。local2 最终 JAR 56 项原生用例、十一模组客户端实际菜单／漏斗与保存重启见验证。最终 JAR 回归只复制当前版本，不能把 build/libs 或 test-libs 中旧版一起混入；测试注册版本号相同时可能选到旧测试 JAR，必须检查 XML 命名空间和用例数。Windows 原生、新材质启用光影、专属拆箱粒子音效、多人长期负载和跨区块崩溃原子性未验收。

盾构机已按用户确认 model-v3 实装至 IC2 local25，用户同意可调整试玩值。见[实现说明](docs/design/tunnel-boring-implementation.md)、[验证](docs/verification/tunnel-boring-local25/README.md)。车身固定 3×2.5625 格，盾头真实宽高 3／4／5 格，4 格整车横向半格偏移对齐世界网格；不可恢复旧矮盾头或整车放大。美术源在 `mods/ic2/art/tunnel-boring`，运行资源由 `python3 tools/tunnel_boring_runtime_assets.py build/check` 导出；保持模块顶侧面辨识和后位互斥。模型改动仍需独立严格视觉复审，不用“可辨认”替代还原度。

玩家右击驾驶，持续 W／S 前进倒车，F8 停车装配（B 与 Xaero 冲突），潜行右击装配、潜行左击拆回。只允许所有者，输入租约到期／失焦／界面／下车停机，不保存驾驶指令、不常载、不寻路。每步整体预检资源、掉落容量、保护事件与施工空间，掉落求值后再复核完整库存／世界／实体，防回调覆盖；不能删去后一次复核。失败的时运缓存保存，不因倒车或转向重抽；拆回保留缓冲／燃料余时。

默认缺口补壁，另有关闭／完整衬砌；水域入口需已有封闭干燥起步段和未打开的前壁，先封外圈与前盖再挖。前盖为付费普通方块，停机和拆机仍保留。材料槽从货仓同组件建材续料。后位发电／扩展货仓二选一，扩展槽未空不可拔掉。684 全量原生、33 最终 JAR 专项、12 JUnit 与十一模组客户端连续五格水域／JVM 重启已验；发电盒实机组合、Windows、启用光影及多人长期负载未验。旧策划保留历史，不覆盖当前行为。

local27 按用户新要求扩展盾构机，当前行为覆盖上面的 local25 首版限制。管壁去掉十方块白名单与旧 `boring_lining` 标签，按真实位置检查完整碰撞、无流体、非下落、无方块实体且可存活；材料不足和不适用分别提示。四款 3／4／5／7 头的耐久为 8192／32768／131072／524288，7×7 用周围8碳板加中心5×5头合成。按主开挖面实际固体计磨损，纯流体、空气、外围换壁和倒车不磨头。用户明确选择耗尽像工具一样损坏消失；最后一次施工结果与掉落保留，车在原格停机换新头，不新增损坏头或维修玩法。

local27 为先原子施工、后真实逐 tick 匀速移动，不可退回每格瞬移或纯渲染假滑动。常速／快速／高速倍率1／2／4，每步EU同倍率，每块磨损1／1.5／2并每步向上取整；数值在 `balance.boringMachine.normal/fast/turbo`。小数位置、相邻目标、行走进度／时长和该步档位均保存，驾驶命令不保存，重载原地停机，不重复施工或扣费。途中可反向退回起点，真正反转只另付一次该步档位移动费；换档影响下一步。途中禁止换头／转向，完成当前格或倒回原位后操作。空头保留安装口的奇偶对齐，重新安装才变更规格。头坏则停在施工前原格，不进入行走。新障碍只让车停下，不自动开采；每小步仍检查加载、碰撞与承重，禁止新增常载或自动驾驶。

local28 按用户新授权覆盖此前“禁止自动驾驶”和共享小货仓的限制。入口保留，三 Tab 为整车装配／核心货仓／管壁材料，每页 27 槽；服务器限制隐藏页访问、样本不可获得，Shift 只入当前页。基础货仓 54、扩展总 108；普通／扩容管壁仓独立 27／54，新增扩容模块用 6 钢板、2 箱子加普通模块。库存仍归车辆；移除／降级须清空将失去的空间。槽 0 至 35 保留，货仓 9 至 116，管壁槽为 7 和 117 至 169；整数槽号保存，旧同组件建材一次迁入独立仓，溢出留原货仓。材料样本独立保存，耗尽记忆；施工只扣独立仓，回收同组件建材优先回补。样本不是实物，拆车不得掉样本。

自动驾驶仅所有者在座直行，装配勾选后登车或 F7 开关，S 取消并倒车，F8 停车装配。中性心跳维持自动，显式停止包与中性包区分；失焦、界面、下车、死亡、断线、租约过期及所有施工／行走失败均关闭，补料／清仓／回焦不得自行重启。自动与待启动勾选不保存，仍不常载、不寻路。保持 local27 已付费连续行走和完整事务复核。潜影盒自动打包仅未来计划，没有实现。721 全量、70 最终 JAR、12 JUnit 和十一模组旧版升级／实际 UI／F7／F8／失焦／170 槽与 11/40 半程 JVM 重启见[local28 验证](docs/verification/boring-storage-local28/README.md)。

七格头只扩大盾头，不放大车身。原618立方体、UV、UUID与全部旧不透明像素保留；图集扩为512×1024，新68立方体七格头经独立严格视觉复审通过。生产物品UV须分别按图集宽／高归一化，不可继续两个轴都除512。704全量、53最终JAR专项、12JUnit与完整十一模组半程JVM重启见[local27验证](docs/verification/boring-lining-local27/README.md)，不能沿用local25数字。旧无线链测试的负载贴着中继导致本地输出绕路，本轮仅修测试布局，未改无线生产逻辑；另一次共享票据断言失败与后续通过都保留，不能只记绿结果。

独立物流模组在 `mods/logistics`，用户已授权从美术阶段推进功能。当前 local3 已有 NeoForge 工程、三档传送带／分拣器、事务式库存搬运、精确组件过滤、红石暂停、持久化、配置扳手、两点连续铺设及客户端路径预览。名称使用低速／中速／高速和 `low`、`medium`、`high` ID，不绑定材料；速度和配方仍为试玩默认。使用见 [物流说明](mods/logistics/README.md)，本次验收边界见 [local1 记录](docs/verification/logistics-local1/README.md)。构建用 `./dev build logistics`，原生测试用 `./dev gametest logistics` 并检查 `logistics:*` 报告，不能只运行原版 always_pass。没有改动已交付八模组清单。 local2 修复快速 Shift＋滚轮读取上一 tick 蹲下状态、误切快捷栏的问题，客户端改读即时 keyShift 映射，按原版累计滚轮轴选择方向；服务端回显相对准星目标的高度偏移。实际输入证据见 [local2 记录](docs/verification/logistics-input-local2/README.md)。

物流设计约束继续保留：主干直行优先，侧带只在入口原有空位允许时接入，满载侧带等待是预期；不改成公平轮流汇入。不提供同层独立交叉。每格是一个功能方块，可悬空，不需支脚或桥墩。升降模型位于较低格，放置必须检查上方净空，转角不可接斜坡侧面。运输统一轮次结算，仅处理本轮实际 ticking 的方块实体，不加载目标区块；分拣器通过 NeoForge 事务能力访问选定的面，不依赖 IC2 内部槽位。这不改变 IC2 原有分拣机的主动／被动语义。

物流美术源由 `python3 tools/logistics_assets.py build/check` 管理，art-v3 沿用 art-v2 配色和连续坡道，local1 增加双侧汇入口及活动臂渲染入口。local3 修复带体与边框共面闪烁：生成器裁掉隐藏面、拆分局部重叠面并保持 UV，不能重新输出相互覆盖的完整立方体面；`check` 对 48 个带子模型检查共面重叠，`python3 tools/test_logistics_geometry.py` 验证表面和 UV。证据见 [local3 模型验收](docs/verification/logistics-side-local3/README.md)。网页仍为美术展示，不能代替真实客户端验收。首版铺设固定先 X 后 Z、每次最多 64 格；Shift＋滚轮调高度，生存扣对应等级材料，障碍／缺料／放置事件取消时不留下残片或扣材料。分拣器每次只搬一个物品，端点距机座最多 2 格；过滤比对物品组件。未承诺全部模组专用容器、跨区块崩溃原子性或大规模性能。

已交付八模组包还包含 TeaCraft 1.4.19、JEI、Xaero 小地图和世界地图、Inventory Profiles Next 与 libIPN。TeaCraft 现已单独引入 `mods/teacraft` 维护，其他这些第三方模组仍只锁定版本、来源和哈希。不要在修复 IC2 或暮色时顺带升级或替换其他模组。保留各模组许可、署名和暮色资源许可，不能套一个根许可证覆盖所有内容。

TeaCraft `1.4.19-local.1` 修复非剪刀 `useItemOn` 错误返回 `PASS`、导致成熟茶树空手采叶无法进入 `useWithoutItem` 的缺陷，改为 `TRY_WITH_EMPTY_HAND`。剪刀分枝与未成熟拒绝保持原逻辑，采叶数量、产地和成熟计时不变。来源及原自定义非商业许可保留在 `mods/teacraft`，构建与测试使用 `./dev build teacraft`、`./dev gametest teacraft`；独立 `src/gameTest` 不进入生产 JAR。后续测试须经过游戏交互分发，直接调用采叶方法不能覆盖该缺陷。历史复现见 [交互记录](docs/verification/teacraft-interaction-audit/README.md)。最新完整包和当前锁定清单已纳入 local1，并与 IC2 local23 一起验证采叶、剪刀分枝和保存重启；旧包保持历史原样。

TeaCraft 窑炉假烧／远离返回重置已在 `1.4.19-local.2` 修复：`tryStartBurning` 只允许服务端执行，界面计时、火焰与空闲状态服从菜单权威值，包括 0；接通既有按钮 100，已有煤／上一炉余煤时放齐坯料后点击“开始烧制”，后加煤仍自动点火。不能在第一件 `addBlank` 就点火锁住其余五件。六件每批 8 煤、24000 tick，`24:00` 是游戏时、分，保持原存档格式。27 项源码及最终 JAR 原生用例、十模组客户端两批各六件、远离返回和两次 JVM 重启见 [local2 验证](docs/verification/teacraft-kiln-local2/README.md)。Shift 槽位与满成品格三个 `observation` 仍是独立错误行为见证，尚未修复。上游 [issue #3](https://github.com/heiheids/tea-craft/issues/3)／[PR #4](https://github.com/heiheids/tea-craft/pull/4) 已提交，分支 `codex/fix-kiln-batch-ignition`，五文件且与采叶 PR 独立；状态需以后重新回读。用户不确定操作顺序不妨碍自行代码审查和构造复现，不能凭正常顺序对照未复现便停止调查。历史证据保留于 [补充审查](docs/verification/teacraft-kiln-review/README.md)。TeaCraft 单独验收曾提供 IC2 local23 的完整本地快照；之后的统一 local24 包已纳入同一已验收 TeaCraft local2 JAR，当前锁定清单和 LAN 首页以 local24 交付记录为准。

用户计划持续向 TeaCraft 上游提交多个 PR。独立上游仓库在同级 `../tea-craft`，它与本仓库 `mods/teacraft` 分别维护；逐问题使用 `../tea-craft-prs/<问题>` 工作树。流程、issue／PR 正文和首个最小补丁见 [上游贡献说明](docs/upstream/teacraft/README.md)。每个独立修复从作者最新 `main` 出发，不能把整合包首次导入提交或本地构建配置整批提交给作者。2026-11-03 已获用户授权建立 `ObservedObserver/tea-craft` fork，发布采叶 [issue #1](https://github.com/heiheids/tea-craft/issues/1) 与 [PR #2](https://github.com/heiheids/tea-craft/pull/2)。独立仓库 `origin` 指向用户 fork，`upstream` 指向作者；PR 修复分支为 `codex/fix-mature-bush-harvest`，发布时 open、非草稿、仅改一文件，尚未合并。后续工作前仍需回读最新状态。

## 每次开发的流程

1. **确定范围和预期。** 先分清原有机制、用户定制、迁移遗漏和新功能。核对源码与用户实际使用 JAR/整合包的版本和 SHA-256，避免审查了一个版本却测试另一个。已授权的修复继续完成，新增概率、配方或能力不要自行扩大范围。
2. **建立可复现证据。** 找到真实原版/NeoForge 入口、注册、客户端/服务端分支及保存路径。构造最小场景和正常行为对照。方法单测能证明方法问题，不能单凭它宣称自然生成或实际玩家操作必定触发。
3. **修复并补回归。** 优先在真实调用链上修小范围根因。测试断言物品、能量、流体、坐标和持久化等外部结果；不要只断言实现调用了某个方法。能安全运行旧版见证时，确认同一回归在旧版失败、修复版通过。期望值使用独立快照，尤其不要让输入与期望共用可变 `ItemStack`。
4. **构建和分层测试。** 先针对性检查，再按下面的验收表扩展。使用 `./dev` 和完整源码构建作为正常维护流程。此前增量覆盖 JAR 是历史空间受限时的交付方式，不能长期依赖旧 JAR 掩盖源码不完整或遗留桥接类。
5. **实际游戏验收。** 涉及界面、网络、输入、渲染或整合联动时，在隔离客户端核对实际入口。涉及库存、能量、规则或区块票据时，实际保存、关闭并重启，检查重载结果。修改生成逻辑使用隔离新区域/新世界，不动玩家旧世界来制造通过结果。
6. **复核产物和结论。** 确认测试实际加载的类、资源及 JAR 与准备交付的产物一致。复杂改动检查同类入口和共有处理器的影响。用户要求独立审查时落实；历史使用过的模型不构成每次必须调用特定模型的要求，也不默认启动子 agent。
7. **记录、提交与交付。** 写清根因、最终改动、真实执行的命令/结果、产物哈希、尚未验证项和存档影响。新的已确认定制/修复追加到 `docs/changes.md`，影响后续维护的行为约束和流程经验同步本文件，未解决问题更新 `docs/known-issues.md`。提交本 session 的改动。按用户已授权范围打包或托管；远端推送、公网发布不自动包含在本地维护中。
8. **回收临时资源。** 验收或发布收尾时执行下文的清理约定，在交接中列出尚需保留的临时资源和清理时机。

文档和低影响整理只做相应静态检查，不为了走流程重复下载数 GB 依赖或重跑全套游戏。代码改动则选择足以验证风险的层次，不能用历史通过记录代替本次测试。

## 命令与验收选择

先设置 JDK 25 的 `JAVA_HOME`。统一命令和输出位置见 [docs/development.md](docs/development.md)。

```sh
./dev check
./dev build ic2
./dev test ic2
./dev gametest ic2 -- '-Pic2TestFilter=ic2:itemroutinggametests.*'
./dev gametest ic2
./dev build twilightforest
./dev test twilightforest
./dev test validation
```

| 改动范围 | 需要重点验证 |
| --- | --- |
| 文档、说明、维护规则 | 链接、命令与当前工具一致，`git diff --check`；不冒充执行了游戏测试。 |
| 配方、标签、战利品 | `./dev check`；实际加载/Codec 或对应游戏回归；核对概率、数量、原配方及未覆盖入口。 |
| IC2 机器、共有处理器、效果/原生挂钩 | 完整构建、针对性 GameTests、相关 JUnit；共有逻辑或跨类改动再跑完整 IC2 GameTests，检查缺电、塞满、部分容量、模拟/回滚及无丢失/复制。 |
| 库存、能量、配置、区块加载 | 增加实际保存、关闭、重启；跨区块目标及无玩家在线等相关边界。检查源和目标，不只检查目标变了。 |
| 暮色生成、Codec、ASM、数据生成 | 暮色完整构建和 JUnit、独立验证；审核数据生成结果，必要时实际生成新区域、执行原生定位或验证变换后的目标类。 |
| 界面、客户端、网络、渲染 | 实际容器输入/鼠标/生产网络事件和界面渲染；按范围验证完整整合环境、重载、OIT 开关和方向对应。 |

两条必须保留的测试入口约束：

- IC2 使用 **`ic2:*`** 等带命名空间的选择器。无命名空间的 `*` 曾只执行 `minecraft:always_pass`。检查新 XML 中的 IC2 用例与失败数，不能只看 Gradle 返回成功。统一入口已有报告保护，不绕过它误报通过。
- `./dev test validation` 会先构建暮色 ASM 并实际执行 `runClientData`。独立测试依赖新生成的 `build/generated-port-resources`，不能依靠旧工作区残留文件，也不能把测试输入和期望都替换成同一份随包资源。

修改数据生成源码后，审核输出再同步必要变更到已提交的 `src/generated/resources`。不要只提交生成器，也不要整目录盲目覆盖资源。暮色交付取 `universal` JAR，保留 ASM 嵌入及所需依赖。

整理基线曾实际通过 IC2 8 项 JUnit、577 项原生 GameTests、暮色 85 项 JUnit、独立验证 69 项。记录在 [docs/verification/consolidation.json](docs/verification/consolidation.json)。这些数字只是带日期的基线，不是后续任务固定应有数量，更不是新 session 已经跑过测试的证明。

## 多 session 协作与交接

- 并行修改优先使用各自已分配的 Git 工作树和分支，避免在同一 checkout 同时改同一文件或运行同一工程的 Gradle 任务。共享 Gradle 缓存可复用，但缓存清理必须先确认没有其他任务使用。
- 开工记录基线提交、负责范围和正在修改的文件。较长任务或跨 session 工作使用独立的 `docs/sessions/<日期>-<任务>.md`，从 [交接模板](docs/session-template.md) 开始；不要让每个 agent 都改同一个全局状态文件。
- `gradle.properties`、共有处理器、注册入口、`pack/mods.lock.json`、`AGENTS.md` 等重叠文件先协调归属。遇到他人改动时先读差异，继续不冲突的工作；不使用 reset、clean、stash 或覆盖文件来消除别人的修改。
- 不替其他 session 提交文件，使用明确路径暂存自己的改动。合并或接入别人的提交后，根据实际组合重新检查受影响路径，不能把各分支分别通过当成合并后通过。
- 同一批发布由一个 session 协调版本号、最终构建、哈希和清单。记录测试所用基线，防止测试后又混入其他修改。交接时给出当前 HEAD、未提交差异、已完成/待做项、真实证据位置及自己的进程/临时目录。
- 只停止自己创建且身份已核实的进程；不操作其他 session 的客户端、世界、下载服务或测试进程。

## 发布、磁盘和证据

- **用户交付偏好：永远优先交付完整整合包。** 每次交付先汇总当前已集成模组中已完成并验收的更新，统一打成一个可整体安装的包；不能默认只给本轮修改模组的替换 JAR，漏掉其他已完成更新。单独 JAR 仅作附加选项或用户明确要求时提供。不自动加入尚未纳入整合包的独立试玩模组。局域网首页将最新完整包置顶，用户只输入 IP 和端口即可点击下载，不要求手输长文件名。
- 用户实际游玩平台为 **Windows**，2026-11-04 明确反馈旧 CMD 在 Windows 无法执行，并确认标准流程为把全部 JAR 复制到实例 `mods` 文件夹。后续默认提供可直接复制的完整 JAR 包，不要求运行 CMD、PowerShell 或安装器；同模组旧版需移出，避免重复加载。光影是独立可选项，不成为模组安装前置，不为了光影重新强制脚本。此要求取代此前统一脚本安装的默认流程。验收核对最终解压和复制结果；仅重打包同一批已验收 JAR 时核对字节与依赖即可，不冒充重新运行游戏。不得将用户已报告的 Windows 失败继续仅写成“未实测”。
- 后续发布提高对应模组版本号，历史 `pack/mods.lock.json` 哈希在新交付验证完成前保持原样。重编译哈希可能变化，不能据此直接判定逻辑变化，也不能未经核对就覆盖历史交付记录。
- 打包时一个模组只保留一个版本，保留其他模组和许可；不混入测试探针、依赖缓存或玩家存档。按 [发布流程](docs/releases.md) 核对 ZIP 与各 JAR。局域网下载若在授权范围内，还要实际下载并核对完整字节数及 SHA-256；不沿用历史 IP 假装已托管。
- 真实客户端测试用最终候选 JAR。临时探针不改变生产逻辑，验收后移除。记录自动探针、人工观察、单模组服务器与完整整合环境之间的区别，以及缺资源等实际限制。
- 构建前检查空闲空间。同一任务的多轮迭代复用 `.cache/gradle`、JDK 和可重置的验收实例。需要旧版对照、存档升级或并行验收时才建独立实例，用完及时清理。可用 `GRADLE_USER_HOME` 将共享缓存放到其他磁盘。
- 本地发布目录和 LAN 首页默认只保留最新版完整包。新版 ZIP 和下载哈希验证通过后，下架被替代的 ZIP，删除打包暂存、解压验收副本和已被替代的单独 JAR，同步更新 LAN 首页与校验清单。同卷发布目录和 LAN 目录可用硬链接共享同一份包。旧版在 `pack/history/` 保留版本锁，验收记录保留源码提交与校验值。兼容性复现或回滚需要旧产物时，记录保留原因、位置和清理时机。
- 文档默认用仓库 Markdown。新任务证据放到独立位置，例如 `docs/verification/<任务>/`；保留简洁报告、关键 JSON/XML 和必要复现源码。不要覆盖既有历史报告来制造“最新通过”。原始大日志和运行产物放忽略目录，归档必要证据后再清理。
- Git 提交源码、必要生成资源、测试、文档和 wrapper JAR。不要提交构建/依赖 JAR、ZIP、缓存、运行世界、凭据或整树格式化。保留 IC2、暮色代码与资源各自的许可证和署名。
- 任务结束前，先保存必要报告、关键截图和复现夹具，再正常退出本任务启动的客户端、服务端及探针，清理已停用的测试实例、临时世界、可重建构建产物、依赖副本和原始大日志。删除前核对目录归属和进程占用，保护玩家存档、未提交源码、共享缓存、当前交付包和其他任务使用的资源。收尾记录改动、验收、实际清理范围及延后清理的原因。


## 暮色 local7 夜间视觉补丁，2026-11-10

暮色源码现为 local7，在维度属性中显式设置太阳角 180°、月亮角 0°，避免 Iris 默认按正午处理；只改原版视觉属性，无 IC2/Iris 硬依赖、无光影 ZIP 修改。天空光等级、刷怪、时钟和 IC2 夜视规则不改。Reimagined r5.9.3 开启实时阴影路径已验证；关闭实时阴影时读取 Iris 固定为 0 的 worldTime，仍未覆盖，不能写成全设置兼容。完整已交付包及锁仍为 Biome-local31，单独补丁及边界见 [local7 验证](docs/verification/twilight-night-local7/README.md)。

## 爆破矿机 local2

2026-11-10 用户接受 art-v1 并授权正式开发，当前 Infrastructure local2 增加独立 3×3 与矩形轨道爆破矿机。四种功能方块为矿机、控制端、主轨、横梁；其他部件仅用于组装渲染，不注册成额外玩家物品。控制端朝前、主轨向右，从第一格主轨向前铺横梁，默认两边 3–32 格。组装将横梁材料收纳为活动机构，拆控制端精确返还横梁和矿机；库存唯一归固定方块实体。活动梁按服务端小数坐标连续移动，但不是可承载玩家／建筑的独立碰撞实体。

TNT 按实际固体扣额度，默认 64 格/TNT，余量保存；每个产物方块 128 EU，流体额外 256 EU，纯流体不扣 TNT，LV 缓存 65536 EU。27 格产物仓，上／侧面进 TNT、底面出产物。正常钻石镐掉落，无时运、精准或经验；吸水／冷凝复用旧插盒，岩浆源出黑曜石、流动岩浆出圆石。只清矩形内部，外部流体必须先封边；逐层复查回填，持续回流停机，玩家处理后可重启。不自动常载，缺电、缺料、满仓、障碍／断轨等待。拆机掉出库存但丢弃 EU、TNT 额度及施工进度，不套用盾构车的带状态搬运规则。

先预检再求掉落，破坏事件与掉落回调后再次复核现场／库存；失败不扣货、TNT、EU，满仓缓存结果随存档保留，不重抽。只有所有者可操作，普通原生保护入口保留；容器／方块实体、基岩和生物占位整批暂停。美术源不改，运行资源由 `python3 tools/blast_quarry_runtime_assets.py build/check` 同步。101 项原生测试及最终 JAR 在 IC2 local30／31 下均通过，十四生产模组真实菜单、开挖、满仓和正常 JVM 重启见[验证](docs/verification/blast-quarry-local2/README.md)。未验证 Windows、光影包、长期多人和崩溃原子性；独立更新包不改变既有完整发行锁。正式使用见[说明](docs/design/blast-quarry/implementation.md)。

## 盾构机实体处理 local3

2026-11-10 用户最终选择接触攻击处理普通生物，不使用移位／传送。Infrastructure local3 中掉落物与经验球不挡施工和移动，保留世界实体，不自动吸取；玩家、命名生物、驯服／有主动物及船／矿车等非 Mob 继续停车。无主未命名普通 Mob 在有效前进驾驶下受原生攻击，默认 4 基础伤害、至少 10 tick 一次、成功攻击 20 EU，一车一次只处理一个目标；等待原版 damageCooldownTime，攻击／伤害事件拒绝则停机。已有基岩、密封、资源与保护规则保留。

完整方块／库存／掉落预检及回调复核后才处理实体；攻击当次不施工，致死也等下一次重验。保护对象优先，伤害事件中禁止重入造成重复扣费／攻击。普通接触期间自动驾驶保持等待，其他失败仍关闭；松键、失焦、界面、下车、超时、重载不恢复驾驶。倒车和转向不攻击。半程攻击不重复施工扣费或盾头磨损。contactCooldown 随实体保存，旧数据默认 0。不要退回“全部实体都挡车”，也不要为攻击绕过保护或直接设血／删实体。120 项最终 JAR 在 IC2 local30／31 下通过，十四生产模组海底鱼、命名鱼与 11/40 半程保存重启见[验证](docs/verification/boring-contact-local3/README.md)；[玩法](docs/design/boring-contact.md)。


## 2026-11-10 爆破矿机 local4

用户确认跳过原版基岩，继续清理同层缝隙及其下方普通方块，基岩不收费；其他不可破坏目标、容器与权限拒绝仍整批暂停，盾构机基岩规则不变。新增默认关闭的六向相邻库存主动出货，每 4 tick 最多 64 件，不耗额外 EU、不加载目标区块，暂停开采也出货；不足容量只转移能装下的量。九格废料样本默认空且关闭，精确匹配 ID／组件，只丢弃新产物并正常收费，不清已有库存；样本不是实物，不可取走或拆机掉落。UI 分开采／出货页，独立模式隐藏安装槽及组装按钮，服务器拒绝隐藏槽访问。旧库存／进度保持，旧存档新功能默认关闭。130 项源码与最终 JAR 原生回归及完整十四模组实际菜单、堵塞、物品守恒和 JVM 保存重启见 [local4 验证](docs/verification/quarry-operations-local4/README.md)。

## 2026-11-11：独立制式卡宾枪原型

用户将枪械首版收紧为一把制式卡宾枪并授权开发。工程 `mods/firearms`，独立、不依赖 IC2，`./dev build/gametest/client firearms`。local1 提供射击／瞄准／预装弹匣与原创原型资源；没有耐久、配件或更多枪型，不自动加入现有正式整合包。16 项原生测试与独立客户端、正常 JVM 保存重启见 [验证](docs/verification/carbine-local1/README.md)。手感与美术仍待用户试玩，当前限制见 [说明](mods/firearms/README.md)。
