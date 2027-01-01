package net.pglol.katamod.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.pglol.kata.Dummy;
import net.pglol.kata.api.client.Dress;
import net.pglol.katamod.Characters;
import net.pglol.katamod.Folk;
import net.pglol.katamod.wear.Baked;
import net.pglol.katamod.wear.Persona;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Characters as they're seen: each one's skin and solid pieces drawn once from who they are (see wear.Persona), and kept. */
public final class WearView {
    private WearView() {}

    private static final int MOST = 160;
    /** By what they look like (as json, or a town person's look): drawn. Those not seen for longest go first. */
    private static final Map<String, Dress> DRAWN = new LinkedHashMap<>(64, 0.75f, true);
    private static final Map<Integer, String> WHO = new HashMap<>();
    private static int made;

    /** You, as a screen has you for the moment (trying something on); null: as you are. */
    public static Persona trying;
    private static String tried = "";
    private static Persona triedAs;

    /** Who you're playing, or null. */
    public static Persona mine() {
        var me = MinecraftClient.getInstance().player;
        String j = me == null ? null : WHO.get(me.getId());
        return j == null ? null : Characters.read(j);
    }

    /** What's being tried on has changed (call it after altering the same Persona). */
    public static void touch() {
        triedAs = null;
    }

    static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Characters.PersonaOf.ID, (m, ctx) -> {
            if (m.json().isEmpty()) WHO.remove(m.entity());
            else {
                WHO.put(m.entity(), m.json());
                if (ctx.player() != null && m.entity() == ctx.player().getId()) BusRide.riding(m.json()); // (who's on the way here, next time)
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> {
            WHO.clear();
            trying = null;
        });
        Dress.dresser = WearView::of;
    }

    private static Dress of(LivingEntity e) {
        if (e instanceof PlayerEntity) {
            if (trying != null && e == MinecraftClient.getInstance().player) {
                if (triedAs != trying) {
                    tried = Characters.json(trying);
                    triedAs = trying;
                }
                return dress(tried, trying);
            }
            String j = WHO.get(e.getId());
            return j == null ? null : dress(j, null);
        }
        String as = WHO.get(e.getId()); // (somebody in a scene, dressed as a character is: see Cast)
        if (as != null) return dress(as, null);
        if (e instanceof Dummy d && d.look() != 0) {
            String k = "look" + d.look();
            Dress g = DRAWN.get(k);
            if (g != null) return g;
            Persona p = Folk.persona(d.look());
            return p == null ? null : dress(k, p);
        }
        return null;
    }

    private static Dress dress(String key, Persona p) {
        Dress g = DRAWN.get(key);
        if (g != null) return g;
        if (p == null) p = Characters.read(key);
        if (p == null) return null;
        Baked b = new Baked(p.paint());
        int n = made++;
        var tm = MinecraftClient.getInstance().getTextureManager();
        Identifier skin = Identifier.of("kata", "worn/skin_" + n), sheet = Identifier.of("kata", "worn/sheet_" + n);
        tm.registerTexture(skin, new NativeImageBackedTexture(picture(b.skin, 128)));
        tm.registerTexture(sheet, new NativeImageBackedTexture(picture(b.sheet, Baked.SHEET)));
        List<Dress.Piece> pieces = new ArrayList<>();
        for (Baked.Mesh m : b.meshes) pieces.add(new Dress.Piece(Dress.Limb.values()[m.limb().ordinal()], m.corners(), m.normals(), m.hang(), m.hx(), m.hy(), m.hz(), m.small(), m.when()));
        float[] k = Persona.BUILD[Math.floorMod(p.build, Persona.BUILD.length)];
        DRAWN.put(key, g = new Dress(skin, sheet, new Dress.Build(k[0], k[1], k[2], k[3], k[4], k[5]), pieces));
        if (DRAWN.size() > MOST) {
            var it = DRAWN.entrySet().iterator();
            Dress old = it.next().getValue();
            it.remove();
            tm.destroyTexture(old.skin());
            tm.destroyTexture(old.sheet());
        }
        return g;
    }

    private static NativeImage picture(int[] argb, int w) {
        NativeImage img = new NativeImage(w, argb.length / w, true);
        for (int i = 0; i < argb.length; i++) {
            int c = argb[i];
            img.setColor(i % w, i / w, c & 0xFF00FF00 | (c & 255) << 16 | c >> 16 & 255);
        }
        return img;
    }
}
