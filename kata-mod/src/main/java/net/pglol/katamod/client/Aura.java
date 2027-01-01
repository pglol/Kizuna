package net.pglol.katamod.client;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.client.Contact;
import net.pglol.kata.client.Dissolve;
import net.pglol.kata.client.Edge;
import net.pglol.kata.client.Focus;
import net.pglol.kata.client.Fx;
import net.pglol.kata.client.Hitbox;
import net.pglol.kata.client.ImpactFrames;
import net.pglol.kata.client.Look;
import net.pglol.kata.client.Pixels;
import net.pglol.kata.client.Ragdoll;
import net.pglol.kata.client.Spirit;
import net.pglol.kata.client.Wind;
import net.pglol.katamod.Auras;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

/**
 * Aura: the soul in a chest let out over the whole body. Nobody has one by default: an op gives a player the styles they
 * may use (see Auras), and until then the key does nothing here and says nothing. Nine styles and twelve colours, a player's
 * own pick among what they've been given (see Look). Built of pixels the size of a skin's (see Pixels), and one with the body: the skin itself
 * lights from the chest outward, on the model exactly as it's drawn, and the rest rises out of that. Each style is another way the same
 * energy might look to someone who could see it: flame off every part, water held close, black reaching growth, embers under the skin, lightning
 * looking for somewhere to go. It gives with the way they move, goes to the limb as they strike, and gives their strikes its colour.
 */
public final class Aura extends Spirit {
    private Aura() {}

    static final String[] STYLES = FORMS;

    private static final Identifier SHEET = Identifier.of("kata", "textures/fx/aura.png");
    private static final int FRAMES = 16;
    private static final float CELL = 3.75f, FPS = 14;

    static final class Lit {
        boolean on;
        long since;
        /** How much of it shows, eased; how loaded a heavy is; which way it's blown (blocks). */
        float level, swell, wantSwell;
        Vec3d at, blow = Vec3d.ZERO;
        long frame;
        /** What's floating off it (or the skin of water round it), and where it was let go from last. */
        int kind = -1;
        Vec3d[] rings, going;
        long drawn;
        /** Its pixels, filled again every frame, and how they're drawn (so Focus can draw them again over the dusk). */
        /** Flat out (0..1, eased) and which way: every one of them has another shape altogether then. */
        double run;
        long jolted;
        /** It lets go of some of it, now and then, never on the beat: when last, when next, how many times; whether they're on the ground. */
        long kickAt, nextKick;
        int kicks;
        boolean floor;
        /** Still being pushed out, for how long, how hard it's going (0..1), and each breath of it that's gone out of the chest since. */
        boolean pushing, holding, broke;
        double pushed, push, flow, hold;
        /** Held out (not a burst): for how long. How bright it is with it just now (0..1: the rupture, dying down), and how near to going (0..1). */
        double wild, flash, boil;
        /** Not let out: only what gets away from somebody with too much of it (below 1: how much). */
        double leak = 1, leaks = 1;
        /** Bursting: it's being forced out of them (0..1, eased), and for how long it has been. */
        double burst, gale;
        /** Their own model as it was last drawn (in the world), a face at a time, and its parts as boxes. */
        final java.util.List<Face> faces = new java.util.ArrayList<>();
        java.util.List<Hitbox.Box> boxes;
        long seen;
        /** The aura on its way out of the chest, and what goes on round them as it comes (see arrive). */
        Pixels out, show, parted;
        final java.util.ArrayList<Bolt> bolts = new java.util.ArrayList<>();
        final long[] beats = new long[6];
        /** How far it has come out of the flame in the chest (0..1): what Focus shows of it opening and closing. */
        double open;
        /** The dragon: how much of it is out of the chest (0..1), and how far it's gone round them. */
        double under, coil, wound, born = -1e9, home = 1e9;
        boolean loosed;
        /** What a fight has stirred up in it (AuraFight), and the hands and feet that are carrying it, as they are just now. */
        final AuraFight.Stirred fight = new AuraFight.Stirred();
        final Vec3d[][] used = new Vec3d[4][];
        /** Kotodama: how many times it's been turned on, when last, and what for. */
        long note, noteAt, noteFor;
        /** Which way they're facing, level (Oni). */
        Vec3d face = new Vec3d(0, 0, 1);
        /** A strike: how much of it has gone to the limb (0..1, eased up fast and down slowly), which limb's end, when last. */
        double hit;
        int end = Ragdoll.RH;
        long struck;
        Vec3d[] limb;
        /** Which way they're going, up and down as well as along, and (with `run`, how much it shows) what's across that, level; `going`: the two, eased. */
        Vec3d heading = new Vec3d(1, 0, 0), across = new Vec3d(0, 0, 1), going3 = Vec3d.ZERO;
        Pixels px;
        Vec3d mid;
        int crest;
        /** What's come loose of it, and what that's done where it landed. */
        final AuraReach.Loose loose = new AuraReach.Loose();
    }

    private static final Map<Integer, Lit> LIT = new HashMap<>();
    /** Your Look's own: what it's drawn into, and nobody in particular wearing it. */
    private static final Pixels SHOWN = new Pixels(Pixels.FINE);
    static final Lit MODEL = new Lit();
    private static final java.util.List<Hitbox.Box> STOOD = java.util.List.of(part(0, 1.08, 0.25, 0.35), part(-0.37, 1.08, 0.12, 0.35), part(0.37, 1.08, 0.12, 0.35), part(-0.125, 0.37, 0.12, 0.35), part(0.125, 0.37, 0.12, 0.35));

    private static Hitbox.Box part(double x, double y, double wide, double tall) {
        return new Hitbox.Box(net.pglol.kata.Fighting.Part.TORSO, new Vec3d(x, y, 0), new Vec3d(1, 0, 0), new Vec3d(0, 1, 0), new Vec3d(0, 0, 1), wide, tall, 0.125);
    }

    /** Its own key for whoever wants one (none to begin with); otherwise the bow's, held. */
    private static KeyBinding key;
    private static long holding;
    /** The floors it has been let out on, and their colour. */

    /** Which styles this server's ops have given you (a bit each), and who's wearing which. */
    private static int mayUse;
    private static final Map<Integer, Integer> WEARS = new HashMap<>();
    /** How strong the server says each one's is (1: as strong as anyone strong). */
    private static final Map<Integer, Float> POWER = new HashMap<>();
    /** The colours of those who never picked one: the server says. */
    private static final Map<Integer, Integer> TINTS = new HashMap<>();

    static void init() {
        it = new Aura();
        ClientPlayNetworking.registerGlobalReceiver(Auras.May.ID, (p, ctx) -> mayUse = p.styles());
        ClientPlayNetworking.registerGlobalReceiver(Auras.Of.ID, (p, ctx) -> {
            if (WEARS.size() > 512) WEARS.clear();
            WEARS.put(p.entity(), p.style());
            if (POWER.size() > 512) POWER.clear();
            POWER.put(p.entity(), p.power());
            if (p.tint() < 0) TINTS.remove(p.entity());
            else TINTS.put(p.entity(), p.tint());
            // (your own, you've already seen; unless it was refused, or taken off you)
            MinecraftClient mc = ctx.client();
            if (mc.player == null || mc.player.getId() != p.entity() || p.on() == 0) heard(p.entity(), p.on());
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> {
            mayUse = 0;
            WEARS.clear();
            POWER.clear();
            TINTS.clear();
        });
        ClientCommandRegistrationCallback.EVENT.register((d, reg) -> d.register(ClientCommandManager.literal("aura").requires(c -> mayUse != 0)
            .then(ClientCommandManager.argument("look", com.mojang.brigadier.arguments.StringArgumentType.word())
                .suggests((c, b) -> {
                    for (int i = 0; i < FORMS.length; i++) if (it.may(i)) b.suggest(FORMS[i].toLowerCase());
                    for (String n : COLOURS) b.suggest(n.toLowerCase());
                    return b.buildFuture();
                })
                .executes(c -> {
                    String n = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "look");
                    for (int part : new int[] {Look.AURA, Look.TINT}) for (int i = 0; i < Look.kinds(part); i++) if (Look.name(part, i).equalsIgnoreCase(n) && (part == Look.TINT || it.may(i))) {
                        Look.pick(part, i);
                        c.getSource().sendFeedback(net.minecraft.text.Text.literal("Aura: " + Look.name(part, i)));
                        return 1;
                    }
                    c.getSource().sendError(net.minecraft.text.Text.literal("Not one of yours."));
                    return 0;
                }))));
        key = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.kata.aura", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "category.kata"));
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (mc.player == null) {
            LIT.clear();
            return;
        }
        boolean mine = on(mc.player.getId());
        while (key.wasPressed()) if (mc.currentScreen == null) mine = begin(mc, key);
        pushes(mc);
        if (mine && mayUse != 0 && told != mine()) { // (another picked while it's out)
            told = mine();
            tell(held != null && doing > 1 ? doing : 1);
        }
        if (mine && (!mc.player.isAlive() || mayUse == 0)) { // (it goes out with them)
            heard(mc.player.getId(), 0);
            tell(0);
        }
    }

    @Override
    public boolean may(int style) {
        return (mayUse >> style & 1) != 0;
    }

    /** Your own: what you've picked, if it's one of yours; else the first that is. */
    private static int mine() {
        int k = Look.mine(Look.AURA);
        if (it.may(k)) return k;
        for (int i = 0; i < FORMS.length; i++) if (it.may(i)) return i;
        return -1;
    }

