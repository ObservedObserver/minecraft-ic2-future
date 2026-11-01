# 物流 local3：传送带侧面共面闪烁

2026-11-01，源码基线 `1ba20832`。用户报告游戏和网页预览中的传送带侧面持续闪烁，本轮修复实际生产模型，并更新已有本地试玩环境。

## 根因与改动

旧带体横跨 x=0…16，左右边框也在相同外侧坐标绘制完整面；转角后沿又与边框相交。侧面、底面和部分端面在同一平面重复覆盖。深度测试无法稳定选择材质，出现黑色带体与边框交错。网页直接读取同一套模型，因此也能复现，不能只在网页加深度偏移来掩盖。

`tools/logistics_geometry.py` 在共同旋转前裁剪长方体表面：删除被遮住的面，部分外露面拆成矩形单面元素，按原 UV 范围插值；同一外表面由后绘制的边框保留。几何轮廓、坡度、42 张 PNG 和动画元数据不变，无运输、输入、配方或存档格式修改。

三档 × 八种形状 × 运行／暂停，共 48 个传送带模型，检查得到的正面积共面重叠从 **600 对降到 0**。这是包含内部、底部面的模型统计，不能解释为 600 个分别可见的故障。全部模型与资源重新生成，网页内嵌模型同步更新，版本为 local3 / art-v3。

- [修复前几何](before.json)、[修复后几何](after.json)、[资源校验](static-check.json)。
- [旧网页侧面](web-before.png)可见黑块与铜色混杂；[新网页侧面](web-after.png)和[转角](web-turn.png)保持完整边框与入口。

## 本轮实际验证

| 层次 | 操作与结果 |
| --- | --- |
| 旧版见证 | 从基线 Git 读取旧模型；旧网页单件中速带低角度观察到明显黑块混杂，几何审计检出重叠。 |
| 几何回归 | `python3 tools/test_logistics_geometry.py`，3 项通过。独立计算直线外表面积 674，检查缺口侧面 UV，并遍历全部 48 个模型。 |
| 资源与构建 | `python3 tools/logistics_assets.py build`、`check --report docs/verification/logistics-side-local3/static-check.json`、`./dev build logistics` 通过；最终 JAR 内生产资源逐字节匹配源码。 |
| 原生回归 | `./dev gametest logistics`，本轮 [XML](gametest.xml) 中 22 项 `logistics:*` 通过。 |
| 仓库静态检查 | `./dev check` 通过：10864 个 JSON，8 模组锁文件保持原样；`git diff --check` 通过。 |
| 网页观察 | 单件中速直线、左转入、上坡，拖动至低角度检查外侧，没有旧版黑块交错，局部入口未被误裁掉。 |
| 真实游戏 | 最终 local3 JAR 的 macOS 隔离客户端，先连接已有 local2 专服观察直线、转角、上坡、下坡；再连接更新后的 local3 专服确认下坡暂停状态及渲染。没有测试探针。 |
| 保存与更新 | 正常 `save-all flush`、停止服务器、只替换物流 JAR、启动同一世界；两份离线玩家数据文件 SHA-256 在重启前后相同。 |

实际游戏截图：[直线](game-straight.png)、[转角](game-turn.png)、[上坡](game-up.png)、[下坡暂停](game-down-idle.png)、[最终 local3 客户端／专服组合](game-down-idle-final.png)。截图使用 CUA 观察、游戏 F2 保存。RCON 仅布置 144–159 区域的独立观察场景、移动测试角色和读取方块状态；未覆盖用户原场景。红石下方供电后，最终 `execute if block ...[shape=descending,running=false]` 返回 Test passed，见 [运行记录](play-update.json)。首轮使用 `run say` 的查询返回空文本，不将它单独当作状态证据。

本轮从多个视角观察没有看到旧版材质互相抢占，几何检查进一步证明本次根因已消除；静态截图本身不能证明所有时间或所有显卡上的表现。未执行第三方光影、其他平台或完整整合包验收，也没有重测 local2 的全部原生按键场景。

## 交付

`logistics-neoforge-26.3.0-local.3.jar`，165756 字节，SHA-256：

```text
908c4396a6bf05a57cc81e4def480f97b65d52284ab185c084d7316db3be4a28
```

[产物信息](artifact.json)、[部署副本哈希](deployed-hashes.json)包含试玩服、试玩客户端、隔离验收客户端和 `.local/releases` 的一致性结果。未修改 IC2、暮色、八模组包或发布锁。

- 本地试玩服：`127.0.0.1:25596`，沿用 `/tmp/logistics-local1-verify/server/world`。
- 运行进程记录：`/tmp/logistics-local1-verify/play-processes.json`。试玩客户端在本轮检查时已由用户关闭，只更新其 JAR，没有重新打开。
- 网页预览：`http://127.0.0.1:8769/`，提供修复后的资源。
- 专用 LogiKeys 客户端、旧版网页对照服务已关闭；本轮增加的强制加载票据已移除。
