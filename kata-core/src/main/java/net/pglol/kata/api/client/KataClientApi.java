package net.pglol.kata.api.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.pglol.kata.client.Clips;
import net.pglol.kata.client.Fight;
import net.pglol.kata.client.Fluid;
import net.pglol.kata.client.Physique;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;

/**
 * Kata Core's body, open to addons on the client. See net.pglol.kata.api.KataApi for the data side.
 */
public final class KataClientApi {
    private KataClientApi() {}

    private static final List<PoseLayer> LAYERS = new ArrayList<>();

    /** On while somebody's drawn to be looked at in a menu: what they carry isn't drawn, and they don't stand as if they carried it. */
    public static boolean mirror;

    /** Whose weapon isn't to be seen for now, by entity id (their hands are full of something else). */
    public static java.util.function.IntPredicate bare = id -> false;

    /** Add a pose layer (see {@link PoseLayer}). */
    public static void layer(PoseLayer l) {
        LAYERS.add(l);
    }

    /** Kata Core runs the layers (players and bots alike). */
    public static void runLayers(LivingEntity e, float td, Pose out) {
        for (PoseLayer l : LAYERS) {
            try {
                l.pose(e, td, out);
            } catch (Throwable t) {
                // One addon's bad frame never takes the body down with it.
            }
        }
    }

    /** The camera this frame, if it's to be somewhere else than where it was going to be (was: null for Minecraft's own). */
    public interface CameraLayer {
        net.pglol.kata.client.KataCam.Cam camera(float td, net.pglol.kata.client.KataCam.Cam was);
    }

    private static final List<CameraLayer> CAMERAS = new ArrayList<>();

    /** Add a camera (a scene's): asked every frame, last of all. */
    public static void camera(CameraLayer l) {
        CAMERAS.add(l);
    }

    public static net.pglol.kata.client.KataCam.Cam runCamera(float td, net.pglol.kata.client.KataCam.Cam was) {
        for (CameraLayer l : CAMERAS) was = l.camera(td, was);
        return was;
    }

    // ---- a scene's say in what's drawn ----

    /** The number keys, while something's there to be picked with them (told which, 1 on): null whenever nothing is. */
    public static java.util.function.IntConsumer numbers;

    /** Is it you who talks to people (not, in somebody else's party): if not, nobody's offered to be talked to. */
    public static java.util.function.BooleanSupplier talks = () -> true;

    private static final List<java.util.function.Predicate<String>> HUDS = new ArrayList<>();
    private static final List<java.util.function.Predicate<LivingEntity>> UNSEEN = new ArrayList<>();
    private static final List<java.util.function.Supplier<Float>> WIDE = new ArrayList<>();

    /**
     * Keep parts of the HUD off the screen: asked every frame for each part, false hides it. The parts: bars (health, breath), kit (the cross,
     * the style, what's at hand, skills), hold (a grip's own bar), marks (threats, Focus, what a click would do), names (the tags over heads), aim (the crosshair).
     */
    public static void hud(java.util.function.Predicate<String> may) {
        HUDS.add(may);
    }

    public static boolean mayHud(String part) {
        for (var h : HUDS) if (!h.test(part)) return false;
        return true;
    }

    /** Keep bodies out of the picture: asked every frame for each one, true and it isn't drawn. */
    public static void unseen(java.util.function.Predicate<LivingEntity> who) {
        UNSEEN.add(who);
    }

    public static boolean isUnseen(LivingEntity e) {
        for (var u : UNSEEN) if (u.test(e)) return true;
        if (e == net.minecraft.client.MinecraftClient.getInstance().player && net.pglol.kata.client.KataCam.tooNear()) return true;
        return false;
    }

    private static final List<java.util.function.BooleanSupplier> STILL = new ArrayList<>();

    /** A scene has hold of where you look: while it says so, the mouse turns nothing. */
    public static void still(java.util.function.BooleanSupplier when) {
        STILL.add(when);
    }

    public static boolean isStill() {
        for (var s : STILL) if (s.getAsBoolean()) return true;
        return false;
    }

    /** How much wider (over 1) or closer (under 1) the picture is. */
    public static void wide(java.util.function.Supplier<Float> by) {
        WIDE.add(by);
    }

    public static float runWide() {
        float k = 1;
        for (var w : WIDE) k *= w.get();
        return k;
    }

    /** Where somebody's head is: where it lies, if they're laid out. */
    public static net.minecraft.util.math.Vec3d head(LivingEntity e, float td) {
        net.minecraft.util.math.Vec3d lying = net.pglol.kata.client.Ragdoll.headOf(e);
        return lying != null ? lying : e.getLerpedPos(td).add(0, e.getStandingEyeHeight() + (e.isInSneakingPose() ? 0 : Math.max(0, 1.62 * e.getScale() - e.getStandingEyeHeight())), 0);
    }

    /** Play an animation on a body, here only (for something only this player sees). Server: KataApi.play. */
    public static void play(LivingEntity e, String clip) {
        Clips.start(e.getId(), clip);
    }

    public static void stop(LivingEntity e) {
        Clips.stop(e.getId());
    }

    /** A bone part way (w, 0..1) to a shape, as one rotation, the short way round. */
    public static void toward(Pose out, Bone b, float w, float pitch, float yaw, float roll) {
        Fluid.toward(out, b, w, pitch, yaw, roll);
    }

    /**
     * Knock a part of a body: it swings off its pose by about this much (degrees) and comes back on its own
     * spring, the parts hanging off it following. For a power's blast, a weapon's weight, a recoil.
     */
    public static void knock(int entity, Bone b, int axis, float degrees) {
        Physique.knock(entity, b, axis, degrees);
    }

    /** The whole body shoved (model pixels: x left, y down, z back) and coming back. */
    public static void shove(int entity, float x, float y, float z) {
        Physique.shove(entity, x, y, z);
    }

    /** The chest as it's posed: points in it are pixels from the neck (x left, y down, z back), to points of the model. */
    public static org.joml.Matrix4f chest(Pose out) {
        return net.pglol.kata.client.Held.chest(out);
    }

    /** A hand put there (a point in the chest, see chest), the elbow towards `pole`. */
    public static void hand(Pose out, boolean right, org.joml.Vector3f to, float w, org.joml.Vector3f pole) {
        net.pglol.kata.client.Held.hand(out, right, to, w, pole);
    }

    /** A place in the world, as a point of somebody's model (pixels), and back. */
    public static org.joml.Vector3f model(LivingEntity e, float td, net.minecraft.util.math.Vec3d at) {
        return net.pglol.kata.client.Held.model(e, td, at);
    }

    public static net.minecraft.util.math.Vec3d world(LivingEntity e, float td, org.joml.Vector3f at) {
        return net.pglol.kata.client.Held.world(e, td, at);
    }

    /** Your own rank in an ability (0: not learned), as the server last said. */
    public static int myRank(String abilityId) {
        return net.pglol.kata.client.SkillsClient.rank(abilityId);
    }

    /** Your skill points and level, as the server last said. */
    public static int myPoints() {
        return net.pglol.kata.client.SkillsClient.points();
    }

    /** The strike a body is throwing now, or null. */
    public static net.pglol.kata.Fighting.Move strikeOf(LivingEntity e) {
        return Fight.strikeOf(e);
    }

    /** Seconds into the strike a body is throwing now, or -1. */
    public static float strikeTime(LivingEntity e) {
        return Fight.strikeTime(e);
    }
}
