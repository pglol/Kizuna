#version 150
// The town's fog as what it is, something that fills the air: how far off a thing is (Sampler0) is how much of it lies in between.
// It lies on the streets and thins out upwards, goes by in slow banks, and from up high there's far more of it below you than round you.
uniform sampler2D Sampler0;
uniform mat4 Back;      // from the screen to the world round the eye
uniform vec3 Grid;      // where the eye is in the noise
uniform vec4 Air;       // how much there is, how deep it lies, where the ground is (from the eye), how far off it starts
uniform vec4 Tint;      // its colour, and how high up the eye is (0 in the street, 1 over the roofs)
uniform vec4 Sun;       // which way, and how much of it comes through
// The sun itself, seen in the air: under each spot near by how high up the shade of whatever's between it and the sun comes (Sampler1).
uniform sampler2D Sampler1;
uniform vec4 Beam;      // its colour, and how strong
uniform vec4 Over;      // where that map's corner is (from the eye), how wide it is, how high up the eye is in it
uniform vec3 Roof;      // where the eye is over the clouds' gaps, and how high they are (from the eye)
// Auras, as lights in it: where each is (from the eye) and how far it reaches; its colour and how strong it is. And how far their rays have turned.
uniform vec4 Lamp0; uniform vec4 Lamp1; uniform vec4 Lamp2; uniform vec4 Lamp3;
uniform vec4 Glow0; uniform vec4 Glow1; uniform vec4 Glow2; uniform vec4 Glow3;
uniform vec3 Turn;
in vec2 uv;
out vec4 fragColor;

float hash(vec3 p) { p = mod(p, 289.0); p = fract(p * vec3(0.1031, 0.1030, 0.0973)); p += dot(p, p.yzx + 33.33); return fract((p.x + p.y) * p.z); }
float noise(vec3 p) {
    vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i), hash(i + vec3(1, 0, 0)), f.x), mix(hash(i + vec3(0, 1, 0)), hash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash(i + vec3(0, 0, 1)), hash(i + vec3(1, 0, 1)), f.x), mix(hash(i + vec3(0, 1, 1)), hash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}
vec3 spot(float d) { vec4 p = Back * vec4(uv * 2.0 - 1.0, d * 2.0 - 1.0, 1.0); return p.xyz / p.w; }

float flat2(vec2 p) {
    vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(vec3(i, 7.0)), hash(vec3(i + vec2(1, 0), 7.0)), f.x), mix(hash(vec3(i + vec2(0, 1), 7.0)), hash(vec3(i + vec2(1, 1), 7.0)), f.x), f.y);
}

const int SHAFTS = 30;
const float REACH = 92.0;
/** How much sunlit air there is from the eye to there: between the houses, and where it comes down through gaps overhead. */
float shafts(vec3 ray, float far, float grain) {
    float end = min(far, REACH), some = 0.0, was = 0.0;
    vec2 lean = Sun.xz / max(Sun.y, 0.22);
    for (int i = 0; i < SHAFTS; i++) {
        float u = (float(i) + 1.0) / float(SHAFTS), t = end * u * sqrt(u), span = t - was;
        vec3 p = ray * (was + span * grain);
        was = t;
        vec2 at = (p.xz - Over.xy) / Over.z, edge = min(at, 1.0 - at);
        float in1 = smoothstep(0.0, 0.06, min(edge.x, edge.y));
        if (in1 <= 0.0) continue;
        float shade = texture(Sampler1, at).r + Over.w;
        float lit = smoothstep(-0.7, 0.9, p.y - shade);
        if (lit <= 0.0) continue;
        vec2 q = Roof.xy + p.xz + lean * (Roof.z - p.y);
        float gap = smoothstep(0.52, 0.60, 0.62 * flat2(q * 0.13) + 0.38 * flat2(q * 0.37 + 31.0));
        some += lit * in1 * (0.03 + 4.8 * gap) * span * exp(-t * 0.030) * (1.0 - smoothstep(18.0, 46.0, p.y - Air.z));
    }
    return some;
}

