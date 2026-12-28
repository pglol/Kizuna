package net.pglol.kata.client;

import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.KataFx;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Every effect of a fight, drawn by hand the way an anime does it: flat colour with hard edges, an ink line round the
 * smoke, light as sharp tapering streaks, and everything gone by getting smaller, not by fading. All of Kata's own
 * particles (see KataFx) are drawn here, whoever spawns them; and the vanishing dodge.
 */
public final class Fx {
    private Fx() {
    }

    private enum Kind { STREAK, PUFF, FLAKE, STAR, MOTE, DROP, CHUNK, EMBER }

    private static final class Bit {
        Kind kind;
        double x, y, z, vx, vy, vz;
        float drag, fall, life, size, len, turn, spin;
        int rgb;
        long born;
        boolean hot;
        /** Which of the smokes (or, a flake, its ragged shape). */
        int row;
        boolean flip;
    }

    private static final int INK = 0x15131A, DUST = 0xDAD3C6, SOOT = 0x58535A, MOST = 1100;
    private static final Identifier SMOKE = Identifier.of("kata_core", "textures/fx/smoke.png");
    private static final List<Bit> BITS = new ArrayList<>();
    private static final Random R = new Random();
    private static long last;

    static void init() {
        own(KataFx.SPARK, (x, y, z, v) -> streak(new Vec3d(x, y, z), v.multiply(9), 0.03f, 0.24f, 0.3f, 0xFFD27A));
        own(KataFx.PUFF, (x, y, z, v) -> puff(new Vec3d(x, y, z), v.multiply(14), 0.34f, 0.8f, DUST));
        own(KataFx.WISP, (x, y, z, v) -> wisp(new Vec3d(x, y, z), v.multiply(12), 0.24f, 0.8f, 0xE9E6E0));
        own(KataFx.SOOT, (x, y, z, v) -> {
            if (R.nextInt(3) == 0) puff(new Vec3d(x, y, z), v.multiply(16), 0.5f, 1.5f, SOOT);
            else wisp(new Vec3d(x, y, z), v.multiply(18), 0.45f, 1.7f, SOOT);
        });
        own(KataFx.EMBER, (x, y, z, v) -> ember(new Vec3d(x, y, z), v.multiply(16)));
        own(KataFx.FLAKE, (x, y, z, v) -> flake(new Vec3d(x, y, z), v.multiply(12)));
        own(KataFx.STAR, (x, y, z, v) -> star(new Vec3d(x, y, z), 1.1f, 0.2f, 0xFFF3D0));
        own(KataFx.MOTE, (x, y, z, v) -> mote(new Vec3d(x, y, z), v.multiply(16), 0xFFE9B0));
        own(KataFx.DROP, (x, y, z, v) -> drop(new Vec3d(x, y, z), v.multiply(16)));
        ParticleFactoryRegistry.getInstance().register(KataFx.CHUNK, (fx, w, x, y, z, vx, vy, vz) -> {
            chunk(new Vec3d(x, y, z), new Vec3d(vx, vy, vz).multiply(14), fx.getBlockState());
            return null;
        });
    }

    private interface Make {
        void at(double x, double y, double z, Vec3d v);
    }

    /** A particle of ours: spawned as Minecraft's are, never one of them. */
    private static <T extends ParticleEffect> void own(ParticleType<T> type, Make make) {
        ParticleFactoryRegistry.getInstance().register(type, (fx, w, x, y, z, vx, vy, vz) -> {
            make.at(x, y, z, new Vec3d(vx, vy, vz));
            return null;
        });
    }

    /** Ours in place of one of Minecraft's (anything not to do with a body or a blow is left as it is). */
    public static ParticleEffect ours(ParticleEffect was) {
        ParticleType<?> t = was.getType();
        if (t == ParticleTypes.CRIT || t == ParticleTypes.ENCHANTED_HIT || t == ParticleTypes.DAMAGE_INDICATOR || t == ParticleTypes.ELECTRIC_SPARK) return KataFx.SPARK;
        if (t == ParticleTypes.SWEEP_ATTACK || t == ParticleTypes.FLASH) return KataFx.STAR;
        if (t == ParticleTypes.POOF || t == ParticleTypes.CLOUD || t == ParticleTypes.EXPLOSION) return KataFx.PUFF;
        if (t == ParticleTypes.BLOCK && was instanceof BlockStateParticleEffect b) return new BlockStateParticleEffect(KataFx.CHUNK, b.getBlockState());
        return was;
    }

