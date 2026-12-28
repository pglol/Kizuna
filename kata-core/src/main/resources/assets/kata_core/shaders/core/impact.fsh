#version 150
// Impact frames: the picture itself redrawn for a few beats.
// Look: which (1 ink, 2 negative, 3 speed lines, 4 two-tone, 5 manga, 6 star, 7 void), which beat, how strong, a seed. Spot: where it landed, the size in pixels.
uniform sampler2D Sampler0;
uniform vec4 Look;
uniform vec4 Spot;
uniform vec3 Hot;
// The two fighters, limb by limb (a line each, from the middle of the screen in screen heights), and how big a block is on them.
uniform mat4 Body0; uniform mat4 Body1; uniform mat4 Body2; uniform mat4 Body3; uniform mat4 Body4; uniform mat4 Body5;
uniform float Size0; uniform float Size1;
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

// How far outside a limb this is (below nothing: inside it): a block round a line (w: half its thickness, more: how far it goes on past each end).
float block(vec2 p, vec4 l, float w, float more) {
    vec2 d = l.zw - l.xy; float n = length(d); d = n < 1e-5 ? vec2(0.0, 1.0) : d / n;
    vec2 q = p - (l.xy + l.zw) * 0.5; q = abs(vec2(dot(q, d), dot(q, vec2(-d.y, d.x)))) - vec2(n * 0.5 + more, w);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0);
}
float four(vec2 p, mat4 m, float s) { return min(min(block(p, m[0], 0.125 * s, 0.0), block(p, m[1], 0.125 * s, 0.0)), min(block(p, m[2], 0.125 * s, 0.0), block(p, m[3], 0.125 * s, 0.0))); }
float body(vec2 p, float size, mat4 a, mat4 b, mat4 c) {
    if (size <= 0.0) return 9.0;
    float d = min(four(p, a, size), four(p, b, size));
    d = min(d, block(p, c[1], 0.24 * size, 0.0));                                 // the head
    d = min(d, min(block(p, c[2], 0.125 * size, 0.0), block(p, c[3], 0.125 * size, 0.0)));
    return d / size;
}
float bodies() {
    vec2 p = (uv - 0.5) * vec2(Spot.z / Spot.w, 1.0);
    return min(body(p, Size0, Body0, Body1, Body2), body(p, Size1, Body3, Body4, Body5));
}

// Strokes of a pencil thrown out from a point: more of them the higher `much` is.
float scratch(vec2 from, float n, float much) {
    vec2 q = (uv - from) * vec2(Spot.z / Spot.w, 1.0);
    float r = length(q), a = atan(q.y, q.x) / 6.2831853 + 0.5, w = 0.0;
    for (int i = 0; i < 3; i++) {
        float k = n * (1.0 + float(i) * 0.37), c = floor(a * k + float(i) * 0.33), f = abs(fract(a * k + float(i) * 0.33) - 0.5) * 2.0;
        float h = hash(c * 1.7 + float(i) * 11.0 + Look.w * 5.0), cut = floor(r * (5.0 + 9.0 * h) + h * 7.0), g = fract(r * (5.0 + 9.0 * h) + h * 7.0);
        float on = step(hash(c * 3.1 + cut * 7.7 + Look.w), much);
        w = max(w, on * step(f, 0.9 * (1.0 - abs(g - 0.5) * 1.7)));
    }
    return w;
}

// Slanted hatching, a hand's.
float hatch(float much) {
    vec2 p = uv * vec2(Spot.z / Spot.w, 1.0);
    float u = (p.x * 0.8 + p.y * 0.45) * 95.0, v = p.y * 6.0 - p.x * 3.0, c = floor(u);
    u += 0.35 * sin(v * 5.0 + c * 2.0);
    return step(abs(fract(u) - 0.5) * 2.0, much) * step(hash(c + Look.w * 3.0 + floor(v + hash(c) * 4.0) * 5.0), 0.35 + much);
}

