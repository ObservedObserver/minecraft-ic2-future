# 盾构机 local28 仓库、Tab 与自动驾驶

基线：2026-11-05, chore(release): package and host boring machine local27，bfb86c82；开工 main 干净。

用户授权：保留入口，整车装配／核心货仓／管壁材料三 Tab；基础货仓 54 格、扩展总 108 格；独立管壁仓 27 格、升级 54 格；乘员在座可选自动前进，遇停机条件关闭；完整测试、完整十一模组打包和 LAN 更新。潜影盒自动打包仅未来计划，本轮不实施。

实现计划：保留旧槽编号，新增仓储槽；材料选择独立保存，旧库存迁移无复制／丢失；菜单按服务端 Tab／分页控制操作，隐藏槽不得通过客户端包访问；模块卸下／降级须先清空将失去的空间。自动驾驶不保存、不无人运行、不常载，保持租约与失焦保护，F7 切换，S 取消后倒车，F8 停车装配。

验收范围均已执行，结果见下方与验证目录。

JDK25 `.local/logistics-art/runtime/jre.bundle/Contents/Home`。本轮运行 `.local/boring-storage`，证据 `docs/verification/boring-storage-local28`。锁与 LAN 在完成验收前仍为 local27。

## 已完成验证

完整构建、12 JUnit、721 全量、70 精确最终 JAR 专项通过。首次全量遇到已知无线 loading 票据断言，原 XML 保留；独立和同源码全量通过。实际客户端旧 local27 JVM 存档升级后 76 砖迁移、组件物品和旧末槽保留；所有真实 Tab／分页／样本／F7／F8、自动中性心跳、缺料／满仓／失焦停机和不自启通过。最终小数位置 (0.5,101,-2.775)，11/40 已付费行走，完整 JVM 重启全部 170 槽、EU、选择和进度一致。测试探针经原 Screen 鼠标事件、容器网络和 KeyMapping 进入生产逻辑，没有发送虚假的前进包维持自动。

最终交付已完成：源码语义提交 2026-11-05, feat(ic2): add tabbed boring storage and attended auto drive；完整包 local28、锁历史归档、LAN 首页原子更新和全量下载校验完成。生产 JAR 9,173,852 字节，SHA-256 630d1b792d9a41d0bb190f3c9a9337ade4923bd517d4931dbcf450cc65ae42cb。已有 LAN 192.168.1.6:8778 监听 PID35428 保持，旧 192.168.1.5 服务不动。

最终 ZIP 52,832,937 字节，SHA-256 c73201aad8f05774bb898fdd9d86994fdf7626c60a13d51c3e40f385d8c670ce；LAN http://192.168.1.6:8778/ 最新完整包置顶，全部链接 HTTP 200。Windows 原生／光影／多人长期负载未实测，潜影盒自动打包未实现。只留下已有 LAN 服务，自己的测试 JVM 均正常退出。
