package net.pglol.kata;

import net.minecraft.entity.EntityPose;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Where somebody's just been, tick by tick, and everything they did with their hands and feet to get there: the vaults, the hangs, the
 * walls run up. A friend who's with them goes the same way, and does just the same (see Dummy.keepUp).
 */
final class Trail {
    private static final int KEPT = 1200;
    private static final Map<UUID, Trail> ALL = new HashMap<>();

    /** One tick of it. acts: {what's sent: 0 a parkour move, 1 a dodge; mode or way; side}, in order. far: how far they'd gone by then. */
    record Step(Vec3d at, float yaw, float head, float pitch, boolean ground, boolean sprint, EntityPose pose, List<int[]> acts, double far) { }

    /** A stretch that can't just be walked, from standing to standing again. */
    record Wild(int from, int to) { }

    private final Step[] steps;
    private final List<Wild> wilds = new ArrayList<>();
    private List<int[]> acts = new ArrayList<>();
    /** The next to be written; the oldest that still leads here without a gap. */
    private int next, oldest;
    private int mode, stood = -1;
    private boolean wild, lost;
    private double low, high;

    private Trail(int kept) {
        steps = new Step[kept];
    }

    /** One that nobody's been: a vault or a jump of somebody's own, worked out beforehand. */
    static Trail made(List<Step> all) {
        Trail t = new Trail(all.size());
        for (Step s : all) t.steps[t.next++] = s;
        return t;
    }

    static void tick(net.minecraft.server.MinecraftServer server) {
        if (ALL.size() > server.getCurrentPlayerCount() + 16) ALL.keySet().removeIf(id -> server.getPlayerManager().getPlayer(id) == null);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) ALL.computeIfAbsent(p.getUuid(), k -> new Trail(KEPT)).add(p);
    }

    static Trail of(net.minecraft.entity.LivingEntity e) {
        return e instanceof ServerPlayerEntity ? ALL.computeIfAbsent(e.getUuid(), k -> new Trail(KEPT)) : null;
    }

    /** A parkour move of theirs began or ended (as everyone's told of it). */
    static void act(ServerPlayerEntity p, int mode, int side) {
        Trail t = of(p);
        t.mode = mode;
        t.acts.add(new int[] {0, mode, side});
    }

    /** Off a wall, along one, a dash in the air: a dodge, as it's sent. */
    static void dodge(ServerPlayerEntity p, int dir) {
        of(p).acts.add(new int[] {1, dir, 0});
    }

    private void add(ServerPlayerEntity p) {
        Vec3d at = p.getPos();
        Step was = next > oldest ? at(next - 1) : null;
        double went = was == null ? 0 : at.distanceTo(was.at);
        if (went > 3 || p.hasVehicle() || !p.isAlive() || p.isSpectator() || p.getAbilities().flying) { // put somewhere else, driven off, flown: it doesn't lead on from there
            oldest = next;
            wilds.clear();
            stood = -1;
            wild = lost = false;
            was = null;
            went = 0;
        }
        steps[next % KEPT] = new Step(at, p.getYaw(), p.getHeadYaw(), p.getPitch(), p.isOnGround(), p.isSprinting(), p.getPose(), acts, (was == null ? 0 : was.far) + went);
        // The run slide, and a landing, are all on the ground; anything else has hands in it.
        boolean hands = mode != 0 && mode != LAND && mode != SLIDE && mode != FACEPLANT && mode != RAGDOLL && mode != SPLAT;
        if (mode == FACEPLANT || mode == RAGDOLL || mode == SPLAT) lost = true;
        boolean easy = p.isOnGround() && !hands && !lost || lost && p.isOnGround() && mode == 0;
        for (int[] a : acts) if (a[0] == 1 && a[1] >= 32 && a[1] != KataNet.AIR_END) wild = true;
        if (hands || mode == SLIDE && p.getPose() == EntityPose.SWIMMING) wild = true;
        low = Math.min(low, at.y);
        high = Math.max(high, at.y);
        if (easy && mode != SLIDE) {
            if (stood >= 0 && next - stood > 1) {
                Step from = at(Math.max(stood, oldest));
                double across = at.subtract(from.at).horizontalLength();
                if (lost) { // (fell, and lay there: nobody does that again)
                    oldest = next;
                    wilds.clear();
                } else if (wild || high - from.at.y > 1.35 || from.at.y - at.y > 2.6 || across > 2.8) wilds.add(new Wild(stood, next));
            }
            stood = next;
            wild = lost = false;
            low = high = at.y;
        }
        if (!acts.isEmpty()) acts = new ArrayList<>();
        next++;
        if (next - oldest > KEPT - 2) oldest = next - (KEPT - 2);
        while (!wilds.isEmpty() && wilds.get(0).from < oldest) wilds.remove(0);
    }

    Step at(int i) {
        return steps[Math.floorMod(i, steps.length)];
    }

    boolean has(int i) {
        return i >= oldest && i < next;
    }

    int newest() {
        return next - 1;
    }

    /** As far along it as somebody can go for now: the last place they stood, if they're up on something and not done. */
    int safe() {
        return stood < 0 ? next - 1 : Math.max(stood, oldest);
    }

    /** The first stretch that isn't walked, from here on (null: none). */
    Wild after(int i) {
        for (Wild w : wilds) if (w.to > i) return w;
        return null;
    }

    static final int FACEPLANT = 9, RAGDOLL = 10, SPLAT = 11, SLIDE = 12, LAND = 8;
}
