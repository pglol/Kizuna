package net.pglol.katamod;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.pglol.kata.Disarm;
import net.pglol.kata.Dummy;
import net.pglol.kata.api.Arms;
import net.pglol.kata.api.Arms.Weapon;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Weapons to be found: never sold and never made. A few lie about the town at a time, each in the sort of place its category says
 * (kata_core/weapon_categories.json, "found"): a bokken by a dojo wall, a bat down an alley, and up on the roofs, where the climb's worth
 * something. Once one's been taken, another turns up somewhere else a good while after. Some of those who'd rob you have one as well.
 */
final class Finds {
    private Finds() {}

    /** How many lie about at once; ticks till a taken one's made up for (and as much again, by luck); how near somebody has to be for it to be there. */
    private static final int MOST = 32, AGAIN = 20 * 60 * 8, NEAR = 56, GONE = 72;
    private static final String TAG = "kata_find";

    private static final class Find {
        final ItemStack what;
        final String kind;
        final Vec3d at;
        ItemEntity here;

        Find(ItemStack what, String kind, Vec3d at) {
            this.what = what;
            this.kind = kind;
            this.at = at;
        }
    }

    private static final List<Find> ALL = new ArrayList<>();
    private static final List<Integer> DUE = new ArrayList<>();
    private static Map<String, List<Vec3d>> places;
    private static boolean begun;

