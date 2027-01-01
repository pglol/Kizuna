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
 * (kata_core/weapon_categories.json, "found"), and there where somebody would leave it: in a dojo's rack, by the bed, on a workbench, on the
 * desk of whoever runs the block (tools/city/finds.py); and smaller things everybody can use, bandages and a few notes. Indoors, never on a street. Once one's been
 * taken, another turns up somewhere else a good while after; and one nobody's taken moves on in time as well. What's dropped in the street is gone in five minutes. Some of those who'd rob you have one as well.
 */
final class Finds {
    private Finds() {}

    /** How many lie about at once; ticks till a taken one's made up for (and as much again, by luck); how near somebody has to be for it to be there. */
    private static final int MOST = 26, SMALL = 16, STAYS = 20 * 60 * 25, AGAIN = 20 * 60 * 8, NEAR = 56, GONE = 72;
    private static final String TAG = "kata_find";

    /** The free floor by it, which way it faces from there (away from the wall, or what it's on), and how high what it's on is. */
    private record Place(String pose, Vec3d at, float yaw, float high) { }

    private static final class Find {
        final ItemStack what;
        final String kind;
        final Place place;
        final Vec3d at;
        /** When it's been there long enough: it goes (once nobody's by), and another's somewhere else. */
        int until;
        ItemEntity here;

        Find(ItemStack what, String kind, Place place) {
            this.what = what;
            this.kind = kind;
            this.place = place;
            at = place.at;
        }
    }

    private static final List<Find> ALL = new ArrayList<>();
    private static final List<Integer> DUE = new ArrayList<>(), DUE_SMALL = new ArrayList<>();
    private static Map<String, List<Place>> places;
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
            StringBuilder b = new StringBuilder(ALL.size() + " things lying about");
            for (Find f : ALL) b.append(String.format(java.util.Locale.ROOT, "\n%s (%s) at %.0f %.0f %.0f", f.what.getName().getString(), f.kind, f.at.x, f.at.y, f.at.z));
            c.getSource().sendFeedback(() -> Text.literal(b.toString()), false);
            return ALL.size();
        }))));
    }

    private static void forget() {
        ALL.clear();
        DUE.clear();
        DUE_SMALL.clear();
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
            for (int i = 0; i < SMALL; i++) small(w);
            for (Find f : ALL) f.until = now + STAYS / 2 + w.random.nextInt(STAYS);
        }
        DUE.removeIf(at -> now >= at && add(w));
        DUE_SMALL.removeIf(at -> now >= at && small(w));
        for (Find f : ALL) if (f.until == 0) f.until = now + STAYS / 2 + w.random.nextInt(STAYS);
        ALL.removeIf(f -> {
            boolean near = near(w, f.at, f.here == null ? NEAR : GONE);
            if (f.here == null && !near && now > f.until) {
                (weapon(f.what) ? DUE : DUE_SMALL).add(now);
                return true;
            }
            if (f.here == null) {
                BlockPos b = BlockPos.ofFloored(f.at);
                if (!near || !w.shouldTickEntity(b)) return false;
                Arms.Left how = Arms.Left.valueOf(f.place.pose.toUpperCase(java.util.Locale.ROOT));
                f.here = new ItemEntity(w, f.at.x, f.at.y + (how == Arms.Left.RACK ? 0.55 : f.place.high + 0.02), f.at.z, f.what.copy(), 0, 0, 0);
                f.here.setNoGravity(true);
                f.here.setYaw(f.place.yaw);
                f.here.setPitch(how.pitch);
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
                    int wait = weapon(f.what) ? AGAIN : AGAIN / 3;
                    (weapon(f.what) ? DUE : DUE_SMALL).add(now + wait + w.random.nextInt(wait));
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

    private static boolean weapon(ItemStack s) { return Arms.of(s) != null; }

    /** Something everybody can use, left on a bedside or a bench: a bandage or two, or a few notes. */
    private static boolean small(ServerWorld w) {
        boolean cash = w.random.nextInt(5) < 2;
        ItemStack s = new ItemStack(cash ? Money.CASH : net.pglol.kata.Injuries.BANDAGE, cash ? 1 : 1 + w.random.nextInt(2));
        if (cash) {
            var nbt = new net.minecraft.nbt.NbtCompound();
            nbt.putInt("yen", 20 + 10 * w.random.nextInt(9));
            s.set(net.minecraft.component.DataComponentTypes.CUSTOM_DATA, net.minecraft.component.type.NbtComponent.of(nbt));
        }
        List<String> kinds = List.of("bedroom", "hideout", "hideout", "workshop", "hall");
        for (int i = 0; i < 8; i++) if (put(w, s, kinds.get(w.random.nextInt(kinds.size())))) return true;
        return false;
    }

    private static boolean put(ServerWorld w, String item, String kind) { return put(w, new ItemStack(Registries.ITEM.get(Identifier.of(item))), kind); }

    /** This one, somewhere of this sort. */
    private static boolean put(ServerWorld w, ItemStack what, String kind) {
        boolean small = !weapon(what);
        double apart = small ? 9 : 40;
        List<Place> at = new ArrayList<>(places().getOrDefault(kind, List.of()));
        at.removeIf(q -> !fits(what, q.pose));
        for (int i = 0; i < 24 && !at.isEmpty(); i++) {
            Place q = at.get(w.random.nextInt(at.size()));
            Vec3d v = q.at;
            // (Small places have room for a couple of different things; the same thing twice is never close by. And not in front of anybody.)
            if ((!DUE.isEmpty() || !DUE_SMALL.isEmpty()) && near(w, v, NEAR + 8) || ALL.stream().anyMatch(f -> f.at.squaredDistanceTo(v) < (f.what.isOf(what.getItem()) ? apart * apart : small ? 2 : 5 * 5))) continue;
            ALL.add(new Find(what, kind, q));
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
            if (e.getKey().charAt(0) == '#' || a.found().isEmpty() || a.often() <= 0 || kind != null && a.found().stream().noneMatch(f -> kind.contains(f))) continue;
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
        var e = any(r, "hideout store");
        if (e != null) Disarm.give(d, new ItemStack(Registries.ITEM.get(Identifier.of(e.getKey()))));
    }

    /** Something small goes on top of things; a long one leans, or hangs in a rack. */
    private static boolean fits(ItemStack s, String pose) {
        Weapon a = Arms.of(s);
        return (a == null || (a.both() || a.tail() != null)) == pose.equals("top");
    }

    private static Map<String, List<Place>> places() {
        if (places != null) return places;
        Map<String, List<Place>> m = new HashMap<>();
        CityPlan.Placed g = CityPlan.PLACED.get("town_ground");
        try (var in = Finds.class.getResourceAsStream("/city/town_ground.finds")) {
            if (in != null && g != null) for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] a = line.trim().split(" ");
                if (a.length < 8) continue;
                m.computeIfAbsent(a[0], q -> new ArrayList<>()).add(new Place(a[1], new Vec3d(g.x() + Integer.parseInt(a[3]) + .5, g.y() + Integer.parseInt(a[4]), g.z() + Integer.parseInt(a[5]) + .5),
                    Direction.byName(a[6]).asRotation(), Float.parseFloat(a[7])));
            }
        } catch (java.io.IOException | RuntimeException e) {
            net.pglol.kata.KataCore.LOG.warn("Where weapons are left can't be read", e);
        }
        return places = m;
    }
}
