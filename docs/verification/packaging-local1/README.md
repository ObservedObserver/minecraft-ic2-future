# 打包模组 local1 验证与交付

交付方式已于同日按用户反馈改为[直接复制 JAR](../manual-mods-install/README.md)。用户确认旧 CMD 在 Windows 无法执行，停止推荐此入口。以下保留当时的功能与脚本版验证；全部 JAR 在新包中保持不变，旧锁定清单见 `pack/history/mods-packaging-local1-installer.lock.json`。

日期：2026-11-04。源码提交 `abdc6c26`，Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25。用户接受木、铁两档方案并授权开发，要求内容标签与原版物品展示框具有相近大小。

## 实现与检查范围

- 木箱 8 组、铁箱 16 组；普通箱子 + 4 铁粒，以及空木箱 + 8 铁锭。每包仅存同 ID、完整组件相同的可堆叠物品，拆包一次全部取出且消耗外壳。
- 服务端预演完整库存变化，来源不符、物资或背包容量不足时不提交；只读预览不暂存货物。可放置、挖掉整箱搬运，正常保存重启保留内容。
- 单格原生模型，16×16 贴图，12×12 正面标签。内容使用原版展示框 FIXED 显示与 0.5 缩放；读取正面外侧光照，32 格外停止渲染内容物。
- 阻止封箱进入原版潜影盒、收纳袋；可选 IC2 Mixin 只限制其便携储物箱接收封箱，不改变普通货物和原有箱子容量、配方或内容搬运。

## 原生回归

`./dev build packaging`、`./dev gametest packaging` 通过。最终生产 JAR 与独立测试 JAR 再以实际 NeoForge GameTestServer 执行 `packaging:*`，**32 项通过，0 失败**，见 [最终 JAR XML](gametest-final-jar.xml)。生产 JAR 不含测试注册、探针或测试结构。

覆盖两档容量边界（包括 1／63／64／65／511／512／1,023／1,024 与超限拒绝）、16 堆叠物品、名称组件区分、完整组件往返、配方正反例、无输出空间、满背包拆包、堆叠合并、副手持壳、过期来源、重复请求、取消预览、禁用容器、普通箱子允许保存、方块内容序列化与掉落，以及拆包破坏事件被取消时保持原状。

复现入口：

```sh
./dev build packaging
./dev gametest packaging
./dev gradle packaging assemble gameTestJar packagingRuntimeManifest \
  -I "$PWD/docs/verification/packaging-local1/runtime.init.gradle" \
  -Dpackaging.runtime.output="$PWD/.local/packaging-local1/runtime.json"
python3 docs/verification/packaging-local1/jar-tests.py
python3 tools/packaging_assets.py check
./dev check
```

脚本使用本任务复用的 Java 25 路径；其他机器先调整为自己的 `JAVA_HOME`。原生源码回归与最终 JAR 回归是同一组 32 项，不能累加成 64 个不同用例。

## 完整客户端

在 macOS ARM64 的实际客户端与集成服务器运行最终十一模组组合，包括 Iris、Sodium、JEI、IPN、IC2 和暮色。临时 `PackagingProbe.java` 仅加入隔离实例，通过实际 `gameMode.useItem/useItemOn`、菜单鼠标处理与生产网络按钮路径操作；不是人工鼠标验收，不在交付包中。

| 检查 | 实际结果与证据 |
| --- | --- |
| 木箱默认封包 | 670 圆石中取 512，余 158，只消耗一个壳；拆包后恢复 670。见 [packed-0](packed-0.json)、[unpacked-0](unpacked-0.json) |
| 铁箱默认封包 | 1,024 圆石整箱封装与还原，只消耗一个壳。见 [packed-1](packed-1.json)、[unpacked-1](unpacked-1.json) |
| 数量输入 | 实际 EditBox 输入 128，服务端数量同步，余料 384，拆包恢复 512。见 [数量证据](quantity-packed.json) |
| 满背包 | 65 个圆石只有 64 容量时原箱保留，界面提示还差 1；空出一格后成功。见 [拒绝](full-rejected.json)、[恢复](full-recovered.json) |
| IC2 实际能力入口 | 封箱插入量 0，普通煤插入量 1；事务回滚不留测试物品。见 [兼容记录](compat.json) |
| 保存与进程重启 | 保存后正常退出 JVM，重新启动，再比较玩家物品栏、普通箱子与已放置货箱，内容一致；手持箱正常拆出 512。见 [保存前](before-restart.json)、[重启后](after-restart.json)、[拆包后](restart-unpacked.json) |
| 放置方块交互 | 对已放置木箱走实际客户端右击与确认按钮，删除一个方块并获得 512 圆石。见 [方块菜单](block-menu.json)、[拆包结果](block-unpacked.json) |
| 大标签和光照 | 同一场景并排放置木箱、铁箱与原版物品展示框，对比图标比例；实际光影开启、关闭各留图 |

![木箱、铁箱与物品展示框的大标签对照](labels-frame-comparison.png)

![打包菜单](pack-menu.png)

![容量不足时原箱保留](full-rejected.png)

[关闭光影的同场景](labels-no-shader.png)。原图保留客户端直接截图；场景中的悬空箱用于展示平面图标，不代表货箱需要支架。

验证脚本曾因沿用旧版鼠标按钮编号而无法选中背包，已改用当前 `InputConstants.MOUSE_BUTTON_LEFT`；随后全部客户端流程重跑通过。显示检查发现箱内光照导致图标过暗，生产渲染已改为正面外侧取光。其他失败是临时测试启动参数和当前 API 的探针编译适配，不记作通过结果。

## 安装与交付

完整包为 `.local/releases/Minecraft26.3-Full-Packaging-local1.zip`，以原 local24 为基础增加打包模组；原有十个 JAR 字节不变，未加入独立物流。仍提供 `安装整合包.cmd`，统一安装模组、从官方取得或校验缓存的 Complementary、生成 IC2 矿石适配并启用。光影原包不内嵌分发，各模组许可保留。

最终 ZIP 重新解压至独立目录，从其中的 `Install-Modpack.ps1` 安装到空实例 `final-install 中文`；未复用旧光影配置。核对 11 个 JAR 哈希、选中光影、启用状态及六种矿石 ID。随后只移入本任务保存测试世界和临时探针，在这一新安装结果启动上述最终客户端验证；不迁入旧配置，中文语言仅由测试选项设置。

安装器现在按清单 `mod_count` 检查完整数量，并保持旧十模组清单兼容。PowerShell 实测新十一模组安装、旧十模组格式、清单数量不符、重复模组路径；错误清单在修改目标实例前被拒绝。见 [安装检查](installation-checks.json)。

最终字节数与 SHA-256 见 [release.json](release.json) 和仓库 `pack/mods.lock.json`；旧 local24 清单归档 `pack/history/mods-full-local24.lock.json`，历史 ZIP 保持原样。本轮不启动下载服务、不推送远端。

## 尚未验证与边界

Windows 原生双击界面与显卡尚未实测；PowerShell 安装在 macOS 运行。专属拆箱粒子与音效未加入。未承诺任意第三方容器适配、第三方保护插件、多玩家长期压力、大仓库帧率、跨区块崩溃原子写盘或卸载其他内容模组后的数据恢复。完整包的既有暮色独立专服问题仍在，本次单模组原生服务器回归不能证明完整包专服可用。

游戏测试没有调用网页展示来替代实际客户端。本轮未重跑与新模组无关的 IC2 651 项或暮色全套测试；引用的历史基线仍各归其原记录。
