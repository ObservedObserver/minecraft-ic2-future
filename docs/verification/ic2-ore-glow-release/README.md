# IC2 矿石发光方案定版

2026-11-03，用户接受 [夜景预览](../ic2-ore-glow-preview/README.md)，正式沿用仅登记六个矿石 ID 的方案。铅、锡、铀及三个深板岩版本使用 Complementary Reimagined r5.9.3 的模组矿石识别，不新增 labPBR 贴图、不修改 IC2 JAR 或游戏逻辑光照。

交付独立小更新 `.local/releases/IC2-OreGlow-Update.zip`，包含自己的 [安装脚本](../../../tools/Install-IC2OreGlow.ps1)、[安装说明](安装说明.md) 和 [ID 清单](ore-ids.txt)，不重新分发第三方光影。脚本保留原版，校验或从官方取得固定版本，在用户指定实例中制作副本并启用预览选项。原整合包 ZIP 和锁定清单保持历史交付记录。

实际核对源光影 SHA-256、登记后的 properties 内容与已验证预览一致，ZIP CRC 及三文件白名单通过，`git diff --check` 通过。经当前局域网服务完整下载，小包字节一致，见 [artifact.json](artifact.json)。PowerShell 在本机不可用，安装脚本未执行 Windows 验证；提供手动步骤作为同一适配方案的安装方式。本轮没有重复运行游戏或构建，渲染证据使用用户已接受的前轮记录。

局域网地址 <http://192.168.1.5:8778/IC2-OreGlow-Update.zip>，仍由原下载服务提供，无新服务进程。只需下载此小包，应用到原有实例，不必重下载十模组包。
