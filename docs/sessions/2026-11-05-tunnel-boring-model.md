# 盾构机实际模型与独立视觉评审

## 目标与范围

用户授权还原装车概念稿，先在网页迭代实际模型，不加载游戏。每轮建模之后必须由独立 Subagent 做视觉评审，不够还原则继续修改。

工作树 main，基线 `b2cdebf6`，开始干净。负责 `tools/tunnel_boring_assets.py`、`mods/ic2/art/tunnel-boring`、`docs/design/tunnel-boring-art/model-preview` 与本轮记录。模型独立于生产源码，暂不注册实体、升级模组或打包发布。

## 工作状态

- 生成真实立方体与 Box UV、PNG 图集、Blockbench 工程、Java 模型层与同源 WebGL 预览。
- 以 2.75×2.5 格车身安排两侧四模块和后位替换模块，整机含基础前端占地 3×3。
- 视觉迭代和独立评审逐轮保存在 `docs/verification/tunnel-boring-model-v1/`。
- 预览与截图临时目录 `.local/tbm-model`；任务自己的 HTTP 服务端口 61446。结束时记录服务是否保留。

具体完成结果和仍未验证内容见验证记录与资源 README。

## 完成与交接

最终 model-v1-r5 通过第五轮独立视觉复核，Blockbench 最终导入零警告／错误，网页和静态检查通过。Java 模型层未编译、游戏未加载。仅保留任务自己的 127.0.0.1:61446 HTTP 服务用于用户预览，两个临时 Playwright 会话收尾关闭。提交说明 `feat(art): model modular tunnel boring vehicle with reviewed web preview`。

保留预览进程 PID 69696，已用 lsof 核对只监听 127.0.0.1:61446。
