# 无线输电美术初版验证

2026-10-31，资源版本 `art-v1-refined`。本轮交付实际 Minecraft 模型、贴图和交互评审页，未实现输电功能。用户认为第一版过于粗糙后，按概念图加厚机座、细化金属分块和包边、绕组高光、碳板与水晶材质，并调整面板和指示灯位置。

## 当前效果

![四级总览](overview.png)

[拆装视图](exploded.png)展示可更换内核；[游戏内实拍](in-game.png)来自 Minecraft 26.3 原版客户端。网页和游戏加载同一批模型与贴图，网页另有简化光照和接触阴影。`initial/` 保留被用户指出粗糙的旧版截图及旧校验记录，不能作为当前资源的验证结果。

## 已执行

```sh
python3 tools/wireless_power_assets.py build
python3 tools/wireless_power_assets.py check
node --check docs/design/wireless-power-art/preview/viewer.js
./dev check
python3 mods/ic2/art/wireless-power/build_showcase.py
```

静态检查通过，详见 [static-check.json](static-check.json)。21 个模型、30 张贴图、4 张动画贴图、80 个方块状态组合，共 5580 个面。校验覆盖模型边界、资源引用、UV、PNG 数据与 CRC、动画元数据、物品定义、本地化、预览与实际资源一致性，以及 ZIP 内容与哈希。工作区检查解析 10673 个 JSON，并核对 8 个锁定模组。JavaScript 语法检查通过。

在交互预览中检查四级总览、单台、内核与拆装，切换发送／接收和工作／停机。细化版完成后复查总览与拆装，浏览器捕获的 warning/error 记录为空。

使用已缓存的官方 Minecraft 26.3 客户端、依赖和 Java 25，新建独立 `Wireless Art v1` 世界。资源包以原版纸的 `minecraft:item_model` 组件及物品展示实体加载，展示四级发送工作状态、接收停机状态和独立内核，共 12 个展示实体。初稿验收后正常关闭客户端，再用细化后的 ZIP 重启同一测试世界，核对新材质和保存后的展示场景。最后正常退出，日志确认保存世界与停止服务。

[运行摘要](runtime-check.json)记录构建 ZIP 与实际加载副本的相同 SHA-256：

```text
c577b35210924173f8c59fcd388393c1bc929464a518985d2324d2fd5382315e
```

[客户端日志摘录](client-log-excerpt.txt)保留资源加载、版本、进入世界和保存退出证据。完整日志位于忽略目录 `.local/wireless-power-art/logs/`。未发现本资源模型或贴图加载错误；离线账号出现用户属性 401、Realms 认证错误，渲染器另有未使用着色器变量和 `minecraft:end_of_frame` 警告。不能把本次客户端日志称为完全无警告。

测试展示台的首次执行曾因远处区块尚未加载而失败，后按先传送、等待地形、再运行函数的步骤成功。最终复现说明已采用该顺序。离线用户名也已由超过限制的名称改为 `WirelessArt`。

## 未覆盖

没有运行完整 IC2 构建、JUnit 或 GameTests，本轮未修改生产 Java 或资源注册。原版物品展示不验证 NeoForge 注册、方块放置、碰撞、四向状态切换、机器容器、网络同步、EU 保存或完整整合包兼容性。灯采用普通动画贴图，没有实现夜间全亮或电弧效果。资源尚待接入实际机器后继续验收。

[资源说明与复现步骤](../../../mods/ic2/art/wireless-power/README.md)包含生成命令及隔离展示台用法。
