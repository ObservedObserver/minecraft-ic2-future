# 盾构机 local28 仓库、Tab 与自动驾驶验证

2026-11-05。基线为 2026-11-05, chore(release): package and host boring machine local27，定位 bfb86c82；开工 main 工作区干净。用户明确授权本轮实现、完整测试、重新完整打包并更新局域网。潜影盒自动打包仅未来计划。

## 最终行为

见[玩家说明](使用说明.md)与[实现](../../design/tunnel-boring-implementation.md)。保留右击驾驶、潜行右击装配、F8 停车装配的入口，内部增加整车装配／核心货仓／管壁材料三个 Tab，每页 27 槽。基础货仓 54 格、后位扩展后总计 108 格，普通／扩容管壁模块独立 27／54 格。新扩容模块由 6 钢板、2 箱子与普通模块合成，包含配方书发现资源；外观复用原已定稿管壁模块，没有修改车身或盾头几何。

材料选择单独保存，耗尽不清除；样本不能取得、拖拽或 Shift 转移。相同 ID／组件的回收建材优先回补管壁仓，其他产物及溢出回收进入货仓。施工只扣独立备料，不再扣货仓。旧槽编号保留，旧库存按版本一次迁移；新增槽号超过 127，原生整数保存覆盖到 169。卸模块、扩容降级保护会阻止隐藏非空库存。

装配页勾选后登车，或坐上车按 F7，启动自动直行。S 取消自动后倒车，F8 停车装配。保留所有者、有效乘员、输入租约、界面与失焦保护；中性按键心跳可以维持自动驾驶，失焦发送的显式停止不能当作中性心跳。所有施工失败和途中受阻均关闭自动，补货／回焦后不重启；自动驾驶和待启动勾选不保存。没有寻路、常载或无人施工。

## 原生与构建验证

| 检查 | 本轮结果 |
| --- | --- |
| 完整源码构建 | `./dev build ic2 -- --offline` 通过 |
| JUnit | 12 项，0 失败，本目录 TEST XML |
| 盾构专项 | 源码 70 项通过；最终精确生产 JAR 同组 70 项通过，[XML](gametest-final-jar.xml) |
| 全量 IC2 | 721 项，0 失败，[XML](gametest-full.xml) |
| 资源与仓库 | `./dev check` 通过，11,277 JSON；配方发现 IC2 +136；两套盾构资源 check 通过 |

新增 17 项 GameTests。覆盖容量、独立仓扣料、耗尽／补料选择、降级和卸模块保护、所有容器输入类型对隐藏页的拒绝、样本不可复制、Shift 按当前页转移、旧组件精确迁移、最大槽号保存、无人按 W 的连续自动行驶、租约过期和倒车取消、满仓／缺料／破头／缺电／缺装备／障碍停机、下车／原菜单入口与勾选登车、状态入口。原 53 项保持事务、连续行走、保护事件、掉落后复核和水域施工覆盖；旧共享货仓供料断言按本次明确授权改为独立备料仓，未放宽无复制／丢失断言。

首次全量再次遇到既有 `WirelessLoadingGameTests.sameChunkOwnersSurviveValidationAndReleaseIndependently` 的最后原生区块票据断言失败，[原报告](gametest-full-first.xml)。该项[独立复核](loading-isolated.xml)和随后同源码的完整 721 项均通过。与 local27 记录一致，尚未定位当次并发／区块状态来源。本轮没有修改无线源码、该用例或断言，也没有跳过测试。

## 完整十一模组客户端

macOS ARM64，Minecraft 26.3／NeoForge 26.3.0.83／Java 25。候选 IC2 local28 与 local27 包的另外十个 JAR，包含 Iris／Sodium／JEI／IPN／暮色；未启用光影。临时探针不进入交付包。

先用精确 local27 JAR 创建旧车并正常保存退出 JVM，旧建材槽 12 砖、货仓 64 砖、带名称的 5 砖、旧最后货仓槽 41 钻石。改用 local28 后，76 普通砖一次迁入独立管壁仓，带名称物品与钻石保持原样，UUID 和 EU 一致；[旧记录](legacy-before.json)、[升级后](upgraded.json)。

三个 Tab／分页／管壁模式／自动勾选／驾驶／停机提示使用真实 Screen 鼠标事件，物品取放与样本选择走真实容器网络。F7／F8 通过原生 KeyMapping 点击进入生产客户端处理器和生产网络；测试没有直接给服务器设置驾驶指令，也没有持续模拟 W。SDL 原生置前与最小化分别测试窗口焦点和失焦；[按键状态](controls-after-auto.json)记录 W／S 均未按住。

