#version 150
// Focus: the world gone to dusk in its owner's colour, and heard rather than seen: a pulse goes out from them and every
// pixel of every surface it passes lights for a moment, the corners of the blocks longest. What it finds answers with a
// ring of its own. (Sampler0 the picture, Sampler1 how far off it is, Sampler2 the people in it: whose colour, and how far
// forward each has come: 0 nobody, 0.4 anyone, 1 whoever's looked at.)
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform mat4 Back;            // from the screen to the world round the eye
uniform vec3 From; uniform vec3 Grid;       // where the pulse began (from the eye); where the eye is on the block grid
uniform vec4 Wave;            // how far the pulse has got, how far it's ever got, how deep the dusk is, seconds
uniform vec3 Low; uniform vec3 High;        // its colours, dark and bright
uniform float Gaze;           // how hard somebody's being looked at: all the rest falls back
uniform mat4 Ask0; uniform mat4 Ask1;       // up to eight answers: where, and how long ago (below nothing: none)
uniform vec4 Flood; uniform vec3 Dye; uniform vec3 Bright;   // an aura forced out near them: where, how hard; its colours
uniform mat4 Hue0; uniform mat4 Hue1;
in vec2 uv;
out vec4 fragColor;

float hash(vec3 p) { p = fract(p * vec3(0.1031, 0.1030, 0.0973)); p += dot(p, p.yzx + 33.33); return fract((p.x + p.y) * p.z); }
vec3 spot(vec2 at) { vec4 p = Back * vec4(at * 2.0 - 1.0, texture(Sampler1, at).r * 2.0 - 1.0, 1.0); return p.xyz / p.w; }

// The light of it, down the tunnel their sight's become: a core that's nearly nothing but light, rays off it, and the
// rest of what they see going under in its colour. In blocks of the screen and flat steps, like everything here.
vec3 flooded(vec3 o) {
    if (Flood.w <= 0.0) return o;
    vec2 size = vec2(textureSize(Sampler0, 0)), cell = vec2(max(2.0, floor(size.y / 270.0)));
    vec2 q = (floor(uv * size / cell) + 0.5) * cell / size;
    // (from where the eye really is: walking, the view's a little off the head, and from so near a point that swung it about)
    vec4 e = Back * vec4(q * 2.0 - 1.0, 0.9, 1.0), c = Back * vec4(0.0, 0.0, 1.0, 0.0);
    vec3 eye = c.xyz / c.w, ray = normalize(e.xyz / e.w - eye), to = normalize(Flood.xyz - eye);
    float ang = acos(clamp(dot(ray, to), -1.0, 1.0)), t = Wave.w;
    vec3 up = abs(to.y) > 0.9 ? vec3(1, 0, 0) : vec3(0, 1, 0), a = normalize(cross(to, up)), b = cross(a, to);
    float turn = atan(dot(ray, b), dot(ray, a));
    // (rays of all widths, turning against each other, never even)
    float rays = 0.5 + 0.28 * sin(turn * 7.0 + 1.6 * sin(turn * 3.0 - t * 0.7) + t * 0.9) + 0.22 * sin(turn * 17.0 + 2.0 * sin(turn * 5.0 + t * 1.1) - t * 1.7);
    float s = Flood.w * (0.94 + 0.06 * sin(t * 9.0)), reach = 0.10 + s * (0.75 + 0.75 * rays);
    float lit = clamp(1.0 - ang / reach, 0.0, 1.0), core = clamp(1.0 - ang / (0.05 + 0.26 * s), 0.0, 1.0);
    lit = floor(pow(lit, 1.3) * 7.0 + 0.5 + 0.35 * (hash(vec3(floor(q * size / cell), 1.0)) - 0.5)) / 7.0;
    float lum = dot(o, vec3(0.30, 0.59, 0.11)), wall = smoothstep(0.25, 1.25, ang);
    o = mix(o, Dye * (0.10 + 0.85 * lum), clamp(s * (0.45 + 0.5 * wall), 0.0, 0.95));      // dyed, and closing in
    o *= 1.0 - 0.55 * s * wall;
    // (far off it's small, not faint: the light's what's left when everything else about them is too small to see)
    float there = min(1.0, s / 0.06);
    o = mix(o, mix(Dye, Bright, 0.35 + 0.65 * lit), clamp(lit * (0.6 + 0.4 * s) * there, 0.0, 0.92));
    return mix(o, Bright, step(0.35, core) * max(s * 0.75, 0.62 * there));
}

