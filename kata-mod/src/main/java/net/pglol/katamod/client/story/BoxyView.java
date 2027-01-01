package net.pglol.katamod.client.story;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.IdentityHashMap;
import java.util.Map;

/** Draws a Boxy, as it's posed. */
final class BoxyView {
    private BoxyView() {}

    private static final Map<Boxy, Identifier> SHEETS = new IdentityHashMap<>();
    private static final Identifier SHADOW = Identifier.ofVanilla("textures/misc/shadow.png");

    private static Identifier sheet(Boxy b) {
        return SHEETS.computeIfAbsent(b, k -> {
            NativeImage img = new NativeImage(b.wide, b.wide, true);
            for (int i = 0; i < b.sheet.length; i++) {
                int c = b.sheet[i];
                img.setColor(i % b.wide, i / b.wide, c & 0xFF00FF00 | (c & 255) << 16 | c >> 16 & 255);
            }
            Identifier id = Identifier.of("kata", "story/boxy_" + SHEETS.size());
            MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(img));
            return id;
        });
    }

    /** In sixteenths, from where the matrix is. */
    static void draw(Boxy b, MatrixStack m, VertexConsumerProvider to, int light) {
        VertexConsumer v = to.getBuffer(RenderLayer.getEntityCutoutNoCull(sheet(b)));
        Matrix4f all = new Matrix4f();
        Vector3f q = new Vector3f();
        for (Boxy.Part p : b.parts) {
            if (Boxy.hidden(p)) continue;
            all.set(m.peek().getPositionMatrix()).mul(p.now);
            for (Boxy.Box x : p.boxes) for (int s = 0; s < 6; s++) {
                all.transformDirection(q.set(x.out[s * 3], x.out[s * 3 + 1], x.out[s * 3 + 2])).normalize();
                float nx = q.x, ny = q.y, nz = q.z;
                for (int k = 0; k < 4; k++) {
                    int o = (s * 4 + k) * 5;
                    all.transformPosition(q.set(x.at[o], x.at[o + 1], x.at[o + 2]));
                    v.vertex(q.x, q.y, q.z).color(255, 255, 255, 255).texture(x.at[o + 3], x.at[o + 4]).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(nx, ny, nz);
                }
            }
        }
    }

    static int light(Vec3d at) {
        var w = MinecraftClient.getInstance().world;
        return w == null ? 0xF000F0 : WorldRenderer.getLightmapCoordinates(w, BlockPos.ofFloored(at.x, at.y + 0.3, at.z));
    }

    /** The soft dark under something, on the flat; `m` already at the camera's place. */
    static void shadow(MatrixStack m, VertexConsumerProvider to, Vec3d at, float wide, float dark) {
        VertexConsumer v = to.getBuffer(RenderLayer.getEntityShadow(SHADOW));
        Matrix4f p = m.peek().getPositionMatrix();
        int a = (int) (255 * dark);
        for (int k = 0; k < 4; k++) {
            float u = k == 1 || k == 2 ? 1 : 0, w = k > 1 ? 1 : 0;
            v.vertex(p, (float) at.x + (u - .5f) * wide, (float) at.y + .012f, (float) at.z + (w - .5f) * wide).color(255, 255, 255, a).texture(u, w).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
        }
    }
}