// A cross of light: two blades through a point, a burst where they meet.
float star(vec2 at, float size) {
    vec2 q = abs((uv - at) * vec2(Spot.z / Spot.w, 1.0));
    float wide = 0.016 * size, s = step(q.x, wide * (1.0 + 0.5 * q.y)) + step(q.y, wide * 0.7 * (1.0 + 0.3 * q.x));
    float a = atan(uv.y - at.y, (uv.x - at.x) * Spot.z / Spot.w), jag = 0.55 + 0.45 * abs(fract(a * 14.0 / 6.2831853 + hash(floor(a * 4.0) + Look.w)) - 0.5) * 2.0;
    return clamp(s + step(length(q), 0.13 * size * jag), 0.0, 1.0);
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
    } else if (Look.x > 4.5) {
        // Which drawing: the pencil one, the burst behind it, the cross of light, the scratched black.
        float which = Look.x < 5.5 ? min(beat, 4.0) : Look.x < 6.5 ? (beat < 0.5 ? 1.0 : 2.0) : (beat < 0.5 ? 0.0 : 3.0);
        float b = bodies(), in_ = step(b, 0.0), far = length((uv - Spot.xy) * vec2(Spot.z / Spot.w, 1.0));
        float tone, line = e * (in_ > 0.5 ? 1.0 : 0.0), rim = step(abs(b), 0.022);
        vec2 other = vec2(fract(hash(Look.w) * 0.5 + (Spot.x > 0.5 ? 0.12 : 0.55)), 0.3 + 0.4 * hash(Look.w + 3.0));
        if (which < 0.5) {
            tone = 1.0 - max(max(line, rim), in_ * hatch(clamp(0.62 - l * 1.5, 0.0, 0.7)));
            tone = min(tone, 1.0 - e * (1.0 - in_) * 0.35 * step(0.5, hash(floor(uv.y * 160.0))));
        } else if (which < 1.5) {
            float burst = scratch(Spot.xy, 150.0, smoothstep(0.16, 0.6, far) * 0.75) * step(0.04, b);
            tone = 1.0 - max(max(line, rim), max(burst, in_ * hatch(clamp(0.7 - l * 1.4, 0.0, 0.8))));
        } else if (which < 2.5) {
            float dark = scratch(Spot.xy, 190.0, smoothstep(0.3, 0.85, far)), shade = in_ * max(hatch(clamp(1.15 - l * 2.1, 0.0, 1.0)), step(l, 0.2));
            tone = 1.0 - max(dark * (1.0 - in_), max(shade, rim * step(0.35, hash(floor(uv.y * 90.0) + Look.w))));
            tone = max(tone, star(Spot.xy, 1.5) * (1.0 - in_ * 0.8));
        } else {
            float lit = scratch(Spot.xy, 230.0, 0.75 * (1.0 - smoothstep(0.12, 0.75, far))) + scratch(other, 160.0, 0.5 * (1.0 - smoothstep(0.05, 0.4, length((uv - other) * vec2(Spot.z / Spot.w, 1.0)))));
            tone = clamp(lit, 0.0, 1.0) * step(0.05, b);
            tone = max(tone, max(star(Spot.xy, 1.1), star(other, 0.8)) * (1.0 - in_));
            tone = max(tone, step(abs(b - 0.03), 0.03));
            tone = max(tone, in_ * max(e * 0.9, hatch(clamp(l * 0.8 - 0.12, 0.0, 0.5))));
        }
        o = mix(ink * 0.6, paper, clamp(tone, 0.0, 1.0));
        // The one spot of colour: in the blow, and in it alone.
        if (which < 1.5) o = mix(o, Hot * vec3(1.0, 0.45, 0.45), step(far, 0.035 + 0.02 * hash(floor(atan(uv.y - Spot.y, uv.x - Spot.x) * 5.0) + Look.w)));
    } else {
        vec3 deep = Hot * 0.12 + vec3(0.02, 0.02, 0.05);
        o = l < 0.28 ? deep : l < 0.62 ? Hot : paper;
        o = mix(o, deep, e);
        o = mix(o, paper, wedges(70.0, 0.36));
    }
    fragColor = vec4(mix(was, o, Look.z), 1.0);
}
