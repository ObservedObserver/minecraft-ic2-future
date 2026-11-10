# Meteor Client 26.3-17 功能研究与 NeoForge 子包方案

2026-11-10 实施更新：已按确认范围实现自动钓鱼、自动攻击、自动吃饭及中文菜单，见 [使用说明](../../mods/client-utilities/README.md)与[local1 验收](../verification/client-utilities-local1/README.md)。以下保留原始研究与候选判断，X-Ray 及其他候选仍未迁移。

研究日期：2026-11-10。状态：实现机制已核查，迁移方案待开发。本轮没有创建功能模组、修改游戏玩法或更新交付包。

后续范围确认，2026-11-10：用户从补充候选中只选择自动吃饭。因此首版范围为自动钓鱼、自动攻击、自动吃饭和快捷菜单，其他候选暂不加入。X-Ray 因平衡性和开发成本暂不迁移。见 [补充候选与选择记录](meteor-client-utility-candidates.md)。下文 X-Ray 的机制和验收项保留为研究档案，不属于当前开发范围。

## 结论

建议做一个独立、可选安装的 NeoForge 客户端模组，暂名 `client_utilities`，候选工程目录为 `mods/client-utilities`。已选功能为自动钓鱼、自动攻击、自动吃饭和统一快捷菜单，X-Ray 已由用户暂缓。无需把功能放进 IC2，也不需要迁移整个 Meteor。

自动钓鱼最容易迁移；自动攻击的主体也不复杂，但必须接通当前版本的攻击入口、武器冷却和模组武器识别。X-Ray 工作量最大，需要同时处理原版渲染、Sodium 和 Iris 光影。菜单适合借鉴 Meteor 的操作方式，用自己的中文界面实现。

这些功能可以在客户端发起。钓鱼收获和攻击伤害仍由服务器决定；X-Ray 只能显示客户端已经收到的方块信息。独立子模组不要求服务器安装自身，不等于我们的整个十三模组包可以连接任意原版服务器，也不改变暮色森林目前的专服验证边界。

## 研究对象和证据

| 项目 | 实际核对结果 |
| --- | --- |
| 用户提供文件 | `/Users/observedobserver/Downloads/meteor-client-26.3-17.jar` |
| 文件大小 | 5,082,843 bytes |
| SHA-256 | `9767e91e773ac5dfb27fdd29e5378e1ce41007dedd432db3a4223b3affb62e7f` |
| 模组 ID / 版本 | `meteor-client` / `26.3-17` |
| 运行侧 | `environment: client` |
| 平台要求 | Minecraft `~26.3`、Fabric Loader `>=0.19.5`、Java `>=25` |
| 映射命名空间 | `official` |
| 自报源码提交 | `81448b4b2e3b1bae83df60e836c13109ab2d8a1d` |
| 许可 | `fabric.mod.json` 声明 `GPL-3.0`，JAR 带有 `LICENSE_meteor-client` |

