package net.pglol.katamod.client;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.pglol.kata.Bag;
import net.pglol.kata.api.Hanging;
import net.pglol.kata.client.OnRope;
import net.pglol.katamod.CityKit;
import net.pglol.katamod.Hung;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * Whatever hangs by its top, swinging: a chain, a vine, a bag on its chain. Each is one pendulum with a tip that follows late, so
 * a long one bends as it goes. A breath of wind keeps it alive; anyone going past brushes it along with them, a blow throws it.
 */
final class HungView implements BlockEntityRenderer<Hung> {
    private static final class Sway {
        final BlockPos top;
        final int length;
        final boolean bag, chain;
        /** Which way it leans (blocks across to a block down) at the top, and the tip's own, and how fast they change. */
        float x, z, vx, vz, tx, tz, tvx, tvz, px, pz, ptx, ptz;
        long seen, rang;

        Sway(World w, BlockPos top) {
            this.top = top;
            BlockPos p = top;
            while (p.getY() > top.getY() - 40 && hangs(w.getBlockState(p.down()))) p = p.down();
            length = top.getY() - p.getY() + 1;
            bag = CityKit.isBag(w.getBlockState(p));
            chain = w.getBlockState(top).getSoundGroup() == net.minecraft.sound.BlockSoundGroup.CHAIN;
        }

        void tick(World w, MinecraftClient mc) {
            px = x; pz = z; ptx = tx; ptz = tz;
            float pull = 0.075f / Math.max(1.5f, length), t = w.getTime() + (top.getX() * 7 + top.getZ() * 13) % 97;
            float gust = (bag ? 0.004f : 0.03f) * (w.isSkyVisible(top.up()) ? 1 : 0.35f) * (0.6f + 0.4f * MathHelper.sin(t * 0.011f));
            float wx = gust * MathHelper.sin(t * 0.043f + top.getX() * 0.35f), wz = gust * MathHelper.cos(t * 0.036f + top.getZ() * 0.31f);
            vx += pull * (wx - x); vz += pull * (wz - z);
            float keep = bag ? 0.972f : 0.978f;
            // Whoever's in it carries it along with them, and it slides off round them.
            double cx = top.getX() + 0.5, cz = top.getZ() + 0.5, cy = top.getY() + 1;
            float wide = bag ? 0.42f : 0.16f;
            for (Entity e : w.getOtherEntities(null, new Box(cx - 0.3, cy - length, cz - 0.3, cx + 0.3, cy, cz + 0.3).expand(wide + Math.abs(x) * length * 0.5, 0, wide + Math.abs(z) * length * 0.5), e -> e instanceof LivingEntity && !(e instanceof Bag) && !e.isSpectator())) {
                if (e instanceof PlayerEntity p && OnRope.is(p)) { // (somebody's weight on it: it hangs straight through their hands)
                    if (e.squaredDistanceTo(cx, e.getY(), cz) < 0.8) { x *= 0.6f; z *= 0.6f; vx *= 0.4f; vz *= 0.4f; }
                    continue;
                }
                float down = (float) MathHelper.clamp(cy - (e.getY() + e.getHeight() * 0.62), 0.6, length);
                double ox = cx + x * down - e.getX(), oz = cz + z * down - e.getZ(), d = Math.sqrt(ox * ox + oz * oz), reach = e.getWidth() / 2 + wide;
                if (d > reach) continue;
                double ex = e.getX() - e.prevX, ez = e.getZ() - e.prevZ;
                if (d < 0.02) { ox = ex + 0.01; oz = ez; d = Math.sqrt(ox * ox + oz * oz) + 1e-3; }
                float in = (float) ((reach - d) / down) * 0.22f, with = (bag ? 0.25f : 0.4f);
                vx += (float) (ox / d) * in; vz += (float) (oz / d) * in;
                if (ex * ex + ez * ez > 4e-4) { vx += ((float) ex / down - vx) * with * 0.5f; vz += ((float) ez / down - vz) * with * 0.5f; }
                if (chain && Math.hypot(vx, vz) * down > 0.09 && w.getTime() - rang > 14) {
                    rang = w.getTime();
                    w.playSound(cx, e.getY() + 1, cz, SoundEvents.BLOCK_CHAIN_STEP, SoundCategory.BLOCKS, 0.16f, 1.1f, false);
                }
            }
            vx *= keep; vz *= keep;
            x += vx; z += vz;
            float far = (float) Math.sqrt(x * x + z * z), most = bag ? 0.75f : 0.95f;
            if (far > most) { x *= most / far; z *= most / far; vx *= 0.5f; vz *= 0.5f; }
            // The end of it, late: thrown on past where the rest has stopped, and back.
            tvx += (x - tx) * 0.16f; tvz += (z - tz) * 0.16f;
            tvx *= 0.8f; tvz *= 0.8f;
            tx += tvx; tz += tvz;
        }
    }

