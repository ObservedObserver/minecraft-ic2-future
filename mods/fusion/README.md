# IC2 Fusion

Minecraft 26.3 与 NeoForge 26.3.0.83 的独立 IC2 扩展。生存配方、环堆施工图、试环与冷机操作见[玩家图文手册](../../docs/guides/ic2-fusion/README.md)。游戏内可用书和 IC2 铜板合成操作手册。[玩法终案](../../docs/design/ic2-fusion-reactor-final.md)

## 构建与验证

在本目录使用 Java 25 运行以下命令。默认依赖仓库的 IC2 local41 JAR，也可以用 `-Pic2Jar=/absolute/path/to/ic2.jar` 指定同版本依赖。

```sh
./gradlew build gameTestJar runGameTestServer
```

生产 JAR 位于 `build/libs/`，测试模组位于 `build/test-libs/`。安装时 IC2 与扩展各放一份。客户端与服务端使用同版扩展。原生测试包括实物罐装机、电解机、合成手册、零进度育棒到四十盒燃尽的双涡轮并网与裂变对照、炼钢、热端堵塞、读档暂停和脉冲储能。

结构定义在 [ring.txt](src/main/resources/assets/ic2_fusion/ring.txt)。修改环形布局后，同步更新游戏内手册的层图并运行 [guide_figures.py](art/guide_figures.py) 生成玩家指南的 PNG。图稿生成器使用 Pillow；可通过 `FUSION_GUIDE_FONT` 指定中文字体。

七种机器与环堆部件的 32 像素材质和模型可通过 `python3 art/plant_art.py --check` 核对。控制台及整炉净发电数据见 [local2 测量记录](../../docs/verification/fusion-local2/README.md)。
