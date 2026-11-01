# 盾构机 HTML 策划 v1 验证

日期：2026-10-31。源码基线：`c238ea1f`。范围仅限概念美术、策划内容与浏览器交互。

交付：[单文件 HTML](../../design/tunnel-boring-art/v1/index.html)。文件大小 1,654,590 字节，SHA-256 为 `d61cc989cabf56b4ec2d853ea73e106811f91d8614e17080949b0e18161a53a0`。其他资产哈希见 [manifest.json](manifest.json)。

## 执行与结果

| 检查 | 实际操作 | 结果 |
| --- | --- | --- |
| 文档生成 | `python3 docs/design/tunnel-boring-art/v1/build.py` | 成功；8 张配方、72 个材料格；使用的 IC2 物品 ID 均在当前 `Ic2Items` 注册源码中存在 |
| 图片 | 内置 image_gen 生成两张图，人工查看；`sips -s format jpeg -s formatOptions 82` 转为项目 JPEG | 整机与六模块图均完整可读；原始生成提示词已保存 |
| 文件自包含 | 检查生成 HTML 的图片 data URI、内联脚本、内联样式与内部锚点 | 两张图均内嵌，无外部脚本、字体或图片请求；导航目标存在 |
| 浏览器 | Playwright CLI 独立会话 `tbm-concepts`，通过仅绑定 `127.0.0.1` 的临时 HTTP 服务打开 | 25 项检查通过，最终页面没有 JavaScript 异常或控制台错误 |
| 配置组合 | 点击普通采矿、海底穿行、岩浆区域、建筑隧道四个预设；移除吸水或施工组件 | 状态与缺失能力提示符合设计 |
| 管壁用料 | 三种地形 × 三种施工模式；玻璃候选切换 | 缺口模式为 0/6/16，完整衬砌为 16，关闭或缺施工模块为 0 |
| 响应式 | 1440、768、390 像素宽检查页面 scrollWidth，人工查看截图 | 最终均无页面横向溢出；窄屏施工纵剖面保留局部横向滚动 |
| 离线交互 | 页面载入后关闭浏览器网络，再点击普通采矿预设 | 交互正常；`file:` 直接打开被测试工具限制，浏览器验收因此采用 localhost |
| 文档链接与差异 | 本地 Markdown 相对链接检查、`git diff --check` 与暂存差异检查 | 通过 |

结构化结果见 [browser-checks.json](browser-checks.json)。截图见 [桌面封面](desktop.jpg)、[模块试装](config.png) 与 [手机配方](mobile-recipes.png)。

首轮发现默认 favicon 请求 404、窄屏配方与机型符号造成溢出，已修复为内嵌 favicon、可收缩布局与受限 SVG 宽度；修复后重新执行上述浏览器检查。

## 验证边界

没有修改 Java、真实配方资源、模组版本或发布清单，没有执行 Gradle、JUnit、GameTests、Minecraft 客户端或存档测试。图片属于概念设计，不是已完成的游戏模型；海底前端封闭、流体更新、冷凝产物与物料保存都仍需实现和游戏验证。没有发布网站或创建外部 Page。
