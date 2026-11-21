# 11 月 21 日综合试玩包修订 5

`Minecraft26.3-Mods-Playtest-2026-11-21-r5.zip` 适用于 Minecraft Java 版 26.3、NeoForge 26.3.0.83、Java 25。退出游戏，移出各模组的旧版 JAR，再复制包内 `mods` 目录的全部 15 个 JAR。联机两端使用同一套包。[局域网下载](http://192.168.1.6:8778/) · [发布锁](../../../pack/mods.lock.json)

## 电动分拣机

- 点击要取料那一行的方向选择按钮，该行会显示 D。输入面只吸取符合样品的物品，其余五面分别按自己的白名单输出。空行禁用传输。
- 输出数量达到样品数量时才开始发货，每面每刻最多 1 件，每件扣 20 EU。目标装满时暂停，腾出空间后继续当前批次。
- 旧存档保留样品、缓冲库存和 D 方向。D 在新版本代表输入面，旧线路升级后请重新确认方向和白名单。

## 合并与实机验收

把基于 local17 的分拣 PR 合并到 local36，构建 local37。编译用修订 4 随包的 IC2 源码快照，保留已随包发布的群系和纳米剑改动。构建前后核对了 JAR 内条目，变化集中在分拣、相关测试、语言和版本元数据。同包 14 个其他 JAR 与 7 份其他源码归档均与修订 4 字节相同。[PR #2](https://github.com/ObservedObserver/minecraft-ic2-future/pull/2) · [成包校验](package-verification.json)

用完整 15 模组的 macOS 客户端在 local36 建立并正常保存测试存档，再启动 local37。用真实机器菜单选西侧 D，并在西侧和上方各点击设置 4 个铁锭样品。旧存档中的铜锭样品、缓冲区金锭和槽位编号均保留。西侧箱子留下不匹配的泥土，顶部木桶只剩 1 个铁锭的容量，因此先收到 1 个铁锭，余 3 个留在缓冲区，电量从 1000 降到 980 EU。正常保存退出，启动新的 JVM 重开同一存档，确认方向、样品和批次仍在。清空木桶的铁锭格后，余下 3 件继续送出，电量剩 920 EU。[客户端结果](client.json) · [测试探针](SorterPlaytest.java) · [重启前菜单](menu-before-restart.png) · [重启后菜单](menu-after-restart.png)

候选 JAR 的 12 项 JUnit、21 项分拣专项、675 项 IC2 全量和 151 项基建原生测试均通过。675 项首轮有一项区块加载器用例失败，报 `missing own position`，同一 JAR 全量复跑通过。远程 local17 的高级采矿机白名单用例在 PR 与合并前的主分支上均有同样的 CI 失败，本次 local37 全量两轮中该用例均通过。[首轮 IC2](ic2-first.xml) · [复跑 IC2](ic2-gametest.xml) · [分拣专项](sorter-gametest.xml) · [基建](infrastructure-gametest.xml) · [远程主分支旧结果](https://github.com/ObservedObserver/minecraft-ic2-future/actions/runs/43601284569)

最终 ZIP 解压到中文路径，再把全部 15 个生产 JAR 复制到空实例。校验 ZIP、每个 JAR 和八份源码归档，确认包内 JAR 与实机所用的文件一致。局域网首页已置顶修订 5，完整下载 141,332,407 字节，ZIP 与单独 IC2 JAR 的 SHA-256 均匹配发布锁。Windows 原生启动、实际远端多人和光影组合本轮未复跑。[下载校验](lan.json)
