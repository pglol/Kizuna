package net.pglol.katamod.client;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.DoorHinge;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.pglol.katamod.CityDoor;
import net.pglol.katamod.CityKit;

/** Draws the part of a door that moves, every frame, wherever it's got to: it sets off gently and comes to rest gently. */
final class CityDoorView implements BlockEntityRenderer<CityDoor.Leaf> {
    static void init() {
        BlockEntityRendererFactories.register(CityDoor.LEAF, c -> new CityDoorView());
        ModelLoadingPlugin.register(c -> CityKit.ALL.forEach((n, b) -> {
            if (b instanceof CityDoor) c.addModels(leaf(n));
            if (b instanceof CityDoor d && d.how.equals("part")) c.addModels(Identifier.of("kata", "block/" + n + "_stile"));
        }));
    }

    private static Identifier leaf(String name) {
        return Identifier.of("kata", "block/" + name + "_leaf");
    }

    private static float ease(float t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    @Override
    public int getRenderDistance() {
        return 128;
    }

    @Override
    public void render(CityDoor.Leaf e, float dt, MatrixStack m, VertexConsumerProvider vc, int light, int overlay) {
        BlockState s = e.getCachedState();
        if (e.getWorld() == null || !(s.getBlock() instanceof CityDoor door)) return;
        double now = e.getWorld().getTime() + dt;
        float to = s.get(CityDoor.OPEN) ? 1 : 0, open;
        if (e.to < 0) { // (first seen: it's simply where it is)
            e.from = e.to = to;
            e.since = now - 1000;
        }
        float takes = Math.max(3, door.takes() * Math.abs(e.to - e.from));
        open = e.from + (e.to - e.from) * ease((float) Math.clamp((now - e.since) / takes, 0, 1));
        if (e.to != to) { // (turned back halfway: from where it's got to)
            e.from = open;
            e.to = to;
            e.since = now;
        }
        // Tried and won't open: knocked to and fro in its frame, hard, then settling.
        float t = (float) (now - e.shook), shake = t < 0 || t > 12 ? 0 : (float) (Math.sin(t * 2.7) * Math.exp(-t * .32) * Math.min(1, t * 2));
        var mc = MinecraftClient.getInstance();
        var model = mc.getBakedModelManager().getModel(leaf(Registries.BLOCK.getId(door).getPath()));
        if (model == null) return;
        var draw = mc.getBlockRenderManager().getModelRenderer();
        var to2 = vc.getBuffer(door.how.equals("auto") || CityKit.CLEAR.contains(door) ? RenderLayer.getTranslucentMovingBlock() : RenderLayer.getCutout()); // (one's glass)
        float side = s.get(CityDoor.SIDE) == DoorHinge.LEFT ? -1 : 1;
        m.push();
        m.translate(.5, 0, .5);
        m.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees(switch (s.get(CityKit.Turned.FACING)) { case EAST -> 90; case SOUTH -> 180; case WEST -> 270; default -> 0; }));
        m.translate(-.5, 0, -.5);
        switch (door.how) {
            case "swing" -> { // about its hung edge, inward
                float x = side < 0 ? .02f : .98f, z = .8125f;
                m.translate(x, 0, z);
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (98 * open + 2.4f * Math.abs(shake))));
                m.translate(-x, 0, -z);
                draw.render(m.peek(), to2, s, model, 1, 1, 1, light, overlay);
            }
            case "garage" -> { // slat by slat: up, round the bend, and back under the ceiling
                float r = .3f, top = 3 - .02f - r, z = .66f, bend = (float) Math.PI / 2 * r;
                for (int i = 0; i < 12; i++) {
                    float d = i * .25f + open * 2.95f, over = Math.max(0, d - top), a = Math.min(1, over / bend) * (float) Math.PI / 2;
                    float y = d < top ? d : top + r * (float) Math.sin(a), back = d < top ? 0 : r * (1 - (float) Math.cos(a)) + Math.max(0, over - bend);
                    m.push();
                    m.translate(0, y, z + back + shake * .03f * (float) Math.sin(i * 1.9 + t * 1.3)); // (each slat its own way)
                    m.multiply(RotationAxis.POSITIVE_X.rotation(a));
                    m.translate(0, 0, -z);
                    draw.render(m.peek(), to2, s, model, 1, 1, 1, light, overlay);
                    m.pop();
                }
            }
            case "part" -> { // the whole row's one pair: each half slides its own width, exactly, behind what's beside it
                int l = door.run(e.getWorld(), e.getPos(), s, false), all = l + 1 + door.run(e.getWorld(), e.getPos(), s, true);
                var stile = mc.getBakedModelManager().getModel(Identifier.of("kata", "block/" + Registries.BLOCK.getId(door).getPath() + "_stile"));
                m.translate(0, 1, 0);
                for (int h = 0; h < 2; h++) {
                    int at = l * 2 + h;
                    boolean left = at < all;
                    m.push();
                    m.translate(h * .5f + (left ? -1 : 1) * (open * all / 2f + .035f * Math.abs(shake)), 0, 0);
                    draw.render(m.peek(), to2, s, model, 1, 1, 1, light, overlay);
                    if (stile != null && (at == 0 || at == all)) draw.render(m.peek(), to2, s, stile, 1, 1, 1, light, overlay);
                    m.translate(.5f - 1.4f / 16, 0, 0);
                    if (stile != null && (at == all - 1 || at == all * 2 - 1)) draw.render(m.peek(), to2, s, stile, 1, 1, 1, light, overlay);
                    m.pop();
                }
            }
            default -> { // along behind the one beside it, and on into the wall
                int n = door.beside(e.getWorld(), e.getPos(), s);
                m.translate(side * (open * (n + .94f) + .045f * Math.abs(shake)), 0, .002f * n + .008f * shake);
                draw.render(m.peek(), to2, s, model, 1, 1, 1, light, overlay);
            }
        }
        m.pop();
    }
}
