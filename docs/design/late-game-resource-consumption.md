# ICR 后期资源用途讨论

日期：2026-11-05。状态：设计讨论，未确定新玩法、配方或数值，不代表功能开发授权。

本轮以 `main` 上 2026-11-05 的 `fix(art): match interchangeable boring heads to actual block dimensions` 提交为源码基线，定位标识 `42ab667b`。IC2 源码版本为 `26.3.0-local.24`，开工时工作区干净。本轮没有取得玩家存档或现场产量，下面的配方关系来自源码，过剩程度来自用户游玩反馈。

用户希望保留增加产出的爽感，通过新玩法和科技树给后期材料增加用途。用户反馈火药获取过易，自动种树后的木炭充裕；原煤和橡胶仍需要花时间取得，目前尚可接受。不能把这项讨论记录为现有配方有 bug，也不能直接视为授权削弱木炭、火药或农业。

根据这些反馈，我建议优先设计工程爆破与建设用途，再考虑远征补给和科研。新用途需要让玩家愿意开展下一项活动。只把成品配方变贵，或者给现有设备加维护费，无法保证增加乐趣。

当前产线可以长期生产，装备和工程却会陆续做完。新增需求也会有饱和点。设计目标应是让材料能支持下一次值得做的行动，并允许暂时没有需求的产线停机，不追求让所有工厂永久满负荷。

本轮核对到的资源关系如下。

| 当前内容 | 源码依据 | 对设计的影响 |
| --- | --- | --- |
| 木炭 1:1 打成与原煤相同的煤粉 | [木炭配方](../../mods/ic2/src/main/resources/data/ic2/recipe/macerator/charcoal_to_coal_dust.json)、[煤粉标签](../../mods/ic2/src/main/resources/data/c/tags/item/dusts/coal.json) | 自动木材供应能进入接受煤粉的制造链；原煤紧缺与碳材料供应充裕可以同时存在 |
| 4 煤粉制碳纤维，2 碳纤维制碳网，碳网压成碳板 | [碳纤维](../../mods/ic2/src/main/resources/data/ic2/recipe/shaped/carbon_fibre.json)、[碳网](../../mods/ic2/src/main/resources/data/ic2/recipe/shapeless/carbon_mesh.json)、[碳板](../../mods/ic2/src/main/resources/data/ic2/recipe/compressor/carbon_mesh_to_carbon_plate.json) | 新碳材料用途应接受这条既有供应链，不重新强制使用原煤 |
| 煤粉经煤球、压缩煤球、煤块链制工业钻石 | [煤球](../../mods/ic2/src/main/resources/data/ic2/recipe/shaped/coal_ball.json)、[压缩](../../mods/ic2/src/main/resources/data/ic2/recipe/compressor/coal_ball_to_coal_block.json)、[煤块](../../mods/ic2/src/main/resources/data/ic2/recipe/shaped/coal_chunk.json)、[工业钻石](../../mods/ic2/src/main/resources/data/ic2/recipe/compressor/coal_chunk_to_industrial_diamond.json) | 木炭也能承担这条链的碳投入；它仍需要辅料和加工，不是无成本生成钻石 |
| 硝石粉、煤粉、硫磺粉各 1 制 3 火药；1 砂岩提取 9 硝石粉 | [火药](../../mods/ic2/src/main/resources/data/ic2/recipe/shapeless/gunpowder_from_saltpeter.json)、[硝石](../../mods/ic2/src/main/resources/data/ic2/recipe/extractor/sandstone_to_saltpeter_dust.json) | 工程药包可以直接消耗现成火药，同时给上游三种原料形成需求 |
| 3 火药提取 1 硫磺粉 | [提取配方](../../mods/ic2/src/main/resources/data/ic2/recipe/extractor/gunpowder_to_sulfur_dust.json) | 与上述火药配方组成的往返不会净增硫磺，不能仅凭可逆路径判定复制问题 |
| 碳转子需要碳板与碳网，风力运行已有转子损耗 | [叶片](../../mods/ic2/src/main/resources/data/ic2/recipe/shaped/carbon_rotor_blade.json)、[转子](../../mods/ic2/src/main/resources/data/ic2/recipe/shaped/carbon_rotor.json)、[运行逻辑](../../mods/ic2/src/main/java/ic2/core/block/kineticgenerator/tileentity/TileEntityWindKineticGenerator.java) | 现有体系已有持续消耗，不能假定一切都只花一次材料；是否追得上树场需测量 |
| 石粉、沙和黏土已能进入建筑泡沫链，工业 TNT 已存在 | [泡沫粉](../../mods/ic2/src/main/resources/data/ic2/recipe/shaped/cf_powder.json)、[泡沫](../../mods/ic2/src/main/resources/data/ic2/recipe/canner_enrich/construction_foam.json)、[工业 TNT](../../mods/ic2/src/main/resources/data/ic2/recipe/shaped/itnt.json) | 新工程设备应增加可控施工能力，避免只重复现有材料和炸药 |

