#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float GameTime;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in vec2 corner;
in vec3 toEye;
in float height;
in float chance;
in float strength;

out vec4 fragColor;

void main() {
    // Whole turns of the texture in a day, so that nothing jumps when it starts over.
    vec2 piece = corner * 0.10 + vec2(chance * 7.3, chance * 3.1);
    float mist = texture(Sampler0, piece + vec2(GameTime * 24.0, GameTime * 10.0)).r * 0.6
            + texture(Sampler0, piece * 2.0 - vec2(GameTime * 18.0, GameTime * 26.0)).r * 0.4;

    float ball = 1.0 - smoothstep(0.1, 1.0, length(corner) + (0.5 - mist) * 0.5);
    float away = length(toEye);
    float alpha = ball * strength * (0.55 + 0.6 * mist);
    alpha *= smoothstep(-2.5, 1.5, height);
    alpha *= smoothstep(5.0, 24.0, away) * (1.0 - smoothstep(FogStart * 0.9, FogEnd, away));
    vec4 color = vec4(vec3(0.82 + 0.26 * mist + 0.07 * corner.y), alpha) * ColorModulator;
    if (color.a < 0.004) {
        discard;
    }
    color.rgb = mix(color.rgb, FogColor.rgb, smoothstep(FogStart, FogEnd, away));
    fragColor = color;
}
