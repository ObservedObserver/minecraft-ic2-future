# Meteor 商店与 IC2 实用功能候选

2026-11-10 实施更新：已按确认范围实现自动钓鱼、自动攻击、自动吃饭及中文菜单，见 [使用说明](../../mods/client-utilities/README.md)与[local1 验收](../verification/client-utilities-local1/README.md)。以下保留原始研究与候选判断，X-Ray 及其他候选仍未迁移。

2026-11-10，补充研究与选择记录。用户已明确从本页候选中只增加自动吃饭，其他功能暂不需要。首版范围为自动钓鱼、自动攻击、自动吃饭和快捷菜单，见 [主报告](meteor-client-feature-study.md)。X-Ray 继续暂缓。本页其余内容保留为研究资料，不是实施清单；自动吃饭也尚未实装。

## 先前候选建议，当前仅选自动吃饭

优先评估防误丢、物品高亮、自动吃饭、工厂声音屏蔽和照明检查。快捷栏补货与批量存取也很实用，但当前整合包已包含 Inventory Profiles Next，先核对其现有功能和键位，避免两套系统同时整理背包或移动物品。

商店按村民商人、售货容器及仓库备货场景评估。不同服务器的插件商店菜单规则不统一，不能把普通箱子里的批量 Shift 点击直接应用到购买界面。

本轮核对对象仍是用户提供的 `meteor-client-26.3-17.jar`，SHA-256 与前轮一致，源码固定在 `81448b4b2e3b1bae83df60e836c13109ab2d8a1d`。当前整合环境已更新为 IC2 local31，发布包为 Biome-local31。迁移难度为静态评估，不是工期承诺或兼容验收。

## 商店、备货与物资管理

| 功能 | Meteor 已有能力 | 对本整合包的用途 | 迁移判断 |
| --- | --- | --- | --- |
| 防误丢 | InventoryTweaks 的 anti-drop 列表，可阻止指定物品丢弃，并可限制放入展示框/罐子，支持临时放行键 | 防止丢出纳米剑、铱板、贵重工具、唱片或门票 | 高优先，较低工作量；原版按物品类型设置，不是任意单件物品锁 |
| 物品高亮 | ItemHighlight 在容器界面内给指定物品着色 | 在箱子或仓库菜单快速找铱、电子电路、某张唱片、补货材料 | 高优先，较低工作量；不透视世界，不搜索未打开箱子，原版只有类型列表和统一颜色 |
| 快捷栏补货 | AutoReplenish 在物品少于阈值或耗尽时，从背包补入快捷栏/副手，也有不可堆叠物品替换 | 铺电缆、修工厂、摆货架时不用反复开背包拿材料 | 中低工作量；先查 IPN 重叠，电池和工具不能只按相同 ID 替换 |
| 批量取出/存入 | InventoryTweaks 对允许的已打开容器按物品列表逐槽 Shift 点击，支持按钮及自动模式 | 打开备货箱后批量拿货、存矿、补仓 | 普通箱子中低，IC2/商店菜单中高；不能当作按数量采购或后台仓库自动化 |
| 容器预览 | BetterTooltips 展示随物品携带的容器内容，以及地图、书、收纳袋等信息 | 检查打算出售或运输的容器是否装对东西 | 原版容器中等；打包货箱和 IC2 木箱需另适配，不应承诺直接支持 |

来源：[InventoryTweaks][inventory]、[ItemHighlight][highlight]、[AutoReplenish][replenish]、[BetterTooltips][tooltips]。

### 与本包相关的细节

