package net.pglol.kata.client;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.pglol.kata.Glass;
import net.pglol.kata.KataNet;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Glass going: the pane comes apart in pieces that were it (each starts just where it was in it), breaking from where it was
 * hit outwards, and they fly the way whatever hit it was going, tumble, catch the light, drop, skip and lie there. A few stay
 * standing round the frame till it's mended.
 */
final class Shards {
    private Shards() {}

    private static final class Shard {
        /** Its corners, from its middle. */
        final Vector3f[] p = new Vector3f[3];
        double x, y, z, vx, vy, vz;
        final Quaternionf turn = new Quaternionf();
        final Vector3f axis = new Vector3f();
        float spin, wait, life, lit;
        long born;
        boolean lies;
        /** Still in the frame: the block it was of. */
        BlockPos stays;
        int rgb;
    }

    private static final int MOST = 1400;
    /** Across each block, so many pieces by so many (two to each). */
    private static final int CUT = 4;
    private static final List<Shard> ALL = new ArrayList<>();
    /** Taken out here before the server had heard (see through): when. */
    private static final Map<BlockPos, Long> AHEAD = new HashMap<>();
    private static long last;

    static void forget() {
        ALL.clear();
        AHEAD.clear();
        last = 0;
    }

    /** A body into glass, here: if its fall is worked out by this game the pane's gone at once, and the server told. False: it isn't, or there's none. */
    static boolean through(World world, int who, BlockPos at, Vec3d way) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (Clock.replaying() || mc.player == null || !(world instanceof ClientWorld w)) return false;
        int body = who == mc.player.getId() ? who : Corpses.mine(who);
        if (body == 0 && w.getEntityById(who) instanceof net.pglol.kata.Dummy d && !Corpses.is(who) && DummyAnim.mine(d)) body = who;
        if (body == 0 || !net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(KataNet.Through.ID)) return false;
        List<BlockPos> all = Glass.pane(w, at);
        int[] was = new int[all.size()];
        for (int i = 0; i < was.length; i++) was[i] = Block.getRawIdFromState(w.getBlockState(all.get(i)));
        long now = System.nanoTime();
        AHEAD.values().removeIf(t -> now - t > 3_000_000_000L);
        for (BlockPos p : all) AHEAD.put(p, now);
        burst(w, all, was, Vec3d.ofCenter(at), way, false);
        for (BlockPos p : all) w.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new KataNet.Through(body, at, way));
        return true;
    }

    static void heard(KataNet.Shatter s) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        if (!Clock.replaying() && !s.chip() && !s.at().isEmpty() && AHEAD.containsKey(s.at().get(0))) { // (seen to already)
            s.at().forEach(AHEAD::remove);
            return;
        }
        burst(mc.world, s.at(), s.was(), s.hit(), s.way(), s.chip());
    }

    private static void burst(ClientWorld w, List<BlockPos> at, int[] was, Vec3d hit, Vec3d way, boolean chip) {
        if (at.isEmpty()) return;
        Random r = new Random(at.get(0).asLong() * 31 + at.size());
        double fast = way.length();
        for (int i = 0; i < at.size(); i++) {
            BlockState st = Block.getStateFromRawId(was[i]);
            if (Glass.is(st) || chip) pane(w, at, at.get(i), st, hit, way, fast, chip, r);
        }
        while (ALL.size() > MOST) ALL.remove(0);
        float loud = chip ? 0.7f : 1.4f;
        w.playSound(hit.x, hit.y, hit.z, SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.BLOCKS, loud, 0.72f, false);
        if (!chip) w.playSound(hit.x, hit.y, hit.z, SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.BLOCKS, loud * 0.8f, 1.15f, false);
    }

    private static void pane(ClientWorld w, List<BlockPos> all, BlockPos b, BlockState st, Vec3d hit, Vec3d way, double fast, boolean chip, Random r) {
        var shape = st.getOutlineShape(w, b);
        Box box = shape.isEmpty() ? new Box(0, 0, 0, 1, 1, 1) : shape.getBoundingBox();
        double[] lo = {box.minX, box.minY, box.minZ}, size = {box.getLengthX(), box.getLengthY(), box.getLengthZ()}, go = {way.x, way.y, way.z};
        // Flat the way it's thin; a whole block of it, across the way it was hit.
        int thin = 0;
        for (int k = 1; k < 3; k++) if (size[k] < size[thin]) thin = k;
        if (size[thin] > 0.9) for (int k = thin = 0; k < 3; k++) if (Math.abs(go[k]) > Math.abs(go[thin])) thin = k;
        int u = (thin + 1) % 3, v = (thin + 2) % 3;
        double face = lo[thin] + size[thin] * (chip ? go[thin] > 0 ? 1 : 0 : 0.5);
        float lit = light(w, b, way);
        double[][][] grid = new double[CUT + 1][CUT + 1][];
        for (int i = 0; i <= CUT; i++) for (int j = 0; j <= CUT; j++) {
            double[] c = new double[3];
            c[thin] = face;
            c[u] = lo[u] + size[u] * (i + (i == 0 || i == CUT ? 0 : (r.nextDouble() - 0.5) * 0.7)) / CUT;
            c[v] = lo[v] + size[v] * (j + (j == 0 || j == CUT ? 0 : (r.nextDouble() - 0.5) * 0.7)) / CUT;
            grid[i][j] = new double[] {b.getX() + c[0], b.getY() + c[1], b.getZ() + c[2]};
        }
        for (int i = 0; i < CUT; i++) for (int j = 0; j < CUT; j++) {
            double[] a = grid[i][j], c = grid[i + 1][j], d = grid[i + 1][j + 1], e = grid[i][j + 1];
            // Round the edge of the whole hole some of it stays in the frame.
            boolean edge = !chip && (i == 0 && !all.contains(on(b, u, -1)) || i == CUT - 1 && !all.contains(on(b, u, 1)) || j == 0 && !all.contains(on(b, v, -1)) || j == CUT - 1 && !all.contains(on(b, v, 1)));
            boolean one = r.nextBoolean();
            double[][][] two = one ? new double[][][] {{a, c, d}, {a, d, e}} : new double[][][] {{a, c, e}, {c, d, e}};
            for (double[][] t : two) {
                if (chip && r.nextFloat() < 0.6f) continue;
                shard(w, b, t, hit, way, fast, chip, edge && r.nextFloat() < 0.3f, lit, r);
            }
        }
    }

    private static BlockPos on(BlockPos b, int axis, int by) {
        return b.add(axis == 0 ? by : 0, axis == 1 ? by : 0, axis == 2 ? by : 0);
    }

    private static void shard(ClientWorld w, BlockPos b, double[][] t, Vec3d hit, Vec3d way, double fast, boolean chip, boolean stays, float lit, Random r) {
        Shard s = new Shard();
        s.x = (t[0][0] + t[1][0] + t[2][0]) / 3;
        s.y = (t[0][1] + t[1][1] + t[2][1]) / 3;
        s.z = (t[0][2] + t[1][2] + t[2][2]) / 3;
        float small = chip ? 0.45f : 1;
        for (int k = 0; k < 3; k++) s.p[k] = new Vector3f((float) (t[k][0] - s.x), (float) (t[k][1] - s.y), (float) (t[k][2] - s.z)).mul(small);
        s.born = Clock.now();
        s.lit = lit;
        s.rgb = r.nextInt(3) == 0 ? 0xD6EEF6 : r.nextBoolean() ? 0xB4DAE8 : 0xC4E4EF;
        s.life = 5 + 3 * r.nextFloat();
        Vec3d out = new Vec3d(s.x, s.y, s.z).subtract(hit);
        double far = out.length();
        if (stays) {
            s.stays = b;
            s.life = 130;
        } else {
            // Those it was hit at go with it, those further out are only shaken loose.
            double with = Math.exp(-far * far * 0.9) * (0.55 + 0.5 * r.nextDouble()) + 0.08 * r.nextDouble(), wide = (0.6 + 2.2 * r.nextDouble()) * Math.min(1, fast / 10);
            Vec3d o = far < 1e-3 ? Vec3d.ZERO : out.multiply(wide / Math.max(0.35, far));
            s.vx = way.x * with + o.x + (r.nextDouble() - 0.5) * 1.4;
            s.vy = way.y * with + o.y + r.nextDouble() * 1.3;
            s.vz = way.z * with + o.z + (r.nextDouble() - 0.5) * 1.4;
            s.wait = (float) (far * 0.028);
        }
        s.axis.set(r.nextFloat() - 0.5f, r.nextFloat() - 0.5f, r.nextFloat() - 0.5f);
        if (s.axis.lengthSquared() < 1e-4f) s.axis.set(1, 0, 0);
        s.axis.normalize();
        s.spin = 3 + 13 * r.nextFloat();
        ALL.add(s);
    }

    private static float light(World w, BlockPos b, Vec3d way) {
        float best = 0;
        for (BlockPos q : new BlockPos[] {b, b.north(), b.south(), b.east(), b.west(), b.up()}) {
            float sky = w.getLightLevel(LightType.SKY, q) * MathHelper.clamp(MathHelper.cos(w.getSkyAngle(1) * MathHelper.TAU) * 2 + 0.5f, 0.2f, 1);
            best = Math.max(best, Math.max(sky, w.getLightLevel(LightType.BLOCK, q)) / 15f);
        }
        return 0.25f + 0.75f * best * best;
    }

    static void render(MatrixStack ms, VertexConsumerProvider vcp, Vec3d cam) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) ALL.clear();
        long now = Clock.now();
        float dt = last == 0 ? 0 : MathHelper.clamp((now - last) / 1e9f, 0, 0.1f);
        last = now;
        if (ALL.isEmpty()) return;
        ALL.removeIf(s -> (now - s.born) / 1e9f > s.life || s.stays != null && (now - s.born) / 1e9f > 0.5f && !mc.world.getBlockState(s.stays).isAir());
        Matrix4f m = ms.peek().getPositionMatrix();
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getDebugQuads());
        Vector3f a = new Vector3f(), b = new Vector3f(), c = new Vector3f(), n = new Vector3f(), e = new Vector3f();
        for (Shard s : ALL) {
            float age = (now - s.born) / 1e9f;
            if (s.stays == null && !s.lies && age > s.wait) for (float left = dt; left > 1e-5f; left -= 1 / 60f) move(mc.world, s, Math.min(left, 1 / 60f));
            double dx = s.x - cam.x, dy = s.y - cam.y, dz = s.z - cam.z;
            if (dx * dx + dy * dy + dz * dz > 70 * 70) continue;
            float k = MathHelper.clamp((s.life - age) / 0.6f, 0, 1); // (gone by shrinking away)
            s.turn.transform(s.p[0], a).mul(k).add((float) dx, (float) dy, (float) dz);
            s.turn.transform(s.p[1], b).mul(k).add((float) dx, (float) dy, (float) dz);
            s.turn.transform(s.p[2], c).mul(k).add((float) dx, (float) dy, (float) dz);
            n.set(b).sub(a).cross(e.set(c).sub(a)).normalize();
            // Clear, till it turns through the light: then all of it flashes.
            float glint = Math.abs(n.x * 0.48f + n.y * 0.74f + n.z * 0.47f);
            glint = s.lies || s.stays != null ? 0.12f : MathHelper.clamp((glint - 0.86f) / 0.12f, 0, 1);
            int rgb = mix(s.rgb, 0xFFFFFF, glint, s.lit), rim = mix(0xF4FCFF, 0xFFFFFF, 0, Math.min(1, s.lit * 1.1f));
            tri(vc, m, a, b, c, (int) (255 * (0.3f + 0.6f * glint)) << 24 | rgb);
            float wide = 0.009f * k;
            edge(vc, m, a, b, wide, 0xC0000000 | rim);
            edge(vc, m, b, c, wide, 0xC0000000 | rim);
            edge(vc, m, c, a, wide, 0xC0000000 | rim);
        }
    }

    private static void move(World w, Shard s, float h) {
        s.vy -= 17 * h;
        double drag = Math.exp(-0.5 * h);
        s.vx *= drag;
        s.vy *= drag;
        s.vz *= drag;
        s.turn.premul(new Quaternionf().rotationAxis(s.spin * h, s.axis));
        if (in(w, s.x + s.vx * h, s.y, s.z)) s.vx *= -0.3;
        if (in(w, s.x, s.y, s.z + s.vz * h)) s.vz *= -0.3;
        s.x += s.vx * h;
        s.z += s.vz * h;
        if (!in(w, s.x, s.y + s.vy * h, s.z)) {
            s.y += s.vy * h;
            return;
        }
        if (s.vy < -2.2) { // a skip
            s.vy *= -0.26;
            s.vx *= 0.6;
            s.vz *= 0.6;
            s.spin *= 0.6f;
            return;
        }
        s.vy = 0;
        if (Math.hypot(s.vx, s.vz) > 0.35 && in(w, s.x, s.y - 0.06, s.z)) { // it slides on
            double f = Math.exp(-7 * h);
            s.vx *= f;
            s.vz *= f;
        } else s.lies = true;
        // Flat on it.
        Vector3f p = s.turn.transform(new Vector3f(s.p[1]).sub(s.p[0]).cross(new Vector3f(s.p[2]).sub(s.p[0]))).normalize();
        if (p.y < 0) p.negate();
        s.turn.premul(new Quaternionf().rotationTo(p, new Vector3f(0, 1, 0)));
        s.spin = 0;
        double top = top(w, s.x, s.y - 0.1, s.z);
        if (!Double.isNaN(top)) s.y = top + 0.012 + (System.identityHashCode(s) & 15) * 0.0006;
    }

    private static boolean in(World w, double x, double y, double z) {
        BlockPos p = BlockPos.ofFloored(x, y, z);
        BlockState st = w.getBlockState(p);
        if (st.isAir()) return false;
        for (Box b : st.getCollisionShape(w, p).getBoundingBoxes()) if (b.contains(x - p.getX(), y - p.getY(), z - p.getZ())) return true;
        return false;
    }

    /** The top of what's there. */
    private static double top(World w, double x, double y, double z) {
        BlockPos p = BlockPos.ofFloored(x, y, z);
        double best = Double.NaN;
        for (Box b : w.getBlockState(p).getCollisionShape(w, p).getBoundingBoxes())
            if (x - p.getX() >= b.minX && x - p.getX() <= b.maxX && z - p.getZ() >= b.minZ && z - p.getZ() <= b.maxZ && !(b.maxY + p.getY() <= best)) best = b.maxY + p.getY();
        return best;
    }

    private static int mix(int a, int b, float k, float lit) {
        int o = 0;
        for (int s = 16; s >= 0; s -= 8) o |= MathHelper.clamp((int) (MathHelper.lerp(k, a >> s & 255, b >> s & 255) * lit), 0, 255) << s;
        return o;
    }

    private static void tri(VertexConsumer vc, Matrix4f m, Vector3f a, Vector3f b, Vector3f c, int argb) {
        vc.vertex(m, a.x, a.y, a.z).color(argb);
        vc.vertex(m, b.x, b.y, b.z).color(argb);
        vc.vertex(m, c.x, c.y, c.z).color(argb);
        vc.vertex(m, c.x, c.y, c.z).color(argb);
    }

    /** A thin line from one to the other, turned to the eye. */
    private static void edge(VertexConsumer vc, Matrix4f m, Vector3f a, Vector3f b, float wide, int argb) {
        Vector3f o = new Vector3f(b).sub(a).cross(new Vector3f(a).add(b));
        if (o.lengthSquared() < 1e-10f) return;
        o.normalize(wide * (1 + 0.12f * a.length()) / 2);
        vc.vertex(m, a.x - o.x, a.y - o.y, a.z - o.z).color(argb);
        vc.vertex(m, b.x - o.x, b.y - o.y, b.z - o.z).color(argb);
        vc.vertex(m, b.x + o.x, b.y + o.y, b.z + o.z).color(argb);
        vc.vertex(m, a.x + o.x, a.y + o.y, a.z + o.z).color(argb);
    }
}
