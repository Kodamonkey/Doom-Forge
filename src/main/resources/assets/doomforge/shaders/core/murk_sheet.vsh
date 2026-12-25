#version 150

in vec3 Position;
in vec2 UV0;
// Shade, how much it climbs towards x and z, and strength.
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec2 texCoord0;
out float shade;
out float strength;
out vec3 normal;
out vec3 toEye;
out float under;

void main() {
    vec4 pos = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * pos;
    texCoord0 = UV0;
    shade = Color.r;
    strength = Color.a;
    vec2 slope = Color.gb * 4.0 - 2.0;
    normal = mat3(ModelViewMat) * vec3(-slope.x, 1.0, -slope.y);
    toEye = pos.xyz;
    // How far below the eye it lies.
    under = -dot(pos.xyz, ModelViewMat[1].xyz);
}
