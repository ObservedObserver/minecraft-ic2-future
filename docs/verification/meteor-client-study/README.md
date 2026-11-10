# Meteor Client 26.3-17 研究证据

日期：2026-11-10。主报告为 [功能研究与 NeoForge 子包方案](../../design/meteor-client-feature-study.md)。本目录记录静态研究，不是功能实现验收。

## 输入与范围

用户提供 `/Users/observedobserver/Downloads/meteor-client-26.3-17.jar`。文件为 5,082,843 bytes，SHA-256 为 `9767e91e773ac5dfb27fdd29e5378e1ce41007dedd432db3a4223b3affb62e7f`。

工作树基线为 `main` 上 2026-11-05 的 `chore(release): package IC2 Infrastructure local1 with optional installation`，定位提交 `b5344229`。开工时已有纳米剑 local30、唱片等多项未提交修改。本轮只新增主报告及本证据目录，不将那些修改纳入本次提交。

## 已执行

1. 阅读仓库说明、开发约定、累计变更和已知问题，检查分支、工作树及近期提交。
2. 用 Python `zipfile` 读取 Fabric 元数据、Manifest、Mixin 列表、访问声明和许可证，并计算原 JAR 哈希。
3. 从上游读取 JAR 声明的固定提交源码，记录在 [evidence.json](evidence.json)，不以 master 或其他版本教程推断。
4. 用 `javap -p -c -constants` 静态检查 AutoFish、KillAura、Xray、FishingHookAccessor、SodiumBlockRendererMixin 和 KeyBinds。
5. 对照浮漂状态读取与使用物品、攻击范围默认值与冷却/攻击调用、Iris 分支、Sodium alpha/材质处理。证据清单中的四组检查是静态输出核对，不是四个游戏测试。
6. 检查本地 Minecraft 26.3 的浮漂数据同步、使用/攻击网络路径和服务端攻击校验。NeoForge 26.3.0.83 sources 与 userdev 分别确认平台事件和 `26.3-1` NeoForm 基线。
7. 当前发布锁中的 Sodium 0.9.3-beta.1 实物 SHA-256 一致。读取其内嵌实现 JAR，确认 `BlockRenderer.renderModel/processQuad/bufferQuad`、`ChunkBuilderMeshingTask` 构造方法和 `render.model.AbstractBlockRenderContext.shouldDrawSide` 的存在及签名。
8. 阅读 IC2 纳米剑类、动态攻速/伤害与命中耗电入口，并搜索自身剑标签声明；核对盾构机 F7/F8。

最初探测 Sodium 时尝试了旧的 `render.frapi.render.AbstractBlockRenderContext` 包名，返回类不存在。随后根据此版 Meteor import 改查 `render.model.AbstractBlockRenderContext`，成功。此差异也说明不能沿用旧版本渲染包名。

## 复查方法

从仓库根目录使用现有 JDK 的 `javap` 可读取类文件，不会运行 Meteor：

```sh
javap -p -c -constants \
  -classpath /Users/observedobserver/Downloads/meteor-client-26.3-17.jar \
  meteordevelopment.meteorclient.systems.modules.player.AutoFish

javap -p -c -constants \
  -classpath /Users/observedobserver/Downloads/meteor-client-26.3-17.jar \
  meteordevelopment.meteorclient.systems.modules.combat.KillAura

javap -p -c -constants \
  -classpath /Users/observedobserver/Downloads/meteor-client-26.3-17.jar \
  meteordevelopment.meteorclient.systems.modules.render.Xray
```

本轮 `javap` 为 21.0.5，只做静态检查；Meteor 的运行要求仍为 Java 25。原始源码、字节码文本和 API 摘录在忽略目录 `.cache/meteor-research`，大约数 MB，不复制完整运行实例或世界。证据清单保存输入与相关类哈希、固定上游链接和本地 API 来源，缓存不是未来构建前置。

文档检查包括本次新增文件的空白检查、相对链接存在性和 JSON 解析。没有执行 Minecraft、构建新 JAR、自动 GameTest、Windows UI 或实际光影测试，也没有修改发布锁、旧交付包和玩家存档。

## 结论的边界

- 已确认这三个功能在提供的 JAR 中存在，已找到核心调用和对应固定版本源码。
- NeoForge 移植方案有当前 API 和 Sodium 方法签名依据，但仍是待实现方案。
- 自动钓鱼的几个边界和纳米剑默认筛选风险属于静态发现，未写成实机复现缺陷。
- 原文件自报提交号与核心方法相符，不等于整个 JAR 经官方签名或可复现构建认证。
- 没有对 2b2t 当前规则、版本、反作弊行为或是否允许具体功能作调查或保证。