上游可读取到该提交。提交时间为 2026-11-10 00:44 UTC，在本机时区为 2026-11-09，标题为 [Fix shader esp not working correctly - #6779](https://github.com/MeteorDevelopment/meteor-client/commit/81448b4b2e3b1bae83df60e836c13109ab2d8a1d)。本文源码链接全部固定到该版本，不以持续变化的 master 替代用户文件。

本轮交叉核对了 JAR 元数据、主要类的 `javap -p -c -constants` 输出、对应上游源码、本地 Minecraft 26.3 反编译缓存，以及 NeoForge 26.3.0.83 的 sources/userdev JAR。还核对了当前发布锁中的 Sodium 0.9.3-beta.1 实物哈希及几个关键方法签名。

元数据中的提交号不是官方二进制签名。核心方法的字节码与源码相符，不代表已经重建并逐字节验证整个 JAR，也不构成对其全部功能的安全审计。

可复查的输入、文件哈希和核查结果在 [研究证据](../verification/meteor-client-study/README.md) 与 [证据清单](../verification/meteor-client-study/evidence.json)。原始缓存置于忽略目录 `.cache/meteor-research`，不成为新模组的构建依赖。

## 自动钓鱼

### 当前版本的真实流程

入口是 [AutoFish.java][autofish] 的 `onTick(TickEvent.Pre)`。它每个客户端 tick 只检查自己的 `mc.player.fishing`，并运行三个状态：

```text
空闲 → 选竿并抛竿 → 等待咬钩 → 延迟收竿 → 空闲并等待再次抛竿
```

1. 无浮漂时，检查可用钓竿、自动切换和自动抛竿开关。
2. 有浮漂时，若钩住实体就尝试立即收竿；否则等待浮漂进入 `BOBBING`。
3. 通过 [FishingHookAccessor][hook-accessor] 读取浮漂私有字段 `biting`。
4. 发现咬钩后进入收竿倒计时，到时调用 `mc.gameMode.useItem(player, hand)`。
5. 浮漂消失后，经过再次抛竿间隔，继续循环。

这里没有用声音事件识别咬钩。Minecraft 26.3 的 `FishingHook.onSyncedDataUpdated` 会把同步字段 `DATA_BITING` 写入本地 `biting`，因此这是服务端咬钩状态到客户端的同步路径。禁用音效或旁边有人钓鱼，不会像全局水花音效判断那样直接影响这个判据。

Meteor 还通过自己的 `meteor-client.classtweaker` 开放了 `FishingHook.currentState` 和 `FishHookState` 枚举。迁移时不能只复制 `AutoFish.java` 而遗漏字段访问。

### 已核对的选项与细节

| 项目 | 26.3-17 行为 |
| --- | --- |
| 自动切竿 / 防损坏 / 自动抛竿 | 默认都开启 |
| 再次抛竿延迟 | 默认 14 tick |
| 咬钩后收竿延迟 | 默认 6 tick |
| 延迟随机量 | 两项默认都是 0 |
| 选竿范围 | 当前主手、快捷栏 0–8、副手，不搜索普通背包栏 |
| 选竿评分 | 海之眷顾、饵钓、经验修补、耐久四种附魔等级相加 |
| 同分顺序 | 当前快捷栏槽优先，其次其他快捷栏槽，最后副手 |
| 计时 | 每客户端 tick 按估计 TPS / 20 扣减，低 TPS 时等待变长 |

14 和 6 是内部计时参数，不应对外保证动作严格发生在 0.70 秒或 0.30 秒。状态转换、网络和 tick 分支都会影响实际时间。[TickRate][tickrate] 通过时间同步包到达间隔估计服务器 TPS。

源码中有几个值得在我们版本改进的边界：

- 防损坏只排除 `damage == maxDamage - 1`，不是完整的收竿消耗预算。钩实体和落地等场景需要单独处理。
- 注释提到没落水时重抛，但 `handleFishing` 在浮漂持续存在且非 `BOBBING` 时直接等待，没有看到主动超时重抛分支。
- 关闭自动切竿后，选竿仍先找最高分钓竿；若选中别的快捷栏槽，`prepareRod` 会失败，即使手里已有较低分可用竿。这是静态控制流发现，未做运行复现。
- `useRod` 发出使用动作后就推进状态，没有按交互返回结果确认成功。移植版宜等浮漂实体变化或设确认超时，防止延迟、冷却或拒绝造成重复动作。

### NeoForge 迁移方式

以 `ClientTickEvent.Pre/Post` 承接循环，主线程运行状态机。用小范围客户端 Mixin accessor 读取浮漂状态，或只为必要字段增加访问转换。保留 `gameMode.useItem`，让原版处理选槽同步、使用预测和网络包。

建议首版保留主副手、自动抛竿、收竿延迟和低耐久停机。补上浮漂未落水超时、手动切物品暂停、死亡/断线/换世界清理和动作确认。背包满时暂停可做选项，但须说明普通钓鱼战利品先成为世界物品，不能据此保证自动回收全部掉落。以上是候选设计，尚未实现。

## 自动攻击 / 杀戮光环

### 当前版本的真实流程

[KillAura.java][killaura] 也运行在 `TickEvent.Pre`，主要步骤为：

```text
检查是否允许运行 → 收集目标 → 筛选和排序 → 选择武器
→ 安排朝向 → 检查攻击时机 → 调用原版攻击 → 挥手
```

[TargetUtils][targets] 遍历客户端已知的 `entitiesForRendering()`，另加 Meteor 的假玩家列表，按筛选条件收集、排序，再截取目标数。不是全地图搜索，也没有为目标自动加载区块。

过滤项包括自己与相机实体、存活状态、实体类型、范围、可见性与隔墙范围、命名生物、自己驯服的生物、部分中立生物是否敌对、玩家好友，以及幼体/成年规则。

这一版默认目标类型是玩家，默认最大目标数为 1，排序为视角夹角最近；常规范围 4.5，隔墙范围 3.5。它的默认值是 PvP 取向，不适合直接当作我们整合包的刷怪默认值。

攻击本身调用 `mc.gameMode.attack(player, target)`，再执行主手挥动。默认等待 `getAttackStrengthScale(...) >= 1`；可选固定 tick 间隔，默认参数为 11，但该固定间隔模式默认关闭。还可选择换武器、切回原槽、斧破盾、按住左键才攻击、仅准星目标、使用物品时暂停和卡顿时暂停。

“多目标”是一次计时检查后依次对多个实体调用攻击，不是服务端无条件赋予全体目标一次满伤害。Minecraft 26.3 的 `MultiPlayerGameMode.attack` 会同步选槽、发送 `ServerboundAttackPacket`，并重置本地攻击计时。服务端 `handleAttack` 还会检查目标、范围、物品特性和攻击条件。菜单中填了更远范围或隔墙范围，并不保证服务器认可。

### 朝向并非只有一行转头

[Rotations][rotations] 是独立调度器。它将目标 yaw/pitch 排队，在移动包发送前临时设置玩家朝向，发送后恢复，必要时发送额外朝向包。KillAura 的 Always / OnHit / None 依赖该系统。

因此仅复制 KillAura 会缺少朝向生命周期。我们首版可先做真实可见转向，或明确的无自动转向模式。若要保留 Meteor 的服务器朝向与本地视角分离，必须另外设计发包顺序、回调和清理，不能把它写成一个已经可用的选项。

### 对当前整合包的影响

纳米剑必须单独验证。当前 [ItemNanoSaber](../../mods/ic2/src/main/java/ic2/core/item/tool/ItemNanoSaber.java) 继承 IC2 电动工具体系，攻击属性由 [EventHandlerForge](../../mods/ic2/src/main/java/ic2/forge/EventHandlerForge.java) 随开关和电量动态提供。本轮在 IC2 资源及代码中未找到其加入 `minecraft:swords` 的声明。

Meteor 的武器模式用 `ItemTags.SWORDS/AXES/...` 和少数具体物品类判定，并不接受任意“有攻击属性”的模组物品。直接照搬有漏认纳米剑的风险，不能在未运行前断言整个整合环境最终标签一定缺失。

建议我们提供可编辑武器 ID 白名单，显式纳入 `ic2:nano_saber`，读玩家实际攻击冷却，不写死木剑、钻石剑或纳米剑的间隔。仍走正常攻击，让 IC2 自己处理命中耗电、关机和伤害，不由辅助模组直接扣 EU 或直接伤害目标。

目标建议默认只选敌对生物，玩家、村民、宠物及命名生物分别配置。暮色 Boss 需独立验收无敌阶段、多人团队和多部件实体；普通僵尸可攻击不代表九头蛇等目标已经适配。

## 自动吃饭，已选入首版范围

用户从补充功能中只选择这一项。参考固定版本 [AutoEat 源码](https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/systems/modules/player/AutoEat.java)，提供自动选择食物并执行正常进食的能力，不缩短进食时间、不免除食物消耗。当前仅已确认功能范围，尚未实现。

建议实现以下交互，具体默认数值在开发时确定：

- 菜单内独立开关，可配置饥饿阈值与食物排除列表，默认避免消耗金苹果等贵重或有明显副作用的食物。
- 进食期间暂停自动攻击和钓鱼动作，统一管理选槽与使用键，避免两个模块在进食时切回武器或钓竿。
- 进食结束后仅在玩家没有手动改选槽、没有打开界面且环境仍有效时恢复此前动作；钓鱼先重新检查浮漂状态。
- 无可用食物时显示等待原因；关闭模块、死亡、断线和换世界释放本模块持有的输入，不留下持续右键。
- 普通原版食物作为首版基线，模组食物与茶饮按实际食物/消耗组件验证，不宣称所有能右键的物品都可自动食用。

验收要覆盖实际饥饿变化、食物扣除、容器剩余物、主副手冲突、手动切槽，以及三个自动功能同时开启的动作顺序。

## X-Ray，研究保留，当前不迁移

### 它如何让地下矿物可见

[Xray.java][xray] 只是配置与策略中心，实际效果分散在多个渲染挂钩：

| 层面 | 当前实现 |
| --- | --- |
| 保留列表 | 默认 19 种原版矿石，含深板岩矿石、下界金/石英及远古残骸 |
| 背景透明度 | 默认 alpha 25，范围 0–255；0 表示跳过背景绘制 |
| 方块网格 | 原版 `ModelBlockRendererMixin` 调整顶点透明度及半透明材质层 |
| 矿石面 | 调整面剔除，让本来被邻块遮住的矿石表面可绘制 |
| 区段遮挡 | 关闭相应遮挡剔除，防止整段地下场景被判定不可见 |
| 亮度 | 配合环境光事件、Lightmap 及 Sodium 光照挂钩提高可见性 |
| 流体 | 可选择无、水、岩浆、两者；默认两者，不等于所有模组流体 |
| 方块实体 | alpha 为 0 时取消相应方块实体渲染 |
| 刷新 | 开关、保留列表和相关参数变化时调用 `levelExtractor.allChanged()` 重建显示 |

它不修改世界方块，不生成矿石，也没有从服务器索取未发送的真实矿脉。服务端若发送了混淆后的矿石数据，该模块就会根据混淆数据绘制；源码中未发现本功能恢复隐藏真实矿脉的机制。

仅把石头变透明还不够。若矿石面早已在网格生成时剔除，或地下区段被整体裁掉，仍看不见矿石。移植必须把网格、面剔除和区段可见性作为一个完整功能处理。

### Sodium 与 Iris

Meteor 有独立 Sodium Mixin 配置，分别处理 `BlockRenderer.renderModel`、`bufferQuad`、`processQuad`、`AbstractBlockRenderContext.shouldDrawSide`、地形遮挡、光照和流体。半透明模式还调整区块网格任务的排序行为。

本轮对整合包锁定的 Sodium 0.9.3-beta.1 JAR 做了静态签名核对，关键的 `renderModel`、`bufferQuad`、`processQuad` 和 `shouldDrawSide` 存在且与所读入口相符。这只降低了迁移的不确定性，不证明所有注入点、局部变量和实际效果已经兼容。

Meteor 自身在 `IrisApi.isShaderPackInUse()` 为真时，把受 X-Ray 影响的背景 alpha 强制改为 0，菜单也显示说明。也就是说，启用光影时采用完全隐藏背景的办法，而非维持半透明石头。我们的候选默认方案应如实采用这个分支，不承诺光影中同样可用的透明度滑杆。[X-Ray 源码][xray]、[Sodium 方块挂钩][sodium-block]。

对我们版本的建议：

- 第一阶段先完成真正的完全隐藏背景模式，并在原版、Sodium、Sodium + Iris/Complementary 三条路径验证。
- 无光影的半透明背景列为后续项，需另验 OIT、透明排序、液体和性能。
- 在独立配置里提供 IC2 铅/锡/铀六种矿石预设，并允许按注册 ID 增删暮色矿物；不修改已有 Complementary 六矿石发光方案。
- IC2 气体、蒸馏水等不能统称为水套用原版流体规则。应保留原行为，必要时单列过滤项。
- 工作线程生成网格时读不可变配置快照；切换参数统一安排重建，避免逐方块访问可变菜单集合。
- 开启光影或资源重载后需要重新确认当前渲染模式，关闭 X-Ray 必须恢复正常地形、亮度和剔除。

ESP 矿石方框可以作为另外一个功能，但它不等于上述 X-Ray，不应用方框完成来宣称地形透视已经移植。

## 内置快捷菜单

Meteor 的默认入口是右 Shift，见 [KeyBinds][keybinds]。菜单按分类显示模块，左键切换、右键进入设置；支持搜索模块和设置、收藏、独立快捷键、按住/释放操作和配置保存，见 [ModulesScreen][menu] 与 [ModuleScreen][module-screen]。

底层 [Module][module] 统一管理设置、启停回调和事件订阅，[Modules][modules] 管理模块集合、快捷键及进出世界。启用时订阅事件，关闭时取消订阅。其配置会保存 `active`，进入世界还会重新激活已启用模块，因此不能把 Meteor 描述成“每次重进游戏都默认关闭”。

首版已选定三个自动功能，其他候选暂不加入。不需要搬入整套主题、字体、脚本、账号、代理、Discord、Baritone 和其他战斗模块。建议保留相近操作习惯，使用一个紧凑中文窗口：

```text
辅助功能                               搜索…    全部关闭
生活        自动钓鱼       [关]         设置
生活        自动吃饭       [关]         设置
战斗        自动攻击       [关]         设置

选中功能的参数、独立快捷键、暂停原因在同一窗口显示
```

候选交互约定：

- 右 Shift 打开菜单，允许在原版按键设置中修改。避免默认占用已知冲突的 B，以及盾构机的 F7/F8；右 Shift 是否与其他按键冲突仍须实机检查。
- 显式开关与设置按钮，兼容左键开关、右键设置；每个功能各有可选独立快捷键。
- HUD 显示启用列表，并区分“启用但等待”和“正在动作”，例如“钓鱼：等待咬钩”“攻击：无可用武器”。
- 设置持久化，三个自动功能的运行状态建议进世界后手动开启。与 Meteor 的自动恢复行为不同，这是本项目候选默认值。
- 聊天、容器与设置界面打开时暂停动作，关闭界面后由统一策略恢复；失焦是否允许后台钓鱼单列选项。死亡、断线、换世界清空目标和未完成动作。
- 三个自动功能统一使用/攻击/选槽调度。建议进食期间暂停攻击与钓鱼，其他时候战斗优先于钓鱼；恢复前重新检查手持物、玩家手动输入和浮漂，不能盲目恢复旧槽号。
- 菜单拟用非暂停 Screen，打开菜单时动作暂停由本模组显式处理，避免单人和多人行为不同。

这是交互草案，尚无可运行界面或用户确认的最终美术。

## 独立子模组的工程边界

| 组成 | 迁移策略 |
| --- | --- |
| Fabric 客户端入口 | 改为 NeoForge 客户端初始化，避免专服加载客户端类 |
| Orbit 事件系统 | 三个功能用 NeoForge 事件和少量专用回调即可，无需整体引入 |
| tick | 锁定版已有 `ClientTickEvent.Pre/Post` |
| 按键 | 锁定版已有 `RegisterKeyMappingsEvent`，处理菜单输入上下文 |
| HUD | 锁定版已有 `RegisterGuiLayersEvent`，跟随 26.3 的界面提取/绘制接口 |
| 浮漂私有字段 | 最小 Mixin accessor / 必要访问转换 |
| 使用与攻击 | 原版 `MultiPlayerGameMode` 入口，保留 NeoForge 对正常游戏行为的处理 |
| 渲染 | 原版和 Sodium 分开适配，Iris API 仅在实际存在时访问 |
| 配置 | 独立本地配置及版本迁移；按键、参数与运行中状态分开 |
| 模组互通 | 按注册 ID 做可选预设，不直接依赖 IC2 内部类 |

当前候选模块结构为 `ClientUtilities`、`FeatureManager`、`ActionCoordinator`、`AutoFishFeature`、`AutoAttackFeature`、`AutoEatFeature`、`UtilitiesScreen`、`FeatureHud`、`ClientConfig`。`XrayFeature` 已随范围调整移出候选。这里是职责划分，没有创建对应文件。

独立可选子包应能移除自身 JAR 后继续打开原存档，不增加世界方块、物品或服务器保存数据。开发后再接入 `./dev` 构建入口、最终包和安装说明；本轮不更新 `pack/mods.lock.json`。

若直接移植 Meteor 的代码，建议将该独立工程按 GPL-3.0 路线维护，保留原作者和修改记录，交付时同时提供对应源码及构建材料。不能复制代码后沿用其他本地模组的 `All Rights Reserved` 声明。具体再分发内容应按 [GPLv3 原文](https://www.gnu.org/licenses/gpl) 核对；独立目录只是工程组织，不自动决定与其他代码的许可关系。

## 建议开发顺序和验收

1. 建立客户端模组、菜单、快捷键、配置与统一启停。先验证单人、LAN 和服务端未安装该辅助模组的连接行为。
2. 自动钓鱼。覆盖主副手、低耐久、多人同时钓鱼、非水落点、浮漂丢失、低 TPS、手动切换及重连。
3. 自动攻击。先做敌对生物单目标和正常冷却，再做可配置目标/多目标。验证纳米剑开关、电量、攻速变化、命中耗电、使用物品冲突和暮色特殊实体。
4. 自动吃饭。验证食物选择、正常进食及消耗、玩家主动打断、无食物提示和三个功能的动作协调；其他候选不加入。
5. 最终整合包验收。Windows 为用户平台，验证中文 UI、键位冲突、完整十三模组、切维度、资源重载和保存重启后配置。

| 场景 | 必须核对的外部结果 |
| --- | --- |
| 钓鱼真实网络循环 | 只响应自己的咬钩；收获存在；一轮只收一次；不会无休止切竿或抛收 |
| 攻击真实网络入口 | 目标血量、命中间隔、宠物/玩家过滤和纳米剑耗电符合配置 |
| 自动吃饭真实使用入口 | 正常进食时间、饥饿恢复和物品消耗；打断后不粘住使用键，不覆盖玩家手动选槽 |
| 自动功能同时开启 | 不因互抢选槽导致收竿、挥拳、丢失用户选择或错误恢复 |
| 原版渲染，无 Sodium | 地下矿面完整，开关后恢复，资源重载无残留 |
| Sodium，无光影 | 隐藏和拟支持的透明模式分别检查，区段边界与流体正常 |
| Sodium + Iris + Complementary | 背景完全隐藏模式有效，开关光影和切维度后恢复正确 |
| 原版 OIT 开 / 关 | 渲染路径变化不破坏 X-Ray；半透明模式尤其单测 |
| 完整包交互 | 小地图、JEI、背包整理、盾构机 F7/F8、暮色天气及 Boss 场景 |
| 重启与卸载 | 参数保存正确，自动动作不会意外恢复，原世界可正常打开 |

状态机、过滤和动作调度可做单元测试。渲染、键盘和网络必须用真实客户端验证，服务端 GameTest 不能替代这些入口。上述是未来验收计划，本轮没有运行这些游戏测试。

[autofish]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/systems/modules/player/AutoFish.java
[hook-accessor]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/mixin/FishingHookAccessor.java
[tickrate]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/utils/world/TickRate.java
[killaura]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/systems/modules/combat/KillAura.java
[targets]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/utils/entity/TargetUtils.java
[rotations]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/utils/player/Rotations.java
[xray]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/systems/modules/render/Xray.java
[sodium-block]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/mixin/sodium/SodiumBlockRendererMixin.java
[keybinds]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/utils/misc/input/KeyBinds.java
[menu]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/gui/screens/ModulesScreen.java
[module-screen]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/gui/screens/ModuleScreen.java
[module]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/systems/modules/Module.java
[modules]: https://github.com/MeteorDevelopment/meteor-client/blob/81448b4b2e3b1bae83df60e836c13109ab2d8a1d/src/main/java/meteordevelopment/meteorclient/systems/modules/Modules.java
