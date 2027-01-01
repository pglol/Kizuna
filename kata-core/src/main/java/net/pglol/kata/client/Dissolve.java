package net.pglol.kata.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Bodies coming together and coming apart. Somebody who's just come (joined, respawned, a teleport) forms where they stand, out of their own
 * body (see Forming); only the server knows who has (KataNet.ARRIVED): whoever was here before you were is simply there. A body that's lain its
 * time goes the same way, backwards. Where somebody teleported from there's no body left to draw, so a copy of it made of every pixel of its
 * skin is what goes: each peels away, flares, cools to ash and drifts off on a swirling draught.
 */
public final class Dissolve {
    private Dissolve() {}

    /** One body's worth of pixels: their home on the body, colour, and their flight. */
    private static final class Cloud {
        final int n;
        final float[] hx, hy, hz;      // where each sits on the body
        final float[] fx, fy, fz;      // where it is out in the air (start for arrivals, end for departures)
        final float[] when;            // 0..1: its moment in the wave
        final int[] rgb;
        final float[] sz;              // its edge (the face's pixels are what size they are on the model)
        final float[] seed;
        final boolean arriving;
        final long born = Clock.now();
        final float length;
        final int entity;              // hidden while this plays (-1 none)
        final float px;
        LivingEntity anchor;           // an arrival follows its body as it moves (the pixels settle onto it)
        Vec3d from = Vec3d.ZERO;
        /** The middle of it, across the ground (what it's wound round). */
        double midX, midZ;

        Cloud(int n, boolean arriving, float length, int entity, float px) {
            this.n = n;
            hx = new float[n]; hy = new float[n]; hz = new float[n];
            fx = new float[n]; fy = new float[n]; fz = new float[n];
            when = new float[n];
            rgb = new int[n];
            sz = new float[n];
            seed = new float[n];
            this.arriving = arriving;
            this.length = length;
            this.entity = entity;
            this.px = px;
        }

        float age() {
            return (Clock.now() - born) / 1e9f;
        }

        /** Knocked off their feet while still arriving: it's them that falls, not a figure of ash stood up in the air. */
        boolean struck() {
            return arriving && anchor instanceof net.pglol.kata.Dummy d && d.down() > 0;
        }

        /** When every pixel is home (an arrival: the body shows from then). */
        float whole() {
            return length * 0.75f * (1.0f + 0.42f) + 0.02f;
        }
    }

    private static final List<Cloud> CLOUDS = new ArrayList<>();
    private static final Map<Identifier, int[]> SKINS = new HashMap<>();
    private static final Map<Identifier, Integer> SKIN_W = new HashMap<>();
    private static final Random R = new Random();

    /** Who's forming (or going, for good): since when, and how long it takes. */
    private record Coming(long since, float length, boolean leaving) {
        float through() {
            return (Clock.now() - since) / 1e9f / length;
        }
    }

    private static final Map<Integer, Coming> COMING = new HashMap<>();
    /** Told of before they were here themselves. */
    private static final Map<Integer, Long> TOLD = new HashMap<>();
    private static final float COME = 1.35f;

