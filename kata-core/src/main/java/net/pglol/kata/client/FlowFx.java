package net.pglol.kata.client;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.Flow;
import net.pglol.kata.KataNet;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Flow as it's seen (see net.pglol.kata.Flow): on anyone it's building in, sharp lines of light lifting
 * off them, more as it fills; the turn and the breaker, a ring of them bursting out along the ground.
 * Yours has a row of marks under the crosshair as well.
 */
final class FlowFx {
    private FlowFx() {}

    private static final int PALE = 0xFFF3DC, GOLD = 0xFFC54A, RED = 0xFF5A4A;
    private static final Map<Integer, Integer> FLOWS = new HashMap<>();
    private static final Random R = new Random();
    private static float shown, lit;
    private static long last, bumpAt, turnAt;

    static int of(int entity) {
        return FLOWS.getOrDefault(entity, 0);
    }

    static boolean heard(MinecraftClient mc, int entity, int kind, int a) {
        if (kind != KataNet.FLOW && kind != KataNet.TURN && kind != KataNet.BREAK) return false;
        boolean me = mc.player != null && mc.player.getId() == entity;
        Entity e = mc.world == null ? null : mc.world.getEntityById(entity);
        double far = mc.player == null || e == null ? 99 : mc.player.distanceTo(e);
        if (kind == KataNet.FLOW) {
            int was = of(entity);
            if (a <= 0) FLOWS.remove(entity);
            else FLOWS.put(entity, a);
            if (me && a > was) {
                Move.stamina = Math.min(1, Move.stamina + 0.03f * (a - was));
                bumpAt = System.nanoTime();
                if (a == Flow.FULL) Hud.pop("BREAKER READY", 0xFF000000 | GOLD);
            }
            return true;
        }
        if (e == null) return true;
        if (kind == KataNet.TURN) {
            if (me) {
                Move.stamina = 1;
                turnAt = System.nanoTime();
                Hud.pop("TURNABOUT", 0xFF000000 | GOLD);
            }
            burst(mc, e, e.getPos(), PALE, 26, 6.5f);
        } else {
            Entity t = mc.world.getEntityById(a);
            Vec3d at = t != null ? t.getPos().lerp(e.getPos(), 0.4) : e.getPos();
            burst(mc, e, at, GOLD, 40, 11);
            if (me) Hud.pop("BREAKER", 0xFF000000 | RED);
        }
        // Theirs, but close by: everyone there feels it (less, the further off).
        if (me || far < 9) {
            Fight.slowDown();
            ImpactFrames.jolt(0, kind == KataNet.TURN ? -2 : -3.5f, me ? 1.1f : 0.6f);
        }
        return true;
    }

