# 盾构机概念美术与 HTML 策划

## 目标与范围

- 用户授权制作概念美术、基础配方设计与含图 HTML 策划文档。
- 工作树为主仓库，分支 `main`，开始基线 `c238ea1f`。
- 负责 `docs/design/tunnel-boring-art/v1/`、本 session 文档与本任务验证记录；必要时仅向盾构机 Markdown 策划添加入口。
- 无线供电相关未提交目录与脚本属于其他 session，不修改、不暂存。
- 不实现模组、不改真实配方、不更新版本、不打包游戏、不发布公网。

## 设计依据

- 基于已讨论的玩家驾驶、模块组合、流体处理、缺口补壁与完整衬砌。
- 使用内置 image_gen 生成两张概念图，提示词保存在交付目录。
- 基础配方使用现有 IC2 注册材料与原版材料，但新配方仅是提案。
- HTML 应离线可用，嵌入图片和脚本，提供模块配置与管壁断面演示。

## 已完成

- 两张内置 image_gen 概念图，完整提示词与 JPEG 资产已保存。
- 八张基础配方提案，3×3 布局与材料数量由同一 JSON 数据生成。
- 单文件 `docs/design/tunnel-boring-art/v1/index.html`，含图片、模块试装、断面用料切换与海底施工图；已向 Codex 提交打开请求，工具返回 queued。
- Markdown 主策划增加 HTML 入口。游戏代码、配方资源、版本和存档未改动。
- 本次提交说明为 `docs: add tunnel boring concept art and interactive design dossier`；提交身份可按此消息在 Git 历史查询。

## 验证记录

- `python3 docs/design/tunnel-boring-art/v1/build.py` 成功；IC2 材料 ID、配方布局与内部链接已检查。
- Playwright 独立会话完成 25 项页面检查，1440/768/390 宽度没有页面溢出。人工查看整体美术、桌面封面、配置、施工与配方，以及手机封面和配方截图。
- 初轮窄屏溢出及 favicon 404 已修复并复查。测试工具限制 `file:` 导航，使用临时 localhost 服务检查；断网后交互正常，交付文件没有外部依赖。
- 证据与产物哈希见 [验证报告](../verification/tunnel-boring-art-v1/report.md)。不执行 Gradle 或游戏测试，本次没有游戏代码修改。

## 交接

- 下一步等待用户评审外观、驾驶位、组件辨识度与配方门槛；当前没有授权实现功能。
- 原始工具截图与执行脚本在忽略目录 `.local/tbm-concepts/`；关键截图和检查结果已归档。
- 本任务的 Playwright 会话 `tbm-concepts` 与临时 `127.0.0.1:63215` HTTP 服务在收尾关闭。没有操作其他 session 的进程。
- 无线供电相关未提交内容仍留在工作树，未纳入本任务提交。
