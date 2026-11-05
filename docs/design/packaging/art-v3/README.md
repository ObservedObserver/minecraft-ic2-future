# 打包模组 art v3：贴图、工作站与简化界面

日期：2026-11-04。用户反馈旧版贴图粗糙不好看、手动打包界面数字太多看不懂，并已接受由漏斗自动供料的打包站和拆包站。本稿保留 Claude Opus 5.5 子代理的设计稿。主 session 已集成、编译并进入实际客户端检查；通过项和边界统一见[local2 验证](../../../verification/packaging-local2/README.md)。

| 文件 | 作用 |
| --- | --- |
| `tools/packaging_art_v2.py` | `resources()` 返回 `{路径: 字节}`，路径相对 `mods/packaging/src/main/resources`；只用标准库和 Pillow，结果确定 |
| `mods/packaging/src/main/java/dev/packaging/client/CrateScreen.java` | 手持箱界面重绘：选物品 → 封箱，无数量控件 |
| `mods/packaging/src/main/java/dev/packaging/client/StationScreen.java` | 新增两种工作站共用界面 |

生成器不输出配方、标签、翻译或注册代码。主工具应在 `tools/packaging_assets.py` 的 `resources()` 之后合并本字典，覆盖同名旧贴图和模型。可选预览：`python3 tools/packaging_art_v2.py --out <临时目录>`，会写出原尺寸文件与最近邻放大图。

## 1. 像素方法

- 所有方块贴图都是 16×16，在调色板字母网格上用少量函数画出：两像素边框、3×3 角板、木板条、铁皮楞，再加逐点列出的细节（钉头、木纹、擦痕）。没有随机噪声、渐变或缩小的插画。
- 光源统一来自左上：上、左边框亮，右、下边框暗；内部紧贴上、左边框的一行一列为投影。相邻码放时明暗一致，不出现棋盘感。
- 每面一个整块元素（0→16），`cullface` 六面齐全，没有重叠或共面重复面。
- 木纹每块板 1–3 处短线，铁箱只留两个擦亮点，属于有节制的磨损，不做脏污。

## 2. 调色板

| 组 | 关键色 | 用途 |
| --- | --- | --- |
| 木箱 | `#A06C36` 基色、`#C08C4C` 受光、`#D8AA68` 高光、`#56371C` 板缝、`#3A2412` 钉头 | 三条横板、斜撑、木框 |
| 木箱金属 | `#B2B9C3`／`#6E7580`／`#343840` | 角板、顶部封带 |
| 铁箱 | `#596471` 基色、`#747F8C` 楞脊、`#444D58` 楞槽、`#96A0AC` 边框高光、`#CED3DA` 铆钉 | 竖向波纹、角铸件 |
| 铁箱封条 | `#C47028`／`#8E4C1A` | 顶面中缝封带、正面上下封扣 |
| 标签 | 木 `#EADBBA`＋阴影 `#D0BE98`；铁 `#E2E0D4`＋`#C4C1B4` | 12×12 标签，内部 10×10 |
| 工作站钢 | `#1C1E23` 至 `#A8B0BA` 六阶 | 外框、进料口、通风口 |
| 工作站木 | `#342214`、`#4E341F`、`#68462A`、`#845C38` | 侧面上部云杉板 |
| 打包强调 | `#76C456`／`#3E8834` 绿色 | “装入”方向 |
| 拆包强调 | `#F2B43E`／`#BA721E` 琥珀色 | “取出”方向 |

## 3. 方块与物品

| 资源 | 设计 |
| --- | --- |
| `wood_side` | 三条横木板，左下到右上斜撑，三颗钉头，四角铁板 |
| `wood_top` | 竖向盖板加一条横向铁封带 |
| `wood_front` | 侧面底板 + 标签：像素 2..13 为 1px 深色框，3..12 为 10×10 浅色卡，下、右各 1px 阴影，四角铁钉 |
| `iron_side` | 4px 一组的竖向楞（槽/脊/面/面），角铸件中心铆钉 |
| `iron_top` | 横向楞 + 中缝橙色封带 |
| `iron_front` | 标签同尺寸，框 `#282D35`、四角铆钉；上下边框各一个橙色封扣 |
| `*_empty_front` | 空壳不放置，正面与侧面相同（无标签） |
| `*_empty_top` | 敞口：近墙受光、远墙阴影、可见底板缝 |
| `station_side` | 两工作站共用：上部木板、中间钢带两铆钉、下部三个通风口 |
| `station_bottom` | 钢底板与中央方形出口 |
| `packing_station_top`／`unpacking_station_top` | 大进料口：平唇、两圈漏斗内壁、两根格栅；四边框中间有向内的三角标记，打包绿色、拆包琥珀色 |
| `packing_station_front` | 凹陷面板：绿色箭头向下插入带标签的封箱 |
| `unpacking_station_front` | 凹陷面板：琥珀色箭头从打开的箱中向上取出 |

