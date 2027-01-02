package net.pglol.katamod.client.story;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.pglol.katamod.Cast;

/** The dog about the place: its run round the player and in at the door, and then its quiet life in the living room. Only you see yours. */
final class HouseDog {
    /** Its run, by the scene's clock: when, and where (the plan's x and z). The same place twice: it stands there between. */
    private static final double[][] RUN = {
        {0, 230.8, 232.2}, {5, 230.8, 232.2}, {5.6, 229.6, 231.5}, {6.2, 228.5, 232.3}, {6.7, 229.4, 232.3}, {7.1, 230.2, 231.5}, {7.5, 229.6, 230.0}, {8.1, 227.4, 228.5}, {8.9, 222.6, 228.3},
        {9.4, 219.9, 229.6}, {9.8, 218.75, 231.3}, {10.2, 218.5, 232.8}, {10.6, 219.3, 233.62}, {11.0, 220.5, 233.15}, {11.45, 220.5, 231.95}, {13.6, 220.5, 231.95},
        {14.05, 220.2, 230.4}, {14.55, 221.6, 228.7}, {15.3, 226.2, 228.3}, {15.9, 229.1, 229.5}, {16.45, 229.6, 232.4}, {17.0, 229.6, 235.4}, {17.5, 229, 236.8},
        {18.0, 228.5, 238.4}, {18.5, 228.5, 240.2}, {19.0, 227.4, 241.4}, {19.6, 225.5, 241.5}};
    static final double OVER = 19.6;
    /** Where it goes about at home, one after another along the way between the furniture. */
    private static final double[][] HOME = {{225.5, 241.5}, {228.45, 241.4}, {228.5, 239}, {229.7, 237}, {231.6, 240}, {231.4, 245}};
    private static final double FLOOR = 5;

    private final Dog dog = new Dog();
    Vec3d at = Vec3d.ZERO;
    private float yaw, sit, bow, cock, wag, pant, look, nod, bark, blink, going;
    private double was = -1;
    private boolean home;
    private int node, to;
    private double until, next, barkAt = -9, greeted = -99, clock, cockUntil;
    private float cockWant;
    private int steps;

    private static Vec3d plan(double x, double z) {
        return Cast.at(x, FLOOR, z);
    }

    /** At home already, sat in its corner. */
    void settle() {
        home = true;
        at = plan(HOME[0][0], HOME[0][1]);
        node = to = 0;
        sit = 1;
        yaw = -130;
        until = clock + 6;
    }

    private static Vec3d along(double t) {
        int n = RUN.length;
        if (t <= RUN[0][0]) return plan(RUN[0][1], RUN[0][2]);
        if (t >= RUN[n - 1][0]) return plan(RUN[n - 1][1], RUN[n - 1][2]);
        int i = 0;
        while (RUN[i + 1][0] < t) i++;
        double h = RUN[i + 1][0] - RUN[i][0], u = (t - RUN[i][0]) / h, u2 = u * u, u3 = u2 * u;
        double[] o = new double[2];
        for (int k = 1; k < 3; k++) o[k - 1] = (2 * u3 - 3 * u2 + 1) * RUN[i][k] + (u3 - 2 * u2 + u) * h * slope(i, k) + (3 * u2 - 2 * u3) * RUN[i + 1][k] + (u3 - u2) * h * slope(i + 1, k);
        return plan(o[0], o[1]);
    }

    private static double slope(int i, int k) {
        if (i == 0 || i == RUN.length - 1 || still(i, i - 1) || still(i, i + 1)) return 0;
        return (RUN[i + 1][k] - RUN[i - 1][k]) / (RUN[i + 1][0] - RUN[i - 1][0]);
    }

    private static boolean still(int a, int b) {
        return RUN[a][1] == RUN[b][1] && RUN[a][2] == RUN[b][2];
    }

    private static float bump(double t, double a, double b) {
        return t <= a || t >= b ? 0 : MathHelper.sin((float) ((t - a) / (b - a) * Math.PI));
    }

    private void sound(SoundEvent s, float volume, float pitch) {
        var w = MinecraftClient.getInstance().world;
        if (w != null) w.playSound(at.x, at.y + 0.3, at.z, s, SoundCategory.NEUTRAL, volume, pitch, false);
    }

