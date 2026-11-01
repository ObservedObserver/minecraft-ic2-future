# 铜线圈特写还原

## 目标与范围

用户要求只看铜款，修正整个装置材质以及磁芯造型。工作树为 minecraft26-modpack，分支 main，开始基线 `da793fb6`，开工时工作区干净。负责生成器、美术暂存资源、预览及相应文档；未修改 Java、生产资源、玩法参数或发布锁。

## 已完成

铜款独立贴图和几何重做，预览并排对照及脚本缓存修复。其他三级的模型和分级材质与基线逐文件相同。资源包版本 art-v4-copper，视觉效果待用户评议。提交说明 `feat(ic2): rebuild copper coil materials and magnetic core`。

## 验证与边界

详见 [本轮证据](../verification/wireless-power-art-v4-copper/README.md)。生成器 build/check、JS 语法、仓库静态检查通过；最终资源包与隔离客户端启用文件字节一致。原版 Minecraft 26.3 实际显示截图已保存，客户端退出并保存世界。没有运行 NeoForge 或输电玩法测试。

## 接续

先依据用户对铜款的评议继续细调，其余三级暂缓。预览服务为本 session 的 `python3 -m http.server 8767 --bind 127.0.0.1`，exec 会话 53013，保留用于评审。游戏临时资源位于 `.local/wireless-power-art`，客户端已停止；不操作其他 session 世界或进程。资源 ZIP 位于忽略目录 `mods/ic2/build`，不提交。没有推送或发布整合包。