    // ---- the pieces (speeds in blocks a second, sizes in blocks) ----

    private static Bit bit(Kind k, Vec3d at, Vec3d v, float size, float life, int rgb) {
        if (BITS.size() >= MOST) BITS.remove(0);
        Bit b = new Bit();
        b.kind = k;
        b.x = at.x;
        b.y = at.y;
        b.z = at.z;
        b.vx = v.x;
        b.vy = v.y;
        b.vz = v.z;
        b.size = size;
        b.life = life;
        b.rgb = rgb;
        b.born = System.nanoTime();
        b.turn = R.nextFloat() * 6.28f;
        BITS.add(b);
        return b;
    }

    /** A sharp line of light thrown out: len, how long it is for its speed (seconds of flight). */
    static void streak(Vec3d at, Vec3d v, float width, float life, float len, int rgb) {
        Bit b = bit(Kind.STREAK, at, v, width, life * (0.7f + 0.6f * R.nextFloat()), rgb);
        b.len = len * 0.25f;
        b.drag = 6;
        b.fall = 5;
        b.hot = true;
    }

    /** A line of ink the same way, straight and level. */
    static void slash(Vec3d at, Vec3d v, float width, float life, int rgb) {
        Bit b = bit(Kind.STREAK, at, v, width, life, rgb);
        b.len = 0.09f;
        b.drag = 7;
    }

    static void puff(Vec3d at, Vec3d v, float size, float life, int rgb) {
        Bit b = bit(Kind.PUFF, at, v, size * (0.6f + 0.8f * R.nextFloat()), life * (0.7f + 0.6f * R.nextFloat()), rgb);
        b.drag = 4.5f;
        b.fall = -0.5f;
        b.row = R.nextInt(5);
        b.flip = R.nextBoolean();
        b.turn = (R.nextFloat() - 0.5f) * 0.7f; // (lit from above: never turned far)
        b.spin = (R.nextFloat() - 0.5f) * 0.5f;
    }

    /** Smoke drawn out thin, climbing. */
    private static void wisp(Vec3d at, Vec3d v, float size, float life, int rgb) {
        puff(at, v, size, life, rgb);
        Bit b = BITS.get(BITS.size() - 1);
        b.row = 5 + R.nextInt(3);
        b.drag = 2.2f;
        b.fall = -0.9f;
    }

    /** A spark of something burning, riding the draft and winking out. */
    static void ember(Vec3d at, Vec3d v) {
        Bit b = bit(Kind.EMBER, at, v, 0.012f + 0.014f * R.nextFloat(), 0.7f + R.nextFloat(), 0xFF8A2A);
        b.fall = -0.5f;
        b.drag = 1.2f;
    }

    private static void flake(Vec3d at, Vec3d v) {
        Bit b = bit(Kind.FLAKE, at, v.add((R.nextDouble() - 0.5) * 0.5, 0.15, (R.nextDouble() - 0.5) * 0.5), 0.02f + 0.045f * R.nextFloat() * R.nextFloat(), 1.4f + 1.4f * R.nextFloat(), R.nextInt(3) == 0 ? 0xA8A29B : 0x35313A);
        b.spin = 2 + 4 * R.nextFloat();
        b.fall = 0.28f; // (let go of, it hangs, then comes down turning over)
        b.drag = 1.3f;
        b.row = R.nextInt(1 << 15);
    }

    static void star(Vec3d at, float size, float life, int rgb) {
        bit(Kind.STAR, at, Vec3d.ZERO, size, life, rgb).hot = true;
    }

    private static void mote(Vec3d at, Vec3d v, int rgb) {
        bit(Kind.MOTE, at, v, 0.035f, 1.1f, rgb);
    }

    private static void drop(Vec3d at, Vec3d v) {
        Bit b = bit(Kind.DROP, at, v, 0.05f, 0.7f, 0x8FD3F2);
        b.fall = 11;
        b.drag = 0.6f;
    }