以下候选全部是本轮建议。

| 候选 | 玩家实际做什么 | 主要消耗 | 回报与重复使用原因 | 主要限制 |
| --- | --- | --- | --- | --- |
| 定向工程爆破 | 标记厂房基坑、地下大厅或道路切口，预览范围后分批清障 | 火药制工程药包，可搭配普通包装材料及 EU | 花材料换精确施工与少量人工整理；每个新工地再消耗 | 必须比现有工业 TNT 更便于控制；清障也会产出石料，不能直接称为总资源净消耗 |
| 基建施工 | 配合盾构铺设隧道管壁、建设基地连接通道；后续再考虑按模板铺装 | 玩家建材、石粉制品及 EU；可研究新工具专用碳耗材 | 工程规模决定材料需求，完成后留下可使用的建筑 | 盾构当前只有模型和策划；保持用户偏好的缺口补壁，不能为了耗料强制完整衬砌 |
| 远征补给 | 为新增移动设备装入推进燃料，选择载重、续航和补给点 | 火药衍生的游戏燃料、木炭及碳部件，具体路线待定 | 花材料换长途移动和运载便利，每次实际出行产生消耗 | 必须有独立移动价值；现有普通喷气背包用沼气，不能把新燃料建议写成现有机制 |
| 工业试验与科研 | 制作试验件、搭试验装置，在明确条件下完成工程项目 | 多种加工品、碳材料、药包与 EU | 解锁新设备、施工模式、载具模块或外观，给产线提供阶段目标 | 科研解锁有终点，只能延长发展阶段；无限提交同一材料换百分比容易变成挂机等待 |

工程爆破是我建议最先细化的候选。可以从一种工程药包和一种定向施工设备开始：玩家选定一个厂房基坑，界面显示边界、药包预算和收料需求，供料后按段施工。每次施工都应带来可见的空间变化。药包的价值来自少补挖、少破坏界外方块和少整理，单纯把爆炸半径扩大不足以形成新玩法。

基建适合承接已有盾构计划。用户已提出海底隧道和补壁需求，材料消耗有实际用途。但基础钻头、电池、缺口补壁及驾驶方向应继续按[既有盾构策划](tunnel-boring-machine.md)推进。本轮不能直接给原有电钻加入磨损，也不能把碳耗材改成已确认的盾构前置条件。若尝试碳耗材，可为新设备设计可更换工作件，并比较它带来的施工便利是否值得持续制造。

两条工程路线也有共同局限：挖掘得到的矿物和石料可能多于投入。测试必须把回收材料算进去。矿道方案可能主要消耗火药和碳，同时继续积累石料；这种结果可以接受，但结论要按资源分别写。不能仅看药包数量减少便说整个经济已经平衡。

远征补给适合喜欢出门探索的玩家。新载具或推进模块应提供装载、续航或操作方面的明确用途，材料在行动中消耗，停放时不扣。若只能提供现有装备已经足够好的能力，就不值得为了资源消耗再做一套系统。它也不应成为进入暮色或通过既有 Boss 的强制补给门槛。

科技树可以围绕实际工程递进：先掌握定向施工，再学习预制构件与组合施工，最后通过试验解锁远征设备。每个节点至少提供一种新的操作或组合，不要求把已有机器全部重新研究一次。重复科研若继续存在，需要不同试验任务及有吸引力的回报；这项内容规模应在单个工程玩法证明有趣后再评估。

配方定值前，建议先记录一套代表性树场和火药产线在玩家通常游玩时长内的真实净产量，再记录一次典型工程或出行需要的材料。当前没有这些数据，不把估计产率写成事实。

比较候选时需要看以下结果。

- 玩家是否愿意在没有研究积分奖励时仍使用这项能力。
- 一次活动投入多少火药、碳材料、原煤、橡胶和 EU，回收了多少其他材料。
- 新玩法消耗的是否主要是已过剩的材料，还是把负担转移到了仍紧缺的橡胶和原煤。
- 玩家是在选择路线、规划工地、配置补给，还是单纯等待机器烧掉库存。
- 做完第一项活动后，是否自然产生第二个使用场景；没有新目标时，产线是否可以安心停机。

本轮仅新增讨论文档，静态检查配方与源码引用、本地链接和 Git 空白。没有执行构建、游戏测试或玩家存档测量，也没有变更生产配方、版本或交付包。