32 砖在完整衬砌模式下连续前进两格，磨损 18，余料归零后自动关闭并显示缺料。补入 64 砖后位置不变，F7 才恢复；再次 F7 在小数位置停住。最小化窗口关闭自动，恢复窗口仍停机。装满 108 格货仓后自动关闭并显示满仓，点击状态进入核心货仓页。原始 `auto-*.json`、`refill-stays-stopped.json`、`refocus-stays-stopped.json` 和 `warning-opens-cargo.json` 可逐项核对。

在另一次自动行驶的 11/40 tick 处用 F7 停止，再 F8 打开界面并退出完整 JVM。重启后位置 `(0.5,101,-2.775)`、整数锚点、已付费行走进度、全部 170 个实物槽、材料选择、EU／电池、档位和耐久逐项一致，仍停机、无驾驶者；[保存前](before-restart.json)、[重启后](after-restart.json)。第二页末槽的 31 木板同样保留；[重载截图](reloaded-lining-page-two.png)。

![整车装配](assembly-tab.png)

[货仓第二页](cargo-tab-page-two.png) · [管壁材料](lining-tab.png) · [管壁第二页](lining-tab-page-two.png) · [缺料停机 HUD](auto-material-stop-hud.png)

探针调试中修正了 26.3 SDL 鼠标左键编号、物品 toString 的命名空间以及不在行走中时无须持久化的空闲计时断言；这些是验证工具问题，没有为通过测试改变生产行为。首次全量失败保留如上。日志仍有既有 OnlyIn、logoFile、离线 Realms、Xaero 版本检查和暮色退出 configuration 排队回包警告／异常，未宣称零错误日志。

## 复现

```sh
export JAVA_HOME=/path/to/jdk-25
./dev check
./dev build ic2 -- --offline
./dev test ic2 -- --offline
./dev gametest ic2 -- --offline '-Pic2TestFilter=ic2:boringmachinegametests.*'
./dev gametest ic2 -- --offline
./dev gradle ic2 liningRuntimeManifest --offline --no-configuration-cache \
  -I "$PWD/docs/verification/boring-storage-local28/runtime.init.gradle" \
  -Dlining.runtime.output="$PWD/.local/boring-storage/runtime.json"
python3 docs/verification/boring-storage-local28/jar-tests.py
python3 docs/verification/boring-storage-local28/client-test.py
```

客户端脚本使用 local27 旧包做旧存档对照及收集另外十个固定 JAR。运行、世界和完整日志都在忽略的 `.local/boring-storage`。没有操作玩家存档或停止其他 session 的服务。

## 边界

Windows 原生、启用光影、多人长期负载及异常崩溃原子性未实测。完整包仍受暮色已知独立专服问题限制。正常升级保持旧物品；新版扩容存档不能降回不认识新增槽位的旧版 JAR。未来的潜影盒自动打包尚未实现。

## 完整包与 LAN 交付

源码提交为 2026-11-05, feat(ic2): add tabbed boring storage and attended auto drive。完整包 `Minecraft26.3-Mods-Boring-local28.zip`，52,832,937 字节，SHA-256 `c73201aad8f05774bb898fdd9d86994fdf7626c60a13d51c3e40f385d8c670ce`。IC2 JAR 为 9,173,852 字节，SHA-256 `630d1b792d9a41d0bb190f3c9a9337ade4923bd517d4931dbcf450cc65ae42cb`；与最终 JAR GameTest 和客户端加载的文件一致。[产物](artifact.json)、[打包结果](release.json)。

其他十个 JAR 与 local27 逐字节一致。ZIP 完整性、11 个内部 JAR 哈希、内部 SHA256SUMS、中文路径干净解压并复制全部 JAR、`./dev verify-release` 均通过。没有测试探针、脚本安装器、游戏本体或玩家存档，保留原许可。当前锁更新，local27 锁原样归档 `pack/history/mods-boring-local27.lock.json`；历史 ZIP 未改。

复用监听 PID 35428 的 `192.168.1.6:8778`，硬链接新 ZIP 到 `.local/packaging-lan/public` 并原子更新首页和校验文件。通过 LAN IP、关闭代理完整 HTTP GET 52,832,937 字节，200 且 SHA-256 与交付一致。首页／物流单独 JAR／校验文件也均 200；[下载记录](download.json)、[页面](index.html)。[局域网首页](http://192.168.1.6:8778/)将最新完整包置顶，提供服务的 Mac 须开机联网；没有修改路由器、防火墙或公网映射。仅本机经 LAN 地址取回，未在 Windows 对端操作。
