# 卡宾枪 local12 口径与旧存档验证

2026-11-13，firearms `26.3.0-local.12` 将既有成品弹、弹壳和弹头明确为 5.56×45 mm，保留全部物品 ID、保存组件与原有补给成本。手装、快速装弹台和枪械换弹共用口径兼容判断。基线为 `base.lock.json` 中的 local11 十五模组完整包，协议保持 7。

最终生产 JAR 的 **73 项原生测试全部通过**，另完成真实 local11 JVM 保存、local12 升级使用和再次正常保存／新 JVM 重进。本文描述本次实际执行结果，原始数据和日志随目录保存。

## 真实旧版本保存夹具

`prepare_baseline.py` 从锁定的完整包提取原 local11 JAR，复制隔离存档，不修改原 local11 实例。`client.py` 的 `UTILITY_PHASE=before` 只使用该已发布 JAR；另外十四个 JAR 也必须逐一匹配旧锁。

```sh
python3 docs/verification/carbine-local12/prepare_baseline.py
UTILITY_PHASE=before python3 docs/verification/carbine-local12/client.py start
UTILITY_PHASE=before python3 docs/verification/carbine-local12/prepare_old_save.py
```

旧客户端创建并正常保存：命名卡宾枪，7 发、123 磨损、已插匣；命名 9 发半匣与 30 发满匣；17 发散弹、19 弹壳、11 弹头、13 火药份；装弹台内 25 发散弹与 7 发弹匣，加工进度 5。

为防止装弹台在读档对照前继续加工，独立测试探针使用原生 tick freeze。实例中的 `freeze-caliber-fixture` 文件让探针在服务器首轮世界 tick 前冻结，截图、存档与原生菜单操作仍可进行。完成升级前后对照后，脚本删除该文件并恢复世界 tick，观察剩余加工只完成一次。这是测试夹具，不是生产逻辑或新的保存字段，不随整合包发布。

旧 JVM 正常退出后：

```sh
python3 docs/verification/carbine-local12/copy_upgrade.py
python3 docs/verification/carbine-local12/client.py start
python3 docs/verification/carbine-local12/verify_caliber.py
```

`copy_upgrade.py` 检查旧进程已退出，日志含正常保存与停止，再复制存档和测试冻结标记到 local12 隔离实例。`verify_caliber.py` 在任何 setup 前比较整个 36 槽库存与装弹台全部槽位的物品 ID、数量、余弹、磨损、插匣状态和自定义名称，以及机器进度，均与旧版保存快照一致。这是所列字段的对照，不是任意第三方 NBT 的穷举检查。

## 当前客户端验证范围

- 实际中文、英文物品名与原生 tooltip，枪／弹匣／弹药／弹壳／弹头均有口径说明，通用火药份不带口径。
- 原生 CraftingMenu 加实际客户端取出操作，检查旧组件组成 1 发成品并合入旧散弹堆。再检查弹壳 64、弹头 32、火药份 32 的既有批量产量及旧新堆叠。
- 旧装弹台恢复剩余加工，25 发散弹与 7 发弹匣变为 2 发散弹与 30 发成品匣。
- 原生持用输入给旧命名半匣逐发补弹，只消费成品弹；原生 R 换弹保留命名枪与磨损，退出的弹匣保留原枪内 7 发。
- 背后第三人称右键进入越肩，实际射击扣弹和耐久一致。
- 保存全部库存与工作台后正常退出，新 JVM 再对照所有字段。

上述场景均已通过，结果见 `client-results.json`，阶段结果见 `client-partial-results.json`；旧版创建与正常退出见 `baseline-output.txt`、`baseline-client-log.txt`，升级操作与退出见 `client-output.txt`、`client-log.txt`。

```sh
python3 docs/verification/carbine-local12/client.py start
python3 docs/verification/carbine-local12/verify_restart.py
```

重启后全部已记录字段再次一致，卡宾枪保留名称、29 发余弹与 124 磨损，命名半匣保留 11 发，退出的旧匣保留 7 发，机器成品匣保留 30 发。`restart-results.json`、`restart-output.txt` 与 `restart-client-log.txt` 记录新 JVM 对照及正常保存退出。原生规则测试使用最终生产 JAR 与独立 GameTest JAR：

```sh
python3 docs/verification/carbine-local12/final_jar_test.py
python3 docs/verification/carbine-local12/check_artifact.py
```

最终生产 JAR 的 73 项原生测试通过，包括七项新增口径兼容专项，见 `packaged-gametest.xml`。专项覆盖旧 NBT、原生合成后新旧堆叠、零件拒收、逐发守恒、43／44 tick 原子换弹和机器半程保存恢复。构建日志见 `build-output.txt`。

`artifact.json` 确认：注册类 `Firearms.class` 与 local11 逐字节相同；新增 `Ammunition` 与两个规格记录类，修改三个服务端兼容入口、客户端提示、两个语言文件和版本元数据。全部 94 个非语言 assets/data 文件及其余十四个 JAR 逐字节保留。测试探针不进入生产包。生产 JAR 为 337,315 字节，SHA-256：`dbe7007e0f23c52668111cac9309716a6799a96fcb837b0468c4886289a78d26`。

## 保留的验证过程问题

首次测试入口仍指向旧 local11，得到的 66 项通过不计入本次结果，原始日志保存在 `initial-test-target/`；改为 local12 最终生产 JAR 后完成上述 73 项。首次中文截图赶在语言资源重载完成前截到 Mojang 遮罩，功能与文字检查已通过，但该图片不能作为外观证据，保存在 `initial-language-overlay/`。新 JVM 中先再次核对完整快照，再补拍 `existing-556-round.png`，见 `visual-retry-precheck.json`；之后完整执行重进对照并正常退出。脚本现已增加重载等待和遮罩检测。两项均为验证时序／目标问题，未因此改动生产逻辑。

![旧库存直接显示新口径](existing-556-round.png)

![旧枪继续越肩射击](shoulder-old-gun.png)

## 完整包交付

已从源码提交 `67a9cd9ef1b6021e018a48a77ccbb51c12bf7266` 导出随包源码并完成交付。完整文件 `Minecraft26.3-Mods-Firearms-local12.zip`，71,982,123 字节（约 68.6 MiB），SHA-256：`2eb5148965cfecfedccb95c7dee7a2b2bf226c0f55283526c993174c300d7281`。包内十五个生产 JAR 与本次实机测试逐一匹配，仅替换 firearms，其余十四个保持原样；不含测试存档／探针、启动器或游戏本体。

```sh
python3 docs/verification/carbine-local12/package.py
python3 docs/verification/carbine-local12/publish.py
```

中文路径解压、复制全部 15 个 JAR 与哈希核对通过，见 `release.json`。复用原服务的 [局域网首页](http://192.168.1.6:8778/) 已置顶 [local12 完整包](http://192.168.1.6:8778/Minecraft26.3-Mods-Firearms-local12.zip)，本机经 LAN IP 完整 HTTP GET 返回 200，长度与 SHA-256 一致；此前 local11 下载也完整校验通过，见 `download.json`。旧锁归档 `pack/history/mods-firearms-local11.lock.json`，当前锁为 local12。安装时退出游戏、备份存档，移出同模组旧 JAR，再复制本包全部 15 个 JAR；无需兑换旧物品或新建世界。

本次没有加入第二种口径、钻石弹头或多弹种混装。Windows、真实远程多人和完整光影兼容性不由本次库存兼容专项覆盖；相机与原生手臂的旧验证边界继续保留。
