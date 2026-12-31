package net.pglol.katamod.client;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.BasicBakedModel;
import net.minecraft.client.util.ModelIdentifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A street uphill is drawn as one smooth slope: every "..._uN" block's flat top is tilted from N sixteenths up to N + 1 the way it faces. */
final class RampView {
    private RampView() {}

    private static final Pattern NAME = Pattern.compile(".*_u(\\d+)");

    static void init() {
        ModelLoadingPlugin.register(c -> c.modifyModelAfterBake().register((model, ctx) -> {
            ModelIdentifier id = ctx.topLevelId();
            if (model == null || id == null || !id.id().getNamespace().equals("kata") || !id.variant().startsWith("facing=")) return model;
            Matcher m = NAME.matcher(id.id().getPath());
            Direction up = m.matches() ? Direction.byName(id.variant().substring(7)) : null;
            return up == null ? model : tilt(model, Integer.parseInt(m.group(1)), up);
        }));
    }

    private static BakedModel tilt(BakedModel m, int low, Direction up) {
        Random r = Random.create(0);
        List<BakedQuad> all = new ArrayList<>(tilt(m.getQuads(null, null, r), low, up));
        Map<Direction, List<BakedQuad>> faces = new EnumMap<>(Direction.class);
        for (Direction d : Direction.values()) faces.put(d, tilt(m.getQuads(null, d, r), low, up));
        return new BasicBakedModel(all, faces, false, m.isSideLit(), m.hasDepth(), m.getParticleSprite(), m.getTransformation(), m.getOverrides());
    }

    private static List<BakedQuad> tilt(List<BakedQuad> quads, int low, Direction up) {
        List<BakedQuad> out = new ArrayList<>();
        float top = (low + 1) / 16f;
        for (BakedQuad q : quads) {
            int[] v = q.getVertexData().clone();
            for (int i = 0; i < 4; i++) {
                int k = i * (v.length / 4);
                float x = Float.intBitsToFloat(v[k]), y = Float.intBitsToFloat(v[k + 1]), z = Float.intBitsToFloat(v[k + 2]);
                if (y < top - 1e-3) continue;
                float along = switch (up) { case EAST -> x; case WEST -> 1 - x; case SOUTH -> z; default -> 1 - z; };
                v[k + 1] = Float.floatToRawIntBits((low + Math.clamp(along, 0f, 1f)) / 16f);
            }
            out.add(new BakedQuad(v, q.getColorIndex(), q.getFace(), q.getSprite(), q.hasShade()));
        }
        return out;
    }
}
