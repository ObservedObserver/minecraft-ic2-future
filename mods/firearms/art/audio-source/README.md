# 枪声素材入口

本目录保存模组用到的 GTA V 原始音频。素材来自用户之前提供的局域网备份。[来源、流编号与校验值](provenance.json)

2026-11-13 已将服务提供的完整 638 个音频和 manifest 另行备份到本机 `.local/reference/gta5-weapon-sounds/2026-11-13/`，包含普通狙击与重狙素材。后续扩枪优先读取这份备份，详见 [素材库索引](../../../../docs/design/firearms-audio-library.md)。

## 当前选用

火神机枪使用素材库中标为「加特林」的两个片段。`spl_minigun_player_1.mp3` 后半段用作转管声，`spl_minigun_player_3.mp3` 的持续段用作连射声。两段都在稳定区内交叉淡化，导出为单声道循环。单独重建这两层可运行 `python3 mods/firearms/art/vulcan_audio.py`。

local13 的 98K 另选 `snp_rifle_1.mp3`，流 29250624。`kar98k_assets.py` 生成单声道开火及低通空间声，来源见同目录清单。

- `carbine_shot_1.mp3`：原文件 `spl_prog_ar_player_1.mp3`，流 26692708。
- `carbine_shot_2.mp3`：原文件 `spl_prog_ar_player_5.mp3`，流 353710945。
- 两份均来自资源页推荐的程序化步枪音效，约 0.4 秒。没有证据确认它们就是 GTA 制式卡宾枪最终混音，不能这样命名或宣传。

候选声音的筛选依据是来源说明、解码时长、起音与衰减包络。标注 Service Carbine 的 `mgn_sml_sc__l_*` 只有 0.15 秒且末段仍有较强能量，本轮未直接拿它们充当完整单发；没有把不同层任意混成变体。

[selection.json](selection.json) 明确选择两个开火变体，等权随机；旧第三个占位已删除。增益 0.78，起始 0.3 毫秒和末尾 12 毫秒淡化，保留主体与尾音。空间枪声从第一份低通至 1800 Hz、增益 0.55 得到，这是本模组的空间版本，并非 GTA 独立远枪原音。机械／衣料、空击和命中提示暂时仍为原创合成声音。

## 重新生成

运行 `python3 mods/firearms/art/build_assets.py`，再运行 `./dev build firearms`。生成时使用 FFmpeg，转为单声道 44.1 kHz Vorbis，限制峰值并补偿限制器延迟。构建只用本目录，不依赖 LAN 服务持续在线。运行游戏不需要 FFmpeg。

`selection.json` 的 `events` 每项列出实际源文件与滤镜；有明确选择时缺文件直接报错，不悄悄混回占位音。删除某事件的选择后，会回到同名 WAV → FLAC → OGG → MP3 的自动导入；无文件才合成占位。默认开火自动导入寻找 `_1`、`_2`、`_3`，只有第一份时复用它。

可另行替换 `mag_out`、`mag_in`、`bolt`、`carbine_reload`，分别对应拔匣、插匣、拉机柄与衣料；不改变动作时间点。第一人称开火即时播放，服务端不把同发空间声回播给自己，命中提示仍等服务器确认。

素材说明限定个人学习／私服模组参考。GTA 音频属于其权利人，不归本项目原创素材许可覆盖；生产包附有 `THIRD_PARTY_AUDIO.md`。本轮仅制作本地独立试玩包，未上传公网。