模型：四个箱子模型路径与旧版相同（`empty_wood_crate`、`empty_iron_crate` 仍只是物品模型来源）。工作站 `packing_station`、`unpacking_station` 为整格立方体，北面为正面，`up`=进料口，`down`=底板，其余为侧面；方块状态 `facing=north/east/south/west` 对应 `y` = 0/90/180/270，与箱子一致。同时生成 `models/item/*` 和 `items/*`。

标签区不变：渲染器继续使用原版展示框 FIXED + 0.5 缩放，未改动 `CrateRenderer`。

## 4. 界面

原版风格：`#C6C6C6` 底、白/`#555555` 斜面、黑色圆角外框，槽位 `#373737`/白/`#8B8B8B`。所有文字都在纯色底上，不压在图案上；颜色均为 `0xff` 不透明，不加阴影。

### 手持箱 `textures/gui/crate.png`（256²，用 176×240）

- 左上 (8,23) 为所选物品／箱内物品；右上 (152,23) 显示当前档次的封箱图标。
- 中间一行名称，下一行一个数字：打包时“已装/容量”，封箱时“箱内数量”。
- (8,48) 160×8 进度条按“组”分格：木箱 8 格、铁箱 16 格，填充木色或钢蓝色。
- 第 66 行起为一到三行提示，第 100 行起为红色错误。按钮只有一个（打包“封装货箱”，拆包“全部拆出”）。
- 删除了 −1、+1、±一组和数量输入框。选中物品时服务端已自动取最大值；界面在背包可用数量变化时再发一次 `MAX(202)`，保持“能装多少装多少”。被选中的背包格加金色描边。

### 工作站 `textures/gui/packing_station.png`、`unpacking_station.png`

```text
 标题
 物品        12 / 512           成品
 [输入]━━┓  [████    ]       ┏━━━━┓
         ┣━━━━━▶━━━━━━━━━━━━━┫成品┃
 空箱    ┃                    ┗━━━━┛
 [空箱]━━┛
 状态（最多两行）
 [立即封箱]      [取回]
```

- 槽位坐标与菜单一致：输入 (26,46)、空箱 (26,80)、输出 (134,62，外加 26×26 成品框)、背包 (8,152)。拆包站贴图不画空箱槽和对应管线。
- 灰色管线把输入、空箱汇入箭头，再通向成品。缓冲进度条 (66,48) 48×8；数量居中在 y=37。状态 4 时箭头点亮（绿色/琥珀色）。
- 空槽显示幽灵图标：打包站空箱槽显示敞口箱，拆包站输入槽显示封箱。
- 只有打包站有两个按钮：(8,122) “立即封箱”=`StationMenu.FLUSH`(0)，(90,122) “取回”=`StationMenu.RECLAIM`(1)，悬停显示说明。拆包站在同一位置显示一行“自动运行”提示。
- 精灵位于面板外：幽灵空箱 (176,0)、幽灵封箱 (192,0)、亮箭头 22×15 (176,16)、进度填充 48×8 (176,32)。

## 5. 需要的翻译

原有键 `packaging.choose`、`packaging.seal`、`packaging.unpack_all`、`packaging.single_use`、`packaging.status.1..4` 继续使用。旧的 `packaging.quantity`、`packaging.max`、`packaging.minus_stack`、`packaging.plus_stack`、`packaging.amount` 不再被界面使用，可保留或删除。英文中 `—` 等字符可按需替换。

