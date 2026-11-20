# IC2 高级采矿机的出货与模式切换

适用于 11 月 20 日综合试玩包中的 IC2 local35，高级采矿机的方块 ID 是 `ic2:advanced_miner`。

## 让箱子接住挖出的物品

把有空位的原版箱子贴在采矿机任意一面。机器挖到东西会直接送进能接收的相邻容器，无需弹出升级。机器没有内置产出槽，界面中间的 15 格用于放黑名单或白名单的样品。没有可接收的容器、容器已满，或相邻接口拒收时，剩余物品会在采矿机的位置变成掉落物。箱子装满后，机器仍会继续挖。[机器界面](../../mods/ic2/src/main/java/ic2/core/block/machine/container/ContainerAdvMiner.java#L10-L22) · [掉落逻辑](../../mods/ic2/src/main/java/ic2/core/util/StackUtil.java#L690-L707) · [相邻容器识别](../../mods/ic2/src/main/java/ic2/forge/EnvItemHandlerForge.java#L28-L66)

## 暂停后切换模式

服务器只在采矿机停机时接受「切换模式」和「切换到精确模式」。只要机器还在扫描，即使暂时没有挖到方块，按钮也不会生效。[模式按钮的服务端判断](../../mods/ic2/src/main/java/ic2/core/block/machine/tileentity/TileEntityAdvMiner.java#L369-L384)

1. 取出扫描器，等机器停止。也可以用拉杆给采矿机发红石信号来暂停。装了「红石信号反转升级」时，取出扫描器最直接。
2. 点「切换模式」，确认界面已经显示想用的黑名单或白名单。如果装了带配置的「采矿过滤升级」，实际开采按升级里的模式和清单判断，要改过滤规则就调整该升级或取下它。
3. 装回扫描器，或解除红石暂停。机器会从上次扫描的位置继续。想让它按新规则重查之前跳过的方块，就在恢复前点「重启采矿机」，让它从最上层重新扫描。

过滤规则按掉落物匹配。例如，关闭精确模式时，金矿石挖出的是粗金，白名单里应放粗金。[开采条件与扫描位置](../../mods/ic2/src/main/java/ic2/core/block/machine/tileentity/TileEntityAdvMiner.java#L172-L258) · [过滤优先级](../../mods/ic2/src/main/java/ic2/core/block/machine/tileentity/TileEntityAdvMiner.java#L291-L325)

## 核对记录

从 11 月 20 日综合包取出的 IC2 local35 JAR 与发布清单的 SHA-256 一致。核对了该 JAR 的模式判断与挖掘入口，两处行为也见于本仓库采用的 IC2R 上游快照。[上游源码](https://github.com/neo-industrial-mc/IC2R/blob/417fddb1fd23b926accc02b380cd658121f5c9e1/src/main/java/ic2/core/block/machine/tileentity/TileEntityAdvMiner.java) · [原生测试覆盖](../../mods/ic2/src/main/java/ic2/core/gametest/AdvMinerGameTests.java#L31-L113)

用整包里的 JAR 运行 `ic2:advminergametests.*`。相邻箱子收粗金的测试两次均通过。白名单跳过测试首轮失败，单独重跑通过，整组重跑也全部通过。偶发失败的原因尚未定位。满箱掉落与停机切换根据 JAR 和源码核对，本次未在客户端实际点击模式按钮。[此前同类偶发记录](../verification/ic2-boats-local35/README.md#回归与包内容)
