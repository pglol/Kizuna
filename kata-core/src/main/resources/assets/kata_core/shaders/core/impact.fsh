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
// The way the blow came, eight points of it (where, half its thickness, there or not), the last the fist; and where lines
// running its way meet, and what's at the head of it (0 nothing, 1 a fist, 2 a foot, 3 a whole body, into the ground or a wall).
uniform mat4 Way0; uniform mat4 Way1; uniform vec4 Blow;
// The fist and the arm behind it, solid (from the eye's space into a cube one either way), and the lens they're seen through.
uniform mat4 Fist; uniform mat4 Arm; uniform vec2 Lens;
// What a body's hit: where, and which way that faces (both from the eye), and how hard.
uniform vec4 Hit; uniform vec4 Out;
in vec2 uv;
out vec4 fragColor;

float lum(vec2 p) { return dot(texture(Sampler0, p).rgb, vec3(0.299, 0.587, 0.114)); }
float hash(float n) { return fract(sin(n * 127.1) * 43758.5453); }

float edges() {
    vec2 d = 1.6 / Spot.zw;
    float x = lum(uv + vec2(d.x, 0.0)) - lum(uv - vec2(d.x, 0.0)), y = lum(uv + vec2(0.0, d.y)) - lum(uv - vec2(0.0, d.y));
    return smoothstep(0.07, 0.2, length(vec2(x, y)));
}

vec2 here() { return (uv - 0.5) * vec2(Spot.z / Spot.w, 1.0); }
vec4 pt(int i) { return i < 4 ? Way0[i] : Way1[i - 4]; }

// Round the way it runs, how many lines a turn: as close together on the screen however far off they meet.
float many(float n) { return floor(n * max(1.0, length(Blow.xy - pt(7).xy) / 0.55)); }

// How far from the line it came down this is (so the page is open there, and closes in with distance).
float beside(vec2 p) {
    float d = 9.0;
    for (int i = 0; i < 7; i++) {
        vec4 a = pt(i), b = pt(i + 1);
        if (a.w < 0.5 || b.w < 0.5) continue;
        vec2 l = b.xy - a.xy;
        d = min(d, length(p - a.xy - l * clamp(dot(p - a.xy, l) / max(dot(l, l), 1e-7), 0.0, 1.0)));
    }
    return min(d, length(p - pt(7).xy));
}

