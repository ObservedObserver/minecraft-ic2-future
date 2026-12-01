# 整合包发布流程

玩家安装包默认只带锁定的 `mods/*.jar`、简短安装说明、校验清单和许可。对应源码和详细玩法文档另行提供下载，并在同一发布页注明版本和校验值。出包前核对 JAR 名称、数量与哈希，并检查安装 ZIP 的文件清单。[r5 体积核对与安装版](verification/r5-package-size/README.md)

## 2026-11-27 综合试玩包修订 6

玩家安装包 `Minecraft26.3-Mods-Playtest-2026-11-27-r6-Install.zip` 与维护包 `Minecraft26.3-Mods-Playtest-2026-11-27-r6.zip` 各含 15 个 JAR。基建扩展 local20 支持选区内自主排水和清岩浆，其他 14 个 JAR 与修订 5 逐字节一致。[局域网下载](http://192.168.1.3:8778/) · [安装与验证](verification/quarry-void-local20/README.md)

## 2026-11-27 综合试玩包修订 5

玩家包 `Minecraft26.3-Mods-Playtest-2026-11-27-r5-Install.zip` 和维护包 `Minecraft26.3-Mods-Playtest-2026-11-27-r5.zip` 都有 15 个运行 JAR。基建扩展升级至 local19，联机协议为 6。另 14 个运行 JAR 和 7 份对应源码逐字节沿用修订 4。[局域网下载](http://192.168.1.3:8778/) · [版本清单与验证](verification/playtest-2026-11-27-r5/README.md)

## 2026-11-27 综合试玩包修订 4

玩家包 `Minecraft26.3-Mods-Playtest-2026-11-27-r4-Install.zip` 和含源码的维护包 `Minecraft26.3-Mods-Playtest-2026-11-27-r4.zip` 都有 15 个运行 JAR。枪械升级至 local39，联机协议 19，另 14 个 JAR 沿用修订 3。[局域网下载](http://192.168.1.3:8778/) · [版本清单与校验值](verification/mounted-interaction-local39/README.md)

## 2026-11-27 综合试玩包修订 3

玩家安装包 `Minecraft26.3-Mods-Playtest-2026-11-27-r3-Install.zip` 和维护包 `Minecraft26.3-Mods-Playtest-2026-11-27-r3.zip` 各含 15 个运行 JAR。枪械升级至 local38，火神机枪可从相邻的 27 格和 54 格弹药箱连续取弹。联机两端使用枪械协议 18。其余 14 个 JAR 沿用修订 2，维护包另附 8 份对应源码。[局域网下载](http://192.168.1.3:8778/) · [版本清单与校验值](verification/vulcan-feed-local38/README.md)

## 2026-11-27 综合试玩包修订 2

玩家安装包 `Minecraft26.3-Mods-Playtest-2026-11-27-r2-Install.zip` 与维护包 `Minecraft26.3-Mods-Playtest-2026-11-27-r2.zip` 使用同一组 15 个运行 JAR。枪械 local37 修复火神机枪转向时枪身与枪座脱节。其余 14 个 JAR 与当日初版逐字节一致。维护包附 8 份对应源码。[局域网下载](http://192.168.1.3:8778/) · [修订记录与校验值](verification/vulcan-mount-local37/README.md)

## 2026-11-27 综合试玩包

玩家安装包 `Minecraft26.3-Mods-Playtest-2026-11-27-Install.zip` 和维护包 `Minecraft26.3-Mods-Playtest-2026-11-27.zip` 使用同一组 15 个运行 JAR。维护包另附 8 份源码，物流 local4 单独提供下载。[局域网下载](http://192.168.1.3:8778/) · [版本与校验值](verification/combined-2026-11-27/README.md)

## 2026-11-21 综合试玩包修订 6

玩家下载 Minecraft26.3-Mods-Playtest-2026-11-21-r6-Install.zip。基建扩展更新至 local12，其余 14 个模组沿用修订 5。维护包另附八份对应源码。[下载与验收](verification/boring-water-local12/README.md)

## 2026-11-21 综合试玩包修订 5

`Minecraft26.3-Mods-Playtest-2026-11-21-r5.zip` 共 15 个生产 JAR，更新 IC2 local37。随包提供 8 份源码，旧锁归档为 `pack/history/mods-playtest-2026-11-20-r4.lock.json`。[局域网下载](http://192.168.1.6:8778/) · [验收与安装](verification/sorting-local37/README.md)

## 2026-11-20 综合试玩包修订 3

`Minecraft26.3-Mods-Playtest-2026-11-20-r3.zip` 共 15 个生产 JAR。基建扩展更新至 local8，其他 14 个 JAR 与修订 2 逐字节一致。旧锁为 `pack/history/mods-playtest-2026-11-20-r2.lock.json`。[局域网下载](http://192.168.1.6:8778/) · [验收与安装](verification/playtest-2026-11-20-r3/README.md)

## 2026-11-20 综合试玩包修订 2

`Minecraft26.3-Mods-Playtest-2026-11-20-r2.zip` 共 15 个生产 JAR。升级 IC2 local36 和基建扩展 local6，其余 13 个 JAR 与首版字节一致。首版清单归档为 `pack/history/mods-playtest-2026-11-20-r1.lock.json`。[局域网下载](http://192.168.1.6:8778/) · [验收与安装](verification/playtest-2026-11-20-r2/README.md)

## 2026-11-20 综合试玩包

11 月 20 日综合试玩包共 15 个模组，合入枪械 local32、IC2 local35、基建 local5 和助手 local4。已核对局域网主页下载、中文路径复制及整包存档重进。[完整包与验收](verification/combined-2026-11-20/README.md)

## 2026-11-20 此前交付 · IC2 船只 local35

`Minecraft26.3-Mods-IC2-Boats-local35.zip` 包含 15 个生产 JAR。基于已验收的 Firearms-local31 整包，只替换 IC2，加入三种船的操控修复及已验证的护甲叠加和分拣机顶部取货。联机双方更新 IC2。此前发布锁归档为 `pack/history/mods-firearms-local30.lock.json`。[局域网下载](http://192.168.1.6:8778/) · [验证与安装](verification/ic2-boats-local35/README.md)

## 2026-11-18 此前交付 · 重型机枪 local30

完整包 `Minecraft26.3-Mods-Firearms-local30.zip` 更新机枪联机射击表现。已有 local29 完整包可单独替换枪械 JAR，联机双方需一起更新到协议 14。旧锁为 `pack/history/mods-firearms-local29.lock.json`。[局域网下载](http://192.168.1.6:8778/) · [联机实录与安装](verification/heavy-machine-gun-local30/README.md)

## 2026-11-18 此前交付 · 重型机枪 local29

完整包 `Minecraft26.3-Mods-Firearms-local29.zip` 更新重型机枪连射动画。已装 local28 整包可单独替换枪械 JAR。旧锁为 `pack/history/mods-firearms-local28.lock.json`。[验证与安装](verification/heavy-machine-gun-local29/README.md)

## 2026-11-18 此前：重型机枪 local28

完整包 `Minecraft26.3-Mods-Firearms-local28.zip` 包含重型机枪和新版机枪台模型，其他十四个 JAR 沿用 Utilities-local3。旧锁为 `pack/history/mods-utilities-local3.lock.json`。[实机与安装](verification/heavy-machine-gun-local28/README.md) · [局域网首页](http://192.168.1.6:8778/)

## 2026-11-14 此前：Client Utilities local3 完整内测包

`Minecraft26.3-Mods-Utilities-local3.zip` 共 15 个生产 JAR。默认自由攻击视角，只更新客户端助手，其余十四个 JAR 与暮色森林 local10 完整包一致。旧锁归档为 `pack/history/mods-twilightforest-local10.lock.json`。[验证与安装](verification/client-utilities-local3/README.md) · [LAN 首页](http://192.168.1.6:8778/)

## 2026-11-14 此前：暮色森林 local10 完整内测包

`Minecraft26.3-Mods-TwilightForest-local10.zip` 共 15 个生产 JAR。仅升级暮色森林，修复冰雪女王在场时退出的同步报错。旧锁归档为 `pack/history/mods-twilightforest-local9.lock.json`。[验证与安装](verification/twilight-queen-local10/README.md) · [LAN 首页](http://192.168.1.6:8778/)

## 2026-11-14 此前：暮色森林 local9 完整内测包

`Minecraft26.3-Mods-TwilightForest-local9.zip` 共 15 个生产 JAR。荆棘之地新区块恢复地表荆棘，四座最终城堡样本逐块核对通过。其余十四个 JAR 与暮色 local8 完整包一致，旧锁归档为 `pack/history/mods-twilightforest-local8.lock.json`。[验证与安装](verification/twilight-thorns-local9/README.md) · [LAN 首页](http://192.168.1.6:8778/)

## 2026-11-14 此前：暮色森林 local8 完整内测包

`Minecraft26.3-Mods-TwilightForest-local8.zip` 包含 15 个生产 JAR。仅暮色森林变更，其他十四个 JAR 与 Firearms-local26 逐字节一致。黑暗森林外围和中心的新区块恢复生成树干，旧锁归档为 `pack/history/mods-firearms-local26.lock.json`。[验证与安装](verification/twilight-trees-local8/README.md) · [LAN 首页](http://192.168.1.6:8778/)

## 2026-11-13 此前：枪械 local20 完整内测包

`Minecraft26.3-Mods-Firearms-local20.zip` 共 15 个生产 JAR，仅更新 firearms。按参考图将整套红点镜缩到约 14% 屏宽，保持抵肩距离。其他十四个 JAR 与 local19 一致，旧锁 `pack/history/mods-firearms-local19.lock.json`。协议 11，退出后直接替换全部 JAR。见 [验证安装](verification/carbine-local20/README.md)与 [LAN 首页](http://192.168.1.6:8778/)。

## 2026-11-13 此前：枪械 local19 完整内测包

`Minecraft26.3-Mods-Firearms-local19.zip` 共 15 个生产 JAR，仅更新 firearms。红点镜做扁、缩小并对齐中心，保持抵肩距离。其余十四个 JAR 与 local18 一致，旧锁 `pack/history/mods-firearms-local18.lock.json`。协议仍为 11，直接复制全部 JAR。见 [验证安装](verification/carbine-local19/README.md)与 [LAN 首页](http://192.168.1.6:8778/)。

## 2026-11-13 此前：枪械 local18 完整内测包

`Minecraft26.3-Mods-Firearms-local18.zip` 共 15 个生产 JAR，仅更新 firearms。修正卡宾枪第一人称机瞄与红点抵肩观察位置。其余十四个 JAR 与 local17 一致，旧锁 `pack/history/mods-firearms-local17.lock.json`。协议仍为 11，直接复制全部 JAR。见 [验证安装](verification/carbine-local18/README.md)与 [LAN 首页](http://192.168.1.6:8778/)。

## 2026-11-13 此前：枪械 local17 完整内测包

`Minecraft26.3-Mods-Firearms-local17.zip` 共 15 个生产 JAR，仅更新 firearms。红点镜改为机匣后段安装，修正配件比例及照门重叠。其余十四个 JAR 与 local16 一致，旧锁 `pack/history/mods-firearms-local16.lock.json`。协议仍为 11，建议双方同更以显示相同模型。直接复制全部 JAR。见 [验证安装](verification/carbine-local17/README.md)与 [LAN 首页](http://192.168.1.6:8778/)。

## 2026-11-13 此前：枪械 local16 完整内测包

`Minecraft26.3-Mods-Firearms-local16.zip` 共 15 个生产 JAR，仅更新 firearms。新增可装卸卡宾枪红点镜、精修紧凑配件模型与中心红点。原生手臂、旧库存和射击规则保持；其他十四个 JAR 与 local15 一致，旧锁 `pack/history/mods-firearms-local15.lock.json`。协议 11，两端同更；直接复制全部 JAR。见 [验证安装](verification/carbine-local16/README.md)与 [LAN 首页](http://192.168.1.6:8778/)。

## 2026-11-13 此前：枪械 local15 完整内测包

`Minecraft26.3-Mods-Firearms-local15.zip` 共 15 个生产 JAR，仅更新 firearms。新增 98K 第三人称拉栓／抛壳／机械声同步、左下人物构图、瞄准白点、更明显的瞄准精度差与淡烟轨迹。其他十四个 JAR 与 local14 一致，旧锁 `pack/history/mods-firearms-local14.lock.json`。协议 10，两端同更；直接复制全部 JAR。见 [验证安装](verification/kar98k-local15/README.md)与 [LAN 首页](http://192.168.1.6:8778/)。

## 2026-11-13 此前：枪械 local14 完整内测包

`Minecraft26.3-Mods-Firearms-local14.zip` 为 15 个生产 JAR，98K 圆形镜面、平滑开镜、拉栓与抛壳／机械声同步。只有 firearms 更新，其余十四个与 Firearms-local13 一致，旧锁 `pack/history/mods-firearms-local13.lock.json`。协议 9，联机两端同时更新，退出后移出旧版并直接复制全部 JAR。验证与下载见 [local14](verification/kar98k-local14/README.md)和 [LAN 首页](http://192.168.1.6:8778/)。

## 2026-11-13 此前：枪械 local13 完整内测包

枪械 local13 新增 98K、7.92×57 mm 分件弹药和可装卸 4 倍镜。5 发内置弹仓，R 每 18 tick 补一发，单击射击、24 tick 拉栓间隔；已完成颗保留，未完成颗可取消。卡宾枪基础身体伤害 7，98K 24，爆头统一三倍，继续原版护甲和类人生物标签判定。原生手臂与旧 5.56 库存保留，协议 8，两端同更。85 项最终 JAR、十五模组实际按键／合成／工作台与正常保存重进对照通过。`Minecraft26.3-Mods-Firearms-local13.zip`，15 个生产 JAR，只更新 firearms，其余十四个与 FluidCells-local33 一致。中文路径解压复制及新旧完整 HTTP 下载通过，旧锁 `pack/history/mods-fluidcells-local33.lock.json`。[LAN](http://192.168.1.6:8778/) · [验证安装](verification/kar98k-local13/README.md)。

## 2026-11-13 此前：IC2 local33 流体单元尾量灌装

`Minecraft26.3-Mods-FluidCells-local33.zip` 包含 15 个 JAR。IC2 local33 支持装入 1–1000 mB，旧满单元可以继续使用。客户端和服务端均更新 IC2。旧锁归档为 `pack/history/mods-uu-local32.lock.json`。[局域网首页](http://192.168.1.6:8778/) · [验收与安装](verification/fluid-cells-local33/README.md)

## 2026-11-13 此前：IC2 local32 UU 水晶提示修复

`Minecraft26.3-Mods-UU-local32.zip` 包含 15 个 JAR，仅更新 IC2。客户端与服务端使用 local32 后，水晶显示当前服务端的 UU 价格，旧水晶可继续使用。完整客户端安装仍直接复制全部 JAR，专服只替换 IC2。旧锁归档为 `pack/history/mods-firearms-local12.lock.json`。[局域网首页](http://192.168.1.6:8778/) · [验收与安装](verification/uu-local32/README.md)

## 2026-11-13 此前：卡宾枪 local12 完整内测包

卡宾枪 local12 将现有标准弹、铜弹壳和普通弹头明确为 5.56×45 mm；保留全部物品 ID 与保存组件，旧散弹、预装弹匣和枪内余弹直接继续使用，新旧同类物品可堆叠。手装、快速装弹台和换弹共用兼容查询。通用火药份、配方产量、伤害、射击手感与原生手臂保持，协议仍为 7。73 项最终 JAR 原生测试、真实 local11 保存升级与使用、正常 JVM 保存重进通过。94 个非语言 assets/data 文件及其他十四个 JAR 与 local11 字节一致。完整文件 `Minecraft26.3-Mods-Firearms-local12.zip`，复制全部 15 个 JAR，先移出对应旧版。源代码来自 `67a9cd9ef1b6021e018a48a77ccbb51c12bf7266`，旧锁 `pack/history/mods-firearms-local11.lock.json`。中文路径解压复制与新旧完整 HTTP 下载校验通过。[LAN 首页](http://192.168.1.6:8778/) · [交付记录](verification/carbine-local12/README.md)。

## 2026-11-13 此前：卡宾枪 local11 完整内测包

卡宾枪 local11 增加右键越肩瞄准、持续中心准星、后方／侧墙／低顶镜头避让，以及远端持续举枪同步。服务端重建镜头瞄准点，再从玩家眼睛检查射线，保留 64 格射程与原有散布／伤害／后坐／弹药规则。协议 7，两端同更。66 项最终 JAR、十五模组实机、30／60 FPS 过渡、墙角受阻、换弹、极限俯仰、旧存档与正常 JVM 重进通过。全部 96 个 assets/data 和其余十四个 JAR 与 local10 字节一致。完整文件 `Minecraft26.3-Mods-Firearms-local11.zip`，复制全部 15 个 JAR，先移出对应旧版。中文路径解压复制与新旧完整 HTTP 下载校验通过。旧锁 `pack/history/mods-firearms-local10.lock.json`；[LAN 首页](http://192.168.1.6:8778/) · [交付记录](verification/carbine-local11/README.md)。

## 2026-11-13 此前：卡宾枪 local10 完整内测包

卡宾枪 local10 将独立弹匣、手持补弹和工作台陈列统一到枪上弹匣的弯曲匣体、侧筋、深色底板与金属配色。共享源 `mods/firearms/art/magazine_assets.py`，枪上几何与原生手臂、动作节拍、玩法规则保持；协议沿用 6。53 项最终 JAR、十五模组实机、旧存档与正常保存重进通过。完整包仅替换 firearms，其余十四个 JAR 与 local9 相同。完整文件 `Minecraft26.3-Mods-Firearms-local10.zip`，复制全部 15 个 JAR，先移出对应旧版。旧锁 `pack/history/mods-firearms-local9.lock.json`；[LAN 首页](http://192.168.1.6:8778/) · [交付记录](verification/carbine-local10/README.md)。

## 2026-11-13 此前：卡宾枪 local9 完整内测包

卡宾枪 local9 改原版灰色工作台 UI、五项组件像素图标，恢复第一人称枪托并调整近景位置；原生双臂第三人称举枪、服务端确认的墙面弹痕／抛壳／曳光和更强基础后坐。制造、伤害、库存和声音保持，协议 6。53 项最终 JAR、弹簧检查、十五模组实机与正常保存重进通过。完整包仅更新 firearms，其余十四个 JAR 原样；旧锁 `pack/history/mods-firearms-local8.lock.json`，LAN 首页仍 http://192.168.1.6:8778/。完整文件 `Minecraft26.3-Mods-Firearms-local9.zip`，直接复制 15 个 JAR，联机两端同步更新 firearms。见 [交付](verification/carbine-local9/README.md)。

## 2026-11-13 此前：卡宾枪 local8 完整内测包

2026-11-13，完整包 `Minecraft26.3-Mods-Firearms-local8.zip` 新增卡宾枪 local8，共 15 个生产 JAR，原 Utilities-local2 的 14 个逐字节保留。原生合成、R 换弹／射击、组枪／维修／逐发与漏斗补给、正常 JVM 保存重进、中文路径复制和完整 HTTP 下载校验通过。仅本次局域网内测；Windows、远程多人及光影未完整验收。旧锁 `pack/history/mods-utilities-local2.lock.json`，LAN 首页仍 http://192.168.1.6:8778/。见 [交付与验证](verification/firearms-pack-local8/README.md)。下载后移出同模组旧版，直接复制全部 15 个 JAR；不含启动器、游戏本体或光影 ZIP。随包保留来源和许可，新增对应提交的枪械源码与音频来源；不公开发布。

## 2026-11-10 历史：Client Utilities local2

当前清单对应 `Minecraft26.3-Mods-Utilities-local2.zip`，14 个生产 JAR。仅更新助手至 local2，修复砍脚口并增加可选隔墙攻击；基建 local4 等其他 13 个 JAR 与 Infrastructure-local4 逐字节一致。12 项 JUnit、17 项几何专项、20 项既有场景、9 项菜单／输入记录、JVM 重启和干净复制通过。包内有对应提交的助手源码及许可，无安装脚本。旧锁归档 `pack/history/mods-infrastructure-local4.lock.json`；完整 GET 哈希通过，见 [交付记录](verification/client-utilities-local2/README.md)与[LAN 首页](http://192.168.1.6:8778/)。

## 2026-11-10 历史：IC2 Infrastructure local4

此前清单对应 `Minecraft26.3-Mods-Infrastructure-local4.zip`，14 个生产 JAR。基建扩展 local4 完成基岩缝清理、主动出货、废料样本和两页 UI；其他 13 个生产 JAR 与 Infrastructure-local3 字节一致。130 项回归、十四模组实际 GUI 和 JVM 重启、干净复制及完整 HTTP 下载通过。旧锁 `pack/history/mods-infrastructure-local3.lock.json`；[交付](verification/infrastructure-pack-local4/README.md)与[LAN 首页](http://192.168.1.6:8778/)。

## 2026-11-10 历史：IC2 Infrastructure local3

此前清单对应 `Minecraft26.3-Mods-Infrastructure-local3.zip`，14 个生产 JAR。基建扩展升级至 local3，包含爆破矿机与盾构机实体处理。其他 13 个 JAR 与 Utilities-local1 字节一致。包内有扩展及客户端助手的源码和许可。前一锁归档为 `pack/history/mods-utilities-local1.lock.json`。已验证中文路径解压复制、14 个 JAR 哈希及完整 HTTP 下载。见 [交付记录](verification/infrastructure-pack-local3/README.md)与[局域网首页](http://192.168.1.6:8778/)。

用户已明确要求以后优先交付完整整合包。每次交付应汇总已集成模组中已完成并验收的更新，统一打包，不默认让用户逐个替换 JAR。独立 JAR 只作附加下载或用户明确要求时提供。下载首页将最新完整包置顶，保留简短的 IP 与端口入口。

此前的 `Minecraft26.3-Mods-Utilities-local1.zip` 新增可选客户端助手，自动钓鱼、攻击和吃饭，同时纳入暮色 local7。其余 12 个 JAR 与 Biome-local31 字节相同。助手 9 项 JUnit、20 个实机场景、8 项输入与菜单记录和实际 JVM 重启见 [交付记录](verification/client-utilities-local1/README.md)。

此前 `pack/mods.lock.json` 对应 `Minecraft26.3-Mods-Biome-local31.zip`：IC2 local31 接通群系分类，恢复作物环境加成及相关冷热判断，保留纳米剑修复。其余十二个 JAR 与 NanoSaber-local30 字节相同，仍为 13 个直接复制，可选省略基建扩展则 12 个。旧锁为 `pack/history/mods-nanosaber-local30.lock.json`。662 项原生、12 项 JUnit、完整十三模组客户端、显式原生保存 flush 后 JVM 重启、数据包重载和干净复制安装及完整 HTTP 校验见 [交付记录](verification/biome-local31/README.md)。[LAN 首页](http://192.168.1.6:8778/) 已置顶本包，早期存档验证失败与最终验收边界均保留在记录中。

历史 `pack/history/mods-nanosaber-local30.lock.json` 对应 `Minecraft26.3-Mods-NanoSaber-local30.zip`：IC2 local30 修复纳米剑开机待机不耗电，其余十二个 JAR 与 Music-local5 字节相同，保留八首唱片及可选基建扩展。完整复制 13 个 JAR，可选省略扩展则为 12 个。旧锁归档 `pack/history/mods-music-local5.lock.json`。656 项原生回归、12 项 JUnit、十三模组客户端自然 tick 与实际 JVM 保存重启、干净复制安装及完整 LAN 下载校验通过，见 [交付](verification/nanosaber-local30/README.md)。当前 [LAN 首页](http://192.168.1.6:8778/) 已置顶完整包。

历史 `pack/history/mods-music-local5.lock.json` 对应 `Minecraft26.3-Mods-Music-local5.zip`：新增八曲唱片 local5，其他十二个 JAR 与 Infrastructure-local1 包字节一致。完整复制 13 个 JAR，可选省略基建扩展则为 12 个。旧锁归档 `pack/history/mods-infrastructure-local1.lock.json`。十三模组实际客户端购买、JVM 保存重启、三首 MyGO 播放、干净复制安装与完整 HTTP 下载哈希通过，见 [本轮交付](verification/music-pack-local5/README.md)。当前 [LAN 首页](http://192.168.1.6:8778/) 已置顶完整包，之前 10.32.3.188 地址不再是当前入口。

历史 `pack/history/mods-infrastructure-local1.lock.json` 对应 `Minecraft26.3-Mods-Infrastructure-local1.zip`：IC2 local29 + IC2 Infrastructure local1，其他十个 JAR 与 local28 字节相同。完整复制 12 个 JAR，不需要载具时可省略扩展。旧盾构机 ID 与车内物资不迁移，其他 IC2 内容保留。651 本体、71 扩展最终 JAR、12 JUnit、十二模组 UI／半程保存重启、旧世界单独 IC2／加扩展／卸扩展、完整下载与哈希校验见[拆分交付](verification/infrastructure-local1/README.md)。旧锁归档 `pack/history/mods-boring-local28.lock.json`，历史 ZIP 不变。[LAN 首页](http://10.32.3.188:8778/)已置顶完整包，另提供扩展和匹配 IC2 本体的单独下载。

历史 `pack/history/mods-boring-local28.lock.json` 对应 `Minecraft26.3-Mods-Boring-local28.zip`：IC2 local28 三 Tab、独立扩容货仓／管壁仓及有人自动驾驶，其余十个 JAR 与 local27 保持字节一致。完整复制 11 个 JAR，无 CMD；旧锁为 `pack/history/mods-boring-local27.lock.json`。完整构建、721 全量、70 最终 JAR、12 JUnit、十一模组真实界面／生产输入、旧 local27 存档升级、170 槽与半程 JVM 保存重启，以及中文路径干净解压／复制和 LAN 完整下载校验见[交付记录](verification/boring-storage-local28/README.md)。最新完整包已在[局域网首页](http://192.168.1.6:8778/)置顶。独立物流没有加入本包。

历史包 `Minecraft26.3-Mods-Boring-local27.zip`：IC2 local27 增加适用完整管壁建材、盾头耐久、碳纤维七格盾头、连续行走和三档速度／耗电／磨损；其他十个 JAR 与 local26 保持字节一致。直接复制 11 个 JAR，移出旧版，无 CMD。704 项全量、53 项最终 JAR 专项、十一模组实际客户端与半程保存重启、干净解压和局域网 HTTP 校验见[本轮交付](verification/boring-lining-local27/README.md)。旧清单归档 `pack/history/mods-recipebook-local26.lock.json`。完整包在[局域网首页](http://192.168.1.6:8778/)置顶，独立物流仍未加入完整包。

历史 `Minecraft26.3-Mods-RecipeBook-local26.zip` 纳入 IC2 local26、TeaCraft 1.4.19-local.3、打包 local3 的 151 个原料发现进度，见[交付](verification/recipe-discovery-local26/README.md)及[当时托管](verification/recipe-discovery-local26-lan/README.md)。

历史 `Minecraft26.3-Mods-Boring-local25.zip` 为 IC2 local25 盾构机首版，其余十个 JAR 与 Packaging-local2 相同，见[盾构机交付](verification/tunnel-boring-local25/README.md)。

以下为 Packaging-local2 历史交付记录。

`pack/history/mods-packaging-local2.lock.json` 记录 `Minecraft26.3-Mods-Packaging-local2.zip`。解压后，把其中 `mods` 文件夹内全部 11 个 JAR 复制到已安装 Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25 的实例 `mods` 文件夹。更新时移出同一模组旧版，避免同时加载两个版本。不需要额外配置、资源包、数据包、CMD 或 PowerShell。

用户已在 Windows 测试旧 CMD 并反馈无法执行，因此不再把脚本作为默认安装入口。当前包升级打包模组至 local2，增加漏斗工作站与新材质／简化 UI；其他十个 JAR 保持原样。完整构建、56 项最终 JAR 原生用例、实际十一模组客户端、保存重启和复制安装核对见[local2 记录](verification/packaging-local2/README.md)。此前仅调整安装方式的记录保留于[直接复制安装](verification/manual-mods-install/README.md)。光影独立可选，原有配置可保留；复制 JAR 不会自动安装 Complementary 或启用矿石高亮。

local1 复制包清单归档 `pack/history/mods-packaging-local1.lock.json`。原脚本版清单归档 `pack/history/mods-packaging-local1-installer.lock.json`，其 ZIP 和历史验证保持原样。local24 清单仍在 `pack/history/mods-full-local24.lock.json`。local2 打包时仅本地交付；2026-11-05 已按新授权提供[局域网下载首页](http://192.168.1.6:8778/)，完整包置顶，完整 HTTP 下载与哈希核对见[托管记录](verification/packaging-local2-lan/README.md)。旧地址已不作为当前入口。

2026-11-03 的历史包在 `.local/releases/Minecraft26.3-Full-local24.zip`，无线功能、实际客户端与保存重启、干净安装和下载校验见 [local24 交付记录](verification/wireless-local24/README.md)。此前 r2 的安装验证见 [r2 记录](verification/pack-local23-glow/README.md)，其清单归档为 `pack/history/mods-full-local23-r2.lock.json`，旧 ZIP 保持原样。不含启动器或游戏本体。该历史包曾提供 `安装整合包.cmd`，用于复制模组及自动配置光影；用户现已反馈 Windows 无法执行，停止推荐此入口。旧 `mods` 和本次修改的光影配置自动备份，保留世界和其他配置。Complementary 不内嵌再分发，由安装入口从官方取得并在本机生成适配副本。

当前交付验证以解压并复制 JAR 的结果为准；若另行交付光影适配，再单独验证光影、矿石 ID 和有效选项，不以已有配置冒充新安装验证。r1 清单归档为 `pack/history/mods-full-local23-r1.lock.json`。

此前十模组 local21 光影包保持原样，旧锁定清单为 `pack/history/mods-iris-local21.lock.json`，原交付记录见 [local21 光影包](verification/pack-iris-local6/README.md)。

2026-11-01 八模组 local21 包及清单保留，清单为 `pack/history/mods-local21.lock.json`，历史记录见 [local21 打包](verification/pack-local21/README.md)。

此前 local17 清单保留于 `pack/history/mods-local17.lock.json`，原包不变。

历史 local17 ZIP 为：

```text
Minecraft26.3-NeoForge-TF-local5-IC2R-local17-TeaCraft1.4.19-JEI-Xaero-IPN.zip
SHA-256: 914877e2e8b1ff423e3d37b272b5c86ad0aa8f7270411eec6b3cd289ddaa8506
```

完整原交付文件仍留在旧任务输出目录；其位置见 `provenance/local-deliveries.json`，该文件只是迁移时的定位记录。对当前清单对应的包，可以运行：

```sh
./dev verify-release /path/to/extracted-pack/mods
./dev verify-release /path/to/the-current-delivery.zip
```

这会按当前 `pack/mods.lock.json` 核对 JAR 内容哈希和完整性。验证 ZIP 时同时核对整包哈希、模组目录与锁的匹配、已登记源码归档的哈希和完整性，不需要网络。历史 local17 包需按归档清单另行核对，不能直接用当前清单验证。重新编译会因编译器、条目顺序、元数据或时间戳产生不同哈希，不能要求新构建与历史增量构建逐字节相同。

后续发布顺序：

1. 发布新代码时，在相应 `mods/*/gradle.properties` 中提高本地版本号，完成代码和回归测试。仅重新打包已定版产物时沿用模组版本，以包名或发布标记区分交付。
2. 完整构建并按修改范围执行 JUnit、IC2 GameTests、隔离客户端和保存重启检查。
3. 收集 IC2 JAR、暮色 `universal` JAR 与确定版本的其他模组。一个模组只保留一个版本。
4. 更新锁定清单、哈希、版本变更说明和实际验证结果，保留各模组的许可证与来源。
5. 检查 ZIP 内容，不带测试探针、开发世界、玩家存档或凭据。新发布提交完成后创建版本 tag。

此前十模组包按当时授权范围提供局域网下载，服务状态以对应交付记录和现场检查为准，不作为源码构建依赖。Windows 光影脚本仅下载固定版本官方文件，没有推送或公网发布。
