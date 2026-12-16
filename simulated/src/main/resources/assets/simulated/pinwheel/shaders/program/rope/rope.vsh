#include veil:light
#include veil:fog

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV2;
layout(location = 4) in vec3 Normal;

uniform sampler2D Sampler2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat3 NormalMat;
uniform vec3 ChunkOffset;
uniform int FogShape;

out float vertexDistance;
out vec4 vertexColor;
out vec3 lightmapColor;
out vec2 texCoord0;
out vec2 texCoord2;
out vec3 normal;

void main() {
    vec3 pos = Position;
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);

    vertexDistance = fog_distance(pos, FogShape);
    // Veil 1.0.0.296 has no block_brightness(); approximate the per-face brightness from the normal.
    float faceBrightness = 0.85 + 0.15 * max(0.0, dot(normalize(Normal), vec3(0.0, 1.0, 0.0)));
    vertexColor = Color * faceBrightness;
    lightmapColor = minecraft_sample_lightmap(Sampler2, UV2).rgb;
    texCoord0 = UV0;
    texCoord2 = minecraft_sample_lightmap_coords(UV2);
    normal = NormalMat * Normal;
}

