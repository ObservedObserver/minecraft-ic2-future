# World Map 快捷键保存核查

日期：2026-11-10。用户反馈世界地图快捷键重启后丢失。本轮仅诊断，未修改生产模组、整包、锁清单或玩家配置。

## 结论

**按用户最新的 Control＋G 例子已实机复现。** 原生按键菜单设置成功并正确保存，正常退出、新 JVM 启动时加载失败而变成未绑定。当前版本的 NeoForge 组合键读取缺陷能够解释此例；并非 IC2 冲突导致快捷键无法保存。尚未修复。

当前包为 Xaero’s World Map 1.47.1、Minimap 26.6.1、XaeroLib 1.8.3、NeoForge 26.3.0.83。

隔离十四模组客户端中，世界地图全部 7 个按键改为普通单键 F10 后调用原生 Options.save，正常退出并启动新 JVM，7 个全部保留。原版背包键和小地图新建路标键作为对照，也保留。因此不能把用户现场直接归因为 World Map 普通按键必然重置。

另确认组合键读取缺陷：给隔离 options.txt 写入标准组合键格式 `key_gui.xaero_open_map:key.keyboard.m:SHIFT` 与原版对照 `key_key.inventory:key.keyboard.e:CONTROL`，启动时两个绑定均报 Invalid keyMapping / NumberFormatException，并进入 unbinding 分支。此缺陷不限于世界地图。用户最新明确将打开地图改为 Control＋G，当次可用、退出重新加载后失效；这与该组合键读取缺陷相符。

## 原因

World Map 的 ModClientEventsNeoForge.onRegisterKeyMappings 正常订阅注册事件，注册发生在 Options.load 之前。快捷键使用游戏 options.txt 保存，不在地图区域缓存或 world-map 配置档中。

当前锁定 NeoForge 的 patched Options.processOptions 在解析 `:SHIFT` / `:CONTROL` 后缀之前，先调用 `InputConstants.getKey(newValue)`。整个组合键字符串被当成一个键名解析，抛出异常，后续拆分修饰键的代码无法执行；catch 将绑定设为 UNKNOWN。下次保存还会写回未绑定。

源码核对位置为 `mods/ic2/build/moddev/artifacts/minecraft-patched-26.3.0.83-sources.jar` 内 `net/minecraft/client/Options.java`，1669–1685 行；这是本地构建依赖产物，不作为稳定文档链接。

## 证据与边界

- `first-options.txt` / `second-options.txt`：普通单键保存和重启结果。
- `modifier-errors.txt`：组合键加载异常及调用栈。
- `modifier-options.txt`：组合键测试退出后保存结果。
- `client-mods.json`：本轮生产 JAR 与临时测试探针哈希。
- `KeyProbe.java`、`run.py`、`modifier.py`：隔离探针和本轮脚本备份；执行用副本在 `.local/worldmap-keybind-audit`。运行目录为仓库根目录。首次脚本预期全新隔离目录，不应用于玩家实例，也不作为通用可重复安装工具。

普通单键通过代码设置并执行原生保存，组合键以标准保存格式注入隔离文件；未宣称操作系统键鼠菜单完整验收。此次仅到标题画面，不进入玩家世界；macOS 客户端，Windows 与用户现场未测试。用户先描述为只有世界地图恢复默认，随后提供具体配置为 Control＋G、重启后不能用。以最新具体例子为准，不把口头的“恢复默认”当作已经观察到 M 键重新绑定的证据。

临时规避组合键缺陷可使用不带 Shift/Ctrl/Alt 修饰的独立按键；尚未制作修复，也未验证更换 NeoForge 或 World Map 版本是否解决。

## 用户澄清后的菜单路径补测

用户明确仅 World Map 恢复默认后，在另一全新隔离实例补测原生 KeyBindsScreen：逐项选中 7 个世界地图按键，以 keyPressed/keyReleased 派发 F10，调用 onClose，使用 OptionsSubScreen.removed 的实际保存路径；探针不直接调用 Options.save。正常退出并启动新 JVM 后，7 个全部仍为 F10，原版背包与小地图新建路标两个对照也保留。证据在 ui/。

这覆盖真实菜单类与事件处理、退出菜单保存和 JVM 重启，未声称操作系统物理鼠标键盘验收。此轮普通单键未复现重置。随后用户明确 Control＋G，因此继续按实际组合键验证；不宣称恢复默认与未绑定是同一现象，也不宣称已经修复。

## Control＋G 原样复现

以原生 KeyBindsScreen 设置世界地图打开键：按下 Control、按下 G、释放 G、释放 Control，退出菜单触发实际保存。未直接编辑 options.txt，也未直接调用 Options.save。其余世界地图键和两个对照按键仍设普通 F10。

1. 设置后内存值为 `key.keyboard.g:CONTROL`。
2. 首次正常退出后 options.txt 为 `key_gui.xaero_open_map:key.keyboard.g:CONTROL`。
3. 第二次启动日志报 `Invalid keyMapping gui.xaero_open_map = key.keyboard.g:CONTROL, unbinding`，异常为 `NumberFormatException: For input string: "g:CONTROL"`。
4. 标题画面探针读取打开地图键为 `key.keyboard.unknown`；其他世界地图 F10 按键与对照项仍保留。
5. 第二次正常退出后文件中打开地图键也变成 `key.keyboard.unknown`。两次 JVM 正常退出，返回码均为 0。

证据与临时测试源码在 control-g/。此项通过菜单类事件派发验证，不代表操作系统物理键鼠或 Windows 平台验收。无生产文件修改。
