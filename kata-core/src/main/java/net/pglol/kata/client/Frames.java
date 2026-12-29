package net.pglol.kata.client;

import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Impact frames as they're cut into a fight scene: for a few drawn beats (a twentieth of a second each) the picture
 * itself is redrawn, in ink, in negative, torn by speed lines, or in two colours, with the lines closing on where the
 * blow landed. Three of them (manga, star, void) draw the two fighters themselves: white paper and pencil, a cross of
 * light with the shade scribbled in, black scratched out round a white line. In every one the blow is seen coming: the
 * fist or the foot, big, on the way it really took, its streaks behind it, and every line on the page running its way. A body going
 * into the ground or a wall has its own (`crash`): the face of it cracked where they hit, spikes of it thrown up, them a black shape in the middle. Only for the two in it, and only for heavies (see ImpactFrames.hit).
 */
final class Frames {
    private Frames() {}

    static final int NONE = 0, INK = 1, NEGATIVE = 2, LINES = 3, DUO = 4, MANGA = 5, STAR = 6, VOID = 7;
    static final String[] LOOKS = {"none", "ink", "negative", "lines", "duo", "manga", "star", "void"};
    static int look = NEGATIVE;

    private static final int BEAT = 50;
    private static ShaderProgram program;
    private static Framebuffer copy;
    private static long at = -10_000;
    private static int beats, hot;
    private static Vec3d where;

    static void init() {
        CoreShaderRegistrationCallback.EVENT.register(ctx -> ctx.register(Identifier.of("kata_core", "impact"), VertexFormats.POSITION_TEXTURE, p -> program = p));
    }

    static void hit(Vec3d pos, float strength, boolean mine) {
        long now = Util.getMeasuringTimeMs();
        if (now - at < 350) return; // (one at a time: never a flicker)
        at = now;
        where = pos;
        beats = look == MANGA ? 5 : strength >= 0.9f ? 4 : 3;
        hot = mine ? 0xFF7A2E : 0x5AA9FF;
        path(pos, mine);
        hint = null;
        if (head == 3) {
            crashed = now;
            beats = 5;
            force = MathHelper.clamp(strength, 0.7f, 1.4f);
        }
    }

    /** A body's gone into the ground or a wall, going this way: what's hit is found from there. (Not again for every bounce.) */
    static void crash(Vec3d body, Vec3d going, float strength, boolean mine) {
        long now = Util.getMeasuringTimeMs();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (now - crashed < 1800 || KataCam.wallHit != null && Math.abs(going.y) > 0.7 || mc.world == null || going.lengthSquared() < 1e-6) return;
        if (now - at < 170) { // (the blow that sent them has its beat first, then this is the next picture)
            hold(body, going, strength, mine, now);
            return;
        }
        // (nowhere on the screen, and not your own eyes that went into it: nothing to draw)
        Vec3d r = body.subtract(mc.gameRenderer.getCamera().getPos());
        if (!mc.options.getPerspective().isFirstPerson() && turned.transformPosition(new org.joml.Vector3f((float) r.x, (float) r.y, (float) r.z)).z > -0.6f) {
            hold(body, going, strength, mine, now); // (the view may still be on its way round to it)
            return;
        }
        next = null;
        at = -10_000;
        from(going);
        ImpactFrames.crash(body, strength, mine ? ImpactFrames.ATTACKER : ImpactFrames.VICTIM);
    }

    private static void hold(Vec3d body, Vec3d going, float strength, boolean mine, long now) {
        if (next != null) return;
        asked = now;
        next = () -> crash(body, going, strength, mine);
    }

    /** The face they went into, from the middle of them and on the way they were going. */
    private static void face(MinecraftClient mc, Vec3d body, Vec3d going) {
        var hit = mc.world.raycast(new net.minecraft.world.RaycastContext(body.subtract(going.multiply(0.4)), body.add(going.multiply(2)),
            net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.NONE, mc.player));
        boolean found = hit.getType() != net.minecraft.util.hit.HitResult.Type.MISS;
        into = found ? hit.getPos() : body.add(going.multiply(0.3));
        out = found ? Vec3d.of(hit.getSide().getVector()) : going.multiply(-1);
    }

