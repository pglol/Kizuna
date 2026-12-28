#version 150
// Impact frames: the picture itself redrawn for a few beats.
// Look: which (1 ink, 2 negative, 3 speed lines, 4 two-tone), which beat, how strong, a seed. Spot: where it landed, the size in pixels.
uniform sampler2D Sampler0;
uniform vec4 Look;
uniform vec4 Spot;
uniform vec3 Hot;
in vec2 uv;
out vec4 fragColor;

float lum(vec2 p) { return dot(texture(Sampler0, p).rgb, vec3(0.299, 0.587, 0.114)); }
float hash(float n) { return fract(sin(n * 127.1) * 43758.5453); }

float edges() {
    vec2 d = 1.6 / Spot.zw;
    float x = lum(uv + vec2(d.x, 0.0)) - lum(uv - vec2(d.x, 0.0)), y = lum(uv + vec2(0.0, d.y)) - lum(uv - vec2(0.0, d.y));
    return smoothstep(0.07, 0.2, length(vec2(x, y)));
}

// Wedges of ink closing in on the spot, each its own length and width.
float wedges(float n, float inner) {
    vec2 q = (uv - Spot.xy) * vec2(Spot.z / Spot.w, 1.0);
    float a = atan(q.y, q.x) / 6.2831853 + 0.5, c = floor(a * n), f = abs(fract(a * n) - 0.5) * 2.0;
    float start = inner + 0.35 * hash(c + Look.w * 31.0), r = length(q);
    float wide = clamp((r - start) * 1.6, 0.0, 1.0) * (0.35 + 0.65 * hash(c * 3.7 + Look.w * 17.0));
    return step(f, wide) * step(0.35, hash(c * 9.1 + Look.w * 7.0));
}

void main() {
    vec3 was = texture(Sampler0, uv).rgb;
    float l = lum(uv), e = edges(), beat = Look.y;
    vec3 ink = vec3(0.05, 0.045, 0.06), paper = vec3(0.98, 0.97, 0.94), o = was;
    if (Look.x < 1.5) {
        float lit = step(0.42, l);
        lit = abs(lit - e); // (black lines on the paper, white ones in the ink)
        lit = max(lit - wedges(90.0, 0.42), 0.0);
        if (beat > 0.5 && beat < 1.5) lit = 1.0 - lit;
        o = mix(ink, paper, lit);
    } else if (Look.x < 2.5) {
        if (beat < 1.5) o = clamp((1.0 - was - 0.5) * 1.7 + 0.5, 0.0, 1.0);
        else o = mix(floor(was * 4.0 + 0.5) / 4.0, ink, e);
    } else if (Look.x < 3.5) {
        vec3 flatter = floor(was * 5.0 + 0.5) / 5.0;
        o = mix(mix(flatter, vec3(l), 0.35), ink, e);
        o = mix(o, ink, wedges(120.0, 0.22));
        o = mix(o, paper, wedges(47.0, 0.5) * 0.9);
    } else {
        vec3 deep = Hot * 0.12 + vec3(0.02, 0.02, 0.05);
        o = l < 0.28 ? deep : l < 0.62 ? Hot : paper;
        o = mix(o, deep, e);
        o = mix(o, paper, wedges(70.0, 0.36));
    }
    fragColor = vec4(mix(was, o, Look.z), 1.0);
}
