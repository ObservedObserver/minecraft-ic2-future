# 制式卡宾枪 local6：生存内测

2026-11-12。在 local5 的单枪手感基础上增加制造、预装弹匣、慢速手装、漏斗补给和维修。MC 原生手臂、原有枪声、伤害、射速和 44／56 tick 换弹保持。仍独立交付，未加入正式十四模组包。

[使用与配方](../../../mods/firearms/README.md) · [生存规则](../../design/firearms-survival-beta.md) · [逐颗装弹预览](manual-loading.mp4) · [枪械工作台](bench.png) · [快速装弹台](loader.png)

预览是最终生产 JAR 客户端按游戏 tick 抽帧的无声视频，20 FPS，没有补帧；不能代表完整渲染帧率。两类工作台采用本项目原创像素资产。手动装弹使用当前玩家原生手臂，一侧持匣、另一侧取弹压入，每完成一次服务端周期才扣一发。

## 已实现的生存循环

- 三组件加一颗燧石在枪械工作台组装，枪及组件不含木板。工作台本身使用原版工作台。
- 八项普通配方及原版配方书发现规则；最终组枪／维修由专用界面完成。真实配方管理器测试发现旧三铁弹匣会匹配原版铁桶，改为两铁一铜后验证实际输出。
- 主手持匣长按右键，每 12 tick 一颗；第一颗也要完整等待，反复点击不能加速。松开、切换或开菜单终止未完成的一颗；满匣或弹药用尽自动停止。
- 快速装弹台凑足缺额后 10 tick 装满；不足时等待，按钮可立即补入现有弹药。顶部弹药、水平侧面弹匣、底部成品，原版漏斗实测。满输出不消费材料，不复制弹药。
- 2,000 发耐久，服务端实际开火才磨损；耗尽停火但保留枪。枪加维修包恢复 500，保留名称、余弹和插匣状态。
- 两种工作台库存及加工进度保存，拆除掉出物资。无电力、常载、复杂工业等级或新增枪种。

## 验证证据

| 范围 | 结果与证据 |
| --- | --- |
| 最终 JAR 服务端 | [46 项原生 GameTest](packaged-gametest.xml)：原有 20 项 + 新增 26 项，全部通过 |
| 实际配方 | 八项均经原版配方管理器匹配并核对输出；枪只能在工作台组装；配方书覆盖检查见 [输出](recipe-discovery-output.txt) |
| 新增规则 | 燧石缺失／木板替代拒绝、满输出拒绝、维修组件保留／上限／健康枪拒绝、末发耗尽保留枪、拒绝射击不磨损、旧枪默认满耐久 |
| 补弹与漏斗 | 自动满匣、等待凑满、按钮半匣、已满匣、输入最终重查、错误侧面拒绝、事务回滚、原生上下侧漏斗实际传输、拆除掉落守恒 |
| 客户端生存操作 | [记录](survival-client-results.json)：实际菜单按钮、Shift 取成品、维修、原生右键连点与长按、漏斗、损坏枪停火 |
| 手装声音与时序 | [每次实际播放](manual-loading-sounds.json)与 [客户端记录](manual-loading-observations.json)，装入间隔 12 tick，余弹与散弹药合计不变 |
| 保存重启 | [独立 JVM 重进](restart-results.json)，对照耗尽枪、维修后的名称／余弹、两台库存与成品漏斗；先读取保存结果，再做新的测试布置 |
| 原有射击与换弹 | [实机结果](motion-client-results.json)：60 FPS 腰射、30 FPS 瞄准、声音次数、回弹归零、空仓／战术／左手换弹、暂停后释放输入 |
| 原生手臂 | [持枪专项](arms-client-results.json)：普通／纤细、左右手、独立袖子、隐身、取消事件，并检查不对称皮肤实际截图颜色；[手装专项](manual-arms-results.json)另覆盖宽／窄和左右手 |
| 数值与产物 | [5441 次采样断言](motion-test-output.txt)检查原有弹簧和换弹轨迹；[产物对照](artifact.json)确认枪声、枪械几何、后坐与换弹类沿用 local5 字节；[资源重生成](asset-rebuild.json)无差异 |

测试和观察探针独立打包，不进入生产 JAR。隔离验证使用离线测试身份，日志中的 Realms 身份校验失败不作为在线账号或远程联机验证。制作中曾出现观察夹具错误：重启对照误把临时靶牛引用当成玩家持久状态；手装观察沿用仅识别持枪的事件筛选，得到空记录。分别改为核对玩家物品与工作台数据、同时观察弹匣后，重新执行通过。另一次先运行了清场测试、随后误执行旧场景重启对照，因工作台已移除而报错；按文档顺序重新布置、保存、退出、重进后通过。并未将这些初次失败算作通过。

## 复现

```sh
export JAVA_HOME="$PWD/.local/logistics-art/runtime/jre.bundle/Contents/Home"
./dev gradle firearms build gameTestJar runtimeManifest
python3 docs/verification/carbine-local6/final_jar_test.py
python3 docs/verification/carbine-local6/client.py start
python3 docs/verification/carbine-local6/verify_motion.py
python3 docs/verification/carbine-local6/verify_manual_arms.py
python3 docs/verification/carbine-local6/verify_survival.py
# 等待上述客户端正常保存退出，再启动同一世界。
python3 docs/verification/carbine-local6/client.py start
python3 docs/verification/carbine-local6/verify_restart.py
python3 docs/verification/carbine-local6/verify_arms.py
python3 docs/verification/carbine-local6/check_artifact.py
```

不要同时启动两个使用同一测试世界的客户端；不要在重启对照之前运行 setup 或其他重置玩家物品的测试。`verify_survival.py` 和 `verify_arms.py` 最后正常保存退出。以上是本机 macOS 入口，测试键盘由原生游戏输入分发注入，不等同于 Windows 操作系统物理输入。

## 产物

`firearms-neoforge-26.3.0-local.6.jar`，193,166 字节。SHA-256：`bdd98a0035bb497e7d067873892ec184e9fad880e53e2f107235a6fca5b07928`。

生产 JAR 与实际客户端、原生测试服加载副本一致。原有 assets（除增加文案的语言文件外）和枪械几何／后坐／换弹时间类共 30 项字节不变，详情见产物对照。安装时退出游戏、移出旧 firearms JAR，将本版复制到实例 mods；不需要运行安装脚本。

## 内测边界

Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25；协议 3，联机两端需要 local6。当前未验证真实远程多人、Windows、光影与十四模组完整组合；第三人称没有同步逐发压弹或换弹动画。正常保存重启通过，不承诺异常断电时多个存档文件原子写盘。

枪声使用已有用户本地提供素材，沿用 local4 来源与权利说明，仅用于当前本地试玩。这里的动作和参数是本项目调校，不宣称 GTA 原版动作数据。正式发布锁、完整包和 LAN 下载首页未修改。
