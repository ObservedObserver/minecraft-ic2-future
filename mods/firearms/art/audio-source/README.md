# 枪声素材入口

此目录目前没有用户音频；生产包使用原创合成占位声音。

将卡宾枪的单发声音命名为 `carbine_shot_1.wav` 放在本目录，再运行 `python3 mods/firearms/art/build_assets.py` 与 `./dev build firearms`。也接受 FLAC、OGG、MP3，同名时按 WAV → FLAC → OGG → MP3 优先。建议保留无损原文件，不先转成 MP3。

可额外提供 `carbine_shot_2.wav`、`carbine_shot_3.wav`，游戏随机选择三个变体；只有第一份时，三个槽位都使用它，不混入旧占位枪声。生成时转为单声道 44.1 kHz OGG，并做峰值限制；不会自动裁去尾音。请提供一次完整单发，而非连续扫射、循环片段或混有其他游戏声音的录屏。

`carbine_distant.wav` 可独立替换其他玩家位置发出的空间枪声。`mag_out.wav`、`mag_in.wav`、`bolt.wav`、`carbine_reload.wav` 分别对应拔匣、插匣、拉机柄与衣料动作；枪声替换不改变这些动作节点。原始素材不需要进入生产 JAR。

声音走原版“玩家”音量通道。第一人称枪声立即播放；服务端不再把同一发空间枪声回播给开枪者。命中提示等待服务端结果。
