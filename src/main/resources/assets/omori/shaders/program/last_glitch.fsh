#version 150

// What one sees breaking up as STRANGER's last stand unmasks them (client/stranger/LastGlitch): rows of it torn
// sideways, thin lines of it thrown further, blocks of it out of place, its colours apart, lines and noise over it.
// Amount: how much (0 to 1). Beat: seconds, for what is broken to stay so a moment and then be elsewhere.

uniform sampler2D DiffuseSampler;

in vec2 texCoord;
in vec2 oneTexel;

uniform vec2 InSize;
uniform float Amount;
uniform float Beat;

out vec4 fragColor;

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973));
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

void main() {
    float a = clamp(Amount, 0.0, 1.0);
    vec2 uv = texCoord;
    float quick = floor(Beat * 20.0);
    float slow = floor(Beat * 9.0);

    // Bands of rows torn sideways: some of them at a time, each its own way.
    float band = floor(uv.y * mix(12.0, 40.0, hash(vec2(slow, 3.0))));
    float torn = step(1.0 - 0.5 * a, hash(vec2(band, quick)));
    float shift = (hash(vec2(band, quick + 7.0)) - 0.5) * 0.14 * a * torn;
    // Thin lines of it thrown further.
    float line = floor(uv.y * InSize.y / 3.0);
    float thrown = step(1.0 - 0.05 * a, hash(vec2(line, quick + 13.0)));
    shift += (hash(vec2(line, quick + 17.0)) - 0.5) * 0.28 * a * thrown;
    uv.x += shift;

    // Blocks of it out of place.
    vec2 cell = floor(texCoord * vec2(12.0, 7.0));
    float moved = step(1.0 - 0.2 * a * a, hash(cell + vec2(slow * 3.0, slow)));
    uv += moved * (vec2(hash(cell + slow), hash(cell - slow)) - 0.5) * vec2(0.1, 0.04);

    // Its colours apart.
    float apart = (0.0012 + 0.009 * a * (0.4 + 0.6 * hash(vec2(quick, 5.0)))) * a + abs(shift) * 0.3;
    float r = texture(DiffuseSampler, vec2(uv.x + apart, uv.y)).r;
    float g = texture(DiffuseSampler, uv).g;
    float b = texture(DiffuseSampler, vec2(uv.x - apart, uv.y)).b;
    vec3 color = vec3(r, g, b);

    // Lines across it, noise in it; a block of it, now and then, with its colours turned inside out.
    float scan = 0.5 + 0.5 * sin(texCoord.y * InSize.y * 1.6);
    color *= 1.0 - 0.12 * a * scan;
    color += (hash(texCoord * InSize + quick) - 0.5) * 0.12 * a;
    float inside = moved * step(1.0 - 0.3 * a, hash(cell * 1.7 + vec2(quick, 9.0)));
    color = mix(color, 1.0 - color, inside);

    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
