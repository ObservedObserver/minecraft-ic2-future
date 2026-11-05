# 打包模组 local1 开发

用户已接受木、铁两档提案并授权推进，要求内容标签放大到物品展示框的观感。开始基线为 2026-11-04 的 `docs(packaging): revise proposal for wooden and iron crates`，提交 `3d3fb1ea`，main，工作树干净。

本任务负责 `mods/packaging`、`tools/packaging_assets.py`、构建入口的 packaging 注册、打包设计和验证记录，并同步维护文档。保留其他模组既有玩法及历史发布清单；新完整包在验收完成后更新当前锁定清单。前两轮提案在本轮获得功能开发授权；木箱 8 组、铁箱 16 组及配方作为首版试玩值。

已完成：独立工程、原生模型与大标签、菜单与物品守恒、原生回归、候选 JAR 客户端和保存重启验证。标签使用原版 ItemFrameRenderer 的 FIXED 显示与 0.5 缩放作为比例对照。32 项最终 JAR 原生用例、十一模组客户端菜单、保存重启、光影开关与安装检查均通过，完整证据见[local1 验证](../verification/packaging-local1/README.md)。

开发目录 `.local/packaging-local1`；复用仓库 `.cache/gradle` 和已有 Java 25 `.local/logistics-art/runtime/jre.bundle/Contents/Home`，不复制工具链。开始可用空间约 23 GiB。生产代码提交 `abdc6c26`。本任务创建的客户端和测试 JVM 均已退出，最终安装实例的临时探针已移除；未操作既有物流服务。完整包在 `.local/releases/Minecraft26.3-Full-Packaging-local1.zip`；旧十模组锁定清单已归档，当前清单为十一模组。未推送远端或启动下载服务。
