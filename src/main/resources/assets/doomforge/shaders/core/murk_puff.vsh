#version 150

// The middle of the puff; UV0 says which of its corners this is. Color: size, chance, height over the ground, strength.
in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec2 corner;
out vec3 toEye;
out float height;
out float chance;
out float strength;

void main() {
    vec3 offset = vec3(UV0 * Color.r * 16.0, 0.0);
    vec4 pos = ModelViewMat * vec4(Position, 1.0) + vec4(offset, 0.0);
    gl_Position = ProjMat * pos;
    corner = UV0;
    toEye = pos.xyz;
    height = Color.b * 32.0 + dot(offset, ModelViewMat[1].xyz);
    chance = Color.g;
    strength = Color.a;
}