    private static final Map<BlockPos, Sway> SWAYS = new HashMap<>();
    private static World in;

    static void init() {
        BlockEntityRendererFactories.register(Hung.TYPE, c -> new HungView());
        Bag.STRUCK = (b, way, power) -> {
            BlockPos p = BlockPos.ofFloored(b.getX(), b.getY() + 0.6, b.getZ());
            Sway s = of(b.getWorld(), top(b.getWorld(), p));
            float hard = (0.035f + 0.2f * power) / Math.max(1.6f, s.length * 0.75f);
            s.vx += (float) way.x * hard; s.vz += (float) way.z * hard;
            s.tvx += (float) way.x * hard * 1.3f; s.tvz += (float) way.z * hard * 1.3f; // (it's the bag that's hit: it kicks up under the chain)
        };
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.world != in) {
                SWAYS.clear();
                in = mc.world;
            }
            if (mc.world == null || mc.isPaused()) return;
            long now = mc.world.getTime();
            SWAYS.values().removeIf(s -> now - s.seen > 60 || now < s.seen - 5);
            for (Sway s : SWAYS.values()) s.tick(mc.world, mc);
        });
    }

    private static boolean hangs(BlockState s) {
        return s.contains(Hung.HANG) ? s.get(Hung.HANG) : CityKit.isBag(s);
    }

    private static BlockPos top(World w, BlockPos p) {
        while (hangs(w.getBlockState(p.up()))) p = p.up();
        return p.toImmutable();
    }

    private static Sway of(World w, BlockPos top) {
        Sway s = SWAYS.computeIfAbsent(top, t -> new Sway(w, t));
        s.seen = w.getTime();
        return s;
    }

    @Override
    public int getRenderDistance() {
        return 96;
    }

    @Override
    public void render(Hung e, float dt, MatrixStack m, VertexConsumerProvider vc, int light, int overlay) {
        World w = e.getWorld();
        if (w == null) return;
        BlockState s = e.getCachedState();
        if (!w.getBlockState(e.getPos()).isOf(s.getBlock())) return; // (somebody's on it: it's drawn with them now)
        if (e.top == null || w.getTime() - e.looked > 40 || w.getTime() < e.looked) {
            e.top = top(w, e.getPos());
            e.looked = w.getTime();
        }
        Sway a = of(w, e.top);
        // Down it a block at a time from the top, each going the way it leans there.
        float x = MathHelper.lerp(dt, a.px, a.x), z = MathHelper.lerp(dt, a.pz, a.z), tx = MathHelper.lerp(dt, a.ptx, a.tx), tz = MathHelper.lerp(dt, a.ptz, a.tz);
        int n = e.top.getY() - e.getPos().getY();
        Vector3f at = new Vector3f(), way = new Vector3f();
        for (int i = 0; i <= n; i++) {
            float k = (i + 0.5f) / Math.max(1, a.length);
            way.set(MathHelper.lerp(k, x, tx), -1, MathHelper.lerp(k, z, tz)).normalize();
            if (i < n) at.add(way);
        }
        m.push();
        m.translate(0.5 + at.x, n + 1 + at.y, 0.5 + at.z);
        m.multiply(new Quaternionf().rotationTo(new Vector3f(0, -1, 0), way));
        m.translate(-0.5, -1, -0.5);
        BlockState still = s.getBlock() instanceof Hanging h ? h.still(s) : s;
        var brm = MinecraftClient.getInstance().getBlockRenderManager();
        brm.getModelRenderer().render(m.peek(), vc.getBuffer(RenderLayer.getCutout()), still, brm.getModel(still), 1, 1, 1, light, overlay);
        m.pop();
    }
}