- InventoryTweaks 的批量操作过滤读取物品类型，并非完整组件。我们若区分不同电量电池、不同内容货箱或自定义商品，应另外比较组件和内容，避免误存误取。
- 自动补货在合并已有堆叠时检查完整组件，但给空槽补入时并非所有路径都检查完整组件。默认还有同附魔检查，不能据此视为充电量、命名、封箱内容都相同。
- 当前 [封箱提示](../../mods/packaging/src/main/java/dev/packaging/SealedCrateItem.java) 已显示品名和总数量。新功能的价值应是更清晰的图形预览、完整组件差异提示，不能把已有数量提示再列成新功能。
- Meteor 的容器读取工具识别 `DataComponents.CONTAINER` 和原版 `BLOCK_ENTITY_DATA.Items` 等路径；打包模组的 `Packaging.CARGO` 是自己的组件，不在这段通用识别逻辑里。当前预览数组还固定为 27 格，不能直接套给更大容器。
- 末影箱预览使用本客户端已有的内容记忆，未知时显示未知库存；不是随时读取远程末影箱。
- 机器有输入、升级、充电、产物等不同槽位。只应对白名单菜单开放批量操作，核对菜单身份、槽位角色、光标物品和服务器确认，不能把它们全当普通箱子。
- “防误丢”不防死亡掉落、不保证交易出售拦截，也不自动覆盖创造模式界面。若要防止误售或加工贵重物品，需要独立的规则和入口。

## 生存、建造与工厂操作

| 功能 | Meteor 已有能力 | 实际价值及边界 | 迁移判断 |
| --- | --- | --- | --- |
| 自动吃饭 AutoEat | 按饥饿/生命条件选食物，有黑名单与食物优先级，可暂停攻击模块 | 建厂、刷怪时省操作；保持正常进食时间和消耗，与钓鱼/攻击统一调度；茶饮和特殊食物另验 | 高优先，中低 |
| 声音屏蔽 SoundBlocker | 按注册声音事件取消播放 | 单独静音烦人的机器循环声，保留音乐和其他环境声；原版是取消播放，不是逐机器音量滑杆 | 高优先，基础较低；IC2 已播放循环声的停止/恢复需验证 |
| 照明检查 LightOverlay | 在符合光照/地面判断的位置画叉，区分当前和潜在刷怪位置；默认不穿墙 | 检查厂房和商店的照明缺口；只显示提示，不改亮度或怪物生成 | 高优先，中等；暮色特殊刷怪规则不能仅凭此图层保证安全 |
| 自动选工具 AutoTool | 根据方块与工具采掘能力、附魔偏好评分，切快捷栏工具，可保护耐久和切回 | 常规镐斧铲切换方便；IC2 电钻、电锯的电量、工作模式和掉落规则要单独适配 | 可选，原版中低，IC2 中等以上 |
| 防误操作 NoInteract | 可阻止指定方块挖掘/交互、实体攻击/交互，有列表与手别规则 | 可做工厂机器防误拆、商人防误打；其本体不是按坐标锁住某一台机器 | 可选，中等；杀戮光环直接攻击必须也经过我们自己的保护规则 |
| 防掉边 SafeWalk | 限制走出方块边缘，另有靠边自动蹲下等选项 | 高处铺线、建厂房屋顶更方便 | 可选，中等；涉及移动行为，喷气背包、载具和特殊碰撞需联测 |

来源：[AutoEat][eat]、[SoundBlocker][sound]、[LightOverlay][light]、[AutoTool][tool]、[NoInteract][interact]、[SafeWalk][walk]。

AutoTool 有一个容易漏掉的依赖：其矿石时运判断借用 `Xray.ORES` 这份原版矿石列表。迁移时可以把列表独立出来，完全不需要启用或迁移 X-Ray。IC2 矿石与作物架也不能因为名字叫矿石/作物，就认为这份原版列表能覆盖。

如果先做自动选工具，我建议把机器、电缆、作物架和精密设备列为不自动切换的对象，玩家明确拿扳手时尤其保留手动选择。选挖得最快的工具和选能完整拆回机器的工具，是不同判断。

## 商店与 IC2 专用功能，需要另做

本 JAR 的模块清单及类名扫描没有找到独立 AutoTrade / Merchant 模块。不要把其他 Meteor 插件或其他版本的自动交易功能当成本版本自带。