    /** Out from there in a ring along the ground, and a few up off them; bits of the floor with it. */
    private static void burst(MinecraftClient mc, Entity e, Vec3d at, int rgb, int n, float speed) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * (i + R.nextDouble() * 0.6) / n, sp = speed * (0.7 + 0.6 * R.nextDouble());
            Vec3d out = new Vec3d(Math.cos(a), 0, Math.sin(a));
            Fx.streak(at.add(out.multiply(0.5)).add(0, 0.12 + 0.2 * R.nextDouble(), 0), out.multiply(sp).add(0, 0.8 + R.nextDouble(), 0), 0.075f, 0.48f, 0.7f, i % 3 == 0 ? 0xFFFFFF : rgb);
        }
        // The front of it: broad blades of light sweeping out low, all the way to whoever it throws off.
        for (int i = 0; i < n / 3; i++) {
            double a = Math.PI * 2 * (i + 0.5 * R.nextDouble()) / (n / 3);
            Vec3d out = new Vec3d(Math.cos(a), 0, Math.sin(a));
            Fx.streak(at.add(out.multiply(0.9)).add(0, 0.25 + 0.5 * R.nextDouble(), 0), out.multiply(speed * 1.7).add(0, 0.5, 0), 0.13f, 0.34f, 1.1f, i % 2 == 0 ? 0xFFFFFF : rgb);
        }
        Fx.star(at.add(0, 0.9, 0), speed * 0.16f, 0.22f, 0xFFFFFF);
        // And up round them, a column of it.
        for (int i = 0; i < n / 2; i++) {
            double a = Math.PI * 2 * i / (n / 2.0);
            Vec3d r = new Vec3d(Math.cos(a) * 0.75, 0, Math.sin(a) * 0.75);
            Fx.streak(e.getPos().add(r).add(0, 0.1 + 0.5 * R.nextDouble(), 0), new Vec3d(r.x * 0.8, 6 + 5 * R.nextDouble(), r.z * 0.8), 0.05f, 0.45f, 0.8f, i % 3 == 0 ? 0xFFFFFF : rgb);
        }
        BlockState floor = mc.world.getBlockState(BlockPos.ofFloored(at.x, at.y - 0.3, at.z));
        if (!floor.isAir()) for (int i = 0; i < n / 3; i++) {
            double a = R.nextDouble() * Math.PI * 2;
            Fx.chunk(at.add(Math.cos(a) * 0.7, 0.1, Math.sin(a) * 0.7), new Vec3d(Math.cos(a) * 2.6, 1.6, Math.sin(a) * 2.6), floor);
        }
    }

    private static void rise(Entity e, int rgb, float speed) {
        double a = R.nextDouble() * Math.PI * 2, r = 0.3 + 0.2 * R.nextDouble();
        Vec3d at = e.getLerpedPos(1).add(Math.cos(a) * r, 0.2 + R.nextDouble() * e.getHeight() * 0.8, Math.sin(a) * r);
        Fx.streak(at, new Vec3d(Math.cos(a) * 0.4, speed * (0.6 + 0.6 * R.nextDouble()), Math.sin(a) * 0.4), 0.022f, 0.3f, 0.4f, rgb);
    }

    static void tick(MinecraftClient mc) {
        if (mc.world == null) {
            FLOWS.clear();
            return;
        }
        if (mc.isPaused()) return;
        FLOWS.entrySet().removeIf(f -> {
            Entity e = mc.world.getEntityById(f.getKey());
            if (!(e instanceof LivingEntity l) || !l.isAlive()) return true;
            int n = f.getValue();
            if (e == mc.player && mc.options.getPerspective().isFirstPerson() || e.isInvisible()) return false;
            if (n >= Flow.FULL) rise(e, R.nextInt(3) == 0 ? 0xFFFFFF : GOLD, 3.2f);
            else if (n >= 4 && e.age % 3 == 0) rise(e, PALE, 2.4f);
            return false;
        });
    }

    /** Eight marks under the crosshair, lit as it builds; all gold when the breaker's there. */
    static void hud(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.nanoTime();
        float dt = last == 0 ? 0 : MathHelper.clamp((now - last) / 1e9f, 0, 0.1f);
        last = now;
        int n = mc.player == null ? 0 : of(mc.player.getId());
        shown += ((n > 0 ? 1 : 0) - shown) * (1 - (float) Math.exp(-dt / (n > 0 ? 0.06f : 0.3f)));
        lit += (n - lit) * (1 - (float) Math.exp(-dt / 0.07f));
        if (shown < 0.02f || mc.options.hudHidden || mc.currentScreen != null) return;
        float bump = MathHelper.clamp(1 - (now - bumpAt) / 2.2e8f, 0, 1);
        boolean full = n >= Flow.FULL;
        int pw = 7, gap = 2, total = Flow.FULL * (pw + gap) - gap, x = c.getScaledWindowWidth() / 2 - total / 2, y = c.getScaledWindowHeight() / 2 + 22;
        for (int i = 0; i < Flow.FULL; i++) {
            float on = MathHelper.clamp(lit - i, 0, 1);
            int px = x + i * (pw + gap), h = 2 + (i == n - 1 ? Math.round(bump * 2) : 0);
            c.fill(px, y, px + pw, y + 2, Ui.alpha(0xFF0F1012, 0.55f * shown));
            float glow = full ? 0.8f + 0.2f * (float) Math.sin(now / 9e7 - i * 0.6) : 0.9f;
            if (on > 0.02f) c.fill(px, y - (h - 2), px + Math.round(pw * on), y + 2, Ui.alpha(0xFF000000 | (full ? GOLD : PALE), shown * glow));
        }
    }
}