    /** KataNet.ARRIVED: this one's only just come. */
    static void arrived(int id) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.player.getId() == id || Clock.cut()) return;
        if (TOLD.size() > 64) TOLD.clear();
        TOLD.put(id, Clock.now());
    }

    /** What they're drawn through: pieces, while they're forming; or as they are. */
    public static VertexConsumerProvider through(LivingEntity e, MatrixStack ms, VertexConsumerProvider vcp) {
        Long told = TOLD.remove(e.getId());
        if (told != null && Clock.now() - told < 3_000_000_000L && e.isAlive()) COMING.put(e.getId(), new Coming(Clock.now(), COME, false));
        Coming c = COMING.get(e.getId());
        if (c == null) return vcp;
        float k = c.through();
        if (k >= 1 && !c.leaving) {
            COMING.remove(e.getId());
            return vcp;
        }
        return new Forming(vcp, ms, MathHelper.clamp(k, 0, 1), c.leaving);
    }

    /** Not to be seen at all yet: you, till your own skin's here to form out of. */
    public static boolean unseen(LivingEntity e) {
        MinecraftClient mc = MinecraftClient.getInstance();
        return e == mc.player && self != mc.player && !Clock.cut();
    }

    /** Not all there (no name, no aura, nothing to lock on to). */
    public static boolean hiding(LivingEntity e) {
        return unseen(e) || hiding(e.getId());
    }

    public static boolean hiding(int id) {
        Coming c = COMING.get(id);
        return c != null && (c.leaving || c.through() < 0.8f);
    }

    /** A body that's lain its time goes: true once there's nothing left of it. */
    static boolean gone(LivingEntity e, float seconds) {
        Coming c = COMING.get(e.getId());
        if (c == null || !c.leaving) {
            COMING.put(e.getId(), c = new Coming(Clock.now(), seconds, true));
        }
        if (c.through() < 1) return false;
        COMING.remove(e.getId());
        return true;
    }

    /** The body goes: its pixels peel away from the feet up and drift off as ash. */
    public static void depart(LivingEntity e, float td, float seconds) {
        depart(e, td, seconds, Vec3d.ZERO);
    }

    /** ...from where it was (`shift` from where it's drawn now: a teleport's old spot). */
    public static void depart(LivingEntity e, float td, float seconds, Vec3d shift) {
        Cloud c = build(e, td, false, seconds, -1, shift);
        if (c != null) add(c);
    }

    /** They form, there. */
    public static void arrive(LivingEntity e, float seconds) {
        COMING.put(e.getId(), new Coming(Clock.now(), seconds, false));
    }

    private static void add(Cloud c) {
        for (int i = 0; i < c.n; i++) {
            c.midX += c.hx[i] / (double) c.n;
            c.midZ += c.hz[i] / (double) c.n;
        }
        if (CLOUDS.size() > 24) CLOUDS.remove(0); // (a crowd all going at once: the oldest give way)
        CLOUDS.add(c);
    }

    // ---- building a body out of its skin ----

    private static Cloud build(LivingEntity e, float td, boolean arriving, float seconds, int hide, Vec3d shift) {
        List<Hitbox.Box> boxes = Hitbox.of(e, td);
        if (boxes.size() < 2) return null;
        Identifier skinId = e instanceof AbstractClientPlayerEntity p ? p.getSkinTextures().texture() : DummyRenderer.skin((net.pglol.kata.Dummy) e);
        int[] skin = skin(skinId);
        int sw = SKIN_W.getOrDefault(skinId, 64);
        boolean slim = e instanceof net.pglol.kata.Dummy || e instanceof AbstractClientPlayerEntity cp && cp.getSkinTextures().model() == net.minecraft.client.util.SkinTextures.Model.SLIM;
        // The body's left (texture u runs from its right to its left on the front), and its front.
        Hitbox.Box torso = boxes.size() > 1 ? boxes.get(1) : boxes.get(0);
        Vec3d left = torso.ax(), front = torso.az();
        Hitbox.Box head = boxes.get(0);
        if (head.az().dotProduct(front) < 0) front = front.multiply(-1);
        Ragdoll rd = Ragdoll.of(e);
        boolean limp = rd != null && !rd.resting();
        List<float[]> pts = new ArrayList<>();
        // Both layers of the skin: the body, then its outer layer (hat, jacket, sleeves, trousers) standing off it.
        for (int layer = 0; layer < 2; layer++)
        for (int bi = 0; bi < boxes.size(); bi++) {
            Hitbox.Box b = boxes.get(bi);
            int u0, v0, w, h, d, vFrom = 0, vTo;
            if (bi == 0) { u0 = layer == 0 ? 0 : 32; v0 = 0; w = 8; h = 8; d = 8; }
            else if (bi == 1) { u0 = 16; v0 = layer == 0 ? 16 : 32; w = 8; h = 12; d = 4; }
            else {
                int limb = (bi - 2) / 2; // 0 right arm, 1 left arm, 2 right leg, 3 left leg
                boolean lower = (bi - 2) % 2 == 1;
                boolean arm = limb < 2;
                w = arm && slim ? 3 : 4; h = 12; d = 4;
                int[][] at = {{40, 16}, {32, 48}, {0, 16}, {16, 48}};
                if (limb > 3) continue;
                int[][] over = {{40, 32}, {48, 48}, {0, 32}, {0, 48}};
                u0 = (layer == 0 ? at : over)[limb][0]; v0 = (layer == 0 ? at : over)[limb][1];
                vFrom = lower ? 6 : 0;
            }
            vTo = bi < 2 ? h : (vFrom == 0 ? 6 : 12);
            boolean limb = bi >= 2;
            // The box's axes as the texture sees them: across towards the body's left, down the face, out of it.
            Vec3d across = b.ax().dotProduct(left) >= 0 ? b.ax() : b.ax().multiply(-1);
            Vec3d down = limb ? b.ay() : b.ay().multiply(-1);
            Vec3d out = b.az().dotProduct(front) >= 0 ? b.az() : b.az().multiply(-1);
            double pad = (limp ? 1.5 * Hitbox.PX : 0) - (layer == 0 ? 0 : (bi == 0 ? 0.5 : 0.25) * Hitbox.PX);
            double ha = b.hx() - pad, hd = b.hz() - pad, hh = b.hy() - pad;
            double rows = vTo - vFrom;
            for (int face = 0; face < 6; face++) {
                // face: 0 front, 1 back, 2 right side, 3 left side, 4 top, 5 bottom
                int fu, fv, fw, fh;
                switch (face) {
                    case 0 -> { fu = u0 + d; fv = v0 + d; fw = w; fh = h; }
                    case 1 -> { fu = u0 + 2 * d + w; fv = v0 + d; fw = w; fh = h; }
                    case 2 -> { fu = u0; fv = v0 + d; fw = d; fh = h; }
                    case 3 -> { fu = u0 + d + w; fv = v0 + d; fw = d; fh = h; }
                    case 4 -> { fu = u0 + d; fv = v0; fw = w; fh = d; }
                    default -> { fu = u0 + d + w; fv = v0; fw = w; fh = d; }
                }
                boolean cap = face >= 4;
                // The size of this face's pixels on the body (so they meet edge to edge, no gaps, no overlap).
                double eu = face == 2 || face == 3 ? hd : ha, ev = cap ? hd : hh;
                float pxs = (float) Math.max(2 * eu / fw, 2 * ev / (cap ? fh : rows));
                if (cap && limb && ((face == 4 && vFrom != 0) || (face == 5 && vTo != 12))) continue; // inner ends of a split limb
                for (int i = 0; i < fw; i++) {
                    for (int j = 0; j < fh; j++) {
                        if (!cap && (j < vFrom || j >= vTo)) continue;
                        int col = texel(skin, sw, fu + i, fv + j);
                        if ((col >>> 24) < 40) continue;
                        double s = (i + 0.5) / fw * 2 - 1;      // -1..1 across the face
                        double t = cap ? (j + 0.5) / fh * 2 - 1 : ((j - vFrom + 0.5) / rows * 2 - 1);
                        Vec3d p;
                        switch (face) {
                            case 0 -> p = b.c().add(across.multiply(s * ha)).add(down.multiply(t * hh)).add(out.multiply(hd));
                            case 1 -> p = b.c().add(across.multiply(-s * ha)).add(down.multiply(t * hh)).add(out.multiply(-hd));
                            // (the side strips wrap round from the front: each one's edge nearest the front strip is the front)
                            case 2 -> p = b.c().add(out.multiply(s * hd)).add(down.multiply(t * hh)).add(across.multiply(-ha));
                            case 3 -> p = b.c().add(out.multiply(-s * hd)).add(down.multiply(t * hh)).add(across.multiply(ha));
                            case 4 -> p = b.c().add(across.multiply(s * ha)).add(out.multiply(t * hd)).add(down.multiply(-hh));
                            default -> p = b.c().add(across.multiply(s * ha)).add(out.multiply(t * hd)).add(down.multiply(hh));
                        }
                        // Set into the surface by half its own size: its outer face is the skin, exactly where the
                        // body's is (not half a pixel proud of it, which fattens the whole figure).
                        Vec3d n = switch (face) { case 0 -> out; case 1 -> out.multiply(-1); case 2 -> across.multiply(-1); case 3 -> across; case 4 -> down.multiply(-1); default -> down; };
                        p = p.subtract(n.multiply(pxs * 0.5)).add(shift);
                        pts.add(new float[] {(float) p.x, (float) p.y, (float) p.z, Float.intBitsToFloat(col), pxs});
                    }
                }
            }
        }
        if (pts.isEmpty()) return null;
        float lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE;
        double cx = 0, cz = 0;
        for (float[] q : pts) {
            lo = Math.min(lo, q[1]);
            hi = Math.max(hi, q[1]);
            cx += q[0];
            cz += q[2];
        }
        cx /= pts.size();
        cz /= pts.size();
        Cloud c = new Cloud(pts.size(), arriving, seconds, hide, (float) Hitbox.PX * 1.05f);
        c.anchor = arriving ? e : null;
        c.from = e.getLerpedPos(td);
        for (int i = 0; i < c.n; i++) {
            float[] q = pts.get(i);
            c.hx[i] = q[0];
            c.hy[i] = q[1];
            c.hz[i] = q[2];
            c.rgb[i] = Float.floatToRawIntBits(q[3]);
            c.sz[i] = q[4];
            c.seed[i] = R.nextFloat();
            float hgt = (q[1] - lo) / Math.max(0.01f, hi - lo);
            // Departing: the wave climbs from the feet; arriving: it settles from the head down. A little scatter in it.
            c.when[i] = MathHelper.clamp((arriving ? 1 - hgt : hgt) * 0.72f + R.nextFloat() * 0.18f, 0, 1);
            // Out in the air: up and away, swirled round the body, the higher ones further.
            double ang = Math.atan2(q[2] - cz, q[0] - cx) + (R.nextDouble() - 0.5) * 1.2;
            double rad = 0.6 + R.nextDouble() * 1.4;
            c.fx[i] = (float) (q[0] + Math.cos(ang) * rad);
            c.fz[i] = (float) (q[2] + Math.sin(ang) * rad);
            c.fy[i] = q[1] + 1.2f + R.nextFloat() * 2.2f;
        }
        return c;
    }

    private static int texel(int[] skin, int sw, int u, int v) {
        if (skin == null) return 0xFF7A7A7A;
        int k = Math.max(1, sw / 64);
        int x = u * k, y = v * k;
        if (x < 0 || y < 0 || x >= sw || y >= sw) return 0;
        return skin[y * sw + x];
    }

    /** The skin's pixels (ARGB), read once from the texture the body is drawn with. */
    private static int[] skin(Identifier id) {
        if (SKINS.containsKey(id)) return SKINS.get(id);
        int[] px = null;
        try {
            AbstractTexture tex = MinecraftClient.getInstance().getTextureManager().getTexture(id);
            RenderSystem.bindTexture(tex.getGlId());
            int w = org.lwjgl.opengl.GL11.glGetTexLevelParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL11.GL_TEXTURE_WIDTH);
            int h = org.lwjgl.opengl.GL11.glGetTexLevelParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL11.GL_TEXTURE_HEIGHT);
            if (w >= 64 && h >= 64 && w == h) {
                try (NativeImage img = new NativeImage(w, h, false)) {
                    img.loadFromTextureImage(0, false);
                    px = new int[w * h];
                    for (int y = 0; y < h; y++)
                        for (int x = 0; x < w; x++) {
                            int abgr = img.getColor(x, y);
                            int a = abgr >>> 24, b = (abgr >> 16) & 0xFF, g = (abgr >> 8) & 0xFF, r = abgr & 0xFF;
                            px[y * w + x] = a << 24 | r << 16 | g << 8 | b;
                        }
                    SKIN_W.put(id, w);
                }
            }
        } catch (Throwable ignored) {
            px = null;
        }
        if (SKINS.size() > 64) SKINS.clear();
        if (px != null) SKINS.put(id, px); // (not there yet: asked again next time, not remembered as missing)
        return px;
    }

    // ---- drawing it ----

    static void render(MatrixStack ms, VertexConsumerProvider vcp, Vec3d cam) {
        if (CLOUDS.isEmpty()) return;
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityTranslucent(white()));
        MatrixStack.Entry m = ms.peek();
        float time = Clock.now() / 1e9f;
        for (Iterator<Cloud> it = CLOUDS.iterator(); it.hasNext(); ) {
            Cloud c = it.next();
            float age = c.age();
            if (c.arriving ? age > c.whole() || c.struck() || c.anchor == null || c.anchor.isRemoved() : age > c.length + 0.9f) {
                it.remove();
                continue;
            }
            Vec3d d = c.anchor != null ? c.anchor.getLerpedPos(MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(false)).subtract(c.from) : Vec3d.ZERO;
            float wave = MathHelper.clamp(age / (c.length * 0.75f), 0, 1.2f);
            int lit = light(c, d);
            for (int i = 0; i < c.n; i++) {
                // How far this pixel is through its own flight (0 on the body, 1 gone into the air).
                float local = (wave - c.when[i]) / 0.42f;
                float k = c.arriving ? 1 - MathHelper.clamp(local, 0, 1) : MathHelper.clamp(local, 0, 1);
                float e = k * k * (3 - 2 * k);
                float sd = c.seed[i];
                // The draft: up and round, a little curl so no two take the same way.
                float swirl = (float) Math.sin(time * 2.1f + sd * 40) * 0.18f * e;
                double x = MathHelper.lerp(e, c.hx[i] + d.x, c.fx[i]) + swirl;
                double y = MathHelper.lerp(e * e, c.hy[i] + d.y, c.fy[i]) + Math.sin(time * 3 + sd * 17) * 0.04 * e;
                double z = MathHelper.lerp(e, c.hz[i] + d.z, c.fz[i]) + (float) Math.cos(time * 1.7f + sd * 31) * 0.18f * e;
                // All of it wound round the body one way as it goes, in a few arms: a whirl with a shape, not a cloud of specks.
                double mx = c.midX + d.x * (1 - e), mz = c.midZ + d.z * (1 - e), ox = x - mx, oz = z - mz, arm = Math.atan2(c.hz[i] - c.midZ, c.hx[i] - c.midX) * 1.5;
                double turn = e * (2.4 + 0.5 * Math.sin(arm * 2)), tc = Math.cos(turn), ts = Math.sin(turn), pull = 1 + 0.35 * e * Math.sin(arm * 2 + (c.hy[i] - c.from.y) * 3);
                x = mx + (ox * tc - oz * ts) * pull;
                z = mz + (ox * ts + oz * tc) * pull;
                // Colour: the skin, then an ember flare as it comes away, cooling to ash, and fading out.
                int skin = c.rgb[i];
                // (in flat steps, as it's painted: its own colour on the body, white hot, orange, a dull red, and then it's ash)
                boolean hot = e >= 0.02f && e < 0.26f;
                int tone = e < 0.02f ? skin : e < 0.07f ? 0xFFF4D2 : e < 0.17f ? 0xFF8A2A : e < 0.26f ? 0xB5341C : sd < 0.55f ? 0x25232C : sd < 0.85f ? 0x4A4650 : 0xC9C2BC;
                float r = (tone >> 16 & 255) / 255f, g = (tone >> 8 & 255) / 255f, b = (tone & 255) / 255f;
                if (e >= 0.99f) continue;
                // Exactly its pixel on the body (a hair over, so the seams close); flakes of ash, shrinking, off it.
                float size = c.sz[i] * (1 - e * e * e) * MathHelper.lerp(Math.min(1, e * 5), 1, 0.7f + 0.75f * sd * sd); // (gone by shrinking away, never by fading)
                // (burning, it gives its own light; ash and skin take the world's)
                int l = hot ? net.minecraft.client.render.LightmapTextureManager.MAX_LIGHT_COORDINATE : lit;
                cube(vc, m, (float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z), size * 0.5f, r, g, b, 1, l);
            }
        }
    }

    /** The world's light where the body is (sky and torches, as the lightmap and shaders light an entity). */
    private static int light(Cloud c, Vec3d d) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || c.n == 0) return net.minecraft.client.render.LightmapTextureManager.MAX_LIGHT_COORDINATE;
        return net.minecraft.client.render.WorldRenderer.getLightmapCoordinates(mc.world,
            net.minecraft.util.math.BlockPos.ofFloored(c.hx[0] + d.x, c.hy[0] + d.y + 0.3, c.hz[0] + d.z));
    }

    /** A plain white texture: the pixels are drawn as an entity is (lit, shaded, shadered), coloured per vertex. */
    private static Identifier white;

    static Identifier white() {
        if (white == null) {
            NativeImage img = new NativeImage(1, 1, false);
            img.setColor(0, 0, 0xFFFFFFFF);
            white = Identifier.of("kata_core", "dissolve_white");
            MinecraftClient.getInstance().getTextureManager().registerTexture(white, new net.minecraft.client.texture.NativeImageBackedTexture(img));
        }
        return white;
    }

    /** A tiny cube, drawn as entity faces (normals out, so it's lit and shaded the way the body is). */
    private static void cube(VertexConsumer vc, MatrixStack.Entry m, float x, float y, float z, float h, float r, float g, float b, float a, int light) {
        int c = ((int) (MathHelper.clamp(a, 0, 1) * 255) << 24) | ((int) (MathHelper.clamp(r, 0, 1) * 255) << 16)
            | ((int) (MathHelper.clamp(g, 0, 1) * 255) << 8) | (int) (MathHelper.clamp(b, 0, 1) * 255);
        float x0 = x - h, x1 = x + h, y0 = y - h, y1 = y + h, z0 = z - h, z1 = z + h;
        face(vc, m, c, light, 0, 1, 0, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        face(vc, m, c, light, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        face(vc, m, c, light, 0, 0, -1, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        face(vc, m, c, light, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        face(vc, m, c, light, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        face(vc, m, c, light, 1, 0, 0, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
    }

    private static void face(VertexConsumer vc, MatrixStack.Entry m, int c, int light, float nx, float ny, float nz,
                             float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
        int ov = net.minecraft.client.render.OverlayTexture.DEFAULT_UV;
        vc.vertex(m, ax, ay, az).color(c).texture(0.5f, 0.5f).overlay(ov).light(light).normal(m, nx, ny, nz);
        vc.vertex(m, bx, by, bz).color(c).texture(0.5f, 0.5f).overlay(ov).light(light).normal(m, nx, ny, nz);
        vc.vertex(m, cx, cy, cz).color(c).texture(0.5f, 0.5f).overlay(ov).light(light).normal(m, nx, ny, nz);
        vc.vertex(m, dx, dy, dz).color(c).texture(0.5f, 0.5f).overlay(ov).light(light).normal(m, nx, ny, nz);
    }

    // ---- who's arriving, who's leaving ----

    private static final Map<Integer, Vec3d> LAST_AT = new HashMap<>();
    private static net.minecraft.entity.player.PlayerEntity self;
    private static int skinWait;
    private static long selfUntil;
    private static Vec3d selfAt;
    private static net.minecraft.client.option.Perspective viewBefore;

    /** Coming together after joining or respawning: held where you stand (see tick). */
    public static boolean selfForming() {
        return selfUntil != 0 && Clock.now() < selfUntil;
    }

    static void forget() {
        CLOUDS.clear();
        LAST_AT.clear();
        COMING.clear();
        TOLD.clear();
    }

    /** Every tick: a body appearing close by (joined, respawned, a fighter set down) comes together out of ash;
     *  a teleport goes to ash where it was and comes together where it's come to. */
    static void tick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null) {
            LAST_AT.clear();
            CLOUDS.clear();
            COMING.clear();
            self = null;
            return;
        }
        if (Clock.replaying()) selfUntil = 0; // (the one watching has no body)
        else if (self != mc.player) { // joined, or back from a death (a new body)
            // (Its skin first: the ash is made of it. A moment at most; then whatever's there.)
            // (The skin's fetch finished, its texture uploaded and readable: not Steve standing in for it.)
            var fetch = mc.getSkinProvider().fetchSkinTextures(mc.player.getGameProfile());
            boolean skinIn = fetch.isDone() && !fetch.isCompletedExceptionally()
                && mc.player.getSkinTextures().texture().equals(fetch.getNow(null).texture()) && skin(fetch.getNow(null).texture()) != null;
            if (skinIn || ++skinWait > 30) {
                self = mc.player;
                skinWait = 0;
                arrive(mc.player, 1.5f);
                // You see yourself come together: the camera round in front for it, and you stay where you are
                // till you're whole (no walking off ahead of your own ash).
                selfUntil = Clock.now() + 1_500_000_000L;
                selfAt = mc.player.getPos();
                if (mc.options.getPerspective() == net.minecraft.client.option.Perspective.FIRST_PERSON) {
                    viewBefore = net.minecraft.client.option.Perspective.FIRST_PERSON;
                    mc.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_FRONT);
                }
            }
        }
        if (selfUntil != 0) {
            if (Clock.now() < selfUntil && selfAt != null) {
                mc.player.setPosition(selfAt.x, mc.player.getY(), selfAt.z);
                mc.player.prevX = mc.player.lastRenderX = selfAt.x;
                mc.player.prevZ = mc.player.lastRenderZ = selfAt.z;
                mc.player.setVelocity(0, Math.min(0, mc.player.getVelocity().y), 0);
            } else {
                selfUntil = 0;
                if (viewBefore != null && mc.options.getPerspective() == net.minecraft.client.option.Perspective.THIRD_PERSON_FRONT)
                    mc.options.setPerspective(viewBefore);
                viewBefore = null;
            }
        }
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        for (Entity en : mc.world.getEntities()) {
            if (!(en instanceof AbstractClientPlayerEntity || en instanceof net.pglol.kata.Dummy) || Corpses.is(en.getId())) continue;
            if (en instanceof net.pglol.kata.Dummy qd && qd.quiet()) continue; // (someone passing through town just walks in)
            LivingEntity p = (LivingEntity) en;
            seen.add(p.getId());
            if (!p.isAlive()) { // (they've a body lying there: getting up elsewhere isn't leaving from here)
                LAST_AT.remove(p.getId());
                continue;
            }
            Vec3d at = p.getPos(), was = LAST_AT.put(p.getId(), at);
            if (!p.isAlive() || p.isSpectator() || p == mc.player && was == null) continue;
            if (was == null) continue;
            if (was.squaredDistanceTo(at) > 8 * 8 && !p.hasVehicle() && !Clock.cut()) {
                depart(p, 1, 1.2f, was.subtract(at));
                arrive(p, 1.1f);
            }
        }
        LAST_AT.keySet().retainAll(seen);
        // Smoke: every flake that's burning trails it, from where it is now in its flight; the thick of it low
        // where the body's coming apart, thinning as it rises.
        float time = Clock.now() / 1e9f;
        // A few embers let go of, off whoever's forming.
        for (var en : COMING.entrySet()) {
            Coming c = en.getValue();
            if (!(mc.world.getEntityById(en.getKey()) instanceof LivingEntity e) || c.through() > 0.85f || Clock.cut()) continue;
            for (int i = 0; i < 3; i++) {
                double a = R.nextDouble() * Math.PI * 2, far = 0.35 + R.nextDouble() * 0.45, y = c.leaving ? 0.2 + R.nextDouble() * 0.8 : Math.min(1.8, c.through() * 2.2) * (0.3 + 0.7 * R.nextDouble());
                mc.world.addParticle(R.nextInt(3) == 0 ? net.pglol.kata.KataFx.FLAKE : net.pglol.kata.KataFx.EMBER, e.getX() + Math.cos(a) * far, e.getY() + y, e.getZ() + Math.sin(a) * far, -Math.sin(a) * 0.05, 0.04 + R.nextDouble() * 0.05, Math.cos(a) * 0.05);
            }
        }
        for (Cloud c : CLOUDS) {
            float wave = MathHelper.clamp(c.age() / (c.length * 0.75f), 0, 1.2f);
            Vec3d d = c.anchor != null ? c.anchor.getPos().subtract(c.from) : Vec3d.ZERO;
            for (int tries = 0; tries < 60; tries++) {
                int i = R.nextInt(c.n);
                float local = (wave - c.when[i]) / 0.42f;
                if (local < 0.02f || local > 0.75f) continue;
                float k = c.arriving ? 1 - local : local, e = k * k * (3 - 2 * k), sd = c.seed[i];
                double x = MathHelper.lerp(e, c.hx[i] + d.x, c.fx[i]) + Math.sin(time * 2.1f + sd * 40) * 0.18f * e;
                double y = MathHelper.lerp(e * e, c.hy[i] + d.y, c.fy[i]);
                double z = MathHelper.lerp(e, c.hz[i] + d.z, c.fz[i]) + Math.cos(time * 1.7f + sd * 31) * 0.18f * e;
                int roll = R.nextInt(10);
                // Dark smoke rolling off it in a few big billows, flakes of ash in their dozens, and embers let go of.
                double sx = (R.nextDouble() - 0.5) * 0.02, sz = (R.nextDouble() - 0.5) * 0.02;
                if (roll == 0 && tries < 12) mc.world.addParticle(net.pglol.kata.KataFx.SOOT, x, y, z, sx, 0.015 + R.nextDouble() * 0.02, sz);
                else if (roll < 3) mc.world.addParticle(net.pglol.kata.KataFx.FLAKE, x, y, z, sx, 0.03 + R.nextDouble() * 0.04, sz);
                else if (roll == 3) mc.world.addParticle(net.pglol.kata.KataFx.EMBER, x, y, z, sx * 2, 0.05 + R.nextDouble() * 0.06, sz * 2);
            }
        }
    }
}
