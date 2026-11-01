# 2026-11-01 物流模型侧面闪烁

## 范围和基线

用户要求修复游戏与网页共同出现的侧面闪烁。工作树 `/Users/observedobserver/Documents/GitHub/minecraft26-modpack`，分支 main，开工基线 `1ba20832`，开始时干净。只修改物流生成器、几何回归、生成模型和相关文档；无 Java 玩法改动。

## 结果

local3 / art-v3 删除带体与边框的重叠面，保持轮廓和 UV。全部 48 个传送带模型共面重叠 600 → 0，原 42 张 PNG 字节不变。完成完整构建、3 项几何回归、22 项 GameTests、资源及仓库检查，网页和实际游戏检查直线／转角／上下坡。完整证据和验收边界见 [验证记录](../verification/logistics-side-local3/README.md)。修复提交使用 `fix(logistics): remove overlapping conveyor model faces`。

## 运行状态与接续

- 试玩服 local3 继续运行，启动器 PID 26257，真实 Java 是其子进程；身份须以启动命令和运行目录复核。地址 127.0.0.1:25596，世界仍在 `/tmp/logistics-local1-verify/server/world`。
- 试玩客户端原先已经关闭，仅升级 `/tmp/logistics-local1-verify/client/mods` 中 JAR，保持关闭状态。服务器重启前后的两份离线玩家数据文件完全一致。
- 8769 网页服务保持运行，PID 记录 `/tmp/logistics-side-local3/web-8769.pid`，提供仓库评审目录。8770 旧网页服务与两轮隔离验收客户端均已停止。
- 临时材料 `/tmp/logistics-side-local3` 包括原始日志和旧版网页，只属于本次任务；重要 JSON、XML、截图已归档。测试专用平台位于 x/z 144–159、y=78/80；本轮强制加载票据已移除。没有删除玩家世界。
- 最终 JAR 已存 `.local/releases/logistics-neoforge-26.3.0-local.3.jar`，未公网发布、未推送远端。第三方光影、其他显卡和完整整合环境未验证。
