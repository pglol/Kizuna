package net.pglol.katamod.client;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.ModelIdentifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockRenderView;
import net.pglol.katamod.Town;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.function.Supplier;

/**
 * Where the pavement tilts to meet a lane or a yard (tools/city/town.py, slopes), it's laid in quarter steps and seen as one smooth slope:
 * each piece of it there has the height of its own four corners. Underfoot it's the quarter steps still, never an eighth of a block off.
 */
final class SlopeView {
    private SlopeView() {}

    /** By column: how high the corners are in the world (north-west, south-west, south-east, north-east). */
    private static final Long2ObjectOpenHashMap<float[]> AT = new Long2ObjectOpenHashMap<>();

    static void init() {
        try (var in = SlopeView.class.getResourceAsStream("/city/town_slopes.txt")) {
            if (in == null) return;
            var r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String l; (l = r.readLine()) != null; ) {
                String[] q = l.trim().split(" ");
                if (q.length < 6) continue;
                float[] h = new float[4];
                for (int i = 0; i < 4; i++) h[i] = Integer.parseInt(q[2 + i]) / 100f + 1 + Town.AT.getY();
                AT.put(ChunkPos.toLong(Integer.parseInt(q[0]) + Town.AT.getX(), Integer.parseInt(q[1]) + Town.AT.getZ()), h);
            }
        } catch (Exception e) {
            net.pglol.kata.KataCore.LOG.warn("The pavement's slopes can't be read", e);
        }
        if (!AT.isEmpty()) ModelLoadingPlugin.register(c -> c.modifyModelAfterBake().register((model, ctx) -> {
            ModelIdentifier id = ctx.topLevelId();
            return model != null && id != null && id.id().getNamespace().equals("kata") && !id.variant().equals("inventory") && laid(id.id().getPath()) ? new Slope(model) : model;
        }));
    }

    private static boolean laid(String n) { return n.equals("paving") || n.length() == 9 && n.startsWith("paving_l"); }

    private static boolean laid(BlockState s) {
        var id = net.minecraft.registry.Registries.BLOCK.getId(s.getBlock());
        return id.getNamespace().equals("kata") && laid(id.getPath());
    }

    private static final class Slope extends ForwardingBakedModel {
        Slope(BakedModel m) { wrapped = m; }

        @Override
        public boolean isVanillaAdapter() { return false; }

        @Override
        public void emitBlockQuads(BlockRenderView view, BlockState state, BlockPos pos, Supplier<Random> random, RenderContext ctx) {
            float[] h = AT.get(ChunkPos.toLong(pos.getX(), pos.getZ()));
            if (h == null || Math.abs(h[0] - pos.getY()) > 2.2f) {
                super.emitBlockQuads(view, state, pos, random, ctx);
                return;
            }
            boolean topmost = !laid(view.getBlockState(pos.up()));
            Sprite s = getParticleSprite();
            for (var q : getQuads(state, Direction.UP, random.get())) s = q.getSprite();
            QuadEmitter e = ctx.getEmitter();
            float[] x = {0, 0, 1, 1}, z = {0, 1, 1, 0}, y = new float[4];
            for (int i = 0; i < 4; i++) y[i] = topmost ? h[i] - pos.getY() : Math.min(1, h[i] - pos.getY());
            if (topmost) {
                for (int i = 0; i < 4; i++) e.pos(i, x[i], y[i], z[i]).uv(i, x[i] * 16, z[i] * 16);
                finish(e, s, Direction.UP);
            }
            // Its sides, for wherever there's a drop beside it.
            Direction[] d = {Direction.WEST, Direction.SOUTH, Direction.EAST, Direction.NORTH};
            for (int i = 0; i < 4; i++) {
                int j = (i + 1) % 4;
                // A whole block hides the side of whatever's next to it; where the slope's lower than that, its side is seen, and is drawn here.
                BlockPos by = pos.offset(d[i]);
                if (state.isOpaqueFullCube(view, pos) && (y[i] < 0.995f || y[j] < 0.995f) && !AT.containsKey(ChunkPos.toLong(by.getX(), by.getZ()))) {
                    BlockState next = view.getBlockState(by);
                    if (next.isOpaqueFullCube(view, by)) {
                        Sprite of = net.minecraft.client.MinecraftClient.getInstance().getBlockRenderManager().getModel(next).getParticleSprite();
                        float a = MathHelper.clamp(y[i], 0, 1), b = MathHelper.clamp(y[j], 0, 1);
                        e.pos(0, x[j], 1, z[j]).uv(0, 0, 0);
                        e.pos(1, x[j], b, z[j]).uv(1, 0, 16 - b * 16);
                        e.pos(2, x[i], a, z[i]).uv(2, 16, 16 - a * 16);
                        e.pos(3, x[i], 1, z[i]).uv(3, 16, 0);
                        finish(e, of, d[i].getOpposite());
                    }
                }
                if (y[i] <= 0 && y[j] <= 0) continue;
                float a = Math.max(0, y[i]), b = Math.max(0, y[j]);
                e.pos(0, x[i], a, z[i]).uv(0, 0, 16 - Math.min(16, a * 16));
                e.pos(1, x[i], 0, z[i]).uv(1, 0, 16);
                e.pos(2, x[j], 0, z[j]).uv(2, 16, 16);
                e.pos(3, x[j], b, z[j]).uv(3, 16, 16 - Math.min(16, b * 16));
                finish(e, s, d[i]);
            }
        }

        private static void finish(QuadEmitter e, Sprite s, Direction d) {
            e.spriteBake(s, 0);
            e.color(-1, -1, -1, -1);
            e.nominalFace(d);
            e.cullFace(null);
            e.emit();
        }
    }
}