const int RAYS = 18;
/** The light of one of them that's in the air between here and there: rays out of the middle of it, dying away, none of it behind a wall. */
vec3 lamp(vec3 ray, float far, float grain, vec4 at, vec4 glow) {
    if (glow.w < 0.004) return vec3(0.0);
    float b = dot(ray, at.xyz), miss = length(at.xyz - ray * b);
    if (miss >= at.w) return vec3(0.0);
    float h = sqrt(at.w * at.w - miss * miss), t0 = max(b - h, 0.15), t1 = min(b + h, far);
    if (t1 <= t0) return vec3(0.0);
    float span = (t1 - t0) / float(RAYS), some = 0.0;
    for (int i = 0; i < RAYS; i++) {
        vec3 d = ray * (t0 + span * (float(i) + grain)) - at.xyz;
        float l = length(d), k = l / at.w;
        if (k >= 1.0) continue;
        vec3 way = d / max(l, 0.001);
        float beam = smoothstep(0.44, 0.72, 0.7 * noise(way * 4.2 + Turn) + 0.3 * noise(way * 10.5 - Turn * 1.7 + 40.0));
        float fall = (1.0 - k) * (1.0 - k) / (0.35 + l * 0.55);
        some += fall * (0.20 + 1.15 * beam * smoothstep(0.25, 1.3, l));
    }
    return glow.rgb * (1.0 - exp(-some * span * glow.w));
}

const int STEPS = 22;
void main() {
    float d = texture(Sampler0, uv).r;
    bool open = d > 0.99999;
    vec3 to = spot(min(d, 0.9999)), ray = normalize(to);
    float far = open ? 420.0 : min(length(to), 420.0);
    if (open && ray.y < -0.001) far = min(far, max(0.0, (Air.z - 3.0) / ray.y)); // (past what's loaded there's ground all the same)
    float near = min(Air.w, far), grain = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    float left = 1.0, was = near, glow = pow(max(dot(ray, Sun.xyz), 0.0), 7.0) * Sun.w;
    vec3 sum = vec3(0.0);
    for (int i = 0; i < STEPS && left > 0.012 && Air.x > 0.002; i++) {
        float u = (float(i) + 1.0) / float(STEPS), t = near + (far - near) * u * sqrt(u), span = t - was;
        vec3 p = ray * (was + span * (0.15 + 0.7 * grain));
        was = t;
        float up = p.y - Air.z, deep = 1.0 - smoothstep(Air.y * 0.3, Air.y, up);
        if (deep <= 0.0) continue;
        // (banks of it: long and low, one over another)
        vec3 q = Grid + p * vec3(0.021, 0.055, 0.021);
        float bank = 0.66 * noise(q) + 0.34 * noise(q * 2.7 + 11.0), under = Tint.w * smoothstep(2.0, 19.0, -p.y + 9.0 * (bank - 0.5));
        float thick = Air.x * deep * (0.031 * (0.35 + 0.65 * smoothstep(0.0, 28.0, t)) * (0.45 + 1.1 * bank) + 0.060 * under * (0.55 + 0.9 * bank));
        float pass = exp(-thick * span);
        // lit from above: bright along the top of each bank, duller down in it
        float lit = 0.90 + 0.13 * smoothstep(0.0, Air.y, up) + 0.16 * (bank - 0.5) + 0.05 * under;
        sum += left * (1.0 - pass) * (Tint.rgb * lit + vec3(0.20, 0.15, 0.09) * glow);
        left *= pass;
    }
    float much = 1.0 - left, sun = 0.0, dull = 0.0;
    if (Beam.w > 0.004) {
        float c = dot(ray, Sun.xyz);
        // (brightest looking towards it, but there from the side as well)
        sun = 1.0 - exp(-shafts(ray, open ? 420.0 : length(to), grain) * Beam.w * (0.42 + 0.75 * smoothstep(-0.3, 1.0, c) + 0.7 * pow(max(c, 0.0), 6.0)));
        sun = 0.80 * sun * (0.45 + 0.55 * smoothstep(0.05, 0.6, sun)) * (1.0 - 0.55 * much);
        // (and between them it's a shade duller, or they'd be lost against a bright sky)
        dull = 0.15 * smoothstep(0.1, 0.9, c) * (1.0 - smoothstep(0.0, 0.45, sun)) * min(1.0, Beam.w * 60.0) * smoothstep(6.0, 40.0, open ? 420.0 : length(to));
    }
    float solid = open ? 420.0 : length(to);
    vec3 auras = lamp(ray, solid, grain, Lamp0, Glow0) + lamp(ray, solid, grain, Lamp1, Glow1) + lamp(ray, solid, grain, Lamp2, Glow2) + lamp(ray, solid, grain, Lamp3, Glow3);
    float shine = min(1.0, max(auras.r, max(auras.g, auras.b)));
    if (much < 0.003 && sun < 0.003 && dull < 0.003 && shine < 0.003) discard;
    // (laid over what's there, its own light added: what's behind a beam is still seen through it)
    fragColor = vec4(sum + Beam.rgb * sun + auras + (grain - 0.5) / 255.0, 1.0 - (1.0 - much) * (1.0 - 0.72 * sun) * (1.0 - dull) * (1.0 - 0.45 * shine));
}
