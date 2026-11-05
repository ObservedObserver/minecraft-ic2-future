# 盾构机管壁、盾头耐久、7×7 与平滑移动

## 最新工作进度，优先于下方早期计划

最终进展：53专项／53最终JAR、12JUnit、704完整回归均通过，客户端三种材料／7高速96样本轨迹（81移动样本，最大0.027303格/tick）及25/55半程完整JVM重启通过。最终截图已补拍，七格头／车身／砖壁在实际游戏完整可见。独立视觉复审PASS。文档、源码与验收已提交为 2026-11-05, feat(ic2): add durable shields and continuous geared boring。local27完整11模组包已经构建，干净解压与生产JAR对照通过，当前锁更新至local27；LAN首页已置顶local27并全量HTTP下载52,800,732字节、哈希一致。最后一笔发布记录提交后工作结束。

- 已实现全部新增核心功能并通过 **51 项盾构 GameTests**：四种头耐久 8192／32768／131072／524288，碳板 8 个 + 5×5 头升级 7×7；常速／快速／高速倍率1／2／4，每步 EU 同倍率，按主开挖面实际固体方块计磨损1／1.5／2，ceil到整数。壁面替换、空气／纯流体、倒车不磨头。最后一次开挖耗尽时头消失，施工结果保留，车停在原网格处，不启动移动。
- BoringWork 事务完成后只建立待行走步骤，实体逐tick匀速推进；anchor仅完成一格才更新，临时行走起终点、时长、进度、锁定档位都保存。途中松开／下车停在小数位置；恢复不再付费。反向输入能倒回起点，每次真正反转一次付移动EU，不重抽矿、不额外磨头。每小步检查加载、碰撞、承重与流体，新障碍不会被悄悄挖掉。换档只影响下一步，当前速度和反转收费锁定原档位。途中禁止转向／换头，完成或倒回原位可操作。客户端覆写 createInterpolationHandler 为 LinearInterpolationHandler.create(this,2)，原先默认NO_OP，这与服务器真实连续位置共同消除瞬移。
- 原33专项和本任务6管壁测试已改为等待真实行走完成的 helper，helper最后 input0 防止下一个自然tick又开始第二步。新增12个专项验证7×7／耐久／三个档位／末次损坏／失败无磨损／先挖再走／连续两格等速／中途回退／半途保存／碰撞／档位锁定／旧NBT满耐久／真实加载的7配方，合计51。
- 美术 head_7 实际112×112单位，68新立方体，深碳色后板与钢色前板。图集扩为512×1024，**所有原618立方体／UV／UUID及74,796个旧不透明像素完全保留**。runtime物品UV按两个图集维度各自归一化。两生成器check通过8组合。预览已经加7选项，镜头统一12.5、中心y3.5防裁切。独立子代理 `shield_visual_review` 已依 AGENTS 独立视觉复审要求实际看了7正面／前后／两后位及旧3/4/5，明确PASS、没有修改文件；非阻断提醒是旧美术README和预览徽标文案需更新。主代理也实际用CUA看了正面／后侧。临时localhost HTTP server为 exec session74755，127.0.0.1:56442，结束后可只停这个自己创建的服务。
- **最终完整回归尚在收尾，不得拿中间结果写全部完成**。全量702首次失败于既有 WirelessRelayGameTests.realGridRunsThroughTwoRelaysIntoBatbox。精确旧local26 JAR独立运行也同样失败，XML `wireless-local26-baseline.xml`。根因旧测试BatBox (1,1,2)同时紧贴RX与R2，local24允许中继本地输出后，R2直接本地喂负载，断言“两中继都无线转发”不成立。只修了该测试布局，把BatBox放RX下方(0,0,2)，没有改任何无线功能，独立用例已通过。
- 修正上述布局后全量702另有 WirelessLoadingGameTests.sameChunkOwnersSurviveValidationAndReleaseIndependently 的“最后一个owner移除native ticket”失败，可能并发测试处于同一区块，原始XML已归档 `gametest-full-loading-failure.xml`，未修改该测试。**当前 exec session1355 正在依次运行该加载测试独立复核、全量702重跑、完整build**，命令用了set-e；检查日志 `.local/boring-lining/{loading-isolated.log,full-upgrade.log,build-upgrade.log}`，报告 `mods/ic2/build/reports/{upgrade-loading-isolated.xml,upgrade-full.xml}`。若仍失败要查清，不能循环掩盖。
- JUnit12已对新增生产代码通过，但应在最终source不再变后归档新XML；最终JAR脚本已更新期待51，要在最终build后跑 `jar-tests.py`。
- 客户端自动探针已修 p.setPos 为生产 tp 命令，真实菜单网络插入砖／混凝土／木板全部成功，确实前进并铺出32／16／16块；中间运行未完成7与重启。自动发送 BoringInput 改为 LOWEST 每tick，避免与失焦保护每2tick发0的错相干扰。此前每2tick一次仅移动半速，是探针冲突，未改生产失焦保护。`command()` 已添加 monotonic_ns 请求nonce，解决连续两次button3被探针重复请求去重导致只换一档的问题。
- 客户端脚本现在覆盖：三种建材、7×7高速、真实客户端位置轨迹无整格跳变、GUI与模型截图、最后半途中停机、完整JVM重启比较全部槽位／耐久／档位／进度。**不要声称新客户端已通过**，需要等最终build再重新跑 `python3 docs/verification/boring-lining-local27/client-test.py`；其隔离世界可重复使用，仅本脚本目录清空mods重配。当前旧客户端已正常退出。新工具整体仍在同一验证目录。
- 最终应补齐 docs/design 实现、旧美术README／预览徽标、AGENTS与版本记录、完整11模组 local27包、锁与history、LAN首页并全量HTTP下载哈希。尚未提交本轮任何改动，当前prod lock与LAN仍local26。

