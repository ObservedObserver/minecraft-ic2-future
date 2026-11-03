# 完整包 local23-r2：补齐矿石高亮安装

2026-11-03，基线 `c2eb6d58`，开始时工作区干净。用户反馈最新完整包茶叶采集正常、矿石高亮仍未生效，并确认实际使用 Windows。本轮修复完整包安装流程，不改任何模组 JAR、矿石贴图、游戏光照或已确认的六矿石方案。

## 原因与上轮验收缺口

茶工艺修复位于 JAR，复制完整 `mods` 即生效；矿石高亮位于 Complementary 的方块 ID 登记、对应选项和 Iris 光影选择。r1 只把 `Install-IC2OreGlow.ps1` 附在 ZIP 中，主要安装步骤仍只复制 `mods`，没有调用该工具。此前组合客户端还复用了已打补丁的光影目录，不能证明从 r1 交付包安装就会有高亮。

这是已确认的交付流程遗漏，足以解释只按 r1 主流程安装时的现象。本轮没有读取用户 Windows 机器的实际配置，未断言其选择了哪款光影或是否运行过旧脚本。

## 最终入口

Windows 用户解压完整包后双击 `安装整合包.cmd`，选择实际游戏实例目录。入口调用 [Install-Modpack.ps1](../../../tools/Install-Modpack.ps1)：

1. 校验十个随包 JAR，先在独立临时目录准备全部模组和光影结果。
2. 复用哈希一致的官方 r5.9.3 ZIP，或从官方 CDN 下载并校验。调用原有六矿石适配工具生成本地副本，核对登记行。
3. 备份旧 `mods` 及将修改的光影与 Iris 文件，统一安装十个模组，并合并启用光影、高亮强度 1.00、IntegratedPBR+ 设置，保留无关选项。
4. 捕获到应用错误时恢复受影响文件及旧 `mods`。不动玩家存档、其他配置或其他名称的光影。

双击包装器只为当前安装进程指定执行策略，没有调用 `Set-ExecutionPolicy` 或修改永久策略；企业组策略仍可能阻止执行。进程范围说明见[微软文档](https://learn.microsoft.com/en-us/powershell/module/microsoft.powershell.core/about/about_execution_policies?view=powershell-5.1)。完整用户步骤见[安装说明](安装说明.md)。

## 实际安装与回滚测试

本机原来没有 PowerShell，本轮从微软官方 PowerShell GitHub 取得便携式 macOS arm64 7.6.9，核对发布资产 SHA-256 后仅解压到本任务忽略目录，来源和摘要见 [powershell-runtime.json](powershell-runtime.json)，没有全局安装。Windows PowerShell 5.1 原生入口和选目录窗口没有运行环境，未冒充通过。

[test_installer.py](test_installer.py)实际调用 PowerShell 执行发布脚本，结果见 [installer-tests.json](installer-tests.json)：

| 场景 | 实际结果 |
| --- | --- |
| 空白、含空格及中文路径的实例 | 从官方 CDN 下载光影，安装十个 JAR 和正确配置，世界哨兵文件保持 |
| 旧实例升级及重复安装 | 旧模组完整备份，无关 Iris／光影选项、其他配置、自定义光影保持；十个新 JAR 与 manifest 匹配 |
| 输入不符哈希的光影／坏 JAR | 失败，原实例文件内容保持不变 |
| 光影应用后、模组切换时注入失败 | 完整恢复原模组及光影配置，所有原文件内容与快照一致 |
| 最终 ZIP 中的入口安装到第二个空实例 | 成功，两个 PowerShell 工具与已执行版本字节匹配，Windows 包装器静态核对；生成光影逐条目内容与渲染验收实例一致 |

逐条目比较官方原版和生成光影，唯一内容变化为 `shaders/block.properties` 的六 ID 登记；不改其他 GLSL、贴图或强度公式。安装后配置验证 `GLOWING_ORE_MASTER=2`、`GLOWING_ORE_MULT=1.00`、`RP_MODE=1`，Iris 选中 `ComplementaryReimagined_r5.9.3-IC2OreGlow.zip`。见 [checks.json](checks.json)。

## 直接启动干净安装结果

真实客户端使用 `.local/pack-local23-glow/clean instance 中文`，该目录由新入口从空实例安装，之前没有 `config` 或 `shaderpacks`，光影从官方 CDN 取得。十个 JAR 与交付 manifest 相同。只增加不进入交付包的 [InstalledGlowProbe.java](InstalledGlowProbe.java) 建立六种矿石和原版对照墙、固定午夜和摄像机；探针没有设置或切换 Iris 光影名称，也没有修改高亮选项。

Minecraft 26.3 / NeoForge 26.3.0.83 / Java 25 / macOS，沿用已有开发运行时 `neoforge.disableBlaze3DValidation=true`。默认启动后即为适配 ZIP，Iris active=true、fallback=false、stored error 为空、时间 18000。普通及深板岩铅／锡矿粒白亮、铀矿粒绿色，石头对照保持暗色，见[实际夜景](clean-installed-night.jpg)与[运行读数](clean-installed-night.txt)。截图仅缩放和 JPEG 压缩，未调色或生成。

Iris 启动时可能将默认值从选项旁文件中省略；原光影默认 `RP_MODE=1`、`GLOWING_ORE_MULT=1.00`，启动后仅保留 `GLOWING_ORE_MASTER=2` 仍与目标有效设置一致。不能仅凭旁文件少了默认行就判断适配失效。

本轮验证安装文件、升级回滚和实际夜景，没有重复 IC2／茶工艺回归或本轮世界保存重启。原组合交互和保存证据仍见 [local23 完整包](../pack-local23/README.md)。日志有历史 OnlyIn、离线身份与版本检查警告，未称作完全无错误。Windows 原生 GUI、Windows 显卡和其他光影未实测。

## 完整包与局域网

`.local/releases/Minecraft26.3-Full-local23-r2.zip`，52,514,252 字节，SHA-256：

```text
7aecce817b345a3840485907cd0da5dbe87eb2506fe4d44cdfe0067201e11676
```

十个模组 JAR 与 r1 逐字节相同，仍含 IC2 local23 与 TeaCraft local1；只更新安装入口、说明、manifest 和随包校验和。保留许可和来源，不直接托管 Complementary。ZIP/JAR CRC、全部文件校验、安装输出、`./dev verify-release`、`./dev check` 和文档链接检查通过。当前清单更新为 r2，r1 完整清单归档为 `pack/history/mods-full-local23-r1.lock.json`，旧 ZIP 不变。

浏览器输入 **`192.168.1.5:8778`**，第一项为 r2 完整包，首页明确提示解压后双击安装。复用 PID 25913 的现有服务，不扩大公开目录。[首页](lan-index.html)及全部 9 个链接 HTTP 200，经本机 LAN 地址完整下载 52,514,252 字节且 SHA-256 一致，见 [lan-download.json](lan-download.json)。用户 Windows 对端尚未实测。验收客户端已停止，探针已移出实例。原日志、运行时和实例放忽略目录，不放进 Git 或交付包。