    @Override
    public int form(LivingEntity e) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int k = mc.player != null && mc.player.getId() == e.getId() ? mine() : WEARS.getOrDefault(e.getId(), -1);
        return k < 0 ? super.form(e) : k;
    }

    private static void tell(int on) {
        if (ClientPlayNetworking.canSend(Auras.Let.ID)) ClientPlayNetworking.send(new Auras.Let(on, Math.max(0, mine())));
    }

    private static boolean toggle(MinecraftClient mc) {
        if (mayUse == 0) return false;
        boolean on = !on(mc.player.getId()) && !mc.player.isSpectator();
        heard(mc.player.getId(), on ? 1 : 0);
        told = mine();
        tell(on ? 1 : 0);
        return on;
    }

    private static int told;
    /** The key it's being held out with (null: none), what that's doing (0 nothing yet, 3 held: wilder, 2 bursting, 1 done), and whether this one's burst is spent. */
    private static KeyBinding held;
    private static int doing;
    private static boolean spent;

    /** How long the way out takes: a burst asked for before that waits for it (s). */
    private static final double OUT = 0.95;

    /**
     * The key kept down after it's out: it stays wild a while, then calms by itself. The run key with it, then or any time
     * later: it boils up and ruptures, for as long as both are held. Once for each time it's let out.
     */
    private static void pushes(MinecraftClient mc) {
        if (held == null) return;
        int me = mc.player.getId();
        boolean out = on(me), run = mc.options.sprintKey.isPressed();
        if (!held.isPressed() || !out) {
            if (out && doing > 1) push(mc, 1);
            if (doing == 2) spent = true;
            held = null;
            doing = 0;
            return;
        }
        double s = (net.pglol.kata.client.Clock.now() - LIT.get(me).since) / 1e9;
        if (doing == 2 && !run) {
            spent = true;
            doing = 1;
            push(mc, 1);
        } else if (doing != 2 && run && !spent && s > OUT) {
            doing = 2;
            push(mc, 2);
        } else if (doing == 0 && s > 0.22) {
            doing = 3;
            push(mc, 3);
        }
    }

    /** The aura's key, whichever it is, has been held long enough: out, or away; or, with the run key and it out already, let go of all at once. */
    private static boolean begin(MinecraftClient mc, KeyBinding with) {
        held = null;
        if (on(mc.player.getId()) && mc.options.sprintKey.isPressed()) {
            held = with;
            doing = 1; // (pushes sees to it; spent already, nothing: but it isn't put away for the asking)
            return true;
        }
        if (!toggle(mc)) return false;
        spent = false;
        doing = 0;
        held = with;
        return true;
    }

    private static void push(MinecraftClient mc, int a) {
        heard(mc.player.getId(), a);
        tell(a);
    }

    /** The bow's key, every tick: let go quickly it's a bow (true, once); held, it's the aura. */
    @Override
    public boolean tapped(MinecraftClient mc, KeyBinding bow) {
        while (bow.wasPressed()) if (mc.currentScreen == null && holding == 0) holding = net.pglol.kata.client.Clock.now();
        if (holding == 0) return false;
        long held = holding < 0 ? 0 : net.pglol.kata.client.Clock.now() - holding;
        if (holding > 0 && bow.isPressed() && held > 280_000_000L) {
            holding = -1; // (done; nothing more till it's let go)
            begin(mc, bow);
        }
        if (bow.isPressed()) return false;
        boolean tap = holding > 0 && mc.currentScreen == null;
        holding = 0;
        return tap;
    }

    static void heard(int entity, int a) {
        if (LIT.size() > 256) LIT.clear();
        Lit l = LIT.computeIfAbsent(entity, k -> new Lit());
        l.pushing = a == 2;
        l.holding = a == 3;
        l.leak = a == 4 ? 0.22 : a == 5 ? 0.42 : 1;
        if (l.on == (a != 0)) return;
        l.on = a != 0;
        l.since = net.pglol.kata.client.Clock.now();
    }

    static boolean on(int id) {
        Lit l = LIT.get(id);
        return l != null && l.on;
    }

    /** A heavy being loaded: the aura draws up with it. */
    @Override
    public void swell(int id, float wind) {
        Lit l = LIT.get(id);
        if (l == null) return;
        l.wantSwell = wind;
        if (wind > 0.5) l.fight.loaded = net.pglol.kata.client.Clock.now();
    }

    /** The colour their strikes take from it, or what they'd have been. */
    @Override
    public int[] tint(int id, int[] rgb) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!on(id) || LIT.get(id).leak < 1 || mc.world == null || !(mc.world.getEntityById(id) instanceof LivingEntity e)) return rgb;
        int c = BODY[colour(e)];
        return new int[] {c >> 16 & 255, c >> 8 & 255, c & 255};
    }

    private static int colour(LivingEntity e) {
        return MathHelper.clamp(TINTS.containsKey(e.getId()) ? TINTS.get(e.getId()) : Look.of(e, Look.TINT), 0, BODY.length - 1);
    }

    /** One face of the model: its corners, each pushed out to clear the outer layer of the skin, which part it's on, and which face of it. */
    private record Face(Vec3d[] p, Vec3d n, int part, int which) { }

    /** Takes the faces a part draws. */
    private static class Take implements VertexConsumer {
        final java.util.List<Vec3d[]> quads = new java.util.ArrayList<>();
        final java.util.List<Vec3d> normals = new java.util.ArrayList<>();
        private Vec3d[] four = new Vec3d[4];
        private int at;

        @Override
        public void vertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
            four[at++] = new Vec3d(x, y, z);
            if (at < 4) return;
            at = 0;
            quads.add(four);
            normals.add(new Vec3d(nx, ny, nz).normalize());
            four = new Vec3d[4];
        }

        @Override public VertexConsumer vertex(float x, float y, float z) { return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer texture(float u, float v) { return this; }
        @Override public VertexConsumer overlay(int u, int v) { return this; }
        @Override public VertexConsumer light(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
    }

    private static Vec3d middle(Vec3d[] q) {
        return q[0].add(q[1]).add(q[2]).add(q[3]).multiply(0.25);
    }

    /** Remember them as they're being drawn: what burns on them has to sit on that, not on the boxes they're hit by. */
    private static void see(LivingEntity e, Lit l, PlayerEntityModel<?> model, MatrixStack ms) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Vec3d cam = mc.gameRenderer.getCamera().getPos();
        double big = e.getHeight() / 1.8;
        var parts = new net.minecraft.client.model.ModelPart[] {model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
        java.util.List<Face> faces = new java.util.ArrayList<>();
        java.util.List<Hitbox.Box> boxes = new java.util.ArrayList<>();
        for (int n = 0; n < parts.length; n++) {
            Take take = new Take();
            parts[n].render(ms, take, 0xF000F0, OverlayTexture.DEFAULT_UV, -1);
            var quads = take.quads;
            if (quads.size() < 6) return;
            Vec3d top = middle(quads.get(0)), end = middle(quads.get(1));
            if (n == 0 && top.add(cam).distanceTo(e.getPos()) > 4 * big) return; // (drawn somewhere else: a menu)
            // Where it bends: the corners that are on neither end.
            Vec3d bend = Vec3d.ZERO;
            int many = 0;
            for (int i = 2; i < quads.size(); i++) for (Vec3d p : quads.get(i)) {
                boolean cap = false;
                for (int q = 0; q < 2; q++) for (Vec3d o : quads.get(q)) cap |= o.squaredDistanceTo(p) < 1e-6;
                if (cap) continue;
                bend = bend.add(p);
                many++;
            }
            bend = many == 0 ? top.add(end).multiply(0.5) : bend.multiply(1.0 / many);
            var part = n == 0 ? net.pglol.kata.Fighting.Part.HEAD : n == 1 ? net.pglol.kata.Fighting.Part.TORSO : n < 4 ? net.pglol.kata.Fighting.Part.ARM : net.pglol.kata.Fighting.Part.LEG;
            if (n < 2) boxes.add(box(part, end, top, quads.get(0), cam));
            else {
                boxes.add(box(part, top, bend, quads.get(0), cam));
                boxes.add(box(part, bend, end, quads.get(1), cam));
            }
            // Corners that meet are pushed out together, so the lit skin stays shut however they're bent.
            double off = (n == 0 ? 0.037 : 0.021) * big;
            for (int i = 0; i < quads.size(); i++) {
                Vec3d[] q = quads.get(i), o = new Vec3d[4];
                for (int k = 0; k < 4; k++) {
                    Vec3d d = Vec3d.ZERO;
                    java.util.List<Vec3d> had = new java.util.ArrayList<>(3);
                    for (int j = 0; j < quads.size(); j++) for (Vec3d p : quads.get(j)) if (p.squaredDistanceTo(q[k]) < 1e-6) {
                        Vec3d m = take.normals.get(j);
                        boolean same = false;
                        for (Vec3d h : had) same |= h.dotProduct(m) > 0.85;
                        if (same) continue;
                        had.add(m);
                        d = d.add(m);
                    }
                    o[k] = q[k].add(cam).add(d.multiply(off));
                }
                faces.add(new Face(o, take.normals.get(i), n, i));
            }
        }
        l.faces.clear();
        l.faces.addAll(faces);
        l.boxes = boxes;
        l.seen = net.pglol.kata.client.Clock.now();
    }

    private static Hitbox.Box box(net.pglol.kata.Fighting.Part part, Vec3d from, Vec3d to, Vec3d[] cap, Vec3d cam) {
        Vec3d along = to.subtract(from), one = cap[1].subtract(cap[0]), two = cap[2].subtract(cap[1]);
        double len = Math.max(1e-4, along.length());
        Vec3d ay = along.multiply(1 / len), ax = one.subtract(ay.multiply(one.dotProduct(ay))).normalize(), az = ax.crossProduct(ay);
        if (az.dotProduct(two) < 0) az = az.multiply(-1); // (toward the front of them)
        return new Hitbox.Box(part, from.add(to).multiply(0.5).add(cam), ax, ay, az, one.length() / 2, len / 2, two.length() / 2);
    }

    /** Their parts, as they're drawn if they are, or as they stand. */
    private static java.util.List<Hitbox.Box> body(LivingEntity e, Lit l, float td) {
        return l.boxes != null && net.pglol.kata.client.Clock.now() - l.seen < 60_000_000L ? l.boxes : Hitbox.of(e, td);
    }

    /** The line round the body itself, while it's out. */
    @Override
    public void line(LivingEntity e, PlayerEntityModel<?> model, MatrixStack ms, VertexConsumerProvider vcp) {
        Lit l = LIT.get(e.getId());
        if (l == null) return;
        see(e, l, model, ms);
        if (l.level < 0.012f) return;
        int style = it.form(e), c = colour(e);
        float wide = (style == SHROUD || style == VOID ? 0.015f : 0.01f) * (0.55f + 0.45f * l.level) * (1 + 0.6f * l.swell), k = MathHelper.clamp((l.level - 0.012f) / 0.7f, 0, 1);
        int seen = Math.round(255 * k * k * (3 - 2 * k)); // (it fades, all of it together: never thinner and thinner, then gone)
        if (seen < 2) return;
        Edge.round(vcp, wide, seen << 24 | 0xFFFFFF & (style == NIGHT ? mix(EDGE[c], BODY[c], 0.5f) : EDGE[c]), style == STORM ? 0.7f : 0.3f, null, vc -> model.render(ms, vc, 0xF000F0, OverlayTexture.DEFAULT_UV, -1));
    }

    @Override
    public void render(MatrixStack ms, VertexConsumerProvider vcp, Vec3d cam, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || LIT.isEmpty()) return;
        long now = net.pglol.kata.client.Clock.now();
        LIT.entrySet().removeIf(x -> !x.getValue().on && x.getValue().level < 0.01f && now - x.getValue().since > 1_000_000_000L);
        for (var it : LIT.entrySet()) {
            Lit l = it.getValue();
            if (!(mc.world.getEntityById(it.getKey()) instanceof LivingEntity e)) continue;
            float dt = l.frame == 0 ? 0 : MathHelper.clamp((now - l.frame) / 1e9f, 0, 0.1f);
            l.frame = now;
            boolean here = l.on && e.isAlive() && !e.isInvisible() && !e.isSpectator() && !Fx.vanished(e) && !Dissolve.hiding(e.getId());
            // (first it's all drawn in; then it goes)
            l.leaks += (l.leak - l.leaks) * (1 - Math.exp(-dt * 2));
            boolean shows = here && (now - l.since) / 1e9 > GATHER;
            if (shows && l.jolted != l.since) {
                // (it's felt as it goes, by them and by anyone stood close)
                l.jolted = l.since;
                double near = e == mc.player ? 1 : 1 - e.distanceTo(mc.player) / 9;
                if (l.leak == 1 && now - l.since < 1_000_000_000L && near > 0) ImpactFrames.jolt(0.3f, -1, (float) (2.1 * near));
            }
            l.level += ((shows ? 1 : 0) - l.level) * (1 - (float) Math.exp(-dt * (shows ? 11 : 3.2)));
            l.open = MathHelper.clamp(l.open + (shows ? 1.7 : -1.6) * dt, 0, 1);
            AuraForms.fly(l, here, dt, Math.toRadians(e.bodyYaw + 90));
            AuraFight.tick(l, dt, now);
            AuraKin.note(l, now);
            for (int i = 0; i < 4; i++) l.used[i] = l.fight.heat[i] > 0.1 ? limb(e.getId(), AuraFight.ENDS[i]) : null;
            l.swell += (Math.max(l.wantSwell, 0.5f * (float) l.fight.charge) - l.swell) * (1 - (float) Math.exp(-dt * 8));
            l.wantSwell = 0;
            // Pushed: one long build, each kind at its own pace, till they let go (see pour).
            l.pushed = l.on && l.pushing ? l.pushed + dt : 0;
            if (l.pushed <= 0) l.broke = false;
            int kind = Math.min(STYLES.length - 1, Spirit.it.form(e));
            double p = l.pushed, hard = 0, quick = 3, breath = 0, breaks = 99;
            // It gathers, each kind its own way; it breaks loose; and from then on it's forced out of them, and doesn't tire.
            if (p > 0) switch (kind) {
                case BLAZE -> { // (climbs, and roars)
                    breaks = 0.45;
                    hard = p < breaks ? 0.35 + p : 0.82 + 0.07 * Math.sin(p * 23) + 0.08 * Math.sin(p * 5);
                    quick = 7;
                }
                case SHROUD -> { // (draws back, and comes in; and in again)
                    breaks = 0.6;
                    hard = p < breaks ? 0.15 : 0.7 + 0.28 * Math.sin(p * 4.2);
                    quick = 6;
                }
                case NIGHT -> { // (nearly nothing; then all at once)
                    breaks = 0.85;
                    hard = p < breaks ? 0.1 + 0.2 * p : 1;
                    quick = p > breaks ? 30 : 3;
                }
                case CINDER -> { // (a long breath in, down to the chest; and out, and out)
                    breaks = 0.8;
                    breath = p < breaks ? 1 : 0;
                    hard = p < breaks ? 0 : 0.85 + 0.1 * Math.sin(p * 1.7);
                    quick = 9;
                }
                case VOID -> { // (everything stops; it all goes in; it opens)
                    breaks = 0.75;
                    breath = p < breaks ? 1 : 0;
                    hard = p < breaks ? 0 : 0.9 + 0.1 * Math.sin(p * 2.2);
                    quick = 20;
                }
                case INFINITY -> { // (a step at a time)
                    breaks = 0.5;
                    hard = p < breaks ? 0.5 * Math.floor(p * 6) / 3 : 1 - 0.18 * (p * 1.7 - Math.floor(p * 1.7));
                    quick = 14;
                }
                case KOTODAMA -> { // (a word, and a word, and then all of it)
                    breaks = 0.6;
                    hard = p < breaks ? 0.25 + 0.25 * Math.abs(Math.sin(p * 21)) : 1 - 0.3 * (p / 0.42 - Math.floor(p / 0.42));
                    quick = 18;
                }
                case MURMUR -> { // (drawn in close, all of them; and out)
                    breaks = 0.65;
                    breath = p < breaks ? 0.7 : 0;
                    hard = p < breaks ? 0.1 : 0.85 + 0.15 * Math.sin(p * 2.3);
                    quick = 7;
                }
                case ONI -> { // (it strains, and strains; and it stands up)
                    breaks = 0.55;
                    hard = p < breaks ? 0.2 + 1.2 * p : 0.85 + 0.15 * Math.sin(p * 9);
                    quick = 12;
                }
                case DRAGON, BLOOM -> {
                    breaks = 0.5;
                    hard = p < breaks ? 0.3 + p : 0.86 + 0.12 * Math.sin(p * (kind == DRAGON ? 3.1 : 1.9));
                    quick = 8;
                }
                default -> { // (stutters, longer and longer, till it breaks loose; and never quite lies down)
                    breaks = 0.8;
                    double beat = hash((long) (p * 6.5) * 31 + l.since / 1000);
                    hard = p < breaks ? (beat < 0.3 + 0.6 * p ? 0.3 + 0.4 * p : 0.08) : beat < 0.75 ? 1 : 0.7;
                    quick = 24;
                }
            }
            boolean bursting = p > breaks;
            // Only held: a couple of seconds of it wilder than it'll be, each kind in its own way; then it calms, held or not.
            l.wild = l.on && l.holding ? l.wild + dt : 0;
            if (l.wild > 0 && p <= 0) {
                double w = l.wild, up = Math.min(1, w / 0.45), down = MathHelper.clamp((w - 1.9) / 1.7, 0, 1), much = up * (1 - down * down * (3 - 2 * down));
                hard = much * switch (kind) {
                    case BLAZE -> 0.6 + 0.08 * Math.sin(w * 21) + 0.1 * Math.sin(w * 6);
                    case SHROUD -> 0.48 + 0.24 * Math.sin(w * 4.2);
                    case NIGHT -> 0.35 + 0.3 * thump(w % 0.9);
                    case CINDER -> 0.5 + 0.12 * Math.sin(w * 2.1);
                    case STORM -> hash((long) (w * 7) * 31 + l.since / 1000) < 0.6 ? 0.72 : 0.25;
                    default -> 0.6 + 0.1 * Math.sin(w * 2.6);
                };
                quick = kind == STORM ? 22 : 6;
            }
            l.boil = p > 0 && !bursting ? Math.min(1, p / breaks) : l.boil * Math.exp(-dt * 9);
            l.flash += ((bursting ? 0.42 : 0) - l.flash) * (1 - Math.exp(-dt * (bursting ? 2.4 : 3.5)));
            if (l.boil > 0.05 && !bursting && mc.player != null) {
                double close = e == mc.player ? 1 : 1 - e.distanceTo(mc.player) / FELT;
                if (close > 0) ImpactFrames.tremble((float) (0.5 * close * l.boil * l.boil));
            }
            l.burst += ((bursting ? 1 : 0) - l.burst) * (1 - Math.exp(-dt * (bursting ? 12 : 6)));
            l.gale = l.burst > 0.03 ? l.gale + dt : 0;
            // It presses on whoever's near: the air shivers, and there's an unease to it, for as long as it goes on.
            if (l.burst > 0.03 && mc.player != null) {
                double close = e == mc.player ? 0.75 : MathHelper.clamp(1.15 - e.distanceTo(mc.player) / FELT, 0, 1);
                if (close > 0) {
                    ImpactFrames.tremble((float) (close * l.burst * (0.75 + 0.25 * l.push)));
                    if (close * l.burst > unease) {
                        unease = (float) (close * l.burst);
                        uneasy = BODY[colour(e)];
                    }
                }
            }
            l.push += (hard - l.push) * (1 - Math.exp(-dt * (p > 0 ? quick : 3.2)));
            l.hold += (breath - l.hold) * (1 - Math.exp(-dt * (breath > 0 ? 3 : 16)));
            l.flow = l.push > 0.02 || p > 0 || l.wild > 0 ? l.flow + dt : 0;
            if (p > breaks && !l.broke) {
                l.broke = true;
                l.flash = 1;
                double near = e == mc.player ? 1 : 1 - e.distanceTo(mc.player) / 9;
                if (near > 0) ImpactFrames.jolt(kind == NIGHT ? 0.8f : -0.4f, -0.9f, (float) (3.4 * near));
            }
            l.floor = e.isOnGround();
            if (!here || l.level < 0.9f || p > 0 && p < breaks && breaks < 99) l.nextKick = Math.max(l.nextKick, now + 500_000_000L);
            else if (now > l.nextKick && kind != STORM) {
                l.kickAt = now;
                l.kicks++;
                double wait = (0.8 + 2.4 * hash(l.kicks * 911L + e.getId())) * (kind == SHROUD ? 1.25 : kind == NIGHT ? 1.1 : 1) * (p > 0 ? 0.35 : 1);
                l.nextKick = now + (long) (Math.max(wait, 0.75) * 1e9);
            }
            Vec3d at = Wind.body(e, td);
            if (l.at != null && dt > 0) {
                Vec3d v = at.subtract(l.at).multiply(1 / dt);
                double fast = v.horizontalLength();
                // On the floor it's a run that draws it out; off it, any going at all, whichever way that is: up, down or along.
                double all = v.length();
                Vec3d go = Vec3d.ZERO;
                if (all < 70) {
                    if (e.isOnGround() || e.hasVehicle()) go = fast > 4.6 && e.isSprinting() ? new Vec3d(v.x / fast, 0, v.z / fast) : go;
                    else go = v.multiply(MathHelper.clamp((all - 2) / 4.5, 0, 1) / Math.max(1e-6, all));
                }
                // (turned over at the top of a jump, it goes through nothing on the way)
                l.going3 = l.going3.lerp(go, 1 - Math.exp(-dt * (go.lengthSquared() > l.going3.lengthSquared() ? 9 : 6)));
                l.run = Math.min(1, l.going3.length());
                if (l.run > 0.01) l.heading = l.going3.normalize();
                double level = l.heading.horizontalLength();
                if (level > 0.2) l.across = l.across.lerp(new Vec3d(-l.heading.z / level, 0, l.heading.x / level), 1 - Math.exp(-dt * 16));
                l.across = l.across.lengthSquared() < 0.01 ? new Vec3d(-l.heading.z, 0, l.heading.x) : l.across;
                l.across = l.across.subtract(l.heading.multiply(l.across.dotProduct(l.heading))).normalize();
                if (v.lengthSquared() < 1600) l.blow = l.blow.lerp(v.multiply(-0.11), 1 - Math.exp(-dt * 7));
            }
            l.at = at;
            l.under = l.floor || l.run < 0.02 ? 0 : room(e, at);
            boolean striking = now - l.struck < 90_000_000L;
            l.hit += ((striking ? 1 : 0) - l.hit) * (1 - Math.exp(-dt * (striking ? 20 : 4.2)));
            l.limb = l.hit < 0.02 ? null : limb(e.getId(), l.end);
            if (l.level < 0.02f && !(here && now - l.since < 1_400_000_000L) || at.squaredDistanceTo(cam) > (l.burst > 0.03 ? 190 * 190 : 80 * 80)) continue;
            draw(ms, vcp, cam, e, l, at, now, e == mc.player);
        }
    }

    /** How far under their feet the floor is (blocks, 6 at most): off it, there's that much further down for all of this to go. */
    private static double room(LivingEntity e, Vec3d at) {
        var hit = e.getWorld().raycast(new net.minecraft.world.RaycastContext(at.add(0, 0.1, 0), at.add(0, -6, 0), net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.NONE, e));
        return hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS ? 6 : Math.max(0, at.y - hit.getPos().y);
    }

    /** What's over and under the way they're going (straight up, if that's level). */
    static Vec3d over(Lit l) {
        return l.across.crossProduct(l.heading);
    }

    /** How far behind the middle of them that is (from the feet), going the way they are: up and down there's more of them to be behind. */
    static double rear(Lit l, double x, double y, double z, double big) {
        double r = -(x * l.heading.x + (y - 0.95 * big) * l.heading.y + z * l.heading.z);
        return r / (1 + 0.9 * Math.abs(l.heading.y));
    }

    private static void draw(MatrixStack ms, VertexConsumerProvider vcp, Vec3d cam, LivingEntity e, Lit l, Vec3d at, long now, boolean me) {
        AuraForms.low = 0.02 - l.under;
        int style = Math.min(STYLES.length - 1, Spirit.it.form(e)), c = colour(e);
        float s = (now - l.since) / 1e9f;
        // Let out: it goes up tall and wide in a frame or two, sinks past where it'll be, and settles there.
        float o = s - (float) GATHER, burst = l.on && o > 0 ? (float) (1.5 * Math.exp(-o * 4) * Math.cos(o * 8)) : 0;
        float tall = l.level * (1 + 0.5f * burst + 0.28f * l.swell + 0.6f * (float) l.push + 0.3f * (float) (l.boil * (0.6 + 0.4 * Math.sin(now / 1e9 * 47)))) * (1 - 0.85f * (float) l.hold), wide = (0.35f + 0.65f * l.level) * (1 + 0.38f * burst + 0.12f * l.swell + 0.2f * (float) l.push);
        double big = e.getHeight() / 1.8;
        // Standing fixed round the body, a solid thing: walked round, it's seen from round there. Not drawn round your own eye.
        boolean inside = me && MinecraftClient.getInstance().options.getPerspective().isFirstPerson();
        if (l.leak < 1) { // (nothing anyone's own eyes would see: it's there for Focus, see again)
            flame(NOWHERE, ms.peek().getPositionMatrix(), cam, e, l, at, style, c, now, tall, wide * big, big, me);
            return;
        }
        // And it's in the air round them: a little of it always, and out in great rays when it bursts.
        double out = Math.max(0.7 * l.burst, l.flash); // (the moment it goes is the brightest: held, there's still a fight to be seen through it)
        double rays = l.level * l.leaks * (0.28 + 0.14 * l.swell + 0.40 * l.push + 0.35 * l.boil) + 0.08 * l.burst + 0.5 * Math.max(0, l.flash - 0.42);
        WeatherView.lamp(e.getId(), at.add(0, 1.05 * big, 0), mix(BODY[c], EDGE[c], 0.35f), rays * (inside ? 0.3 : 1), (3.2 + 1.2 * l.swell + 2 * l.push + 7.5 * out) * big);
        if (!inside && vcp instanceof VertexConsumerProvider.Immediate drawn) drawn.draw(); // (the body itself first: it hides whatever's drawn behind it later)
        if (!inside) it.skin(vcp.getBuffer(FLOW), ms.peek().getPositionMatrix(), cam, e, MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(false));
        if (!inside) flame(vcp.getBuffer(FLOW), ms.peek().getPositionMatrix(), cam, e, l, at, style, c, now, tall, wide * big, big, me);
        MatrixStack.Entry m = ms.peek();
        AuraReach.draw(vcp.getBuffer(FLOW), m.getPositionMatrix(), cam, e, l, at, Focus.chest(e, MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(false)), style, c, now);
        if (l.show == null) l.show = new Pixels(Pixels.FINE * 1.4);
        l.show.clear();
        if (l.leak == 1 && (l.on && s < 1.4f || l.flow > 0 || l.burst > 0.03)) {
            Vec3d heart = Focus.chest(e, MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(false)).subtract(at);
            if (l.on && s < 1.4f && style != DRAGON) arrive(l.show, e, l.since, heart, style, c, s, big, inside);
            if (l.flow > 0) pour(l.show, e.getId() * 7919L + l.since / 1000, l, heart, style, c, big, inside);
            l.mid = at;
            if (l.burst > 0.03) {
                double hard = l.burst * (1 + 0.3 * l.fight.fed);
                if (style > BLOOM) AuraKin.expel(l.show, l, style, e.getId() * 7919L + l.since / 1000, heart, c, l.gale, hard, big, l.floor);
                else AuraForms.expel(l.show, style, e.getId() * 7919L + l.since / 1000, heart, c, l.gale, hard, big, l.floor);
                if (style != STORM && style != DRAGON && !l.loose.near.isEmpty()) {
                    if (l.parted == null) l.parted = new Pixels(l.show.g);
                    AuraReach.part(l.show, l.parted, l, e, at, MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(false));
                    Pixels was = l.show;
                    l.show = l.parted;
                    l.parted = was;
                }
                if (inside) l.show.thin((x, y, z) -> x * x + z * z < 1.2 && y < 2.3 * big ? 0 : 1);
            }
            // (your own, from your own eyes: only while it's as big as that)
            if (inside && (style == DRAGON || style == MURMUR)) {
                if (style == DRAGON) AuraForms.coil(l.show, l, at, heart, c, l.fight.clock + e.getId() * 0.37 % 10, tall, big, e.getId() * 7919L);
                else AuraKin.murmur(l.show, l, body(e, l, MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(false)), at, heart, c, l.fight.clock + e.getId() * 0.37 % 10, tall, big, e.getId() * 7919L);
                l.show.thin((x, y, z) -> x * x + z * z < 1.2 && y < 2.3 * big ? 0 : 1);
            }
            l.show.draw(vcp.getBuffer(FLOW), m.getPositionMatrix(), at.subtract(cam), -1, 1, 0.35f, (style == STORM ? 0.7f : 0.35f) * (1 - (float) l.flash), EDGE[c], style == STORM ? 0.55f * (float) l.flash : 0.12f + 0.6f * (float) l.flash);
        }
        if (!inside) glow(ms, vcp, cam, l, at, style, c);
    }

    /** The light round the outside of it: behind it, so it's only ever seen past its edge; more of it the wilder it is. */
    private static void glow(MatrixStack ms, VertexConsumerProvider vcp, Vec3d cam, Lit l, Vec3d at, int style, int c) {
        double eye = at.add(0, 1, 0).distanceTo(cam);
        double far = 30 + 160 * l.burst; // (a burst's a light: as far as anything of it's seen, so is that)
        if (eye > far || l.px == null) return;
        boolean storm = style == STORM; // (lightning's a light of its own: it's the only one that's added on, and as strong as this)
        int rgb = style == NIGHT || style == VOID ? mix(BODY[c], EDGE[c], 0.25f) : mix(BODY[c], EDGE[c], storm ? 0.4f : 0.3f);
        double much = storm ? 0.36 + 0.3 * l.push + 0.25 * l.swell + 0.2 * l.boil + 0.5 * l.flash : 0.17 + 0.08 * l.push + 0.07 * l.swell + 0.08 * l.boil + 0.14 * l.flash;
        float k = l.level * (float) l.leaks * (float) MathHelper.clamp((far - eye) / 10, 0, 1) * (float) Math.min(1, much * (1 + l.burst * MathHelper.clamp((eye - 20) / 40, 0, 1)));
        VertexConsumer vc = vcp.getBuffer(storm ? BRIGHT : GLOW);
        l.px.glow(vc, ms.peek().getPositionMatrix(), at.subtract(cam), rgb, k, !storm);
        if (l.burst > 0.03 && l.show != null) l.show.glow(vc, ms.peek().getPositionMatrix(), at.subtract(cam), rgb, k * (float) l.burst * (storm ? 1 : 0.8f), !storm);
    }

    /** How long since it last let go (s), and how hard that's still felt (0..1; Night's comes as two beats of a heart, then goes). */
    private static double since(Lit l) {
        return l.kickAt == 0 ? 99 : (net.pglol.kata.client.Clock.now() - l.kickAt) / 1e9;
    }

    static double felt(Lit l, int style) {
        double s = since(l);
        if (style == NIGHT) return s > 1 ? 0 : thump(s) + (s < HEART ? 0 : Math.exp(-(s - HEART) * 7));
        return Math.min(1, s / 0.05) * Math.exp(-s * 5);
    }

    /** How far off a burst is felt (blocks), and what's felt of it just now, in whose colour: a shade drawn in from the edges of the view. */
    private static final double FELT = Auras.FEEL;
    private static float unease, shade;
    private static int uneasy = 0xFFFFFF;
    private static long shadeAt;

    static void hud(net.minecraft.client.gui.DrawContext c) {
        long now = net.pglol.kata.client.Clock.now();
        float dt = Math.min(0.1f, (now - shadeAt) / 1e9f);
        shadeAt = now;
        shade += (unease - shade) * (1 - (float) Math.exp(-dt * (unease > shade ? 5 : 2.2)));
        unease = 0;
        if (shade < 0.01f || MinecraftClient.getInstance().options.hudHidden) return;
        double t = now / 1e9;
        // (breathing, never on the beat)
        float a = shade * (0.8f + 0.12f * (float) Math.sin(t * 5.3) + 0.08f * (float) Math.sin(t * 8.9));
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight(), deep = mix(uneasy, 0x08060C, 0.55f);
        int in = (int) (a * 0.42f * 255) << 24 | deep, none = deep, high = (int) (h * (0.16f + 0.06f * a)), wide = (int) (w * 0.11f);
        c.fillGradient(0, 0, w, high, in, none);
        c.fillGradient(0, h - high, w, h, none, in);
        for (int k = 0; k < 14; k++) {
            float u = 1 - k / 14f;
            int col = (int) (a * 0.36f * u * u * 255) << 24 | deep, x0 = wide * k / 14, x1 = wide * (k + 1) / 14;
            c.fill(x0, 0, x1, h, col);
            c.fill(w - x1, 0, w - x0, h, col);
        }
    }

    /** Two beats, the second the harder, and then what they were for. */
    private static final double HEART = 0.36;

    private static double thump(double s) {
        return 0.6 * Math.exp(-Math.pow((s - 0.06) / 0.045, 2)) + 0.95 * Math.exp(-Math.pow((s - 0.25) / 0.05, 2));
    }

    // ---- the soul all through them: their own skin lit from inside, a pixel of it at a time, brightest at the chest and thinner
    // toward the hands and feet, a beat going out through it. What each kind is shows in how it burns there; the rest of it rises out of this.

    @Override
    public void skin(VertexConsumer vc, Matrix4f m, Vec3d cam, LivingEntity e, float td) {
        Lit l = LIT.get(e.getId());
        if (l == null || l.open <= 0 || l.at == null) return;
        int style = Math.min(STYLES.length - 1, Spirit.it.form(e)), c = colour(e);
        int hot = style == NIGHT ? mix(BODY[c], EDGE[c], 0.34f) : mix(EDGE[c], 0xFFFFFF, 0.2f + 0.4f * (float) l.flash), light = mix(BODY[c], EDGE[c], style == NIGHT ? 0.18f : 0.45f), full = style == NIGHT ? mix(BODY[c], 0x100810, 0.62f) : BODY[c], low = style == NIGHT ? 0x0E080E : mix(BODY[c], 0x200A10, 0.25f);
        double t = net.pglol.kata.client.Clock.now() / 1e9 + e.getId() * 0.37, big = e.getHeight() / 1.8, px = Hitbox.PX * big;
        double felt = style == STORM ? 0 : felt(l, style);
        Vec3d heart = Focus.chest(e, td);
        if (net.pglol.kata.client.Clock.now() - l.seen > 60_000_000L) return;
        for (Face q : l.faces) {
            boolean head = q.part == 0;
            int n = q.part * 13 + q.which;
            if (middle(q.p).subtract(cam).dotProduct(q.n) > 0) continue; // (turned away)
            double w1 = Math.max(q.p[0].distanceTo(q.p[1]), q.p[3].distanceTo(q.p[2])), w2 = Math.max(q.p[1].distanceTo(q.p[2]), q.p[0].distanceTo(q.p[3]));
            int us = Math.max(1, (int) Math.round(w1 / px)), vs = Math.max(1, (int) Math.round(w2 / px));
            Vec3d[] was = null;
            for (int u = 0; u <= us; u++) {
                Vec3d a0 = q.p[0].lerp(q.p[1], u / (double) us), a1 = q.p[3].lerp(q.p[2], u / (double) us);
                Vec3d[] row = new Vec3d[vs + 1];
                for (int v = 0; v <= vs; v++) row[v] = a0.lerp(a1, v / (double) vs);
                if (was != null) for (int v = 0; v < vs; v++) {
                    Vec3d p = was[v].add(row[v + 1]).multiply(0.5);
                    double far = p.distanceTo(heart) / big, front = l.open * 2.6 - far;
                    if (front <= 0) continue;
                    double arm = 0;
                    if (l.limb != null) for (int w = 0; w < 2; w++) arm = Math.max(arm, l.hit * (1 - MathHelper.clamp((p.distanceTo(l.limb[w].lerp(l.limb[w + 1], 0.5)) - 0.2) * 5, 0, 1)));
                    double y = (p.y - l.at.y) / big, grain = hash(n * 7919L + u * 31L + v * 1009L);
                    // Strongest at the soul; and every beat of it goes out to the ends of them.
                    double beat = Math.pow(0.5 + 0.5 * Math.sin(far * 4.2 - t * 3.4), 3), a = 1.05 * Math.exp(-far * 1.7) + 0.26 * beat + 0.04;
                    a += switch (style) {
                        // (flame running up under it; light on water; ink; embers breathing; a flicker, here and there and gone)
                        case BLAZE -> 0.3 * Math.sin(y * 9 - t * 4.5 + 2.2 * Math.sin(u * 0.8 + n));
                        case SHROUD -> 0.3 * Math.sin(y * 13 + 1.7 * Math.sin(u * 0.9 + t * 1.6 + n) - t * 2.6);
                        case NIGHT -> 0.12 + 0.3 * Math.sin(u * 0.9 + n + t * 0.7) * Math.sin(y * 8 - t * 1.3);
                        case CINDER -> 0.26 * Math.sin(t * (0.8 + 1.4 * grain) + grain * 40) + 0.12 * Math.sin(y * 4 - t * 1.4);
                        // (somewhere else; bands of it, each half as wide as the last; scales; petals coming up through it)
                        case VOID -> 0.1;
                        case INFINITY -> { double band = Math.log(far + 0.06) / Math.log(2) - t * 0.55; yield 0.42 * Math.pow(1 - (band - Math.floor(band)), 3) - 0.05; }
                        case DRAGON -> ((u / 2 + (v / 2) % 2 * 1 + v / 2) % 2 == 0 ? 0.24 : -0.12) + 0.14 * Math.sin(y * 7 - t * 3);
                        case BLOOM -> { double h = hash(n * 613L + u / 3 * 31L + v / 3 * 1009L); yield 0.5 * Math.max(0, Math.sin(t * (0.7 + h) + h * 40)) - 0.12; }
                        case KOTODAMA -> { double w = Math.sin(y * 9 - t * 3 + 1.4 * Math.sin(u * 0.7 + n)); yield (w > 0.55 ? 0.42 : -0.1) + 0.4 * Math.exp(-(net.pglol.kata.client.Clock.now() - l.noteAt) / 2.5e8); } // (written on)
                        case MURMUR -> 0.3 * Math.sin(y * 6 + 2 * Math.sin(u * 0.6 + t * 1.3 + n) - t * 4);
                        case ONI -> (Math.sin(y * 11 + 2.2 * Math.abs(u - 4) * 0.5) > 0.6 ? 0.4 : -0.12) + 0.1 * Math.sin(t * 1.9); // (painted for war)
                        // (charged: one even glow, shivering; the lightning's what's bright)
                        default -> 0.1 * Math.sin(t * 19) * Math.sin(t * 7.3) + 0.08 * Math.sin(y * 5 - t * 2);
                    };
                    a += 0.5 * arm + 0.25 * l.swell + 0.4 * l.push - (l.limb == null ? 0 : 0.2 * l.hit * (1 - arm)) + (front < 0.22 ? 0.8 : 0) + 0.1 * (grain - 0.5);
                    // (a breath in: it all goes back to the chest, and the chest burns)
                    a += l.hold * (0.9 - 2.6 * far);
                    a += (style == NIGHT ? 0.75 * Math.exp(-far * 1.4) : 0.45) * felt;
                    if (head) a = a * 0.7 - 0.05;
                    if (a < 0.24 && style != VOID) continue;
                    // In steps, as everything here is.
                    int rgb = a > 0.98 ? hot : a > 0.68 ? style == NIGHT ? BODY[c] : light : a > 0.4 ? full : low;
                    int alpha = (int) (Math.min(0.72, 0.06 + Math.ceil(a * 5) / 5 * 0.5) * (0.78 + 0.22 * l.flash) * (0.25 + 0.75 * l.leaks) * 255 * Math.min(1, l.open * 6));
                    if (style == STORM) { // (never white: that's the lightning's)
                        rgb = a > 0.8 ? light : full;
                        alpha = (int) (alpha * 0.6);
                    }
                    if (style == VOID) { // (dark right through, a drift of its colour in it, and stars: small, few, coming and going)
                        double drift = 0.5 + 0.5 * Math.sin(u * 0.7 + n * 1.3 + 1.7 * Math.sin(v * 0.45 + t * 0.35)) * Math.sin(v * 0.6 - t * 0.5);
                        boolean star = grain > 0.955 && Math.sin(t * (1 + 2 * grain) + grain * 900) > -0.3;
                        rgb = front < 0.2 ? hot : star ? light : drift > 0.72 ? mix(BODY[c], 0x07050E, 0.35f) : drift > 0.5 ? mix(BODY[c], 0x07050E, 0.68f) : 0x07050E;
                        alpha = (int) (Math.min(1, l.open * 6) * (star ? 235 : 215));
                    }
                    int col = Math.min(255, alpha) << 24 | rgb;
                    for (Vec3d x : new Vec3d[] {was[v], row[v], row[v + 1], was[v + 1]}) vc.vertex(m, (float) (x.x - cam.x), (float) (x.y - cam.y), (float) (x.z - cam.z)).color(col);
                }
                was = row;
            }
        }
    }

    /** A bit of something: where it is. */
    private static final class Bit {
        double x, y, z;
    }

    private static final int COAL = 0x100810;

    /** Drawn in the order it's given, near ones first, each hiding what's behind: many strands, one shape with one edge. */
    private static final RenderLayer FLOW = new RenderLayer("kata_core_aura", net.minecraft.client.render.VertexFormats.POSITION_COLOR, net.minecraft.client.render.VertexFormat.DrawMode.QUADS, 262144, false, false, () -> {
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.render.GameRenderer::getPositionColorProgram);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.disableCull();
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.depthFunc(515); // (nearer or level)
        com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
    }, () -> {
        com.mojang.blaze3d.systems.RenderSystem.enableCull();
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }) { };

    /** Light, hiding nothing: in its own colour; and Storm's, added to what's behind it. */
    private static final RenderLayer GLOW = new RenderLayer("kata_core_aura_glow", net.minecraft.client.render.VertexFormats.POSITION_COLOR, net.minecraft.client.render.VertexFormat.DrawMode.QUADS, 65536, false, false, () -> {
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.render.GameRenderer::getPositionColorProgram);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.disableCull();
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.depthFunc(515);
        com.mojang.blaze3d.systems.RenderSystem.depthMask(false);
    }, () -> {
        com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.enableCull();
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }) { };
    private static final RenderLayer BRIGHT = new RenderLayer("kata_core_aura_bright", net.minecraft.client.render.VertexFormats.POSITION_COLOR, net.minecraft.client.render.VertexFormat.DrawMode.QUADS, 65536, false, false, () -> {
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.render.GameRenderer::getPositionColorProgram);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.blendFuncSeparate(770, 1, 0, 1);
        com.mojang.blaze3d.systems.RenderSystem.disableCull();
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.depthFunc(515);
        com.mojang.blaze3d.systems.RenderSystem.depthMask(false);
    }, () -> {
        com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.enableCull();
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }) { };

    static double hash(long n) {
        return Pixels.hash(n);
    }

    static double clamp(double v) {
        return MathHelper.clamp(v, 0, 1);
    }

    /** A place on the outside of a part of them: how far round it, how far along it (-1..1), how far off it. */
    static Vec3d off(Hitbox.Box o, double a, double y, double gap) {
        return o.c().add(o.ax().multiply(Math.cos(a) * (o.hx() + gap))).add(o.ay().multiply(y * o.hy())).add(o.az().multiply(Math.sin(a) * (o.hz() + gap)));
    }

    // ---- Night: pressure. It lies on them low and heavy, shards of dark red, black along the edges, hardly moving; the heart
    // of it beats, twice; and on the second it's thrown off them in blades.

    /** A blade: part of a ring about there, facing `yaw` and tipped over by `tilt`, thin at both ends; its outer edge bright, black behind it. */
    static void blade(Pixels px, double cx, double cy, double cz, double yaw, double tilt, double r, double span, double w, int c, double g) {
        if (w < g * 0.6 || r < 0.05) return;
        double fx = Math.cos(yaw), fz = Math.sin(yaw), sx = -fz * Math.cos(tilt), sy = Math.sin(tilt), sz = fx * Math.cos(tilt);
        int n = (int) Math.ceil(r * span / g * 1.4), hot = mix(BODY[c], EDGE[c], 0.45f);
        for (int i = 0; i <= n; i++) {
            double f = 2.0 * i / n - 1, q = f * span / 2, wide = w * (1 - f * f), ca = Math.cos(q), sa = Math.sin(q);
            for (double d = 0; d < wide; d += g * 0.75) {
                double rr = r - d, x = cx + (fx * ca + sx * sa) * rr, y = cy + sy * sa * rr, z = cz + (fz * ca + sz * sa) * rr;
                if (y < 0.02) continue;
                double in = d / wide;
                px.put(x, y, z, d < g * 0.75 ? hot : in < 0.45 ? BODY[c] : in < 0.62 ? mix(BODY[c], COAL, 0.55f) : COAL);
            }
        }
    }

    /** One thrown off them: out hard, and thinner and thinner as it slows (`s` seconds since, `far` how far it gets). */
    static void thrown(Pixels px, Vec3d heart, long seed, double s, double far, double size, int c, double big) {
        if (s < 0 || s > 0.42) return;
        double go = 1 - Math.pow(1 - Math.min(1, s / 0.3), 3), left = 1 - clamp((s - 0.12) / 0.3);
        double yaw = Math.PI * 2 * hash(seed), tilt = (hash(seed + 1) < 0.5 ? -1 : 1) * (0.25 + 1.0 * hash(seed + 2));
        blade(px, heart.x, heart.y + (hash(seed + 3) - 0.45) * 0.5 * big, heart.z, yaw + 0.5 * go, tilt, (0.15 + far * go) * big, (1.3 + 0.8 * hash(seed + 4)) * (0.6 + 0.4 * left), size * left * left * Math.min(1, 0.3 + s / 0.05) * big, c, px.g);
    }

    private static void night(Pixels px, Lit l, java.util.List<Hitbox.Box> body, Vec3d at, Vec3d heart, int c, double t, double tall, double big, long who) {
        l.kind = NIGHT;
        double g = px.g, s = since(l), felt = felt(l, NIGHT), beat = s < HEART ? thump(s) : 0;
        for (int n = 0; n < body.size(); n++) {
            Hitbox.Box o = body.get(n);
            boolean head = o.part() == net.pglol.kata.Fighting.Part.HEAD, trunk = o.hx() > 0.17 && !head;
            if (head) continue;
            double arm = 0;
            if (l.limb != null) for (int q = 0; q < 2; q++) arm = Math.max(arm, l.hit * (1 - MathHelper.clamp((o.c().distanceTo(l.limb[q].lerp(l.limb[q + 1], 0.5)) - 0.12) * 8, 0, 1)));
            int many = trunk ? 6 : 2;
            for (int k = 0; k < many; k++) {
                long id = n * 7919L + k * 104729L;
                double a = Math.PI * 2 * (k + 0.5 * hash(id)) / many, y = 1.5 * hash(id + 1) - 0.9;
                Vec3d root = off(o, a, y, -0.01), out = root.subtract(o.c());
                out = out.subtract(o.ay().multiply(out.dotProduct(o.ay()))).normalize();
                // Straight, sharp, laid back along them; drawn flat to the skin as the heart beats, and standing up as it lets go.
                double slow = 0.75 + 0.25 * Math.sin(t * (0.7 + 0.5 * hash(id + 2)) + k * 2.1);
                double len = ((trunk ? 0.6 : 0.4) + 0.25 * hash(id + 3)) * slow * tall * big * (1 - 0.55 * Math.min(1, beat) + 0.75 * (felt - beat) + 0.7 * arm - (l.limb == null ? 0 : 0.5 * l.hit * (1 - arm)) + 0.35 * l.run);
                if (len < g * 2) continue;
                Vec3d way = out.multiply(0.3 + 0.7 * (felt - beat)).add(0, 1 - l.run, 0).add(l.blow.multiply(0.9)).add(l.heading.multiply(-1.5 * l.run));
                if (l.limb != null) way = way.add(l.limb[0].subtract(l.limb[2]).multiply(2.4 * arm));
                way = way.normalize();
                Vec3d side = way.crossProduct(out);
                side = side.lengthSquared() < 0.01 ? o.ax() : side.normalize();
                Vec3d p = root.subtract(at);
                double w = (trunk ? 0.12 : 0.09) * big, bend = (hash(id + 4) < 0.5 ? -1 : 1) * 0.28;
                int lit = mix(BODY[c], EDGE[c], 0.3f), low = mix(BODY[c], COAL, 0.5f);
                for (double x = 0; x < len; x += g * 0.8) {
                    double u = x / len, wide = w * Math.pow(1 - u, 0.8) * Math.min(1, 0.55 + u * 3), over = bend * u * u * len;
                    // (a blade: one edge of it lit, all the way to the point, the back of it black)
                    for (double d = -wide; d <= wide; d += g * 0.8) {
                        double q = d / Math.max(wide, g) * Math.signum(bend), z = d + over;
                        px.put(p.x + way.x * x + side.x * z, p.y + way.y * x + side.y * z, p.z + way.z * x + side.z * z, q > 0.45 && u < 0.85 ? lit : q > -0.25 || u > 0.8 ? BODY[c] : u < 0.6 ? COAL : low);
                    }
                }
            }
        }
        // Thrown off: two or three of them, no two the same way.
        for (int k = 0; k < 3; k++) if (k < 2 || hash(l.kicks * 31L + who) < 0.5) thrown(px, heart, who + l.kicks * 7919L + k * 613L, s - HEART - k * 0.07, 1.25, 0.26, c, big);
        // Struck with, it's one blade, the limb's own, coming round after it.
        if (l.limb != null && l.hit > 0.15) {
            Vec3d from = l.limb[0].subtract(at), line = l.limb[2].subtract(l.limb[0]);
            double r = line.length() + 0.12, flat = line.horizontalLength();
            Vec3d f = line.normalize(), sd = flat < 0.05 ? new Vec3d(1, 0, 0) : new Vec3d(-line.z / flat, 0, line.x / flat);
            int hot = mix(BODY[c], EDGE[c], 0.45f), n = (int) (r * 1.7 / g * 1.4);
            for (int i = 0; i <= n; i++) {
                double e = 2.0 * i / n - 1, q = e * 0.85, wide = 0.2 * l.hit * (1 - e * e) * big;
                Vec3d d = f.multiply(Math.cos(q)).add(sd.multiply(Math.sin(q)));
                for (double x = 0; x < wide; x += g * 0.75) px.put(from.x + d.x * (r - x), Math.max(0.02, from.y + d.y * (r - x)), from.z + d.z * (r - x), x < g * 0.75 ? hot : x < wide * 0.55 ? BODY[c] : COAL);
            }
        }
    }

    /** Water thrown down round them: a wall of it going out over the floor, curling over at the top, lower as it goes (`s` seconds since). */
    /** How far Shroud's wave gets over the floor (blocks). */
    static final double SURGE = 2.3;

    static void wave(Pixels px, long seed, double s, double far, double high, int c, double big) {
        if (s < 0 || s > 0.6) return;
        double g = px.g, u = s / 0.6, r = (0.4 + far * (1 - Math.pow(1 - u, 2.2))) * big, h = high * Math.sin(Math.PI * Math.min(1, 0.25 + u * 0.75)) * big;
        int hot = mix(EDGE[c], 0xFFFFFF, 0.6f), light = mix(BODY[c], EDGE[c], 0.5f), n = (int) (Math.PI * 2 * r / g / 0.85);
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n, own = h * (0.55 + 0.3 * Math.sin(a * 5 + seed % 7) + 0.2 * Math.sin(a * 11 + seed % 5 + s * 9)), ca = Math.cos(a), sa = Math.sin(a);
            for (double y = 0.02; y < own; y += g * 0.85) {
                double q = y / own, rr = r + 0.45 * h * q * q;
                px.put(ca * rr, y, sa * rr, q > 0.72 ? hot : q > 0.4 ? light : BODY[c]);
            }
            // (what it leaves lying behind it)
            if (hash(seed + (long) (a * 9) * 31) > u + 0.2) for (double d = 1; d < 5; d++) px.put(ca * (r - d * g), 0.02, sa * (r - d * g), d < 3 ? light : BODY[c]);
        }
    }

    /** Sparks shot out of them, hard, slowing, each with its own streak behind it (`s` seconds since). */
    static void sparks(Pixels px, Vec3d from, long seed, double s, int many, double far, int c, double big) {
        if (s < 0 || s > 0.7) return;
        int hot = mix(EDGE[c], 0xFFFFFF, 0.6f), light = mix(BODY[c], EDGE[c], 0.6f);
        for (int k = 0; k < many; k++) {
            double last = 0.4 + 0.3 * hash(seed + k * 3L), up = 1.5 * hash(seed + k * 5L) - 0.45, a = k * 2.399963 + seed % 6, reach = far * (0.5 + 0.6 * hash(seed + k * 7L)) * big, w = Math.sqrt(Math.max(0.05, 1 - up * up * 0.7));
            if (s > last) continue;
            for (int i = 0; i < 9; i++) {
                double v = s / last - i * 0.018;
                if (v < 0) break;
                double d = reach * (1 - Math.pow(1 - v, 3)), y = from.y + up * d + 0.35 * v * v * big;
                if (y > 0.02) px.ball(from.x + Math.cos(a + v * 0.4) * w * d, y, from.z + Math.sin(a + v * 0.4) * w * d, i < 3 && k % 3 == 0 ? 0.05 * (1 - v) : 0, i < 3 ? hot : i < 6 ? light : BODY[c]);
            }
        }
    }

    /** Flame torn off one side of them: up it goes in one lash, and comes away (`s` seconds since). */
    private static void lash(Pixels px, long seed, double s, double high, int c, double big) {
        if (s < 0 || s > 0.62) return;
        double g = px.g, head = 1 - Math.pow(1 - Math.min(1, s / 0.22), 2), tail = clamp((s - 0.16) / 0.42), len = high * big;
        int hot = mix(EDGE[c], 0xFFFFFF, 0.5f), light = mix(BODY[c], EDGE[c], 0.6f);
        double from = Math.PI * 2 * hash(seed), way = hash(seed + 1) < 0.5 ? -1 : 1;
        for (double x = tail * len; x < head * len; x += g * 0.75) {
            double u = x / len, v = (u - tail) / Math.max(0.05, head - tail), a = from + way * (1.9 * u + 0.3 * Math.sin(s * 14 - u * 6)), r = (0.32 + 0.42 * u * u) * big, w = 0.2 * Math.sin(Math.PI * Math.min(1, 0.12 + v * 0.88)) * (1 - 0.45 * u) * big;
            for (double d = -w; d <= w; d += g * 0.8) {
                double q = Math.abs(d) / Math.max(w, g), b = a + d / r * 0.8;
                px.put(Math.cos(b) * r, 0.75 * big + x + way * d * 0.7, Math.sin(b) * r, q < 0.45 - 0.3 * v ? hot : q < 0.8 - 0.3 * v ? light : BODY[c]);
            }
        }
    }

    // ---- Blaze: they burn, all of them: licks of flame off every part, no two the same height or lying the same way, each curling
    // to a point. It leans the way fire does when what's burning moves: from the root, late.

    private static void blaze(Pixels px, Lit l, java.util.List<Hitbox.Box> body, Vec3d at, int c, double t, double dt, double tall, double big) {
        int n = body.size();
        if (l.rings == null || l.kind != BLAZE || l.rings.length != n || n > 0 && l.rings[0].distanceTo(body.get(0).c()) > 5) {
            l.rings = new Vec3d[n];
            l.going = new Vec3d[n];
            for (int i = 0; i < n; i++) {
                l.rings[i] = body.get(i).c();
                l.going[i] = Vec3d.ZERO;
            }
            l.kind = BLAZE;
        }
        double g = px.g;
        int hot = mix(EDGE[c], 0xFFFFFF, 0.5f), light = mix(BODY[c], EDGE[c], 0.62f), full = mix(BODY[c], EDGE[c], 0.12f), deep = mix(BODY[c], 0x2A0A08, 0.3f), steps = Math.max(1, (int) Math.ceil(dt / 0.012));
        for (int i = 0; i < n; i++) {
            Hitbox.Box o = body.get(i);
            for (int k = 0; k < steps; k++) {
                double d = dt / steps;
                l.going[i] = l.going[i].add(o.c().subtract(l.rings[i]).multiply(90 * d)).multiply(Math.exp(-9 * d));
                l.rings[i] = l.rings[i].add(l.going[i].multiply(d));
            }
            Vec3d lag = l.rings[i].subtract(o.c());
            double much = lag.length(), most = 0.4 * big;
            if (much > most) {
                lag = lag.multiply(most / much);
                l.rings[i] = o.c().add(lag);
            }
            boolean head = o.part() == net.pglol.kata.Fighting.Part.HEAD, trunk = o.hx() > 0.17 && !head;
            double arm = 0;
            if (l.limb != null) for (int q = 0; q < 2; q++) arm = Math.max(arm, l.hit * (1 - MathHelper.clamp((o.c().distanceTo(l.limb[q].lerp(l.limb[q + 1], 0.5)) - 0.12) * 8, 0, 1)));
            double held = l.limb == null ? 0 : l.hit * (1 - arm);
            // (struck with, it's drawn back up that limb from the end that hits)
            // (flat out, a limb's own swing hardly shows in it: it all goes one way, or it's spikes)
            Vec3d lean = lag.multiply(1.5 * (1 - 0.9 * l.run)).add(l.heading.multiply(-1.05 * l.run));
            if (l.limb != null) lean = lean.add(l.limb[0].subtract(l.limb[2]).multiply(0.55 * arm));
            // Licks of it, each rooted in its own place on them: out off the skin first, then up, and the end hooks over one way or the other.
            int many = trunk ? 16 : head ? 6 : 7;
            for (int k = 0; k < many; k++) {
                long id = i * 7919L + k * 104729L;
                double phase = Math.PI * 2 * hash(id), a = Math.PI * 2 * (k + 0.7 * hash(id + 1)) / many + 0.35 * Math.sin(t * 0.6 + phase), y = head ? 0.2 + 0.7 * hash(id + 2) : 1.8 * hash(id + 2) - 0.95;
                Vec3d root = off(o, a, y, -0.01), out = root.subtract(o.c());
                out = out.subtract(o.ay().multiply(out.dotProduct(o.ay()))).normalize();
                if (head && out.dotProduct(o.az()) > 0.3) continue; // (not over their face)
                double breathe = 0.62 + 0.26 * Math.sin(t * (1.6 + 1.2 * hash(id + 3)) + phase) + 0.5 * Math.pow(Math.max(0, Math.sin(t * (3.1 + 1.7 * hash(id + 8)) + phase * 3)), 6);
                breathe = MathHelper.lerp(l.run, breathe, 0.72 + 0.1 * Math.sin(t * 5 + i));
                double len = (trunk ? 0.4 + 0.36 * hash(id + 4) : head ? 0.28 : 0.27 + 0.24 * hash(id + 4)) * breathe * tall * big * (1 + 0.6 * arm - 0.6 * held + 0.2 * l.run);
                if (len < g * 2) continue;
                double hook = hash(id + 5) < 0.5 ? -1 : 1, lay = 0.45 + 0.5 * hash(id + 6), broad = (trunk ? 0.135 : 0.1) * (0.8 + 0.4 * hash(id + 7)) * Math.min(1.25, 0.6 + len) * big * (1 + 0.75 * l.run);
                Vec3d side = new Vec3d(-out.z, 0, out.x), p = root.subtract(at);
                side = side.lengthSquared() < 0.01 ? o.ax() : side.normalize();
                double step = g * 0.8;
                for (double x = 0; x < len; x += step) {
                    double u = x / len, sway = MathHelper.lerp(l.run, Math.sin(t * 2.3 + phase - u * 3.2), Math.sin(t * 11 - u * 4.2 + (p.y) * 5));
                    Vec3d way = out.multiply(lay * (1 - 1.3 * u) * (1 - 0.6 * l.run)).add(0, (0.35 + 0.9 * u) * (1 - 0.72 * l.run) + 0.3 * l.run * u * sway, 0).add(side.multiply((hook * (1.5 * u * u - 0.35) + 0.35 * u * sway) * (1 - 0.8 * l.run))).add(lean.multiply(1.5 * u));
                    double w = broad * Math.pow(1 - Math.pow(u, 1 + 1.4 * l.run), 0.75 - 0.2 * l.run) * Math.min(1, 0.55 + u * 2.5);
                    for (double d = -w; d <= w; d += g * 0.8) {
                        // (cupped to the body at the root)
                        double q = Math.abs(d) / Math.max(w, g), heat = u + 0.45 * q;
                        px.put(p.x + side.x * d - out.x * d * d * 2, p.y + side.y * d, p.z + side.z * d - out.z * d * d * 2, heat < 0.38 ? hot : heat < 0.72 ? light : heat < 1.12 ? full : deep);
                    }
                    p = p.add(way.normalize().multiply(step));
                }
            }
        }
    }

    // ---- Cinder: an ember, breathing. The glow's all in the skin; where a breath of it goes by, small flames stand up out of
    // it, low and close, leaning with them, and die back in.

    private static void cinder(Pixels px, Lit l, java.util.List<Hitbox.Box> body, Vec3d at, int c, double t, double tall, double big) {
        l.kind = CINDER;
        int hot = mix(EDGE[c], 0xFFFFFF, 0.45f), light = mix(BODY[c], EDGE[c], 0.6f), full = BODY[c], deep = mix(BODY[c], 0x300A0A, 0.35f);
        double g = px.g;
        for (int n = 0; n < body.size(); n++) {
            Hitbox.Box o = body.get(n);
            if (o.part() == net.pglol.kata.Fighting.Part.HEAD) continue;
            double arm = 0;
            if (l.limb != null) for (int q = 0; q < 2; q++) arm = Math.max(arm, l.hit * (1 - MathHelper.clamp((o.c().distanceTo(l.limb[q].lerp(l.limb[q + 1], 0.5)) - 0.12) * 8, 0, 1)));
            int many = (int) (26 * (o.hx() + o.hz()) / 0.4);
            for (int k = 0; k < many; k++) {
                long id = n * 7919L + k * 104729L;
                double y = 1.9 * hash(id) - 0.95, a = Math.PI * 2 * hash(id + 1);
                Vec3d p = off(o, a, y, 0);
                double high = (p.y - at.y) / big, heat = 0.5 + 0.5 * Math.sin(high * 3.2 - t * 1.8 + 1.2 * Math.sin(t * 0.5 + n) + 1.5 * hash(id + 2));
                heat += 0.7 * felt(l, CINDER) + 0.7 * arm + 0.5 * l.swell + 0.5 * l.push + 0.25 * l.run - (l.limb == null ? 0 : 0.5 * l.hit * (1 - arm));
                double len = (heat - 0.42) * (0.3 + 0.16 * hash(id + 3) + 0.2 * arm + 0.16 * l.run) * (0.85 + 0.15 * Math.sin(t * 6 + k)) * tall * big;
                if (len < g) continue;
                Vec3d out = p.subtract(o.c()).subtract(o.ay().multiply(y * o.hy())).normalize(), lean = l.blow.multiply(0.7).add(0, -0.9 * l.run * Math.max(0, l.heading.y), 0);
                if (l.limb != null) lean = lean.add(l.limb[0].subtract(l.limb[2]).multiply(1.4 * arm));
                double w = 0.055 * Math.min(1, len / 0.16);
                for (int i = 0; i * g * 0.9 < len; i++) {
                    double x = i * g * 0.9, q = x / len, near = 0.045 * Math.min(1, q * 3), wag = 0.03 * q * Math.sin(t * 5 - q * 3 + k);
                    px.ball(p.x - at.x + out.x * near + lean.x * x + wag, p.y - at.y + out.y * near + x + lean.y * x, p.z - at.z + out.z * near + lean.z * x + wag, w * (1 - q), q < 0.3 ? hot : q < 0.6 ? light : q < 0.85 ? full : deep);
                }
            }
        }
    }

    /** Shoulder, elbow, fist; or hip, knee, foot (null: not drawn just now). */
    private static Vec3d[] limb(int id, int end) {
        int root = switch (end) {
            case Ragdoll.RH -> Ragdoll.RS;
            case Ragdoll.LH -> Ragdoll.LS;
            case Ragdoll.RF -> Ragdoll.RHIP;
            default -> Ragdoll.LHIP;
        };
        Vec3d a = Contact.joint(id, root), b = Contact.joint(id, root + 1), c = Contact.joint(id, end);
        return a == null || b == null || c == null ? null : new Vec3d[] {a, b, c};
    }

    /** A strike's moving, its end just there (every frame of it, see Trails): the aura goes with that limb. */
    @Override
    public void struck(int id, Vec3d at) {
        Lit l = LIT.get(id);
        if (l == null) return;
        long now = net.pglol.kata.client.Clock.now();
        boolean fresh = now - l.struck > 90_000_000L;
        if (fresh) {
            double least = 1e9;
            for (int j : new int[] {Ragdoll.RH, Ragdoll.LH, Ragdoll.RF, Ragdoll.LF}) {
                Vec3d p = Contact.joint(id, j);
                if (p != null && p.squaredDistanceTo(at) < least) {
                    least = p.squaredDistanceTo(at);
                    l.end = j;
                }
            }
        }
        l.struck = now;
        if (l.on) AuraFight.blow(l, at, limb(id, l.end), fresh, now);
    }

    private static Vec3d along(Vec3d[] limb, double f) {
        return f < 0.5 ? limb[0].lerp(limb[1], f * 2) : limb[1].lerp(limb[2], f * 2 - 1);
    }

    /** It goes round them, not through: anything that's got into a part of the body is put out of the nearest side of it. */
    private static void around(Bit b, java.util.List<Hitbox.Box> body, double room) {
        for (Hitbox.Box o : body) {
            double dx = b.x - o.c().x, dy = b.y - o.c().y, dz = b.z - o.c().z;
            double y = dx * o.ay().x + dy * o.ay().y + dz * o.ay().z;
            if (Math.abs(y) > o.hy() + room * 0.5) continue;
            double x = dx * o.ax().x + dy * o.ax().y + dz * o.ax().z, z = dx * o.az().x + dy * o.az().y + dz * o.az().z;
            double px = o.hx() + room - Math.abs(x), pz = o.hz() + room - Math.abs(z);
            if (px <= 0 || pz <= 0) continue;
            Vec3d way = px < pz ? o.ax().multiply(x < 0 ? -px : px) : o.az().multiply(z < 0 ? -pz : pz);
            b.x += way.x;
            b.y += way.y;
            b.z += way.z;
        }
    }

    private static void flame(VertexConsumer vc, Matrix4f m, Vec3d cam, LivingEntity e, Lit l, Vec3d at, int style, int c, long now, float tall, double wide, double big, boolean me) {
        double t = l.fight.clock + e.getId() * 0.37 % 10, dt = l.drawn == 0 ? 0 : Math.min(0.06, (now - l.drawn) / 1e9);
        l.drawn = now;
        double eye = at.add(0, 1, 0).distanceTo(cam);
        double g = eye > 60 ? Pixels.FINE * 4 : eye > 13 ? Pixels.FINE * 2 : Pixels.FINE;
        if (l.px == null || l.px.g != g) l.px = new Pixels(g);
        Pixels px = l.px;
        px.clear();
        if (style != STORM) tall *= (float) (1 + (style == BLAZE ? 0.75 : 0.5) * felt(l, style) * (style == NIGHT ? 0 : 1));
        int crest = -1;
        var body = body(e, l, MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(false));
        switch (style) {
            case SHROUD -> veil(px, l, body, at, c, t, dt, big);
            case STORM -> gale(px, e, body, c, l, Math.toRadians(e.bodyYaw + 90), t, tall, wide, big, l.swell + (float) l.push);
            case BLAZE -> blaze(px, l, body, at, c, t, dt, tall, big);
            case CINDER -> cinder(px, l, body, at, c, t, tall, big);
            case VOID, INFINITY, DRAGON, BLOOM, KOTODAMA, MURMUR, ONI -> {
                Vec3d heart = Focus.chest(e, MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(false)).subtract(at);
                long id = e.getId() * 7919L;
                if (style == VOID) AuraSkin.sink(px, l, body, at, c, t, tall, big);
                else if (style == INFINITY) AuraSkin.slowed(px, l, body, at, c, t, tall, big);
                else if (style == DRAGON) AuraForms.coil(px, l, at, heart, c, t, tall, big, id);
                else if (style == BLOOM) AuraSkin.swelling(px, l, body, at, c, t, tall, big);
                else if (style == KOTODAMA) AuraSkin.sound(px, l, body, at, heart, c, t, tall, big);
                else if (style == MURMUR) AuraKin.murmur(px, l, body, at, heart, c, t, tall, big, id);
                else AuraSkin.strain(px, l, body, at, heart, c, t, tall, big);
            }
            default -> {
                night(px, l, body, at, Focus.chest(e, MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(false)).subtract(at), c, t, tall, big, e.getId());
            }
        }
        AuraFight.draw(px, l, at, style, c, t, big, now);
        long let = e.getId() * 131L + l.kicks * 7919L;
        double gone = since(l);
        if (style == BLAZE) for (int k = 0; k < 2; k++) lash(px, let + k * 17L, gone - k * 0.09, 1.25 + 0.3 * hash(let + k), c, big);
        if (style == SHROUD && l.floor) wave(px, let, gone - 0.12, SURGE, 0.36, c, big);
        if (style == CINDER) sparks(px, Focus.chest(e, MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(false)).subtract(at), let, gone, 26, 1.5, c, big);
        clear(px, at, body);
        if (l.leaks < 0.97) { // (licks of it, getting away up off them and gone, never the whole)
            double n = l.leaks, k0 = 1.75 - 2.3 * n;
            px.thin((x, y, z) -> y > (1.2 + 1.3 * n) * big ? 0 : Math.sin(x * 5.2 + t * 1.1) + Math.sin(y * 3.6 - t * 3.1 + 1.3 * Math.sin(x * 3 + z * 4)) + Math.sin(z * 5.6 - t * 0.9) > k0 ? 1 : 0);
        }
        if (l.open < 1 && style != DRAGON) { // (the dragon comes out of there itself)
            // Not all of it's there yet: each kind comes out of the chest its own way, and goes back in the same.
            if (l.out == null || l.out.g != px.g) l.out = new Pixels(px.g);
            Pixels whole = px, to = l.out;
            to.clear();
            Vec3d chest = Focus.chest(e, MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(false)).subtract(at);
            int hot = mix(EDGE[c], 0xFFFFFF, 0.6f), light = mix(BODY[c], EDGE[c], 0.6f);
            whole.each((x, y, z, rgb) -> Focus.unfold(to, chest, style, l.open, e.getId(), x - chest.x, y - chest.y, z - chest.z, rgb, hot, light));
            l.px = to;
            l.out = whole;
            px = to;
        }
        l.mid = at;
        l.crest = crest;
        // (Blaze and Cinder light themselves: their sides are hardly shaded)
        px.draw(vc, m, at.subtract(cam), crest, l.level * (style == SHROUD ? 0.85f : 1), style == BLAZE ? 0.35f : style == CINDER ? 0.6f : 1, RIM, EDGE[c], 0.4f * (float) l.flash);
    }

    @Override
    public int[] leak(int id) {
        Lit l = LIT.get(id);
        return l == null || !l.on || l.leak >= 1 ? null : new int[] {WEARS.getOrDefault(id, 0), TINTS.getOrDefault(id, 0)};
    }

    /** Worked out, and drawn nowhere. */
    private static final VertexConsumer NOWHERE = new Take() {
        @Override
        public void vertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) { }
    };

    @Override
    public double shine(int id) {
        Lit l = LIT.get(id);
        return l == null ? 0 : (l.burst * (0.72 + 0.28 * l.push) + 0.35 * l.flash) * POWER.getOrDefault(id, 1f);
    }

    /** Someone's, let out, drawn once more as it stands (false: they've none out). */
    @Override
    public double open(int id) {
        Lit l = LIT.get(id);
        return l == null || l.leak < 1 || l.px == null || net.pglol.kata.client.Clock.now() - l.drawn > 100_000_000L ? 0 : l.open;
    }

    /** How much darker the middle of it is than its edge. */
    private static final float RIM = 0.8f;

    /** How long it swells in the chest before it goes (s). */
    private static final double GATHER = 0.3;

    /**
     * It's let go. The soul in the chest swells till it shows through them, beating; then it breaks open, each kind its own
     * way, and what came out closes on the body. All of it starts in the soul: nothing's called up out of the floor or the air.
     */
    private static void arrive(Pixels px, LivingEntity e, long since, Vec3d heart, int style, int c, double s, double big, boolean inside) {
        double g = px.g, cx = heart.x, cy = heart.y, cz = heart.z;
        long id = e.getId() * 7919L + since / 1000;
        int hot = mix(EDGE[c], 0xFFFFFF, 0.6f), light = mix(BODY[c], EDGE[c], 0.6f), full = BODY[c], dark = mix(BODY[c], 0x140A10, 0.55f);
        if (s < GATHER && style == NIGHT) {
            // (a heart: twice, the second time showing right through them)
            double b = thump(s), r = (0.08 + 0.2 * b) * big;
            px.ball(cx, cy, cz, r, COAL);
            for (int k = 0; k < 40; k++) {
                double up = 1 - 2 * (k + 0.5) / 40, a = k * 2.399963, w = Math.sqrt(1 - up * up);
                for (double d = r * 0.7; d < r * (1.05 + 0.5 * b * hash(id + k)); d += g) px.put(cx + Math.cos(a) * w * d, cy + up * d, cz + Math.sin(a) * w * d, d > r * 1.2 ? hot : full);
            }
            return;
        }
        if (s < GATHER) {
            double q = s / GATHER, r = (0.09 + 0.24 * q * q + 0.05 * Math.pow(Math.max(0, Math.sin(q * Math.PI * 3)), 2)) * big;
            px.ball(cx, cy, cz, r, light);
            // (its light breaks out through the skin of it, more and more)
            for (int k = 0; k < 26; k++) {
                double up = 1 - 2 * (k + 0.5) / 26, a = k * 2.399963 + q * 2, w = Math.sqrt(1 - up * up), more = r * (1 + 0.9 * q * hash(id + k + (long) (q * 7) * 31));
                for (double d = r * 0.8; d < more; d += g) px.put(cx + Math.cos(a) * w * d, cy + up * d, cz + Math.sin(a) * w * d, hot);
            }
            return;
        }
        double t = s - GATHER;
        switch (style) {
            case BLAZE -> {
                // It goes up: a roar of it out of the chest, far over them, and down the legs and out across the floor; then it's lashed about, and drops onto them.
                double rise = clamp(t / 0.13), sink = clamp((t - 0.3) / 0.6), tall = (1 - Math.pow(1 - rise, 3)) * (1 - sink * sink) * (1 + 0.12 * Math.sin(t * 31));
                for (int k = 0; k < 11; k++) {
                    boolean up = k < 6;
                    double own = (up ? 2.1 + 0.9 * hash(id + k * 3L) : cy / big + 1.1 + 0.5 * hash(id + k * 3L)) * tall * big, out = up ? 0.5 : 0.36;
                    for (double y = 0; y < own; y += g * 0.8) {
                        double u = y / own, a = (up ? k / 6.0 : (k - 5.5) / 5.0) * Math.PI * 2 + 0.3 * Math.sin(y * 2.4 - t * 9 + k) + (up ? 0.7 * u : 0), r = (0.05 + out * Math.sin(Math.min(1, y / 0.4) * Math.PI / 2) * (up ? 1 - 0.35 * u : 1)) * big;
                        double w = (up ? 0.3 : 0.2) * Math.pow(1 - u, 0.8) * Math.min(1, u * 5 + 0.4) * big, yy = cy + (up ? y : -y);
                        // (down as far as the floor, and along it)
                        if (yy < 0.03) {
                            if (!e.isOnGround()) continue;
                            r += 0.03 - yy;
                            yy = 0.03 + 0.1 * Math.abs(Math.sin(y * 7 - t * 16 + k));
                        }
                        int m = (int) (w / g / 0.8);
                        for (int i = -m; i <= m; i++) {
                            double off = Math.abs(i) / (m + 0.6), b = a + i * g * 0.8 / Math.max(0.15, r);
                            px.put(cx + Math.cos(b) * r, yy, cz + Math.sin(b) * r, m > 0 && off < 0.6 - 0.9 * u ? hot : m > 0 && off < 0.85 - 0.6 * u ? light : u > 0.85 ? dark : full);
                        }
                    }
                }
                for (int k = 0; k < 3; k++) lash(px, id + k * 41L, t - 0.16 - k * 0.1, 1.7, c, big);
            }
            case SHROUD -> {
                // It bursts like a held breath of water: jets out of the chest on every side, over, and back in onto them from head to foot.
                for (int k = 0; k < 22; k++) {
                    double a = k * 2.399963 + 0.4 * hash(id + k), out = (0.4 + 0.45 * hash(id + k * 5L)) * big, high = (0.3 + 0.6 * hash(id + k * 3L)) * big, end = (0.1 + 1.6 * (k + 0.5) / 22) * big, last = 0.5 + 0.2 * hash(id + k * 7L);
                    for (int i = 0; i < 24; i++) {
                        double u = (t - i * 0.01) / last;
                        if (u < 0) break;
                        if (u > 1) continue;
                        double r = 0.3 * u * big + out * Math.sin(u * Math.PI), y = MathHelper.lerp(u * u, cy, end) + high * Math.sin(u * Math.PI);
                        px.ball(cx + Math.cos(a + u * 0.8) * r, Math.max(0.03, y), cz + Math.sin(a + u * 0.8) * r, 0.08 * (1 - i / 24.0) * (1 - 0.4 * u), i < 4 ? hot : i < 12 ? light : full);
                    }
                }
                // And all that weight comes down at once.
                if (e.isOnGround()) {
                    wave(px, id, t - 0.3, 2.6, 0.75, c, big);
                    wave(px, id + 3, t - 0.46, 1.7, 0.4, c, big);
                }
            }
            case NIGHT -> {
                // It's been held in, and it cuts its way out: blades from the heart, crossing, every slant there is; then two great ones, flat.
                for (int k = 0; k < 7; k++) thrown(px, heart, id + k * 613L, t - k * 0.035, 1.5 + 0.5 * hash(id + k), 0.34, c, big);
                double s2 = t - 0.3, go = 1 - Math.pow(1 - clamp(s2 / 0.3), 3), left = 1 - clamp((s2 - 0.15) / 0.3);
                if (s2 > 0 && left > 0) for (int k = 0; k < 2; k++) blade(px, cx, cy - 0.15 * big, cz, Math.PI * k + hash(id) * 6 + go, 0.22, (0.2 + 2.2 * go) * big, 2.6, 0.42 * left * left * big, c, g);
            }
            case CINDER -> {
                // It's breathed on: the glow swells out through them from the chest (see skin), and with it a long breath of small
                // flames and sparks goes up out of the chest and over the shoulders, and settles.
                sparks(px, heart, id, t, 60, 2.6, c, big);
                for (int k = 0; k < 34; k++) {
                    double u = (t - 0.35 * hash(id + k * 3L)) / (0.45 + 0.25 * hash(id + k * 5L));
                    if (u < 0 || u > 1) continue;
                    double a = k * 2.399963 + 1.6 * u, d = (0.1 + 0.42 * Math.sin(Math.min(1, u * 1.4) * Math.PI / 2) * (0.7 + 0.5 * hash(id + k * 9L))) * big, y = cy + (1.5 * u - 0.25 + 0.5 * (hash(id + k * 7L) - 0.5)) * u * big;
                    double size = 0.075 * Math.sin(Math.PI * Math.min(1, 0.25 + u * 0.75));
                    for (int i = 0; i < 6; i++) px.ball(cx + Math.cos(a - i * 0.05) * d, y - i * g * 0.8, cz + Math.sin(a - i * 0.05) * d, size * (i / 6.0), u < 0.35 ? hot : u < 0.7 ? light : full);
                }
            }
            case VOID, INFINITY, DRAGON, BLOOM -> AuraForms.arrive(px, style, heart, c, t, big, id);
            case KOTODAMA, MURMUR, ONI -> AuraKin.arrive(px, style, heart, c, t, big, id);
            default -> {
                // It cracks open: lightning out of the chest, one great bolt up into the sky, the rest every way to the floor and the air.
                if (t < 0.16 || t > 0.22 && t < 0.32) {
                    long strike = id + (t < 0.16 ? (long) (t / 0.055) : 9);
                    int rgb = t < 0.09 ? 0xFFFFFF : hot, far = (int) Math.ceil(13 * Math.min(1, t / 0.05));
                    Vec3d top = new Vec3d((hash(strike) - 0.5) * 5, 16, (hash(strike + 1) - 0.5) * 5), was = Vec3d.ZERO;
                    for (int i = 1; i <= far; i++) {
                        double u = i / 13.0, w = 0.12 + 0.75 * u;
                        Vec3d p = top.multiply(u).add((hash(strike + i * 7L) - 0.5) * 2 * w, 0, (hash(strike + i * 11L) - 0.5) * 2 * w);
                        for (int d = 0; d < 4; d++) px.line(was.add(cx + d % 2 * g, cy, cz + d / 2 * g), p.add(cx + d % 2 * g, cy, cz + d / 2 * g), rgb);
                        if (i % 3 == 1 && i > 1) px.line(p.add(cx, cy, cz), p.add(cx + (hash(strike + i * 13L) - 0.5) * 3.4, cy + 1.1, cz + (hash(strike + i * 17L) - 0.5) * 3.4), light);
                        was = p;
                    }
                }
                if (t < 0.55) for (int k = 0; k < 11; k++) {
                    long beat = id + k * 101L + (long) (t / 0.06) * 7;
                    if (hash(beat) < t * 1.6) continue;
                    double a = Math.PI * 2 * (k + hash(beat + 1)) / 11, far = (1.1 + 2.0 * hash(beat + 2)) * Math.min(1, t / 0.07) * big, end = k % 3 == 0 ? cy + 1.2 * hash(beat + 3) : 0.03;
                    Vec3d was = heart;
                    for (int i = 1; i <= 6; i++) {
                        double u = i / 6.0, b = a + (i % 2 == 0 ? 0.24 : -0.24) * hash(beat + i * 3L), y = MathHelper.lerp(Math.pow(u, 1.6) * Math.min(1, t / 0.07), cy, end) + (i % 2 == 0 && i < 6 ? 0.14 : 0);
                        Vec3d p = new Vec3d(cx + Math.cos(b) * far * u, y, cz + Math.sin(b) * far * u);
                        px.line(was, p, i < 4 ? hot : light);
                        if (t < 0.12) px.line(was.add(0, g, 0), p.add(0, g, 0), hot);
                        was = p;
                    }
                }
            }
        }
        // (not across your own eyes)
        if (inside) px.thin((x, y, z) -> x * x + z * z < 0.8 && y < 2.2 * big ? 0 : 1);
    }

    /**
     * Held on after it's out, it keeps coming: out of the chest the whole time, never the same moment twice, and each kind in its
     * own way: `flow` seconds of it so far, `push` how hard it's going now. Let go, it runs down into what they wear.
     */
    private static void pour(Pixels px, long id, Lit l, Vec3d heart, int style, int c, double big, boolean inside) {
        double g = px.g, v = l.flow, k = l.push, cx = heart.x, cy = heart.y, cz = heart.z;
        int hot = mix(EDGE[c], 0xFFFFFF, 0.6f), light = mix(BODY[c], EDGE[c], 0.6f), full = BODY[c];
        if (k > 0.03) switch (style) {
            case BLAZE -> {
                // Three broad flames wind up out of the chest and round them, climbing the whole while, each its own height.
                double lap = Math.floor(v / 0.24);
                for (int n = 0; n < 3; n++) if (hash(id + (long) lap * 7 - n) < k * 1.1 - 0.2) lash(px, id + ((long) lap - n) * 101L, v - (lap - n) * 0.24, 1.2 + 0.9 * k, c, big);
                for (int n = 0; n < 3; n++) {
                    double len = (2.5 + 0.5 * hash(id + n)) * k * big, turn = n * 2.094 + v * 1.5;
                    for (double x = 0; x < len; x += g * 0.7) {
                        double u = x / len, a = turn + 2.6 * u + 0.25 * Math.sin(v * 5 - u * 7 + n), r = (0.42 * Math.sin(Math.min(1, u * 3) * Math.PI / 2) + 0.16 * u + 0.05 * Math.sin(v * 7 - u * 9 + n * 2)) * big;
                        double y = cy + (-0.55 * Math.sin(Math.min(1, u * 2.4) * Math.PI) * (n == 1 ? 1.3 : 0.7) + 1.75 * u * u * k) * big, w = 0.2 * Math.pow(1 - u, 0.7) * Math.min(1, u * 5 + 0.2) * big;
                        for (double d = -w; d <= w; d += g * 0.8) {
                            double q = Math.abs(d) / w, yy = y + d * 0.9, b = a - d * 0.9;
                            if (yy > 0.02) px.put(cx + Math.cos(b) * r, yy, cz + Math.sin(b) * r, q < 0.5 - 0.6 * u ? hot : q < 0.85 - 0.5 * u ? light : full);
                        }
                    }
                }
            }
            case SHROUD -> {
                double tide = Math.floor(v / 0.8);
                if (l.floor && k > 0.4) wave(px, id + (long) tide, v - tide * 0.8, 1.1 + 1.7 * k, 0.55 * k, c, big);
                // It wells up and over: swells roll out from the chest over the shoulders and down, one long one after another, higher with the tide.
                for (double u = 0.05; u < 1; u += 0.024) {
                    double r = (0.12 + 0.72 * Math.pow(u, 0.75) * (0.5 + 0.5 * k)) * big;
                    int round = (int) (Math.PI * 2 * r / g / 0.85);
                    for (int i = 0; i < round; i++) {
                        double a = Math.PI * 2 * i / round, roll = Math.sin(u * 8.5 - v * 3.1 + 1.1 * Math.sin(a * 2 + v * 0.7) + 0.6 * Math.sin(a * 5 - v)), edge = 0.52 - 0.5 * k + 0.35 * u;
                        if (roll < edge) continue;
                        double y = cy + (0.62 * k * Math.sin(Math.min(1, u * 1.5) * Math.PI) + 0.12 * roll - 1.15 * u * u) * big, crest = (roll - edge) / (1.02 - edge);
                        if (y > 0.02) px.put(cx + Math.cos(a) * r, y, cz + Math.sin(a) * r, crest > 0.75 ? hot : crest > 0.4 ? light : full);
                    }
                }
            }
            case NIGHT -> {
                // The heart of it, louder and closer together; a blade off every beat; then it can't be held, and it's nothing but blades.
                double every = 0.42, lap = Math.floor(v / every), b = thump((v - lap * every) * 0.7);
                px.ball(cx, cy, cz, (0.07 + 0.2 * b * (0.5 + k)) * big, BODY[c]);
                for (int n = 0; n < 2; n++) thrown(px, heart, id + ((long) lap - n) * 613L, v - (lap - n) * every, 0.6 + 0.9 * k, 0.16 + 0.16 * k, c, big);
                if (k > 0.55) {
                    double fast = Math.floor(v / 0.055);
                    for (int n = 0; n < 8; n++) thrown(px, heart, id + ((long) fast - n) * 7919L + 5, v - (fast - n) * 0.055, 0.8 + 1.5 * hash(id + ((long) fast - n)), 0.34 * k, c, big);
                }
            }
            case CINDER -> {
                // After the breath: it streams up out of the chest, no two of them alike, drifting as embers do, thinning as it burns down.
                double lap = Math.floor(v / 0.34);
                for (int n = 0; n < 2; n++) sparks(px, heart, id + ((long) lap - n) * 101L, v - (lap - n) * 0.34, (int) (40 * k), 0.8 + 1.8 * k, c, big);
                for (int n = 0; n < 64; n++) {
                    double at = v * (0.55 + 0.5 * hash(id + n)) + hash(id + n * 3L), u = at % 1;
                    long own = id + n * 131L + (long) at * 977L;
                    if (hash(own) > k * 1.05 || at - u > 0 && v < 0.2) continue;
                    double a = Math.PI * 2 * hash(own + 1) + 1.1 * Math.sin(u * 4 + n), d = (0.08 + 0.4 * Math.sin(Math.min(1, u * 2) * Math.PI / 2) + 0.12 * Math.sin(u * 7 + n) * u) * big;
                    double y = cy + ((hash(own + 2) - 0.45) * 0.9 * Math.min(1, u * 3) + 1.1 * u * u) * big, size = (0.05 + 0.05 * hash(own + 3)) * Math.sin(Math.PI * Math.min(1, 0.2 + u * 0.8));
                    for (int i = 0; i < 4; i++) if (y - i * g > 0.02) px.ball(cx + Math.cos(a - i * 0.06) * d, y - i * g * 0.8, cz + Math.sin(a - i * 0.06) * d, size * (1 - i / 5.0), u < 0.25 ? hot : u < 0.6 ? light : full);
                }
            }
            case VOID, INFINITY, DRAGON, BLOOM, KOTODAMA, MURMUR, ONI -> { } // (all in the burst: see AuraForms)
            default -> {
                // Each arc keeps its own time: some hang on, some are gone in a blink. And when it breaks loose, they're thick, and it's all of them.
                boolean loose = k > 0.8;
                for (int n = 0; n < 12; n++) {
                    double every = 0.07 + 0.19 * hash(id + n * 3L);
                    long beat = id + n * 101L + (long) (v / every) * 17;
                    if (hash(beat) > 0.15 + 0.8 * k) continue;
                    double a = Math.PI * 2 * hash(beat + 1), far = (0.5 + 1.7 * k * hash(beat + 2)) * big, end = hash(beat + 4) < 0.45 ? 0.03 : cy + (1.6 * hash(beat + 3) - 0.5) * k * big;
                    Vec3d was = heart;
                    for (int i = 1; i <= 6; i++) {
                        double u = i / 6.0, b = a + (hash(beat + i * 3L) - 0.5) * 0.7, y = MathHelper.lerp(Math.pow(u, 1.5), cy, end) + (i < 6 ? (hash(beat + i * 5L) - 0.5) * 0.3 : 0);
                        Vec3d p = new Vec3d(cx + Math.cos(b) * far * u, Math.max(0.03, y), cz + Math.sin(b) * far * u);
                        px.line(was, p, i < 3 ? hot : light);
                        if (loose) px.line(was.add(0, g, 0), p.add(0, g, 0), hot);
                        was = p;
                    }
                }
            }
        }
        if (inside) px.thin((x, y, z) -> x * x + z * z < 0.8 && y < 2.2 * big ? 0 : 1);
    }

    /** What's going on round someone who's just let theirs out, if anything is (see Focus: it's drawn over the dusk too). */
    @Override
    public Pixels show(int id, Vec3d[] mid) {
        Lit l = LIT.get(id);
        if (l == null || l.show == null || l.mid == null || l.flow <= 0 && l.burst <= 0.03 && (!l.on || net.pglol.kata.client.Clock.now() - l.since > 1_400_000_000L)) return null;
        mid[0] = l.mid;
        return l.show;
    }

    @Override
    public boolean again(int id, java.util.function.Consumer<Pixels> with, Vec3d[] mid, int[] crest) {
        Lit l = LIT.get(id);
        if (l == null || l.level < 0.03f || l.px == null || l.mid == null || net.pglol.kata.client.Clock.now() - l.drawn > 100_000_000L) return false;
        mid[0] = l.mid;
        crest[0] = l.crest;
        with.accept(l.px);
        return true;
    }

    /** None of it inside them. The rest's the same all round, whoever's looking and from wherever. */
    private static void clear(Pixels px, Vec3d at, java.util.List<Hitbox.Box> body) {
        px.thin((x, y, z) -> {
            double wx = x + at.x, wy = y + at.y, wz = z + at.z;
            for (Hitbox.Box o : body) {
                double dx = wx - o.c().x, dy = wy - o.c().y, dz = wz - o.c().z;
                if (Math.abs(dx * o.ay().x + dy * o.ay().y + dz * o.ay().z) < o.hy() && Math.abs(dx * o.ax().x + dy * o.ax().y + dz * o.ax().z) < o.hx()
                    && Math.abs(dx * o.az().x + dy * o.az().y + dz * o.az().z) < o.hz()) return 0;
            }
            return 1;
        });
    }

    // ---- Shroud: a skin of water in small plates laid round every part of them, whatever they're doing, light running up it.
    // Each part's is hung on a spring of its own: it drags behind, stretches out after them, swings past and settles

    private static void veil(Pixels px, Lit l, java.util.List<Hitbox.Box> body, Vec3d at, int c, double t, double dt, double big) {
        int n = body.size();
        if (l.rings == null || l.kind != SHROUD || l.rings.length != n || n > 0 && l.rings[0].distanceTo(body.get(0).c()) > 5) {
            l.rings = new Vec3d[n];
            l.going = new Vec3d[n];
            for (int i = 0; i < n; i++) {
                l.rings[i] = body.get(i).c();
                l.going[i] = Vec3d.ZERO;
            }
            l.kind = SHROUD;
        }
        double g = px.g;
        int dim = mix(BODY[c], 0x101828, 0.3f), light = mix(BODY[c], EDGE[c], 0.5f), hot = mix(EDGE[c], 0xFFFFFF, 0.6f);
        double heave = felt(l, SHROUD);
        // (in small steps, so it's as soft at any frame rate)
        int steps = Math.max(1, (int) Math.ceil(dt / 0.012));
        Bit b = new Bit();
        for (int i = 0; i < n; i++) {
            Hitbox.Box o = body.get(i);
            for (int k = 0; k < steps; k++) {
                double d = dt / steps;
                l.going[i] = l.going[i].add(o.c().subtract(l.rings[i]).multiply(230 * d)).multiply(Math.exp(-10 * d));
                l.rings[i] = l.rings[i].add(l.going[i].multiply(d));
            }
            Vec3d lag = l.rings[i].subtract(o.c());
            double most = 0.2 * big, much = lag.length();
            if (much > most) {
                lag = lag.multiply(most / much);
                l.rings[i] = o.c().add(lag);
                much = most;
            }
            // (striking: it gathers round that limb, in rings running down it, and draws in everywhere else)
            double arm = 0;
            if (l.limb != null) for (int q = 0; q < 2; q++) arm = Math.max(arm, l.hit * (1 - MathHelper.clamp((o.c().distanceTo(l.limb[q].lerp(l.limb[q + 1], 0.5)) - 0.12) * 8, 0, 1)));
            double held = l.limb == null ? 0 : l.hit * (1 - arm);
            Vec3d behind = much < 0.001 ? Vec3d.ZERO : lag.multiply(1 / much);
            boolean head = o.part() == net.pglol.kata.Fighting.Part.HEAD;
            double reach = o.hy() + (head ? 0.1 : 0.03);
            int rows = Math.max(2, (int) (reach * 2 / g)), round = Math.max(8, (int) ((o.hx() + o.hz() + 0.3) * 4 / g));
            for (int v = 0; v <= rows; v++) for (int q = 0; q < round; q++) {
                double y = -reach + v * g, a = Math.PI * 2 * q / round, ca = Math.cos(a), sa = Math.sin(a);
                // (a box with its corners taken off, drawn in over the top of the head)
                double in = head && y > o.hy() - 0.1 ? Math.sqrt(Math.max(0, 1 - Math.pow((y - o.hy() + 0.1) / 0.24, 2))) : 1;
                double ex = Math.signum(ca) * Math.pow(Math.abs(ca), 0.55) * in, ez = Math.signum(sa) * Math.pow(Math.abs(sa), 0.55) * in;
                double high = o.c().y - at.y + o.ay().y * y;
                // What runs up it: the skin swells where a wave is, and is bare in the troughs.
                double wave = Math.sin(high * 6.5 - t * 4.6 + 1.1 * Math.sin(a + t * 0.9 + i)), chop = Math.sin(a * 2 - t * 2.3 + high * 4);
                double ring = arm < 0.02 ? 0 : Math.sin(l.limb[0].distanceTo(o.c().add(o.ay().multiply(y))) * 13 - t * 26);
                double gap = (0.022 + 0.014 * wave + 0.006 * chop + 0.07 * heave * (0.5 + 0.5 * wave)) * (1 - 0.4 * held) + arm * (0.03 + 0.04 * ring);
                long plate = (long) (q / 4) * 7919 + v / 2 * 104729L + i * 31L;
                double h = hash(plate);
                if ((wave < -0.35 ? h > 0.16 : wave < 0.3 ? h > 0.6 : h > 0.9) && !(arm > 0.3 && ring > 0 && h < 0.92) || h < 0.75 * held) continue;
                Vec3d p = o.c().add(o.ax().multiply(ex * (o.hx() + gap))).add(o.ay().multiply(y)).add(o.az().multiply(ez * (o.hz() + gap)));
                // Drawn out: the side it's dragging on goes the furthest, the side it's leading with hardly at all.
                double back = much < 0.001 ? 0 : 0.5 + 0.5 * p.subtract(o.c()).normalize().dotProduct(behind);
                p = p.add(lag.multiply(0.15 + 1.1 * back * back));
                b.x = p.x;
                b.y = p.y;
                b.z = p.z;
                if (arm > 0.05) {
                    // The striking limb wears it: solid, swept to a fin off the back of it.
                    Vec3d line = l.limb[2].subtract(l.limb[0]);
                    double off = line.length(), fin = off < 0.05 ? 0 : MathHelper.clamp(-p.subtract(o.c()).dotProduct(line) / off * 5 + 0.3, 0, 1) * arm * (0.22 + 0.2 * h) * (h > 0.45 ? 1 : 0);
                    if (fin > 0.01) {
                        b.x -= line.x / off * fin;
                        b.y += -line.y / off * fin + 0.25 * fin;
                        b.z -= line.z / off * fin;
                    }
                }
                if (l.run > 0.02) {
                    // Flat out it's drawn thin over the front of them and off the back into a swallow's tail.
                    double rx = b.x - at.x, ry = b.y - at.y - 0.95 * big, rz = b.z - at.z, steep = Math.abs(l.heading.y), side = rx * l.across.x + ry * l.across.y + rz * l.across.z, f = MathHelper.clamp((rear(l, rx, b.y - at.y, rz, big) + 0.05) / 0.42, 0, 1) * l.run;
                    Vec3d over = over(l);
                    double lift = rx * over.x + ry * over.y + rz * over.z, up = (MathHelper.lerp(steep, high > 0.75 ? 0.25 : -0.4, Math.signum(lift) * 0.14) * big - lift) * f * f * 0.8;
                    double far = f * f * (0.75 + 0.15 * Math.sin(t * 9 + high * 5)) * (0.45 + 0.55 * h), to = (Math.signum(side) * 0.34 * big - side) * f * 0.85;
                    b.x += -l.heading.x * far + l.across.x * to + over.x * up;
                    b.y += -l.heading.y * far + l.across.y * to + over.y * up;
                    b.z += -l.heading.z * far + l.across.z * to + over.z * up;
                }
                around(b, body, 0.01);
                px.put(b.x - at.x, b.y - at.y, b.z - at.z, wave > 0.85 || arm > 0.3 && ring > 0.6 ? hot : wave > 0.3 || arm > 0.3 && ring > 0 ? light : wave > -0.35 ? BODY[c] : dim);
            }
        }
    }

    // ---- Storm: nothing in it settles. Slashes of it tear round them on any slant, start flat out, stop dead, kink and are gone;
    // dark shreds among them; and it discharges: forked bolts off them into the floor and the air, in fits, with lulls between

    private static final int GLOOM = 0x170D26;

    private static void gale(Pixels px, LivingEntity e, java.util.List<Hitbox.Box> body, int c, Lit l, double yaw, double t, double tall, double wide, double big, float swell) {
        int light = mix(BODY[c], EDGE[c], 0.6f), hot = mix(EDGE[c], 0xFFFFFF, 0.75f);
        Vec3d blow = l.blow.multiply(1 - l.run), at = l.at;
        double g = px.g;
        int id = e.getId();
        if (body.isEmpty()) return;
        // (it comes in fits: a third of the time it's all but holding its breath)
        double fit = hash((long) Math.floor(t * 2.3) * 31 + id), rage = fit < 0.3 ? 0.45 : fit < 0.7 ? 0.8 : 1.15;
        rage = Math.min(1.3, rage + 0.5 * swell + 0.4 * l.hit);
        for (int k = 0; k < 30; k++) {
            double life = t * (2.6 + 2.6 * hash(k * 17L + id)) + hash(k * 71L + id), p = life % 1;
            long lap = (long) Math.floor(life) * 977 + k * 131L + id;
            if (hash(lap + 9) > 0.62 * rage) continue;
            boolean dark = k % 3 == 0, on = l.limb != null && k % 5 < 3;
            // Flat out and then nothing: most of the way in the first third of its life; the tail comes after it the same.
            double head = 1 - Math.pow(1 - Math.min(1, p * 1.5), 3), tail = p < 0.3 ? 0 : 1 - Math.pow(1 - (p - 0.3) / 0.7, 2.2);
            double way = (hash(lap + 1) < 0.5 ? -1 : 1) * (1.7 + 2.6 * hash(lap + 2)), from = Math.PI * 2 * hash(lap + 3);
            // It runs over them, up or down one part, round it as it goes, close as it can get.
            Hitbox.Box o = body.get((int) (hash(lap + 4) * body.size()));
            if (o.part() == net.pglol.kata.Fighting.Part.HEAD && k % 2 == 0) o = body.get(k % body.size());
            double down = hash(lap + 5) < 0.5 ? -1 : 1;
            int n = (int) ((o.hy() * 2 + Math.abs(way) * (o.hx() + o.hz()) * 0.8) / (g * 0.75)) + (int) (14 * l.run);
            for (int i = 0; i < n; i++) {
                double u = i / (double) n;
                if (u < tail || u > head) continue;
                // It doesn't curve, it's struck: straight for a bit, then off at another height.
                double q = u * 6, part = Math.floor(q), f = q - part;
                double kr = MathHelper.lerp(f, hash(lap * 7 + (long) part), hash(lap * 7 + (long) part + 1)) - 0.5, ky = MathHelper.lerp(f, hash(lap * 11 + (long) part), hash(lap * 11 + (long) part + 1)) - 0.5;
                Vec3d here = off(o, from + way * u + 1.2 * kr, MathHelper.clamp(down * (1 - 2 * u) + 0.7 * ky, -1, 1), 0.02 + 0.09 * Math.abs(kr) * wide).subtract(at);
                // (whipped off behind as they go, the end of it first)
                double off = u * u * l.run, lag = u * u;
                double x = here.x + blow.x * lag - l.heading.x * 0.9 * off, y = here.y + blow.y * lag + 0.3 * ky * off - l.heading.y * 0.9 * off, z = here.z + blow.z * lag - l.heading.z * 0.9 * off;
                if (on) {
                    // Striking: wound round the limb and running down it to the end.
                    Vec3d to = along(l.limb, 0.08 + 0.86 * u), line = l.limb[2].subtract(l.limb[0]), sd = line.crossProduct(new Vec3d(0, 1, 0));
                    if (sd.lengthSquared() > 0.001) {
                        sd = sd.normalize();
                        Vec3d up = sd.crossProduct(line.normalize());
                        double turn = from + way * 2.4 * u, out = 0.15 + 0.12 * Math.abs(kr);
                        to = to.add(sd.multiply(Math.cos(turn) * out)).add(up.multiply(Math.sin(turn) * out)).subtract(at);
                        x += (to.x - x) * l.hit;
                        y += (to.y - y) * l.hit;
                        z += (to.z - z) * l.hit;
                    }
                }
                if (y < 0.03) y = 0.03;
                double fresh = head - u;
                int rgb = dark ? fresh < 0.06 ? light : GLOOM : fresh < 0.3 ? hot : fresh < 0.6 ? light : BODY[c];
                px.put(x, y, z, rgb);
                if (dark || k % 4 == 1) px.put(x, y + g, z, rgb);
            }
        }
        // The bolts: each there for a twentieth of a second or two, brightest first, into whatever's really there to be struck.
        long now = net.pglol.kata.client.Clock.now();
        for (int j = 0; j < 6; j++) {
            long lap = (long) Math.floor(t * (8.5 + j * 0.9) + j * 0.37) * 613 + j * 97L + id;
            if (lap == l.beats[j]) continue;
            l.beats[j] = lap;
            if (hash(lap) < 0.34 * rage * rage && l.bolts.size() < 8) {
                Bolt b = strike(e, at, yaw, lap, big);
                if (b != null) l.bolts.add(b);
            }
        }
        l.bolts.removeIf(b -> now - b.born > (b.who != null ? 420_000_000L : b.metal ? 200_000_000L : 110_000_000L));
        for (Bolt b : l.bolts) {
            double age = (now - b.born) / 1e9, p = age / 0.1;
            Vec3d to = b.to;
            if (b.who != null) to = b.who.getLerpedPos(MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(false)).add(b.to);
            to = to.subtract(at);
            if (p < 1 || b.metal && age < 0.2 && hash(b.seed + (long) (age * 30)) < 0.6) {
                Vec3d from = b.from.multiply(big), line = to.subtract(from);
                int rgb = p < 0.45 ? 0xFFFFFF : p < 0.75 ? hot : light;
                long seed = b.seed + (long) (age * 24) * 7919;
                Vec3d split = bolt(px, from, to, seed, rgb, p < 0.6);
                bolt(px, split, split.add(line.multiply(0.42).rotateY(hash(b.seed + 7) < 0.5 ? 0.8f : -0.8f)), seed + 50, light, false);
            }
            if (b.who != null) crawl(px, b, at, age, hot, light);
            else {
                // Where it goes in it scatters over what it's hit: wide and flat on water, long on metal.
                Vec3d up = b.face, one = Math.abs(up.y) > 0.5 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0), two = up.crossProduct(one);
                double wideness = b.water ? 0.75 : b.metal ? 0.5 : 0.27;
                int arms = b.water ? 9 : 6;
                for (int q = 0; q < arms; q++) {
                    double a = Math.PI * 2 * q / arms + hash(b.seed + 8), reach = wideness * (0.5 + 0.5 * hash(b.seed + 20 + q)) * Math.min(1, 0.35 + p * 0.8), bend = 0;
                    for (int i = 1; i * g < reach; i++) {
                        if (i % 3 == 0) bend += hash(b.seed + q * 31L + i + (long) (age * 24) * 131) < 0.5 ? 0.5 : -0.5;
                        double w1 = Math.cos(a + bend * 0.5) * i * g, w2 = Math.sin(a + bend * 0.5) * i * g;
                        if (p > 0.5 && i * g < reach * (p - 0.5)) continue;
                        px.put(to.x + one.x * w1 + two.x * w2 + up.x * 0.02, to.y + one.y * w1 + two.y * w2 + up.y * 0.02, to.z + one.z * w1 + two.z * w2 + up.z * 0.02, i * g < reach * 0.5 ? hot : light);
                    }
                }
            }
        }
    }

    /** A bolt: off the body from there (from its middle, for someone 1.8 tall), into that (in the world; or from the feet of whoever it's struck). */
    private static final class Bolt {
        Vec3d from, to, face;
        LivingEntity who;
        boolean metal, water;
        long seed, born;
    }

    /** What it goes for: someone close by, or whatever's round about, metal and water before the rest. Only ever for show. */
    private static Bolt strike(LivingEntity e, Vec3d at, double yaw, long lap, double big) {
        Bolt b = new Bolt();
        b.seed = lap;
        b.born = net.pglol.kata.client.Clock.now();
        var world = e.getWorld();
        Vec3d mid = at.add(0, 1.05 * big, 0);
        if (hash(lap + 11) < 0.5) {
            LivingEntity near = null;
            for (LivingEntity o : world.getEntitiesByClass(LivingEntity.class, e.getBoundingBox().expand(3.6), o -> o != e && o.isAlive() && !o.isInvisible() && !o.isSpectator()))
                if ((near == null || hash(lap + o.getId()) > hash(lap + near.getId())) && o.squaredDistanceTo(e) < 3.6 * 3.6 && e.canSee(o)) near = o;
            if (near != null) {
                b.who = near;
                b.to = new Vec3d((hash(lap + 12) - 0.5) * 0.4, near.getHeight() * (0.3 + 0.5 * hash(lap + 13)), (hash(lap + 14) - 0.5) * 0.4);
                Vec3d way = near.getPos().subtract(at);
                way = new Vec3d(way.x, 0, way.z);
                way = way.lengthSquared() < 1e-4 ? new Vec3d(1, 0, 0) : way.normalize();
                b.from = new Vec3d(way.x * 0.4, 0.7 + 0.7 * hash(lap + 5), way.z * 0.4);
                return b;
            }
        }
        double best = -1;
        for (int i = 0; i < 9; i++) {
            // (all round but straight out in front, where there's someone to watch)
            double a = yaw + Math.PI + (hash(lap + 40 + i) - 0.5) * Math.PI * 1.45, dip = -1.1 + 1.7 * hash(lap + 60 + i), far = 3.4 * big;
            Vec3d way = new Vec3d(Math.cos(a) * Math.cos(dip), Math.sin(dip), Math.sin(a) * Math.cos(dip));
            var hit = world.raycast(new net.minecraft.world.RaycastContext(mid, mid.add(way.multiply(far)), net.minecraft.world.RaycastContext.ShapeType.OUTLINE, net.minecraft.world.RaycastContext.FluidHandling.ANY, e));
            if (hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS) continue;
            var state = world.getBlockState(hit.getBlockPos());
            var sound = state.getSoundGroup();
            boolean metal = sound == net.minecraft.sound.BlockSoundGroup.METAL || sound == net.minecraft.sound.BlockSoundGroup.CHAIN || sound == net.minecraft.sound.BlockSoundGroup.LANTERN || sound == net.minecraft.sound.BlockSoundGroup.COPPER
                || sound == net.minecraft.sound.BlockSoundGroup.ANVIL || sound == net.minecraft.sound.BlockSoundGroup.NETHERITE || sound == net.minecraft.sound.BlockSoundGroup.COPPER_GRATE, water = !state.getFluidState().isEmpty();
            double score = (metal ? 1.4 : water ? 0.9 : 0) + hash(lap + 80 + i) + 0.7 * (1 - hit.getPos().distanceTo(mid) / far);
            if (score <= best) continue;
            best = score;
            b.to = hit.getPos();
            b.face = Vec3d.of(hit.getSide().getVector());
            b.metal = metal;
            b.water = water;
            b.from = new Vec3d(Math.cos(a) * 0.42, 0.5 + hash(lap + 5), Math.sin(a) * 0.42);
        }
        return best < 0 ? null : b;
    }

    /** Someone struck: it runs over them, round one part and then another, and is gone. */
    private static void crawl(Pixels px, Bolt b, Vec3d at, double age, int hot, int light) {
        var body = Hitbox.of(b.who, MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(false));
        if (body.isEmpty() || age > 0.42) return;
        long beat = (long) (age * 26) * 7919 + b.seed;
        for (int k = 0; k < 4; k++) {
            if (hash(beat + k) < age * 1.6) continue;
            Hitbox.Box o = body.get((int) (hash(beat + k * 17L) * body.size()));
            double a = Math.PI * 2 * hash(beat + k * 23L), y = 1 - 2 * hash(beat + k * 29L);
            Vec3d was = off(o, a, y, 0.04);
            for (int i = 1; i <= 5; i++) {
                a += 0.55;
                Vec3d p = off(o, a, MathHelper.clamp(y + (i % 2 == 0 ? 0.35 : -0.35) * hash(beat + k * 31L + i), -1, 1), 0.04);
                px.line(was.subtract(at), p.subtract(at), i < 3 ? hot : light);
                was = p;
            }
        }
    }

    /** One bolt, bent at every joint; hands back where it forks. */
    private static Vec3d bolt(Pixels px, Vec3d from, Vec3d to, long seed, int rgb, boolean thick) {
        // Straight runs and hard corners, to one side and then the other.
        int parts = 5;
        double loose = from.distanceTo(to) * 0.15;
        Vec3d line = to.subtract(from), side = line.crossProduct(new Vec3d(hash(seed) - 0.5, 0.4, hash(seed + 1) - 0.5));
        side = side.lengthSquared() < 1e-6 ? new Vec3d(1, 0, 0) : side.normalize();
        Vec3d was = from, split = from;
        for (int i = 1; i <= parts; i++) {
            Vec3d p = i == parts ? to : from.lerp(to, (i + 0.5 * hash(seed * 3 + i) - 0.25) / parts).add(side.multiply((i % 2 == 0 ? 1 : -1) * loose * (0.45 + 0.75 * hash(seed * 5 + i))));
            px.line(was, p, rgb);
            if (thick) px.line(was.add(0, px.g, 0), p.add(0, px.g, 0), rgb);
            if (i == 2) split = p;
            was = p;
        }
        return split;
    }

    /** Yours, flat, behind you on the menu's picture of you (feet at x, y; a block is `size` across). */
    @Override
    public void preview(net.minecraft.client.gui.DrawContext c, float x, float y, float size, float a) {
        int style = Math.max(0, mine()), t = Look.mine(Look.TINT), f = (int) (net.pglol.kata.client.Clock.now() / 1e9 * FPS) & FRAMES - 1;
        if (style > STORM) {
            // (the rarer ones as they're worn, seen from straight in front: the furthest first)
            double t2 = net.pglol.kata.client.Clock.now() / 1e9 % 10000;
            Vec3d heart = new Vec3d(0, 1.25, 0);
            SHOWN.clear();
            AuraForms.low = 0.02;
                if (style == VOID) AuraSkin.sink(SHOWN, MODEL, STOOD, Vec3d.ZERO, t, t2, 1, 1);
            else if (style == INFINITY) AuraSkin.slowed(SHOWN, MODEL, STOOD, Vec3d.ZERO, t, t2, 1, 1);
            else if (style == DRAGON) {
                MODEL.wound = t2 * 2.3;
                AuraForms.coil(SHOWN, MODEL, Vec3d.ZERO, heart, t, t2, 1, 1, 7);
            } else if (style == KOTODAMA) AuraSkin.sound(SHOWN, MODEL, STOOD, Vec3d.ZERO, heart, t, t2, 1, 1);
            else if (style == MURMUR) {
                MODEL.wound = t2 * 2.3;
                AuraKin.murmur(SHOWN, MODEL, STOOD, Vec3d.ZERO, heart, t, t2, 1, 1, 7);
            } else if (style == ONI) AuraSkin.strain(SHOWN, MODEL, STOOD, Vec3d.ZERO, heart, t, t2, 1, 1);
            else AuraSkin.swelling(SHOWN, MODEL, STOOD, Vec3d.ZERO, t, t2, 1, 1);
            java.util.List<double[]> all = new java.util.ArrayList<>();
            SHOWN.each((ax, ay, az, rgb) -> all.add(new double[] {ax, ay, az, rgb}));
            all.sort(java.util.Comparator.comparingDouble(p -> p[2]));
            float block = size * 1.2f, half = (float) (SHOWN.g * block / 2);
            for (double[] p : all) {
                int cx = Math.round(x + (float) p[0] * block - half), cy = Math.round(y - (float) p[1] * block - half), wide = Math.max(1, Math.round(half * 2));
                c.fill(cx, cy, cx + wide, cy + wide, (int) (a * 255) << 24 | (int) p[3]);
            }
            return;
        }
        int w = (int) (CELL * size), px = (int) (x - w / 2f), py = (int) (y - w);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        for (int lay = 0; lay < 2; lay++) {
            int rgb = lay == 0 ? style == NIGHT ? 0x0D0B13 : BODY[t] : style == NIGHT ? mix(EDGE[t], BODY[t], 0.5f) : EDGE[t];
            c.setShaderColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, a * (lay == 0 ? 0.8f : 1));
            c.drawTexture(SHEET, px, py, w, w, f * 64, (style * 2 + lay) * 64, 64, 64, 1024, 640);
        }
        c.setShaderColor(1, 1, 1, 1);
    }

    static int mix(int a, int b, float k) {
        return (int) MathHelper.lerp(k, a >> 16 & 255, b >> 16 & 255) << 16 | (int) MathHelper.lerp(k, a >> 8 & 255, b >> 8 & 255) << 8 | (int) MathHelper.lerp(k, a & 255, b & 255);
    }
}