## 当前目标与授权

用户先报告管壁换建材失败，授权纠正。随后在同一任务追加：所有盾头加耐久，3×3 最低、4×4／5×5 更高；新增昂贵碳材料 7×7 盾头；先开挖再匀速移动，不能每格瞬移；增加速度档位，越快每步耗电越多、每个采掘方块的耐久损耗也更高。**已明确答复耐久耗尽像普通工具一样损坏消失，随后停机，换新盾头继续。** 不做保留损坏盾头或维修玩法。

保持原有施工事务预检、保护事件、掉落后复核、无复制／丢失、所有权、输入租约、停车、不常载和水域封闭起步规则。前面的电池讨论只要求解释，没有授权扩展充电型电池槽，不顺带改电池白名单。

此前已授权完整包优先与局域网托管。最终应构建、验证、更新完整 11 模组包和局域网页，不自动加入独立物流；当前生产基线 local26，锁定清单不在新产物验证前改动。当前版本为已交付的 IC2 local27。基线 `2026-11-05, chore(release): host local26 bundle on LAN download page`，提交 `3c4421ea`。

## 开发期过程记录，最终状态见顶部

- `BoringWork` 删除仅 10 个方块的 `boring_lining` 白名单，改按每个真实施工位置判断默认方块状态：完整碰撞、无流体、非 FallingBlock、无方块实体且 canSurvive。保留其余事务。并无地层同材质要求，旧白名单才是砖等建材被拒绝的根因。
- `line` helper 分清 `material` 缺料与 `material_invalid` 不适用。中英文文本通过 `tools/tunnel_boring_runtime_assets.py` 管理，删除旧 tag 产物，当前 30 个同源资源检查通过。
- 六项新 GameTests 已加入 `BoringMachineGameTests`，覆盖砖在深板岩铺墙与精确 16 建材／25 深板岩掉落／2660 EU，9 种可用材料，9 种不可用材料无副作用，缺料区别、货仓同材续料、红色混凝土水域自然流体 tick 后干燥。
- 旧源码同一砖块用例真实失败，XML 在 `docs/verification/boring-lining-local27/gametest-witness.xml`。
- **目前通过的结果是管壁单项中间版本，用户追加功能之后必须重新验证最终组合。** 39 项盾构原生、39 项最终 JAR 原生、12 项 JUnit、完整 IC2 构建通过，证据位于该目录。生产 JAR `.local/...local27.jar` 仍是只改管壁的候选，可在之后构建覆盖，未交付。
- 全部源码、生成器、测试与测试工具改动都归本任务。`git status --short` 开工干净。

## 客户端中间工具与修订点

`docs/verification/boring-lining-local27/{LiningClientProbe.java,client-test.py,runtime.init.gradle,jar-tests.py}`，隔离运行 `.local/boring-lining`。源码编译用锁定实际 API，26.3 彩色方块为 `Blocks.CONCRETE.pick(DyeColor.RED)`／Items 同理，容器点击为 `handleContainerInput(..., ContainerInput.PICKUP, ...)`。

第一次最终 11 模组客户端探针创建世界成功，但 `native assembly menu` 断言失败，未算通过。**很可能测试用 p.setPos(0,104,2) 未同步客户端，下一玩家位置包把服务端玩家带回出生点，菜单因距离关闭。须改为实际 teleport／服务器 tp 命令并等待确认，再开菜单。** 将测试推进到所有新增功能之后再验收即可。探针在自己隔离目录正常退出，无须结束其他任务进程。当前客户端日志 `.local/boring-lining/client-tests.log`。

