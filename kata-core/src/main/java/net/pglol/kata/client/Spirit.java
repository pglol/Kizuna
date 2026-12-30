package net.pglol.kata.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.function.Consumer;

/**
 * What's in a body. Kata Core has only the soul itself, which Focus shows sitting in the chest: its forms and colours are
 * here. Letting it out isn't Core's: another mod that has a use for that puts its own in `it`, and Core asks it
 * wherever a body, a strike or Focus would show it. With none, every one of these does nothing.
 */
public class Spirit {
    public static Spirit it = new Spirit();

    /** The forms one takes: a flame, a drop of light, a dark flame, coals, a spark; and the rare ones: a hole, a ring that never closes, a
     *  dragon, a flower, a note with its figure in sand, a flock, black metal standing in spikes. Nobody has a rare one from who they are: it's picked, or given. */
    public static final int BLAZE = 0, SHROUD = 1, NIGHT = 2, CINDER = 3, STORM = 4, VOID = 5, INFINITY = 6, DRAGON = 7, BLOOM = 8, RESONANCE = 9, MURMUR = 10, LODESTONE = 11;
    public static final int COMMON = 5;
    public static final String[] FORMS = {"Blaze", "Shroud", "Night", "Cinder", "Storm", "Void", "Infinity", "Dragon", "Bloom", "Resonance", "Murmur", "Lodestone"};
    public static final String[] COLOURS = {"Gold", "Azure", "Crimson", "Jade", "Violet", "Rose", "Ember", "Pearl", "Aqua", "Venom", "Midnight", "Ink"};
    public static final int[] BODY = {0xC9A812, 0x2F86F0, 0xC81428, 0x18A85A, 0x6A34E0, 0xE84296, 0xEE5520, 0xA9BCD2, 0x0FB8B0, 0x7CC414, 0x2A2F9A, 0x24222C};
    public static final int[] EDGE = {0xFFF99A, 0xE2F6FF, 0xFF8A78, 0xD6FFDC, 0xECDFFF, 0xFFE2F0, 0xFFDE86, 0xFFFFFF, 0xC9FFF4, 0xF0FF9C, 0xA9C4FF, 0xF4F0FF};

    /** The form someone's takes (theirs for good, from who they are, unless something says otherwise). */
    public int form(LivingEntity e) {
        return (int) (Pixels.hash(e.getUuid().getLeastSignificantBits()) * COMMON);
    }

    /** Whether you may let it out in that form (so whether it's there to pick, in Your Look). */
    public boolean may(int form) {
        return false;
    }

    /** The bow's key, every tick: true, once, when it's to be a bow. */
    public boolean tapped(MinecraftClient mc, KeyBinding bow) {
        boolean tap = false;
        while (bow.wasPressed()) tap = mc.currentScreen == null;
        return tap;
    }

    public void tick(MinecraftClient mc) { }

    public void render(MatrixStack ms, VertexConsumerProvider vcp, Vec3d cam, float td) { }

    /** Their body's being drawn (after it, with the model as it stands). */
    public void line(LivingEntity e, PlayerEntityModel<?> model, MatrixStack ms, VertexConsumerProvider vcp) { }

    /** A strike's moving, its end just there; a heavy's being loaded (0..1). */
    public void struck(int id, Vec3d at) { }

    public void swell(int id, float wind) { }

    /** The colour their strikes take from it, or what they'd have been. */
    public int[] tint(int id, int[] rgb) {
        return rgb;
    }

    // ---- for Focus, over the dusk: how far out it is (0..1), and it, drawn again

    public double open(int id) {
        return 0;
    }

    /**
     * How hard it's shining just now, forced out of them all at once (0: it isn't; 1: as hard as anyone strong can; more, for
     * whoever's beyond that). What a Focus open to it sees is flooded with it, the nearer the more.
     */
    public double shine(int id) {
        return 0;
    }

    /** What gets away from someone who hasn't let it out, but can't keep it all in (for Focus only): its form and colour, or null for nobody like that. */
    public int[] leak(int id) {
        return null;
    }

    public void skin(VertexConsumer vc, Matrix4f m, Vec3d cam, LivingEntity e, float td) { }

    public Pixels show(int id, Vec3d[] mid) {
        return null;
    }

    public boolean again(int id, Consumer<Pixels> with, Vec3d[] mid, int[] crest) {
        return false;
    }

    /** In Your Look, behind you. */
    public void preview(DrawContext c, float x, float y, float size, float a) { }
}
