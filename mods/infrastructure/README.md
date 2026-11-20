# IC2 Infrastructure

可选安装的 IC2 基建工业扩展，包含模块化盾构机、TNT 爆破矿机和高速分拣漏斗。后续工程载具在此项目中扩展。当前版本 `26.3.0-local.8`，依赖本仓库维护的 IC2 Refactored local29 或更新版本，运行环境为 Minecraft 26.3、NeoForge 26.3.0.83、Java 25。

## 安装与存档

同时安装新版 IC2 和 `ic2-infrastructure-26.3.0-local.8.jar`。不想使用基建载具时，可以省略扩展 JAR，IC2 可独立运行。多人游戏的服务端与客户端均须安装扩展。缺少 IC2 或仍使用内置盾构机的 local28 时，加载器会提示依赖不满足。

本次按用户确认不做旧盾构机迁移。旧 `ic2:boring_*` 物品、车辆及车内库存不会转换到新扩展；IC2 其他物品、机器与数据不改名、不迁移。已有普通方块管壁保留。需要保留旧车内的 IC2 电池、钻头、矿物或建材时，先用旧版本取出。以后卸载扩展也会移除扩展的车辆、模块及车内物资。

本轮将盾构机注册到 `ic2_infrastructure` 命名空间，具有独立的创造模式分类、配方、中文／英文文本、按键、网络、实体、菜单及配置。没有把 IC2 本体打进扩展 JAR，也不要求 IC2 反向依赖扩展。

## 高级漏斗分拣线

原版漏斗加一个 IC2 电动马达合成高级漏斗。再加一个 IC2 电路板和一个比较器可升级为高级智能漏斗。两种漏斗都免接 EU，每 4 个游戏 tick 可收、送各 8 件。

把上排高级漏斗的漏嘴全朝向末端箱子，下排智能漏斗紧贴主线、漏嘴朝各自的分类箱。右击智能漏斗，在侧盒对应的「只收此物品」槽放一件样品。按物品 ID 匹配，带名称、附魔或电量的货物保留自己的数据。样品可拿回，空样品的分拣口让主线直行。

分类箱装满时，匹配货先积存在智能漏斗里，再留在正上方的高级漏斗。其他种类只要有空槽仍可经过。给分拣口红石信号也会留住匹配货，清空箱子或解除信号后会自动恢复。空主线可休眠，堵塞状态最长每 32 tick 重试一次。[搭建图与规则](../../docs/design/advanced-hoppers.md) · [密集铺设与整包验证](../../docs/verification/advanced-hoppers-local5/README.md)

## 盾构机实体处理更新

local3 让掉落物和经验球不再挡车；普通生物挡住施工或前进行走时停车并按原生伤害规则攻击，离开或死亡后继续。玩家、驯服／有主动物、命名生物仍停车保护，基岩仍不可挖。默认每 10 tick 最多一次、4 点基础伤害、每次成功攻击 20 EU。详见[行为与配置](../../docs/design/boring-contact.md)及[验证](../../docs/verification/boring-contact-local3/README.md)。

## 爆破矿机

local8 在发现方向错误或紧接同类轨道的单格断口时拒绝组装。控制端显示已锁定尺寸、滑座移动状态及可定位故障的原因、坐标和方块。

local7 修复雪地开采。活动横梁和悬挂机身可越过无碰撞的单层积雪。开挖面上的积雪与雪块按钻石铲规则产出雪球。

local4 跳过基岩继续清理缝隙和下方普通方块，新增定向自动出货与默认关闭的废料样本清单。独立矿机隐藏轨道安装槽，界面拆分为开采／出货两页。旧库存、TNT 额度和进度保留；旧机器默认关闭新出货与丢弃功能。见 [local4 验证](../../docs/verification/quarry-operations-local4/README.md)。

local2 增加独立 3×3 开挖和玩家搭建矩形轨道逐层开挖，消耗 TNT 与 EU，正常收集产物。复用吸水与冷凝插盒，支持漏斗补 TNT、底部取货、缺料／满仓等待及保存重启。搭建示意、首版数值和边界见[爆破矿机使用说明](../../docs/design/blast-quarry/implementation.md)，实机与最终 JAR 检查见[local2 验证](../../docs/verification/blast-quarry-local2/README.md)。

## 盾构机

完整沿用原 local28 玩法，见[盾构机使用与实现](../../docs/design/tunnel-boring-implementation.md)。车身保持原尺寸，盾头支持 3／4／5／7 格；电池、电钻仍使用 IC2 物品。保留独立货仓和管壁材料仓、三档速度、盾头耐久、补壁及有人自动驾驶。

潜行右击装配，右击驾驶。W 前进，S 取消自动并倒车，F7 切换自动驾驶，F8 停车装配。自动驾驶必须有所有者在座，界面、失焦、下车或施工失败后关闭，普通生物接触处理期间保持等待，补料不会自行重启。不常载、不寻路。

试玩数值位于 `config/ic2_infrastructure-local.toml` 的 `balance.boringMachine`，修改后重启。旧 IC2 配置中的盾构机自定义值不自动复制；默认数值与 local28 相同。

## 开发

```sh
./dev build infrastructure -- --offline
./dev gametest infrastructure -- --offline
./dev client infrastructure
python3 tools/blast_quarry_assets.py check
python3 tools/blast_quarry_runtime_assets.py check
python3 tools/tunnel_boring_assets.py check
python3 tools/tunnel_boring_runtime_assets.py check
python3 tools/recipe_discovery.py check
```

首次构建移除 `--offline`。`./dev` 先构建当前 IC2，再以该精确版本的 JAR 作为依赖构建扩展。独立 Gradle 工程直接构建前，须先执行 `./dev build ic2`；不要随意引用旧版缓存 JAR。

- `src/main/java/dev/ic2/infrastructure`：模组注册、配置及载具实现。
- `src/gameTest`：独立测试模组，不进入生产 JAR。
- `art/blast-quarry`：已接受的爆破矿机和轨道美术源。
- `art/tunnel-boring`：定稿建模源；生成器输出本模组运行资源。
- `build/libs/ic2-infrastructure-<version>.jar`：生产 JAR。

新增载具拥有自己的实体、配方与资源，公共注册和配置放在模组根包；不提前增加尚无实际用途的通用载具框架。依赖 IC2 的现有电力 API、物品及燃料行为，当前只承诺本仓库维护版本兼容。

拆分验证、产物和存档边界见[验证记录](../../docs/verification/infrastructure-local1/README.md)。来源和许可见 [NOTICE](NOTICE.md) 与 [LICENSE](LICENSE)。