    // ---- the blow itself: where it came from, so it can be seen coming

    private record Step(Vec3d at, long time) { }

    private static final java.util.Map<Integer, java.util.ArrayDeque<Step>> STRIKES = new java.util.HashMap<>();
    private static final java.util.Map<Integer, Boolean> LEGS = new java.util.HashMap<>();
    private static final int POINTS = 8;
    private static final Vec3d[] way = new Vec3d[POINTS];
    private static Vec3d along = new Vec3d(0, 0, 1), hint;
    /** 0 nothing to draw at the head of it, 1 a fist, 2 a foot, 3 a whole body (gone into what faces `out`, at `into`). */
    private static int head;
    private static Vec3d into = Vec3d.ZERO, out = new Vec3d(0, 1, 0);
    private static float force;
    private static long crashed = -10_000;
    /** One waiting to be drawn, and since when. */
    static Runnable next;
    private static long asked;

    /** Every frame of a strike going out: where its fist or foot is. */
    static void strike(int id, Vec3d tip, boolean leg) {
        var q = STRIKES.computeIfAbsent(id, k -> new java.util.ArrayDeque<>());
        long now = Util.getMeasuringTimeMs();
        if (!q.isEmpty() && now - q.peekLast().time > 120) q.clear(); // (another strike)
        q.addLast(new Step(tip, now));
        while (q.size() > 60 || now - q.peekFirst().time > 260) q.removeFirst();
        LEGS.put(id, leg);
        if (STRIKES.size() > 64) {
            STRIKES.clear();
            LEGS.clear();
        }
    }

    /** The next one isn't a limb but a body going this way. */
    static void from(Vec3d dir) {
        hint = dir.normalize();
    }

    /** The way it came: the last of the path the limb took, carried on back the way it was going till it's long enough to see. */
    private static void path(Vec3d pos, boolean mine) {
        long now = Util.getMeasuringTimeMs();
        java.util.List<Vec3d> back = new java.util.ArrayList<>();
        head = 0;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (hint != null) {
            head = 3;
            face(mc, pos, hint);
            back.add(into);
        } else {
            Integer who = null;
            double best = 9;
            for (var s : STRIKES.entrySet()) {
                if (s.getValue().isEmpty() || now - s.getValue().peekLast().time > 450) continue;
                double d = s.getValue().peekLast().at.squaredDistanceTo(pos) + (mine == (s.getKey() == mc.player.getId()) ? 0 : 4);
                if (d < best) {
                    best = d;
                    who = s.getKey();
                }
            }
            if (who != null) {
                head = LEGS.getOrDefault(who, false) ? 2 : 1;
                for (var it = STRIKES.get(who).descendingIterator(); it.hasNext(); ) {
                    Vec3d p = it.next().at;
                    if (back.isEmpty() || back.get(back.size() - 1).squaredDistanceTo(p) > 0.01) back.add(p);
                }
            }
        }
        if (back.isEmpty()) back.add(pos);
        Vec3d tip = back.get(0), dir = hint;
        if (dir == null) {
            Vec3d chest = null;
            if (mine) chest = mc.player.getEyePos().add(0, -0.3, 0);
            Vec3d went = back.size() > 1 ? tip.subtract(back.get(Math.min(back.size() - 1, 4))) : Vec3d.ZERO, to = chest == null ? went : pos.subtract(chest);
            dir = went.normalize().add(to.normalize().multiply(0.6));
            dir = dir.lengthSquared() < 0.01 ? mc.player.getRotationVector().multiply(mine ? 1 : -1) : dir.normalize();
        }
        along = dir;
        // (an even string of points, the last one the fist)
        double step = 0.4;
        way[POINTS - 1] = tip;
        int i = 0;
        Vec3d last = tip, going = dir;
        for (int k = POINTS - 2; k >= 0; k--) {
            double left = step;
            while (left > 1e-4) {
                if (i + 1 < back.size()) {
                    Vec3d to = back.get(i + 1).subtract(last);
                    double len = to.length();
                    if (len > 1e-4) going = to.multiply(-1 / len);
                    if (len <= left) {
                        last = back.get(++i);
                        left -= len;
                        continue;
                    }
                }
                last = last.subtract(going.multiply(left));
                left = 0;
            }
            way[k] = last;
        }
    }