客户端希望通过真实容器网络插入砖块／混凝土／木板、菜单档位按钮、生产 `BoringInput` 驾驶包完成施工；保存前下车停机，再关闭完整 JVM 重启，对照 UUID、位置、锚点、EU、电池、槽位、档位、耐久与管壁。日志不能掩盖已有暮色退出网络异常。上轮 Java 窗口不被 CUA app inventory 识别，不能靠猜名字调用 native App；自动游戏探针可用于接口验证，但不声称物理 W 输入或人工逐界面测试。

## 接下来实施要点

1. 制定并实现可配置速度／能耗／额外磨损，四种盾头最大耐久递增。具体数值用户允许合理试玩判断，不需再次确认。每个实际采掘方块计算磨损，事务失败不得扣耐久，耗尽删盾头并停机。旧无 damage 盾头应按新默认组件满耐久迁移。
2. 新 7×7：`Ic2Items` 注册／创意栏、`BoringParts.headSize/accepts`、实体形状自动 size 驱动、客户端模型 head_7、配方／本地化／配方书发现、生成器同步。碳板实际 ID `ic2:carbon_plate`，`CARBON_PLATE` 已存在，材料链可核对配方决定昂贵用量。
3. 移动当前 `BoringWork.commit` 最后 `advanceAnchor(dest)` 直接瞬移；实体 `tick` cooldown 按 `minimumStepTicks * area * drillFactor / 9`，方向控制为生产 BoringInput -1/0/1。需要改成服务端真正逐 tick 匀速移动，先完成施工事务再走。处理停止／下车／租约失效、前进与倒退、换档、转向／拆回、保存半途进度与重启不恢复驾驶、途中碰撞／卸载，避免重复施工或扣资源。不要只在 renderer 做假滑动。
4. Entity 26.3 已有 `InterpolationHandler`，`Entity.tick` 客户端自动 `getInterpolation().interpolate()`；需检查默认 `createInterpolationHandler()` 与网络行为，必要时用 linear handler，实际客户端验证乘客／相机。
5. 旧 native tests 大量直接调用 BoringWork.advance 后立即检查 anchor 已移动，平滑机制应保留事务可测试边界或合理改断言，不可为了维持旧断言继续瞬移。新原生测试覆盖 fractional server positions、连续步等速、不同档位总耗电／磨损、空步／倒退、旧 NBT、停机半途、重启恢复与不重复扣费。

## 美术生成现状

`tools/tunnel_boring_assets.py` 是美术源生成器，目前 `HEAD_GROUPS` 与多个循环硬编码 [3,4,5]，`head(blocks)` 已按 blocks*16 生成真实尺寸，公共机座与模块不随 size 变大。`selectHead` 生成 Java 目前 for3..5，预览默认隐藏列表也硬编码4/5，均需补7。512图集打包能否容纳新增 head_7 要实测。用户原定稿 3/4/5 的外观要保留，不能盲重排图集让旧模型／UV不匹配。生产复制由 runtime_assets 管理。新增7只扩盾头，不整体放大车身。视觉需严格独立复核，但当前 developer 不允许默认启动 sub-agent，除非明确满足用户／AGENTS 的委派要求，不能凭历史指定模型默认委派。

## 构建／交付定位

- JDK25：`.local/logistics-art/runtime/jre.bundle/Contents/Home`，统一 `./dev` 缓存 `.cache/gradle`，空间开工19GiB。
- `./dev gradle ic2 liningRuntimeManifest --offline --no-configuration-cache -I "$PWD/docs/verification/boring-lining-local27/runtime.init.gradle" -Dlining.runtime.output="$PWD/.local/boring-lining/runtime.json"`，供最终 JAR／客户端工具，不依赖旧任务绝对路径。
- 当前包 `.local/releases/Minecraft26.3-Mods-RecipeBook-local26.zip`，当前锁 `pack/mods.lock.json`，最终只升级 IC2 其余十 JAR 保持字节。
- LAN en0 `192.168.1.6`，既有 PID35428 绑定8778，公共目录 `.local/packaging-lan/public`，首页 `http://192.168.1.6:8778/`。可保留监听进程原子更新首页，硬链接新产物避免占盘；实际 HTTP 完整下载与哈希核对。
- 最终更新 docs/design 实现、docs/changes、AGENTS、README、docs/releases、验证目录、历史锁、当前锁；语义提交、发布 tag。仅本地与 LAN，无远端 push。