    private void bark(float volume, float pitch) {
        barkAt = clock;
        sound(SoundEvents.ENTITY_WOLF_AMBIENT, volume, pitch);
    }

    /** What the server last said of it (see Home.Dog): where, what it's at, and whom it's looking at. */
    private Vec3d told;
    private int doing, eyes = -1;
    private long toldAt;

    void told(net.pglol.katamod.Home.Dog m) {
        if (told == null && !home || at.squaredDistanceTo(m.at()) > 64) {
            at = m.at();
            yaw = m.yaw();
        }
        home = true;
        told = m.at();
        if (m.doing() == net.pglol.katamod.Home.GREET && doing != m.doing()) {
            bark(0.45f, 1.4f);
            greeted = clock;
        }
        doing = m.doing();
        eyes = m.eyes();
        toldAt = System.nanoTime();
    }

    /** Somebody's telling us where it is. */
    boolean live() {
        return told != null && System.nanoTime() - toldAt < 4_000_000_000L;
    }

    /** On by this much of a second. t: the scene's clock; you: where you are (your feet). */
    void tick(double t, float dt, Vec3d you) {
        clock += dt;
        Vec3d from = at;
        float up = 0, lean = 0, wantSit = 0, wantBow = 0, wantCock = 0, wantWag = 0.25f, wantPant = 0, wantLook = 0, wantNod = 0;
        float face = Float.NaN;
        double far = you.distanceTo(at);
        if (live()) {
            // Where it's been told, smoothed over between one word and the next.
            at = at.lerp(told, 1 - Math.exp(-dt * 9));
            Vec3d who = you;
            var w = MinecraftClient.getInstance().world;
            if (w != null && eyes >= 0 && w.getEntityById(eyes) != null) who = w.getEntityById(eyes).getPos();
            boolean still = going < 0.35f;
            double near = who.distanceTo(at);
            wantSit = still && (doing == net.pglol.katamod.Home.SIT || doing == net.pglol.katamod.Home.GREET && clock - greeted > 2.2) ? 1 : 0;
            if (still && eyes >= 0 && near < 24) {
                face = facing(who);
                wantNod = (float) MathHelper.clamp(-30 + near * 5, -26, 0);
            }
            if (doing == net.pglol.katamod.Home.GREET) wantBow = clock - greeted > 0.5 && clock - greeted < 1.4 ? 1 : 0;
            wantWag = clock - greeted < 6 || doing == net.pglol.katamod.Home.GREET ? 1 : eyes >= 0 && near < 5 ? 0.55f : 0.1f;
            wantPant = going > 2.4f || clock % 40 < 9 ? 0.8f : 0;
            if (still && clock > next) {
                next = clock + 6 + Math.random() * 10;
                cockUntil = clock + 1.6;
                cockWant = Math.random() < 0.5 ? 16 : -16;
            }
            wantCock = still && clock < cockUntil ? cockWant : 0;
        } else if (!home) {
            at = along(t);
            if (was < 0) from = at;
            up = 0.34f * bump(t, 9.95, 10.4) + 0.3f * bump(t, 10.75, 11.15);
            lean = 14 * (bump(t, 9.95, 10.15) - bump(t, 10.2, 10.4) + bump(t, 10.75, 10.93) - bump(t, 10.97, 11.15));
            wantBow = t > 11.6 && t < 12.45 ? 1 : 0;
            wantCock = t > 12.6 && t < 13.15 ? 17 : t > 13.15 && t < 13.5 ? -12 : 0;
            wantWag = t > 9 && t < 13.5 ? 1 : 0.5f;
            wantPant = t > 7 && !(t > 11.6 && t < 13.5) ? 1 : 0;
            if (t > 11.45 && t < 13.6) {
                face = facing(you);
                wantNod = -22;
            }
            for (double b : new double[] {5.3, 7.3, 11.85, 12.2, 14.1}) if (was < b && t >= b && was >= 0) bark(b < 8 ? 0.8f : 0.6f, b > 12 && b < 13 ? 1.5f : 1.35f);
            if (t >= OVER) {
                home = true;
                node = to = 0;
                until = clock + 3;
            }
        } else {
            Vec3d goal = plan(HOME[node][0], HOME[node][1]);
            double left = goal.distanceTo(at);
            boolean near = far < 4.5;
            if (left > 0.04) at = at.add(goal.subtract(at).multiply(Math.min(1, 1.15 * dt / left)));
            else if (node != to) node += Integer.signum(to - node);
            else if (clock > until) {
                // Up and off somewhere else in the room, now and then; to whoever's come in, if they have.
                until = clock + 9 + Math.random() * 16;
                to = near && far > 2 ? nearest(you) : (int) (Math.random() * HOME.length);
            } else {
                wantSit = until - clock > 1.2 ? 1 : 0;
                if (near) face = facing(you);
                if (near && clock - greeted > 90) {
                    wantSit = 0;
                    if (clock - barkAt > 1) bark(0.35f, 1.45f);
                    greeted = clock;
                }
                if (near && clock > next) {
                    next = clock + 5 + Math.random() * 9;
                    cockUntil = clock + 1.6;
                    cockWant = Math.random() < 0.5 ? 16 : -16;
                }
            }
            if (near) {
                wantWag = clock - greeted < 5 ? 1 : 0.55f;
                wantCock = clock < cockUntil ? cockWant : 0;
                wantNod = (float) MathHelper.clamp(-34 + far * 6, -30, 0);
            } else wantWag = 0.06f;
            wantPant = clock % 40 < 9 ? 0.8f : 0;
        }
        was = t;
        Vec3d go = at.subtract(from);
        double went = go.horizontalLength();
        float speed = dt <= 0 ? 0 : (float) (went / dt);
        going += (speed - going) * (1 - (float) Math.exp(-dt * 14));
        if (speed > 0.25f) face = (float) Math.toDegrees(Math.atan2(-go.x, go.z));
        if (!Float.isNaN(face)) {
            float d = MathHelper.wrapDegrees(face - yaw), turn = d * (1 - (float) Math.exp(-dt * (speed > 2 ? 13 : 5)));
            // Sat, it only turns its head, as far as that goes.
            if (sit > 0.5f && Math.abs(d) < 65) wantLook = -d;
            else yaw = MathHelper.wrapDegrees(yaw + turn);
        }
        float k = 1 - (float) Math.exp(-dt * 7), q = 1 - (float) Math.exp(-dt * 11);
        sit += (wantSit - sit) * k;
        bow += (wantBow - bow) * q;
        cock += (wantCock - cock) * k;
        wag += (wantWag - wag) * k;
        pant += (wantPant - pant) * k;
        look += (wantLook - look) * k;
        nod += (wantNod - nod) * k;
        double b = clock - barkAt;
        bark = (float) (b < 0.28 ? Math.sin(Math.PI * b / 0.28) : 0);
        blink = clock % 3.7 < 0.13 ? 1 : 0;
        float stride = going > 2.6f ? 1.35f : 0.72f;
        dog.stride += (float) (went / stride);
        int s = (int) Math.floor(dog.stride * 2);
        if (s != steps && going > 0.3f && up < 0.02f) sound(SoundEvents.ENTITY_WOLF_STEP, 0.16f, 1.3f);
        steps = s;
        dog.time = (float) (clock % 1000);
        dog.speed = going;
        dog.sit = sit;
        dog.bow = bow;
        dog.cock = cock;
        dog.wag = wag;
        dog.pant = pant;
        dog.look = look;
        dog.nod = nod;
        dog.bark = bark;
        dog.blink = blink;
        dog.up = up;
        dog.lean = lean;
    }

    private float facing(Vec3d you) {
        return (float) Math.toDegrees(Math.atan2(at.x - you.x, you.z - at.z));
    }

    private static int nearest(Vec3d you) {
        int best = 0;
        for (int i = 1; i < HOME.length; i++) if (plan(HOME[i][0], HOME[i][1]).squaredDistanceTo(you) < plan(HOME[best][0], HOME[best][1]).squaredDistanceTo(you)) best = i;
        return best;
    }

    /** `m` already at the camera's place. */
    void draw(MatrixStack m, VertexConsumerProvider to) {
        dog.pose();
        BoxyView.shadow(m, to, at, 0.95f, 0.45f * (1 - Math.min(0.6f, dog.up * 1.5f)));
        m.push();
        m.translate(at.x, at.y, at.z);
        m.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees(yaw));
        m.scale(Dog.SIZE / 16, Dog.SIZE / 16, Dog.SIZE / 16);
        BoxyView.draw(dog.model, m, to, BoxyView.light(at));
        m.pop();
    }
}
