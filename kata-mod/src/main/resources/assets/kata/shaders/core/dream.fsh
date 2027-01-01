#version 150
// Not fully awake: the picture soft, washed of its colour, light bleeding out of it, closing in at the edges. Much: how much, the time, the size in pixels.
uniform sampler2D Sampler0;
uniform vec4 Much;
in vec2 uv;
out vec4 fragColor;

void main() {
    float k = Much.x, t = Much.y;
    vec2 mid = uv - 0.5;
    float out_ = dot(mid, mid) * 2.0;
    vec2 p = uv + vec2(sin(uv.y * 9.0 + t * 1.3), cos(uv.x * 8.0 + t * 1.1)) * 0.0022 * k * (0.4 + out_);
    // Seen twice, a little apart, and blurred more the further out.
    float r = k * (1.2 + 9.0 * out_);
    vec3 sum = vec3(0.0);
    float all = 0.0;
    for (int i = 0; i < 20; i++) {
        float a = float(i) * 2.39996, d = sqrt((float(i) + 0.5) / 20.0);
        float w = 1.2 - d;
        sum += texture(Sampler0, p + vec2(cos(a), sin(a)) * d * r * (Much.w / 1080.0) / Much.zw * 3.0).rgb * w;
        all += w;
    }
    vec3 c = sum / all;
    vec3 twice = texture(Sampler0, 0.5 + (p - 0.5) * (1.0 - 0.02 * k) + vec2(0.004 * sin(t * 0.9), 0.0) * k).rgb;
    c = mix(c, twice, 0.28 * k);
    float g = dot(c, vec3(0.299, 0.587, 0.114));
    vec3 pale = mix(vec3(g), vec3(g) * vec3(0.96, 1.0, 1.06), 0.7) * 0.86 + 0.13;
    c = mix(c, mix(c, pale, 0.78), k);
    c += k * 0.22 * smoothstep(0.55, 1.0, g);
    c *= 1.0 - k * 0.72 * smoothstep(0.18, 0.95, out_);
    fragColor = vec4(c, 1.0);
}
