# 本地核查对象

- 原版光影：`.local/packaging-local1/final-install 中文/shaderpacks/ComplementaryReimagined_r5.9.3.zip`
- SHA-256：`fed6c879e732cf7fc7bc6570ebb1def43235aa7e96f62859fbdbdbfa0b484b38`
- Iris：`.local/recipe-discovery/client/mods/iris-neoforge-1.11.7+mc26.3.jar`
- SHA-256：`2260506334a17ac566ea30169ab491201208f55c1c7212bb987bc0c7c59a8d93`

# 光影代码定位

## shaders/dimension.properties
- L4: `dimension.world0=*`
- L6: `dimension.world-1=minecraft:the_nether minecraft:nether`
- L8: `dimension.world1=minecraft:the_end minecraft:end`

## shaders/lib/colors/lightAndAmbientColors.glsl
- L10: `vec3 noonClearAmbientColor = pow(skyColor, vec3(0.75)) * 0.85;`
- L17: `vec3 sunsetClearAmbientColor   = noonClearAmbientColor * vec3(1.21, 0.92, 0.76) * 0.95;`
- L26: `vec3 nightClearAmbientColor   = 0.9 * vec3(0.09, 0.12, 0.17) * (1.55 + vsBrightness * 0.77);`
- L57: `vec3 dayAmbientColor = mix(sunsetClearAmbientColor, noonClearAmbientColor, noonFactorDM);`
- L60: `vec3 clearAmbientColor = mix(nightClearAmbientColor, dayAmbientColor, sunVisibility2);`

## shaders/lib/lighting/mainLighting.glsl
- L444: `ambientMult = mix(lightmapYM, pow2(lightmapYM) * lightmapYM, rainFactor);`
- L538: `vec3 sceneLighting = lightColorM * shadowLightMult + ambientColorM * ambientMult;`
- L612: `vec3 finalDiffuse = pow2(directionShade * vanillaAO) * (blockLighting + pow2(sceneLighting) + minLighting) + pow2(emission);`
- L613: `finalDiffuse = sqrt(max(finalDiffuse, vec3(0.0))); // sqrt() for a bit more realistic light mix, max() to prevent NaNs`

## shaders/lib/lighting/minimumLighting.glsl
- L1: `vec3 GetMinimumLighting(float lightmapYM) {`
- L3: `vec3 minLighting = vec3(0.005625 + vsBrightness * 0.043);`
- L5: `#define CAVE_LIGHTING_M CAVE_LIGHTING * 0.01`
- L6: `minLighting *= CAVE_LIGHTING_M;`
- L9: `minLighting *= 1.0 - lightmapYM;`

## shaders/lib/common.glsl
- L222: `#define CAVE_LIGHTING 100 //[0 5 7 10 15 20 25 30 35 40 45 50 55 60 65 70 75 80 85 90 95 100 110 120 130 140 150 160 170 180 190 200 220 240 260 280 300 325 350 375 400 425 450 475 500 550 600 650 700 750 800 850 900 950 1000 1100 1200 1300 1400 1500 1600]`
- L225: `#define AMBIENT_MULT 100 //[50 55 60 65 70 75 80 85 90 95 100 110 120 130 140 150 160 170 180 190 200 220 240 260 280 300]`
- L719: `float timeAngle = worldTime / 24000.0;`
- L721: `float tAmin     = fract(sunAngle - 0.033333333);`
- L727: `float timeAngle = (tAfrc * (1.0-tAmix) + tAfrs * tAmix + hA) * 0.5;`
- L750: `float vsBrightness = clamp(screenBrightness, 0.0, 1.0);`
- L752: `float nightVisionWithAddedSupport = screenBrightness > 1.0 ? 1.0 : nightVision; // Add support for fullbright mods`

## shaders/shaders.properties
- L51: `screen.LIGHTING_SETTINGS=<empty> <empty> [LIGHT_COLOR_SETTINGS] AMBIENT_MULT [BLOCKLIGHT_SETTINGS] SHADOW_SMOOTHING [PIXELATED_LIGHTING_SETTINGS] CAVE_LIGHTING SSAO_I VANILLAAO_I PLAYER_SHADOW LEAF_SHADOW_OPTIMISATION_DEFINE`