下面这些更贴合我们的整合包，但属于新开发候选：

| 新功能候选 | 具体用法 | 需要的数据与约束 |
| --- | --- | --- |
| 交易助手 | 给唱片商设置“买这张唱片 3 张”，或按数量兑换门票 | 识别实际交易配方、价格和余量；设数量/预算上限，缺货、背包满、价格或菜单变化即停。仍按正常交易付款，不自动反复购入 |
| IC2 电量 HUD 与低电提醒 | 不打开背包也能看电钻、纳米剑、喷气背包剩余电量 | 读取已同步的实际物品电量，分清 EU、燃料与普通耐久，不把 Meteor 的原版耐久显示说成电量支持 |
| 已查看库存记录 | 记住上次在哪个箱子看到某种材料，便于工厂找货 | 仅记录用户实际打开过的容器，标注时间和“可能已变化”；不是实时跨区块仓库搜索，也不读取未授权内容 |

这三项不因本次讨论自动进入实施。交易助手要先确定目标是原版/自定义村民交易，还是某服务器的插件商店；后者需要具体菜单协议与行为证据。

## 暂不建议随首版加入

- 自动熔炼 AutoSmelter、自动酿药 AutoBrewer：确实存在，但实际挂在原版熔炉/酿造台界面的 tick 上，按相应菜单槽位操作。不能关掉菜单就作为所有机器的自动物流，更不能直接控制 IC2 电炉、打粉机或化学设备。我们的工厂自动化优先用已有机器、漏斗和分拣规则。
- StorageESP、BlockESP、Fullbright、Freecam：JAR 中确实有这些功能，但会涉及隔墙信息、黑暗环境或自由相机。结合用户暂缓 X-Ray 的平衡偏好，本轮不主动纳入首批；并不是技术上不能做。
- NoGhostBlocks：它改变客户端放置/破坏预测，源码只声称尝试避免幽灵方块，不是通用的服务器同步修复。未有本包具体复现前不优先加入。
- 整套背包排序、路径导航：先评估已经安装的 Inventory Profiles Next、Xaero 和现有物流，避免重复键位和状态竞争。当前研究不承诺 IPN 已覆盖每一项 Meteor 特性。
- 自动重新登录、自动重生和持续挂机：先不与自动钓鱼、攻击联动自动恢复，避免玩家退出或死亡后意外继续动作。

## 本轮核查与后续验收

静态读取了上述 14 个模块及 Utils、熔炉/酿造台屏幕挂钩共 17 个固定版本源码文件；核对了这些模块类在用户 JAR 中存在。读取了当前打包模组封箱提示和 IC2 声音入口。没有运行客户端，也没有开发新模组或调整交付包。

选定功能后，验收需要包含不同组件同 ID 物品、IPN 同时安装、真实服务器菜单确认、快速关闭/切换菜单、满背包、断线与切世界，以及 IC2 机器特殊槽位。涉及光照绘制时仍检查 Sodium/Iris；它的工作量比修改整个地形网格的 X-Ray 小，但不能免除实际显示验证。

用户最终选择只增加自动吃饭。防误丢、物品高亮、机器声音屏蔽、照明检查、自动补货、容器预览、工具适配及交易助手等均暂不加入，不按此前推荐优先级自动扩展范围。

[inventory]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/systems/modules/misc/InventoryTweaks.java
[highlight]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/systems/modules/render/ItemHighlight.java
[replenish]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/systems/modules/player/AutoReplenish.java
[tooltips]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/systems/modules/render/BetterTooltips.java
[eat]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/systems/modules/player/AutoEat.java
[sound]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/systems/modules/misc/SoundBlocker.java
[light]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/systems/modules/render/LightOverlay.java
[tool]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/systems/modules/player/AutoTool.java
[interact]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/systems/modules/player/NoInteract.java
[walk]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/systems/modules/movement/SafeWalk.java
