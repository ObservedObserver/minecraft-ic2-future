# 物流真实输入验收

基线 `647096fe`，工作树开始干净。用户要求实际测试上坡、下坡、转弯和 Shift＋滚轮，有问题修复后更新试玩服。使用独立 LogiKeys 测试角色与坐标 98–118 区域，保留 LogiVerifier 的原有测试线路和物品。测试客户端通过本地 JLI 原生启动器保留 macOS 应用身份，让 CUA 能绑定实际 SDL 窗口。专服为本任务此前启动的 127.0.0.1:25596。

复现快速 Shift＋滚轮读取旧 player 输入导致快捷栏变化。修复范围：LogisticsClient 即时键映射／累计滚动轴、RouteHeight 高度反馈、中英文本与 local2 版本；资源检查增加显式 --report，避免覆盖 local1 历史报告。暂不提交诊断探针和运行目录。

最终 local2 SHA-256 `ca21f78a2188c7e7720e75dc8fec4e102906792203fede9687ac1e5490a7a9c1`。22 项原生测试通过；真实输入最终 6 次快速组合、上下坡、转弯及运输通过。试玩服务器 launcher PID 91831、试玩客户端 PID 92035；验收客户端 PID 92036 已停止。完整证据见 `docs/verification/logistics-input-local2/README.md`。