    static void chunk(Vec3d at, Vec3d v, BlockState s) {
        var w = MinecraftClient.getInstance().world;
        int rgb = w == null || s.isAir() ? 0x8A8378 : s.getMapColor(w, BlockPos.ofFloored(at)).color;
        Bit b = bit(Kind.CHUNK, at, v.add((R.nextDouble() - 0.5) * 1.2, 0.8 + R.nextDouble() * 1.4, (R.nextDouble() - 0.5) * 1.2), 0.035f + 0.05f * R.nextFloat(), 0.7f, rgb == 0 ? 0x8A8378 : rgb);
        b.fall = 13;
        b.drag = 0.5f;
        b.spin = 9;
    }

    // ---- put together ----

    /** A strike landing: streaks fanned out off the far side of them, and inked dust jumping off them for a heavy. */
    static void burst(Vec3d at, Vec3d along, boolean heavy, float power, int look) {
        int[] c = StyleForm.light(look, heavy);
        int rgb = c[0] << 16 | c[1] << 8 | c[2], n = heavy ? 12 + (int) (10 * power) : 7;
        for (int i = 0; i < n; i++) {
            Vec3d v = along.multiply(3 + R.nextDouble() * (heavy ? 9 : 5)).add(any().multiply(heavy ? 5.5 : 3.5));
            streak(at, v, heavy ? 0.045f : 0.028f, heavy ? 0.36f : 0.24f, heavy ? 0.42f : 0.3f, i % 3 == 0 ? 0xFFFFFF : rgb);
        }
        star(at, heavy ? 0.9f + 0.6f * power : 0.42f, heavy ? 0.17f : 0.11f, 0xFFFFFF);
        if (heavy) for (int i = 0; i < 4; i++) puff(at.add(along.multiply(0.75)), along.multiply(4 + 5 * R.nextDouble()).add(any().multiply(1.3)), 0.19f, 0.5f, DUST); // (out behind them, never over the one it's thrown on)
    }