    static void register() {
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> forget());
        // (one left in the world from the last time it ran: they're put out afresh)
        ServerEntityEvents.ENTITY_LOAD.register((e, w) -> {
            if (e instanceof ItemEntity i && i.getCommandTags().contains(TAG) && ALL.stream().noneMatch(f -> f.here == i)) w.getServer().execute(i::discard);
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (s.getTicks() % 20 != 7 || !Town.ready()) return;
            ServerWorld w = s.getWorld(Town.WORLD);
            if (w != null && !w.getPlayers().isEmpty()) tick(w, s.getTicks());
        });
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("kata").requires(c -> c.hasPermissionLevel(2)).then(CommandManager.literal("finds").executes(c -> {
            StringBuilder b = new StringBuilder(ALL.size() + " weapons lying about");
            for (Find f : ALL) b.append(String.format(java.util.Locale.ROOT, "\n%s (%s) at %.0f %.0f %.0f", f.what.getName().getString(), f.kind, f.at.x, f.at.y, f.at.z));
            c.getSource().sendFeedback(() -> Text.literal(b.toString()), false);
            return ALL.size();
        }))));
    }

    private static void forget() {
        ALL.clear();
        DUE.clear();
        places = null;
        begun = false;
    }

    /** The town's been laid out anew: somewhere else, then. */
    static void moved() {
        for (Find f : ALL) if (f.here != null) f.here.discard();
        forget();
    }

    private static void tick(ServerWorld w, int now) {
        if (!begun) {
            begun = true;
            // Every weapon in every sort of place it belongs, to begin with; the rest as they fall.
            for (var e : Arms.all().entrySet())
                if (e.getKey().charAt(0) != '#' && e.getValue().often() > 0) for (String kind : e.getValue().found()) if (ALL.size() < MOST) put(w, e.getKey(), kind);
            while (ALL.size() < MOST && add(w)) { }
        }
        DUE.removeIf(at -> now >= at && add(w));
        ALL.removeIf(f -> {
            boolean near = near(w, f.at, f.here == null ? NEAR : GONE);
            if (f.here == null) {
                BlockPos b = BlockPos.ofFloored(f.at);
                if (!near || !w.shouldTickEntity(b)) return false;
                Vec3d at = floor(w, f.at);
                f.here = new ItemEntity(w, at.x, at.y + 0.05, at.z, f.what.copy(), 0, 0, 0);
                f.here.addCommandTag(TAG);
                f.here.setNeverDespawn();
                f.here.setPickupDelayInfinite();
                w.spawnEntity(f.here);
                return false;
            }
            if (f.here.isRemoved()) {
                var why = f.here.getRemovalReason();
                f.here = null;
                if (why == net.minecraft.entity.Entity.RemovalReason.KILLED || why == net.minecraft.entity.Entity.RemovalReason.DISCARDED) {
                    DUE.add(now + AGAIN + w.random.nextInt(AGAIN));
                    return true;
                }
                return false; // (only out of sight)
            }
            if (!near) {
                f.here.discard();
                f.here = null;
            }
            return false;
        });
    }

    private static boolean near(ServerWorld w, Vec3d at, double far) {
        for (ServerPlayerEntity p : w.getPlayers()) if (p.squaredDistanceTo(at) < far * far) return true;
        return false;
    }

    /** One more, somewhere nobody is and no other's near. */
    private static boolean add(ServerWorld w) {
        Random r = w.random;
        for (int tries = 0; tries < 60; tries++) {
            Map.Entry<String, Weapon> e = any(r, null);
            if (e == null) return true;
            String kind = e.getValue().found().get(r.nextInt(e.getValue().found().size()));
            if (put(w, e.getKey(), kind)) return true;
        }
        return false;
    }

    /** This one, somewhere of this sort. */
    private static boolean put(ServerWorld w, String item, String kind) {
        List<Vec3d> at = places().getOrDefault(kind, List.of());
        for (int i = 0; i < 12 && !at.isEmpty(); i++) {
            Vec3d v = at.get(w.random.nextInt(at.size()));
            // (Small places have room for a couple of different things; the same thing twice is never close by. And not in front of anybody.)
            if (!DUE.isEmpty() && near(w, v, NEAR + 8) || ALL.stream().anyMatch(f -> f.at.squaredDistanceTo(v) < (Registries.ITEM.getId(f.what.getItem()).toString().equals(item) ? 60 * 60 : 12 * 12))) continue;
            ALL.add(new Find(new ItemStack(Registries.ITEM.get(Identifier.of(item))), kind, v));
            return true;
        }
        return false;
    }

    /** Any that can be found (in this sort of place), the common ones oftener. */
    private static Map.Entry<String, Weapon> any(Random r, String kind) {
        List<Map.Entry<String, Weapon>> l = new ArrayList<>();
        float sum = 0;
        for (var e : Arms.all().entrySet()) {
            Weapon a = e.getValue();
            if (e.getKey().charAt(0) == '#' || a.found().isEmpty() || a.often() <= 0 || kind != null && !a.found().contains(kind)) continue;
            l.add(e);
            sum += a.often();
        }
        float x = r.nextFloat() * sum;
        for (var e : l) if ((x -= e.getValue().often()) <= 0) return e;
        return l.isEmpty() ? null : l.get(l.size() - 1);
    }

    /** One of those who hang about in alleys, with something on him. */
    static void maybe(Dummy d, Random r, float often) {
        if (r.nextFloat() >= often) return;
        var e = any(r, "alley");
        if (e != null) Disarm.give(d, new ItemStack(Registries.ITEM.get(Identifier.of(e.getKey()))));
    }

    /** By the wall, if there's one within a couple of blocks: not in the middle of where people walk. */
    private static Vec3d floor(ServerWorld w, Vec3d at) {
        BlockPos b = BlockPos.ofFloored(at), best = null;
        double far = 99;
        for (BlockPos q : BlockPos.iterate(b.add(-2, 0, -2), b.add(2, 0, 2))) {
            if (!clear(w, q) || !clear(w, q.up()) || clear(w, q.down())) continue;
            for (Direction f : Direction.Type.HORIZONTAL) {
                BlockPos n = q.offset(f);
                if (!w.getBlockState(n).isFullCube(w, n) || q.getSquaredDistance(b) >= far) continue;
                far = q.getSquaredDistance(b);
                best = q.toImmutable();
            }
        }
        return best == null ? at : Vec3d.ofBottomCenter(best);
    }

    private static boolean clear(ServerWorld w, BlockPos q) {
        return w.getBlockState(q).getCollisionShape(w, q).isEmpty();
    }

    private static String sort(String zone, String kind) {
        if (kind.equals("alley")) return "alley";
        if (!kind.equals("stand") && !kind.equals("browse")) return null;
        return zone.startsWith("dojo_") ? "dojo" : zone.startsWith("school_") ? "school" : zone.startsWith("forest_") ? "forest" : switch (zone) {
            case "bath_park" -> "park";
            case "harbour" -> "harbour";
            case "building_site", "works_higashi" -> "works";
            case "neon_gate", "festival" -> "night";
            case "station_yard" -> "station";
            default -> null;
        };
    }

    private static Map<String, List<Vec3d>> places() {
        if (places != null) return places;
        Map<String, List<Vec3d>> m = new HashMap<>();
        for (CityPlan.Spot s : CityPlan.spots()) {
            String k = sort(s.zone(), s.kind());
            if (k != null) m.computeIfAbsent(k, q -> new ArrayList<>()).add(Vec3d.ofBottomCenter(s.stand()));
        }
        // Where the ways over the roofs go from and to, well up off the street.
        CityPlan.Placed g = CityPlan.PLACED.get("town_ground");
        try (var in = Finds.class.getResourceAsStream("/city/town_ground.runs")) {
            if (in != null && g != null) for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] a = line.trim().split(" ");
                if (a.length < 7 || Integer.parseInt(a[5]) < 10) continue;
                m.computeIfAbsent("roof", q -> new ArrayList<>()).add(new Vec3d(g.x() + Integer.parseInt(a[4]) + .5, g.y() + Integer.parseInt(a[5]), g.z() + Integer.parseInt(a[6]) + .5));
            }
        } catch (java.io.IOException | RuntimeException e) {
            net.pglol.kata.KataCore.LOG.warn("The ways over the roofs can't be read", e);
        }
        return places = m;
    }
}
