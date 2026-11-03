# TeaCraft 采叶修复交接

2026-11-03，工作树为主仓库 `main`，开始基线 `bb0e7555`，开始时无未提交修改。用户授权修复成熟茶树右键采叶并保证剪刀分枝正常。

负责范围为新工程 `mods/teacraft`、统一构建入口、来源与许可及相关文档。生产逻辑只修改非剪刀交互回退值，版本为 `1.4.19-local.1`。没有修改其他模组或 `pack/mods.lock.json`，没有替其他 session 提交内容。

已完成完整源码构建、13 项原生回归、旧版同套失败见证、最终 JAR 原生回归、十模组 macOS 客户端实际鼠标操作及同世界保存关闭重启。证据、命令、哈希、测试夹具修正和未验证边界统一见 [验证报告](../verification/teacraft-harvest-local1/README.md)。

替换 JAR、安装说明、许可与校验文件位于 `.local/releases/teacraft-harvest-local1/`。仅本地交付，没有重新制作整合包、托管或推送。Windows 与远程多人未测试。

本任务临时目录为 `.local/teacraft-harvest-local1/`；准备过程还使用了原审计目录中的本任务构建日志。测试客户端、专服均已停止，未操作原有物流专服。隔离世界、失败启动报告及原始截图保留在任务忽略目录，不用作后续构建依赖。日常构建和测试继续使用 `./dev build teacraft` 与 `./dev gametest teacraft`。