    /** All of that on the screen, for the drawing. */
    private static void coming(MinecraftClient mc) {
        Vec3d cam = mc.gameRenderer.getCamera().getPos();
        float focal = seen.m11() * 0.5f, wide = seen.m00() * 0.5f * mc.getWindow().getFramebufferWidth() / mc.getWindow().getFramebufferHeight();
        float[] v = new float[32];
        for (int i = 0; i < POINTS; i++) {
            Vec3d r = way[i].subtract(cam);
            org.joml.Vector3f p = turned.transformPosition(new org.joml.Vector3f((float) r.x, (float) r.y, (float) r.z));
            boolean front = p.z < -0.45f;
            float u = i / (POINTS - 1f), thick = (0.05f + 0.24f * u * u) ; // (its streaks; none once it's gone by, in the looks where it only flashes past)
            v[i * 4] = front ? p.x / -p.z * wide : 0;
            v[i * 4 + 1] = front ? p.y / -p.z * focal : 0;
            v[i * 4 + 2] = front ? look < MANGA && Util.getMeasuringTimeMs() - at > 2 * BEAT ? 0 : Math.min(head == 0 ? 0.075f : 0.14f, thick * focal / -p.z) : 0;
            v[i * 4 + 3] = front ? 1 : 0;
        }
        for (int k = 0; k < 2; k++) program.getUniformOrDefault("Way" + k).set(new org.joml.Matrix4f().set(java.util.Arrays.copyOfRange(v, k * 16, k * 16 + 16)));
        // Where lines running its way meet on the screen: at the fist, coming or going; a long way off it, straight across.
        org.joml.Vector3f d = turned.transformDirection(new org.joml.Vector3f((float) along.x, (float) along.y, (float) along.z));
        float z = Math.abs(d.z) < 0.12f ? d.z < 0 ? -0.12f : 0.12f : d.z, mx = d.x / -z * wide, my = d.y / -z * focal, off = (float) Math.hypot(mx - v[28], my - v[29]);
        float keep = MathHelper.clamp((off - 0.7f) / 0.8f, 0, 1);
        program.getUniformOrDefault("Blow").set(v[28] + (mx - v[28]) * keep, v[29] + (my - v[29]) * keep, (float) head, 0f);
        // The fist and the arm behind it (or the sole and the shin): the panel's own, coming out of the page at whoever's
        // looking, whichever side of it they're on, off the way it really came. Bigger every beat, then it's landed.
        float t = (Util.getMeasuringTimeMs() - at) / (float) BEAT, k = Math.min(1, t / 3.2f), far = 3.1f - 2.0f * k * (2 - k);
        float cx = MathHelper.clamp(v[28], -0.45f, 0.45f), cy = MathHelper.clamp(v[29], -0.22f, 0.22f), sx = v[28] - v[16], sy = v[29] - v[17], len = (float) Math.hypot(sx, sy);
        if (len < 0.02f) {
            sx = 0.5f;
            sy = 0.35f;
        } else {
            sx *= (head == 2 ? 1.05f : 0.62f) / len;
            sy *= (head == 2 ? 1.05f : 0.62f) / len;
        }
        Vec3d go = new Vec3d(sx, sy, 1.15).normalize(), side = new Vec3d(Math.cos(sx * 0.3), -Math.sin(sx * 0.3), 0), up = go.crossProduct(side).normalize();
        side = up.crossProduct(go).normalize();
        Vec3d tip = new Vec3d(cx / wide * far, cy / focal * far, -far);
        boolean leg = head == 2;
        block("Fist", tip, side.multiply(leg ? 0.19 : 0.26), up.multiply(leg ? 0.35 : 0.25), go.multiply(leg ? 0.12 : 0.25));
        block("Arm", tip.subtract(go.multiply(leg ? 1.0 : 1.2)).subtract(leg ? up.multiply(0.2) : Vec3d.ZERO), side.multiply(leg ? 0.17 : 0.2), up.multiply(leg ? 0.17 : 0.2), go.multiply(0.95));
        program.getUniformOrDefault("Lens").set(wide, focal);
        if (head == 3) {
            org.joml.Vector3f a = turned.transformPosition(new org.joml.Vector3f((float) (into.x - cam.x), (float) (into.y - cam.y), (float) (into.z - cam.z)));
            org.joml.Vector3f n = turned.transformDirection(new org.joml.Vector3f((float) out.x, (float) out.y, (float) out.z));
            boolean eyes = mc.options.getPerspective().isFirstPerson() && hot == 0x5AA9FF;
            if (a.z > -0.6f && !eyes) { // (the view's turned away from it: over)
                at = -10_000;
                a.z = -0.6f;
                force = 0.01f;
            }
            if (eyes) { // (your own eyes went into it: it's the view that cracks)
                a.set(0, 0, -1.4f);
                n.set(0, 0, 1);
            }
            program.getUniformOrDefault("Hit").set(a.x, a.y, a.z, force);
            program.getUniformOrDefault("Out").set(n.x, n.y, n.z, (float) (at / 11 % 53));
            program.getUniformOrDefault("Blow").set(a.x / -a.z * wide, a.y / -a.z * focal, 3f, 0f); // (every line on the page runs to the place)
            return;
        }
        if (keep < 0.5f) program.getUniformOrDefault("Blow").set(cx, cy, look < MANGA && t > 2 ? 0f : head, 0f);
        else program.getUniformOrDefault("Blow").set(v[28] + (mx - v[28]) * keep, v[29] + (my - v[29]) * keep, look < MANGA && t > 2 ? 0f : head, 0f);
    }

