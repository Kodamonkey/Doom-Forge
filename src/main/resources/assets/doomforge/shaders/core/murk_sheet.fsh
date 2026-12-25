#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float GameTime;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in vec2 texCoord0;
in float shade;
in float strength;
in vec3 normal;
in vec3 toEye;
in float under;

out vec4 fragColor;

void main() {
    // GameTime goes from 0 to 1 in a day. Whole turns of the texture, so that nothing jumps when it starts over.
    vec2 slow = vec2(GameTime * 20.0, GameTime * 8.0);
    vec2 quick = vec2(-GameTime * 14.0, GameTime * 30.0);
    float mist = texture(Sampler0, texCoord0 + slow).r * 0.6 + texture(Sampler0, texCoord0 * 2.0 + quick).r * 0.4;

    // The thinner it is, the more holes it has.
    float alpha = clamp(strength * 1.9 - (1.0 - mist) * 0.62, 0.0, 1.0);
    float away = length(toEye);
    // Never a sheet across the eyes, nor one hanging where the land has already gone.
    alpha *= smoothstep(3.0, 18.0, away) * (1.0 - smoothstep(FogStart * 0.9, FogEnd, away));
    // Only from above, and never edge on: there a sheet is a line, and the puffs do the work.
    alpha *= smoothstep(0.03, 0.2, under / away) * smoothstep(0.03, 0.4, -dot(normalize(normal), toEye) / away);
    vec4 color = vec4(vec3(shade * (0.86 + 0.28 * mist)), alpha) * ColorModulator;
    if (color.a < 0.004) {
        discard;
    }
    color.rgb = mix(color.rgb, FogColor.rgb, smoothstep(FogStart, FogEnd, away));
    fragColor = color;
}
