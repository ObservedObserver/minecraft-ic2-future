# 单台无线中继 local20 验证

完成于 2026-11-01。开发基线为 373dc053，开始时工作树干净。用户授权单台中继、多级输电和保存重启验收，明确自动区块加载先不做。本轮未动玩家存档或其他模组。

## 实现与产物

同一机座新增 RELAY 模式，每台最多一个无线上游、一个无线下游。独立端口、明确配对方向、占用拒绝、防环、按快照电量转发及旧一对一记录迁移已经接入。中继不接本地 EU 电网，未新增区块票据或加载升级。功能细节见 [实现说明](../../design/wireless-power-implementation.md)。

候选 JAR 为 `mods/ic2/build/libs/ic2-neoforge-26.3.0-local.20.jar`，8,862,976 字节，SHA-256：

```text
34c6dfdf28921028557da087df360242f668a3acf13cdb746715a5f841c30e86
```

[产物检查](artifact.json)核对构建输出、JAR、实际服务端与客户端三份候选一致。独立客户端验证探针不在生产 JAR 内。定稿模型和贴图未改，新增 40 个中继状态映射，共 120 个状态组合；中继映射复用同外观发送款模型。

## 测试结果

| 检查 | 实际命令或操作 | 结果 |
| --- | --- | --- |
| 完整源码构建与 JUnit | `./dev gametest ic2 -- assemble test` | 构建通过，8 项 JUnit 通过 |
| 完整原生回归 | 同上，默认命名空间选择器 `ic2:*` | [615 项，0 失败](full-gametest.xml) |
| 最终无线专项 | `./dev gametest ic2 -- '-Pic2TestFilter=ic2:wireless*'`，同次导出运行类路径 | [30 项，0 失败](wireless-final.xml) |
| 静态检查 | `./dev check`、`git diff --check` | 通过 |
| 真实客户端 | 正式候选 JAR，原生交互控制器、物品槽、GUI 按钮和生产网络 | 四台装核、模式切换、三段配对、上下游状态与吞吐同步通过 |
| 实际远距离供电 | 4 台铜线圈，3 段各 96 格，共 288 格 | 现有 IC2 加载器维持，玩家远离后末端电池盒仍获得 EU |
| 正常保存重启 | `save-all flush`、`stop`、同候选 JAR 重启专服 | 四台设备身份、模式、连接、缓存和累计损耗一致；恢复后末端 108.11 EU |

针对性回归涵盖三跳逐次传播、正反遍历一致性、收发独立预算、禁止本地 EU 输入输出、快照满缓存回压、单端解绑不影响另一端、占用端口拒绝、重复配对、未运行中间节点、索引祖先防环、红石与开关、换核、替换设备、工具与容器操作、真实本地电网、旧版 NBT 迁移以及陈旧 NBT 不复活撤销边。local19 的原有 20 项测试继续执行。

首次新增回归中真实电网用例失败，原因是测试把电池盒输出面接到了末端线圈，无法接收电力。将测试接到电池盒输入面后通过，没有为通过测试改变电网方向规则。保留 [首次报告](first-relay-run.xml)。另一次初始过滤只执行了已注册的 20 项旧用例，检查 XML 后补齐新测试类注册，最终 30 项真实执行。

## 真实场景与重启

隔离目录 `.local/wireless-relay/`。服务端仅监听 127.0.0.1:25598，RCON 25599。客户端安装单独的 [验证探针](WirelessClientProbe.java)，通过 `MultiPlayerGameMode.useItemOn`、`handleContainerInput` 和 GUI 点击操作，不直接调用配对方法。控制脚本见 [verify.py](verify.py)。

四台设备位于 `(8,64,8)`、`(104,64,8)`、`(200,64,8)`、`(296,64,8)`，依次为 TX、RELAY、RELAY、RX。每站使用原有 IC2 区块加载器及独立创世发电机，末端负载为电池盒。初始化时临时使用原版 forceload，配置完成后全部移除；查询确认没有原版强制区块，玩家传送到 4096 格外，记录四个加载器运行与末端储电。重启验证阶段没有玩家登录，节点仍由现有加载器恢复。

[客户端与线路记录](setup.json)保留真实操作响应。[工作界面](in-game-relay-gui.png)显示中继上下游分别相距 96 格、接收及发送均为 25.6 EU/t，本机发送损耗约 5.1 EU/t。已检查中文文字、按钮、物品槽无重叠或裁切。

重启前移除起点电源及末端负载，关闭四台线圈，设置独立小数存量 123.125、45.5、10.25、7.75 EU 后保存关服。加载器仍有独立电源。重启读取结果与保存前逐字段相同，随后启用四台线圈，最终前三台归零，末端应有：

```text
123.125 × 0.8³ + 45.5 × 0.8² + 10.25 × 0.8 + 7.75 = 108.11 EU
```

实际值为 108.11000000000001 EU；浮点容差 1e-8，新增损耗 78.515 EU，与初始总量 186.625 EU 守恒。原始证据见 [重启前](before_restart.json)、[重启后](after_restart.json)、[比较结果](restart-result.json)。这些是实际进程关闭与重启，不是内存中的序列化替代测试。

## 复现与边界

先设置可用 JDK 25 的 `JAVA_HOME`，使用当前源码导出运行依赖。导出需与运行任务同次执行，单独运行导出任务时 ModDev 尚未填充实际类路径：

```sh
./dev gametest ic2 -- '-Pic2TestFilter=ic2:wireless*' wirelessRuntimeManifest --no-configuration-cache -I "$PWD/docs/verification/wireless-relay-local20/runtime.init.gradle" "-Dwireless.runtime.output=$PWD/.local/wireless-relay/runtime.json"
python3 docs/verification/wireless-relay-local20/launch.py server .local/wireless-relay
python3 docs/verification/wireless-relay-local20/launch.py client .local/wireless-relay
```

[启动脚本](launch.py)使用 [运行清单导出](runtime.init.gradle)，排除主工程 exploded classes，加载隔离目录里的正式 JAR。需先为隔离服务器准备本地端口、EULA、离线测试账号、白名单和 RCON 配置，并编译独立客户端探针；凭据和运行清单只留忽略目录。客户端探针用当前导出类路径、merged 客户端 Minecraft JAR 和候选 IC2 JAR 编译。操作顺序为 `allow → setup → before_restart → stop → 重启服务器 → after_restart → stop`，每次 `verify.py` 都传同一隔离目录。

首轮客户端被隔离专服默认白名单拒绝，关闭该测试服白名单并重连后完成验收。测试服生成设置缺少平地层时有初始日志提示，测试区域由脚本明确铺设；生产无线功能不涉及世界生成。既有 OnlyIn/logoFile 警告及离线账号 Realms 提示仍存在，不作为功能结论。

本次仅验证 IC2 隔离客户端与专服；未验证完整八模组联动、第三方保护插件、Windows 或长期多人压力。旧版迁移使用独立 local19 格式 NBT 回归，未重启旧版服务器再升级。正常保存重启通过不代表跨区块、连接索引具有崩溃原子写盘。未制作整合包 ZIP、更新历史发布清单或远端发布。测试进程在收尾停止，既有美术 Dev Server 不受影响。