    private static void block(String name, Vec3d at, Vec3d x, Vec3d y, Vec3d z) {
        org.joml.Matrix4f own = new org.joml.Matrix4f((float) x.x, (float) x.y, (float) x.z, 0, (float) y.x, (float) y.y, (float) y.z, 0, (float) z.x, (float) z.y, (float) z.z, 0, (float) at.x, (float) at.y, (float) at.z, 1);
        program.getUniformOrDefault(name).set(own.invert());
    }

    /** How the world was looked at, the last time it was drawn (every shake, tilt and zoom in it). */
    private static final org.joml.Matrix4f turned = new org.joml.Matrix4f(), seen = new org.joml.Matrix4f();

    static void eye(org.joml.Matrix4f view, org.joml.Matrix4f projection) {
        turned.set(view);
        seen.set(projection);
    }

    /** Where the two nearest the blow are on the screen, limb by limb, so they can be drawn apart from what's behind them. */
    private static void bodies(MinecraftClient mc) {
        java.util.List<net.minecraft.entity.LivingEntity> near = new java.util.ArrayList<>(mc.world.getEntitiesByClass(net.minecraft.entity.LivingEntity.class,
            net.minecraft.util.math.Box.of(where, 7, 6, 7), e -> e.isAlive() && !e.isSpectator()));
        near.sort(java.util.Comparator.comparingDouble(e -> e.getPos().add(0, 1, 0).squaredDistanceTo(where)));
        var cam = mc.gameRenderer.getCamera();
        float focal = seen.m11() * 0.5f, wide = seen.m00() * 0.5f * mc.getWindow().getFramebufferWidth() / mc.getWindow().getFramebufferHeight();
        for (int w = 0; w < 2; w++) {
            float[][] lim = new float[12][4];
            float size = 0;
            // (its boxes just as they're drawn this frame: eight for the limbs, the head, the two halves of the chest)
            var boxes = w < near.size() ? Hitbox.of(near.get(w), mc.getRenderTickCounter().getTickDelta(false)) : java.util.List.<Hitbox.Box>of();
            if (boxes.size() == 10) {
                boolean front = true;
                float deep = 0;
                int limb = 0;
                for (Hitbox.Box b : boxes) {
                    int parts = b.part() == net.pglol.kata.Fighting.Part.TORSO ? 2 : 1;
                    for (int k = 0; k < parts; k++) {
                        Vec3d mid = parts == 1 ? b.c() : b.c().add(b.ax().multiply(b.hx() * (k - 0.5))), up = b.ay().multiply(b.hy());
                        float[] line = new float[4];
                        for (int e = 0; e < 2; e++) {
                            Vec3d r = mid.add(up.multiply(e * 2 - 1)).subtract(cam.getPos());
                            org.joml.Vector3f v = turned.transformPosition(new org.joml.Vector3f((float) r.x, (float) r.y, (float) r.z));
                            if (v.z > -0.35f) front = false;
                            line[e * 2] = v.x / -v.z * wide;
                            line[e * 2 + 1] = v.y / -v.z * focal;
                            deep += -v.z / 22;
                        }
                        lim[b.part() == net.pglol.kata.Fighting.Part.HEAD ? 9 : parts == 2 ? 10 + k : limb++] = line;
                    }
                }
                lim[8] = lim[10];
                if (front) size = focal / deep;
            }
            for (int k = 0; k < 3; k++) {
                float[] a = lim[k * 4], b = lim[k * 4 + 1], c = lim[k * 4 + 2], d = lim[k * 4 + 3];
                program.getUniformOrDefault("Body" + (w * 3 + k)).set(new org.joml.Matrix4f(a[0], a[1], a[2], a[3], b[0], b[1], b[2], b[3], c[0], c[1], c[2], c[3], d[0], d[1], d[2], d[3]));
            }
            program.getUniformOrDefault("Size" + w).set(size);
        }
    }