// Wedges of ink running the way of the blow, each its own length and width.
float wedges(float n, float inner) {
    vec2 q = here() - Blow.xy;
    n = many(n);
    float a = atan(q.y, q.x) / 6.2831853 + 0.5, c = floor(a * n), f = abs(fract(a * n) - 0.5) * 2.0;
    float start = inner + 0.35 * hash(c + Look.w * 31.0), r = beside(here());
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

// Strokes of a pencil thrown the way of the blow: more of them the higher `much` is.
float scratch(float n, float much) {
    vec2 q = here() - Blow.xy;
    n = many(n);
    float r = length(q), a = atan(q.y, q.x) / 6.2831853 + 0.5, w = 0.0;
    for (int i = 0; i < 3; i++) {
        float k = n * (1.0 + float(i) * 0.37), c = floor(a * k + float(i) * 0.33), f = abs(fract(a * k + float(i) * 0.33) - 0.5) * 2.0;
        float h = hash(c * 1.7 + float(i) * 11.0 + Look.w * 5.0), m = 2.2 + 4.5 * h, cut = floor(r * m + h * 7.0), g = fract(r * m + h * 7.0);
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

// The blow. How far along its way it's got: nearly there, then there.
float reach() { return Look.y < 0.5 ? 0.84 : 1.0; }
vec4 along(float u) { float k = clamp(u, 0.0, 1.0) * 7.0; int i = int(min(floor(k), 6.0)); vec4 a = pt(i), b = pt(i + 1); return a.w < 0.5 ? b : mix(a, b, k - float(i)); }
vec2 heading() { vec2 d = along(reach()).xy - along(reach() - 0.3).xy; return length(d) < 0.004 ? vec2(0.0, 1.0) : normalize(d); }

// Its streaks: a stroke as wide as the fist, torn into strips that each start at their own place. (x: in a strip, y: the ink round them)
vec2 sweep(vec2 p) {
    float best = 1e9, u = 0.0, s = 0.0;
    for (int i = 0; i < 7; i++) {
        vec4 a = pt(i), b = pt(i + 1);
        if (a.w < 0.5 || b.w < 0.5) continue;
        vec2 d = b.xy - a.xy; float t = clamp(dot(p - a.xy, d) / max(dot(d, d), 1e-7), 0.0, 1.0);
        vec2 q = p - a.xy - d * t; float k = length(q) / max(mix(a.z, b.z, t), 1e-4);
        if (k < best) { best = k; u = (float(i) + t) / 7.0; s = k * sign(d.x * q.y - d.y * q.x); }
    }
    if (best > 1.25 || u > reach()) return vec2(0.0);
    float x = (s * 0.5 + 0.5) * 7.0, c = floor(x), f = abs(fract(x) - 0.5) * 2.0, from = 0.62 * hash(c * 5.3 + Look.w);
    float full = clamp((u - from) / 0.5, 0.0, 1.0), in_ = step(best, 1.0) * step(from, u);
    return vec2(in_ * step(f, 0.25 + 0.6 * full), step(best, 1.12) * step(from * 0.8, u));
}

// A solid block, looked at: how far off (below nothing: missed), and where on it, in its own cube. (grow: blocks fatter all round)
vec4 solid(mat4 m, float grow) {
    vec3 o = (m * vec4(0.0, 0.0, 0.0, 1.0)).xyz, d = (m * vec4(here() / Lens, -1.0, 0.0)).xyz;
    vec3 edge = 1.0 + grow * vec3(length(vec3(m[0].x, m[1].x, m[2].x)), length(vec3(m[0].y, m[1].y, m[2].y)), length(vec3(m[0].z, m[1].z, m[2].z)));
    vec3 a = (-edge - o) / d, b = (edge - o) / d, lo = min(a, b), hi = max(a, b);
    float t = max(max(lo.x, lo.y), lo.z), u = min(min(hi.x, hi.y), hi.z);
    return t > u || u < 0.05 || t < 0.05 ? vec4(-1.0) : vec4(t, o + d * t);
}

// The lines and the shade on it. (x: ink, y: which way the face looks: 1 the front, 0.6 the top, 0.25 the sides)
vec2 marks(vec3 q, bool hand) {
    vec3 k = abs(q); float w = 0.075;
    bool front = k.z > k.x && k.z > k.y, top = !front && k.y > k.x;
    vec2 f = front ? q.xy : top ? q.xz : q.yz;
    float ink = step(1.0 - w, max(abs(f.x), abs(f.y)));
    if (hand && Blow.z < 1.5) {
        if (front) {                                                                                                          // four fingers rolled up, the thumb laid across under them
            ink = max(ink, step(0.5 - w * 0.9, abs(fract(f.x * 2.0) - 0.5)) * step(-0.42, f.y));
            ink = max(ink, step(abs(f.y - 0.3), w * 0.8) * step(-0.42, f.y));
            ink = max(ink, step(abs(f.y + 0.42), w) + step(abs(f.x - 0.35), w) * step(f.y, -0.42));
        }
        if (top) ink = max(ink, step(0.5 - w * 0.9, abs(fract(f.x * 2.0) - 0.5)) * step(-0.1, f.y));
        if (top) ink = max(ink, step(abs(f.y + 0.1), w));
        if (!front && !top) ink = max(ink, step(abs(f.x + 0.1), w) * step(-0.45, f.y));                                       // the thumb, across the side
    } else if (hand && front) ink = max(ink, step(abs(f.y + 0.3), w * 0.5) + step(abs(f.y + 0.15), w * 0.5) + step(0.5 - w, abs(fract(f.y * 3.0) - 0.5)) * step(0.1, f.y) * step(abs(f.x), 0.65));
    else if (hand) ink = max(ink, step(abs((top ? f.y : f.y) - 0.35), w));                                        // the sole
    return vec2(ink, front ? 1.0 : top ? 0.6 : 0.25);
}

// What it does where it lands: jagged spall thrown on ahead of it.
float spall(vec2 p) {
    vec4 at = along(1.0); vec2 d = heading(), q = p - at.xy - d * at.z * 0.7;
    float a = atan(dot(q, vec2(-d.y, d.x)), dot(q, d)), c = floor(a * 5.0), f = abs(fract(a * 5.0) - 0.5) * 2.0, r = length(q) / max(at.z, 1e-4);
    float far = (1.6 + 3.8 * hash(c + Look.w * 3.0)) * (0.35 + 0.65 * max(0.0, cos(a * 0.8)));
    return step(f, 1.0 - r / far) * step(0.5, Look.y);
}

// The ground (or the wall) giving, where they went into it: cracks run out over the face of it as it really lies, a ring of it broken loose. (blocks)
float cracks(float fat) {
    vec3 n = normalize(Out.xyz), d = vec3(here() / Lens, -1.0);
    float down = dot(d, n);
    if (down > -0.02) return 0.0;                                              // (seen from the front of it only)
    float t = dot(Hit.xyz, n) / down;
    if (t < 0.05) return 0.0;
    vec3 q = d * t - Hit.xyz, a = normalize(cross(n, abs(n.y) < 0.85 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0))), b = cross(n, a);
    vec2 p = vec2(dot(q, a), dot(q, b));
    float r = length(p), turn = atan(p.y, p.x) / 6.2831853 + 0.5, grow = min(1.0, 0.45 + 0.4 * Look.y), on = 0.0;
    fat += r * 0.004;
    for (int i = -1; i <= 1; i++) {
        float c = mod(floor(turn * 13.0) + float(i) + 13.0, 13.0), h = hash(c * 3.3 + Out.w), far = (1.0 + 2.1 * h * h) * Hit.w * grow;
        // (each its own way out, in straight bits with a corner between them)
        float k = r * 3.2 + h * 5.0, j = floor(k), bend = mix(hash(j * 1.7 + c * 9.1 + Out.w), hash((j + 1.0) * 1.7 + c * 9.1 + Out.w), fract(k)) - 0.5;
        float mid = (c + 0.5 + 0.7 * (h - 0.5)) / 13.0, off = turn - mid; off -= floor(off + 0.5);
        float side = off * 6.2831853 * r - bend * 0.36 * min(1.0, r * 2.0), left = 1.0 - r / far;
        if (left > 0.0) on = max(on, step(abs(side), 0.075 * left + fat));
        // (and one off the side of it)
        float out_ = r - far * 0.4, twig = side - (h < 0.5 ? -1.0 : 1.0) * out_ * 0.75;
        if (out_ > 0.0 && out_ < far * 0.32) on = max(on, step(abs(twig), 0.035 * (1.0 - out_ / (far * 0.32)) + fat));
    }
    for (int i = 0; i < 2; i++) {
        float c = floor(turn * 17.0 + float(i) * 0.4), at = (0.42 + 0.62 * float(i)) * Hit.w * grow * (0.88 + 0.24 * hash(c + float(i) * 31.0 + Out.w));
        on = max(on, step(abs(r - at), 0.028 + fat) * step(0.42, hash(c * 7.1 + Out.w + float(i))));
    }
    return max(on, step(r, (0.2 + 0.1 * hash(floor(turn * 9.0) + Out.w)) * grow + fat));
}

// And what comes up off it: spikes of it, out of the place, away from the face they went into.
float burst(vec2 p) {
    vec3 up = Hit.xyz + normalize(Out.xyz) * 0.6;
    vec2 at = Hit.xy / -Hit.z * Lens, to = up.xy / -min(up.z, -0.2) * Lens - at;
    float size = Lens.y / -Hit.z, lean = length(to) / max(size, 1e-4);
    vec2 d = lean < 0.05 ? vec2(0.0, 1.0) : normalize(to), q = p - at;
    float a = atan(dot(q, vec2(-d.y, d.x)), dot(q, d)), c = floor(a * 6.0), f = abs(fract(a * 6.0) - 0.5) * 2.0, grow = min(1.0, 0.55 + 0.25 * Look.y);
    float open_ = mix(1.0, smoothstep(-0.25, 0.5, cos(a * 0.95)), min(1.0, lean * 2.5));
    float far = (0.3 + 1.2 * hash(c * 2.3 + Out.w + floor(Look.y * 0.5) * 3.0)) * min(size * 0.8, 0.3) * open_ * grow * Hit.w, r = length(q);
    return step(f, 0.85 * (1.0 - r / max(far, 1e-4))) * step(Look.y, 3.5);
}

vec3 crash(vec3 o, vec3 mark, vec3 line, vec3 skin) {
    vec3 lit = dot(mark, vec3(1.0)) > dot(skin, vec3(1.0)) ? mark : skin, dark = line;
    if (dot(dark, vec3(1.0)) > dot(lit, vec3(1.0)) - 0.9) dark = mark;
    vec2 p = here(); float b = bodies(), clear_ = step(0.03, b);
    o = mix(o, lit, cracks(0.03) * clear_);
    o = mix(o, dark, cracks(0.0) * clear_);
    float up = burst(p);
    o = mix(o, dark, burst(p + vec2(0.005, -0.007)) * clear_);
    o = mix(o, lit, up * clear_);
    // Them: a flat black shape with a hard edge of light, the moment they hit; then drawn in again.
    o = mix(o, lit, step(abs(b - 0.03), 0.035));
    if (Look.y < 1.5) o = mix(o, dark, step(b, 0.0));
    else o = mix(o, dark, step(b, 0.0) * hatch(0.35));
    return o;
}

// All of it, laid over a drawing: strips, then what it throws up, then the fist on top.
vec3 blow(vec3 o, vec3 mark, vec3 line, vec3 skin) {
    if (Blow.z > 2.5) return crash(o, mark, line, skin);
    if (Blow.z < 0.5) return o;                                                // (nothing seen coming: no streak out of nowhere)
    vec2 p = here(), sw = sweep(p);
    o = mix(o, line, sw.y);
    o = mix(o, mark, sw.x);
    float sp = spall(p);
    o = mix(o, line, max(sp, spall(p + vec2(0.006, -0.006))));
    o = mix(o, mark, sp);
    if (max(solid(Fist, 0.085).x, solid(Arm, 0.085).x) > 0.0) o = mark;     // light round it, ink round that, then itself
    if (max(solid(Fist, 0.045).x, solid(Arm, 0.045).x) > 0.0) o = line;
    vec4 a = solid(Fist, 0.0), b = solid(Arm, 0.0);
    bool hand = a.x > 0.0 && (b.x < 0.0 || a.x <= b.x);
    if (!hand && b.x < 0.0) return o;
    vec2 k = marks(hand ? a.yzw : b.yzw, hand);
    float hatched = step(abs(fract((p.x + p.y * 0.7) * 62.0) - 0.5) * 2.0, k.y > 0.9 ? 0.0 : k.y > 0.5 ? 0.14 : 0.45);
    vec3 pen = distance(skin, line) < 0.3 ? mark : line;                       // (never white on white)
    return mix(hand ? skin : mix(skin, pen, 0.12), pen, max(k.x, hatched));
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
        o = blow(mix(ink, paper, lit), beat > 0.5 && beat < 1.5 ? paper : ink, beat > 0.5 && beat < 1.5 ? ink : paper, paper);
    } else if (Look.x < 2.5) {
        if (beat < 1.5) o = clamp((1.0 - was - 0.5) * 1.7 + 0.5, 0.0, 1.0);
        else o = mix(floor(was * 4.0 + 0.5) / 4.0, ink, e);
        o = mix(o, beat < 1.5 ? ink : paper, wedges(60.0, 0.4) * 0.9);
        o = blow(o, beat < 1.5 ? Hot : paper, ink, beat < 1.5 ? paper : Hot);
    } else if (Look.x < 3.5) {
        vec3 flatter = floor(was * 5.0 + 0.5) / 5.0;
        o = mix(mix(flatter, vec3(l), 0.35), ink, e);
        o = mix(o, ink, wedges(120.0, 0.22));
        o = mix(o, paper, wedges(47.0, 0.5) * 0.9);
        o = blow(o, paper, ink, Hot);
    } else if (Look.x > 4.5) {
        // Which drawing: the pencil one, the burst behind it, the cross of light, the scratched black.
        float which = Look.x < 5.5 ? min(beat, 4.0) : Look.x < 6.5 ? (beat < 0.5 ? 1.0 : 2.0) : (beat < 0.5 ? 0.0 : 3.0);
        float b = bodies(), in_ = step(b, 0.0), far = beside(here());
        float tone, line = e * (in_ > 0.5 ? 1.0 : 0.0), rim = step(abs(b), 0.022);
        if (which < 0.5) {
            tone = 1.0 - max(max(line, rim), in_ * hatch(clamp(0.62 - l * 1.5, 0.0, 0.7)));
            tone = min(tone, 1.0 - e * (1.0 - in_) * 0.35 * step(0.5, hash(floor(uv.y * 160.0))));
        } else if (which < 1.5) {
            float burst = scratch(150.0, smoothstep(0.1, 0.5, far) * 0.75) * step(0.04, b);
            tone = 1.0 - max(max(line, rim), max(burst, in_ * hatch(clamp(0.7 - l * 1.4, 0.0, 0.8))));
        } else if (which < 2.5) {
            float dark = scratch(190.0, smoothstep(0.16, 0.6, far) * 0.9), shade = in_ * max(hatch(clamp(1.15 - l * 2.1, 0.0, 1.0)), step(l, 0.2));
            tone = 1.0 - max(dark * (1.0 - in_), max(shade, rim * step(0.35, hash(floor(uv.y * 90.0) + Look.w))));
        } else {
            vec2 from = here() - pt(7).xy;                                         // (thick behind it, where it came from; little ahead of it)
            float behind = smoothstep(-0.35, 0.75, dot(from / max(length(from), 1e-4), -heading()));
            tone = scratch(170.0, (0.12 + 0.78 * behind) * (Blow.z < 0.5 ? 0.45 : 1.0) * (1.0 - smoothstep(0.25, 1.1, far))) * step(0.05, b) * step(0.1, length(from));
            tone = max(tone, step(abs(b - 0.03), 0.03));
            tone = max(tone, in_ * max(e * 0.9, hatch(clamp(l * 0.8 - 0.12, 0.0, 0.5))));
        }
        o = mix(ink * 0.6, paper, clamp(tone, 0.0, 1.0));
        // The blow over all of it, in the page's own black and white; the one spot of colour is the fist, as it lands.
        bool dark = which > 2.5;
        o = blow(o, dark ? paper : ink * 0.6, dark ? ink * 0.6 : paper, beat > 0.5 && beat < 1.5 ? Hot * vec3(1.0, 0.45, 0.45) : paper);
    } else {
        vec3 deep = Hot * 0.12 + vec3(0.02, 0.02, 0.05);
        o = l < 0.28 ? deep : l < 0.62 ? Hot : paper;
        o = mix(o, deep, e);
        o = mix(o, paper, wedges(70.0, 0.36));
        o = blow(o, paper, deep, paper);
    }
    fragColor = vec4(mix(was, o, Look.z), 1.0);
}
