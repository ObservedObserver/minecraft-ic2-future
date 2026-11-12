# 制式卡宾枪 local8：铜色弹药与分件合成

2026-11-12。按用户要求降低子弹的亮黄色，参考当前 MC 铜锭配色，并将普通弹药拆成弹壳、弹头和火药份。钻石弹头留待后续设计，本轮不增加弹种或修改伤害。

![实际游戏中的铜锭和弹药组件](copper-components.png)

图中从左到右为原版铜锭、铜弹壳、普通弹头、火药份、标准步枪弹。截图来自实际生产 JAR 客户端，无光影或后期。另见 [手持成品弹](round-held.png)、[合成界面](round-assembly.png)、[逐颗压弹](manual-loading.mp4)及[配方与扩展边界](../../design/firearms-ammunition/standard-round.md)。

## 实现

- 两铜锭合成 64 铜弹壳；铜锭＋铁锭合成 32 普通弹头；一火药合成 32 火药份；三种组件各一合成一发标准步枪弹。所有合成都使用原版合成与配方书，普通配方总数为 11。
- 弹壳使用两铜批量配方，避开原版一铜拆九铜粒。删除旧原材料直接合成弹药的捷径；成品 ID `firearms:rifle_round` 保留，已有弹药与弹匣可继续用。
- 用原版铜锭的红棕中间调、深棕阴影和浅铜高光，取样记录见 [参考](copper-reference.json)。八棱弹壳和弹头区分底缘、收口与头部，普通弹头底部呈铁灰；手持比例缩小。
- 同步散装弹匣顶部、手装压弹和装弹台弹药配色。手装用独立 `magazine_loading.png`，不改变原枪械贴图或原生手臂。其他工作台黄铜扣件保持。
- 原料不能直接装进弹匣或自动装弹台。标准弹配方只接受普通弹头，钻石不会被错误当作普通弹头消费。后续多弹种仍需设计弹匣类型记录和命中行为，当前没有混装能力。

## 验证

- [51 项最终 JAR 原生测试](packaged-gametest.xml)通过：原有 48 项，加组件实际配方／保留铜粒、严格组装／拒绝旧捷径和钻石替代、原料拒绝装填三项；原有实际配方用例同步改为分件合成。
- [原生客户端合成](native-crafting-results.json)：向真实原版合成菜单放入三组各 32 个组件，通过客户端 Shift 取出成品；最终背包恰好 32 发、合成输入与输出均空。不是直接给予成品代替合成测试。
- [完整生存操作](survival-client-results.json)：组枪、维修、慢装、原版漏斗、耗尽停火、保存均通过。手装每次服务端间隔为 12 tick，见 [结算记录](manual-server-credits.json)。
- [新 JVM 重进](restart-results.json)：保留玩家的 19 个弹壳、11 颗弹头、7 份火药，以及枪的磨损／余弹、工作台和漏斗库存、维修后的名称。
- [配方书覆盖](recipe-discovery-output.txt)检查通过；[资源重生成](asset-check.json)无差异。
- [产物对照](artifact.json)：既有生产类仅注册／协议入口、手装渲染贴图入口、手装弹药几何变化。枪械后坐、换弹、原生手臂、服务端射击、耐久、库存加工类与声音、枪械贴图保留；原有 data 除标准弹配方与其发现规则外逐字节一致。

首轮实机中旧式长方截面的成品弹手持偏大，最终改成八棱截面并缩小，再重新构建、执行全部 51 项测试和客户端流程。检查原版资源时提前发现一铜锭配方会冲突，最终使用两铜锭批量方案，不以自定义配方优先级覆盖原版铜粒。

## 复现

```sh
export JAVA_HOME="$PWD/.local/logistics-art/runtime/jre.bundle/Contents/Home"
python3 mods/firearms/art/build_assets.py
./dev gradle firearms build gameTestJar runtimeManifest
python3 docs/verification/carbine-local8/final_jar_test.py
python3 docs/verification/carbine-local8/client.py start
python3 docs/verification/carbine-local8/verify_ammunition.py
python3 docs/verification/carbine-local8/verify_survival.py
# 等待正常退出，再打开同一测试世界；对照前不运行 setup。
python3 docs/verification/carbine-local8/client.py start
python3 docs/verification/carbine-local8/verify_restart.py
python3 docs/verification/carbine-local8/client.py quit
python3 docs/verification/carbine-local8/check_artifact.py
```

## 边界

Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25，协议 5，联机两端需更新。当前为独立本地内测，不改正式十四模组包、发布锁或 LAN 首页。Windows、真实远程多人、光影整包未验；金属观感由像素明暗和原生光照实现，没有新增 PBR 材质。逐发视频是按游戏 tick 抽帧的 20 FPS 无声片段。

## 本地交付

产物 `output/firearms-local8/firearms-neoforge-26.3.0-local.8.jar`，256,768 字节，复制件与测试 JAR 一致。SHA-256：`25cf63837982fa971ae2b476b75b0c6a5e614844c08fecfd545354c818ca23a0`。同目录含中文使用说明。

最终客户端日志见 [实机流程](client-log.txt)和[保存重进](restart-client-log.txt)。离线测试账号的 Realms 登录失败不影响本地流程，不据此声称在线联机已验证。
