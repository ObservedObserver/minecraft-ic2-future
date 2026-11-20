#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;
layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec2 texel = 1.0 / vec2(textureSize(InSampler, 0));
    float center = texture(InSampler, texCoord).a;
    float adjacent = max(texture(InSampler, texCoord + vec2(texel.x, 0)).a,
                         texture(InSampler, texCoord - vec2(texel.x, 0)).a);
    adjacent = max(adjacent, texture(InSampler, texCoord + vec2(0, texel.y)).a);
    adjacent = max(adjacent, texture(InSampler, texCoord - vec2(0, texel.y)).a);
    float opacity = center > 0.0 ? 0.34 : adjacent * 0.88;
    fragColor = vec4(0.28, 0.96, 0.86, opacity);
}