    /** A ring of dust thrown out along the floor. */
    static void ring(Vec3d feet, double speed, int n, float size) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n + R.nextDouble() * 0.3;
            puff(feet.add(Math.cos(a) * 0.25, 0.14, Math.sin(a) * 0.25), new Vec3d(Math.cos(a) * speed, 0.35, Math.sin(a) * speed), size, 0.5f, DUST);
        }
    }

    private static Vec3d any() {
        return new Vec3d(R.nextGaussian(), R.nextGaussian(), R.nextGaussian()).multiply(0.6);
    }

    // ---- the vanishing dodge ----

    private static final class Gone {
        long at;
        Vec3d way;
        Vec3d[] shape;
        boolean back;
    }

    private static final Map<Integer, Gone> GONE = new HashMap<>();
    /** Out of sight from and until (seconds into the dodge). */
    private static final float OUT = 0.03f, IN = 0.26f;

    /** They've slipped a strike clean (dodging which way: DefenceForm's, 4 a hop). Gone, if that's their pick; false: it isn't. */
    static boolean slipped(int id, int dir) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Entity e = mc.world == null ? null : mc.world.getEntityById(id);
        if (!(e instanceof LivingEntity l) || Look.of(e, Look.DODGE) != Look.VANISH) {
            return false;
        }
        Vec3d fw = Vec3d.fromPolar(0, l.bodyYaw), left = new Vec3d(fw.z, 0, -fw.x);
        Gone g = new Gone();
        g.at = System.nanoTime();
        g.way = switch (dir) {
            case DefenceForm.LEFT -> left;
            case DefenceForm.RIGHT -> left.multiply(-1);
            case DefenceForm.DUCK, 4 -> new Vec3d(0, 1, 0);
            default -> fw.multiply(-1);
        };
        if (GONE.size() > 64) GONE.clear();
        GONE.put(id, g);
        g.shape = Afterimages.shape(id);
        Afterimages.clear(id);
        // Cut out of the air: hard lines of ink through where they stood, the way they went, white hot at the edges.
        Vec3d at = l.getPos();
        for (int i = 0; i < 11; i++) {
            Vec3d from = at.add((R.nextDouble() - 0.5) * 0.5, 0.15 + 1.65 * i / 10.0, (R.nextDouble() - 0.5) * 0.5).subtract(g.way.multiply(0.5));
            slash(from, g.way.multiply(13 + 9 * R.nextDouble()), 0.022f + 0.03f * R.nextFloat(), 0.26f + 0.1f * R.nextFloat(), i % 3 == 1 ? 0xFFFFFF : INK);
        }
        ring(at, 4.2, 6, 0.17f);
        // What's left of them burns off as ash, drawn along after them, a thread of smoke going up out of it.
        if (g.shape != null) for (float[] q : LIMBS) {
            Vec3d a = g.shape[(int) q[0]], b = g.shape[(int) q[1]];
            for (int k = 0; k < 6; k++) {
                Vec3d p = a.lerp(b, R.nextDouble()).add(any().multiply(q[2] * 0.7)), v = g.way.multiply(0.6 + 1.6 * R.nextDouble()).add(any().multiply(0.5));
                if (k < 4) flake(p, v);
                else ember(p, v.multiply(1.5));
            }
            if (q[2] > 0.2f || R.nextInt(4) == 0) wisp(a.lerp(b, 0.5), g.way.multiply(1.8), 0.36f, 0.75f, SOOT);
        }
        return true;
    }

    /** Gone from sight right now (not drawn at all). */
    public static boolean vanished(Entity e) {
        if (Fight.previewing && Fight.previewDodge >= 0 && Look.of(e, Look.DODGE) == Look.VANISH) {
            float s = Fight.secs(Fight.previewStart) % 1;
            return s > OUT && s < IN;
        }
        Gone g = GONE.get(e.getId());
        if (g == null) return false;
        float s = (System.nanoTime() - g.at) / 1e9f;
        return s > OUT && s < IN;
    }

    /** Back again: the lines rushing in to where they are now, a glint, and the floor feeling it. */
    private static void returns(MinecraftClient mc) {
        if (GONE.isEmpty()) return;
        long now = System.nanoTime();
        for (var it = GONE.entrySet().iterator(); it.hasNext(); ) {
            var en = it.next();
            Gone g = en.getValue();
            float s = (now - g.at) / 1e9f;
            if (!g.back && s >= IN - 0.02f) {
                g.back = true;
                Entity e = mc.world.getEntityById(en.getKey());
                if (e == null) continue;
                Vec3d at = e.getLerpedPos(mc.getRenderTickCounter().getTickDelta(false));
                for (int i = 0; i < 14; i++) {
                    double a = R.nextDouble() * Math.PI * 2, far = 1.1 + R.nextDouble() * 0.6;
                    Vec3d off = new Vec3d(Math.cos(a) * far, 0.2 + R.nextDouble() * 1.7, Math.sin(a) * far), to = new Vec3d(0, 0.9, 0).subtract(off);
                    slash(at.add(off), to.multiply(9), 0.02f + 0.02f * R.nextFloat(), 0.16f, i % 2 == 0 ? INK : 0xFFFFFF);
                }
                star(at.add(0, 1.5, 0), 0.55f, 0.16f, 0xFFFFFF);
                ring(at, 3, 5, 0.14f);
            }
            if (s > 1) it.remove();
        }
    }

    // ---- drawing ----

    static void render(MatrixStack ms, VertexConsumerProvider vcp, Vec3d cam) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.nanoTime();
        float dt = last == 0 || mc.isPaused() ? 0 : Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        if (mc.world == null) {
            BITS.clear();
            GONE.clear();
            return;
        }
        returns(mc);
        if (BITS.isEmpty() && GONE.isEmpty()) return;
        BITS.removeIf(b -> (now - b.born) / 1e9f >= b.life);
        for (Bit b : BITS) {
            float hold = (float) Math.exp(-b.drag * dt);
            b.vx *= hold;
            b.vy = b.vy * hold - b.fall * dt;
            b.vz *= hold;
            b.x += b.vx * dt;
            b.y += b.vy * dt;
            b.z += b.vz * dt;
            b.turn += b.spin * dt;
            if (b.kind == Kind.CHUNK && b.vy < 0 && !mc.world.getBlockState(BlockPos.ofFloored(b.x, b.y - b.size, b.z)).getCollisionShape(mc.world, BlockPos.ofFloored(b.x, b.y - b.size, b.z)).isEmpty()) {
                b.vy *= -0.3; // off the floor once or twice, and still
                b.vx *= 0.5;
                b.vz *= 0.5;
                b.spin *= 0.4f;
            }
        }
        Matrix4f m = ms.peek().getPositionMatrix();
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getDebugQuads());
        for (Gone g : GONE.values()) cut(vc, m, g, (now - g.at) / 1e9f, cam);
        for (Bit b : BITS) {
            float u = (now - b.born) / 1e9f / b.life;
            Vec3d at = new Vec3d(b.x, b.y, b.z).subtract(cam);
            double d = at.length();
            if (d < 0.35 || d > 96) continue;
            Vec3d n = at.multiply(1 / d), r = n.crossProduct(new Vec3d(0, 1, 0));
            r = r.lengthSquared() < 1e-6 ? new Vec3d(1, 0, 0) : r.normalize();
            Vec3d up = r.crossProduct(n);
            switch (b.kind) {
                case STREAK -> {
                    Vec3d v = new Vec3d(b.vx, b.vy, b.vz), side = v.crossProduct(at);
                    if (side.lengthSquared() < 1e-9) continue;
                    side = side.normalize();
                    float w = b.size * (1 - u * u);
                    Vec3d tail = at.subtract(v.multiply(b.len)), mid = at.subtract(v.multiply(b.len * 0.25));
                    kite(vc, m, at, mid, tail, side.multiply(w), b.rgb, 255);
                    if (b.hot) {
                        Vec3d near = n.multiply(-0.006);
                        kite(vc, m, at.add(near), mid.add(near), at.subtract(v.multiply(b.len * 0.7)).add(near), side.multiply(w * 0.45), 0xFFFFFF, 255);
                    }
                }
                case PUFF, FLAKE, CHUNK -> { } // (lit by the world: below)
                case STAR -> { // four long points, held a frame and shut
                    float s = b.size * (u < 0.25f ? 1 : 1 - (u - 0.25f) / 0.75f), th = s * 0.09f;
                    Vec3d a = at.subtract(n.multiply(Math.min(0.4, d * 0.3))), tr = r.multiply(Math.cos(0.3)).add(up.multiply(Math.sin(0.3))), tu = up.multiply(Math.cos(0.3)).subtract(r.multiply(Math.sin(0.3)));
                    quad(vc, m, a.add(tr.multiply(s)), a.add(tu.multiply(th)), a.subtract(tr.multiply(s)), a.subtract(tu.multiply(th)), b.rgb, 245);
                    quad(vc, m, a.add(tu.multiply(s * 0.62)), a.add(tr.multiply(th)), a.subtract(tu.multiply(s * 0.62)), a.subtract(tr.multiply(th)), b.rgb, 245);
                }
                case MOTE, EMBER -> {
                    float s = b.size * (1 - u * u), c = MathHelper.cos(b.turn), q = MathHelper.sin(b.turn);
                    if (b.kind == Kind.EMBER) s *= 0.65f + 0.35f * MathHelper.sin((now - b.born) / 4.5e7f + b.turn * 5); // (breathing as it burns)
                    Vec3d x = r.multiply(c * s).add(up.multiply(q * s)), y = up.multiply(c * s).subtract(r.multiply(q * s));
                    if (b.kind == Kind.MOTE) {
                        x = r.multiply(s * 0.55);
                        y = up.multiply(s * 1.5);
                    }
                    if (b.kind == Kind.EMBER) quad(vc, m, at.add(x.multiply(1.9)), at.add(y.multiply(1.9)), at.subtract(x.multiply(1.9)), at.subtract(y.multiply(1.9)), 0xD8400F, 110);
                    quad(vc, m, at.add(x).subtract(n.multiply(0.004)), at.add(y).subtract(n.multiply(0.004)), at.subtract(x).subtract(n.multiply(0.004)), at.subtract(y).subtract(n.multiply(0.004)), b.kind == Kind.EMBER && u < 0.4f ? 0xFFD98A : b.rgb, 255);
                }
                case DROP -> {
                    Vec3d v = new Vec3d(b.vx, b.vy, b.vz), side = v.crossProduct(at);
                    if (side.lengthSquared() < 1e-9) continue;
                    kite(vc, m, at, at.subtract(v.multiply(0.012)), at.subtract(v.multiply(0.05)), side.normalize().multiply(b.size * (1 - u) * 0.6), b.rgb, 235);
                }
            }
        }
        lit(vcp, ms.peek(), now, cam, mc);
    }

    /** What the world lights: chunks and ash, then the smoke over them. */
    private static void lit(VertexConsumerProvider vcp, MatrixStack.Entry e, long now, Vec3d cam, MinecraftClient mc) {
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityTranslucent(Dissolve.white()));
        for (Bit b : BITS) {
            if (b.kind != Kind.CHUNK && b.kind != Kind.FLAKE) continue;
            float u = (now - b.born) / 1e9f / b.life;
            Vec3d at = new Vec3d(b.x, b.y, b.z).subtract(cam);
            int l = world(mc, b);
            if (b.kind == Kind.CHUNK) { // a little block, turning, lit from above
                float s = b.size * (u < 0.6f ? 1 : 1 - (u - 0.6f) / 0.4f), c = MathHelper.cos(b.turn) * s, q = MathHelper.sin(b.turn) * s;
                Vec3d x = new Vec3d(c, 0, q), z = new Vec3d(-q, 0, c), y = new Vec3d(0, s, 0);
                side(vc, e, at.add(y), x, z, shade(b.rgb, 1.1f), l);
                side(vc, e, at.add(x), y, z, shade(b.rgb, 0.8f), l);
                side(vc, e, at.subtract(x), y, z, shade(b.rgb, 0.8f), l);
                side(vc, e, at.add(z), y, x, shade(b.rgb, 0.62f), l);
                side(vc, e, at.subtract(z), y, x, shade(b.rgb, 0.62f), l);
                continue;
            }
            // Ash: a ragged scrap turning over and over, its edge still burning when it comes away, curling up as it goes.
            float s = b.size * (u < 0.7f ? 1 : 1 - (u - 0.7f) / 0.3f), sway = MathHelper.sin(b.turn * 0.8f) * 0.05f;
            org.joml.Quaternionf q = new org.joml.Quaternionf().rotationYXZ(b.turn, b.turn * 0.7f + b.row, b.turn * 0.35f);
            Vec3d c = at.add(sway, 0, MathHelper.cos(b.turn * 0.6f + b.row) * 0.05f);
            float heat = MathHelper.clamp(1 - u / 0.45f, 0, 1);
            Vec3d[] p = new Vec3d[6];
            for (int i = 0; i < 6; i++) {
                float r = s * (0.55f + ((b.row >> i * 2) & 3) * 0.2f), a = i * 1.047f;
                org.joml.Vector3f v = q.transform(new org.joml.Vector3f(MathHelper.cos(a) * r, (i % 3 == 0 ? 0.3f : -0.1f) * s, MathHelper.sin(a) * r * 0.75f));
                p[i] = new Vec3d(v.x, v.y, v.z);
            }
            int body = mix(b.rgb, 0xFF7A20, heat * heat * 0.5f);
            for (int i = 0; i < 6; i += 2) put(vc, e, c, c.add(p[i]), c.add(p[i + 1]), c.add(p[(i + 2) % 6]), body, 255, heat > 0.6f ? FULL : l);
            if (heat > 0.05f) for (int i = 0; i < 6; i++) { // the burning edge
                Vec3d a = p[i], d = p[(i + 1) % 6];
                put(vc, e, c.add(a), c.add(d), c.add(d.multiply(1.28)), c.add(a.multiply(1.28)), mix(0xB02A08, 0xFFB648, heat), (int) (255 * Math.min(1, heat * 2)), FULL);
            }
        }
        VertexConsumer sm = vcp.getBuffer(RenderLayer.getEntityTranslucent(SMOKE));
        for (Bit b : BITS) {
            if (b.kind != Kind.PUFF) continue;
            float u = (now - b.born) / 1e9f / b.life;
            Vec3d at = new Vec3d(b.x, b.y, b.z).subtract(cam);
            double d = at.length();
            if (d < 0.6 || d > 96) continue;
            Vec3d n = at.multiply(1 / d), r = n.crossProduct(new Vec3d(0, 1, 0));
            r = r.lengthSquared() < 1e-6 ? new Vec3d(1, 0, 0) : r.normalize();
            Vec3d up = r.crossProduct(n);
            float s = b.size * 1.9f * (0.75f + 0.45f * (1 - (1 - u) * (1 - u))), c = MathHelper.cos(b.turn) * s, q = MathHelper.sin(b.turn) * s;
            Vec3d x = r.multiply(b.flip ? -c : c).add(up.multiply(b.flip ? -q : q)), y = up.multiply(c).subtract(r.multiply(q));
            // Between two frames both are there, one giving way to the other: it rolls, it never ticks over.
            float f = (float) Math.pow(u, 0.85) * 15, k = f - (int) f;
            int l = world(mc, b), near = (int) (255 * MathHelper.clamp((float) (d - 0.6) / 1.2f, 0, 1));
            int rgb = b.rgb == SOOT ? mix(b.rgb, 0xE8743A, Math.max(0, 0.55f - u * 3)) : b.rgb; // (still lit from the fire it came off)
            frame(sm, e, at, x, y, (int) f, b.row, rgb, (int) (near * Math.min(1, 1.3f - k)), l);
            frame(sm, e, at, x, y, Math.min(15, (int) f + 1), b.row, rgb, (int) (near * Math.min(1, 0.3f + k) * k), l);
        }
    }

    private static final int FULL = net.minecraft.client.render.LightmapTextureManager.MAX_LIGHT_COORDINATE;

    private static int world(MinecraftClient mc, Bit b) {
        return net.minecraft.client.render.WorldRenderer.getLightmapCoordinates(mc.world, BlockPos.ofFloored(b.x, b.y + 0.2, b.z));
    }

    private static int mix(int a, int b, float k) {
        int r = (int) MathHelper.lerp(k, a >> 16 & 255, b >> 16 & 255), g = (int) MathHelper.lerp(k, a >> 8 & 255, b >> 8 & 255), l = (int) MathHelper.lerp(k, a & 255, b & 255);
        return r << 16 | g << 8 | l;
    }

    /** One frame of a smoke (see tools/fx/smoke.py): a column a frame, a row a puff. */
    private static void frame(VertexConsumer vc, MatrixStack.Entry e, Vec3d c, Vec3d x, Vec3d y, int f, int row, int rgb, int a, int l) {
        if (a < 4) return;
        float u0 = (f + 0.004f) / 16, u1 = (f + 0.996f) / 16, v0 = (row + 0.004f) / 8, v1 = (row + 0.996f) / 8;
        at(vc, e, c.subtract(x).add(y), u0, v0, rgb, a, l);
        at(vc, e, c.subtract(x).subtract(y), u0, v1, rgb, a, l);
        at(vc, e, c.add(x).subtract(y), u1, v1, rgb, a, l);
        at(vc, e, c.add(x).add(y), u1, v0, rgb, a, l);
    }

    private static void side(VertexConsumer vc, MatrixStack.Entry e, Vec3d c, Vec3d a, Vec3d b, int rgb, int l) {
        put(vc, e, c.add(a).add(b), c.add(a).subtract(b), c.subtract(a).subtract(b), c.subtract(a).add(b), rgb, 255, l);
    }

    private static void put(VertexConsumer vc, MatrixStack.Entry e, Vec3d a, Vec3d b, Vec3d c, Vec3d d, int rgb, int al, int l) {
        for (Vec3d p : new Vec3d[] {a, b, c, d}) at(vc, e, p, 0.5f, 0.5f, rgb, al, l);
    }

    private static void at(VertexConsumer vc, MatrixStack.Entry e, Vec3d p, float u, float v, int rgb, int a, int l) {
        vc.vertex(e, (float) p.x, (float) p.y, (float) p.z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, a).texture(u, v)
            .overlay(net.minecraft.client.render.OverlayTexture.DEFAULT_UV).light(l).normal(e, 0, 1, 0);
    }

    /** The limbs of a shape: from joint, to joint, how thick (half, in blocks). */
    private static final float[][] LIMBS = {{Ragdoll.PELVIS, Ragdoll.NECK, 0.22f}, {Ragdoll.NECK, Ragdoll.HEAD, 0.23f},
        {Ragdoll.RS, Ragdoll.RE, 0.11f}, {Ragdoll.RE, Ragdoll.RH, 0.11f}, {Ragdoll.LS, Ragdoll.LE, 0.11f}, {Ragdoll.LE, Ragdoll.LH, 0.11f},
        {Ragdoll.RHIP, Ragdoll.RK, 0.12f}, {Ragdoll.RK, Ragdoll.RF, 0.12f}, {Ragdoll.LHIP, Ragdoll.LK, 0.12f}, {Ragdoll.LK, Ragdoll.LF, 0.12f}};
    private static final float CUT = 0.24f;

    /**
     * Their shape where they stood, in flat ink, cut across into slices that shear apart (each the other way from the
     * one under it), thin out and are gone: nothing's left standing there.
     */
    private static void cut(VertexConsumer vc, Matrix4f m, Gone g, float s, Vec3d cam) {
        if (g.shape == null || s >= CUT) return;
        Vec3d mid = g.shape[Ragdoll.PELVIS].subtract(cam), n = new Vec3d(mid.x, 0, mid.z);
        if (n.lengthSquared() < 0.5) return; // (your own eyes)
        n = n.normalize();
        Vec3d r = n.crossProduct(new Vec3d(0, 1, 0));
        float u = MathHelper.clamp((s - 0.02f) / (CUT - 0.02f), 0, 1), go = 1 - (1 - u) * (1 - u) * (1 - u), tall = 0.125f;
        double low = Double.MAX_VALUE, high = -Double.MAX_VALUE;
        for (Vec3d p : g.shape) {
            low = Math.min(low, p.y - 0.12);
            high = Math.max(high, p.y + 0.24);
        }
        double lead = r.dotProduct(g.way) * 0.5;
        int i = 0;
        for (double y = low; y < high; y += tall, i++) {
            double c = y + tall / 2, off = ((i & 1) == 0 ? 1 : -1) * (0.25 + 0.5 * ((i * 37 % 10) / 10.0)) * go + lead * go;
            float half = tall * 0.52f * (1 - u * u);
            for (float[] l : LIMBS) {
                Vec3d a = g.shape[(int) l[0]], b = g.shape[(int) l[1]];
                double from = Double.MAX_VALUE, to = -Double.MAX_VALUE;
                for (int k = 0; k <= 8; k++) {
                    Vec3d p = a.lerp(b, k / 8.0);
                    if (Math.abs(p.y - c) > l[2] + tall / 2) continue;
                    double x = p.subtract(cam).dotProduct(r);
                    from = Math.min(from, x - l[2]);
                    to = Math.max(to, x + l[2]);
                }
                if (from > to) continue;
                double depth = mid.dotProduct(n), long_ = 0.55 * go;
                Vec3d o = n.multiply(depth).add(0, c - cam.y, 0), slant = r.multiply(half * 1.2 + long_ * 0.5);
                quad(vc, m, o.add(r.multiply(from + off - long_ * 0.5)).add(0, half, 0).add(slant), o.add(r.multiply(to + off + long_ * 0.5)).add(0, half, 0).add(slant),
                    o.add(r.multiply(to + off + long_ * 0.5)).add(0, -half, 0).subtract(slant), o.add(r.multiply(from + off - long_ * 0.5)).add(0, -half, 0).subtract(slant), INK, 255);
                if (u > 0.05f && i % 3 == 0) { // the cut itself, white
                    Vec3d top = o.add(0, half, 0).subtract(n.multiply(0.01));
                    quad(vc, m, top.add(r.multiply(from + off - 0.3 * go)), top.add(r.multiply((from + to) / 2 + off)).add(0, 0.018, 0), top.add(r.multiply(to + off + 0.3 * go)), top.add(r.multiply((from + to) / 2 + off)).add(0, -0.018, 0), 0xFFFFFF, 255);
                }
            }
        }
    }

    private static int shade(int rgb, float k) {
        int r = Math.min(255, (int) ((rgb >> 16 & 255) * k)), g = Math.min(255, (int) ((rgb >> 8 & 255) * k)), b = Math.min(255, (int) ((rgb & 255) * k));
        return r << 16 | g << 8 | b;
    }

    /** A point at each end, widest a little behind the front. */
    private static void kite(VertexConsumer vc, Matrix4f m, Vec3d head, Vec3d mid, Vec3d tail, Vec3d half, int rgb, int a) {
        quad(vc, m, head, mid.add(half), tail, mid.subtract(half), rgb, a);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Vec3d a, Vec3d b, Vec3d c, Vec3d d, int rgb, int al) {
        for (Vec3d p : new Vec3d[] {a, b, c, d}) vc.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, al);
    }
}