    /** Over the world, under the HUD. */
    static void render(MinecraftClient mc) {
        if (next != null && KataCam.wallHit == null && Util.getMeasuringTimeMs() - at >= 170) {
            if (Util.getMeasuringTimeMs() - asked > 420 || Util.getMeasuringTimeMs() - crashed < 1800) next = null;
            else next.run();
        }
        long t = Util.getMeasuringTimeMs() - at;
        if (look == NONE || program == null || t >= (long) beats * BEAT || mc.player == null || mc.options.hudHidden) return;
        Framebuffer main = mc.getFramebuffer();
        int w = main.textureWidth, h = main.textureHeight;
        if (copy == null) copy = new SimpleFramebuffer(w, h, false, MinecraftClient.IS_SYSTEM_MAC);
        else if (copy.textureWidth != w || copy.textureHeight != h) copy.resize(w, h, MinecraftClient.IS_SYSTEM_MAC);
        GlStateManager._glBindFramebuffer(GlConst.GL_READ_FRAMEBUFFER, main.fbo);
        GlStateManager._glBindFramebuffer(GlConst.GL_DRAW_FRAMEBUFFER, copy.fbo);
        GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h, GlConst.GL_COLOR_BUFFER_BIT, GlConst.GL_NEAREST);
        main.beginWrite(false);
        float[] o = ImpactFrames.screen(mc, where, mc.getWindow().getScaledWidth(), mc.getWindow().getScaledHeight());
        int beat = (int) (t / BEAT);
        program.getUniformOrDefault("Look").set((float) look, (float) beat, 1f, (float) ((at / 7 + beat * 13) % 97));
        program.getUniformOrDefault("Spot").set(o[0] / mc.getWindow().getScaledWidth(), 1 - o[1] / mc.getWindow().getScaledHeight(), (float) w, (float) h);
        program.getUniformOrDefault("Hot").set((hot >> 16 & 255) / 255f, (hot >> 8 & 255) / 255f, (hot & 255) / 255f);
        if (look >= MANGA || head == 3) bodies(mc);
        coming(mc);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        RenderSystem.setShaderTexture(0, copy.getColorAttachment());
        RenderSystem.setShader(() -> program);
        var b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        b.vertex(-1, -1, 0).texture(0, 0);
        b.vertex(1, -1, 0).texture(1, 0);
        b.vertex(1, 1, 0).texture(1, 1);
        b.vertex(-1, 1, 0).texture(0, 1);
        BufferRenderer.drawWithGlobalProgram(b.end());
        RenderSystem.enableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