// Someone in it: cut out in flat tones, however dark it is where they are, and in their own colours the more they're looked at.
vec3 body(vec3 was, vec3 n, vec4 who) {
    float top = max(max(was.r, was.g), was.b);
    float tone = floor(max(sqrt(top) * 0.9, 0.20 + 0.27 * dot(n, vec3(0.42, 0.82, 0.39))) * 7.0 + 0.5) / 7.0;
    vec3 cast = mix(Low, who.rgb, 0.30) * (0.22 + 1.05 * tone);
    // (too dark to have a colour of its own, it's given theirs)
    vec3 own = mix(cast * 1.25, was / max(top, 0.02) * tone, smoothstep(0.02, 0.10, top));
    return mix(cast, own, 0.12 + 0.80 * smoothstep(0.4, 1.0, who.a));
}

void main() {
    vec3 was = texture(Sampler0, uv).rgb;
    float z = texture(Sampler1, uv).r;
    float lum = dot(was, vec3(0.30, 0.59, 0.11));
    vec2 size2 = vec2(textureSize(Sampler0, 0)), texel = max(1.0, floor(size2.y / 720.0)) / size2; // (a line's as thick on any screen)
    // Who's here; or, where nobody is, whose edge is a step away: that's the line round them.
    vec4 who = texture(Sampler2, uv), line = vec4(0.0);
    if (who.a == 0.0) for (int i = 0; i < 4; i++) {
        vec4 w = texture(Sampler2, uv + texel * vec2(i == 0 ? 1.0 : i == 1 ? -1.0 : 0.0, i == 2 ? 1.0 : i == 3 ? -1.0 : 0.0));
        if (w.a > line.a) line = w;
    }
    line = vec4(mix(line.rgb, vec3(1.0), 0.2), Wave.z * line.a * (0.45 + 0.5 * line.a));
    if (z > 0.99999) {                                      // the sky: dusk, once the pulse is well out
        float k = Wave.z * smoothstep(8.0, 26.0, Wave.y);
        fragColor = vec4(flooded(mix(mix(was, Low * (0.35 + 0.5 * lum) * (1.0 - 0.3 * Gaze), k * 0.85), line.rgb, line.a)), 1.0);
        return;
    }
    vec3 p = spot(uv), d = p - From;
    float far = length(d), off = length(p);
    // Which way the face looks, from its neighbours (the nearer one each way, so an edge doesn't bend it).
    vec3 px = spot(uv + vec2(texel.x, 0.0)) - p, mx = p - spot(uv - vec2(texel.x, 0.0)), py = spot(uv + vec2(0.0, texel.y)) - p, my = p - spot(uv - vec2(0.0, texel.y));
    vec3 face = cross(dot(px, px) < dot(mx, mx) ? px : mx, dot(py, py) < dot(my, my) ? py : my), n = abs(face);
    face = normalize(face + vec3(1e-9)) * (dot(face, p) > 0.0 ? -1.0 : 1.0);
    vec3 side = n.x > n.y && n.x > n.z ? vec3(1, 0, 0) : n.y > n.z ? vec3(0, 1, 0) : vec3(0, 0, 1);
    vec3 w = p + Grid;                                      // on the blocks
    float size = far > 18.0 ? 8.0 : 16.0;                   // (a skin's pixel; two of them far off)
    vec3 cell = floor(w * size + side * 0.5), mid = (cell + 0.5) / size;
    float r = length(mix(mid, w, side) - Grid - From), h = max(hash(cell), 0.004); // (never quite nothing: that one would never go out)

    // Dusk: four flat steps of its colour, laid down by the pulse as it goes, a pixel at a time at the front. It's heard, not
    // seen: what's in the dark has its shape all the same, one flat tone a side, less of it the further off.
    float form = (side.y > 0.5 ? (face.y > 0.0 ? 0.44 : 0.12) : side.z > 0.5 ? 0.31 : 0.21) * (1.0 - 0.8 * smoothstep(8.0, 46.0, off));
    float step4 = max(floor(sqrt(lum) * 5.0 + 0.3) / 5.0, floor(form * 16.0 + 0.5) / 16.0);
    vec3 dusk = Low * (0.16 + 0.95 * step4);
    dusk = mix(dusk, was * 0.6, 0.16);
    // Where a thing ends and there's nothing for a good way behind it, a line, as it'd be drawn: the edge of a roof, a rail, a kerb seen from above.
    float gone = max(max(-dot(face, px), dot(face, mx)), max(-dot(face, py), dot(face, my)));
    dusk = mix(dusk, mix(Low, High, 0.55), step(0.55 + 0.02 * off, gone) * (0.75 - 0.6 * smoothstep(6.0, 48.0, off)));
    dusk *= 1.0 - 0.34 * Gaze;
    float here = step(r + h * 1.6, Wave.y) * Wave.z;
    if (who.a > 0.0) dusk = mix(dusk, body(was, face, who), min(1.0, who.a * 2.5));
    vec3 o = mix(was, dusk, here);

    float since = Wave.x - r;
    if (since > 0.0 && since < 26.0) {
        // The echo: the front, torn, then scattered pixels behind it going out one by one, and two fainter fronts after.
        float turn = atan(d.z, d.x), torn = 0.5 + 0.5 * sin(turn * 5.0 + sin(turn * 3.0 + Wave.w) * 2.0 + r * 0.6);
        float lit = 0.0;
        for (int i = 0; i < 3; i++) {
            float back = Wave.x - float(i) * 2.6 - r, k = 1.0 - float(i) * 0.3;
            if (back < 0.0) continue;
            lit = max(lit, step(h, (1.0 - back / 0.5) * 1.6) * k * step(0.12, torn));
            lit = max(lit, step(h, 0.55 * exp(-back * 0.9)) * 0.62 * k);
        }
        // Corners and edges ring on longest: the outermost pixel of each block's face.
        vec3 f = fract(mid), rim = step(f, vec3(1.01 / size)) + step(1.0 - 1.01 / size, f);
        rim *= 1.0 - side;
        float edge = min(1.0, rim.x + rim.y + rim.z), corner = step(1.5, rim.x + rim.y + rim.z);
        lit = max(lit, max(edge * step(max(hash(cell + 7.0), 0.004), 0.9 * exp(-since * 0.22)) * 0.42, corner * step(since, 20.0) * 0.6));
        lit *= Wave.z * step(r, 42.0) * (1.0 - step(0.01, who.a) * step(1.2, since)); // (over someone it passes and is gone: they move, and the blocks it's drawn on don't)
        o = mix(o, lit > 0.85 ? mix(High, vec3(1.0), 0.6) : lit > 0.5 ? High : mix(Low, High, 0.55), step(0.02, lit) * (0.35 + 0.65 * lit));
    }

    // What it found, answering (the newest first, so none after the first that's nothing).
    for (int i = 0; i < 8; i++) {
        vec4 a = i < 4 ? Ask0[i] : Ask1[i - 4]; vec3 hue = (i < 4 ? Hue0[i] : Hue1[i - 4]).rgb;
        if (a.w < 0.0) break;
        float q = length(mix(mid, w, side) - Grid - a.xyz), at = a.w * 3.2 - q, go = clamp(1.0 - a.w / 1.1, 0.0, 1.0);
        float on = step(0.0, at) * step(at, 0.2) * step(h, go * 1.4) + step(0.75, at) * step(at, 0.87) * step(h, go);
        o = mix(o, hue, min(1.0, on) * Wave.z * step(q, 3.4));
    }
    fragColor = vec4(flooded(mix(o, line.rgb, line.a * here)), 1.0);
}