| 键 | en_us | zh_cn |
| --- | --- | --- |
| `packaging.choose` *(建议改文)* | Click an item below | 点击下方背包物品 |
| `packaging.capacity` | Holds up to %s stacks | 最多装 %s 组 |
| `packaging.amount.fill` | %s / %s items | %s / %s 个 |
| `packaging.amount.sealed` | %s items inside | 箱内 %s 个 |
| `packaging.hint.pick` | Pick the item to pack. Every matching stack in your inventory goes in, up to the crate's capacity. | 选择要打包的物品。背包里所有相同物品都会装入，直到装满。 |
| `packaging.hint.seal` | The bar shows how many stacks will go in. Press Seal to finish. | 进度条显示将装入几组。点击“封装货箱”完成。 |
| `packaging.hint.unpack` | Everything comes out at once; you need enough free inventory space. | 一次取出全部物品，背包需要足够空位。 |
| `block.packaging.packing_station` | Packing Station | 打包站 |
| `block.packaging.unpacking_station` | Unpacking Station | 拆包站 |
| `packaging.station.pack.input` | Items | 物品 |
| `packaging.station.pack.crates` | Crates | 空箱 |
| `packaging.station.unpack.input` | Sealed | 货箱 |
| `packaging.station.output` | Output | 产出 |
| `packaging.station.count` | %s / %s | %s / %s |
| `packaging.station.remaining` | %s left | 剩余 %s |
| `packaging.station.flush` | Seal now | 立即封箱 |
| `packaging.station.flush.tip` | Seal the items collected so far into a crate without waiting until it is full. | 不等装满，把已收集的物品立即封成一箱。 |
| `packaging.station.reclaim` | Take back | 取回 |
| `packaging.station.reclaim.tip` | Return the unsealed items to your inventory. Only works if everything fits. | 把未封箱的物品还给你；背包放得下全部时才会执行。 |
| `packaging.station.unpack.hint` | Runs automatically — feed it with a hopper | 自动运行，用漏斗供料即可 |
| `packaging.station.pack.status.0` | Waiting for items. Feed from a hopper or place them here. | 等待物品，可用漏斗供料或手动放入。 |
| `packaging.station.pack.status.1` | Needs an empty crate of this tier. | 需要空包装箱。 |
| `packaging.station.pack.status.2` | Collecting… seals automatically when full. | 正在收集，装满后自动封箱。 |
| `packaging.station.pack.status.3` | Output is full. Take crates out or put a hopper under it. | 产出已满，请取走货箱或在下方接漏斗。 |
| `packaging.station.pack.status.4` | Sealing crate… | 正在封箱… |
| `packaging.station.pack.status.5` | This item can't be packed. | 此物品不能打包。 |
| `packaging.station.pack.status.6` | Not enough inventory space to take everything back. | 背包空间不足，无法全部取回。 |
| `packaging.station.unpack.status.0` | Waiting for sealed crates. | 等待封装货箱。 |
| `packaging.station.unpack.status.1` | Waiting for a crate. | 等待货箱。 |
| `packaging.station.unpack.status.2` | Receiving crate… | 正在接收货箱… |
| `packaging.station.unpack.status.3` | Output is full. Take items out or put a hopper under it. | 产出已满，请取走物品或在下方接漏斗。 |
| `packaging.station.unpack.status.4` | Unpacking… | 正在拆包… |
| `packaging.station.unpack.status.5` | Only sealed crates can go in here. | 只能放入封装货箱。 |
| `packaging.station.unpack.status.6` | Not enough inventory space. | 背包空间不足。 |

标签宽度：输入 38px、空箱 34px、输出 40px，超出部分截断；中文两字、英文一个短词即可。

## 6. API 假设（由主 session 核对）

- `GuiGraphicsExtractor.blit(RenderPipelines.GUI_TEXTURED, Identifier, x, y, u, v, w, h, 256, 256)`，与仓库内暮色 `UncraftingScreen` 用法相同；`text(font, ..., x, y, color, false)`、`item(stack, x, y)`、`fill(...)`。
- `Button.Builder.tooltip(Tooltip.create(...))`；`font.split(...)`、`font.width(FormattedCharSequence)`；`FormattedCharSequence.EMPTY`。
- `StationMenu`（包 `dev.packaging`）需提供：`public final boolean unpacking`、`public final ContainerData data`（0 缓冲、1 目标容量、2 状态 0–6、3 剩余产出）、`public static final int FLUSH = 0, RECLAIM = 1`、槽位顺序 0 输入、1 空箱、2 输出、其后背包。拆包站的空箱槽应 `isActive() == false`，否则会出现悬停高亮。
- 屏幕注册：`StationScreen::new` 绑定工作站菜单类型；`CrateMenu` 接口未改动，仍使用 `SELECT+槽位`、`SEAL 200`、`UNPACK 201`、`MAX 202`。

## 7. 尚未验证

未执行生成器、未编译、未在游戏中查看。需主 session 检查：贴图在光影开/关下的明暗、GUI 缩放 2/3/4 下文字是否溢出、中英文长度、拆包站缺槽的悬停表现、工作站各朝向正面是否正确。

## 8. 主 session 集成调整

工作站统一命名为“打包台／拆包台”。数量改为紧凑的 `23/512`，中央文字可用宽度扩大到 66px，避免铁箱 `1024/1024` 被截断。新增 (82,18) 只读缓存物品图标（菜单末尾槽 39，不改变既有输入输出和背包槽索引），只显示样本一件且禁止取走；解决输入被收集后不知道当前装什么的问题。封箱按钮要求有物资、有空壳且成品格空，拆包成品满时显示堵塞提示。生产注册、翻译、保存与能力接口均由主 session 完成。

实际模型调用记录见[model.json](model.json)。这是 Claude Code 的自定义 subagent，在独立 Git worktree 完成；没有用其他模型冒充。生成器初稿由子代理写成确定性 Pillow 源码，生产贴图直接从像素格生成，不使用缩小的概念插画。
